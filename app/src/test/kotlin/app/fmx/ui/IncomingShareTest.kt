package app.fmx.ui

import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IncomingShareTest {
    private fun incoming(
        action: String?,
        type: String? = "video/mp4",
        streams: List<String> = emptyList(),
        clips: List<String> = emptyList(),
        data: String? = null,
        text: String? = null,
    ): Incoming = incomingOf(action, type, streams, clips, data, text, persistable = false)

    @Test
    fun sharedFilesComeFromStreamOrClip() {
        assertEquals(
            Incoming.Files(listOf("content://a"), false),
            incoming(Intent.ACTION_SEND, streams = listOf("content://a")),
        )
        assertEquals(
            Incoming.Files(listOf("content://a", "content://b"), false),
            incoming(Intent.ACTION_SEND_MULTIPLE, streams = listOf("content://a"), clips = listOf("content://b", "content://a")),
        )
        assertEquals(
            Incoming.Files(listOf("content://a"), false),
            incoming(Intent.ACTION_VIEW, data = "content://a"),
        )
    }

    @Test
    fun aSharedLinkIsNamedNotDropped() {
        assertEquals(
            Incoming.Link(LinkInfo("https://youtu.be/x", "youtu.be", true)),
            incoming(Intent.ACTION_SEND, type = "text/plain", text = "Watch https://youtu.be/x"),
        )
        assertEquals(
            LinkInfo("https://www.youtube.com/watch?v=1", "www.youtube.com", true),
            linkOf("look https://www.youtube.com/watch?v=1 please"),
        )
        assertNull(linkOf("no address here"))
        assertEquals(Incoming.Nothing, incoming(Intent.ACTION_SEND, type = "text/plain", text = " "))
        assertEquals(Incoming.Nothing, incoming(Intent.ACTION_MAIN))
        assertEquals(Incoming.Nothing, incoming(null))
    }

    @Test
    fun aHugeShareIsCapped() {
        val many = (1..500).map { "content://$it" }
        val files = incoming(Intent.ACTION_SEND_MULTIPLE, streams = many) as Incoming.Files
        assertEquals(MAX_SHARED_FILES, files.uris.size)
    }
}
