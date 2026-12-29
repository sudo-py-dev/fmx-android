package app.fmx.work

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NotificationsTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun theLockScreenNeverShowsTheFileName() {
        val text = Notifications.publicText(context, ProgressText("private-holiday-video.mov", 62, 2))
        assertFalse(text, text.contains("private"))
        assertFalse(text, text.contains(".mov"))
        assertEquals("FMX, 62%", text)
    }

    @Test
    fun theLockScreenSaysSomethingWithoutANumber() {
        assertEquals("FMX is working", Notifications.publicText(context, ProgressText("x.mp4", null, 0)))
    }

    @Test
    fun theOpenPhoneShowsTheNameAndThePercent() {
        assertEquals("trip.mov, 62% · 2 more waiting", Notifications.privateText(context, ProgressText("trip.mov", 62, 2)))
    }

    @Test
    fun withNothingWaitingThereIsNoExtraLine() {
        assertEquals("trip.mov, 10%", Notifications.privateText(context, ProgressText("trip.mov", 10, 0)))
    }
}
