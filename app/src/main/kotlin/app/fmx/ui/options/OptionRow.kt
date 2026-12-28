package app.fmx.ui.options

import app.fmx.R
import app.fmx.tools.Options
import app.fmx.tools.Quality
import app.fmx.tools.Resolution
import app.fmx.tools.Tool

/** One thing a person can change about a conversion. */
sealed interface OptionRow {
    val label: Int

    data class Choice(
        override val label: Int,
        val values: List<Pair<Int, Options>>,
        val current: Int,
    ) : OptionRow

    data class Number(
        override val label: Int,
        val range: ClosedFloatingPointRange<Float>,
        val value: Float,
        val set: (Float) -> Options,
    ) : OptionRow
}

/**
 * The options a tool has, in the order the desktop shows them: what the file
 * becomes first, then how good it is, then how big it may be.
 */
fun optionRows(
    tool: Tool,
    options: Options,
): List<OptionRow> {
    val rows = mutableListOf<OptionRow>()
    if (tool == Tool.Simple.Compress) {
        rows.add(
            OptionRow.Number(
                label = R.string.target_size,
                range = 1f..500f,
                value = options.targetSizeMb.toFloat(),
                set = { options.copy(targetSizeMb = it.toInt()) },
            ),
        )
        return rows
    }
    if (tool is Tool.ToVideo || tool is Tool.ToAudio) {
        rows.add(
            OptionRow.Choice(
                label = R.string.quality,
                values =
                    listOf(
                        R.string.quality_high to options.copy(quality = Quality.High),
                        R.string.quality_medium to options.copy(quality = Quality.Medium),
                        R.string.quality_low to options.copy(quality = Quality.Low),
                    ),
                current =
                    when (options.quality) {
                        Quality.High -> 0
                        Quality.Medium -> 1
                        Quality.Low -> 2
                    },
            ),
        )
    }
    if (tool is Tool.ToVideo) {
        rows.add(
            OptionRow.Choice(
                label = R.string.size,
                values =
                    listOf(
                        R.string.size_original to options.copy(resolution = Resolution.Original),
                        R.string.size_1080 to options.copy(resolution = Resolution.P1080),
                        R.string.size_720 to options.copy(resolution = Resolution.P720),
                        R.string.size_480 to options.copy(resolution = Resolution.P480),
                    ),
                current =
                    when (options.resolution) {
                        Resolution.P1080 -> 1
                        Resolution.P720 -> 2
                        Resolution.P480 -> 3
                        else -> 0
                    },
            ),
        )
    }
    return rows
}
