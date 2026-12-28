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
    /** The tools whose recipes match the PC's, and so can be used today. */
    val ready: Set<Tool> =
        setOf(
            Tool.Simple.Compress,
            Tool.Simple.Trim,
            Tool.Simple.Split,
            Tool.Simple.Crop,
            Tool.Simple.Rotate,
            Tool.Simple.Speed,
            Tool.Simple.RemoveAudio,
            Tool.Simple.Mux,
            Tool.Simple.JoinVideo,
            Tool.Simple.Slideshow,
            Tool.Simple.JoinAudio,
            Tool.Simple.AudioMix,
            Tool.Simple.VideoMix,
            Tool.Simple.Delogo,
            Tool.Simple.AddSubtitles,
            Tool.Simple.ExtractSubtitles,
            Tool.Simple.ExtractFrames,
            Tool.Simple.Volume,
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
        ) +
            setOf(
                Tool.ToVideo(VideoFormat.Mp4),
                Tool.ToVideo(VideoFormat.Mp4Hevc),
                Tool.ToVideo(VideoFormat.Mkv),
                Tool.ToVideo(VideoFormat.Webm),
                Tool.ToVideo(VideoFormat.Mov),
                Tool.ToVideo(VideoFormat.Avi),
                Tool.ToVideo(VideoFormat.Gif),
                Tool.ToAudio(AudioFormat.Mp3),
                Tool.ToAudio(AudioFormat.M4a),
                Tool.ToAudio(AudioFormat.Wav),
                Tool.ToAudio(AudioFormat.Flac),
                Tool.ToAudio(AudioFormat.M4r),
                Tool.ToImage(ImageFormat.Jpeg),
                Tool.ToImage(ImageFormat.Png),
                Tool.ToImage(ImageFormat.Webp),
            )

    /** How many files a tool needs before it can be offered at all. */
    fun needsFiles(tool: Tool): Int =
        when (tool) {
            Tool.Simple.JoinVideo, Tool.Simple.JoinAudio, Tool.Simple.AudioMix, Tool.Simple.VideoMix -> 2
            else -> 1
        }

    /** The kinds of file a tool can take. */
    fun takes(tool: Tool): Set<FileKind> =
        when (tool) {
            is Tool.ToVideo -> setOf(FileKind.Video)
            is Tool.ToImage -> setOf(FileKind.Picture, FileKind.Video)
            is Tool.ToAudio -> setOf(FileKind.Video, FileKind.Audio)
            is Tool.ToDevice -> setOf(FileKind.Video)
            Tool.Simple.Mux, Tool.Simple.VideoMix, Tool.Simple.AddSubtitles, Tool.Simple.Compress -> setOf(FileKind.Video)
            Tool.Simple.JoinAudio, Tool.Simple.AudioMix -> setOf(FileKind.Audio)
            Tool.Simple.WaveformVideo -> setOf(FileKind.Audio)
            Tool.Simple.ExtractSubtitles, Tool.Simple.ExtractFrames -> setOf(FileKind.Video)
            else -> setOf(FileKind.Video, FileKind.Audio, FileKind.Picture)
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
    fun joinsFor(kinds: List<FileKind>): List<Tool> = ready.filter { needsFiles(it) > 1 && skipped(it, kinds) == 0 }

    private fun titleOf(kind: FileKind): Int =
        when (kind) {
            FileKind.Video -> R.string.video
            FileKind.Audio -> R.string.audio
            FileKind.Picture -> R.string.image
            FileKind.Other -> R.string.document
        }
}
