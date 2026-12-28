package app.fmx.tools

data class StreamInfo(
    val index: Int,
    val kind: String,
    val codec: String?,
    val language: String?,
    val isCover: Boolean,
)

/** What FFprobe says about a file. */
data class MediaInfo(
    val duration: Double?,
    val hasVideo: Boolean,
    val hasAudio: Boolean,
    val width: Int?,
    val height: Int?,
    val fps: Double?,
    val hasSubtitles: Boolean,
    val sampleRate: Int?,
    val streams: List<StreamInfo> = emptyList(),
    val tags: Map<String, String> = emptyMap(),
)

data class Input(
    val path: String,
    val info: MediaInfo,
)
