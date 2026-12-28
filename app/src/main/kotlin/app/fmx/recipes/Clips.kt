package app.fmx.recipes

import app.fmx.tools.Edit
import app.fmx.tools.HwAccel
import app.fmx.tools.Input
import app.fmx.tools.MediaInfo
import app.fmx.tools.Options
import app.fmx.tools.Orientation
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

/** The shortest input, which is where a muxed result ends. */
internal fun shortest(inputs: List<Input>): Double? = inputs.mapNotNull { it.info.duration }.minOrNull()

/** The container to re-encode into when an operation keeps the input's format. */
internal fun sameFormat(path: String): app.fmx.tools.VideoFormat {
    val ext = path.substringAfterLast('.', "").lowercase()
    val found =
        app.fmx.tools.VideoFormat.entries
            .firstOrNull { it.ext == ext }
    return if (found != null && !found.isAnimation()) found else app.fmx.tools.VideoFormat.Mp4
}

/** A container FFmpeg can mux for this input, for copy-only tools. */
internal fun copyContainerExt(path: String): String {
    val ext = path.substringAfterLast('.', "").lowercase()
    val known =
        app.fmx.tools.AudioFormat.entries
            .map { it.ext } +
            app.fmx.tools.VideoFormat.entries
                .map { it.ext }
    return if (ext in known) ext else "mkv"
}

/** Copies every track, and drops the data tracks a phone adds that no container takes. */
internal fun copiedTracks(
    args: Args,
    input: Input,
    output: String,
): Args {
    var out =
        args
            .flag("-map", "0")
            .flag("-map", "-0:d?")
            .switch("-ignore_unknown")
            .flag("-c", "copy")
    if (output.substringAfterLast('.', "").lowercase() != "mkv") return out
    // Matroska has no place for the subtitles of MP4, so they become SRT.
    var n = 0
    input.info.streams.forEach { stream ->
        if (stream.kind == "subtitle") {
            if (stream.codec == "mov_text") out = out.flag("-c:s:$n", "srt")
            n++
        }
    }
    return out
}

/** FFmpeg's filters for a turn and a mirror, or null when nothing changes. */
fun Orientation.videoFilter(): String? {
    val turn =
        when (((turns % 4) + 4) % 4) {
            1 -> "transpose=1"
            2 -> "hflip,vflip"
            3 -> "transpose=2"
            else -> null
        }
    val filters = listOfNotNull(if (mirror) "hflip" else null, turn)
    return if (filters.isEmpty()) null else filters.joinToString(",")
}

internal fun trim(
    input: Input,
    output: String,
    opts: Options,
): Plan {
    val (start, end) = trimWindow(opts.edit, input.info.duration)
    var args = Args.base().flag("-ss", fixed(start, 3))
    if (end != null) args = args.flag("-to", fixed(end, 3))
    args = args.input(input.path)
    args =
        if (opts.streamCopy) {
            copiedTracks(args, input, output).flag("-avoid_negative_ts", "make_zero")
        } else if (input.info.hasVideo) {
            args.extend(videoEncode(sameFormat(input.path), opts, Edit(), input.info))
        } else {
            args
        }
    val expected = (end ?: input.info.duration)?.let { it - start }
    return args.output(output).expect(expected)
}

/** Encodes a video again, in its own format, through one more filter. */
internal fun withVideoFilter(
    input: Input,
    output: String,
    opts: Options,
    filter: String,
): Plan =
    Args
        .base()
        .input(input.path)
        .extend(videoEncode(sameFormat(input.path), opts, Edit(), input.info, listOf(filter)))
        .output(output)
        .expect(input.info.duration)
