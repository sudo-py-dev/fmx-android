package app.fmx.recipes

import app.fmx.tools.Input
import app.fmx.tools.Options
import app.fmx.tools.Tool
import app.fmx.tools.VideoFormat

/** Where a finished file belongs, as the recipe makes it, never as the input was. */
enum class ResultKind { Video, Audio, Picture, Document }

/**
 * What a tool writes: the ending its recipe encodes, where it belongs, and
 * whether the output path is a folder of files (Split, ExtractFrames) rather
 * than one file. The runner names and saves by this, so subtitles are `.srt`,
 * a thumbnail sheet is `.png` and a waveform is a video, whatever came in.
 */
data class ResultShape(
    val ext: String,
    val kind: ResultKind,
    val many: Boolean = false,
)

fun resultShape(
    tool: Tool,
    inputs: List<Input>,
    options: Options,
): ResultShape {
    val first = inputs.firstOrNull()
    val hasVideo = first?.info?.hasVideo == true
    val path = first?.path ?: ""

    fun video(ext: String) = ResultShape(ext, ResultKind.Video)

    fun audio(ext: String) = ResultShape(ext, ResultKind.Audio)

    fun asInput(): ResultShape = if (hasVideo) video(copyContainerExt(path)) else audio(copyContainerExt(path))
    return when (tool) {
        is Tool.ToVideo -> {
            if (tool.format.isAnimation()) {
                ResultShape(tool.format.ext, ResultKind.Picture)
            } else {
                video(tool.format.ext)
            }
        }

        is Tool.ToAudio -> {
            audio(tool.format.ext)
        }

        is Tool.ToImage -> {
            ResultShape(tool.format.ext, ResultKind.Picture)
        }

        is Tool.ToDevice -> {
            video(VideoFormat.Mp4.ext)
        }

        is Tool.Simple -> {
            when (tool) {
                Tool.Simple.Compress,
                Tool.Simple.JoinVideo,
                Tool.Simple.VideoMix,
                Tool.Simple.Slideshow,
                Tool.Simple.WaveformVideo,
                Tool.Simple.Stabilize,
                Tool.Simple.Denoise,
                Tool.Simple.Sharpen,
                -> {
                    video(VideoFormat.Mp4.ext)
                }

                Tool.Simple.Crop, Tool.Simple.Rotate, Tool.Simple.Delogo -> {
                    video(sameFormat(path).ext)
                }

                // Matroska takes the copied tracks and subtitle tracks as they are.
                Tool.Simple.Mux, Tool.Simple.AddSubtitles -> {
                    video("mkv")
                }

                Tool.Simple.RemoveAudio -> {
                    video(copyContainerExt(path))
                }

                Tool.Simple.ExtractSubtitles -> {
                    ResultShape("srt", ResultKind.Document)
                }

                Tool.Simple.ExtractFrames -> {
                    ResultShape(options.frameFormat.ext, ResultKind.Picture, many = true)
                }

                Tool.Simple.ThumbnailSheet -> {
                    ResultShape("png", ResultKind.Picture)
                }

                Tool.Simple.JoinAudio, Tool.Simple.AudioMix -> {
                    audio(options.joinAudioFormat.ext)
                }

                Tool.Simple.AudioDenoise, Tool.Simple.TrimSilence, Tool.Simple.Karaoke -> {
                    audio("flac")
                }

                Tool.Simple.EditTags -> {
                    audio(options.mediaTools.tagFormat.ext)
                }

                // These keep the picture when there is one, and are sound alone otherwise.
                Tool.Simple.Reverse, Tool.Simple.Fade -> {
                    if (hasVideo) video("mkv") else audio("flac")
                }

                Tool.Simple.Volume, Tool.Simple.Normalize -> {
                    if (hasVideo) video(sameFormat(path).ext) else audio(copyContainerExt(path))
                }

                Tool.Simple.Speed -> {
                    if (hasVideo) video(sameFormat(path).ext) else audio(copyContainerExt(path))
                }

                Tool.Simple.Trim -> {
                    if (options.streamCopy || !hasVideo) asInput() else video(sameFormat(path).ext)
                }

                Tool.Simple.Split -> {
                    asInput().copy(many = true)
                }

                Tool.Simple.Repair -> {
                    asInput()
                }

                // A collage or strip is always a PNG, as on the desktop.
                Tool.Simple.JoinImages -> {
                    ResultShape("png", ResultKind.Picture)
                }

                // The format is kept, so the ending is kept too.
                Tool.Simple.RemoveImageMetadata -> {
                    ResultShape(pictureExt(path), ResultKind.Picture)
                }

                Tool.Simple.MediaInfo, Tool.Simple.Download -> {
                    ResultShape(copyContainerExt(path), ResultKind.Document)
                }
            }
        }
    }
}

/** A picture ending FFmpeg can write again, or PNG when the name claims none. */
internal fun pictureExt(path: String): String {
    val ext = path.substringAfterLast('.', "").lowercase()
    val known =
        listOf(
            "png", "jpg", "jpeg", "webp", "bmp", "tif", "tiff", "gif", "ico",
            "tga", "qoi", "avif", "jxl", "pcx", "ppm", "pgm", "pam",
        )
    return if (ext in known) ext else "png"
}
