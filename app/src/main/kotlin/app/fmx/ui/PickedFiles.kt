package app.fmx.ui

import android.net.Uri
import app.fmx.R
import app.fmx.files.CopyResult
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * A subtitle file picked on the Options screen: copied into the app's own
 * folder at once (the picker's grant dies soon, as with a share), and the
 * copy's path is what the recipe will open.
 */
fun FmxViewModel.pickSubtitle(uriString: String) {
    copyPicked(uriString, "subtitle") { path ->
        setOptions(options.value.copy(edit = options.value.edit.copy(subtitle = path)))
    }
}

/** A cover picture for EditTags, copied in the same way. */
fun FmxViewModel.pickCover(uriString: String) {
    copyPicked(uriString, "cover") { path ->
        val tags = options.value.mediaTools
        setOptions(options.value.copy(mediaTools = tags.copy(cover = path)))
    }
}

private fun FmxViewModel.copyPicked(
    uriString: String,
    batch: String,
    apply: (String) -> Unit,
) {
    scope.launch {
        val picked = inbox.describe(Uri.parse(uriString))
        val result = runCatching { inbox.copyIn(picked, batch + "-" + UUID.randomUUID()) {} }.getOrNull()
        val file = (result as? CopyResult.Copied)?.file
        if (file == null) showMessage(R.string.opt_pick_failed) else apply(file.absolutePath)
    }
}
