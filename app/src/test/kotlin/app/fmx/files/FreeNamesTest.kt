package app.fmx.files

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FreeNamesTest {
    @Test
    fun foldersAreCutOff() {
        assertEquals("x.mp4", safeName("../../x.mp4", null))
    }

    @Test
    fun illegalCharactersBecomeUnderlines() {
        assertEquals("a_b_c_.mkv", safeName("a/b:c?.mkv", null))
    }

    @Test
    fun hebrewStays() {
        val name = safeName("שיר \"1\".mp3", null)
        assertTrue(name, name.contains("שיר"))
        assertFalse(name, name.contains("\""))
        assertTrue(name, name.endsWith(".mp3"))
    }

    @Test
    fun aNameWithNoEndingGetsOneFromItsType() {
        assertEquals("movie.mp4", safeName("movie", "video/mp4"))
    }

    @Test
    fun nothingIsCalledNothing() {
        assertEquals("file.bin", safeName("", null))
    }

    @Test
    fun aLongNameKeepsItsEnding() {
        val name = safeName("a".repeat(300) + ".mp4", null)
        assertEquals(120, name.length)
        assertTrue(name, name.endsWith(".mp4"))
    }

    @Test
    fun theResultTakesTheNewEnding() {
        assertEquals("trip.mp4", resultName("trip.mov", "mp4"))
        assertEquals("noending.mp3", resultName("noending", "mp3"))
    }
}
