package app.fmx.recipes

import app.fmx.tools.Input
import app.fmx.tools.Options
import app.fmx.tools.SlideTransition
import app.fmx.tools.VideoFormat
import app.fmx.tools.VideoSettings

/** Still images are looped; animated GIFs are treated as video clips. */
internal fun slideIsPhoto(path: String): Boolean {
    val ext = path.substringAfterLast('.', "").lowercase()
    return ext in listOf("png", "jpg", "jpeg", "webp", "bmp", "tif", "tiff")
}

/**
 * An MP4 slideshow in input order, looping photos and keeping clip audio.
 * Transition overlaps are limited by adjacent durations and aligned to frames;
 * missing audio is filled with silence when another clip has audio.
 */
internal fun slideshow(
    inputs: List<Input>,
    output: String,
    opts: Options,
): Plan {
    requireCount(inputs, 1, false)
    validateSlideshow(opts)
    inputs.forEach { withVideo(it) }
    // Frame-aligned lengths make the xfade offsets and audio overlaps agree.
    val durations =
        inputs.map { input ->
            val seconds =
                if (slideIsPhoto(input.path)) {
                    opts.slideDuration.toDouble()
                } else {
                    input.info.duration ?: throw PlanException(PlanError.UnknownDuration)
                }
            if (!seconds.isFinite() || seconds < 2.0 / JOIN_FPS) throw PlanException(PlanError.UnknownDuration)
            Math.floor(seconds * JOIN_FPS) / JOIN_FPS
        }
    val withAudio = inputs.any { it.info.hasAudio && !slideIsPhoto(it.path) }
    var args = Args.base().flag("-filter_complex_threads", "1")
    val graph = StringBuilder()
    inputs.forEachIndexed { i, input ->
        args =
            if (slideIsPhoto(input.path)) {
                args.flag("-loop", "1").flag("-framerate", "30").input(input.path)
            } else {
                args.input(input.path)
            }
        val d = durations[i]
        graph.append(
            "[$i:v:0]scale=1280:720:force_original_aspect_ratio=decrease," +
                "pad=1280:720:(ow-iw)/2:(oh-ih)/2,setsar=1,fps=$JOIN_FPS," +
                "trim=duration=${fixed(d, 6)},settb=1/$JOIN_FPS,setpts=PTS-STARTPTS,format=yuv420p[v$i];",
        )
        if (withAudio) {
            if (input.info.hasAudio && !slideIsPhoto(input.path)) {
                graph.append(
                    "[$i:a:0]aresample=48000,aformat=sample_fmts=fltp:channel_layouts=stereo,apad," +
                        "atrim=duration=${fixed(d, 6)},asetpts=PTS-STARTPTS[a$i];",
                )
            } else {
                graph.append("anullsrc=r=48000:cl=stereo,atrim=duration=${fixed(d, 6)},asetpts=PTS-STARTPTS[a$i];")
            }
        }
    }
    var elapsed = durations[0]
    var video = "v0"
    var audio = "a0"
    val choices = listOf("fade", "slideleft", "slideright", "slideup", "slidedown")
    var seed = opts.slideRandomSeed
    for (i in 1 until inputs.size) {
        val nextVideo = "outv$i"
        val nextAudio = "outa$i"
        if (opts.slideTransition == SlideTransition.Cut) {
            graph.append("[$video][v$i]concat=n=2:v=1:a=0[$nextVideo];")
            if (withAudio) graph.append("[$audio][a$i]concat=n=2:v=0:a=1[$nextAudio];")
            elapsed += durations[i]
        } else {
            val overlap =
                (
                    Math
                        .floor(
                            minOf(
                                opts.slideTransitionDuration.toDouble(),
                                durations[i - 1] / 2.0,
                                durations[i] / 2.0,
                            ) * JOIN_FPS,
                        ).coerceAtLeast(1.0)
                ) / JOIN_FPS
            val transition =
                when (opts.slideTransition) {
                    SlideTransition.Fade -> "fade"
                    SlideTransition.SlideLeft -> "slideleft"
                    SlideTransition.SlideRight -> "slideright"
                    SlideTransition.SlideUp -> "slideup"
                    SlideTransition.SlideDown -> "slidedown"
                    SlideTransition.Random -> {
                        seed = seed * 6364136223846793005uL + 1uL
                        choices[((seed shr 32) % choices.size.toULong()).toInt()]
                    }
                    SlideTransition.Cut -> "fade"
                }
            val offset = elapsed - overlap
            graph.append(
                "[$video][v$i]xfade=transition=$transition:duration=${fixed(overlap, 6)}:" +
                    "offset=${fixed(offset, 6)}[$nextVideo];",
            )
            if (withAudio) {
                graph.append("[$audio][a$i]acrossfade=d=${fixed(overlap, 6)}[$nextAudio];")
            }
            elapsed += durations[i] - overlap
        }
        video = nextVideo
        audio = nextAudio
    }
    graph.setLength(graph.length - 1) // trailing semicolon
    args = args.flag("-filter_complex", graph.toString()).flag("-map", "[$video]")
    if (withAudio) args = args.flag("-map", "[$audio]")
    // The slideshow always outputs standard H.264 at its normalized frame rate.
    val encode = opts.copy(video = app.fmx.tools.VideoSettings())
    return args
        .extend(videoCodec(VideoFormat.Mp4, encode, inputs[0].info))
        .extend(if (withAudio) audioCodecForVideo(VideoFormat.Mp4, encode) else listOf("-an"))
        .extend(listOf("-movflags", "+faststart"))
        .output(output)
        .expect(elapsed)
}

private fun validateSlideshow(opts: Options) {
    val photo = opts.slideDuration
    if (!photo.isFinite() || photo < 1f || photo > 60f) throw PlanException(PlanError.InvalidValue)
    val transition = opts.slideTransitionDuration
    if (!transition.isFinite() || transition < 0.1f || transition > 5f) throw PlanException(PlanError.InvalidValue)
}
