package app.fmx.run

import android.content.Context
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * The programs inside the app: FFmpeg and ffprobe.
 * They are packed as native libraries, so they are unpacked at install and run
 * from the app's library folder.
 *
 * No yt-dlp, Python or QuickJS ships in this build: there is no download
 * feature yet, so nothing network-related is bundled (Batch C audit fix).
 * They come back with the link-download task, in the flavor that allows it.
 */
class Programs(
    private val context: Context,
    private val io: CoroutineDispatcher,
) {
    private val once = Mutex()
    private val nativeDir = File(context.applicationInfo.nativeLibraryDir)
    private val libs = FfmpegLibs(context, io)

    @Volatile
    private var ffmpegLibs: File? = null

    @Volatile
    private var ready = false

    val ffmpeg = File(nativeDir, "libffmpeg.so")
    val ffprobe = File(nativeDir, "libffprobe.so")

    val environment: Map<String, String>
        get() {
            val packages = File(context.noBackupFilesDir, PACKAGES)
            val path = System.getenv("PATH") ?: "/system/bin"
            return mapOf(
                // The binary is linked against these: without them the linker
                // stops it before it starts ("library libavdevice.so.61 not found").
                "LD_LIBRARY_PATH" to
                    listOfNotNull(
                        ffmpegLibs?.absolutePath,
                        nativeDir.absolutePath,
                        File(packages, "ffmpeg/usr/lib").absolutePath,
                    ).joinToString(":"),
                "HOME" to context.noBackupFilesDir.absolutePath,
                "TMPDIR" to context.cacheDir.absolutePath,
                "PATH" to "$path:${nativeDir.absolutePath}",
            )
        }

    suspend fun prepare() {
        if (ready) return
        once.withLock {
            if (ready) return
            withContext(io) {
                // No package init: we unpack the libraries ourselves, and
                // the package's init needs the yt-dlp library we do not ship.
                ffmpegLibs = libs.dir()
                ready = true
            }
        }
    }

    private companion object {
        const val PACKAGES = "youtubedl-android/packages"
    }
}
