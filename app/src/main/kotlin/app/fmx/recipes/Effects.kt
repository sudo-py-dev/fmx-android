package app.fmx.recipes

import app.fmx.tools.Edit
import app.fmx.tools.Input
import app.fmx.tools.MediaToolOptions
import app.fmx.tools.Options
import app.fmx.tools.Tool
import app.fmx.tools.VideoFormat

private const val BUFFER_MEMORY = 1024L * 1024 * 1024

/**
 * The tools that put an effect on a file. Ported from the PC's `media_tools.rs`,
 * without the tag editor and without VAAPI, which a phone does not have.
 */
internal fun effects(
    tool: Tool.Simple,
    input: Input,
    output: String,
    opts: Options,
): Plan {
    val o = opts.mediaTools
    validate(tool, o)
    val duration = input.info.duration
    var args = Args.base()
    val buffers = tool == Tool.Simple.Reverse || tool == Tool.Simple.TrimSilence
    if (buffers) {
        // Avoid reserving a stack per host CPU within the address-space budget.
        args = args.switch("-xerror").flag("-threads", "1").flag("-filter_threads", "1")
    }
    args = args.input(input.path)
    when (tool) {
        Tool.Simple.Reverse, Tool.Simple.Fade -> {
            if (!input.info.hasVideo && !input.info.hasAudio) throw PlanException(PlanError.NoTracks)
            // Explicit maps exclude attached artwork, subtitles and secondary streams.
            args =
                if (input.info.hasVideo) {
                    args.flag("-map", "0:V:0").extend(
                        videoEncode(
                            VideoFormat.Mkv,
                            opts,
                            Edit(),
                            input.info,
                            listOf(fadeFilter(tool, o, duration)),
                        ),
                    )
                } else {
                    args.switch("-vn").flag("-c:a", "flac")
                }
            if (input.info.hasAudio) args = args.flag("-map", "0:a:0").flag("-af", fadeFilter(tool, o, duration, audio = true))
            args = args.flag("-map_chapters", "-1")
        }
        Tool.Simple.Stabilize, Tool.Simple.Denoise, Tool.Simple.Sharpen -> {
            withVideo(input)
            val filter =
                when (tool) {
                    Tool.Simple.Stabilize -> "deshake"
                    Tool.Simple.Denoise -> "hqdn3d=${fixed(o.denoiseStrength.toDouble(), 3)}"
                    else -> "unsharp=5:5:${fixed(o.sharpenStrength.toDouble(), 3)}:5:5:0"
                }
            args =
                args
                    .flag("-map", "0:V:0")
                    .flag("-map", "0:a:0?")
                    .extend(videoEncode(VideoFormat.Mp4, opts, Edit(), input.info, listOf(filter)))
        }
        Tool.Simple.AudioDenoise, Tool.Simple.TrimSilence, Tool.Simple.Karaoke -> {
            withAudio(input)
            val filter =
                when (tool) {
                    Tool.Simple.AudioDenoise -> "afftdn=nr=${fixed(o.noiseReductionDb.toDouble(), 3)}:tn=1"
                    Tool.Simple.TrimSilence -> {
                        val trim =
                            "silenceremove=start_periods=1:start_duration=" +
                                "${fixed(o.silenceDurationS.toDouble(), 3)}:start_threshold=" +
                                "${fixed(o.silenceThresholdDb.toDouble(), 3)}dB:start_silence=" +
                                fixed(o.silenceDurationS.toDouble(), 3)
                        "$trim,areverse,$trim,areverse,asetpts=PTS-STARTPTS"
                    }
                    else -> karaokeFilter(o)
                }
            args =
                args
                    .flag("-map", "0:a:0")
                    .switch("-vn")
                    .flag("-af", filter)
                    .flag("-c:a", "flac")
        }
        Tool.Simple.ThumbnailSheet -> {
            withVideo(input)
            val d = duration?.takeIf { it.isFinite() && it > 0.0 } ?: throw PlanException(PlanError.UnknownDuration)
            val count = o.sheetColumns * o.sheetRows
            val step = d / count.toDouble()
            val width = o.thumbnailWidth
            val height = width * 9 / 16
            val filter =
                "select='gte(t,selected_n*${fixed(step, 9)})',scale=iw*sar:ih,setsar=1," +
                    "scale=$width:$height:force_original_aspect_ratio=decrease," +
                    "pad=$width:$height:(ow-iw)/2:(oh-ih)/2,setsar=1," +
                    "tile=${o.sheetColumns}x${o.sheetRows}:padding=4:margin=4"
            args =
                args
                    .flag("-map", "0:V:0")
                    .flag("-vf", filter)
                    .flag("-frames:v", "1")
                    .switch("-an")
                    .flag("-update", "1")
        }
        Tool.Simple.WaveformVideo -> {
            withAudio(input)
            val visual =
                if (o.spectrum) {
                    "showspectrum=s=1280x720:slide=scroll:mode=combined:color=intensity:fps=30"
                } else {
                    "showwaves=s=1280x720:mode=cline:rate=30:colors=0x3584e4"
                }
            args =
                args
                    .flag("-filter_complex", "[0:a:0]$visual,format=yuv420p[v]")
                    .flag("-map", "[v]")
                    .flag("-map", "0:a:0")
                    .extend(videoCodec(VideoFormat.Mp4, opts, input.info))
                    .extend(audioCodecForVideo(VideoFormat.Mp4, opts))
                    .flag("-movflags", "+faststart")
                    .switch("-shortest")
        }
        else -> throw PlanException(PlanError.UnsupportedTool)
    }
    if (buffers) args = args.flag("-threads", "1")
    val expected = if (tool == Tool.Simple.TrimSilence) null else duration
    val plan = args.output(output).expect(expected)
    // Shared by all buffering filters in this child, both streams and both
    // Trim Silence reversals. Never trust compressed size or duration.
    return if (buffers) plan.copy(memoryLimit = BUFFER_MEMORY) else plan
}

private fun karaokeFilter(o: MediaToolOptions): String {
    // Blend the original with the canceled center. Absolute coefficients sum to
    // one, so adjusting the amount introduces no peak gain.
    if (o.vocalReductionPercent == 0f) return "anull"
    val amount = o.vocalReductionPercent.toDouble() / 100.0
    val cross = amount * 0.5
    val direct = 1.0 - cross
    return "aformat=channel_layouts=stereo," +
        "pan=stereo|c0=${fixed(direct, 6)}*c0-${fixed(cross, 6)}*c1" +
        "|c1=${fixed(direct, 6)}*c1-${fixed(cross, 6)}*c0"
}

private fun fadeFilter(
    tool: Tool.Simple,
    o: MediaToolOptions,
    duration: Double?,
    audio: Boolean = false,
): String {
    if (tool == Tool.Simple.Reverse) {
        return if (audio) "areverse,asetpts=PTS-STARTPTS" else "reverse,setpts=PTS-STARTPTS"
    }
    val name = if (audio) "afade" else "fade"
    val parts = mutableListOf<String>()
    val fadeIn = o.fadeInS.toDouble()
    val fadeOut = o.fadeOutS.toDouble()
    if (fadeIn > 0.0) parts.add("$name=t=in:st=0:d=${fixed(fadeIn, 3)}")
    if (fadeOut > 0.0) {
        val d = duration?.takeIf { it.isFinite() && it > 0.0 } ?: throw PlanException(PlanError.UnknownDuration)
        if (fadeIn + fadeOut > d) throw PlanException(PlanError.InvalidValue)
        parts.add("$name=t=out:st=${fixed(d - fadeOut, 6)}:d=${fixed(fadeOut, 3)}")
    } else if (duration != null && fadeIn > duration) {
        throw PlanException(PlanError.InvalidValue)
    }
    return parts.joinToString(",")
}

/** The values each effect accepts, checked before anything runs. */
internal fun validate(
    tool: Tool.Simple,
    o: MediaToolOptions,
) {
    fun bounded(
        value: Float,
        lo: Float,
        hi: Float,
    ): Boolean = value.isFinite() && value >= lo && value <= hi
    val ok =
        when (tool) {
            Tool.Simple.Fade ->
                bounded(o.fadeInS, 0f, 60f) &&
                    bounded(o.fadeOutS, 0f, 60f) &&
                    (o.fadeInS > 0f || o.fadeOutS > 0f)
            Tool.Simple.Denoise -> bounded(o.denoiseStrength, 0.1f, 10f)
            Tool.Simple.Sharpen -> bounded(o.sharpenStrength, 0.1f, 2f)
            Tool.Simple.AudioDenoise -> bounded(o.noiseReductionDb, 0.01f, 30f)
            Tool.Simple.Karaoke -> bounded(o.vocalReductionPercent, 0f, 100f)
            Tool.Simple.TrimSilence ->
                bounded(o.silenceThresholdDb, -80f, -10f) && bounded(o.silenceDurationS, 0.01f, 5f)
            Tool.Simple.ThumbnailSheet ->
                o.sheetColumns in 1..8 && o.sheetRows in 1..8 && o.thumbnailWidth in 80..480
            else -> true
        }
    if (!ok) throw PlanException(PlanError.InvalidValue)
}
