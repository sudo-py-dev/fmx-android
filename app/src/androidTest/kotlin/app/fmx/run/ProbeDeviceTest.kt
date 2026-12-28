package app.fmx.run

import android.content.Context
import android.system.Os
import android.system.OsConstants
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ProbeDeviceTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val work = File(context.cacheDir, "probe-test").apply { mkdirs() }
    private val programs = Programs(context, Dispatchers.IO)
    private val runner =
        ProcessRunner(context.cacheDir, Dispatchers.IO, kill = { pid ->
            Os.kill(pid, OsConstants.SIGKILL)
        })

    @Before
    fun setUp() =
        runBlocking {
            programs.prepare()
        }

    @Test
    fun aMadeUpVideoGivesItsNumbersBack() =
        runBlocking {
            val out = File(work, "probe.mp4")
            val made =
                runner.run(
                    listOf(
                        programs.ffmpeg.path,
                        "-y",
                        "-f",
                        "lavfi",
                        "-i",
                        "testsrc=d=2:size=320x240:rate=25",
                        "-f",
                        "lavfi",
                        "-i",
                        "sine=d=2",
                        "-c:v",
                        "libx264",
                        "-c:a",
                        "aac",
                        "-shortest",
                        out.path,
                    ),
                    programs.environment,
                ) { }
            assertEquals(made.errorTail, 0, made.exitCode)

            val info = Probe(runner, programs).inspect(out)
            assertTrue("nothing came back", info != null)
            assertEquals(320, info?.width)
            assertEquals(240, info?.height)
            assertTrue(info?.hasVideo == true)
            assertTrue(info?.hasAudio == true)
            assertEquals(2.0, info?.duration ?: 0.0, 0.5)
        }
}
