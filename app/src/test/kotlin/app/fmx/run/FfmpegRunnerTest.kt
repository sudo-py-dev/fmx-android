package app.fmx.run

import app.fmx.recipes.Plan
import app.fmx.tools.MediaInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FfmpegRunnerTest {
    @Test
    fun bothNamesAreMicroseconds() {
        assertEquals(0.5f, parseProgress("out_time_us=5000000", 10.0) ?: 0f, 0.0001f)
        assertEquals(0.5f, parseProgress("out_time_ms=5000000", 10.0) ?: 0f, 0.0001f)
    }

    @Test
    fun theEndIsTheWholeThing() {
        assertEquals(1f, parseProgress("progress=end", 10.0) ?: 0f, 0.0001f)
        assertEquals(1f, parseProgress("progress=end", null) ?: 0f, 0.0001f)
    }

    @Test
    fun anUnknownLengthHasNoShare() {
        assertNull(parseProgress("out_time_us=5000000", null))
    }

    @Test
    fun otherLinesSayNothing() {
        assertNull(parseProgress("frame=10", 10.0))
        assertNull(parseProgress("out_time_us=abc", 10.0))
    }

    @Test
    fun itNeverGoesPastTheWhole() {
        assertEquals(1f, parseProgress("out_time_us=99000000", 10.0) ?: 0f, 0.0001f)
    }
}

class MemoryTest {
    private val hd =
        MediaInfo(
            duration = 10.0,
            hasVideo = true,
            hasAudio = true,
            width = 1920,
            height = 1080,
            fps = 30.0,
            hasSubtitles = false,
            sampleRate = 48_000,
        )

    private fun plan(limit: Long?) = Plan(emptyList(), 10.0, limit)

    @Test
    fun tenSecondsOfHdFitsInAGibibyte() {
        assertTrue(fitsInMemory(plan(1024L * 1024 * 1024), hd))
    }

    @Test
    fun twelveSecondsDoNot() {
        assertFalse(fitsInMemory(plan(1024L * 1024 * 1024), hd.copy(duration = 12.0)))
    }

    @Test
    fun noLimitMeansItFits() {
        assertTrue(fitsInMemory(plan(null), hd))
    }

    @Test
    fun anUnknownLengthDoesNotFit() {
        assertFalse(fitsInMemory(plan(1024L * 1024 * 1024), hd.copy(duration = null)))
    }

    @Test
    fun soundAloneNeedsLess() {
        val song = hd.copy(hasVideo = false, duration = 60.0)
        assertTrue(fitsInMemory(plan(64L * 1024 * 1024), song))
    }
}
