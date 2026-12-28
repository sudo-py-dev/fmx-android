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
    fun aPhotoOffersJpgPngAndWebp() {
        val offered = Catalog.toolsFor(listOf(FileKind.Picture)).flatMap { it.tools }
        assertTrue(offered.contains(Tool.ToImage(ImageFormat.Jpeg)))
        assertTrue(offered.contains(Tool.ToImage(ImageFormat.Png)))
        assertTrue(offered.contains(Tool.ToImage(ImageFormat.Webp)))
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
        assertFalse(offered.contains(Tool.Simple.EditTags))
        assertTrue(offered.all { it in Catalog.ready })
    }
}
