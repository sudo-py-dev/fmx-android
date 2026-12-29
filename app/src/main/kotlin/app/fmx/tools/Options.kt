package app.fmx.tools

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNamingStrategy

enum class Quality { High, Medium, Low }

enum class Resolution { Original, P2160, P1440, P1080, P720, P480, P360, P240 }

enum class Rotation { Clockwise, CounterClockwise, UpsideDown, FlipHorizontal, FlipVertical }

enum class Channels { Original, Mono, Stereo }

enum class Corner { TopLeft, TopRight, BottomLeft, BottomRight, Center }

enum class MixLayout { SideBySide, TopBottom, PictureInPicture }

enum class JoinLayout { Vertical, Horizontal, Grid2, Grid3, Featured }

enum class SlideTransition { Cut, Fade, SlideLeft, SlideRight, SlideUp, SlideDown, Random }

enum class FrameMode { Interval, All, Times }

enum class CollageFrame { Rectangle, Square, Rounded, Circle }

enum class VideoEncoder { Auto, H264, H265, Av1, Vp9, Legacy }

enum class TagScope { File, Stream, Both }

/** The PC's four, plus the phone's own encoder. */
enum class HwAccel { Off, Nvenc, Qsv, Vaapi, MediaCodec }

@Serializable
data class Rect(
    val x: Int = 0,
    val y: Int = 0,
    val w: Int = 0,
    val h: Int = 0,
)

@Serializable
data class Orientation(
    val turns: Int = 0,
    val mirror: Boolean = false,
)

@Serializable
data class VideoSettings(
    val encoder: VideoEncoder = VideoEncoder.Auto,
    val hw: HwAccel = HwAccel.Off,
    val bitrateKbps: Int? = null,
    val fps: Int? = null,
    val hwDecode: Boolean = false,
)

@Serializable
data class AudioSettings(
    val bitrateKbps: Int? = null,
    val sampleRate: Int? = null,
    val channels: Channels = Channels.Original,
    val volumeDb: Float = 0f,
)

@Serializable
data class Edit(
    val trimStart: String = "",
    val trimEnd: String = "",
    val crop: Rect? = null,
    val rotation: Rotation? = null,
    val subtitle: String? = null,
    val watermark: String? = null,
    val watermarkCorner: Corner? = null,
)

@Serializable
data class TagField(
    val key: String = "",
    val value: String = "",
)

@Serializable
data class MediaToolOptions(
    val fadeInS: Float = 1f,
    val fadeOutS: Float = 1f,
    val denoiseStrength: Float = 4f,
    val sharpenStrength: Float = 0.8f,
    val noiseReductionDb: Float = 12f,
    val vocalReductionPercent: Float = 100f,
    val silenceThresholdDb: Float = -45f,
    val silenceDurationS: Float = 0.3f,
    val sheetColumns: Int = 4,
    val sheetRows: Int = 3,
    val thumbnailWidth: Int = 240,
    val spectrum: Boolean = false,
    val tagFormat: AudioFormat = AudioFormat.Mp3,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val cover: String? = null,
    val removeCover: Boolean = false,
    val tagExplicit: Boolean = false,
    val tagWrite: List<Boolean> = listOf(false, false, false),
    val tagScopes: List<TagScope> = listOf(TagScope.File, TagScope.File, TagScope.File),
    val extraTags: List<TagField> = emptyList(),
)

@Serializable
data class CollagePhotoEdit(
    val zoom: Float = 1f,
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    val turns: Int = 0,
    val angle: Float = 0f,
)

/** Everything a recipe may look at. The names and defaults are the PC's `options.rs`. */
@Serializable
data class Options(
    val mediaTools: MediaToolOptions = MediaToolOptions(),
    val slideDuration: Float = 4f,
    val slideTransition: SlideTransition = SlideTransition.Fade,
    val slideTransitionDuration: Float = 1f,
    val slideRandomSeed: ULong = 0u,
    val quality: Quality = Quality.Medium,
    val resolution: Resolution = Resolution.Original,
    val video: VideoSettings = VideoSettings(),
    val audio: AudioSettings = AudioSettings(),
    val edit: Edit = Edit(),
    val streamCopy: Boolean = true,
    val targetSizeMb: Int = 25,
    val frameIntervalS: Float = 1f,
    val frameFormat: ImageFormat = ImageFormat.Jpeg,
    val frameMode: FrameMode = FrameMode.Interval,
    val frameTimes: List<Double> = emptyList(),
    val orientation: Orientation = Orientation(),
    val speed: Float = 1.5f,
    val joinAudioFormat: AudioFormat = AudioFormat.Mp3,
    val imageMaxSide: Int? = null,
    val grayscale: Boolean = false,
    val imageRotation: Rotation? = null,
    val splitByParts: Boolean = false,
    val splitSecs: Float = 60f,
    val splitParts: Int = 2,
    val delogo: Rect = Rect(x = 0, y = 0, w = 320, h = 180),
    val mixLayout: MixLayout = MixLayout.SideBySide,
    val joinLayout: JoinLayout = JoinLayout.Grid2,
    val collageSize: Int = 2048,
    val collageGap: Int = 16,
    val collageCrop: Boolean = true,
    val collageFrame: CollageFrame = CollageFrame.Rectangle,
    val collagePhotos: Map<String, CollagePhotoEdit> = emptyMap(),
    val nameTag: String = "",
)

/** The one way options are read: the PC's snake_case names, and unknown keys are the PC's business. */
val OptionsJson: Json =
    Json {
        namingStrategy = JsonNamingStrategy.SnakeCase
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }
