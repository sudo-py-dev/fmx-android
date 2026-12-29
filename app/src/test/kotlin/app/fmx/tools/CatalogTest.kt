package app.fmx.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test


class CatalogTest {
    private fun firstTools(kinds: List<FileKind>): List<Tool> = Catalog.toolsFor(kinds).firstOrNull()?.tools ?: emptyList()

    @Test
    fun aVideoOffersSmallerMp4Mp3AndGifFirst() {
        val offered = Catalog.toolsFor(listOf(FileKind.Video)).flatMap { it.tools }
        assertTrue(offered.contains(Tool.Simple.Compress))
        assertTrue(offered.contains(Tool.ToVideo(VideoFormat.Mp4)))
        assertTrue(offered.contains(Tool.ToAudio(AudioFormat.Mp3)))
        assertTrue(offered.contains(Tool.ToVideo(VideoFormat.Gif)))
    }

    @Test
    fun aSongOffersMp3M4aAndWav() {
        val offered = Catalog.toolsFor(listOf(FileKind.Audio)).flatMap { it.tools }
        assertTrue(offered.contains(Tool.ToAudio(AudioFormat.Mp3)))
        assertTrue(offered.contains(Tool.ToAudio(AudioFormat.M4a)))
        assertTrue(offered.contains(Tool.ToAudio(AudioFormat.Wav)))
        assertFalse(offered.contains(Tool.ToVideo(VideoFormat.Mp4)))
    }

    @Test
    fun aPhotoIsOfferedNoVideoOrSoundTool() {
        val offered = Catalog.toolsFor(listOf(FileKind.Picture)).flatMap { it.tools }
        assertTrue(offered.contains(Tool.Simple.Slideshow))
        assertTrue(offered.contains(Tool.ToImage(ImageFormat.Png)))
        assertTrue(offered.contains(Tool.Simple.RemoveImageMetadata))
        // JPEG XL has no encoder in the bundled FFmpeg, so it is not offered.
        assertFalse(offered.contains(Tool.ToImage(ImageFormat.Jxl)))
        assertFalse(offered.any { it is Tool.ToVideo || it is Tool.ToAudio })
        assertTrue(offered.all { FileKind.Picture in Catalog.takes(it) })
        // Joining pictures needs two of them, so it is a join, not a tool.
        assertFalse(offered.contains(Tool.Simple.JoinImages))
        assertTrue(Catalog.joinsFor(listOf(FileKind.Picture, FileKind.Picture)).contains(Tool.Simple.JoinImages))
    }

    @Test
    fun aSongIsOfferedNoPictureOrVideoOnlyTool() {
        val offered = Catalog.toolsFor(listOf(FileKind.Audio)).flatMap { it.tools }
        listOf(
            Tool.Simple.Crop,
            Tool.Simple.Rotate,
            Tool.Simple.Compress,
            Tool.Simple.ThumbnailSheet,
            Tool.Simple.ExtractFrames,
            Tool.Simple.ExtractSubtitles,
            Tool.Simple.RemoveAudio,
            Tool.Simple.Stabilize,
        ).forEach { assertFalse("$it for a song", offered.contains(it)) }
        assertTrue(offered.all { FileKind.Audio in Catalog.takes(it) })
    }

    @Test
    fun aVideoIsOfferedNoSoundOnlyTool() {
        val offered = Catalog.toolsFor(listOf(FileKind.Video)).flatMap { it.tools }
        listOf(
            Tool.Simple.WaveformVideo,
            Tool.Simple.AudioDenoise,
            Tool.Simple.TrimSilence,
            Tool.Simple.Karaoke,
        ).forEach { assertFalse("$it for a video", offered.contains(it)) }
        assertTrue(offered.all { FileKind.Video in Catalog.takes(it) })
    }

    @Test
    fun aToolWhoseOptionCannotBeSetIsNotOffered() {
        // Nothing waits for an option row any more: Trim, Crop, Rotate and
        // AddSubtitles are ready, and their rows are the UI slice.
        assertTrue(Catalog.waitingForOptions.isEmpty())
        val offered = Catalog.toolsFor(listOf(FileKind.Video)).flatMap { it.tools }
        assertTrue(offered.contains(Tool.Simple.Trim))
        assertTrue(offered.contains(Tool.Simple.Crop))
        assertTrue(offered.contains(Tool.Simple.Rotate))
        assertTrue(offered.contains(Tool.Simple.AddSubtitles))
    }

    @Test
    fun muxNeedsAVideoAndASong() {
        assertEquals(2, Catalog.needsFiles(Tool.Simple.Mux))
        assertTrue(Catalog.joinsFor(listOf(FileKind.Video, FileKind.Audio)).contains(Tool.Simple.Mux))
        assertFalse(Catalog.joinsFor(listOf(FileKind.Video, FileKind.Video)).contains(Tool.Simple.Mux))
        assertFalse(Catalog.toolsFor(listOf(FileKind.Video)).flatMap { it.tools }.contains(Tool.Simple.Mux))
    }

    @Test
    fun manyPhotosAndAVideoShowWhatFitsThemAllFirst() {
        val kinds = List(12) { FileKind.Picture } + FileKind.Video
        val first = firstTools(kinds)
        assertTrue(first.isNotEmpty())
        assertTrue(first.all { Catalog.skipped(it, kinds) == 0 })
        assertEquals(12, Catalog.skipped(Tool.ToVideo(VideoFormat.Mp4), kinds))
    }

    @Test
    fun aJoinNeedsTwoFiles() {
        assertEquals(2, Catalog.needsFiles(Tool.Simple.JoinVideo))
        assertTrue(Catalog.joinsFor(listOf(FileKind.Video)).contains(Tool.Simple.JoinVideo))
        assertFalse(Catalog.toolsFor(listOf(FileKind.Video)).flatMap { it.tools }.contains(Tool.Simple.JoinVideo))
    }

    @Test
    fun aToolThatIsNotReadyIsNeverShown() {
        val offered = Catalog.toolsFor(listOf(FileKind.Video, FileKind.Audio, FileKind.Picture)).flatMap { it.tools }
        assertTrue(offered.contains(Tool.Simple.EditTags))
        assertFalse(offered.contains(Tool.Simple.Download))
        assertFalse(offered.contains(Tool.Simple.MediaInfo))
        assertTrue(offered.all { it in Catalog.ready })
    }
}
