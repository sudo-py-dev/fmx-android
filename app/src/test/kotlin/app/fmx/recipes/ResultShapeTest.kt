package app.fmx.recipes

import app.fmx.tools.AudioFormat
import app.fmx.tools.ImageFormat
import app.fmx.tools.Input
import app.fmx.tools.MediaInfo
import app.fmx.tools.Options
import app.fmx.tools.Tool
import app.fmx.tools.VideoFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The result is named by what the recipe makes, never by what came in. */
class ResultShapeTest {
    private fun info(
        video: Boolean,
        audio: Boolean,
    ): MediaInfo =
        MediaInfo(
            duration = 60.0,
            hasVideo = video,
            hasAudio = audio,
            width = if (video) 1280 else null,
            height = if (video) 720 else null,
            fps = if (video) 30.0 else null,
            hasSubtitles = true,
            sampleRate = if (audio) 48_000 else null,
        )

    private val video = Input("/in/clip.mkv", info(video = true, audio = true))
    private val song = Input("/in/song.mp3", info(video = false, audio = true))

    private fun shape(
        tool: Tool,
        input: Input = video,
        options: Options = Options(),
    ): ResultShape = resultShape(tool, listOf(input), options)

    @Test
    fun subtitlesAreSrtNotMp4() {
        val shape = shape(Tool.Simple.ExtractSubtitles)
        assertEquals("srt", shape.ext)
        assertEquals(ResultKind.Document, shape.kind)
        assertFalse(shape.many)
    }

    @Test
    fun aThumbnailSheetIsPng() {
        val shape = shape(Tool.Simple.ThumbnailSheet)
        assertEquals("png", shape.ext)
        assertEquals(ResultKind.Picture, shape.kind)
    }

    @Test
    fun aWaveformIsAVideoNotASong() {
        val shape = shape(Tool.Simple.WaveformVideo, song)
        assertEquals("mp4", shape.ext)
        assertEquals(ResultKind.Video, shape.kind)
    }

    @Test
    fun splitAndFramesWriteManyFiles() {
        val split = shape(Tool.Simple.Split)
        assertTrue(split.many)
        assertEquals("mkv", split.ext)
        assertEquals(ResultKind.Video, split.kind)

        val frames = shape(Tool.Simple.ExtractFrames, options = Options(frameFormat = ImageFormat.Png))
        assertTrue(frames.many)
        assertEquals("png", frames.ext)
        assertEquals(ResultKind.Picture, frames.kind)
    }

    @Test
    fun reverseAndFadeFollowTheTracks() {
        assertEquals(ResultShape("mkv", ResultKind.Video), shape(Tool.Simple.Reverse))
        assertEquals(ResultShape("flac", ResultKind.Audio), shape(Tool.Simple.Reverse, song))
        assertEquals(ResultShape("flac", ResultKind.Audio), shape(Tool.Simple.Fade, song))
    }

    @Test
    fun volumeKeepsThePictureWhenThereIsOne() {
        assertEquals(ResultShape("mkv", ResultKind.Video), shape(Tool.Simple.Volume))
        assertEquals(ResultShape("mp3", ResultKind.Audio), shape(Tool.Simple.Volume, song))
        assertEquals(ResultShape("mp3", ResultKind.Audio), shape(Tool.Simple.Normalize, song))
    }

    @Test
    fun formatToolsUseTheirFormat() {
        assertEquals(ResultShape("webm", ResultKind.Video), shape(Tool.ToVideo(VideoFormat.Webm)))
        assertEquals(ResultShape("gif", ResultKind.Picture), shape(Tool.ToVideo(VideoFormat.Gif)))
        assertEquals(ResultShape("flac", ResultKind.Audio), shape(Tool.ToAudio(AudioFormat.Flac), song))
        assertEquals(
            ResultShape("wav", ResultKind.Audio),
            shape(Tool.Simple.JoinAudio, song, Options(joinAudioFormat = AudioFormat.Wav)),
        )
    }

    @Test
    fun copyToolsKeepAContainerThatTakesTheTracks() {
        assertEquals("mkv", shape(Tool.Simple.Mux).ext)
        assertEquals("mkv", shape(Tool.Simple.AddSubtitles).ext)
        assertEquals("mkv", shape(Tool.Simple.RemoveAudio).ext)
        assertEquals("mp3", shape(Tool.Simple.Split, song).ext)
        assertEquals(ResultKind.Audio, shape(Tool.Simple.Split, song).kind)
    }
}
