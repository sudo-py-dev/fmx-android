package app.fmx.ui.kit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The words the conversion view shows. The drawing itself is checked on the
 * emulator, where a real screen can be drawn; here the numbers are checked.
 */
class ConversionViewTest {
    @Test
    fun nothingHalfAndAllAreThreeDifferentNumbers() {
        assertEquals("0%", ConversionText.percent(0f))
        assertEquals("50%", ConversionText.percent(0.5f))
        assertEquals("100%", ConversionText.percent(1f))
        assertNotEquals(ConversionText.percent(0f), ConversionText.percent(1f))
    }

    @Test
    fun aNumberOutsideTheRangeIsPinnedToIt() {
        assertEquals("0%", ConversionText.percent(-1f))
        assertEquals("100%", ConversionText.percent(4f))
    }

    @Test
    fun workingHasNoNumber() {
        assertNull(ConversionText.percent(null))
    }

    @Test
    fun talkBackReadsOneSentence() {
        assertEquals("trip.mov to MP4, 62%", ConversionText.sentence("trip.mov", "MP4", 0.62f))
        assertEquals("trip.mov to MP4, working", ConversionText.sentence("trip.mov", "MP4", null))
    }

    @Test
    fun theSizesReadAsAPersonWritesThem() {
        assertEquals("740 MB to 95 MB", ConversionText.sizes(776_000_000, 99_600_000))
        assertEquals("8.4 MB to 3.1 MB", ConversionText.sizes(8_800_000, 3_250_000))
        assertEquals("1.2 GB", ConversionText.bytes(1_288_490_189))
        assertNull(ConversionText.sizes(null, null))
    }
}
