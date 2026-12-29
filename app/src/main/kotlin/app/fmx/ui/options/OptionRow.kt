package app.fmx.ui.options

import app.fmx.R
import app.fmx.tools.FrameMode
import app.fmx.tools.Options
import app.fmx.tools.Tool
import kotlin.math.roundToInt

/** A chip's words: a string resource, or a literal like 90 degrees or MP3. */
sealed interface ChipLabel {
    data class Res(
        val id: Int,
    ) : ChipLabel

    data class Text(
        val text: String,
    ) : ChipLabel
}

/** Which file a pick row asks for; the screen launches the picker. */
enum class PickKind { Subtitle, Cover }

/** One thing a person can change about a conversion. */
sealed interface OptionRow {
    val label: Int

    /** Secondary settings live behind More options, so the main control stands alone. */
    val advanced: Boolean get() = false

    data class Choice(
        override val label: Int,
        val values: List<Pair<ChipLabel, Options>>,
        val current: Int,
        override val advanced: Boolean = false,
    ) : OptionRow

    data class Number(
        override val label: Int,
        val range: ClosedFloatingPointRange<Float>,
        val value: Float,
        val valueText: String,
        val steps: Int = 0,
        override val advanced: Boolean = false,
        val set: (Float) -> Options,
    ) : OptionRow

    data class TextField(
        override val label: Int,
        val value: String,
        val hint: String? = null,
        val numeric: Boolean = false,
        override val advanced: Boolean = false,
        val set: (String) -> Options,
    ) : OptionRow

    data class Toggle(
        override val label: Int,
        val on: Boolean,
        override val advanced: Boolean = false,
        val set: (Boolean) -> Options,
    ) : OptionRow

    /** A small grid of number fields, for a rectangle. */
    data class Fields(
        override val label: Int,
        val fields: List<Field>,
        override val advanced: Boolean = false,
    ) : OptionRow {
        data class Field(
            val label: Int,
            val value: String,
            val hint: String? = null,
            val set: (String) -> Options,
        )
    }

    data class PickFile(
        override val label: Int,
        val button: Int,
        val emptyText: Int,
        val chosen: String?,
        val kind: PickKind,
        override val advanced: Boolean = false,
    ) : OptionRow

    /** A quiet line of guidance under the rows above it. */
    data class Note(
        override val label: Int,
    ) : OptionRow
}

internal fun res(id: Int): ChipLabel = ChipLabel.Res(id)

internal fun txt(text: String): ChipLabel = ChipLabel.Text(text)

internal fun choice(
    label: Int,
    current: Int,
    vararg values: Pair<ChipLabel, Options>,
): OptionRow.Choice = OptionRow.Choice(label = label, values = values.toList(), current = current)

/** A slider row whose value reads like 1.5x or 60 s, never 1,5. */
internal fun slider(
    label: Int,
    range: ClosedFloatingPointRange<Float>,
    value: Float,
    valueText: String,
    steps: Int = 0,
    advanced: Boolean = false,
    set: (Float) -> Options,
): OptionRow.Number =
    OptionRow.Number(
        label = label,
        range = range,
        value = value.coerceIn(range.start, range.endInclusive),
        valueText = valueText,
        steps = steps,
        advanced = advanced,
        set = set,
    )

/** One decimal place at most, with a dot: 4, 0.8, 12.5. */
internal fun show(value: Float): String {
    val tenths = (value * 10f).roundToInt()
    val sign = if (tenths < 0) "-" else ""
    val whole = kotlin.math.abs(tenths) / 10
    val part = kotlin.math.abs(tenths) % 10
    return if (part == 0) "$sign$whole" else "$sign$whole.$part"
}

internal fun signedDb(value: Float): String {
    val whole = value.roundToInt()
    return if (whole > 0) "+$whole dB" else "$whole dB"
}

/** Seconds in a typed time (90, 1:30, 1:02:03), or null when it is not one. */
internal fun timeSeconds(text: String): Double? {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return null
    val pieces = trimmed.split(':')
    if (pieces.size > 3) return null
    var total = 0.0
    pieces.forEachIndexed { index, piece ->
        val value = piece.toDoubleOrNull() ?: return null
        if (value < 0 || (index > 0 && value >= 60)) return null
        total = total * 60 + value
    }
    return total
}

/**
 * Why Convert cannot run yet, as words, or null when it can. A tool whose
 * one required option is missing must say so here, not fail in FFmpeg.
 */
fun optionsProblem(
    tool: Tool,
    options: Options,
): Int? =
    when (tool) {
        Tool.Simple.AddSubtitles ->
            if (options.edit.subtitle.isNullOrBlank()) R.string.opt_need_subtitle else null

        Tool.Simple.Trim -> {
            val start = timeSeconds(options.edit.trimStart)
            val end = timeSeconds(options.edit.trimEnd)
            val malformed =
                (options.edit.trimStart.isNotBlank() && start == null) ||
                    (options.edit.trimEnd.isNotBlank() && end == null) ||
                    (start != null && end != null && end <= start)
            if (malformed || (start == null && end == null)) R.string.opt_need_trim else null
        }

        Tool.Simple.Crop -> {
            val crop = options.edit.crop
            if (crop == null || crop.w <= 0 || crop.h <= 0 || crop.x < 0 || crop.y < 0) {
                R.string.opt_need_crop
            } else {
                null
            }
        }

        Tool.Simple.Rotate ->
            if (options.orientation.turns % 4 == 0 && !options.orientation.mirror) {
                R.string.opt_need_rotate
            } else {
                null
            }

        Tool.Simple.ExtractFrames ->
            if (options.frameMode == FrameMode.Times && options.frameTimes.isEmpty()) {
                R.string.opt_need_times
            } else {
                null
            }

        // A tool set to do nothing says so, instead of running a pointless job.
        Tool.Simple.Speed -> if (options.speed == 1f) R.string.opt_need_change else null
        Tool.Simple.Volume -> if (options.audio.volumeDb == 0f) R.string.opt_need_change else null
        Tool.Simple.Fade ->
            if (options.mediaTools.fadeInS == 0f && options.mediaTools.fadeOutS == 0f) {
                R.string.opt_need_change
            } else {
                null
            }

        Tool.Simple.Karaoke ->
            if (options.mediaTools.vocalReductionPercent == 0f) R.string.opt_need_change else null

        Tool.Simple.EditTags -> {
            val tags = options.mediaTools
            val nothing =
                tags.title.isBlank() && tags.artist.isBlank() && tags.album.isBlank() &&
                    tags.cover.isNullOrBlank() && !tags.removeCover
            if (nothing) R.string.opt_need_change else null
        }

        else -> null
    }

/**
 * The options a tool has, in the order the desktop shows them: what the file
 * becomes first, then how good it is, then how big it may be.
 */
fun optionRows(
    tool: Tool,
    options: Options,
): List<OptionRow> =
    when (tool) {
        Tool.Simple.Compress ->
            listOf(
                slider(
                    label = R.string.target_size,
                    range = 1f..500f,
                    value = options.targetSizeMb.toFloat(),
                    valueText = "${options.targetSizeMb} MB",
                    set = { options.copy(targetSizeMb = it.roundToInt()) },
                ),
                sizeRow(options, advanced = true),
            )

        is Tool.ToVideo -> videoRows(tool.format, options)
        is Tool.ToAudio -> listOf(qualityRow(options))
        is Tool.ToDevice -> listOf(qualityRow(options))
        is Tool.ToImage -> imageRows(options)
        is Tool.Simple -> simpleRows(tool, options)
    }
