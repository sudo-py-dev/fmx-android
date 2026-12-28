package app.fmx.run

import android.content.Context
import android.system.Os
import android.system.OsConstants
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class FfmpegDeviceTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val work = File(context.cacheDir, "device-test").apply { mkdirs() }
    private val programs = Programs(context, Dispatchers.IO)
    private val runner =
        ProcessRunner(context.cacheDir, Dispatchers.IO, kill = { pid ->
            Os.kill(pid, OsConstants.SIGKILL)
        })

    @Before
    fun setUp() =
        runBlocking {
            programs.prepare()
        }

    private data class Ran(
        val code: Int,
        val lines: String,
        val error: String,
    )

    private suspend fun run(vararg command: String): Ran {
        val lines = mutableListOf<String>()
        val result = runner.run(command.toList(), programs.environment) { lines.add(it) }
        return Ran(result.exitCode, lines.joinToString("\n"), result.errorTail)
    }

    @Test
    fun ffmpegMakesAVideo() =
        runBlocking {
            val out = File(work, "made.mp4")
            val ran = run(programs.ffmpeg.path, "-y", "-f", "lavfi", "-i", "testsrc=d=2", "-c:v", "libx264", out.path)
            assertEquals(ran.error, 0, ran.code)
            assertTrue("the file is too small", out.length() > 1024)
        }

    @Test
    fun ffprobeReadsIt() =
        runBlocking {
            val out = File(work, "probe.mp4")
            run(programs.ffmpeg.path, "-y", "-f", "lavfi", "-i", "testsrc=d=1", "-c:v", "libx264", out.path)
            val ran = run(programs.ffprobe.path, "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", out.path)
            assertEquals(ran.error, 0, ran.code)
            assertTrue("no duration in ${ran.lines}", ran.lines.contains("."))
        }

    @Test
    fun ytDlpSaysTheVersionWeBrought() =
        runBlocking {
            val ran = run(programs.python.path, programs.ytDlp.path, "--version")
            assertEquals(ran.error, 0, ran.code)
            assertTrue("wrong version: ${ran.lines}", ran.lines.contains("2026.12.12"))
        }

    @Test
    fun anOldYtDlpIsReplacedAfterAnUpdate() =
        runBlocking {
            programs.ytDlp.parentFile?.mkdirs()
            programs.ytDlp.writeText("not yt-dlp")
            context
                .getSharedPreferences("programs", Context.MODE_PRIVATE)
                .edit()
                .putLong("versionCode", 0L)
                .commit()

            Programs(context, Dispatchers.IO).prepare()

            assertTrue("the old file stayed", !programs.ytDlp.readText().contains("not yt-dlp"))
            val ran = run(programs.python.path, programs.ytDlp.path, "--version")
            assertEquals(ran.error, 0, ran.code)
        }

    @Test
    fun everyEncoderIsThere() =
        runBlocking {
            val ran = run(programs.ffmpeg.path, "-hide_banner", "-encoders")
            assertEquals(ran.error, 0, ran.code)
            val wanted =
                listOf(
                    "libx264",
                    "libx265",
                    "libvpx-vp9",
                    "libaom-av1",
                    "libmp3lame",
                    "libopus",
                    "libvorbis",
                    "libtheora",
                    "libwebp_anim",
                    "libopencore_amrnb",
                    "h264_mediacodec",
                )
            val missing = wanted.filterNot { ran.lines.contains(it) }
            assertTrue("missing: $missing", missing.isEmpty())
        }
}
