package app.fmx.ui.options

import app.fmx.R
import app.fmx.tools.Options
import app.fmx.tools.Quality
import app.fmx.tools.Resolution
import app.fmx.tools.VideoEncoder
import app.fmx.tools.VideoFormat

/** Quality, size and encoder rows shared by the format tools. */

internal fun qualityRow(
    options: Options,
    advanced: Boolean = false,
): OptionRow =
    OptionRow.Choice(
        label = R.string.quality,
        advanced = advanced,
        values =
            listOf(
                res(R.string.quality_high) to options.copy(quality = Quality.High),
                res(R.string.quality_medium) to options.copy(quality = Quality.Medium),
                res(R.string.quality_low) to options.copy(quality = Quality.Low),
            ),
        current =
            when (options.quality) {
                Quality.High -> 0
                Quality.Medium -> 1
                Quality.Low -> 2
            },
    )


internal fun sizeRow(
    options: Options,
    advanced: Boolean = false,
): OptionRow =
    OptionRow.Choice(
        label = R.string.size,
        advanced = advanced,
        values =
            listOf(
                res(R.string.size_original) to options.copy(resolution = Resolution.Original),
                res(R.string.size_1080) to options.copy(resolution = Resolution.P1080),
                res(R.string.size_720) to options.copy(resolution = Resolution.P720),
                res(R.string.size_480) to options.copy(resolution = Resolution.P480),
            ),
        current =
            when (options.resolution) {
                Resolution.P1080 -> 1
                Resolution.P720 -> 2
                Resolution.P480 -> 3
                else -> 0
            },
    )

/** Two decimal places at most, for the speed slider's 0.05 steps. */
internal fun show2(value: Float): String {
    val hundredths = (value * 100f).roundToInt()
    val whole = hundredths / 100
    val part = hundredths % 100
    return when {
        part == 0 -> whole.toString()
        part % 10 == 0 -> "$whole.${part / 10}"
        else -> "$whole.${part.toString().padStart(2, '0')}"
    }
}

internal fun videoRows(
    format: VideoFormat,
    options: Options,
): List<OptionRow> {
    val rows = mutableListOf(qualityRow(options), sizeRow(options, advanced = true))
    // The encoders a container can hold, as the recipe's own table has them.
    val encoders =
        when (format) {
            VideoFormat.Mp4, VideoFormat.Mkv ->
                listOf(VideoEncoder.Auto, VideoEncoder.H264, VideoEncoder.H265, VideoEncoder.Av1)

            VideoFormat.Mov -> listOf(VideoEncoder.Auto, VideoEncoder.H264, VideoEncoder.H265)
            VideoFormat.Webm -> listOf(VideoEncoder.Auto, VideoEncoder.Vp9, VideoEncoder.Av1)
            else -> listOf(VideoEncoder.Auto)
        }
    if (encoders.size > 1) {
        rows.add(
            OptionRow.Choice(
                label = R.string.opt_encoder,
                advanced = true,
                values =
                    encoders.map { encoder ->
                        val label =
                            when (encoder) {
                                VideoEncoder.Auto -> res(R.string.opt_encoder_auto)
                                VideoEncoder.H264 -> txt("H.264")
                                VideoEncoder.H265 -> txt("H.265")
                                VideoEncoder.Av1 -> txt("AV1")
                                VideoEncoder.Vp9 -> txt("VP9")
                                VideoEncoder.Legacy -> txt("Legacy")
                            }
                        label to options.copy(video = options.video.copy(encoder = encoder))
                    },
                current = encoders.indexOf(options.video.encoder).coerceAtLeast(0),
            ),
        )
    }
    return rows
}
