package app.fmx.ui.done

import org.junit.Assert.assertEquals
import org.junit.Test

class ResultMimeTest {
    @Test
    fun theKindComesFromTheResultName() {
        assertEquals("video/mp4", mimeForName("trip.mp4"))
        assertEquals("video/x-matroska", mimeForName("trip.MKV"))
        assertEquals("audio/mpeg", mimeForName("song.mp3"))
        assertEquals("image/png", mimeForName("frame.png"))
        assertEquals("application/x-subrip", mimeForName("subs.srt"))
        assertEquals("application/octet-stream", mimeForName("mystery.zzz"))
        assertEquals("application/octet-stream", mimeForName("noextension"))
    }

    @Test
    fun manyResultsShareUnderOneKindOrAny() {
        assertEquals("video/mp4", commonMime(listOf("a.mp4", "b.mp4")))
        assertEquals("*/*", commonMime(listOf("a.mp4", "b.mp3")))
    }
}
