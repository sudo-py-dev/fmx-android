package app.fmx.ui.options

import app.fmx.R
import app.fmx.tools.AudioFormat
import app.fmx.tools.CollageFrame
import app.fmx.tools.FrameMode
import app.fmx.tools.ImageFormat
import app.fmx.tools.JoinLayout
import app.fmx.tools.MixLayout
import app.fmx.tools.Options
import app.fmx.tools.Rotation
import app.fmx.tools.SlideTransition
import kotlin.math.roundToInt

/** Rows for frames, slideshows, mixes, joins and picture conversion. */

/** Minutes:seconds, or plain seconds, separated by commas: 0:05, 1:30. */
internal fun parseTimes(text: String): List<Double> =
    text.split(',').mapNotNull { part ->
        val pieces = part.trim().split(':')
        when (pieces.size) {
            1 -> pieces[0].toDoubleOrNull()
            2 -> {
                val minutes = pieces[0].toDoubleOrNull()
                val seconds = pieces[1].toDoubleOrNull()
                if (minutes != null && seconds != null) minutes * 60 + seconds else null
            }

            else -> null
        }
    }.filter { it >= 0 }

internal fun showTimes(times: List<Double>): String =
    times.joinToString(", ") { total ->
        val whole = total.roundToInt()
        val seconds = (whole % 60).toString().padStart(2, '0')
        "${whole / 60}:$seconds"
    }

internal fun frameRows(options: Options): List<OptionRow> {
    val rows = mutableListOf<OptionRow>()
    rows.add(
        choice(
            R.string.opt_frame_mode,
            when (options.frameMode) {
                FrameMode.Interval -> 0
                FrameMode.All -> 1
                FrameMode.Times -> 2
            },
            res(R.string.opt_frames_interval) to options.copy(frameMode = FrameMode.Interval),
            res(R.string.opt_frames_all) to options.copy(frameMode = FrameMode.All),
            res(R.string.opt_frames_times) to options.copy(frameMode = FrameMode.Times),
        ),
    )
    when (options.frameMode) {
        FrameMode.Interval ->
            rows.add(
                slider(
                    R.string.opt_every_seconds,
                    0.5f..30f,
                    options.frameIntervalS,
                    "${show(options.frameIntervalS)} s",
                ) { value -> options.copy(frameIntervalS = value) },
            )

        FrameMode.Times ->
            rows.add(
                OptionRow.TextField(
                    label = R.string.opt_frame_times,
                    value = showTimes(options.frameTimes),
                    hint = "0:05, 1:30",
                    numeric = true,
                    set = { options.copy(frameTimes = parseTimes(it)) },
                ),
            )

        FrameMode.All -> Unit
    }
    val formats = listOf(ImageFormat.Jpeg, ImageFormat.Png, ImageFormat.Webp, ImageFormat.Bmp)
    rows.add(
        OptionRow.Choice(
            label = R.string.opt_frame_format,
            advanced = true,
            values =
                formats.map { format ->
                    txt(format.ext.uppercase()) to options.copy(frameFormat = format)
                },
            current = formats.indexOf(options.frameFormat).coerceAtLeast(0),
        ),
    )
    return rows
}

internal fun slideshowRows(options: Options): List<OptionRow> {
    val transitions =
        listOf(
            SlideTransition.Cut to R.string.opt_trans_cut,
            SlideTransition.Fade to R.string.opt_trans_fade,
            SlideTransition.SlideLeft to R.string.opt_trans_left,
            SlideTransition.SlideRight to R.string.opt_trans_right,
            SlideTransition.SlideUp to R.string.opt_trans_up,
            SlideTransition.SlideDown to R.string.opt_trans_down,
            SlideTransition.Random to R.string.opt_trans_random,
        )
    return listOf(
        slider(
            R.string.opt_slide_seconds,
            1f..60f,
            options.slideDuration,
            "${show(options.slideDuration)} s",
        ) { value -> options.copy(slideDuration = value) },
        OptionRow.Choice(
            label = R.string.opt_transition,
            advanced = true,
            values =
                transitions.map { (transition, label) ->
                    res(label) to options.copy(slideTransition = transition)
                },
            current = transitions.indexOfFirst { it.first == options.slideTransition }.coerceAtLeast(0),
        ),
    ) + transitionDurationRows(options) + qualityRow(options, advanced = true)
}

private fun transitionDurationRows(options: Options): List<OptionRow> =
    if (options.slideTransition == SlideTransition.Cut) {
        emptyList()
    } else {
        listOf(
            slider(
                R.string.opt_transition_seconds,
                0.1f..5f,
                options.slideTransitionDuration,
                "${show(options.slideTransitionDuration)} s",
                advanced = true,
            ) { value -> options.copy(slideTransitionDuration = value) },
        )
    }

internal fun mixRows(options: Options): List<OptionRow> {
    val layouts =
        listOf(
            MixLayout.SideBySide to R.string.opt_mix_side,
            MixLayout.TopBottom to R.string.opt_mix_stack,
            MixLayout.PictureInPicture to R.string.opt_mix_pip,
        )
    return listOf(
        OptionRow.Choice(
            label = R.string.opt_layout,
            values = layouts.map { (layout, label) -> res(label) to options.copy(mixLayout = layout) },
            current = layouts.indexOfFirst { it.first == options.mixLayout }.coerceAtLeast(0),
        ),
        qualityRow(options, advanced = true),
        sizeRow(options, advanced = true),
    )
}

internal fun joinAudioRows(options: Options): List<OptionRow> {
    val formats =
        listOf(
            AudioFormat.Mp3,
            AudioFormat.M4a,
            AudioFormat.Wav,
            AudioFormat.Flac,
            AudioFormat.Ogg,
            AudioFormat.Opus,
        )
    return listOf(
        OptionRow.Choice(
            label = R.string.opt_tag_format,
            values =
                formats.map { format ->
                    txt(format.ext.uppercase()) to options.copy(joinAudioFormat = format)
                },
            current = formats.indexOf(options.joinAudioFormat).coerceAtLeast(0),
        ),
        qualityRow(options, advanced = true),
    )
}

internal fun joinImagesRows(options: Options): List<OptionRow> {
    val layouts =
        listOf(
            JoinLayout.Vertical to R.string.opt_join_vertical,
            JoinLayout.Horizontal to R.string.opt_join_horizontal,
            JoinLayout.Grid2 to R.string.opt_join_grid2,
            JoinLayout.Grid3 to R.string.opt_join_grid3,
            JoinLayout.Featured to R.string.opt_join_featured,
        )
    val sizes = listOf(1024, 2048, 4096)
    val frames =
        listOf(
            CollageFrame.Rectangle to R.string.opt_frame_rectangle,
            CollageFrame.Square to R.string.opt_frame_square,
            CollageFrame.Rounded to R.string.opt_frame_rounded,
            CollageFrame.Circle to R.string.opt_frame_circle,
        )
    return listOf(
        OptionRow.Choice(
            label = R.string.opt_layout,
            values = layouts.map { (layout, label) -> res(label) to options.copy(joinLayout = layout) },
            current = layouts.indexOfFirst { it.first == options.joinLayout }.coerceAtLeast(0),
        ),
        OptionRow.Choice(
            label = R.string.opt_collage_size,
            advanced = true,
            values = sizes.map { size -> txt(size.toString()) to options.copy(collageSize = size) },
            current = sizes.indexOf(options.collageSize).coerceAtLeast(0),
        ),
        slider(
            R.string.opt_collage_gap,
            0f..64f,
            options.collageGap.toFloat(),
            options.collageGap.toString(),
            steps = 15,
            advanced = true,
        ) { value -> options.copy(collageGap = value.roundToInt()) },
        OptionRow.Choice(
            label = R.string.opt_collage_frame,
            advanced = true,
            values = frames.map { (frame, label) -> res(label) to options.copy(collageFrame = frame) },
            current = frames.indexOfFirst { it.first == options.collageFrame }.coerceAtLeast(0),
        ),
        OptionRow.Toggle(
            label = R.string.opt_collage_crop,
            on = options.collageCrop,
            advanced = true,
            set = { options.copy(collageCrop = it) },
        ),
    )
}

internal fun imageRows(options: Options): List<OptionRow> {
    val sides = listOf<Int?>(null, 4096, 2048, 1024, 512)
    val turns =
        listOf<Pair<ChipLabel, Rotation?>>(
            res(R.string.opt_rot_none) to null,
            txt("90°") to Rotation.Clockwise,
            txt("180°") to Rotation.UpsideDown,
            txt("270°") to Rotation.CounterClockwise,
            res(R.string.opt_flip_side) to Rotation.FlipHorizontal,
            res(R.string.opt_flip_updown) to Rotation.FlipVertical,
        )
    return listOf(
        OptionRow.Choice(
            label = R.string.opt_max_side,
            values =
                sides.map { side ->
                    val label = if (side == null) res(R.string.opt_max_original) else txt(side.toString())
                    label to options.copy(imageMaxSide = side)
                },
            current = sides.indexOf(options.imageMaxSide).coerceAtLeast(0),
        ),
        OptionRow.Toggle(
            label = R.string.opt_grayscale,
            on = options.grayscale,
            advanced = true,
            set = { options.copy(grayscale = it) },
        ),
        OptionRow.Choice(
            label = R.string.opt_rotation,
            advanced = true,
            values = turns.map { (label, rotation) -> label to options.copy(imageRotation = rotation) },
            current = turns.indexOfFirst { it.second == options.imageRotation }.coerceAtLeast(0),
        ),
    )
}
