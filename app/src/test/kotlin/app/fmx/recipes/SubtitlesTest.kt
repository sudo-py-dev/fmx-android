package app.fmx.recipes

import app.fmx.tools.Input
import app.fmx.tools.MediaInfo
import app.fmx.tools.Options
import app.fmx.tools.Tool
import app.fmx.tools.VideoFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SubtitlesTest {
    private val input =
        Input(
            "/in/a.mkv",
            MediaInfo(
                duration = 100.0,
                hasVideo = true,
                hasAudio = true,
                width = 1920,
                height = 1080,
                fps = 30.0,
                hasSubtitles = false,
                sampleRate = 48_000,
            ),
        )

    private fun plan(fontsDir: String?): Plan {
        val options = Options(edit = Options().edit.copy(subtitle = "/in/sub.srt"))
        return buildPlan(Tool.ToVideo(VideoFormat.Mp4), listOf(input), "/out/o.mp4", options, fontsDir)
    }

    @Test
    fun subtitlesUseThePhonesFonts() {
        val args = plan("/f").args
        val filter = args[args.indexOf("-vf") + 1]
        assertTrue(filter, filter.contains("subtitles=filename=/in/sub.srt:fontsdir=/f"))
    }

    @Test
    fun withoutAFontsFolderNothingChanges() {
        val args = plan(null).args
        val filter = args[args.indexOf("-vf") + 1]
        assertEquals(true, filter.contains("subtitles=filename=/in/sub.srt"))
        assertEquals(false, filter.contains("fontsdir"))
    }
}
