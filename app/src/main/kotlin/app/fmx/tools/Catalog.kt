package app.fmx.tools

import app.fmx.R

enum class FileKind { Video, Audio, Picture, Other }

/** A group of tools under one heading, as the desktop's categories. */
data class ToolGroup(
    val title: Int,
    val tools: List<Tool>,
    val isMore: Boolean = false,
)

/**
 * Which tools the app offers for the files at hand. A tool that is not
 * finished is never offered, and a tool that would leave a file out says so.
 */
object Catalog {
    /**
     * The tools that work today: every desktop format whose encoder the
     * bundled FFmpeg has, and every simple tool with a recipe. Not ready:
     * JPEG XL (no libjxl encoder in the bundled FFmpeg), MediaInfo (a
     * screen, not a recipe) and Download (its own decision, not a recipe).
     * APE is not a format here at all; see Formats.kt.
     */
    val ready: Set<Tool> =
        setOf(
            Tool.Simple.Compress,
            Tool.Simple.Trim,
            Tool.Simple.Crop,
            Tool.Simple.Rotate,
            Tool.Simple.AddSubtitles,
            Tool.Simple.Split,
            Tool.Simple.Speed,
            Tool.Simple.RemoveAudio,
            Tool.Simple.Mux,
            Tool.Simple.JoinVideo,
            Tool.Simple.Slideshow,
            Tool.Simple.JoinAudio,
            Tool.Simple.AudioMix,
            Tool.Simple.VideoMix,
            Tool.Simple.Delogo,
            Tool.Simple.ExtractSubtitles,
            Tool.Simple.ExtractFrames,
            Tool.Simple.Volume,
            Tool.Simple.EditTags,
            Tool.Simple.Normalize,
            Tool.Simple.Repair,
            Tool.Simple.Reverse,
            Tool.Simple.Fade,
            Tool.Simple.Stabilize,
            Tool.Simple.Denoise,
            Tool.Simple.Sharpen,
            Tool.Simple.AudioDenoise,
            Tool.Simple.TrimSilence,
            Tool.Simple.Karaoke,
            Tool.Simple.ThumbnailSheet,
            Tool.Simple.WaveformVideo,
            Tool.Simple.JoinImages,
            Tool.Simple.RemoveImageMetadata,
        ) +
            VideoFormat.entries.map { Tool.ToVideo(it) } +
            AudioFormat.entries.map { Tool.ToAudio(it) } +
            Device.entries.map { Tool.ToDevice(it) } +
            ImageFormat.entries.filter { it != ImageFormat.Jxl }.map { Tool.ToImage(it) }

    /**
     * Recipes whose one required option has no row on the Options screen
     * yet. Empty: Trim, Crop, Rotate and AddSubtitles joined [ready] with
     * the desktop-parity recipes; their option rows are the UI slice.
     */
    val waitingForOptions: Set<Tool> = emptySet()

    /** How many files a tool needs before it can be offered at all. */
    fun needsFiles(tool: Tool): Int =
        when (tool) {
            Tool.Simple.JoinVideo, Tool.Simple.JoinAudio, Tool.Simple.AudioMix,
            Tool.Simple.VideoMix, Tool.Simple.Mux, Tool.Simple.JoinImages,
            -> 2

            else -> 1
        }

    /**
     * The kinds of file a tool can take. Every tool is named: a photo is
     * never offered a video or sound tool, and a song never a picture one.
     */
    fun takes(tool: Tool): Set<FileKind> =
        when (tool) {
            is Tool.ToVideo, is Tool.ToDevice -> {
                setOf(FileKind.Video)
            }

            is Tool.ToAudio -> {
                setOf(FileKind.Video, FileKind.Audio)
            }

            is Tool.ToImage -> {
                setOf(FileKind.Picture)
            }

            is Tool.Simple -> {
                when (tool) {
                    Tool.Simple.JoinVideo, Tool.Simple.VideoMix, Tool.Simple.Compress,
                    Tool.Simple.Crop, Tool.Simple.Rotate, Tool.Simple.RemoveAudio,
                    Tool.Simple.Stabilize, Tool.Simple.Denoise, Tool.Simple.Sharpen,
                    Tool.Simple.Delogo, Tool.Simple.AddSubtitles, Tool.Simple.ExtractSubtitles,
                    Tool.Simple.ExtractFrames, Tool.Simple.ThumbnailSheet,
                    -> setOf(FileKind.Video)

                    Tool.Simple.JoinAudio, Tool.Simple.AudioMix, Tool.Simple.WaveformVideo,
                    Tool.Simple.AudioDenoise, Tool.Simple.TrimSilence, Tool.Simple.Karaoke,
                    Tool.Simple.EditTags,
                    -> setOf(FileKind.Audio)

                    Tool.Simple.Trim, Tool.Simple.Split, Tool.Simple.Speed, Tool.Simple.Volume,
                    Tool.Simple.Normalize, Tool.Simple.Repair, Tool.Simple.Reverse,
                    Tool.Simple.Fade, Tool.Simple.Mux,
                    -> setOf(FileKind.Video, FileKind.Audio)

                    Tool.Simple.Slideshow -> setOf(FileKind.Video, FileKind.Picture)

                    Tool.Simple.JoinImages, Tool.Simple.RemoveImageMetadata -> setOf(FileKind.Picture)

                    Tool.Simple.MediaInfo -> setOf(FileKind.Video, FileKind.Audio, FileKind.Picture)

                    Tool.Simple.Download -> emptySet()
                }
            }
        }

    /** The order a person looks for: MP4, MP3, Smaller, then the rest. */
    fun rank(tool: Tool): Int =
        when {
            tool == Tool.ToVideo(VideoFormat.Mp4) -> 0
            tool == Tool.ToAudio(AudioFormat.Mp3) -> 1
            tool == Tool.Simple.Compress -> 2
            tool is Tool.ToVideo -> 3
            tool is Tool.ToAudio -> 4
            tool is Tool.ToImage -> 5
            else -> 10 + (if (tool is Tool.Simple) tool.ordinal else 0)
        }

    /** How many of the files this tool would leave out. */
    fun skipped(
        tool: Tool,
        kinds: List<FileKind>,
    ): Int = kinds.count { it !in takes(tool) }

    /** The tools that fit every file first, then the ones that fit each kind. */
    fun toolsFor(kinds: List<FileKind>): List<ToolGroup> {
        val known = kinds.filter { it != FileKind.Other }.distinct()
        if (known.isEmpty()) return emptyList()
        val all = ready.filter { needsFiles(it) <= 1 }.sortedBy { rank(it) }
        val fitsAll = all.filter { skipped(it, kinds) == 0 }
        val groups = mutableListOf<ToolGroup>()
        if (fitsAll.isNotEmpty()) groups.add(ToolGroup(R.string.fits_all, fitsAll))
        known.forEach { kind ->
            val fits = all.filter { it !in fitsAll && kind in takes(it) }
            if (fits.isNotEmpty()) groups.add(ToolGroup(titleOf(kind), fits))
        }
        return groups
    }

    /** The tools for more than one file: the joins and the mixes. */
    fun joinsFor(kinds: List<FileKind>): List<Tool> =
        ready.filter { tool ->
            needsFiles(tool) > 1 &&
                skipped(tool, kinds) == 0 &&
                // Mux takes the picture of one file and the sound of another.
                (tool != Tool.Simple.Mux || (FileKind.Video in kinds && FileKind.Audio in kinds))
        }

    private fun titleOf(kind: FileKind): Int =
        when (kind) {
            FileKind.Video -> R.string.video
            FileKind.Audio -> R.string.audio
            FileKind.Picture -> R.string.image
            FileKind.Other -> R.string.document
        }
}
