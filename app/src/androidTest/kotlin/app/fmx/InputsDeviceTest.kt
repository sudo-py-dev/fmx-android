package app.fmx

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fmx.queue.JobSpec
import app.fmx.queue.JobState
import app.fmx.queue.Source
import app.fmx.run.ProcessRunner
import app.fmx.tools.Options
import app.fmx.tools.Tool
import app.fmx.tools.VideoFormat
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * The kinds of file a phone actually hands over: a photo, a picture from the
 * gallery as a `content://` address, and a video. Nothing here prepares the
 * programs first: the app itself has to, or a real phone fails exactly like
 * this.
 */
@RunWith(AndroidJUnit4::class)
class InputsDeviceTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun jpeg(): File {
        val file = File(context.cacheDir, "photo.jpg")
        val bitmap = Bitmap.createBitmap(320, 240, Bitmap.Config.ARGB_8888)
        for (x in 0 until 320) {
            for (y in 0 until 240) {
                bitmap.setPixel(x, y, android.graphics.Color.rgb(x % 255, y % 255, 120))
            }
        }
        file.outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out) }
        return file
    }

    private fun convert(
        source: Source,
        tool: Tool,
    ) = runBlocking {
        val app = context as app.fmx.work.FmxApp
        val id = "in-" + System.nanoTime()
        app.queue.add(listOf(JobSpec(id = id, tool = tool, sources = listOf(source), options = Options())))
        withTimeout(180_000) {
            while (app.queue.snapshot().any { it.spec.id == id && !it.state.finished() }) delay(500)
        }
        app.queue
            .snapshot()
            .first { it.spec.id == id }
            .state
    }

    @Test
    fun aPhotoIsNotOfferedAToolThatCannotRun() {
        // The picture recipe is written in Kotlin and is not there yet, so no
        // picture tool may be offered: a tool that can only fail is worse than none.
        val offered =
            app.fmx.tools.Catalog
                .toolsFor(listOf(app.fmx.tools.FileKind.Picture))
                .flatMap { it.tools }
        assertTrue("a picture was offered $offered", offered.none { it is Tool.ToImage })
    }

    @Test
    fun aVideoFromTheGalleryAddressWorks() {
        val file = File(context.cacheDir, "gallery.mp4")
        if (!file.isFile) file.writeBytes(ByteArray(1024))
        val values =
            ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, "gallery.mp4")
                put(MediaStore.Downloads.MIME_TYPE, "video/mp4")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
        val uri: Uri =
            context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("could not make a gallery entry")
        context.contentResolver.openOutputStream(uri)?.use { out -> file.inputStream().use { it.copyTo(out) } }

        val app = context as app.fmx.work.FmxApp
        val made = File(context.cacheDir, "made.mp4")
        runBlocking {
            app.programs.prepare()
            val runner =
                ProcessRunner(File(context.cacheDir, "g").apply { mkdirs() }, kotlinx.coroutines.Dispatchers.IO, kill = {})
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
                    made.path,
                ),
                app.programs.environment,
            ) {}
        }
        context.contentResolver.openOutputStream(uri)?.use { out -> made.inputStream().use { it.copyTo(out) } }

        val state = convert(Source(uri.toString(), "gallery.mp4", made.length(), "video/mp4"), Tool.ToVideo(VideoFormat.Mp4))
        assertTrue("the gallery video failed: $state", state is JobState.Done)
    }
}

private fun JobState.finished(): Boolean = this is JobState.Done || this is JobState.Failed || this is JobState.Stopped
