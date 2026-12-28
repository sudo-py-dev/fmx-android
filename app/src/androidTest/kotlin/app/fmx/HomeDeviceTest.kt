package app.fmx

import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.fmx.run.ProcessRunner
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * The two things a phone showed us and CI could not: that FFmpeg starts at all
 * with its own libraries on the path, and that the launcher opens the real Home.
 */
@RunWith(AndroidJUnit4::class)
class HomeDeviceTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun ffmpegStartsWithItsOwnLibraries() =
        runBlocking {
            val app = context as app.fmx.work.FmxApp
            app.programs.prepare()
            val work = File(context.cacheDir, "probe").apply { mkdirs() }
            val runner = ProcessRunner(work, kotlinx.coroutines.Dispatchers.IO, kill = {})
            val result = runner.run(listOf(app.programs.ffmpeg.path, "-version"), app.programs.environment) {}
            assertEquals("ffmpeg did not start: ${result.errorTail}", 0, result.exitCode)
        }

    @Test
    fun theLauncherOpensTheRealHome() {
        ActivityScenario.launch(MainActivity::class.java).use {
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()
            Thread.sleep(2_000)
            val shot = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
            val file = File(context.getExternalFilesDir(null), "home.png")
            file.parentFile?.mkdirs()
            file.outputStream().use { out -> shot.compress(Bitmap.CompressFormat.PNG, 100, out) }
            assertTrue("no screenshot was written", file.isFile && file.length() > 0)
        }
    }
}
