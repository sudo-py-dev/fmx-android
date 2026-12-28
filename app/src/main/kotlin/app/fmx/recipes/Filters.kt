package app.fmx.recipes

import app.fmx.tools.Corner
import app.fmx.tools.Edit
import app.fmx.tools.MediaInfo
import app.fmx.tools.Options
import app.fmx.tools.Rect
import app.fmx.tools.Resolution
import app.fmx.tools.Rotation
import app.fmx.tools.VideoFormat

internal const val ANIMATION_HEIGHT = 480

internal fun scaleFilter(maxHeight: Int): String = "scale=-2:'min($maxHeight,ih)'"

internal const val EVEN_SIZE = "crop=trunc(iw/2)*2:trunc(ih/2)*2:0:0"

internal fun evenFilter(info: MediaInfo): String? {
    val even = { side: Int? -> side != null && side % 2 == 0 }
    return if (!even(info.width) || !even(info.height)) EVEN_SIZE else null
}

internal fun cropFilter(rect: Rect): String = "crop=${rect.w and -2}:${rect.h and -2}:${rect.x}:${rect.y}"

internal fun fitFilter(
    maxWidth: Int,
    maxHeight: Int,
): String =
    "scale='min($maxWidth,iw)':'min($maxHeight,ih)':force_original_aspect_ratio=decrease," +
        "scale=trunc(iw/2)*2:trunc(ih/2)*2"

/** Escapes a value for a filter option, then for the filtergraph: the two levels of the manual. */
fun escapeFilterValue(value: String): String {
    val clean = value.filterNot { it.isISOControl() }

    fun escape(
        text: String,
        special: String,
    ): String =
        buildString {
            text.forEach { c ->
                if (special.contains(c)) append('\\')
                append(c)
            }
        }
    val optionLevel = escape(clean, "\\':")
    return escape(optionLevel, "\\'[],;")
}

internal fun Rotation.videoFilter(): String =
    when (this) {
        Rotation.Clockwise -> "transpose=1"
        Rotation.CounterClockwise -> "transpose=2"
        Rotation.UpsideDown -> "hflip,vflip"
        Rotation.FlipHorizontal -> "hflip"
        Rotation.FlipVertical -> "vflip"
    }

internal fun Corner.overlayPosition(): String =
    when (this) {
        Corner.TopLeft -> "16:16"
        Corner.TopRight -> "W-w-16:16"
        Corner.BottomLeft -> "16:H-h-16"
        Corner.BottomRight -> "W-w-16:H-h-16"
        Corner.Center -> "(W-w)/2:(H-h)/2"
    }

internal fun Resolution.maxHeight(): Int? =
    when (this) {
        Resolution.Original -> null
        Resolution.P2160 -> 2160
        Resolution.P1440 -> 1440
        Resolution.P1080 -> 1080
        Resolution.P720 -> 720
        Resolution.P480 -> 480
        Resolution.P360 -> 360
        Resolution.P240 -> 240
    }

/** The video filter graph: a chain, an optional watermark, and a format-specific tail. */
internal class VideoGraph(
    private val chain: List<String>,
    private val watermark: Pair<Int, Corner>?,
    private val tail: String?,
) {
    fun args(): List<String> {
        val mark = watermark
        if (mark == null) {
            val all = chain + listOfNotNull(tail)
            return if (all.isEmpty()) emptyList() else listOf("-vf", all.joinToString(","))
        }
        val (index, corner) = mark
        val pre = if (chain.isEmpty()) "null" else chain.joinToString(",")
        val graph = StringBuilder("[0:v:0]$pre[base];[$index:v]format=rgba[wm];[base][wm]overlay=${corner.overlayPosition()}")
        if (tail != null) graph.append("[ov];[ov]$tail")
        graph.append("[v]")
        return listOf("-filter_complex", graph.toString(), "-map", "[v]", "-map", "0:a:0?")
    }

    companion object {
        fun of(
            format: VideoFormat,
            opts: Options,
            edit: Edit,
            info: MediaInfo,
            extra: List<String>,
            watermarkInput: Int?,
            fontsDir: String?,
        ): VideoGraph {
            val chain = mutableListOf<String>()
            if (!format.isAnimation()) evenFilter(info)?.let { chain.add(it) }
            edit.crop?.let { chain.add(cropFilter(it)) }
            edit.rotation?.let { chain.add(it.videoFilter()) }
            chain.addAll(extra)
            edit.subtitle?.let { subtitle ->
                val fonts = fontsDir?.let { ":fontsdir=${escapeFilterValue(it)}" } ?: ""
                chain.add("subtitles=filename=${escapeFilterValue(subtitle)}$fonts")
            }
            val height = opts.resolution.maxHeight() ?: if (format.isAnimation()) ANIMATION_HEIGHT else null
            height?.let { chain.add(scaleFilter(it)) }
            val fps = opts.video.fps ?: opts.quality.pick(15, 12, 10)
            val tail =
                when (format) {
                    VideoFormat.Gif ->
                        "fps=$fps,split[pa][pb];[pa]palettegen=stats_mode=diff[pp];[pb][pp]paletteuse=dither=bayer"
                    VideoFormat.Webp -> "fps=$fps"
                    else -> null
                }
            val watermark = watermarkInput?.let { it to (edit.watermarkCorner ?: Corner.BottomRight) }
            return VideoGraph(chain, watermark, tail)
        }
    }
}

/** Everything an encode needs: filters, video, audio and the container tweak. */
internal fun videoEncode(
    format: VideoFormat,
    opts: Options,
    edit: Edit,
    info: MediaInfo,
    extra: List<String> = emptyList(),
    watermarkInput: Int? = null,
    fontsDir: String? = null,
): List<String> {
    val out = mutableListOf<String>()
    out.addAll(VideoGraph.of(format, opts, edit, info, extra, watermarkInput, fontsDir).args())
    out.addAll(videoCodec(format, opts, info))
    out.addAll(audioCodecForVideo(format, opts))
    if (format.mp4Family()) out.addAll(listOf("-movflags", "+faststart"))
    return out
}
