package app.fmx.files

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.CoroutineDispatcher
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
                runCatching { saveToFolder(file, kind, folder) }.getOrNull()?.let { return@withContext it }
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

    private fun relativePath(kind: Kind): String =
        when (kind) {
            Kind.Video -> "${Environment.DIRECTORY_MOVIES}/FMX"
            Kind.Audio -> "${Environment.DIRECTORY_MUSIC}/FMX"
            Kind.Picture -> "${Environment.DIRECTORY_PICTURES}/FMX"
            Kind.Download -> "${Environment.DIRECTORY_DOWNLOADS}/FMX"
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
            android.webkit.MimeTypeMap
                .getSingleton()
                .getMimeTypeFromExtension(ending)
        return known ?: "$type/octet-stream"
    }

    private fun saveToMediaStore(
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
            resolver.openOutputStream(target)?.use { output ->
                file.inputStream().use { input -> input.copyTo(output) }
            } ?: throw IllegalStateException("Android gave no place to write ${file.name}")
            val done = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
            resolver.update(target, done, null, null)
            return target
        } catch (e: Throwable) {
            runCatching { resolver.delete(target, null, null) }
            throw e // why: a half-written row in the gallery is worse than a failed job
        }
    }

    private fun saveToFolder(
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
            resolver.openOutputStream(document)?.use { output ->
                file.inputStream().use { input -> input.copyTo(output) }
            } ?: throw IllegalStateException("the chosen folder gave no place to write")
            return document
        } catch (e: Throwable) {
            runCatching { android.provider.DocumentsContract.deleteDocument(resolver, document) }
            throw e // why: nothing half-written stays in the person's folder
        }
    }
}
