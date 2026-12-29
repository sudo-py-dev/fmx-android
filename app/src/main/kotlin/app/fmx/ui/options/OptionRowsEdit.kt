package app.fmx.ui.options

import app.fmx.R
import app.fmx.tools.AudioFormat
import app.fmx.tools.Options
import app.fmx.tools.Rect

/** Rows for the tools that cut, turn or label one file. */

internal fun trimRows(options: Options): List<OptionRow> {
    val rows = mutableListOf<OptionRow>(
        // One range card: start and end side by side, not two separate cards.
        OptionRow.Fields(
            label = R.string.opt_trim_range,
            fields =
                listOf(
                    OptionRow.Fields.Field(R.string.opt_trim_start, options.edit.trimStart, hint = "0:00") {
                        options.copy(edit = options.edit.copy(trimStart = it))
                    },
                    OptionRow.Fields.Field(R.string.opt_trim_end, options.edit.trimEnd, hint = "0:00") {
                        options.copy(edit = options.edit.copy(trimEnd = it))
                    },
                ),
        ),
        OptionRow.Note(R.string.opt_time_hint),
        // The desktop's switch: fast copy, or off for an exact re-encode.
        OptionRow.Toggle(
            label = R.string.opt_fast_cut,
            on = options.streamCopy,
            set = { options.copy(streamCopy = it) },
        ),
    )
    // Re-encoding settings matter only without a fast cut, and stay secondary.
    if (!options.streamCopy) {
        rows.add(qualityRow(options, advanced = true))
        rows.add(sizeRow(options, advanced = true))
    }
    return rows
}

/** The crop a person starts from before they type their own numbers. */
internal val DEFAULT_CROP = Rect(x = 0, y = 0, w = 640, h = 360)

private fun rectFields(
    label: Int,
    rect: Rect,
    set: (Rect) -> Options,
): OptionRow.Fields =
    OptionRow.Fields(
        label = label,
        fields =
            listOf(
                OptionRow.Fields.Field(R.string.opt_x, rect.x.toString()) {
                    set(rect.copy(x = it.toIntOrNull() ?: 0))
                },
                OptionRow.Fields.Field(R.string.opt_y, rect.y.toString()) {
                    set(rect.copy(y = it.toIntOrNull() ?: 0))
                },
                OptionRow.Fields.Field(R.string.opt_width, rect.w.toString()) {
                    set(rect.copy(w = it.toIntOrNull() ?: 0))
                },
                OptionRow.Fields.Field(R.string.opt_height, rect.h.toString()) {
                    set(rect.copy(h = it.toIntOrNull() ?: 0))
                },
            ),
    )

internal fun cropRows(options: Options): List<OptionRow> {
    val crop = options.edit.crop ?: DEFAULT_CROP
    val shapes =
        listOf(
            "16:9" to Rect(crop.x, crop.y, 640, 360),
            "1:1" to Rect(crop.x, crop.y, 480, 480),
            "4:3" to Rect(crop.x, crop.y, 640, 480),
            "9:16" to Rect(crop.x, crop.y, 360, 640),
        )
    return listOf(
        // Shape first (one tap), exact numbers second, quality secondary.
        OptionRow.Choice(
            label = R.string.opt_aspect,
            values = shapes.map { (name, rect) -> txt(name) to options.copy(edit = options.edit.copy(crop = rect)) },
            current = shapes.indexOfFirst { it.second.w == crop.w && it.second.h == crop.h },
        ),
        rectFields(R.string.opt_crop_area, crop) { options.copy(edit = options.edit.copy(crop = it)) },
        qualityRow(options, advanced = true),
    )
}

internal fun delogoRows(options: Options): List<OptionRow> =
    listOf(
        rectFields(R.string.opt_delogo_area, options.delogo) { options.copy(delogo = it) },
        qualityRow(options, advanced = true),
    )

internal fun rotateRows(options: Options): List<OptionRow> {
    val turns = ((options.orientation.turns % 4) + 4) % 4
    return listOf(
        OptionRow.Choice(
            label = R.string.opt_turn,
            values =
                listOf(0, 1, 2, 3).map { quarter ->
                    txt("${quarter * 90}°") to
                        options.copy(orientation = options.orientation.copy(turns = quarter))
                },
            current = turns,
        ),
        OptionRow.Toggle(
            label = R.string.opt_mirror,
            on = options.orientation.mirror,
            set = { options.copy(orientation = options.orientation.copy(mirror = it)) },
        ),
        qualityRow(options, advanced = true),
    )
}

internal fun subtitleRows(options: Options): List<OptionRow> =
    listOf(
        OptionRow.PickFile(
            label = R.string.opt_subtitle_file,
            button = R.string.opt_pick_subtitle,
            emptyText = R.string.opt_no_subtitle,
            chosen = options.edit.subtitle?.substringAfterLast('/'),
            kind = PickKind.Subtitle,
        ),
    )

internal fun tagRows(options: Options): List<OptionRow> {
    val tags = options.mediaTools
    val formats = listOf(AudioFormat.Mp3, AudioFormat.M4a, AudioFormat.Flac)
    return listOf(
        OptionRow.TextField(
            label = R.string.opt_title,
            value = tags.title,
            set = { options.copy(mediaTools = tags.copy(title = it)) },
        ),
        OptionRow.TextField(
            label = R.string.opt_artist,
            value = tags.artist,
            set = { options.copy(mediaTools = tags.copy(artist = it)) },
        ),
        OptionRow.TextField(
            label = R.string.opt_album,
            value = tags.album,
            set = { options.copy(mediaTools = tags.copy(album = it)) },
        ),
        OptionRow.Choice(
            label = R.string.opt_tag_format,
            advanced = true,
            values =
                formats.map { format ->
                    txt(format.ext.uppercase()) to options.copy(mediaTools = tags.copy(tagFormat = format))
                },
            current = formats.indexOf(tags.tagFormat).coerceAtLeast(0),
        ),
        OptionRow.PickFile(
            label = R.string.opt_cover,
            advanced = true,
            button = R.string.opt_pick_cover,
            emptyText = R.string.opt_no_cover,
            chosen = tags.cover?.substringAfterLast('/'),
            kind = PickKind.Cover,
        ),
        OptionRow.Toggle(
            label = R.string.opt_remove_cover,
            on = tags.removeCover,
            advanced = true,
            set = { options.copy(mediaTools = tags.copy(removeCover = it)) },
        ),
    )
}
