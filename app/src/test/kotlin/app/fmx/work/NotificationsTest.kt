package app.fmx.work

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class NotificationsTest {
    @Test
    fun theLockScreenNeverShowsTheFileName() {
        val text = Notifications.publicText(ProgressText("private-holiday-video.mov", 62, 2))
        assertFalse(text, text.contains("private"))
        assertFalse(text, text.contains(".mov"))
        assertEquals("FMX, 62%", text)
    }

    @Test
    fun theLockScreenSaysSomethingWithoutANumber() {
        assertEquals("FMX is working", Notifications.publicText(ProgressText("x.mp4", null, 0)))
    }

    @Test
    fun theOpenPhoneShowsTheNameAndThePercent() {
        assertEquals("trip.mov, 62% · 2 more waiting", Notifications.privateText(ProgressText("trip.mov", 62, 2)))
    }

    @Test
    fun withNothingWaitingThereIsNoExtraLine() {
        assertEquals("trip.mov, 10%", Notifications.privateText(ProgressText("trip.mov", 10, 0)))
    }
}
