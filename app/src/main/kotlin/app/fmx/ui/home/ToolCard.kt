package app.fmx.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import app.fmx.R
import app.fmx.tools.AudioFormat
import app.fmx.tools.Catalog
import app.fmx.tools.Device
import app.fmx.tools.FileKind
import app.fmx.tools.ImageFormat
import app.fmx.tools.Tool
import app.fmx.tools.VideoFormat
import app.fmx.ui.kit.ToolTile
import app.fmx.ui.theme.Corners
import app.fmx.ui.theme.LocalPalette
import app.fmx.ui.theme.Sizes
import app.fmx.ui.theme.Type

@Composable
fun ToolCard(
    tool: Tool,
    onClick: () -> Unit,
) {
    val p = LocalPalette.current
    val ready = tool in Catalog.ready && Catalog.takes(tool).isNotEmpty()
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .alpha(if (ready) 1f else 0.45f)
                .clip(RoundedCornerShape(Corners.card))
                .background(p.surface)
                .clickable(enabled = ready, onClick = onClick)
                .padding(Sizes.tilePadding),
        verticalArrangement = Arrangement.spacedBy(Sizes.tight),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ToolTile(tool = tool, size = Sizes.tile)
        Text(
            text = toolName(tool),
            color = if (ready) p.text else p.textWeak,
            fontSize = Type.body,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** A tool's name as people read it, short enough for a tile. */
@Composable
fun toolName(tool: Tool): String =
    when (tool) {
        is Tool.ToVideo -> videoName(tool.format)
        is Tool.ToAudio -> audioName(tool.format)
        is Tool.ToImage -> imageName(tool.format)
        is Tool.ToDevice -> stringResource(deviceName(tool.device))
        is Tool.Simple -> stringResource(nameOf(tool))
    }

/** Format names as people write them, not as the enum spells them. */
fun videoName(format: VideoFormat): String =
    when (format) {
        VideoFormat.Mp4Hevc -> "MP4 HEVC"
        VideoFormat.ThreeGp -> "3GP"
        VideoFormat.Webm -> "WebM"
        else -> format.ext.uppercase()
    }

fun audioName(format: AudioFormat): String =
    when (format) {
        AudioFormat.Alac -> "ALAC"
        else -> format.ext.uppercase()
    }

fun imageName(format: ImageFormat): String =
    when (format) {
        ImageFormat.Jpeg -> "JPEG"
        else -> format.ext.uppercase()
    }

/** Device names as their makers write them. */
fun deviceName(device: Device): Int =
    when (device) {
        Device.Iphone -> R.string.d_iphone
        Device.Ipad -> R.string.d_ipad
        Device.AndroidPhone -> R.string.d_android_phone
        Device.AndroidTablet -> R.string.d_android_tablet
        Device.Psp -> R.string.d_psp
        Device.PsVita -> R.string.d_ps_vita
        Device.Xbox -> R.string.d_xbox
        Device.SmartTv -> R.string.d_smart_tv
        Device.Youtube -> R.string.d_youtube
        Device.Whatsapp -> R.string.d_whatsapp
    }

/** The words for each plain tool. Every one is named; none falls back. */
fun nameOf(tool: Tool.Simple): Int =
    when (tool) {
        Tool.Simple.Compress -> R.string.t_compress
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
        Tool.Simple.EditTags -> R.string.t_edit_tags
        Tool.Simple.JoinImages -> R.string.t_join_images
        Tool.Simple.RemoveImageMetadata -> R.string.t_remove_image_metadata
        Tool.Simple.MediaInfo -> R.string.t_media_info
        Tool.Simple.Download -> R.string.t_download
    }

/** What the picker may offer for a tool, from the kinds it takes. */
fun mimeTypesFor(tool: Tool): Array<String> {
    val types =
        Catalog.takes(tool).mapNotNull { kind ->
            when (kind) {
                FileKind.Video -> "video/*"
                FileKind.Audio -> "audio/*"
                FileKind.Picture -> "image/*"
                FileKind.Other -> null
            }
        }
    return if (types.isEmpty()) arrayOf("video/*", "audio/*", "image/*") else types.toTypedArray()
}
