package app.fmx.run

import app.fmx.recipes.Plan
import app.fmx.tools.MediaInfo

/**
 * The PC gives FFmpeg a memory limit; Android cannot. So the app decides
 * beforehand whether the work fits, and refuses with a reason instead of dying.
 */
fun fitsInMemory(
    plan: Plan,
    info: MediaInfo,
): Boolean {
    val limit = plan.memoryLimit ?: return true
    val secs = info.duration ?: return false
    val needed =
        if (info.hasVideo) {
            val width = info.width ?: return false
            val height = info.height ?: return false
            width.toDouble() * height.toDouble() * 1.5 * (info.fps ?: 30.0) * secs
        } else {
            8.0 * 48_000 * 2 * secs
        }
    return needed < limit
}
