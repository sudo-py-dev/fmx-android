package app.fmx.ui.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import app.fmx.R
import app.fmx.tools.AudioFormat
import app.fmx.tools.Device
import app.fmx.tools.ImageFormat
import app.fmx.tools.Tool
import app.fmx.tools.VideoFormat
import app.fmx.ui.theme.Hue
import app.fmx.ui.theme.Sizes
import app.fmx.ui.theme.Type

/** The desktop's own icon font, so a tool keeps the glyph it has there. */
val PhosphorFill = FontFamily(Font(R.font.phosphor_fill))

/** A tool's glyph and colour, from the desktop's `art.rs`. */
data class Art(
    val glyph: String,
    val hue: Color,
)

private const val FILE_VIDEO = "\uEA22"
private const val MUSIC_NOTES = "\uE340"
private const val FILE_AUDIO = "\uEA20"
private const val IMAGE = "\uE2CA"
private const val ARROWS_IN = "\uE09A"
private const val SCISSORS = "\uEAE0"
private const val CROP = "\uE1D4"
private const val ARROW_CLOCKWISE = "\uE036"
private const val GAUGE = "\uE628"
private const val SPEAKER_SLASH = "\uE45A"
private const val MERGE = "\uE280"
private const val STACK = "\uE466"
private const val WAVEFORM = "\uE802"
private const val SLIDERS = "\uE434"
private const val ERASER = "\uE21E"
private const val CAPTIONS = "\uE1A4"
private const val SUBTITLES = "\uE1A8"
private const val IMAGES = "\uE836"
private const val SPEAKER = "\uE44A"
private const val WRENCH = "\uE5D4"
private const val FIRST_AID = "\uE570"
private const val REWIND = "\uE6A8"
private const val SPARKLE = "\uE6A2"
private const val FILM_STRIP = "\uE792"
private const val VINYL = "\uECAC"
private const val PIP = "\uE64C"
private const val APPLE = "\uE516"
private const val ANDROID = "\uE008"
private const val TABLET = "\uE1E6"
private const val GAME = "\uE26E"
private const val TV = "\uE754"
private const val YOUTUBE = "\uE4FC"
private const val WHATSAPP = "\uE5D0"
private const val FILE_TEXT = "\uE23A"
private const val INFO = "\uE2CE"
private const val DOWNLOAD_GLYPH = "\uE20C"

/** What a tool looks like: the desktop's glyph and hue for that tool. */
fun artOf(tool: Tool): Art =
    when (tool) {
        is Tool.ToVideo ->
            Art(
                if (tool.format == VideoFormat.Gif) SPARKLE else FILE_VIDEO,
                when (tool.format) {
                    VideoFormat.Mp4 -> Hue.blue
                    VideoFormat.Mp4Hevc -> Hue.indigo
                    VideoFormat.Mkv -> Hue.violet
                    VideoFormat.Webm -> Hue.green
                    VideoFormat.Mov -> Hue.slate
                    VideoFormat.Avi -> Hue.orange
                    VideoFormat.Gif -> Hue.pink
                    else -> Hue.sky
                },
            )
        is Tool.ToAudio ->
            Art(
                if (tool.format == AudioFormat.Mp3) MUSIC_NOTES else FILE_AUDIO,
                if (tool.format == AudioFormat.Mp3) Hue.pink else Hue.orange,
            )
        is Tool.ToImage -> Art(IMAGE, if (tool.format == ImageFormat.Webp) Hue.green else Hue.blue)
        Tool.Simple.Compress -> Art(ARROWS_IN, Hue.teal)
        Tool.Simple.Trim, Tool.Simple.Split -> Art(SCISSORS, Hue.rose)
        Tool.Simple.Crop -> Art(CROP, Hue.amber)
        Tool.Simple.Rotate -> Art(ARROW_CLOCKWISE, Hue.sky)
        Tool.Simple.Speed -> Art(GAUGE, Hue.violet)
        Tool.Simple.RemoveAudio -> Art(SPEAKER_SLASH, Hue.rose)
        Tool.Simple.Mux, Tool.Simple.JoinVideo -> Art(MERGE, Hue.indigo)
        Tool.Simple.JoinAudio, Tool.Simple.AudioMix -> Art(STACK, Hue.pink)
        Tool.Simple.VideoMix -> Art(PIP, Hue.teal)
        Tool.Simple.Slideshow -> Art(IMAGES, Hue.green)
        Tool.Simple.ExtractFrames -> Art(IMAGES, Hue.amber)
        Tool.Simple.ExtractSubtitles -> Art(SUBTITLES, Hue.sky)
        Tool.Simple.AddSubtitles -> Art(CAPTIONS, Hue.sky)
        Tool.Simple.Volume, Tool.Simple.Normalize -> Art(SPEAKER, Hue.orange)
        Tool.Simple.WaveformVideo -> Art(WAVEFORM, Hue.cyan)
        Tool.Simple.ThumbnailSheet -> Art(IMAGES, Hue.violet)
        Tool.Simple.Delogo -> Art(ERASER, Hue.cyan)
        Tool.Simple.Reverse -> Art(REWIND, Hue.indigo)
        Tool.Simple.Fade -> Art(SPARKLE, Hue.violet)
        Tool.Simple.Stabilize, Tool.Simple.Repair -> Art(FIRST_AID, Hue.emerald)
        Tool.Simple.Denoise, Tool.Simple.Sharpen, Tool.Simple.AudioDenoise -> Art(SLIDERS, Hue.slate)
        Tool.Simple.TrimSilence -> Art(WAVEFORM, Hue.slate)
        Tool.Simple.Karaoke -> Art(VINYL, Hue.pink)
        Tool.Simple.EditTags -> Art(FILE_TEXT, Hue.violet)
        Tool.Simple.JoinImages -> Art(STACK, Hue.green)
        Tool.Simple.RemoveImageMetadata -> Art(ERASER, Hue.green)
        Tool.Simple.MediaInfo -> Art(INFO, Hue.sky)
        Tool.Simple.Download -> Art(DOWNLOAD_GLYPH, Hue.blue)
        is Tool.ToDevice ->
            when (tool.device) {
                Device.Iphone -> Art(APPLE, Hue.slate)
                Device.Ipad -> Art(TABLET, Hue.slate)
                Device.AndroidPhone -> Art(ANDROID, Hue.green)
                Device.AndroidTablet -> Art(TABLET, Hue.green)
                Device.Psp, Device.PsVita -> Art(GAME, Hue.indigo)
                Device.Xbox -> Art(GAME, Hue.emerald)
                Device.SmartTv -> Art(TV, Hue.sky)
                Device.Youtube -> Art(YOUTUBE, Hue.red)
                Device.Whatsapp -> Art(WHATSAPP, Hue.green)
            }
        else -> Art(WRENCH, Hue.slate)
    }

/** The tool's coloured rounded square, as on the desktop and on the app icon. */
@Composable
fun ToolTile(
    tool: Tool,
    modifier: Modifier = Modifier,
    size: Dp = Sizes.tile,
    glyph: TextUnit? = null,
) {
    val art = artOf(tool)
    Box(
        modifier = modifier.size(size).background(art.hue, RoundedCornerShape(size * 0.24f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = art.glyph,
            color = Color.White,
            fontFamily = PhosphorFill,
            fontSize = glyph ?: (size.value * Type.GLYPH_SHARE).sp,
        )
    }
}
