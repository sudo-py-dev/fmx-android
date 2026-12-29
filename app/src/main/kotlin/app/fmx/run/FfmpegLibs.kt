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
 * That unpacking is atomic and stamped with the zip it came from: a half
 * unpack, or libraries from an older app, are done again, never trusted.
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

    /**
     * The folder that holds `libavdevice.so.61` as a real library. Our own
     * unpacking comes first: the package's extractor writes the zip's links out
     * as small text files, which the linker cannot load, and that is exactly
     * the "library libavdevice.so.61 not found" a phone showed us.
     */
    suspend fun dir(): File =
        found ?: withContext(io) {
            LibUnpack.ensure(packed, ours)
            copyExtra()
            val ready = holder(ours) ?: holder(library)
            ready?.also { found = it } ?: ours
        }

    /**
     * Five libraries FFmpeg's own zip does not carry, that its libraries are
     * linked against: `libc++_shared.so` (rubberband), `libcrypto.so.3`
     * (srt/ssh), `libexpat.so.1` (fontconfig), `libandroid-support.so`
     * (glib) and `libandroid-posix-semaphore.so` (x265). They used to arrive
     * inside the Python package; with no download feature that package is
     * gone, so they ship in assets and are copied beside the rest, where
     * `LD_LIBRARY_PATH` already looks. Missing one is the phone's
     * "CANNOT LINK EXECUTABLE ... libc++_shared.so not found".
     */
    private fun copyExtra() {
        val names = runCatching { context.assets.list(EXTRA) }.getOrNull() ?: return
        ours.mkdirs()
        names.forEach { name ->
            val target = File(ours, name)
            val bytes = runCatching { context.assets.open("$EXTRA/$name").use { it.readBytes() } }.getOrNull()
                ?: return@forEach
            if (target.isFile && target.length() == bytes.size.toLong()) return@forEach
            val temporary = File(ours, "$name.copying")
            temporary.writeBytes(bytes)
            if (!temporary.renameTo(target)) {
                // why: rename refused; a direct write is still whole or absent
                // only if it finishes, so it is the fallback, not the plan
                target.writeBytes(bytes)
                temporary.delete()
            }
        }
    }

    /** A folder that really has the libraries the binary asks for. */
    private fun holder(where: File): File? {
        if (!where.isDirectory) return null
        val names = where.list()?.toList() ?: return null
        val real =
            names.any { name ->
                name.startsWith("libavdevice.so") &&
                    File(where, name).let { it.length() > LINK_TEXT || isLink(it) }
            }
        return where.takeIf { real }
    }

    private fun isLink(file: File): Boolean = runCatching { Files.isSymbolicLink(file.toPath()) }.getOrDefault(false)

    private companion object {
        /** A link kept as text is a few dozen bytes; a library is kilobytes. */
        const val LINK_TEXT = 512L

        /** The asset folder holding the five libraries the zip lacks. */
        const val EXTRA = "ffmpeg-extra"
    }
}

/** Unpacking the zip that FFmpeg's libraries come in, with its links kept. */
object LibUnpack {
    /** Smallest entry that is a real library and not the text of a link. */
    private const val LINK_LIMIT = 512

    /** Written last, inside the unpacked folder: its stamp names the zip. */
    private const val MARKER = ".fmx-libs-version"

    /**
     * Makes [into] hold exactly this zip's libraries, or leaves it alone
     * when it already does. Unpacks beside the target and renames over it,
     * so a death mid-unpack leaves the old whole folder or nothing, and the
     * marker proves which zip a folder came from. True when [into] is ready.
     */
    fun ensure(
        zipFile: File,
        into: File,
    ): Boolean {
        if (!zipFile.isFile) return false
        val stamp = stampOf(zipFile) ?: return false
        if (markerMatches(into, stamp)) return true
        val parent = into.parentFile ?: return false
        parent.mkdirs()
        val temporary = File(parent, into.name + ".unpacking")
        temporary.deleteRecursively()
        unpack(zipFile, temporary)
        if (!temporary.isDirectory) return false
        File(temporary, MARKER).writeText(stamp)
        into.deleteRecursively()
        if (temporary.renameTo(into)) return true
        // why: rename refused (another process won the race); a folder with
        // the right marker is the same libraries either way
        temporary.deleteRecursively()
        return markerMatches(into, stamp)
    }

    private fun markerMatches(
        into: File,
        stamp: String,
    ): Boolean =
        runCatching { File(into, MARKER).takeIf { it.isFile }?.readText() == stamp }
            .getOrDefault(false)

    /** The zip's name, size and entry list: enough to tell one build from another. */
    private fun stampOf(zipFile: File): String? =
        runCatching {
            ZipFile(zipFile).use { zip ->
                val entries =
                    zip
                        .entries()
                        .asSequence()
                        .map { "${it.name}:${it.size}:${it.crc}" }
                        .sorted()
                        .joinToString(",")
                "${zipFile.name}:${zipFile.length()}:$entries"
            }
        }.getOrNull()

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
                if (entry.size in 0 until LINK_LIMIT) {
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
