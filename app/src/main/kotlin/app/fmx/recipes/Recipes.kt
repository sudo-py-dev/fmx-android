package app.fmx.recipes

import app.fmx.tools.AudioFormat
import app.fmx.tools.Edit
import app.fmx.tools.Input
import app.fmx.tools.Options
import app.fmx.tools.Tool
import app.fmx.tools.VideoFormat

private const val RINGTONE_MAX_SECS = 40.0

/** The main input, its clip seeking, and the watermark input. */
internal fun conversionInputs(
    input: Input,
    edit: Edit,
    opts: Options,
): Triple<Args, Double?, Int?> {
    var args = Args.base()
    if (opts.video.hwDecode && input.info.hasVideo) args = args.flag("-hwaccel", "auto")
    var expected = input.info.duration
    if (edit.hasTrim()) {
        val (start, end) = trimWindow(edit, input.info.duration)
        args = args.flag("-ss", fixed(start, 3))
        if (end != null) args = args.flag("-to", fixed(end, 3))
        expected = (end ?: input.info.duration)?.let { it - start }
    }
    args = args.input(input.path)
    val watermark =
        edit.watermark?.let {
            args = args.input(it)
            1
        }
    return Triple(args, expected, watermark)
}

private fun Edit.hasTrim(): Boolean = trimStart.isNotBlank() || trimEnd.isNotBlank()

/**
 * Turns a tool, its files and the options into FFmpeg arguments.
 * Pure: no Android, no clock, no thread.
 */
fun buildPlan(
    tool: Tool,
    inputs: List<Input>,
    output: String,
    options: Options,
    fontsDir: String? = null,
): Plan =
    when (tool) {
        is Tool.ToVideo -> toVideo(tool.format, inputs, output, options, fontsDir)
        is Tool.ToAudio -> toAudio(tool.format, inputs, output, options)
        is Tool.ToDevice -> toDevice(tool.device, withVideo(single(inputs)), output, options)
        is Tool.Simple ->
            when (tool) {
                Tool.Simple.Compress -> compress(withVideo(single(inputs)), output, options)
                else -> throw PlanException(PlanError.UnsupportedTool)
            }
        else -> throw PlanException(PlanError.UnsupportedTool)
    }

private fun toVideo(
    format: VideoFormat,
    inputs: List<Input>,
    output: String,
    opts: Options,
    fontsDir: String?,
): Plan {
    val input = withVideo(single(inputs))
    val edit = opts.edit
    edit.crop?.let { checkRect(it, input.info) }
    val (args, expected, watermark) = conversionInputs(input, edit, opts)
    return args
        .extend(videoEncode(format, opts, edit, input.info, emptyList(), watermark, fontsDir))
        .output(output)
        .expect(expected)
}

private fun toAudio(
    format: AudioFormat,
    inputs: List<Input>,
    output: String,
    opts: Options,
): Plan {
    val input = withAudio(single(inputs))
    val edit = opts.edit.copy(watermark = null)
    val (start, expected0, _) = conversionInputs(input, edit, opts)
    var expected = expected0
    var args = start.switch("-vn").extend(audioCodec(format, opts))
    if (format == AudioFormat.M4r && (expected == null || expected > RINGTONE_MAX_SECS)) {
        args = args.flag("-t", fixed(RINGTONE_MAX_SECS, 0))
        expected = expected?.let { minOf(it, RINGTONE_MAX_SECS) } ?: RINGTONE_MAX_SECS
    }
    return args.output(output).expect(expected)
}
