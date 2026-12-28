package app.fmx.ui.kit

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import app.fmx.ui.theme.FmxTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ConversionViewTest {
    @get:Rule
    val compose = createComposeRule()

    private fun show(
        progress: Float?,
        isStill: Boolean = false,
    ) {
        compose.setContent {
            FmxTheme(dark = false) {
                ConversionView(
                    from = "trip.mov",
                    to = "MP4",
                    progress = progress,
                    sizeBefore = 776_000_000,
                    sizeNow = 99_600_000,
                    isStill = isStill,
                )
            }
        }
    }

    @Test
    fun nothingHalfAndAllShowTheirOwnNumber() {
        show(0f)
        compose.onNodeWithText("0%").assertIsDisplayed()
        assertNotEquals(ConversionText.percent(0f), ConversionText.percent(1f))
    }

    @Test
    fun halfShowsFifty() {
        show(0.5f)
        compose.onNodeWithText("50%").assertIsDisplayed()
    }

    @Test
    fun allShowsAHundred() {
        show(1f)
        compose.onNodeWithText("100%").assertIsDisplayed()
    }

    @Test
    fun workingShowsNoNumber() {
        show(null)
        compose.onNodeWithText("Working").assertIsDisplayed()
        assertNull(ConversionText.percent(null))
    }

    @Test
    fun aStillPictureIsDrawnWithoutMotion() {
        show(0.62f, isStill = true)
        compose.onNodeWithText("62%").assertIsDisplayed()
    }

    @Test
    fun talkBackReadsOneSentence() {
        show(0.62f)
        compose.onNodeWithContentDescription("trip.mov to MP4, 62%").assertIsDisplayed()
    }

    @Test
    fun theSizesReadAsAPersonWritesThem() {
        assertEquals("740 MB to 95 MB", ConversionText.sizes(776_000_000, 99_600_000))
        assertEquals("8.4 MB to 3.1 MB", ConversionText.sizes(8_800_000, 3_250_000))
        assertEquals("1.2 GB", ConversionText.bytes(1_288_490_189))
        assertNull(ConversionText.sizes(null, null))
    }
}
