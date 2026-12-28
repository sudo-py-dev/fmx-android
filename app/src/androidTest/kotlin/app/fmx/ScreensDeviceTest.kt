package app.fmx

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.fmx.queue.JobSpec
import app.fmx.queue.Source
import app.fmx.run.ProcessRunner
import app.fmx.tools.Options
import app.fmx.tools.Tool
import app.fmx.tools.VideoFormat
import app.fmx.ui.FmxViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Walks the app the way a person does and keeps a picture of each screen, so
 * the look and the back behaviour can be looked at after CI has finished.
 */
@RunWith(AndroidJUnit4::class)
class ScreensDeviceTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun shot(name: String) {
        InstrumentationRegistry.getInstrumentation().waitForIdleSync()
        Thread.sleep(1_200)
        val bitmap: Bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        val file = File(context.getExternalFilesDir(null), "$name.png")
        file.parentFile?.mkdirs()
        file.outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
    }

    private fun model(): FmxViewModel = ViewModelProvider(compose.activity)[FmxViewModel::class.java]

    @Test
    fun everyScreenAndTheWayBack() =
        runBlocking {
            shot("1-home")

            val source = File(context.cacheDir, "shot.mp4")
            if (!source.isFile) {
                val app = context as app.fmx.work.FmxApp
                app.programs.prepare()
                val work = File(context.cacheDir, "shot").apply { mkdirs() }
                ProcessRunner(work, Dispatchers.IO, kill = {}).run(
                    listOf(
                        app.programs.ffmpeg.path,
                        "-y",
                        "-f",
                        "lavfi",
                        "-i",
                        "testsrc=size=640x360:rate=15:duration=4",
                        "-c:v",
                        "libx264",
                        "-pix_fmt",
                        "yuv420p",
                        source.path,
                    ),
                    app.programs.environment,
                ) {}
            }
            val picked = Source("file://${source.path}", "holiday.mp4", source.length(), "video/mp4")

            compose.runOnUiThread { model().picked(listOf(picked)) }
            shot("2-choose")

            // The system's own back, from an inner screen: the app must stay open.
            InstrumentationRegistry.getInstrumentation().uiAutomation.performGlobalAction(
                android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK,
            )
            Thread.sleep(1_500)
            shot("3-after-back")
            assertFalse("back closed the app from Choose", compose.activity.isFinishing)

            compose.runOnUiThread { model().picked(listOf(picked)) }
            compose.runOnUiThread { model().chooseTool(Tool.ToVideo(VideoFormat.Mp4)) }
            shot("4-options")

            compose.runOnUiThread { model().start() }
            shot("5-converting")

            compose.runOnUiThread {
                model().queue.add(
                    listOf(
                        JobSpec(
                            id = "shot-fail-" + System.nanoTime(),
                            tool = Tool.ToVideo(VideoFormat.Mp4),
                            sources = listOf(Source("file:///no/such/file.mp4", "gone.mp4", 1000, "video/mp4")),
                            options = Options(),
                        ),
                    ),
                )
            }
            Thread.sleep(4_000)
            shot("6-failed")
        }
}
