package app.fmx.ui

import app.fmx.queue.JobError
import app.fmx.queue.JobState
import app.fmx.queue.Result
import app.fmx.tools.Options
import app.fmx.tools.Quality
import app.fmx.tools.Tool
import app.fmx.tools.VideoFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FmxStateTest {
    @Test
    fun aFailedJobNeverRoutesToDone() {
        assertEquals(WatchRoute.Failed, watchRoute(JobState.Failed(JobError.FileGone)))
        assertEquals(WatchRoute.Done, watchRoute(JobState.Done(listOf(Result("u", "a.mp4", 1)), 2)))
        assertEquals(WatchRoute.Stay, watchRoute(JobState.Running(0.5f, null)))
        assertEquals(WatchRoute.Stay, watchRoute(JobState.Stopped))
    }

    @Test
    fun restoredScreensFallBackInsteadOfBlank() {
        assertEquals(Screen.Home, repairedScreen(Screen.Done, hasFiles = false, hasTool = false, hasFinishedId = false))
        assertEquals(Screen.Done, repairedScreen(Screen.Done, hasFiles = false, hasTool = false, hasFinishedId = true))
        assertEquals(Screen.Choose, repairedScreen(Screen.Options, hasFiles = true, hasTool = false, hasFinishedId = false))
        assertEquals(Screen.Home, repairedScreen(Screen.Options, hasFiles = false, hasTool = true, hasFinishedId = false))
        assertEquals(Screen.Options, repairedScreen(Screen.Options, hasFiles = true, hasTool = true, hasFinishedId = false))
        assertEquals(Screen.Home, repairedScreen(Screen.Choose, hasFiles = false, hasTool = false, hasFinishedId = false))
    }

    @Test
    fun toolAndOptionsSurviveSavedStateText() {
        assertEquals(Tool.ToVideo(VideoFormat.Mkv), toolOfText(toolToText(Tool.ToVideo(VideoFormat.Mkv))))
        assertEquals(Tool.Simple.Compress, toolOfText(toolToText(Tool.Simple.Compress)))
        assertNull(toolOfText(null))
        assertNull(toolOfText("not a tool"))
        val options = Options(quality = Quality.High, targetSizeMb = 9)
        assertEquals(options, optionsOfText(optionsToText(options)))
        assertEquals(Options(), optionsOfText("broken"))
        assertEquals(Options(), optionsOfText(null))
    }

    @Test
    fun notificationRoutesNameTheirScreen() {
        assertEquals(Screen.Working, screenForRoute(ROUTE_WORKING))
        assertEquals(Screen.Done, screenForRoute(ROUTE_DONE))
        assertNull(screenForRoute(null))
        assertNull(screenForRoute("home"))
    }
}
