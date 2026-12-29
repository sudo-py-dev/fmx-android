package app.fmx.ui.done

/** The kind of a result, from its own name: share sheets filter by this. */
fun mimeForName(name: String): String =
    when (name.substringAfterLast('.', "").lowercase()) {
        "mp4", "m4v" -> "video/mp4"
        "mkv" -> "video/x-matroska"
        "webm" -> "video/webm"
        "mov" -> "video/quicktime"
        "avi" -> "video/x-msvideo"
        "gif" -> "image/gif"
        "mp3" -> "audio/mpeg"
        "m4a", "m4r" -> "audio/mp4"
        "wav" -> "audio/wav"
        "flac" -> "audio/flac"
        "ogg", "opus" -> "audio/ogg"
        "aac" -> "audio/aac"
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "webp" -> "image/webp"
        "srt" -> "application/x-subrip"
        else -> "application/octet-stream"
    }

/** One kind for a share of many results, or any kind when they differ. */
fun commonMime(names: List<String>): String {
    val kinds = names.map { mimeForName(it) }.distinct()
    return if (kinds.size == 1) kinds.single() else "*/*"
}
