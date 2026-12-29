package app.fmx.recipes

import app.fmx.tools.Edit
import app.fmx.tools.FrameMode
import app.fmx.tools.Input
import app.fmx.tools.Options
import app.fmx.tools.Tool
import java.util.Locale

private const val MIN_SPLIT_SECS = 1.0
private const val MAX_SPLIT_PARTS = 999
private const val MIN_FRAME_INTERVAL_S = 0.1
private const val MAX_FRAME_INTERVAL_S = 3600.0

/** The tools that change one file, in the PC's order. */
internal fun simple(
    tool: Tool.Simple,
    inputs: List<Input>,
    output: String,
    opts: Options,
): Plan =
    when (tool) {
        Tool.Simple.Compress -> compress(withVideo(single(inputs)), output, opts)
        Tool.Simple.Trim -> trim(single(inputs), output, opts)
        Tool.Simple.Split -> split(single(inputs), output, opts)
        Tool.Simple.Crop -> crop(single(inputs), output, opts)
        Tool.Simple.Rotate -> rotate(single(inputs), output, opts)
        Tool.Simple.Speed -> speed(single(inputs), output, opts)
        Tool.Simple.Delogo -> delogo(single(inputs), output, opts)
        Tool.Simple.AddSubtitles -> addSubtitles(single(inputs), output, opts)
        Tool.Simple.ExtractSubtitles -> extractSubtitles(single(inputs), output)
        Tool.Simple.ExtractFrames -> extractFrames(single(inputs), output, opts)
        Tool.Simple.Volume -> volume(single(inputs), output, opts)
        Tool.Simple.Normalize -> normalize(single(inputs), output)
        Tool.Simple.Repair -> repair(single(inputs), output)
        Tool.Simple.RemoveAudio -> removeAudio(single(inputs), output)
        Tool.Simple.Mux -> mux(inputs, output)
        Tool.Simple.JoinVideo, Tool.Simple.Slideshow, Tool.Simple.JoinAudio, Tool.Simple.AudioMix, Tool.Simple.VideoMix ->
            joins(tool, inputs, output, opts)
        Tool.Simple.EditTags -> editTags(single(inputs), output, opts)
        Tool.Simple.JoinImages -> joinImages(inputs, output, opts)
        Tool.Simple.RemoveImageMetadata -> removeImageMetadata(inputs, output, opts)
        else -> effects(tool, single(inputs), output, opts)
    }

private fun removeAudio(
    input: Input,
    output: String,
): Plan {
    val video = withVideo(input)
    return copiedTracks(Args.base().input(video.path), video, output)
        .flag("-map", "-0:a?")
        .output(output)
        .expect(video.info.duration)
}

private fun mux(
    inputs: List<Input>,
    output: String,
): Plan {
    if (inputs.size != 2) throw PlanException(PlanError.WrongInputCount)
    val video = withVideo(inputs[0])
    val audio = withAudio(inputs[1])
    return Args
        .base()
        .input(video.path)
        .input(audio.path)
        .flag("-map", "0:v:0")
        .flag("-map", "1:a:0")
        .flag("-c", "copy")
        .switch("-shortest")
        .output(output)
        .expect(shortest(inputs))
}

private fun rotate(
    input: Input,
    output: String,
    opts: Options,
): Plan {
    val video = withVideo(input)
    val filter = opts.orientation.videoFilter() ?: throw PlanException(PlanError.NoRotation)
    return withVideoFilter(video, output, opts, filter)
}

private fun crop(
    input: Input,
    output: String,
    opts: Options,
): Plan {
    val video = withVideo(input)
    val rect = opts.edit.crop ?: throw PlanException(PlanError.NoCropArea)
    checkRect(rect, video.info)
    return Args
        .base()
        .input(video.path)
        .extend(videoEncode(sameFormat(video.path), opts, Edit(), video.info, listOf(cropFilter(rect))))
        .output(output)
        .expect(video.info.duration)
}

private fun delogo(
    input: Input,
    output: String,
    opts: Options,
): Plan {
    val video = withVideo(input)
    val rect = opts.delogo
    checkRect(rect, video.info)
    // delogo needs a one-pixel border of real picture around the band.
    val x = maxOf(rect.x, 1)
    val y = maxOf(rect.y, 1)
    val w =
        minOf(
            rect.w,
            video.info.width
                ?.minus(x + 1)
                ?.coerceAtLeast(0) ?: rect.w,
        )
    val h =
        minOf(
            rect.h,
            video.info.height
                ?.minus(y + 1)
                ?.coerceAtLeast(0) ?: rect.h,
        )
    return withVideoFilter(video, output, opts, "delogo=x=$x:y=$y:w=$w:h=$h")
}

private fun addSubtitles(
    input: Input,
    output: String,
    opts: Options,
): Plan {
    val video = withVideo(input)
    val subs = opts.edit.subtitle ?: throw PlanException(PlanError.NoSubtitleFile)
    // Matroska stores SRT, ASS and WebVTT tracks as they are.
    val args = Args.base().input(video.path).input(subs)
    return copiedTracks(args, video, output)
        .flag("-map", "1:0")
        .output(output)
        .expect(video.info.duration)
}

private fun extractSubtitles(
    input: Input,
    output: String,
): Plan {
    if (!input.info.hasSubtitles) throw PlanException(PlanError.NoSubtitleStream)
    return Args
        .base()
        .input(input.path)
        .flag("-map", "0:s:0")
        .flag("-c:s", "srt")
        .output(output)
        .expect(input.info.duration)
}

private fun split(
    input: Input,
    output: String,
    opts: Options,
): Plan {
    val duration = input.info.duration ?: throw PlanException(PlanError.UnknownDuration)
    val segment =
        (
            if (opts.splitByParts) {
                duration / opts.splitParts.coerceIn(2, MAX_SPLIT_PARTS).toDouble()
            } else {
                opts.splitSecs.toDouble()
            }
        ).coerceAtLeast(MIN_SPLIT_SECS)
    val pattern = output.trimEnd('/') + "/part_%03d." + copyContainerExt(input.path)
    return copiedTracks(Args.base().input(input.path), input, pattern)
        .flag("-f", "segment")
        .flag("-segment_time", fixed(segment, 3))
        .flag("-reset_timestamps", "1")
        .output(pattern)
        .expect(duration)
}

private fun speed(
    input: Input,
    output: String,
    opts: Options,
): Plan {
    val factor = opts.speed.toDouble().coerceIn(MIN_SPEED, MAX_SPEED)
    var args = Args.base().input(input.path)
    if (input.info.hasAudio) args = args.flag("-filter:a", atempoChain(factor))
    if (input.info.hasVideo) {
        val setpts = "setpts=PTS/${plain(factor)}"
        // The atempo filter above is the only audio filter allowed on this stream.
        val noGain = opts.copy(audio = opts.audio.copy(volumeDb = 0f))
        args =
            args.extend(
                videoEncode(
                    sameFormat(input.path),
                    noGain,
                    Edit(),
                    input.info,
                    listOf(setpts),
                ),
            )
    }
    return args.output(output).expect(input.info.duration?.let { it / factor })
}

private fun repair(
    input: Input,
    output: String,
): Plan {
    val args =
        Args
            .base()
            .flag("-fflags", "+genpts+discardcorrupt")
            .flag("-err_detect", "ignore_err")
            .input(input.path)
    return copiedTracks(args, input, output)
        .output(output)
        .expect(input.info.duration)
}

private fun extractFrames(
    input: Input,
    output: String,
    opts: Options,
): Plan {
    val ext = opts.frameFormat.ext
    val quality = listOf("-q:v", "2")
    if (opts.frameMode == FrameMode.Times) {
        // One input per moment, each seeked straight to it: fast and exact.
        val duration = input.info.duration ?: Double.POSITIVE_INFINITY
        val times = opts.frameTimes.filter { it < duration }
        if (times.isEmpty()) throw PlanException(PlanError.NoFrameTimes)
        var args = Args.base()
        times.forEach { args = args.flag("-ss", fixed(it, 3)).input(input.path) }
        times.forEachIndexed { i, t ->
            args =
                args
                    .flag("-map", "$i:v:0")
                    .flag("-frames:v", "1")
                    .extend(quality)
                    .outputMore(output.trimEnd('/') + "/frame_${timeName(t)}.$ext")
        }
        return args.outputDone()
    }
    var args = Args.base()
    var expected = input.info.duration
    if (opts.edit.trimStart.isNotBlank() || opts.edit.trimEnd.isNotBlank()) {
        val (start, end) = trimWindow(opts.edit, input.info.duration)
        args = args.flag("-ss", fixed(start, 3))
        if (end != null) args = args.flag("-t", fixed(end - start, 3))
        expected = (end ?: expected)?.let { it - start }
    }
    args = args.input(input.path)
    args =
        if (opts.frameMode == FrameMode.All) {
            args.flag("-fps_mode", "passthrough")
        } else {
            val interval = opts.frameIntervalS.toDouble().coerceIn(MIN_FRAME_INTERVAL_S, MAX_FRAME_INTERVAL_S)
            args.flag("-vf", "fps=1/${plain(interval)}")
        }
    return args
        .extend(quality)
        .output(output.trimEnd('/') + "/frame_%05d.$ext")
        .expect(expected)
}

/** A moment as a file-name part that sorts in order: `00m10.500s`, `1h02m05.000s`. */
internal fun timeName(secs: Double): String {
    val millis = Math.round(secs.coerceAtLeast(0.0) * 1000.0)
    val s = millis / 1000
    val ms = millis % 1000
    val minutes = String.format(Locale.ROOT, "%02dm%02d.%03ds", s / 60 % 60, s % 60, ms)
    return if (s >= 3600) "${s / 3600}h$minutes" else minutes
}
