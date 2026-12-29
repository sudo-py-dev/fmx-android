package app.fmx.files

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import app.fmx.ui.settings.SettingsStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File

enum class Kind { Video, Audio, Picture, Download }

/**
 * Puts a finished file where people look for it: Movies, Music, Pictures or
 * Download, under FMX. A row is invisible until the file is whole.
 */
class ResultStore(
    private val context: Context,
    private val io: CoroutineDispatcher,
) {
    suspend fun save(
        file: File,
        kind: Kind,
        folder: Uri?,
    ): Uri =
        withContext(io) {
            if (folder != null) {
                try {
                    return@withContext saveToFolder(file, kind, folder)
                } catch (e: CancellationException) {
                    throw e // why: a stop is a stop, never a quiet save somewhere else
                } catch (e: Exception) {
                    // why: the chosen folder refused; MediaStore is the place
                    // the person can still find the file
                }
            }
            saveToMediaStore(file, kind)
        }

    private fun collection(kind: Kind): Uri =
        when (kind) {
            Kind.Video -> MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            Kind.Audio -> MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            Kind.Picture -> MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            Kind.Download -> MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        }

    private fun relativePath(kind: Kind): String {
        // The person's Settings choice wins: everything in Download/FMX.
        if (SettingsStore.output(context) == "downloads") return "${Environment.DIRECTORY_DOWNLOADS}/FMX"
        return when (kind) {
            Kind.Video -> "${Environment.DIRECTORY_MOVIES}/FMX"
            Kind.Audio -> "${Environment.DIRECTORY_MUSIC}/FMX"
            Kind.Picture -> "${Environment.DIRECTORY_PICTURES}/FMX"
            Kind.Download -> "${Environment.DIRECTORY_DOWNLOADS}/FMX"
        }
    }

    private fun mime(
        kind: Kind,
        name: String,
    ): String {
        val type =
            when (kind) {
                Kind.Video -> "video"
                Kind.Audio -> "audio"
                Kind.Picture -> "image"
                Kind.Download -> "application"
            }
        val ending = name.substringAfterLast('.', "").lowercase()
        val known =
            EXTRA_MIME[ending] ?: android.webkit.MimeTypeMap
                .getSingleton()
                .getMimeTypeFromExtension(ending)
        return known ?: "$type/octet-stream"
    }

    private suspend fun saveToMediaStore(
        file: File,
        kind: Kind,
    ): Uri {
        val resolver = context.contentResolver
        val values =
            ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
                put(MediaStore.MediaColumns.MIME_TYPE, mime(kind, file.name))
                put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath(kind))
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        val target =
            resolver.insert(collection(kind), values)
                ?: throw IllegalStateException("Android took no place for ${file.name}")
        try {
            resolver.openOutputStream(target)?.use { output -> copyWhole(file, output) }
                ?: throw IllegalStateException("Android gave no place to write ${file.name}")
            val done = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
            if (resolver.update(target, done, null, null) == 0) {
                throw IllegalStateException("Android kept ${file.name} invisible")
            }
            return target
        } catch (e: Throwable) {
            runCatching { resolver.delete(target, null, null) }
            throw e // why: a half-written row in the gallery is worse than a failed job
        }
    }

    private suspend fun saveToFolder(
        file: File,
        kind: Kind,
        folder: Uri,
    ): Uri {
        val resolver = context.contentResolver
        val document =
            android.provider.DocumentsContract.createDocument(
                resolver,
                folder,
                mime(kind, file.name),
                file.name,
            ) ?: throw IllegalStateException("the chosen folder made no document")
        try {
            resolver.openOutputStream(document)?.use { output -> copyWhole(file, output) }
                ?: throw IllegalStateException("the chosen folder gave no place to write")
            return document
        } catch (e: Throwable) {
            runCatching { android.provider.DocumentsContract.deleteDocument(resolver, document) }
            throw e // why: nothing half-written stays in the person's folder
        }
    }

    /** Copies in blocks a stop can interrupt, instead of one long copyTo. */
    private suspend fun copyWhole(
        file: File,
        output: java.io.OutputStream,
    ) {
        file.inputStream().use { input ->
            val block = ByteArray(BLOCK)
            while (true) {
                currentCoroutineContext().ensureActive()
                val read = input.read(block)
                if (read < 0) break
                output.write(block, 0, read)
            }
        }
    }

    private companion object {
        const val BLOCK = 256 * 1024

        /** Endings Android's map misses or names too loosely for a gallery. */
        val EXTRA_MIME =
            mapOf(
                "srt" to "application/x-subrip",
                "mkv" to "video/x-matroska",
                "opus" to "audio/opus",
                "m4r" to "audio/mp4",
                "flac" to "audio/flac",
            )
    }
}
