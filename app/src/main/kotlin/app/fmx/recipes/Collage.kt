package app.fmx.recipes

import app.fmx.tools.CollageFrame
import app.fmx.tools.Input
import app.fmx.tools.JoinLayout
import app.fmx.tools.Options
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.roundToInt

/** The desktop's normalized template slots: [x, y, w, h] of the square. */
private fun collageSlots(
    layout: JoinLayout,
    count: Int,
): List<FloatArray> {
    val columns = if (layout == JoinLayout.Grid3) 3 else 2
    val featured = layout == JoinLayout.Featured && count > 1
    val remaining = count - if (featured) 1 else 0
    val rows = ceil(remaining.toDouble() / columns).toInt() + if (featured) 1 else 0
    return (0 until count).map { i ->
        if (featured && i == 0) {
            floatArrayOf(0f, 0f, 1f, 1f / rows)
        } else {
            val n = i - if (featured) 1 else 0
            val used =
                if (n / columns == (remaining - 1).coerceAtLeast(0) / columns) {
                    val remainder = remaining % columns
                    if (remainder == 0) columns else remainder
                } else {
                    columns
                }
            floatArrayOf(
                (n % columns).toFloat() / columns + (columns - used).toFloat() / (2 * columns),
                (n / columns + if (featured) 1 else 0).toFloat() / rows,
                1f / columns,
                1f / rows,
            )
        }
    }
}

/**
 * A square white canvas of collageSize, each picture in its slot inset by
 * the gap on every side, cropped to fill or fitted inside, as the desktop
 * renders it. Per-photo zoom, position and turns are honored; the fine
 * angle and rounded or circle corners are not (see TOOL-PARITY.md).
 */
internal fun collageGraph(
    inputs: List<Input>,
    opts: Options,
): String {
    val size = opts.collageSize.coerceIn(256, 4096)
    val gap = opts.collageGap.coerceIn(0, size / 16)
    val slots = collageSlots(opts.joinLayout, inputs.size).map { slot ->
        var (x, y, w, h) = listOf(slot[0], slot[1], slot[2], slot[3])
        if (opts.collageFrame == CollageFrame.Square || opts.collageFrame == CollageFrame.Circle) {
            val side = min(w, h)
            x += (w - side) / 2
            y += (h - side) / 2
            w = side
            h = side
        }
        floatArrayOf(x, y, w, h)
    }
    val parts = mutableListOf("color=white:s=${size}x$size[bg0]")
    inputs.forEachIndexed { i, input ->
        val slot = slots[i]
        val left = (slot[0] * size).roundToInt() + gap
        val top = (slot[1] * size).roundToInt() + gap
        val right = ((slot[0] + slot[2]) * size).roundToInt()
        val bottom = ((slot[1] + slot[3]) * size).roundToInt()
        val width = maxOf(1, right - (left + gap))
        val height = maxOf(1, bottom - (top + gap))
        val edit = opts.collagePhotos[input.path]
        val chain = mutableListOf<String>()
        opts.imageRotation?.let { chain.add(it.videoFilter()) }
        when (((edit?.turns ?: 0) % 4 + 4) % 4) {
            1 -> chain.add("transpose=1")
            2 -> chain.add("hflip,vflip")
            3 -> chain.add("transpose=2")
        }
        if (opts.grayscale) chain.add("format=gray")
        val zoom = (edit?.zoom ?: 1f).coerceIn(1f, 4f)
        val atX = fixed((edit?.x ?: 0.5f).coerceIn(0f, 1f).toDouble(), 3)
        val atY = fixed((edit?.y ?: 0.5f).coerceIn(0f, 1f).toDouble(), 3)
        if (opts.collageCrop) {
            chain.add("scale=$width:$height:force_original_aspect_ratio=increase")
            if (zoom > 1f) chain.add("scale=iw*${fixed(zoom.toDouble(), 3)}:ih*${fixed(zoom.toDouble(), 3)}")
            chain.add("crop=$width:$height:(iw-$width)*$atX:(ih-$height)*$atY")
        } else {
            chain.add("scale=$width:$height:force_original_aspect_ratio=decrease")
            chain.add("pad=$width:$height:(ow-iw)*$atX:(oh-ih)*$atY:white")
        }
        chain.add("format=rgba")
        parts.add("[$i:v:0]${chain.joinToString(",")}[t$i]")
        val next = if (i == inputs.lastIndex) "out" else "bg${i + 1}"
        parts.add("[bg$i][t$i]overlay=$left:$top[$next]")
    }
    return parts.joinToString(";")
}
