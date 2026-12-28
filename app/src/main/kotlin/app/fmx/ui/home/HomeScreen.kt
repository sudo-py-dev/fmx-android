package app.fmx.ui.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.fmx.R
import app.fmx.tools.Catalog
import app.fmx.tools.FileKind
import app.fmx.tools.Tool
import app.fmx.ui.kit.Chips
import app.fmx.ui.kit.MainButton
import app.fmx.ui.kit.SideButton
import app.fmx.ui.kit.ToolTile
import app.fmx.ui.theme.Corners
import app.fmx.ui.theme.LocalPalette
import app.fmx.ui.theme.Sizes
import app.fmx.ui.theme.Type

/**
 * The way in: pick files or paste a link, choose a kind, and start a tool. The
 * tool grid is the desktop's, two across, so the app is recognisable at once.
 */
@Composable
fun HomeScreen(
    onPicked: (List<String>) -> Unit,
    onTool: (Tool) -> Unit,
) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
            onPicked(uris.map { it.toString() })
        }
    var kind by remember { mutableIntStateOf(0) }
    val kinds = listOf(FileKind.Video, FileKind.Audio, FileKind.Picture)
    val tools = remember(kind) { Catalog.toolsFor(listOf(kinds[kind])) }

    Column(
        modifier = Modifier.fillMaxSize().background(p.panel).padding(horizontal = Sizes.edge),
        verticalArrangement = Arrangement.spacedBy(Sizes.gap),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = Sizes.gap),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Sizes.tight),
        ) {
            Text(text = stringResource(R.string.app_name), color = p.text, fontSize = Type.heading, modifier = Modifier.weight(1f))
        }
        Text(text = stringResource(R.string.tagline), color = p.textWeak, fontSize = Type.small)
        Row(horizontalArrangement = Arrangement.spacedBy(Sizes.gap)) {
            MainButton(
                text = R.string.pick_files,
                onClick = { picker.launch(arrayOf("video/*", "audio/*", "image/*")) },
                modifier = Modifier.weight(1f),
            )
            SideButton(
                text = R.string.paste_link,
                onClick = {
                    android.widget.Toast
                        .makeText(context, R.string.links_later, android.widget.Toast.LENGTH_SHORT)
                        .show()
                },
                modifier = Modifier.weight(1f),
            )
        }
        Chips(labels = listOf(R.string.video, R.string.audio, R.string.image), selected = kind, onPick = { kind = it })
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(Sizes.gap),
            horizontalArrangement = Arrangement.spacedBy(Sizes.gap),
            modifier = Modifier.weight(1f),
        ) {
            items(tools.flatMap { it.tools }) { tool ->
                ToolCard(tool = tool, onClick = { onTool(tool) })
            }
        }
    }
}

@Composable
private fun ToolCard(
    tool: Tool,
    onClick: () -> Unit,
) {
    val p = LocalPalette.current
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Corners.card))
                .background(p.surface)
                .clickable(onClick = onClick)
                .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(Sizes.tight),
    ) {
        ToolTile(tool = tool, size = Sizes.tile)
        Text(
            text = toolName(tool),
            color = p.text,
            fontSize = Type.body,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A tool's name as people read it, short enough for a tile. */
@Composable
fun toolName(tool: Tool): String =
    when (tool) {
        is Tool.ToVideo -> tool.format.name.uppercase()
        is Tool.ToAudio -> tool.format.name.uppercase()
        is Tool.ToImage -> tool.format.name.uppercase()
        is Tool.ToDevice -> tool.device.name
        Tool.Simple.Compress -> stringResource(R.string.smaller)
        is Tool.Simple -> stringResource(nameOf(tool))
        else -> tool.toString()
    }

/** The words for each plain tool. */
fun nameOf(tool: Tool.Simple): Int =
    when (tool) {
        Tool.Simple.Trim -> R.string.t_trim
        Tool.Simple.Split -> R.string.t_split
        Tool.Simple.Crop -> R.string.t_crop
        Tool.Simple.Rotate -> R.string.t_rotate
        Tool.Simple.Speed -> R.string.t_speed
        Tool.Simple.RemoveAudio -> R.string.t_remove_audio
        Tool.Simple.Mux -> R.string.t_mux
        Tool.Simple.JoinVideo -> R.string.t_join_video
        Tool.Simple.Slideshow -> R.string.t_slideshow
        Tool.Simple.JoinAudio -> R.string.t_join_audio
        Tool.Simple.AudioMix -> R.string.t_audio_mix
        Tool.Simple.VideoMix -> R.string.t_video_mix
        Tool.Simple.Delogo -> R.string.t_delogo
        Tool.Simple.AddSubtitles -> R.string.t_add_subtitles
        Tool.Simple.ExtractSubtitles -> R.string.t_extract_subtitles
        Tool.Simple.ExtractFrames -> R.string.t_extract_frames
        Tool.Simple.Volume -> R.string.t_volume
        Tool.Simple.Normalize -> R.string.t_normalize
        Tool.Simple.Repair -> R.string.t_repair
        Tool.Simple.Reverse -> R.string.t_reverse
        Tool.Simple.Fade -> R.string.t_fade
        Tool.Simple.Stabilize -> R.string.t_stabilize
        Tool.Simple.Denoise -> R.string.t_denoise
        Tool.Simple.Sharpen -> R.string.t_sharpen
        Tool.Simple.AudioDenoise -> R.string.t_audio_denoise
        Tool.Simple.TrimSilence -> R.string.t_trim_silence
        Tool.Simple.Karaoke -> R.string.t_karaoke
        Tool.Simple.ThumbnailSheet -> R.string.t_thumbnail_sheet
        Tool.Simple.WaveformVideo -> R.string.t_waveform_video
        else -> R.string.smaller
    }
