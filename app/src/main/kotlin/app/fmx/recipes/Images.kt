package app.fmx.recipes

import app.fmx.tools.ImageFormat
import app.fmx.tools.Input
import app.fmx.tools.JoinLayout
import app.fmx.tools.Options
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

private const val MIN_IMAGE_SIDE = 16
private const val MAX_IMAGE_SIDE = 16_384
private const val ICO_MAX_SIDE = 256
private const val MAX_STITCH_SIDE = 65_535
private const val MAX_STITCH_PIXELS = 268_435_456.0

/** A picture is one video stream and no sound; a film is not a picture. */
internal fun withPicture(input: Input): Input {
    withVideo(input)
    if (input.info.hasAudio) throw PlanException(PlanError.InvalidValue)
    return input
}

/**
 * The desktop writes most pictures with its native image library and only
 * AVIF, JPEG XL, PCX and lossy WebP through FFmpeg. Android has no native
 * library here, so every format goes through FFmpeg in one frame. The flags
 * for AVIF, JPEG XL, PCX and WebP are the desktop's own.
 */
internal fun imageEncoder(
    format: ImageFormat,
    opts: Options,
): List<String> =
    when (format) {
        ImageFormat.Png -> listOf("-c:v", "png")
        // The desktop's JPEG quality 92/82/65, on FFmpeg's 2-to-31 scale.
        ImageFormat.Jpeg -> listOf("-c:v", "mjpeg", "-q:v", opts.quality.pick("2", "3", "6"))
        ImageFormat.Webp ->
            listOf("-c:v", "libwebp", "-quality", opts.quality.pick("90", "80", "65"), "-compression_level", "6")
        ImageFormat.Bmp -> listOf("-c:v", "bmp")
        ImageFormat.Tiff -> listOf("-c:v", "tiff")
        ImageFormat.Gif -> listOf("-c:v", "gif")
        // An ICO holds a BMP (or PNG) picture; BMP is the one every reader takes.
        ImageFormat.Ico -> listOf("-c:v", "bmp")
        ImageFormat.Tga -> listOf("-c:v", "targa")
        ImageFormat.Qoi -> listOf("-c:v", "qoi")
        ImageFormat.Avif ->
            listOf("-c:v", "libaom-av1", "-still-picture", "1", "-crf", "30", "-cpu-used", "6")
        ImageFormat.Jxl -> listOf("-c:v", "libjxl", "-distance", "1")
        ImageFormat.Pcx -> listOf("-c:v", "pcx")
        ImageFormat.Ppm -> listOf("-c:v", "ppm")
        ImageFormat.Pgm -> listOf("-c:v", "pgm")
        ImageFormat.Pam -> listOf("-c:v", "pam")
    }

/** The format a file name already claims, for the tool that keeps the format. */
internal fun imageFormatOf(path: String): ImageFormat? =
    when (path.substringAfterLast('.', "").lowercase()) {
        "jpg", "jpeg" -> ImageFormat.Jpeg
        "tif", "tiff" -> ImageFormat.Tiff
        else -> ImageFormat.entries.firstOrNull { it.ext == path.substringAfterLast('.', "").lowercase() }
    }

/**
 * Size, turn and gray, in the desktop's order: cap the longest side first
 * (never grow), then rotate, then grayscale. [hardCap] is ICO's 256.
 */
private fun imageFilters(
    opts: Options,
    hardCap: Int? = null,
): List<String> {
    val userCap = opts.imageMaxSide?.coerceIn(MIN_IMAGE_SIDE, MAX_IMAGE_SIDE)
    val cap = listOfNotNull(userCap, hardCap).minOrNull()
    val filters = mutableListOf<String>()
    if (cap != null) {
        filters.add("scale='min($cap,iw)':'min($cap,ih)':force_original_aspect_ratio=decrease")
    }
    opts.imageRotation?.let { filters.add(it.videoFilter()) }
    if (opts.grayscale) filters.add("format=gray")
    return filters
}

/** One picture becomes another format. Metadata never carries over. */
internal fun toImage(
    format: ImageFormat,
    inputs: List<Input>,
    output: String,
    opts: Options,
): Plan {
    val input = withPicture(single(inputs))
    val filters = imageFilters(opts, if (format == ImageFormat.Ico) ICO_MAX_SIDE else null).toMutableList()
    // The ICO muxer takes 32-bit BMP only, so gray must become RGBA again.
    if (format == ImageFormat.Ico) filters.add("format=rgba")
    var args = Args.base().input(input.path).flag("-map", "0:v:0")
    if (filters.isNotEmpty()) args = args.flag("-vf", filters.joinToString(","))
    return args
        .extend(imageEncoder(format, opts))
        .flag("-frames:v", "1")
        .flag("-update", "1")
        .flag("-map_metadata", "-1")
        .switch("-an")
        .output(output)
        .expect(null)
}

/**
 * The same picture in the same format, re-encoded so EXIF, GPS and every
 * other tag is gone. The desktop accepts only PNG, WebP, JPEG and BMP and
 * writes PNG; here the format is kept, so any format FFmpeg can write works.
 * JPEG XL is refused: the bundled FFmpeg has no libjxl encoder.
 */
internal fun removeImageMetadata(
    inputs: List<Input>,
    output: String,
    opts: Options,
): Plan {
    val input = withPicture(single(inputs))
    val format = imageFormatOf(input.path)
    if (format == null || format == ImageFormat.Jxl) throw PlanException(PlanError.InvalidValue)
    val filters = mutableListOf<String>()
    if (format == ImageFormat.Ico) {
        filters.add("scale='min($ICO_MAX_SIDE,iw)':'min($ICO_MAX_SIDE,ih)':force_original_aspect_ratio=decrease")
        filters.add("format=rgba")
    }
    var args = Args.base().input(input.path).flag("-map", "0:v:0")
    if (filters.isNotEmpty()) args = args.flag("-vf", filters.joinToString(","))
    return args
        .extend(imageEncoder(format, opts))
        .flag("-frames:v", "1")
        .flag("-update", "1")
        .flag("-map_metadata", "-1")
        .flag("-map_chapters", "-1")
        .switch("-an")
        .output(output)
        .expect(null)
}

/** Several pictures become one PNG: a strip, or a square collage. */
internal fun joinImages(
    inputs: List<Input>,
    output: String,
    opts: Options,
): Plan {
    requireCount(inputs, 2, false)
    inputs.forEach { withPicture(it) }
    var args = Args.base()
    inputs.forEach { args = args.input(it.path) }
    val graph =
        when (opts.joinLayout) {
            JoinLayout.Vertical, JoinLayout.Horizontal -> stitchGraph(inputs, opts)
            else -> collageGraph(inputs, opts)
        }
    return args
        .flag("-filter_complex", graph)
        .flag("-map", "[out]")
        .extend(imageEncoder(ImageFormat.Png, opts))
        .flag("-frames:v", "1")
        .flag("-update", "1")
        .flag("-map_metadata", "-1")
        .switch("-an")
        .output(output)
        .expect(null)
}

/** Width and height after the size cap and turn, when the probe knows them. */
private fun turnedSize(
    input: Input,
    opts: Options,
): Pair<Int, Int>? {
    val width = input.info.width ?: return null
    val height = input.info.height ?: return null
    val cap = opts.imageMaxSide?.coerceIn(MIN_IMAGE_SIDE, MAX_IMAGE_SIDE)
    val scale = if (cap != null && maxOf(width, height) > cap) cap.toDouble() / maxOf(width, height) else 1.0
    val w = maxOf(1, (width * scale).roundToInt())
    val h = maxOf(1, (height * scale).roundToInt())
    val swaps =
        opts.imageRotation?.name == "Clockwise" || opts.imageRotation?.name == "CounterClockwise"
    return if (swaps) h to w else w to h
}

/**
 * A strip: every picture scaled to the smallest width (or height), stacked
 * with no gap, as the desktop stitches. A strip past the desktop's limits
 * (65535 long, 2^28 pixels) is made smaller, never cut.
 */
private fun stitchGraph(
    inputs: List<Input>,
    opts: Options,
): String {
    val vertical = opts.joinLayout == JoinLayout.Vertical
    val sizes = inputs.map { turnedSize(it, opts) }
    var across = sizes.mapNotNull { if (vertical) it?.first else it?.second }.minOrNull()
    val smallest = across
    if (smallest != null && sizes.all { it != null }) {
        val along =
            sizes.sumOf { size ->
                val (w, h) = size ?: (1 to 1)
                val a = if (vertical) w else h
                val b = if (vertical) h else w
                b.toDouble() * smallest / maxOf(a, 1)
            }
        val shrink =
            min(
                min(MAX_STITCH_SIDE / along, sqrt(MAX_STITCH_PIXELS / (along * smallest))),
                1.0,
            )
        across = maxOf(1, (smallest * shrink).toInt())
    }
    val parts = mutableListOf<String>()
    inputs.forEachIndexed { i, _ ->
        val chain = imageFilters(opts).toMutableList()
        val a = across
        if (a != null) chain.add(if (vertical) "scale=$a:-1" else "scale=-1:$a")
        parts.add("[$i:v:0]${chain.ifEmpty { listOf("null") }.joinToString(",")}[t$i]")
    }
    val pads = inputs.indices.joinToString("") { "[t$it]" }
    val stack = if (vertical) "vstack" else "hstack"
    parts.add("$pads$stack=inputs=${inputs.size}[out]")
    return parts.joinToString(";")
}

