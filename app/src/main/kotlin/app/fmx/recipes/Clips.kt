package app.fmx.recipes

import app.fmx.tools.HwAccel
import app.fmx.tools.Input
import app.fmx.tools.MediaInfo
import app.fmx.tools.Options
import app.fmx.tools.Quality
import app.fmx.tools.VideoEncoder

private const val BITS_PER_MB = 8.0 * 1024.0 * 1024.0
private const val CONTAINER_HEADROOM = 0.96
private const val COMPRESS_AUDIO_BPS = 128_000.0
private const val MIN_VIDEO_BPS = 64_000.0
private const val MIN_TARGET_MB = 1
private const val MAX_TARGET_MB = 100_000

/** Bits a second the picture may take, so the whole file fits the wanted size. */
fun targetVideoBps(
    targetMb: Int,
    durationS: Double,
    hasAudio: Boolean,
): Double? {
    if (durationS <= 0.0) return null
    val totalBps = targetMb.toDouble() * BITS_PER_MB * CONTAINER_HEADROOM / durationS
    val audio = if (hasAudio) COMPRESS_AUDIO_BPS else 0.0
    val video = totalBps - audio
    return if (video >= MIN_VIDEO_BPS) video else null
}

/** A third of the file, in whole MiB, at least one. */
fun suggestedTargetMb(
    sizeBytes: Long,
    info: MediaInfo,
): Int {
    val third = (sizeBytes / (1024 * 1024) / 3).toInt()
    return maxOf(1, third)
}

internal fun compress(
    input: Input,
    output: String,
    opts: Options,
): Plan {
    val duration = input.info.duration ?: throw PlanException(PlanError.UnknownDuration)
    val target = opts.targetSizeMb.coerceIn(MIN_TARGET_MB, MAX_TARGET_MB)
    val bps =
        targetVideoBps(target, duration, input.info.hasAudio)
            ?: throw PlanException(PlanError.TargetTooSmall)
    var args = Args.base().input(input.path)
    val filters = mutableListOf<String>()
    evenFilter(input.info)?.let { filters.add(it) }
    opts.resolution.maxHeight()?.let { filters.add(scaleFilter(it)) }
    if (filters.isNotEmpty()) args = args.flag("-vf", filters.joinToString(","))

    fun rate(factor: Double): String = (bps * factor).toLong().toString()
    return args
        .extend(
            listOf(
                "-c:v",
                "libx264",
                "-preset",
                "faster",
                "-pix_fmt",
                "yuv420p",
                "-b:v",
                rate(1.0),
                "-maxrate",
                rate(1.3),
                "-bufsize",
                rate(2.0),
                "-c:a",
                "aac",
                "-b:a",
                "128k",
                "-movflags",
                "+faststart",
            ),
        ).output(output)
        .expect(duration)
}

/**
 * The phone's own encoder, for a quick encode that is larger for the same quality.
 * A chosen bitrate wins; otherwise the size and the frame rate decide it.
 */
internal fun mediaCodecFlags(
    opts: Options,
    info: MediaInfo,
    encoder: VideoEncoder,
): List<String>? {
    if (opts.video.hw != HwAccel.MediaCodec) return null
    val name =
        when (encoder) {
            VideoEncoder.H264 -> "h264_mediacodec"
            VideoEncoder.H265 -> "hevc_mediacodec"
            else -> return null
        }
    val bps =
        opts.video.bitrateKbps
            ?.times(1000)
            ?.toLong() ?: run {
            val width = info.width ?: return null
            val height = info.height ?: return null
            val fps = info.fps ?: 30.0
            val share =
                when (opts.quality) {
                    Quality.High -> 0.15
                    Quality.Medium -> 0.10
                    Quality.Low -> 0.06
                }
            (width.toDouble() * height.toDouble() * fps * share).toLong()
        }
    return listOf("-c:v", name, "-b:v", bps.toString(), "-pix_fmt", "nv12")
}
