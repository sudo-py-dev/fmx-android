package app.fmx.recipes

import app.fmx.tools.Edit
import app.fmx.tools.Input
import app.fmx.tools.MediaInfo
import app.fmx.tools.Rect

/** Which options and edits can work, before anything runs. */
internal fun single(inputs: List<Input>): Input {
    if (inputs.size != 1) throw PlanException(PlanError.WrongInputCount)
    return inputs[0]
}

internal fun withVideo(input: Input): Input {
    if (!input.info.hasVideo) throw PlanException(PlanError.NoVideoStream)
    return input
}

internal fun withAudio(input: Input): Input {
    if (!input.info.hasAudio) throw PlanException(PlanError.NoAudioStream)
    return input
}

internal fun checkRect(
    rect: Rect,
    info: MediaInfo,
) {
    val fitsX = rect.w >= 2 && (info.width == null || rect.x + rect.w <= info.width)
    val fitsY = rect.h >= 2 && (info.height == null || rect.y + rect.h <= info.height)
    if (!fitsX || !fitsY) throw PlanException(PlanError.InvalidRect)
}

/** An empty text is no time; anything else must be `mm:ss(.ms)` or `ss(.ms)`. */
fun parseTimestamp(text: String): Double? {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return null
    val parts = trimmed.split(':')
    if (parts.size > 3) throw PlanException(PlanError.BadTimestamp)
    val seconds = parts.last().toDoubleOrNull() ?: throw PlanException(PlanError.BadTimestamp)
    val rest = parts.dropLast(1)
    if (!seconds.isFinite() || seconds < 0.0 || (rest.isNotEmpty() && seconds >= 60.0)) {
        throw PlanException(PlanError.BadTimestamp)
    }
    var whole = 0L
    rest.forEach { part ->
        val value = part.toLongOrNull() ?: throw PlanException(PlanError.BadTimestamp)
        whole = whole * 60 + value
    }
    if (rest.size == 2 && (rest[1].toLongOrNull() ?: 0L) >= 60) throw PlanException(PlanError.BadTimestamp)
    return whole.toDouble() * 60.0 + seconds
}

internal fun validateEdit(
    edit: Edit,
    duration: Double?,
) {
    val parse = { text: String ->
        val trimmed = text.trim()
        if (trimmed.length > 32 || trimmed.any { it.isISOControl() }) throw PlanException(PlanError.BadTimestamp)
        parseTimestamp(trimmed)
    }
    val start = parse(edit.trimStart) ?: 0.0
    val end = parse(edit.trimEnd)
    if (duration != null && start >= duration) throw PlanException(PlanError.EmptyTrimWindow)
    val stop = end ?: duration
    if (stop != null && stop <= start) throw PlanException(PlanError.EmptyTrimWindow)
    val crop = edit.crop
    if (crop != null && (crop.w < 2 || crop.h < 2)) throw PlanException(PlanError.InvalidRect)
    val subtitle = edit.subtitle
    if (subtitle != null && (subtitle.isEmpty() || subtitle.any { it.isISOControl() || it == '\u0000' })) {
        throw PlanException(PlanError.NoSubtitleFile)
    }
}

/** The start and end of the piece to keep. */
internal fun trimWindow(
    edit: Edit,
    duration: Double?,
): Pair<Double, Double?> {
    validateEdit(edit, duration)
    val start = parseTimestamp(edit.trimStart) ?: 0.0
    val end = parseTimestamp(edit.trimEnd)
    return start to end
}
