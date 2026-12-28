package app.fmx.run

import android.content.Context
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipFile

/**
 * FFmpeg's own libraries. The binary shipped in the app is linked against
 * `libavdevice.so.61` and its friends, and the linker only looks in the paths
 * we name, so those libraries have to be on `LD_LIBRARY_PATH` before it starts.
 *
 * The package unpacks them when it starts; if they are not there, the zip that
 * ships beside the binary is unpacked here instead, into a folder of our own.
 */
class FfmpegLibs(
    private val context: Context,
    private val io: CoroutineDispatcher,
) {
    /** Where we keep a copy when the package's own unpacking is not there. */
    val ours = File(context.noBackupFilesDir, "ffmpeg-libs")

    private val packed = File(context.applicationInfo.nativeLibraryDir, "libffmpeg.zip.so")
    private val library = File(context.noBackupFilesDir, "youtubedl-android/packages/ffmpeg/usr/lib")

    @Volatile
    private var found: File? = null

    /** The folder that holds `libavdevice.so.61`, unpacking it first if need be. */
    suspend fun dir(): File =
        found ?: withContext(io) {
            val ready =
                holder(ours)
                    ?: holder(library)?.also { found = it }
                    ?: run {
                        LibUnpack.unpack(packed, ours)
                        holder(ours)
                    }
            ready?.also { found = it } ?: ours
        }

    /** A folder that really has the libraries the binary asks for. */
    private fun holder(where: File): File? {
        if (!where.isDirectory) return null
        val names = where.list()?.toList() ?: return null
        return where.takeIf { names.any { name -> name.startsWith("libavdevice.so") } }
    }
}

/** Unpacking the zip that FFmpeg's libraries come in, with its links kept. */
object LibUnpack {
    /** Smallest entry that is a real library and not the text of a link. */
    private const val LINK_LIMIT = 512

    fun unpack(
        zipFile: File,
        into: File,
    ) {
        if (!zipFile.isFile) return
        into.mkdirs()
        val links = mutableListOf<Pair<String, String>>()
        ZipFile(zipFile).use { zip ->
            zip.entries().asSequence().forEach { entry ->
                if (entry.isDirectory) return@forEach
                val name = entry.name.substringAfterLast('/')
                if (!name.endsWith(".so") && !name.contains(".so.")) return@forEach
                val target = File(into, name)
                if (entry.size < LINK_LIMIT) {
                    val text = zip.getInputStream(entry).use { it.readBytes().toString(Charsets.UTF_8).trim() }
                    if (text.isNotEmpty() && !text.contains('\u0000') && text.length < 200) {
                        links.add(name to text.substringAfterLast('/'))
                        return@forEach
                    }
                }
                zip.getInputStream(entry).use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
            }
        }
        // A link is only made once its target is on disk.
        links.forEach { (name, target) ->
            val link = File(into, name)
            if (link.exists()) return@forEach
            val real = File(into, target)
            if (!real.isFile) return@forEach
            runCatching { Files.createSymbolicLink(link.toPath(), real.toPath()) }
                .onFailure { real.copyTo(link, overwrite = true) }
        }
    }
}
