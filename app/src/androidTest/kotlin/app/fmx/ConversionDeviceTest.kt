package app.fmx

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fmx.queue.JobSpec
import app.fmx.queue.JobState
import app.fmx.queue.Source
import app.fmx.run.ProcessRunner
import app.fmx.tools.Options
import app.fmx.tools.Tool
import app.fmx.tools.VideoFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * The whole way through: a real file, FFmpeg started with its own libraries,
 * the queue, and a result on the other side. If this is green, a conversion
 * works on the emulator and the only thing left between it and a phone is the
 * processor it runs on.
 */
@RunWith(AndroidJUnit4::class)
class ConversionDeviceTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun aRealFileGoesAllTheWayThrough() =
        runBlocking {
            val app = context as app.fmx.work.FmxApp
            // Only to make the fixture with FFmpeg itself; the job prepares its own.
            app.programs.prepare()
            // The conversion below must not need this: the job prepares its own.
            val work = File(context.cacheDir, "e2e").apply { mkdirs() }
            val runner = ProcessRunner(work, Dispatchers.IO, kill = {})
            val source = File(work, "in.mp4")
            val made =
                runner.run(
                    listOf(
                        app.programs.ffmpeg.path,
                        "-y",
                        "-f",
                        "lavfi",
                        "-i",
                        "testsrc=size=320x240:rate=15:duration=2",
                        "-c:v",
                        "libx264",
                        "-pix_fmt",
                        "yuv420p",
                        source.path,
                    ),
                    app.programs.environment,
                ) {}
            assertEquals("could not make the test video: ${made.errorTail}", 0, made.exitCode)

            val id = "e2e-" + System.nanoTime()
            app.queue.add(
                listOf(
                    JobSpec(
                        id = id,
                        tool = Tool.ToVideo(VideoFormat.Mp4),
                        sources = listOf(Source("file://${source.path}", "in.mp4", source.length(), "video/mp4")),
                        options = Options(),
                    ),
                ),
            )
            withTimeout(180_000) {
                while (app.queue.snapshot().any { it.spec.id == id && !it.state.isFinishedForTest() }) delay(500)
            }
            val job = app.queue.snapshot().first { it.spec.id == id }
            assertTrue("the conversion failed: ${job.state}", job.state is JobState.Done)
        }
}

private fun JobState.isFinishedForTest(): Boolean = this is JobState.Done || this is JobState.Failed || this is JobState.Stopped
