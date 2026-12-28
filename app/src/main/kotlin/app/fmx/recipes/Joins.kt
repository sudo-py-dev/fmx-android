package app.fmx.recipes

import app.fmx.tools.Input
import app.fmx.tools.MediaInfo
import app.fmx.tools.MixLayout
import app.fmx.tools.Options
import app.fmx.tools.Tool
import app.fmx.tools.VideoFormat

internal const val JOIN_FPS = 30
internal const val FALLBACK_WIDTH = 1280
internal const val FALLBACK_HEIGHT = 720

/** The tools that make one file of several. */
internal fun joins(
    tool: Tool.Simple,
    inputs: List<Input>,
    output: String,
    opts: Options,
): Plan =
    when (tool) {
        Tool.Simple.JoinVideo -> joinVideo(inputs, output, opts)
        Tool.Simple.Slideshow -> slideshow(inputs, output, opts)
        Tool.Simple.JoinAudio -> joinAudio(inputs, output, opts)
        Tool.Simple.AudioMix -> audioMix(inputs, output, opts)
        Tool.Simple.VideoMix -> videoMix(inputs, output, opts)
        else -> throw PlanException(PlanError.UnsupportedTool)
    }

internal fun requireCount(
    inputs: List<Input>,
    needed: Int,
    exact: Boolean,
) {
    if (inputs.size < needed || (exact && inputs.size != needed)) {
        throw PlanException(PlanError.WrongInputCount)
    }
}

internal fun longest(inputs: List<Input>): Double? = inputs.mapNotNull { it.info.duration }.maxOrNull()

internal fun totalDuration(inputs: List<Input>): Double? =
    if (inputs.any { it.info.duration == null }) null else inputs.sumOf { it.info.duration ?: 0.0 }

private fun joinVideo(
    inputs: List<Input>,
    output: String,
    opts: Options,
): Plan {
    requireCount(inputs, 2, false)
    inputs.forEach { withVideo(it) }
    val withAudio = inputs.any { it.info.hasAudio }
    val first = inputs[0].info
    val srcW = first.width ?: FALLBACK_WIDTH
    val srcH = first.height ?: FALLBACK_HEIGHT
    val height = opts.resolution.maxHeight()?.let { minOf(it, srcH) } ?: srcH
    val width = (srcW.toLong() * height / maxOf(srcH, 1)).toInt()
    val w = width and -2
    val h = height and -2
    val graph = StringBuilder()
    val pads = StringBuilder()
    inputs.forEachIndexed { i, input ->
        graph.append(
            "[$i:v:0]scale=$w:$h:force_original_aspect_ratio=decrease," +
                "pad=$w:$h:(ow-iw)/2:(oh-ih)/2,setsar=1,fps=$JOIN_FPS,format=yuv420p[v$i];",
        )
        pads.append("[v$i]")
        if (withAudio) {
            // A clip without sound is silent for as long as it lasts.
            val sound =
                if (input.info.hasAudio) {
                    "[$i:a:0]aresample=48000,aformat=channel_layouts=stereo"
                } else {
                    val secs = input.info.duration ?: throw PlanException(PlanError.UnknownDuration)
                    "anullsrc=r=48000:cl=stereo,atrim=duration=${fixed(secs, 6)}"
                }
            graph.append("$sound[a$i];")
            pads.append("[a$i]")
        }
    }
    val a = if (withAudio) 1 else 0
    graph.append(pads.toString() + "concat=n=${inputs.size}:v=1:a=$a[v]")
    if (withAudio) graph.append("[a]")
    var args = Args.base()
    inputs.forEach { args = args.input(it.path) }
    args = args.flag("-filter_complex", graph.toString()).flag("-map", "[v]")
    if (withAudio) args = args.flag("-map", "[a]")
    val format = VideoFormat.Mp4
    return args
        .extend(videoCodec(format, opts, first))
        .extend(if (withAudio) audioCodecForVideo(format, opts) else listOf("-an"))
        .extend(listOf("-movflags", "+faststart"))
        .output(output)
        .expect(totalDuration(inputs))
}

/** Every audio input, made the same rate and layout, as `[a0]…` pads. */
private fun normalizedAudioInputs(inputs: List<Input>): String {
    inputs.forEach { withAudio(it) }
    return inputs.indices.joinToString("") { i ->
        "[$i:a:0]aresample=48000,aformat=channel_layouts=stereo[a$i];"
    }
}

private fun audioPads(count: Int): String = (0 until count).joinToString("") { "[a$it]" }

/** Shared input, codec and output setup for concatenated or mixed audio. */
private fun audioGraph(
    inputs: List<Input>,
    output: String,
    opts: Options,
    graph: String,
    expected: Double?,
): Plan {
    var args = Args.base()
    inputs.forEach { args = args.input(it.path) }
    return args
        .flag("-filter_complex", graph)
        .flag("-map", "[a]")
        .extend(audioCodec(opts.joinAudioFormat, opts))
        .output(output)
        .expect(expected)
}

private fun joinAudio(
    inputs: List<Input>,
    output: String,
    opts: Options,
): Plan {
    requireCount(inputs, 2, false)
    val graph = StringBuilder(normalizedAudioInputs(inputs))
    graph.append("${audioPads(inputs.size)}concat=n=${inputs.size}:v=0:a=1[a]")
    return audioGraph(inputs, output, opts, graph.toString(), totalDuration(inputs))
}

private fun audioMix(
    inputs: List<Input>,
    output: String,
    opts: Options,
): Plan {
    requireCount(inputs, 2, false)
    val graph = StringBuilder(normalizedAudioInputs(inputs))
    graph.append("${audioPads(inputs.size)}amix=inputs=${inputs.size}:duration=longest:normalize=0[a]")
    return audioGraph(inputs, output, opts, graph.toString(), longest(inputs))
}

private fun videoMix(
    inputs: List<Input>,
    output: String,
    opts: Options,
): Plan {
    requireCount(inputs, 2, true)
    val a = withVideo(inputs[0])
    val b = withVideo(inputs[1])

    fun dim(
        pick: (MediaInfo) -> Int?,
        fallback: Int,
    ): Int {
        val smallest = minOf(pick(a.info) ?: fallback, pick(b.info) ?: fallback)
        val capped = opts.resolution.maxHeight()?.let { minOf(it, smallest) } ?: smallest
        return capped and -2
    }
    val graph =
        when (opts.mixLayout) {
            MixLayout.SideBySide -> {
                val h = dim({ it.height }, FALLBACK_HEIGHT)
                "[0:v]scale=-2:$h,setsar=1[l];[1:v]scale=-2:$h,setsar=1[r];[l][r]hstack=inputs=2:shortest=1[v]"
            }
            MixLayout.TopBottom -> {
                val w = dim({ it.width }, FALLBACK_WIDTH)
                "[0:v]scale=$w:-2,setsar=1[t];[1:v]scale=$w:-2,setsar=1[b];[t][b]vstack=inputs=2:shortest=1[v]"
            }
            MixLayout.PictureInPicture ->
                "[1:v]scale=trunc(iw/8)*2:-2[s];[0:v]$EVEN_SIZE[m];[m][s]overlay=W-w-16:H-h-16:shortest=1[v]"
        }
    val format = VideoFormat.Mp4
    return Args
        .base()
        .input(a.path)
        .input(b.path)
        .flag("-filter_complex", graph)
        .flag("-map", "[v]")
        .flag("-map", "0:a:0?")
        .extend(videoCodec(format, opts, a.info))
        .extend(audioCodecForVideo(format, opts))
        .extend(listOf("-movflags", "+faststart"))
        .output(output)
        .expect(shortest(inputs))
}
