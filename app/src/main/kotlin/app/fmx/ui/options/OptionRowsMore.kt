package app.fmx.ui.options

import app.fmx.R
import app.fmx.tools.Options
import app.fmx.tools.Tool
import kotlin.math.roundToInt

/** Rows for the sound, picture and joining tools, and the plain-tool dispatch. */

internal fun simpleRows(
    tool: Tool.Simple,
    options: Options,
): List<OptionRow> =
    when (tool) {
        Tool.Simple.Trim -> trimRows(options)
        Tool.Simple.Crop -> cropRows(options)
        Tool.Simple.Rotate -> rotateRows(options)
        Tool.Simple.AddSubtitles -> subtitleRows(options)
        Tool.Simple.EditTags -> tagRows(options)
        Tool.Simple.Delogo -> delogoRows(options)
        Tool.Simple.Speed -> speedRows(options)
        Tool.Simple.Split -> splitRows(options)
        Tool.Simple.Volume -> volumeRows(options)
        Tool.Simple.Fade -> fadeRows(options)
        Tool.Simple.Denoise ->
            strengthRows(0.1f..10f, options.mediaTools.denoiseStrength) { value ->
                options.copy(mediaTools = options.mediaTools.copy(denoiseStrength = value))
            }

        Tool.Simple.Sharpen ->
            strengthRows(0.1f..2f, options.mediaTools.sharpenStrength) { value ->
                options.copy(mediaTools = options.mediaTools.copy(sharpenStrength = value))
            }

        Tool.Simple.AudioDenoise ->
            listOf(
                slider(
                    R.string.opt_strength,
                    1f..30f,
                    options.mediaTools.noiseReductionDb,
                    "${show(options.mediaTools.noiseReductionDb)} dB",
                ) { value -> options.copy(mediaTools = options.mediaTools.copy(noiseReductionDb = value)) },
            )

        Tool.Simple.Karaoke ->
            listOf(
                slider(
                    R.string.opt_strength,
                    0f..100f,
                    options.mediaTools.vocalReductionPercent,
                    "${options.mediaTools.vocalReductionPercent.roundToInt()}%",
                    steps = 19,
                ) { value -> options.copy(mediaTools = options.mediaTools.copy(vocalReductionPercent = value)) },
            )

        Tool.Simple.TrimSilence -> silenceRows(options)
        Tool.Simple.ThumbnailSheet -> sheetRows(options)
        Tool.Simple.WaveformVideo ->
            listOf(
                OptionRow.Toggle(
                    label = R.string.opt_spectrum,
                    on = options.mediaTools.spectrum,
                    set = { options.copy(mediaTools = options.mediaTools.copy(spectrum = it)) },
                ),
            )

        Tool.Simple.ExtractFrames -> frameRows(options)
        Tool.Simple.Slideshow -> slideshowRows(options)
        Tool.Simple.VideoMix -> mixRows(options)
        Tool.Simple.JoinAudio -> joinAudioRows(options)
        Tool.Simple.JoinImages -> joinImagesRows(options)
        // The rest run as they are: nothing honest to offer, so no rows.
        Tool.Simple.JoinVideo -> listOf(qualityRow(options), sizeRow(options, advanced = true))
        Tool.Simple.AudioMix -> listOf(qualityRow(options))
        Tool.Simple.Compress, Tool.Simple.RemoveAudio, Tool.Simple.Mux,
        Tool.Simple.ExtractSubtitles, Tool.Simple.Normalize, Tool.Simple.Repair,
        Tool.Simple.Reverse, Tool.Simple.Stabilize, Tool.Simple.RemoveImageMetadata,
        Tool.Simple.MediaInfo, Tool.Simple.Download,
        -> emptyList()
    }

private fun strengthRows(
    range: ClosedFloatingPointRange<Float>,
    value: Float,
    set: (Float) -> Options,
): List<OptionRow> = listOf(slider(R.string.opt_strength, range, value, show(value), set = set))

private fun speedRows(options: Options): List<OptionRow> =
    listOf(
        // The desktop's slider: 0.25 to 4 in 0.05 steps, quality beside it.
        slider(R.string.opt_speed, 0.25f..4f, options.speed, "${show2(options.speed)}x", steps = 74) { value ->
            options.copy(speed = value)
        },
        qualityRow(options, advanced = true),
    )

private fun splitRows(options: Options): List<OptionRow> {
    val rows = mutableListOf<OptionRow>()
    rows.add(
        choice(
            R.string.opt_split_by,
            if (options.splitByParts) 0 else 1,
            res(R.string.opt_split_parts) to options.copy(splitByParts = true),
            res(R.string.opt_split_seconds) to options.copy(splitByParts = false),
        ),
    )
    rows.add(
        if (options.splitByParts) {
            slider(
                R.string.opt_how_many_parts,
                2f..20f,
                options.splitParts.toFloat(),
                options.splitParts.toString(),
                steps = 17,
            ) { value -> options.copy(splitParts = value.roundToInt()) }
        } else {
            slider(
                R.string.opt_split_seconds,
                5f..600f,
                options.splitSecs,
                "${options.splitSecs.roundToInt()} s",
            ) { value -> options.copy(splitSecs = value.roundToInt().toFloat()) }
        },
    )
    return rows
}

private fun volumeRows(options: Options): List<OptionRow> =
    listOf(
        slider(
            R.string.opt_volume,
            -20f..20f,
            options.audio.volumeDb,
            signedDb(options.audio.volumeDb),
            steps = 39,
        ) { value -> options.copy(audio = options.audio.copy(volumeDb = value.roundToInt().toFloat())) },
    )

private fun fadeRows(options: Options): List<OptionRow> =
    listOf(
        slider(
            R.string.opt_fade_in,
            0f..10f,
            options.mediaTools.fadeInS,
            "${show(options.mediaTools.fadeInS)} s",
            steps = 19,
        ) { value -> options.copy(mediaTools = options.mediaTools.copy(fadeInS = value)) },
        slider(
            R.string.opt_fade_out,
            0f..10f,
            options.mediaTools.fadeOutS,
            "${show(options.mediaTools.fadeOutS)} s",
            steps = 19,
        ) { value -> options.copy(mediaTools = options.mediaTools.copy(fadeOutS = value)) },
    )

private fun silenceRows(options: Options): List<OptionRow> =
    listOf(
        slider(
            R.string.opt_silence_level,
            -80f..-10f,
            options.mediaTools.silenceThresholdDb,
            "${options.mediaTools.silenceThresholdDb.roundToInt()} dB",
            steps = 69,
        ) { value ->
            options.copy(mediaTools = options.mediaTools.copy(silenceThresholdDb = value.roundToInt().toFloat()))
        },
        slider(
            R.string.opt_silence_length,
            0.1f..5f,
            options.mediaTools.silenceDurationS,
            "${show(options.mediaTools.silenceDurationS)} s",
        ) { value -> options.copy(mediaTools = options.mediaTools.copy(silenceDurationS = value)) },
    )

private fun sheetRows(options: Options): List<OptionRow> =
    listOf(
        slider(
            R.string.opt_columns,
            1f..8f,
            options.mediaTools.sheetColumns.toFloat(),
            options.mediaTools.sheetColumns.toString(),
            steps = 6,
        ) { value -> options.copy(mediaTools = options.mediaTools.copy(sheetColumns = value.roundToInt())) },
        slider(
            R.string.opt_rows,
            1f..8f,
            options.mediaTools.sheetRows.toFloat(),
            options.mediaTools.sheetRows.toString(),
            steps = 6,
        ) { value -> options.copy(mediaTools = options.mediaTools.copy(sheetRows = value.roundToInt())) },
        slider(
            R.string.opt_thumb_width,
            80f..480f,
            options.mediaTools.thumbnailWidth.toFloat(),
            options.mediaTools.thumbnailWidth.toString(),
            steps = 9,
            advanced = true,
        ) { value -> options.copy(mediaTools = options.mediaTools.copy(thumbnailWidth = value.roundToInt())) },
    )
