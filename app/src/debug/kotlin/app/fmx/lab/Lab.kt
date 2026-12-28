package app.fmx.lab

import android.system.Os
import android.system.OsConstants
import app.fmx.run.ProcessRunner
import app.fmx.run.Programs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

/** The five checks of GATE A, run by hand on a phone. */
class Lab(
    private val programs: Programs,
    private val work: File,
) {
    private val runner =
        ProcessRunner(work, Dispatchers.IO, kill = { pid ->
            Os.kill(pid, OsConstants.SIGKILL)
        })

    private data class Ran(
        val code: Int,
        val error: String,
        val lines: String,
    )

    suspend fun convert(): String {
        val out = File(work, "convert.mp4")
        return say(out, run(programs.ffmpeg.path, "-y", "-f", "lavfi", "-i", SOURCE, "-c:v", "libx264", out.path))
    }

    suspend fun hardware(): String {
        val out = File(work, "hardware.mp4")
        val ran =
            run(
                programs.ffmpeg.path,
                "-y",
                "-f",
                "lavfi",
                "-i",
                SOURCE,
                "-c:v",
                "h264_mediacodec",
                "-b:v",
                "8M",
                out.path,
            )
        return say(out, ran)
    }

    suspend fun stop(): String {
        val out = File(work, "stopped.mp4")
        val before = countFfmpeg()
        val finished =
            withTimeoutOrNull(3_000) {
                run(programs.ffmpeg.path, "-y", "-f", "lavfi", "-i", LONG, "-c:v", "libx264", out.path)
            }
        if (finished != null) return "it ended by itself before 3 s: ${finished.error}"
        return "stopped after 3 s, ${countFfmpeg() - before} ffmpeg left running"
    }

    suspend fun download(url: String): String {
        val dir = File(work, "download").apply { mkdirs() }
        val ran =
            run(
                programs.python.path,
                programs.ytDlp.path,
                "--js-runtimes",
                "quickjs:" + programs.quickJs.path,
                "--no-cache-dir",
                "--ffmpeg-location",
                programs.ffmpeg.path,
                "-o",
                File(dir, "%(title)s.%(ext)s").path,
                url,
            )
        val files = dir.listFiles()?.size ?: 0
        return if (ran.code == 0 && files > 0) "worked, $files files" else "failed: ${ran.error}"
    }

    private suspend fun run(vararg command: String): Ran {
        val lines = mutableListOf<String>()
        val result = runner.run(command.toList(), programs.environment) { lines.add(it) }
        return Ran(result.exitCode, result.errorTail, lines.takeLast(3).joinToString(" / "))
    }

    private fun say(
        out: File,
        ran: Ran,
    ): String {
        val size = if (out.exists()) out.length() else 0L
        return if (ran.code == 0 && size > 0) "worked, $size bytes" else "failed: ${ran.error}"
    }

    private fun countFfmpeg(): Int =
        File("/proc").list()?.count { name ->
            val pid = name.toIntOrNull()
            pid != null &&
                runCatching { File("/proc/$pid/cmdline").readText() }.getOrNull()?.contains("ffmpeg") == true
        } ?: 0

    private companion object {
        const val SOURCE = "testsrc=d=10:size=1920x1080:rate=30"
        const val LONG = "testsrc=d=600:size=1920x1080:rate=30"
    }
}
