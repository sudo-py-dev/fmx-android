package app.fmx.recipes

import app.fmx.tools.Input
import app.fmx.tools.Options
import app.fmx.tools.Tool

/** What a conversion needs, and what to expect of it. */
data class Plan(
    val args: List<String>,
    val expectedSecs: Double?,
    val memoryLimit: Long? = null,
)

enum class PlanError {
    WrongInputCount,
    NoVideoStream,
    NoAudioStream,
    BadTimestamp,
    EmptyTrimWindow,
    UnknownDuration,
    TargetTooSmall,
    InvalidRect,
    NoCropArea,
    NoTracks,
    NoSubtitleFile,
    NoSubtitleStream,
    UnsupportedTool,
    InvalidValue,
    NoFrameTimes,
    NoRotation,
}

class PlanException(
    val error: PlanError,
) : Exception(error.name)

/** Turns a tool, its files and the options into FFmpeg arguments. Pure: no Android, no clock, no thread. */
fun buildPlan(
    tool: Tool,
    inputs: List<Input>,
    output: String,
    options: Options,
    fontsDir: String? = null,
): Plan = throw PlanException(PlanError.UnsupportedTool)
