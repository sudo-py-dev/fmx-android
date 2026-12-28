package app.fmx.recipes

import app.fmx.tools.Channels
import app.fmx.tools.HwAccel
import app.fmx.tools.MediaInfo
import app.fmx.tools.Options
import app.fmx.tools.Quality
import app.fmx.tools.VideoEncoder
import app.fmx.tools.VideoFormat

internal const val MAX_VIDEO_KBPS = 200_000
internal const val MAX_AUDIO_KBPS = 640
internal const val MAX_VOLUME_DB = 30f

internal fun Quality.pick(
    high: String,
    medium: String,
    low: String,
): String =
    when (this) {
        Quality.High -> high
        Quality.Medium -> medium
        Quality.Low -> low
    }

internal fun Quality.pick(
    high: Int,
    medium: Int,
    low: Int,
): Int =
    when (this) {
        Quality.High -> high
        Quality.Medium -> medium
        Quality.Low -> low
    }

internal fun VideoFormat.isAnimation(): Boolean = this == VideoFormat.Gif || this == VideoFormat.Webp

internal fun VideoFormat.encoderChoices(): List<VideoEncoder> =
    when (this) {
        VideoFormat.Mp4, VideoFormat.Mkv -> listOf(VideoEncoder.Auto, VideoEncoder.H264, VideoEncoder.H265, VideoEncoder.Av1)
        VideoFormat.Mov -> listOf(VideoEncoder.Auto, VideoEncoder.H264, VideoEncoder.H265)
        VideoFormat.Webm -> listOf(VideoEncoder.Auto, VideoEncoder.Vp9, VideoEncoder.Av1)
        else -> listOf(VideoEncoder.Auto)
    }

internal fun VideoFormat.defaultEncoder(): VideoEncoder =
    when (this) {
        VideoFormat.Mp4Hevc -> VideoEncoder.H265
        VideoFormat.Webm -> VideoEncoder.Vp9
        VideoFormat.Mp4, VideoFormat.Mkv, VideoFormat.Mov, VideoFormat.Flv, VideoFormat.Ts, VideoFormat.ThreeGp -> VideoEncoder.H264
        else -> VideoEncoder.Legacy
    }

internal fun VideoFormat.mp4Family(): Boolean =
    when (this) {
        VideoFormat.Mp4, VideoFormat.Mp4Hevc, VideoFormat.Mov, VideoFormat.ThreeGp -> true
        else -> false
    }

internal fun HwAccel.suffix(): String? =
    when (this) {
        HwAccel.Off, HwAccel.MediaCodec -> null
        HwAccel.Nvenc -> "nvenc"
        HwAccel.Qsv -> "qsv"
        HwAccel.Vaapi -> "vaapi"
    }

internal fun Channels.count(): Int? =
    when (this) {
        Channels.Original -> null
        Channels.Mono -> 1
        Channels.Stereo -> 2
    }

internal fun effectiveEncoder(
    format: VideoFormat,
    chosen: VideoEncoder,
): VideoEncoder = if (chosen != VideoEncoder.Auto && format.encoderChoices().contains(chosen)) chosen else format.defaultEncoder()

internal fun hardwareEncoder(
    encoder: VideoEncoder,
    hw: HwAccel,
): String? {
    val family =
        when (encoder) {
            VideoEncoder.H264 -> "h264"
            VideoEncoder.H265 -> "hevc"
            VideoEncoder.Av1 -> "av1"
            else -> return null
        }
    val suffix = hw.suffix() ?: return null
    return "${family}_$suffix"
}

/** Video encoder flags for a container and the output settings. */
internal fun videoCodec(
    format: VideoFormat,
    opts: Options,
    info: MediaInfo? = null,
): List<String> {
    val quality = opts.quality
    val settings = opts.video
    val rate = settings.bitrateKbps?.let { "${it.coerceIn(1, MAX_VIDEO_KBPS)}k" }
    val encoder = effectiveEncoder(format, settings.encoder)

    fun rateOr(qualityFlags: List<String>): List<String> = if (rate != null) listOf("-b:v", rate) else qualityFlags

    val out = mutableListOf<String>()
    val phone = info?.let { mediaCodecFlags(opts, it, encoder) }
    if (phone != null) {
        return phone + if (encoder == VideoEncoder.H265 && format.mp4Family()) listOf("-tag:v", "hvc1") else emptyList()
    }
    val hardware = hardwareEncoder(encoder, settings.hw)
    if (hardware != null) {
        out.addAll(listOf("-c:v", hardware))
        out.addAll(
            when (settings.hw) {
                HwAccel.Nvenc ->
                    rateOr(
                        listOf("-preset", "p4", "-rc", "vbr", "-cq", quality.pick("19", "25", "31"), "-b:v", "0"),
                    )
                HwAccel.Qsv -> rateOr(listOf("-global_quality", quality.pick("20", "25", "30")))
                HwAccel.Vaapi -> rateOr(listOf("-rc_mode", "CQP", "-qp", quality.pick("20", "25", "30")))
                HwAccel.Off, HwAccel.MediaCodec -> emptyList()
            },
        )
    } else {
        out.addAll(softwareVideoCodec(format, encoder, quality, ::rateOr))
    }
    if (encoder == VideoEncoder.H265 && format.mp4Family()) out.addAll(listOf("-tag:v", "hvc1"))
    settings.fps?.let { out.addAll(listOf("-r", it.toString())) }
    return out
}

internal fun softwareVideoCodec(
    format: VideoFormat,
    encoder: VideoEncoder,
    quality: Quality,
    rateOr: (List<String>) -> List<String>,
): List<String> {
    val qscale = quality.pick("2", "5", "9")
    val out =
        when (encoder) {
            VideoEncoder.H264 -> {
                val head = mutableListOf("-c:v", "libx264", "-preset", "faster")
                if (format == VideoFormat.ThreeGp) head.addAll(listOf("-profile:v", "baseline"))
                head.addAll(rateOr(listOf("-crf", quality.pick("18", "23", "28"))))
                head
            }
            VideoEncoder.H265 ->
                mutableListOf("-c:v", "libx265", "-preset", "fast").apply {
                    addAll(rateOr(listOf("-crf", quality.pick("22", "27", "31"))))
                }
            VideoEncoder.Av1 ->
                mutableListOf("-c:v", "libsvtav1", "-preset", "8").apply {
                    addAll(rateOr(listOf("-crf", quality.pick("28", "35", "42"))))
                }
            VideoEncoder.Vp9 ->
                mutableListOf(
                    "-c:v",
                    "libvpx-vp9",
                    "-deadline",
                    "good",
                    "-cpu-used",
                    "4",
                    "-row-mt",
                    "1",
                ).apply {
                    addAll(rateOr(listOf("-b:v", "0", "-crf", quality.pick("24", "32", "40"))))
                }
            VideoEncoder.Auto, VideoEncoder.Legacy -> {
                val codec: String
                val flags: List<String>
                when (format) {
                    VideoFormat.Avi -> {
                        codec = "mpeg4"
                        flags = listOf("-q:v", qscale)
                    }
                    VideoFormat.Wmv -> {
                        codec = "wmv2"
                        flags = listOf("-q:v", qscale)
                    }
                    VideoFormat.Mpg, VideoFormat.Vob -> {
                        codec = "mpeg2video"
                        flags = listOf("-q:v", qscale)
                    }
                    VideoFormat.Ogv -> {
                        codec = "libtheora"
                        flags = listOf("-q:v", quality.pick("9", "7", "5"))
                    }
                    VideoFormat.Swf -> {
                        codec = "flv"
                        flags = listOf("-q:v", qscale)
                    }
                    VideoFormat.Webp -> {
                        codec = "libwebp_anim"
                        flags = listOf("-lossless", "0", "-q:v", quality.pick("85", "75", "60"), "-loop", "0")
                    }
                    VideoFormat.Gif -> {
                        codec = "gif"
                        flags = emptyList()
                    }
                    else -> {
                        codec = "libx264"
                        flags = listOf("-crf", "23")
                    }
                }
                val built = mutableListOf("-c:v", codec)
                if (flags.isNotEmpty()) built.addAll(rateOr(flags))
                return built
            }
        }
    return out + listOf("-pix_fmt", "yuv420p")
}
