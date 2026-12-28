package app.fmx.recipes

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
