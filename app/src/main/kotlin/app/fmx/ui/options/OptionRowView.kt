package app.fmx.ui.options

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import app.fmx.R
import app.fmx.tools.Options
import app.fmx.tools.Tool
import app.fmx.ui.kit.AppTextField
import app.fmx.ui.kit.AppToggle
import app.fmx.ui.kit.AudioIcon
import app.fmx.ui.kit.ChipsTexts
import app.fmx.ui.kit.ClockIcon
import app.fmx.ui.kit.CropIcon
import app.fmx.ui.kit.FileIcon
import app.fmx.ui.kit.FolderOpenIcon
import app.fmx.ui.kit.ImageIcon
import app.fmx.ui.kit.QualityIcon
import app.fmx.ui.kit.SideButton
import app.fmx.ui.kit.SizeIcon
import app.fmx.ui.kit.SlidersIcon
import app.fmx.ui.kit.TagIcon
import app.fmx.ui.kit.VideoIcon
import app.fmx.ui.theme.Corners
import app.fmx.ui.theme.LocalPalette
import app.fmx.ui.theme.Sizes
import app.fmx.ui.theme.Type

/** One option card, drawn by its kind. Every control here really presses. */
@Composable
fun OptionRowView(
    tool: Tool,
    row: OptionRow,
    onOptions: (Options) -> Unit,
    onPick: (PickKind) -> Unit,
) {
    val p = LocalPalette.current
    when (row) {
        is OptionRow.Note -> {
            Text(text = stringResource(row.label), color = p.textWeak, fontSize = Type.small)
        }

        is OptionRow.Choice -> {
            Column(verticalArrangement = Arrangement.spacedBy(Sizes.tight)) {
                RowTitle(row.label)
                ChipsTexts(
                    labels =
                        row.values.map { (label, _) ->
                            when (label) {
                                is ChipLabel.Res -> stringResource(label.id)
                                is ChipLabel.Text -> label.text
                            }
                        },
                    selected = row.current,
                    onPick = { index -> onOptions(row.values[index].second) },
                )
            }
        }

        is OptionRow.Number -> {
            Column(verticalArrangement = Arrangement.spacedBy(Sizes.tight)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RowTitle(row.label)
                    // The value is the point of a slider: a clear pill, not weak text.
                    Text(
                        text = row.valueText,
                        color = p.text,
                        fontSize = Type.body,
                        modifier =
                            Modifier
                                .clip(RoundedCornerShape(Corners.control))
                                .background(p.sunken)
                                .padding(horizontal = Sizes.gap, vertical = Sizes.tight / 2),
                    )
                }
                Slider(
                    value = row.value,
                    onValueChange = { onOptions(row.set(it)) },
                    valueRange = row.range,
                    steps = row.steps,
                    modifier = Modifier.fillMaxWidth().padding(top = Sizes.tight),
                )
            }
        }

        is OptionRow.TextField -> {
            Column(verticalArrangement = Arrangement.spacedBy(Sizes.tight)) {
                RowTitle(row.label)
                LiveTextField(
                    key = tool.toString() + row.label,
                    value = row.value,
                    hint = row.hint,
                    numeric = row.numeric,
                    label = row.label,
                    formatTimes = row.label == R.string.opt_frame_times,
                    onValue = { onOptions(row.set(it)) },
                )
            }
        }

        is OptionRow.Toggle -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Sizes.tight),
            ) {
                RowIcon(row.label)
                Box(modifier = Modifier.weight(1f)) {
                    AppToggle(label = row.label, on = row.on, onChange = { onOptions(row.set(it)) })
                }
            }
        }

        is OptionRow.Fields -> {
            Column(verticalArrangement = Arrangement.spacedBy(Sizes.tight)) {
                RowTitle(row.label)
                // Two fields a row: four across squeezes labels at 320dp/200%.
                row.fields.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(Sizes.tight)) {
                        pair.forEach { field ->
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(Sizes.tight / 2),
                            ) {
                                Text(
                                    text = stringResource(field.label),
                                    color = p.textWeak,
                                    fontSize = Type.small,
                                )
                                LiveTextField(
                                    key = tool.toString() + row.label + field.label,
                                    value = field.value,
                                    hint = field.hint,
                                    numeric = true,
                                    label = field.label,
                                    formatTimes = false,
                                    onValue = { onOptions(field.set(it)) },
                                )
                            }
                        }
                        if (pair.size == 1) Box(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        is OptionRow.PickFile -> {
            Column(verticalArrangement = Arrangement.spacedBy(Sizes.tight)) {
                RowTitle(row.label)
                Text(
                    text = row.chosen ?: stringResource(row.emptyText),
                    color = if (row.chosen != null) p.text else p.textWeak,
                    fontSize = Type.small,
                )
                SideButton(
                    text = row.button,
                    onClick = { onPick(row.kind) },
                    modifier = Modifier.fillMaxWidth(),
                    icon = { FolderOpenIcon() },
                )
            }
        }
    }
}

/** A row heading: a real icon in the accent colour, then the words. */
@Composable
private fun RowTitle(label: Int) {
    val p = LocalPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Sizes.tight),
    ) {
        RowIcon(label)
        Text(text = stringResource(label), color = p.text, fontSize = Type.body)
    }
}

@Composable
private fun RowIcon(label: Int) {
    val p = LocalPalette.current
    CompositionLocalProvider(LocalContentColor provides p.accent) {
        when (label) {
                R.string.size, R.string.target_size, R.string.opt_max_side -> SizeIcon()
                R.string.quality, R.string.opt_encoder -> QualityIcon()
                R.string.opt_trim_range, R.string.opt_trim_start, R.string.opt_trim_end, R.string.opt_frame_times,
                R.string.opt_slide_seconds, R.string.opt_fade_in, R.string.opt_fade_out,
                -> ClockIcon()

                R.string.opt_crop_area, R.string.opt_delogo_area, R.string.opt_aspect -> CropIcon()
                R.string.opt_title, R.string.opt_artist, R.string.opt_album, R.string.opt_tag_format -> TagIcon()
                R.string.opt_subtitle_file, R.string.opt_cover -> FileIcon()
                R.string.opt_volume, R.string.opt_silence_level, R.string.opt_silence_length -> AudioIcon()
                R.string.opt_grayscale, R.string.opt_frame_format, R.string.opt_columns, R.string.opt_rows -> ImageIcon()
                R.string.opt_turn, R.string.opt_rotation, R.string.opt_layout, R.string.opt_transition -> VideoIcon()
            else -> SlidersIcon()
        }
    }
}

/**
 * A field that keeps what was typed while the options catch up: clearing a
 * number stays clear, and a shape chip still rewrites the numbers.
 */
@Composable
private fun LiveTextField(
    key: String,
    value: String,
    hint: String?,
    numeric: Boolean,
    label: Int,
    formatTimes: Boolean,
    onValue: (String) -> Unit,
) {
    var text by remember(key) { mutableStateOf(value) }
    var emitted by remember(key) { mutableStateOf(value) }
    LaunchedEffect(value) {
        if (value != emitted) {
            text = value
            emitted = value
        }
    }
    AppTextField(
        value = text,
        onValue = { typed ->
            val clean = if (numeric) typed.filter { it.isDigit() || it == ':' || it == ',' || it == ' ' || it == '.' } else typed
            text = clean
            emitted = valueAfter(clean, value, formatTimes)
            onValue(clean)
        },
        hint = hint,
        keyboard = if (numeric) KeyboardType.Number else KeyboardType.Text,
        label = label,
    )
}

/** What the options will hold after this typing, for the sync check above. */
private fun valueAfter(
    typed: String,
    before: String,
    formatTimes: Boolean,
): String =
    when {
        // Frame times come back formatted, so compare in that shape.
        formatTimes -> showTimes(parseTimes(typed))
        // A rectangle number: empty or partial typing lands as a whole number.
        before.toIntOrNull() != null -> (typed.toIntOrNull() ?: 0).toString()
        else -> typed
    }
