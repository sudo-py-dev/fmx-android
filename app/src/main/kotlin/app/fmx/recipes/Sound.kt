package app.fmx.recipes

import app.fmx.tools.Input
import app.fmx.tools.Options
import app.fmx.tools.VideoFormat

internal const val MIN_SPEED = 0.25
internal const val MAX_SPEED = 4.0
private const val JOIN_SAMPLE_RATE = 48_000

/** A number as Rust's `Display` writes it: `2`, not `2.0`; `1.5`, not `1.500`. */
internal fun plain(value: Double): String =
    if (value == Math.floor(value) && !value.isInfinite()) {
        value.toLong().toString()
    } else {
        value.toString()
    }

/** Splits a speed factor into `atempo` stages, each within FFmpeg's 0.5 to 2.0. */
fun atempoChain(speed: Double): String {
    var remaining = speed.coerceIn(MIN_SPEED, MAX_SPEED)
    if (!remaining.isFinite() || remaining <= 0.0) remaining = 1.0
    val stages = mutableListOf<Double>()
    while (remaining > 2.0) {
        stages.add(2.0)
        remaining /= 2.0
    }
    while (remaining < 0.5) {
        stages.add(0.5)
        remaining /= 0.5
    }
    stages.add(remaining)
    return stages.joinToString(",") { "atempo=${plain(it)}" }
}

/** Encodes the sound again through `filter`, with everything else copied. */
internal fun withAudioFilter(
    input: Input,
    output: String,
    filter: String,
): Plan {
    var args = Args.base().input(input.path).flag("-af", filter)
    // Otherwise FFmpeg picks the container's usual encoder; for 3GP that is a
    // telephone one that takes no other sound.
    if (sameFormat(output) == VideoFormat.ThreeGp) args = args.flag("-c:a", "aac")
    return args
        .flag("-c:v", "copy")
        .output(output)
        .expect(input.info.duration)
}

internal fun volume(
    input: Input,
    output: String,
    opts: Options,
): Plan {
    val audio = withAudio(input)
    val gain =
        opts.audio.volumeDb
            .toDouble()
            .coerceIn(-MAX_VOLUME_DB.toDouble(), MAX_VOLUME_DB.toDouble())
    return withAudioFilter(audio, output, "volume=${fixed(gain, 1)}dB")
}

internal fun normalize(
    input: Input,
    output: String,
): Plan {
    val audio = withAudio(input)
    // The filter works at 192 kHz: go back to the rate of the source.
    val rate = audio.info.sampleRate ?: JOIN_SAMPLE_RATE
    // It hands over short sounds in one piece, too large for FLAC.
    val filter = "loudnorm=I=-16:TP=-1.5:LRA=11,aresample=$rate,asetnsamples=4096:p=0"
    return withAudioFilter(audio, output, filter)
}
