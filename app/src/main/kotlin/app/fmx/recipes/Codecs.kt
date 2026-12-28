package app.fmx.recipes

import app.fmx.tools.AudioFormat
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

internal fun audioRate(
    opts: Options,
    high: String,
    medium: String,
    low: String,
): String {
    val wanted = opts.audio.bitrateKbps
    return if (wanted != null) "${wanted.coerceIn(8, MAX_AUDIO_KBPS)}k" else opts.quality.pick(high, medium, low)
}

private fun encoderRates(encoder: String): List<Int> =
    when (encoder) {
        "libopus" -> listOf(8_000, 12_000, 16_000, 24_000, 48_000)
        "libmp3lame" -> listOf(8_000, 11_025, 12_000, 16_000, 22_050, 24_000, 32_000, 44_100, 48_000)
        "mp2", "ac3" -> listOf(32_000, 44_100, 48_000)
        "wmav2" -> listOf(8_000, 11_025, 16_000, 22_050, 32_000, 44_100, 48_000)
        "libopencore_amrnb" -> listOf(8_000)
        else -> emptyList()
    }

internal fun fittingRate(
    encoder: String,
    wanted: Int,
): Int {
    val rates = encoderRates(encoder)
    return rates.firstOrNull { it >= wanted } ?: rates.lastOrNull() ?: wanted
}

internal fun audioTail(
    codec: List<String>,
    opts: Options,
): List<String> {
    val encoder = codec.getOrNull(1) ?: ""
    val out = mutableListOf<String>()
    val sampleRate = opts.audio.sampleRate
    if (sampleRate != null && codec.none { it == "-ar" }) {
        out.addAll(listOf("-ar", fittingRate(encoder, sampleRate).toString()))
    }
    opts.audio.channels
        .count()
        ?.let { out.addAll(listOf("-ac", it.toString())) }
    val gain = opts.audio.volumeDb.coerceIn(-MAX_VOLUME_DB, MAX_VOLUME_DB)
    if (kotlin.math.abs(gain) >= 0.1f) out.addAll(listOf("-af", "volume=${fixed(gain.toDouble(), 1)}dB"))
    return out
}

internal fun audioCodecForVideo(
    format: VideoFormat,
    opts: Options,
): List<String> {
    val br = audioRate(opts, "192k", "160k", "128k")
    val out =
        when (format) {
            VideoFormat.Gif, VideoFormat.Webp -> return listOf("-an")
            VideoFormat.Webm -> listOf("-c:a", "libopus", "-b:a", audioRate(opts, "160k", "128k", "96k"))
            VideoFormat.Avi -> listOf("-c:a", "libmp3lame", "-b:a", br)
            VideoFormat.Swf -> listOf("-c:a", "libmp3lame", "-b:a", br, "-ar", "44100")
            VideoFormat.Wmv -> listOf("-c:a", "wmav2", "-b:a", br)
            VideoFormat.Mpg -> listOf("-c:a", "mp2", "-b:a", audioRate(opts, "256k", "192k", "160k"))
            VideoFormat.Vob -> listOf("-c:a", "ac3", "-b:a", audioRate(opts, "384k", "256k", "192k"))
            VideoFormat.Ogv -> listOf("-c:a", "libvorbis", "-q:a", opts.quality.pick("7", "5", "3"))
            VideoFormat.ThreeGp -> listOf("-c:a", "aac", "-b:a", audioRate(opts, "96k", "96k", "64k"), "-ac", "1")
            else -> listOf("-c:a", "aac", "-b:a", br)
        }
    return out + audioTail(out, opts)
}

internal fun audioCodec(
    format: AudioFormat,
    opts: Options,
): List<String> {
    val br = audioRate(opts, "256k", "192k", "128k")
    val out =
        when (format) {
            AudioFormat.Mp3 -> listOf("-c:a", "libmp3lame", "-b:a", audioRate(opts, "320k", "192k", "128k"))
            AudioFormat.Aac, AudioFormat.M4a, AudioFormat.Mka -> listOf("-c:a", "aac", "-b:a", br)
            AudioFormat.M4r -> listOf("-c:a", "aac", "-b:a", br, "-f", "ipod")
            AudioFormat.Flac -> listOf("-c:a", "flac")
            AudioFormat.Wav -> listOf("-c:a", "pcm_s16le")
            AudioFormat.Aiff, AudioFormat.Caf, AudioFormat.Au -> listOf("-c:a", "pcm_s16be")
            AudioFormat.Alac -> listOf("-c:a", "alac")
            AudioFormat.Wv -> listOf("-c:a", "wavpack")
            AudioFormat.Ogg -> listOf("-c:a", "libvorbis", "-q:a", opts.quality.pick("8", "6", "4"))
            AudioFormat.Opus -> listOf("-c:a", "libopus", "-b:a", audioRate(opts, "160k", "128k", "96k"))
            AudioFormat.Wma -> listOf("-c:a", "wmav2", "-b:a", br)
            AudioFormat.Ac3 -> listOf("-c:a", "ac3", "-b:a", audioRate(opts, "448k", "384k", "256k"))
            AudioFormat.Mp2 -> listOf("-c:a", "mp2", "-b:a", br)
            AudioFormat.Mmf -> listOf("-c:a", "adpcm_yamaha", "-ar", "22050", "-ac", "1")
            AudioFormat.Amr -> listOf("-c:a", "libopencore_amrnb", "-ar", "8000", "-ac", "1", "-b:a", "12.2k")
        }
    return out + audioTail(out, opts)
}
