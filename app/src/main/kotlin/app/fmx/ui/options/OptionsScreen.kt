package app.fmx.ui.options

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import app.fmx.R
import app.fmx.tools.Options
import app.fmx.tools.Tool
import app.fmx.ui.home.toolName
import app.fmx.ui.kit.AlertIcon
import app.fmx.ui.kit.AppCard
import app.fmx.ui.kit.ChevronDownIcon
import app.fmx.ui.kit.ConvertIcon
import app.fmx.ui.kit.MainButton
import app.fmx.ui.kit.Page
import app.fmx.ui.kit.SlidersIcon
import app.fmx.ui.kit.ToolTile
import app.fmx.ui.theme.Corners
import app.fmx.ui.theme.LocalPalette
import app.fmx.ui.theme.Sizes
import app.fmx.ui.theme.Type

/**
 * One tool, one main choice. Primary rows share a single card; secondary
 * settings wait behind More options, so no tool opens as a wall of cards.
 */
@Composable
fun OptionsScreen(
    tool: Tool,
    options: Options,
    onOptions: (Options) -> Unit,
    onStart: () -> Unit,
    onBack: () -> Unit,
    onPickSubtitle: (String) -> Unit = {},
    onPickCover: (String) -> Unit = {},
) {
    val p = LocalPalette.current
    // Crop starts from a real area, so the numbers on screen are the numbers
    // Convert will use, not a picture of a default nobody chose.
    LaunchedEffect(tool) {
        if (tool == Tool.Simple.Crop && options.edit.crop == null) {
            onOptions(options.copy(edit = options.edit.copy(crop = DEFAULT_CROP)))
        }
    }
    val subtitlePicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) onPickSubtitle(uri.toString())
        }
    val coverPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) onPickCover(uri.toString())
        }
    val problem = optionsProblem(tool, options)
    val rows = optionRows(tool, options)
    val primary = rows.filter { !it.advanced }
    val advanced = rows.filter { it.advanced }
    var showMore by remember(tool) { mutableStateOf(false) }
    val pick: (PickKind) -> Unit = { kind ->
        when (kind) {
            // Subtitle files wear many mime types; take any file.
            PickKind.Subtitle -> subtitlePicker.launch(arrayOf("*/*"))
            PickKind.Cover -> coverPicker.launch(arrayOf("image/*"))
        }
    }
    Page(
        title = R.string.options,
        onBack = onBack,
        buttons = {
            Column(verticalArrangement = Arrangement.spacedBy(Sizes.tight)) {
                // Why Convert is off sits with the button, never below the fold.
                if (problem != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Sizes.tight),
                    ) {
                        CompositionLocalProvider(LocalContentColor provides p.warning) { AlertIcon() }
                        Text(text = stringResource(problem), color = p.text, fontSize = Type.small)
                    }
                }
                MainButton(
                    text = R.string.convert,
                    onClick = onStart,
                    enabled = problem == null,
                    icon = { ConvertIcon() },
                )
            }
        },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Sizes.gap),
        ) {
            ToolTile(tool = tool, size = Sizes.tile)
            Text(text = toolName(tool), color = p.text, fontSize = Type.heading)
        }
        if (rows.isEmpty()) {
            AppCard {
                Text(text = stringResource(R.string.options_none), color = p.textWeak, fontSize = Type.small)
            }
        }
        if (primary.isNotEmpty()) {
            AppCard {
                primary.forEachIndexed { index, row ->
                    if (index > 0 && row !is OptionRow.Note) Divider()
                    OptionRowView(tool = tool, row = row, onOptions = onOptions, onPick = pick)
                }
            }
        }
        if (advanced.isNotEmpty()) {
            AppCard {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(Corners.control))
                            .clickable(role = Role.Button) { showMore = !showMore }
                            .padding(vertical = Sizes.tight),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Sizes.tight),
                ) {
                    CompositionLocalProvider(LocalContentColor provides p.accent) { SlidersIcon() }
                    Text(
                        text = stringResource(if (showMore) R.string.fewer_options else R.string.more_options),
                        color = p.text,
                        fontSize = Type.body,
                        modifier = Modifier.weight(1f),
                    )
                    Box(modifier = Modifier.rotate(if (showMore) 180f else 0f)) {
                        CompositionLocalProvider(LocalContentColor provides p.textWeak) { ChevronDownIcon() }
                    }
                }
                if (showMore) {
                    advanced.forEach { row ->
                        Divider()
                        OptionRowView(tool = tool, row = row, onOptions = onOptions, onPick = pick)
                    }
                }
            }
        }
    }
}

@Composable
private fun Divider() {
    val p = LocalPalette.current
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(Sizes.border)
                .background(p.border),
    )
}
