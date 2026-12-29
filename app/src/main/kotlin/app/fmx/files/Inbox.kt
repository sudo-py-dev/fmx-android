package app.fmx.files

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.InputStream
import kotlin.coroutines.coroutineContext

/** A file the person chose, as the system shows it. */
data class Picked(
    val uri: String,
    val name: String,
    val size: Long?,
    val mime: String?,
)

sealed interface CopyResult {
    data class Copied(
        val file: File,
    ) : CopyResult

    data class NoSpace(
        val missing: Long,
    ) : CopyResult

    data object Gone : CopyResult

    data object Empty : CopyResult
}

private const val BLOCK = 256 * 1024
private const val KEEP_FREE = 100L * 1024 * 1024

/**
 * Copies what the person picked into the app's own folder: another program
 * cannot read the open file the system hands over.
 */
class Inbox(
    private val resolver: ContentResolver?,
    private val folder: File,
    private val freeSpace: () -> Long,
    private val io: CoroutineDispatcher,
    private val opener: ((String) -> InputStream?)? = null,
) {
    fun describe(uri: Uri): Picked {
        val resolver = resolver ?: return Picked(uri.toString(), uri.lastPathSegment ?: "file", null, null)
        var name = uri.lastPathSegment ?: "file"
        var size: Long? = null
        var mime: String? = resolver.getType(uri)
        runCatching {
            resolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameColumn = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (nameColumn >= 0) name = cursor.getString(nameColumn) ?: name
                    val sizeColumn = cursor.getColumnIndex(android.provider.OpenableColumns.SIZE)
                    if (sizeColumn >= 0 && !cursor.isNull(sizeColumn)) size = cursor.getLong(sizeColumn)
                }
            }
        }
        return Picked(uri.toString(), name, size, mime)
    }

    suspend fun copyIn(
        picked: Picked,
        jobId: String,
        onProgress: (Float?) -> Unit,
    ): CopyResult =
        withContext(io) {
            val known = picked.size
            if (known != null) {
                val room = freeSpace() - KEEP_FREE
                if (known > room) return@withContext CopyResult.NoSpace(known - room)
            }
            takeGrant(picked.uri)
            val stream =
                try {
                    open(picked.uri)
                } catch (e: SecurityException) {
                    null // why: a revoked grant is a gone file, not an unknown error
                } catch (e: IOException) {
                    null // why: the provider is gone or unreadable; same answer for the person
                } ?: return@withContext CopyResult.Gone
            val name = safeName(picked.name, picked.mime)
            val target = freeTarget(jobId, name)
            val copied = stream.use { input -> write(input, target, known, onProgress) }
            when {
                copied == null -> {
                    target.delete()
                    CopyResult.NoSpace(1)
                }

                copied == 0L -> {
                    target.delete()
                    CopyResult.Empty
                }

                else -> {
                    CopyResult.Copied(target)
                }
            }
        }

    fun clear(jobId: String) {
        File(folder, jobId).deleteRecursively()
    }

    fun clearAllExcept(jobIds: Set<String>) {
        folder.listFiles()?.forEach { child ->
            if (child.name !in jobIds) child.deleteRecursively()
        }
    }

    private fun open(uri: String): InputStream? = opener?.invoke(uri) ?: resolver?.openInputStream(Uri.parse(uri))

    /**
     * Keeps read access past this process where the picker offered it, so a
     * waiting job or a retry can copy again after Android closed the app.
     * The copy at receipt is what this job uses either way.
     */
    private fun takeGrant(uri: String) {
        val resolver = resolver ?: return
        try {
            resolver.takePersistableUriPermission(Uri.parse(uri), Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (e: SecurityException) {
            // why: this picker gave a one-time grant only; the copy below still works
        }
    }

    /** The next folder of this job, so two files with one name both arrive. */
    private fun freeTarget(
        jobId: String,
        name: String,
    ): File {
        val jobFolder = File(folder, jobId)
        var n = 0
        while (File(jobFolder, n.toString()).exists()) n++
        val dir = File(jobFolder, n.toString())
        dir.mkdirs()
        return File(dir, name)
    }

    /** Bytes written, or null when the phone filled up. */
    private suspend fun write(
        input: InputStream,
        target: File,
        known: Long?,
        onProgress: (Float?) -> Unit,
    ): Long? {
        var written = 0L
        val block = ByteArray(BLOCK)
        try {
            target.outputStream().use { output ->
                while (true) {
                    coroutineContext.ensureActive()
                    val read = input.read(block)
                    if (read < 0) break
                    // Free space already shrank by what was written; only
                    // the next block is still to come out of it.
                    if (freeSpace() - read < KEEP_FREE) return null
                    output.write(block, 0, read)
                    written += read
                    // A provider may understate the size; the share still
                    // stops at the whole file.
                    onProgress(
                        known?.takeIf { it > 0 }?.let { (written.toDouble() / it).toFloat().coerceIn(0f, 1f) },
                    )
                }
            }
        } catch (e: IOException) {
            target.delete()
            if (freeSpace() < KEEP_FREE) return null
            throw e // why: a broken source file is a real error, not a full phone
        } catch (e: Throwable) {
            target.delete()
            throw e
        }
        return written
    }
}
