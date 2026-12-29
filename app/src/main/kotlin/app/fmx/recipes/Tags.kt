package app.fmx.recipes

import app.fmx.tools.AudioFormat
import app.fmx.tools.Input
import app.fmx.tools.MediaToolOptions
import app.fmx.tools.Options
import app.fmx.tools.TagScope
import java.util.Locale

private const val MAX_EXTRA_TAGS = 128
private const val MAX_EXTRA_CHARS = 4096
private const val MAX_TAG_BYTES = 16 * 1024

/** Keys FFmpeg writes itself; an explicit edit of one could never be kept. */
private val GENERATED_KEYS =
    listOf("encoder", "major_brand", "minor_version", "compatible_brands", "handler_name", "vendor_id", "duration")

/**
 * Where a tag belongs. The desktop's scopes are File, Audio and Cover(n);
 * Android's are File, Stream and Both, so Stream is the desktop's Audio
 * (the first audio stream) and Both writes the file tag and the stream tag.
 */
private fun TagScope.flags(): List<String> =
    when (this) {
        TagScope.File -> listOf("-metadata")
        TagScope.Stream -> listOf("-metadata:s:a:0")
        TagScope.Both -> listOf("-metadata", "-metadata:s:a:0")
    }

private fun validKey(key: String): Boolean =
    key.isNotEmpty() &&
        key == key.trim() &&
        key.length <= 128 &&
        key.all { it.isLetterOrDigit() || it in "_- ./:" }

/**
 * The desktop's field rules, with Android's extra tags always written at
 * file scope: bounded count, names and values, no duplicates against the
 * main tags or each other, no generated keys.
 */
private fun validFields(o: MediaToolOptions): Boolean {
    if (o.extraTags.size > MAX_EXTRA_TAGS) return false
    val seen = mutableSetOf<Pair<String, String>>()
    listOf("title", "artist", "album").forEachIndexed { i, key ->
        o.tagScopes.getOrElse(i) { TagScope.File }.flags().forEach { flag ->
            seen.add(flag to key)
        }
    }
    var bytes = 0
    for (field in o.extraTags) {
        if (GENERATED_KEYS.any { it.equals(field.key, ignoreCase = true) } ||
            !validKey(field.key) ||
            field.value.length > MAX_EXTRA_CHARS ||
            field.value.any { it.isISOControl() && it != '\n' && it != '\r' && it != '\t' } ||
            !seen.add("-metadata" to field.key.lowercase(Locale.ROOT))
        ) {
            return false
        }
        bytes += field.key.toByteArray(Charsets.UTF_8).size + field.value.toByteArray(Charsets.UTF_8).size
    }
    return bytes <= MAX_TAG_BYTES
}

private fun validateTags(o: MediaToolOptions) {
    val cover = o.cover
    val ok =
        o.tagFormat in listOf(AudioFormat.Mp3, AudioFormat.M4a, AudioFormat.Flac) &&
            listOf(o.title, o.artist, o.album).all {
                it.toByteArray(Charsets.UTF_8).size <= 4096 && it.none { c -> c.isISOControl() }
            } &&
            validFields(o) &&
            !(o.removeCover && cover != null) &&
            (cover == null ||
                (cover.isNotEmpty() &&
                    cover.substringAfterLast('.', "").lowercase(Locale.ROOT) in listOf("png", "jpg", "jpeg")))
    if (!ok) throw PlanException(PlanError.InvalidValue)
}

/** The title, artist and album to write, with where each belongs. */
private fun mainTagEdits(o: MediaToolOptions): List<Triple<TagScope, String, String>> =
    listOf("title" to o.title, "artist" to o.artist, "album" to o.album)
        .mapIndexed { i, (key, value) ->
            Triple(o.tagScopes.getOrElse(i) { TagScope.File }, key, value) to
                o.tagWrite.getOrElse(i) { false }
        }
        .filter { (edit, write) -> if (o.tagExplicit) write else edit.third.isNotBlank() }
        .map { it.first }

/**
 * EditTags, ported from the desktop's `media_tools.rs`: keep the sound and
 * the attached picture, copy the old tags, then write the new ones. The
 * sound is copied when the file already is the chosen format.
 */
internal fun editTags(
    input: Input,
    output: String,
    opts: Options,
): Plan {
    val o = opts.mediaTools
    validateTags(o)
    var args = Args.base().flag("-protocol_whitelist", "file,pipe").input(input.path)
    withAudio(input)
    val cover = o.cover
    if (cover != null) {
        args = args.flag("-protocol_whitelist", "file,pipe").input(cover)
    }
    args = args.flag("-map", "0:a:0").flag("-map_metadata", "0")
    // Exclude real video while retaining attached artwork.
    args =
        when {
            cover != null -> args.flag("-map", "1:v:0")
            !o.removeCover -> args.flag("-map", "0:v?").flag("-map", "-0:V?")
            else -> args
        }
    val source = input.path.substringAfterLast('.', "")
    args =
        if (source.equals(o.tagFormat.ext, ignoreCase = true)) {
            args.flag("-c:a", "copy")
        } else {
            args.extend(audioCodec(o.tagFormat, opts))
        }
    args = args.flag("-c:v", "copy").flag("-disposition:v", "attached_pic")
    mainTagEdits(o).forEach { (scope, key, value) ->
        scope.flags().forEach { flag -> args = args.flag(flag, "$key=$value") }
    }
    val coverCount =
        when {
            o.removeCover -> 0
            cover != null -> 1
            else -> input.info.streams.count { it.isCover }
        }
    // Generic M4A tags use mdta; FFmpeg cannot combine that mode with
    // attached artwork. Keep its artwork-capable mode when covers exist.
    if (o.tagFormat == AudioFormat.M4a && coverCount == 0) {
        args = args.flag("-movflags", "+use_metadata_tags")
    }
    o.extraTags.forEach { field -> args = args.flag("-metadata", "${field.key}=${field.value}") }
    if (o.tagFormat == AudioFormat.Mp3) args = args.flag("-id3v2_version", "3")
    return args.output(output).expect(input.info.duration)
}
