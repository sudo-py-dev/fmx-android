package app.fmx.files

private const val MAX_NAME = 120
private const val FALLBACK = "file"

/** Characters that no phone storage takes in a name. */
private val ILLEGAL = charArrayOf('/', '\\', ':', '*', '?', '"', '<', '>', '|')

private val MIME_EXTENSIONS =
    mapOf(
        "video/mp4" to "mp4",
        "video/x-matroska" to "mkv",
        "video/webm" to "webm",
        "video/quicktime" to "mov",
        "audio/mpeg" to "mp3",
        "audio/mp4" to "m4a",
        "audio/x-wav" to "wav",
        "audio/flac" to "flac",
        "audio/ogg" to "ogg",
        "image/jpeg" to "jpg",
        "image/png" to "png",
        "image/webp" to "webp",
        "image/heic" to "heic",
        "image/gif" to "gif",
    )

/**
 * A name that any phone takes: no folders, no illegal characters, and an
 * ending that fits the file when the name has none. Hebrew and Arabic stay.
 */
fun safeName(
    name: String,
    mime: String?,
): String {
    var rest = name
    while (true) {
        rest =
            when {
                rest.startsWith("../") -> rest.removePrefix("../")
                rest.startsWith("./") -> rest.removePrefix("./")
                rest.startsWith("/") -> rest.removePrefix("/")
                else -> break
            }
    }
    val cleaned =
        buildString {
            rest.forEach { c ->
                append(if (c in ILLEGAL || c.isISOControl()) '_' else c)
            }
        }.trim().ifEmpty { FALLBACK }
    val withEnding = if (hasEnding(cleaned)) cleaned else "$cleaned.${extensionFor(mime)}"
    return shorten(withEnding)
}

/** The name of the result: the source's name with the new ending. */
fun resultName(
    source: String,
    ext: String,
): String {
    val base = source.substringBeforeLast('.', source).ifBlank { FALLBACK }
    return shorten("$base.$ext")
}

private fun hasEnding(name: String): Boolean {
    val dot = name.lastIndexOf('.')
    if (dot <= 0 || dot == name.length - 1) return false
    val ending = name.substring(dot + 1)
    return ending.length in 1..5 && ending.all { it.isLetterOrDigit() }
}

private fun extensionFor(mime: String?): String {
    val type = mime?.substringBefore(';')?.trim()?.lowercase()
    return MIME_EXTENSIONS[type] ?: "bin"
}

/** At most [MAX_NAME] characters, and the ending stays whole. */
private fun shorten(name: String): String {
    if (name.length <= MAX_NAME) return name
    val dot = name.lastIndexOf('.')
    if (dot <= 0) return name.take(MAX_NAME)
    val ending = name.substring(dot)
    if (ending.length >= MAX_NAME) return name.take(MAX_NAME)
    return name.take(MAX_NAME - ending.length) + ending
}
