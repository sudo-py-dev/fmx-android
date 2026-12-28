package app.fmx.recipes

import app.fmx.tools.HwAccel
import app.fmx.tools.Input
import app.fmx.tools.MediaInfo
import app.fmx.tools.Options
import app.fmx.tools.Quality
import app.fmx.tools.Tool
import app.fmx.tools.VideoFormat
import app.fmx.tools.VideoSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CompressTest {
    private val info =
        MediaInfo(
            duration = 100.0,
            hasVideo = true,
            hasAudio = true,
            width = 1920,
            height = 1080,
            fps = 30.0,
            hasSubtitles = false,
            sampleRate = 48_000,
        )

    @Test
    fun aThirdOfTheFileIsTheSuggestion() {
        assertEquals(100, suggestedTargetMb(300L * 1024 * 1024, info))
        assertEquals(1, suggestedTargetMb(2L * 1024 * 1024, info))
    }

    @Test
    fun thePhonesOwnEncoderGetsTheSizeItNeeds() {
        val options =
            Options(
                quality = Quality.Medium,
                video = VideoSettings(hw = HwAccel.MediaCodec),
            )
        val plan = buildPlan(Tool.ToVideo(VideoFormat.Mp4), listOf(Input("/in/a.mkv", info)), "/out/o.mp4", options)
        val at = plan.args.indexOf("-c:v")
        assertEquals("h264_mediacodec", plan.args[at + 1])
        val bitrate = plan.args.indexOf("-b:v")
        assertEquals("6220800", plan.args[bitrate + 1])
        assertTrue(plan.args.containsAll(listOf("-pix_fmt", "nv12")))
    }

    @Test
    fun smallerUsesTheTargetSize() {
        val options = Options(targetSizeMb = 25)
        val plan = buildPlan(Tool.Simple.Compress, listOf(Input("/in/a.mkv", info)), "/out/o.mp4", options)
        val at = plan.args.indexOf("-b:v")
        val bits = plan.args[at + 1].toLong()
        assertTrue("bitrate $bits", bits in 1_800_000..2_100_000)
        assertEquals(100.0, plan.expectedSecs ?: 0.0, 0.000001)
    }
}
