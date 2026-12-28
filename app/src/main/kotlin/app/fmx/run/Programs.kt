package app.fmx.run

import android.content.Context
import app.fmx.R
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * The programs inside the app: FFmpeg, ffprobe, Python, QuickJS and yt-dlp.
 * They are packed as native libraries, so they are unpacked at install and run
 * from the app's library folder.
 */
class Programs(
    private val context: Context,
    private val io: CoroutineDispatcher,
) {
    private val once = Mutex()
    private val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val nativeDir = File(context.applicationInfo.nativeLibraryDir)
    private val libs = FfmpegLibs(context, io)

    @Volatile
    private var ffmpegLibs: File? = null

    @Volatile
    private var ready = false

    val ffmpeg = File(nativeDir, "libffmpeg.so")
    val ffprobe = File(nativeDir, "libffprobe.so")
    val python = File(nativeDir, "libpython.so")
    val quickJs = File(nativeDir, "libqjs.so")
    val ytDlp = File(context.noBackupFilesDir, "youtubedl-android/yt-dlp/yt-dlp")

    val environment: Map<String, String>
        get() {
            val packages = File(context.noBackupFilesDir, PACKAGES)
            val pythonRoot = File(packages, "python/usr")
            val path = System.getenv("PATH") ?: "/system/bin"
            return mapOf(
                // The binary is linked against these: without them the linker
                // stops it before it starts ("library libavdevice.so.61 not found").
                "LD_LIBRARY_PATH" to
                    listOfNotNull(
                        ffmpegLibs?.absolutePath,
                        nativeDir.absolutePath,
                        File(packages, "python/usr/lib").absolutePath,
                        File(packages, "ffmpeg/usr/lib").absolutePath,
                    ).joinToString(":"),
                "PYTHONHOME" to pythonRoot.absolutePath,
                "HOME" to pythonRoot.absolutePath,
                "SSL_CERT_FILE" to File(pythonRoot, "etc/tls/cert.pem").absolutePath,
                "TMPDIR" to context.cacheDir.absolutePath,
                "PATH" to "$path:${nativeDir.absolutePath}",
            )
        }

    suspend fun prepare() {
        if (ready) return
        once.withLock {
            if (ready) return
            withContext(io) {
                val version = context.packageManager.getPackageInfo(context.packageName, 0).longVersionCode
                val updated = saved.getLong(VERSION, 0L) != version
                if (updated || !ytDlp.exists()) {
                    // The package copies its own yt-dlp once and only when none is there,
                    // so an app update would keep the old one without this.
                    ytDlp.parentFile?.deleteRecursively()
                    installYtDlp()
                    saved.edit().putLong(VERSION, version).commit()
                }
                YoutubeDL.getInstance().init(context)
                FFmpeg.getInstance().init(context)
                ffmpegLibs = libs.dir()
                ready = true
            }
        }
    }

    private fun installYtDlp() {
        ytDlp.parentFile?.mkdirs()
        context.resources.openRawResource(R.raw.ytdlp).use { input ->
            ytDlp.outputStream().use { output -> input.copyTo(output) }
        }
        ytDlp.setExecutable(true)
    }

    private companion object {
        const val PREFS = "programs"
        const val VERSION = "versionCode"
        const val PACKAGES = "youtubedl-android/packages"
    }
}
