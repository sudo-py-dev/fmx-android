package app.fmx.recipes

import app.fmx.tools.AudioFormat
import app.fmx.tools.Catalog
import app.fmx.tools.Device
import app.fmx.tools.Edit
import app.fmx.tools.FileKind
import app.fmx.tools.ImageFormat
import app.fmx.tools.Input
import app.fmx.tools.JoinLayout
import app.fmx.tools.MediaInfo
import app.fmx.tools.MediaToolOptions
import app.fmx.tools.Options
import app.fmx.tools.Orientation
import app.fmx.tools.Rect
import app.fmx.tools.Rotation
import app.fmx.tools.TagField
import app.fmx.tools.TagScope
import app.fmx.tools.Tool
import app.fmx.tools.VideoFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** Desktop parity: every ready tool builds a plan and names its result right. */
class ParityTest {
    private fun info(
        video: Boolean,
        audio: Boolean,
        width: Int? = null,
        height: Int? = null,
        duration: Double? = 60.0,
    ): MediaInfo =
        MediaInfo(
            duration = duration,
            hasVideo = video,
            hasAudio = audio,
            width = width,
            height = height,
            fps = if (video) 30.0 else null,
            hasSubtitles = true,
            sampleRate = if (audio) 48_000 else null,
        )

    private val video = Input("/in/clip.mp4", info(video = true, audio = true, width = 1280, height = 720))
    private val video2 = Input("/in/clip2.mp4", info(video = true, audio = true, width = 1280, height = 720))
    private val song = Input("/in/song.mp3", info(video = false, audio = true))
    private val song2 = Input("/in/song2.mp3", info(video = false, audio = true))
    private val photo = Input("/in/photo.jpg", info(video = true, audio = false, width = 800, height = 600, duration = null))
    private val photo2 = Input("/in/photo2.png", info(video = true, audio = false, width = 640, height = 480, duration = null))

    private fun optionsFor(tool: Tool): Options =
        when (tool) {
            Tool.Simple.Crop -> Options(edit = Edit(crop = Rect(x = 10, y = 10, w = 640, h = 360)))
            Tool.Simple.Rotate -> Options(orientation = Orientation(turns = 1))
            Tool.Simple.Trim -> Options(edit = Edit(trimStart = "0:05", trimEnd = "0:20"))
            Tool.Simple.AddSubtitles -> Options(edit = Edit(subtitle = "/in/subs.srt"))
            Tool.Simple.EditTags -> Options(mediaTools = MediaToolOptions(title = "T", artist = "A", album = "B"))
            else -> Options()
        }

    private fun inputsFor(tool: Tool): List<Input> =
        when (tool) {
            is Tool.ToImage, Tool.Simple.RemoveImageMetadata -> listOf(photo)
            is Tool.ToAudio, Tool.Simple.EditTags -> listOf(song)
            Tool.Simple.JoinImages, Tool.Simple.Slideshow -> listOf(photo, photo2)
            Tool.Simple.JoinAudio, Tool.Simple.AudioMix -> listOf(song, song2)
            Tool.Simple.JoinVideo, Tool.Simple.VideoMix -> listOf(video, video2)
            Tool.Simple.Mux -> listOf(video, song)
            Tool.Simple.Volume,
            Tool.Simple.Normalize, Tool.Simple.AudioDenoise, Tool.Simple.TrimSilence,
            Tool.Simple.Karaoke, Tool.Simple.WaveformVideo,
            -> listOf(song)
            else -> listOf(video)
        }

    @Test
    fun everyReadyToolBuildsAPlanWithTheRightEnding() {
        assertTrue("ready is not empty", Catalog.ready.isNotEmpty())
        Catalog.ready.forEach { tool ->
            val inputs = inputsFor(tool)
            val options = optionsFor(tool)
            val shape = resultShape(tool, inputs, options)
            val output = if (shape.many) "/out/result" else "/out/result.${shape.ext}"
            val plan =
                try {
                    buildPlan(tool, inputs, output, options)
                } catch (e: PlanException) {
                    fail("$tool threw ${e.error}")
                    throw e
                }
            assertTrue("$tool has arguments", plan.args.size > 4)
            val last = plan.args.last()
            if (shape.many) {
                assertTrue("$tool writes .${shape.ext} files, last=$last", last.endsWith(".${shape.ext}"))
            } else {
                assertEquals("$tool output", "file:/out/result.${shape.ext}", last)
            }
        }
    }
    @Test
    fun theCatalogOffersTheDesktopFormats() {
        assertEquals(16, VideoFormat.entries.size)
        VideoFormat.entries.forEach { assertTrue("ToVideo $it ready", Tool.ToVideo(it) in Catalog.ready) }
        assertEquals(19, AudioFormat.entries.size)
        AudioFormat.entries.forEach { assertTrue("ToAudio $it ready", Tool.ToAudio(it) in Catalog.ready) }
        assertEquals(10, Device.entries.size)
        Device.entries.forEach { assertTrue("ToDevice $it ready", Tool.ToDevice(it) in Catalog.ready) }
        assertEquals(
            listOf(
                "Png", "Jpeg", "Webp", "Bmp", "Tiff", "Gif", "Ico", "Tga",
                "Qoi", "Avif", "Jxl", "Pcx", "Ppm", "Pgm", "Pam",
            ),
            ImageFormat.entries.map { it.name },
        )
        ImageFormat.entries.forEach { format ->
            assertEquals("ToImage $format ready", format != ImageFormat.Jxl, Tool.ToImage(format) in Catalog.ready)
        }
        listOf(
            Tool.Simple.Trim, Tool.Simple.Crop, Tool.Simple.Rotate, Tool.Simple.AddSubtitles,
            Tool.Simple.EditTags, Tool.Simple.JoinImages, Tool.Simple.RemoveImageMetadata,
        ).forEach { assertTrue("$it ready", it in Catalog.ready) }
        assertTrue(Catalog.waitingForOptions.isEmpty())
        assertEquals(2, Catalog.needsFiles(Tool.Simple.JoinImages))
        assertEquals(setOf(FileKind.Picture), Catalog.takes(Tool.ToImage(ImageFormat.Png)))
        assertEquals(setOf(FileKind.Audio), Catalog.takes(Tool.Simple.EditTags))
        assertEquals(setOf(FileKind.Picture), Catalog.takes(Tool.Simple.JoinImages))
        assertEquals(setOf(FileKind.Picture), Catalog.takes(Tool.Simple.RemoveImageMetadata))
    }

    @Test
    fun imageResultsAreNamedByTheirFormat() {
        fun shape(tool: Tool, inputs: List<Input>) = resultShape(tool, inputs, Options())
        assertEquals(ResultShape("png", ResultKind.Picture), shape(Tool.Simple.JoinImages, listOf(photo, photo2)))
        assertEquals(ResultShape("jpg", ResultKind.Picture), shape(Tool.Simple.RemoveImageMetadata, listOf(photo)))
        assertEquals(ResultShape("png", ResultKind.Picture), shape(Tool.Simple.RemoveImageMetadata, listOf(photo2)))
        assertEquals(ResultShape("ico", ResultKind.Picture), shape(Tool.ToImage(ImageFormat.Ico), listOf(photo)))
        assertEquals(ResultShape("mp3", ResultKind.Audio), shape(Tool.Simple.EditTags, listOf(song)))
    }

    @Test
    fun toImageHonorsSizeRotationGrayscaleAndQuality() {
        val options = Options(imageMaxSide = 320, grayscale = true, imageRotation = Rotation.Clockwise)
        val plan = buildPlan(Tool.ToImage(ImageFormat.Jpeg), listOf(photo), "/out/r.jpg", options)
        val graph = plan.args[plan.args.indexOf("-vf") + 1]
        assertTrue(graph, graph.contains("min(320,iw)"))
        assertTrue(graph, graph.contains("transpose=1"))
        assertTrue(graph, graph.contains("format=gray"))
        assertTrue(plan.args.contains("mjpeg"))
        assertTrue(plan.args.contains("-q:v"))
        assertTrue(plan.args.contains("-frames:v"))

        val ico = buildPlan(Tool.ToImage(ImageFormat.Ico), listOf(photo), "/out/r.ico", Options())
        val icoGraph = ico.args[ico.args.indexOf("-vf") + 1]
        assertTrue(icoGraph, icoGraph.contains("min(256,iw)"))

        val webp = buildPlan(Tool.ToImage(ImageFormat.Webp), listOf(photo), "/out/r.webp", Options())
        assertTrue(webp.args.contains("libwebp"))
        assertTrue(webp.args.contains("-quality"))
        val avif = buildPlan(Tool.ToImage(ImageFormat.Avif), listOf(photo), "/out/r.avif", Options())
        assertTrue(avif.args.contains("libaom-av1"))
        assertTrue(avif.args.contains("-still-picture"))
    }

    @Test
    fun joinImagesHonorsLayoutSizeGapAndCrop() {
        val grid =
            buildPlan(
                Tool.Simple.JoinImages,
                listOf(photo, photo2),
                "/out/r.png",
                Options(joinLayout = JoinLayout.Grid2, collageSize = 1024, collageGap = 16, collageCrop = true),
            )
        val graph = grid.args[grid.args.indexOf("-filter_complex") + 1]
        assertTrue(graph, graph.contains("color=white:s=1024x1024"))
        assertTrue(graph, graph.contains("overlay="))
        assertTrue(graph, graph.contains("force_original_aspect_ratio=increase"))
        assertTrue(graph, graph.contains("crop="))

        val fitted =
            buildPlan(
                Tool.Simple.JoinImages,
                listOf(photo, photo2),
                "/out/r.png",
                Options(joinLayout = JoinLayout.Featured, collageCrop = false),
            )
        val fitGraph = fitted.args[fitted.args.indexOf("-filter_complex") + 1]
        assertTrue(fitGraph, fitGraph.contains("force_original_aspect_ratio=decrease"))
        assertTrue(fitGraph, fitGraph.contains("pad="))

        val vertical =
            buildPlan(Tool.Simple.JoinImages, listOf(photo, photo2), "/out/r.png", Options(joinLayout = JoinLayout.Vertical))
        val vGraph = vertical.args[vertical.args.indexOf("-filter_complex") + 1]
        assertTrue(vGraph, vGraph.contains("vstack=inputs=2"))
        val horizontal =
            buildPlan(Tool.Simple.JoinImages, listOf(photo, photo2), "/out/r.png", Options(joinLayout = JoinLayout.Horizontal))
        val hGraph = horizontal.args[horizontal.args.indexOf("-filter_complex") + 1]
        assertTrue(hGraph, hGraph.contains("hstack=inputs=2"))
    }

    @Test
    fun removeImageMetadataStripsAndKeepsTheFormat() {
        val plan = buildPlan(Tool.Simple.RemoveImageMetadata, listOf(photo), "/out/r.jpg", Options())
        val at = plan.args.indexOf("-map_metadata")
        assertTrue(plan.args.toString(), at >= 0 && plan.args[at + 1] == "-1")
        assertTrue(plan.args.contains("mjpeg"))
        assertEquals("file:/out/r.jpg", plan.args.last())
    }

    @Test
    fun editTagsScopesAndExtraTags() {
        val options =
            Options(
                mediaTools =
                    MediaToolOptions(
                        title = "T",
                        artist = "A",
                        tagScopes = listOf(TagScope.Stream, TagScope.Both, TagScope.File),
                        extraTags = listOf(TagField(key = "comment", value = "hi")),
                    ),
            )
        val plan = buildPlan(Tool.Simple.EditTags, listOf(song), "/out/r.mp3", options)
        assertTrue(plan.args.toString(), plan.args.contains("-metadata:s:a:0"))
        assertTrue(plan.args.contains("title=T"))
        assertEquals(2, plan.args.count { it == "artist=A" })
        assertTrue(plan.args.contains("comment=hi"))
    }

    private fun rejected(
        tool: Tool,
        inputs: List<Input>,
        options: Options = Options(),
    ): PlanError {
        try {
            buildPlan(tool, inputs, "/out/r.bin", options)
        } catch (e: PlanException) {
            return e.error
        }
        fail("$tool accepted $inputs")
        throw AssertionError("unreachable")
    }

    @Test
    fun theWrongKindOfFileIsRejected() {
        assertEquals(PlanError.NoVideoStream, rejected(Tool.ToImage(ImageFormat.Png), listOf(song)))
        assertEquals(PlanError.NoVideoStream, rejected(Tool.ToVideo(VideoFormat.Mp4), listOf(song)))
        assertEquals(PlanError.NoAudioStream, rejected(Tool.ToAudio(AudioFormat.Mp3), listOf(photo)))
        assertEquals(PlanError.NoAudioStream, rejected(Tool.Simple.EditTags, listOf(photo)))
        assertEquals(PlanError.WrongInputCount, rejected(Tool.Simple.JoinImages, listOf(photo)))
        assertEquals(PlanError.InvalidValue, rejected(Tool.Simple.JoinImages, listOf(photo, video)))
        assertEquals(PlanError.NoVideoStream, rejected(Tool.Simple.RemoveImageMetadata, listOf(song)))
        val heic = Input("/in/photo.heic", info(video = true, audio = false, width = 800, height = 600, duration = null))
        assertEquals(PlanError.InvalidValue, rejected(Tool.Simple.RemoveImageMetadata, listOf(heic)))
        assertEquals(PlanError.NoCropArea, rejected(Tool.Simple.Crop, listOf(video)))
        assertEquals(PlanError.NoRotation, rejected(Tool.Simple.Rotate, listOf(video)))
        assertEquals(PlanError.NoSubtitleFile, rejected(Tool.Simple.AddSubtitles, listOf(video)))
        assertFalse(Tool.Simple.Download in Catalog.ready)
        assertFalse(Tool.Simple.MediaInfo in Catalog.ready)
    }

    @Test
    fun trimFastCopiesAndTrimExactReencodes() {
        val window = Edit(trimStart = "5", trimEnd = "15")
        val fast = buildPlan(Tool.Simple.Trim, listOf(video), "/out/r.mp4", Options(edit = window))
        assertTrue(fast.args.toString(), fast.args.indexOf("-ss") < fast.args.indexOf("-i"))
        assertTrue(fast.args.contains("copy"))
        assertTrue(fast.args.contains("-avoid_negative_ts"))
        assertEquals(10.0, fast.expectedSecs)
        val exact = buildPlan(Tool.Simple.Trim, listOf(video), "/out/r.mp4", Options(edit = window, streamCopy = false))
        assertFalse(exact.args.contains("copy"))
        assertEquals(10.0, exact.expectedSecs)
    }

    @Test
    fun speedChangesSoundAndPictureTogether() {
        val both = buildPlan(Tool.Simple.Speed, listOf(video), "/out/r.mp4", Options(speed = 2f))
        assertTrue(both.args.toString(), both.args.any { it.startsWith("atempo=") })
        assertTrue(both.args.any { it.contains("setpts=PTS/2") })
        assertEquals(30.0, both.expectedSecs)
        val songOnly = buildPlan(Tool.Simple.Speed, listOf(song), "/out/r.mp3", Options(speed = 0.5f))
        assertTrue(songOnly.args.any { it.startsWith("atempo=") })
        assertFalse(songOnly.args.any { it.contains("setpts") })
        assertEquals(120.0, songOnly.expectedSecs)
        val clamped = buildPlan(Tool.Simple.Speed, listOf(song), "/out/r.mp3", Options(speed = 99f))
        assertTrue(clamped.args.toString(), clamped.args.any { it == "atempo=2,atempo=2" })
    }

    @Test
    fun badTagOptionsAreRejected() {
        val badFormat = Options(mediaTools = MediaToolOptions(tagFormat = AudioFormat.Wav))
        assertEquals(PlanError.InvalidValue, rejected(Tool.Simple.EditTags, listOf(song), badFormat))
        val bothCovers = Options(mediaTools = MediaToolOptions(cover = "/in/c.jpg", removeCover = true))
        assertEquals(PlanError.InvalidValue, rejected(Tool.Simple.EditTags, listOf(song), bothCovers))
        val generated = Options(mediaTools = MediaToolOptions(extraTags = listOf(TagField(key = "encoder", value = "x"))))
        assertEquals(PlanError.InvalidValue, rejected(Tool.Simple.EditTags, listOf(song), generated))
    }
}
