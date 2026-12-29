package app.fmx.ui.choose

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import app.fmx.R
import app.fmx.queue.Source
import app.fmx.tools.Catalog
import app.fmx.tools.FileKind
import app.fmx.tools.Tool
import app.fmx.ui.home.toolName
import app.fmx.ui.kit.AppCard
import app.fmx.ui.kit.AudioIcon
import app.fmx.ui.kit.FileIcon
import app.fmx.ui.kit.ImageIcon
import app.fmx.ui.kit.VideoIcon
import app.fmx.ui.kit.Page
import app.fmx.ui.kit.ToolTile
import app.fmx.ui.theme.Corners
import app.fmx.ui.theme.LocalPalette
import app.fmx.ui.theme.Sizes
import app.fmx.ui.theme.Type

/** The files that were picked, and the tools that fit them. */
@Composable
fun ChooseScreen(
    files: List<Source>,
    onTool: (Tool) -> Unit,
    onBack: () -> Unit,
) {
    val p = LocalPalette.current
    val kinds = files.map { kindOf(it.mime) }
    val groups = Catalog.toolsFor(kinds)
    val joins = if (files.size >= 2) Catalog.joinsFor(kinds) else emptyList()
    Page(title = R.string.choose_a_tool, onBack = onBack) {
        files.forEach { file ->
            AppCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Sizes.tight),
                ) {
                    androidx.compose.runtime.CompositionLocalProvider(
                        androidx.compose.material3.LocalContentColor provides p.accent,
                    ) {
                        when (kindOf(file.mime)) {
                            FileKind.Video -> VideoIcon()
                            FileKind.Audio -> AudioIcon()
                            FileKind.Picture -> ImageIcon()
                            else -> FileIcon()
                        }
                    }
                    Column {
                        Text(
                            text = file.name,
                            color = p.text,
                            fontSize = Type.body,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(text = sizeText(file.size), color = p.textWeak, fontSize = Type.small)
                    }
                }
            }
        }
        if (groups.isEmpty() && joins.isEmpty()) {
            Text(text = stringResource(R.string.nothing_for_pictures), color = p.textWeak, fontSize = Type.small)
        }
        groups.forEach { group ->
            Text(text = stringResource(group.title), color = p.textWeak, fontSize = Type.small)
            group.tools.forEach { tool -> ToolRow(tool = tool, onClick = { onTool(tool) }) }
        }
        if (joins.isNotEmpty()) {
            Text(text = stringResource(R.string.join), color = p.textWeak, fontSize = Type.small)
            joins.forEach { tool -> ToolRow(tool = tool, onClick = { onTool(tool) }) }
        }
    }
}

@Composable
private fun ToolRow(
    tool: Tool,
    onClick: () -> Unit,
) {
    val p = LocalPalette.current
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Corners.card))
                .background(p.surface)
                .clickable(onClick = onClick)
                .padding(Sizes.rowPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Sizes.gap),
    ) {
        ToolTile(tool = tool, size = Sizes.tileSmall)
        Column(modifier = Modifier.weight(1f)) {
            Text(text = toolName(tool), color = p.text, fontSize = Type.body, maxLines = 1)
            Text(text = stringResource(R.string.tap_to_choose), color = p.textWeak, fontSize = Type.small)
        }
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides p.textWeak,
        ) { app.fmx.ui.settings.ChevronForward() }
    }
}

private fun kindOf(mime: String?): FileKind =
    when {
        mime == null -> FileKind.Other
        mime.startsWith("video/") -> FileKind.Video
        mime.startsWith("audio/") -> FileKind.Audio
        mime.startsWith("image/") -> FileKind.Picture
        else -> FileKind.Other
    }

private fun sizeText(size: Long?): String =
    when {
        size == null -> ""
        size >= 1_073_741_824 -> "${size / 1_073_741_824} GB"
        size >= 1_048_576 -> "${size / 1_048_576} MB"
        size >= 1024 -> "${size / 1024} KB"
        else -> "$size B"
    }
