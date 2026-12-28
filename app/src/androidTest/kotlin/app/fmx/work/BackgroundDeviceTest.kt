package app.fmx.work

import android.app.NotificationManager
import android.content.Context
import android.os.PowerManager
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fmx.MainActivity
import app.fmx.queue.JobSpec
import app.fmx.queue.Source
import app.fmx.tools.Options
import app.fmx.tools.Tool
import app.fmx.tools.VideoFormat
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackgroundDeviceTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun theHotLimitIsTheOneAndroidUses() {
        assertTrue(
            "HeatGate.THERMAL_SEVERE is not PowerManager.THERMAL_STATUS_SEVERE",
            HeatGate.THERMAL_SEVERE == PowerManager.THERMAL_STATUS_SEVERE,
        )
    }

    @Test
    fun aJobEndsWhileTheActivityIsGone() =
        runBlocking {
            val app = context as FmxApp
            val id = "gone-" + System.nanoTime()
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                app.queue.add(
                    listOf(
                        JobSpec(
                            id = id,
                            tool = Tool.ToVideo(VideoFormat.Mp4),
                            sources = listOf(Source("content://no-such-file", "missing.mp4", 10, "video/mp4")),
                            options = Options(),
                        ),
                    ),
                )
                QueueService.start(context)
                scenario.close()
            }
            withTimeout(60_000) {
                while (app.queue.snapshot().any { it.spec.id == id && !it.state.isFinishedNowForTest() }) delay(200)
            }
            assertTrue(
                "the job never ended without its activity",
                app.queue.snapshot().none { it.spec.id == id && !it.state.isFinishedNowForTest() },
            )
        }

    @Test
    fun aJobStartsTheServiceAndTheLastOneEndsIt() =
        runBlocking {
            val app = context as FmxApp
            val id = "device-" + System.nanoTime()
            app.queue.add(
                listOf(
                    JobSpec(
                        id = id,
                        tool = Tool.ToVideo(VideoFormat.Mp4),
                        sources = listOf(Source("content://no-such-file", "missing.mp4", 10, "video/mp4")),
                        options = Options(),
                    ),
                ),
            )
            QueueService.start(context)
            withTimeout(60_000) {
                while (app.queue.snapshot().any { it.spec.id == id && !it.state.isFinishedNowForTest() }) delay(200)
            }
            delay(3_000)
            val manager = context.getSystemService(NotificationManager::class.java)
            val stillRunning = manager.activeNotifications.any { it.id == Notifications.ID && it.isOngoing }
            assertTrue("the service kept running after the last job", !stillRunning)
        }
}

private fun app.fmx.queue.JobState.isFinishedNowForTest(): Boolean =
    this is app.fmx.queue.JobState.Done || this is app.fmx.queue.JobState.Failed || this is app.fmx.queue.JobState.Stopped
