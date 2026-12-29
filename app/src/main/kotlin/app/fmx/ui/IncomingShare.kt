package app.fmx.ui

import android.content.Intent
import android.net.Uri
import android.os.Build

/** What another app handed FMX: files to convert, a link, or nothing. */
sealed interface Incoming {
    data class Files(
        val uris: List<String>,
        val persistable: Boolean,
    ) : Incoming

    data class Link(
        val info: LinkInfo,
    ) : Incoming

    data object Nothing : Incoming
}

/** The most files one share may bring in. */
const val MAX_SHARED_FILES = 200

/**
 * Picks the files out of a share, however the sending app packed them: the
 * stream extra, the clip data, or the viewed file. A shared link is named as
 * one, so the app can say plainly that downloading is not in this build.
 */
fun incomingOf(
    action: String?,
    type: String?,
    streamUris: List<String>,
    clipUris: List<String>,
    dataUri: String?,
    text: String?,
    persistable: Boolean,
): Incoming {
    val uris =
        when (action) {
            Intent.ACTION_SEND, Intent.ACTION_SEND_MULTIPLE -> (streamUris + clipUris)
            Intent.ACTION_VIEW -> listOfNotNull(dataUri) + clipUris
            else -> return Incoming.Nothing
        }.distinct().take(MAX_SHARED_FILES)
    if (uris.isNotEmpty()) return Incoming.Files(uris, persistable)
    val link = if (action == Intent.ACTION_SEND && type?.startsWith("text/") == true) linkOf(text) else null
    return if (link != null) Incoming.Link(link) else Incoming.Nothing
}

/** Reads an intent into [Incoming]; the only place share extras are touched. */
fun incomingOf(intent: Intent?): Incoming {
    if (intent == null) return Incoming.Nothing
    val streams =
        when (intent.action) {
            Intent.ACTION_SEND -> listOfNotNull(intent.streamExtra())
            Intent.ACTION_SEND_MULTIPLE -> intent.streamListExtra()
            else -> emptyList()
        }
    val clip =
        intent.clipData?.let { data ->
            (0 until data.itemCount).mapNotNull { data.getItemAt(it).uri?.toString() }
        }
    return incomingOf(
        action = intent.action,
        type = intent.type,
        streamUris = streams.map { it.toString() },
        clipUris = clip.orEmpty(),
        dataUri = intent.data?.toString(),
        text = intent.getStringExtra(Intent.EXTRA_TEXT),
        persistable = intent.flags and Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION != 0,
    )
}

private fun Intent.streamExtra(): Uri? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
    } else {
        @Suppress("DEPRECATION") // why: the typed overload needs Android 13, the app runs on 10
        getParcelableExtra(Intent.EXTRA_STREAM)
    }

private fun Intent.streamListExtra(): List<Uri> =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
    } else {
        @Suppress("DEPRECATION") // why: the typed overload needs Android 13, the app runs on 10
        getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty()
    }

/** A link someone shared, named: where it is from, and whether it is YouTube. */
data class LinkInfo(
    val url: String,
    val host: String,
    val isYouTube: Boolean,
)

private val URL = Regex("""https?://[^\s<>"']+""")

/** The first web address in shared text, or null when there is none. */
fun linkOf(text: String?): LinkInfo? {
    val url = text?.let { URL.find(it)?.value }?.trimEnd('.', ',', ')', ']') ?: return null
    val host =
        url
            .substringAfter("://")
            .substringBefore("/")
            .substringBefore(":")
            .lowercase()
    if (host.isBlank()) return null
    val youtube = host == "youtu.be" || host.endsWith("youtube.com") || host.endsWith("youtube-nocookie.com")
    return LinkInfo(url = url, host = host, isYouTube = youtube)
}
