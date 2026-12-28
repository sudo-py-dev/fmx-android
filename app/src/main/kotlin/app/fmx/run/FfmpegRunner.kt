package app.fmx.run

import app.fmx.recipes.Plan
import java.io.File

/**
 * Runs FFmpeg with `-progress pipe:1` and turns its report into a share of the
 * work. FFmpeg writes both `out_time_us` and `out_time_ms` in microseconds.
 */
class FfmpegRunner(
    private val runner: ProcessRunner,
    private val programs: Programs,
) {
    suspend fun run(
        plan: Plan,
        workDir: File,
        onProgress: (Float?) -> Unit,
    ): RunResult =
        runner.run(listOf(programs.ffmpeg.path) + plan.args, programs.environment) { line ->
            val share = parseProgress(line, plan.expectedSecs)
            if (share != null) onProgress(share)
        }
}

/** One line of FFmpeg's progress report, as a share of the expected length. */
fun parseProgress(
    line: String,
    expectedSecs: Double?,
): Float? {
    val text = line.trim()
    if (text == "progress=end") return 1f
    val micros =
        when {
            text.startsWith("out_time_us=") -> text.removePrefix("out_time_us=")
            text.startsWith("out_time_ms=") -> text.removePrefix("out_time_ms=")
            else -> return null
        }
    val value = micros.trim().toLongOrNull() ?: return null
    if (value < 0) return null
    val expected = expectedSecs ?: return null
    if (expected <= 0.0) return null
    val done = value / 1_000_000.0 / expected
    return done.coerceIn(0.0, 1.0).toFloat()
}
