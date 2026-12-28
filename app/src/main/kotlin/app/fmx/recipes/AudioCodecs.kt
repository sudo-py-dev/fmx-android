package app.fmx.recipes

import app.fmx.tools.AudioFormat
import app.fmx.tools.Options
import app.fmx.tools.VideoFormat

internal fun audioRate(
    opts: Options,
    high: String,
    medium: String,
    low: String,
): String {
    val wanted = opts.audio.bitrateKbps
    return if (wanted != null) "${wanted.coerceIn(8, MAX_AUDIO_KBPS)}k" else opts.quality.pick(high, medium, low)
}

private fun encoderRates(encoder: String): List<Int> =
    when (encoder) {
        "libopus" -> listOf(8_000, 12_000, 16_000, 24_000, 48_000)
        "libmp3lame" -> listOf(8_000, 11_025, 12_000, 16_000, 22_050, 24_000, 32_000, 44_100, 48_000)
        "mp2", "ac3" -> listOf(32_000, 44_100, 48_000)
        "wmav2" -> listOf(8_000, 11_025, 16_000, 22_050, 32_000, 44_100, 48_000)
        "libopencore_amrnb" -> listOf(8_000)
        else -> emptyList()
    }

internal fun fittingRate(
    encoder: String,
    wanted: Int,
): Int {
    val rates = encoderRates(encoder)
    return rates.firstOrNull { it >= wanted } ?: rates.lastOrNull() ?: wanted
}

internal fun audioTail(
    codec: List<String>,
    opts: Options,
): List<String> {
    val encoder = codec.getOrNull(1) ?: ""
    val out = mutableListOf<String>()
    val sampleRate = opts.audio.sampleRate
    if (sampleRate != null && codec.none { it == "-ar" }) {
        out.addAll(listOf("-ar", fittingRate(encoder, sampleRate).toString()))
    }
    opts.audio.channels
        .count()
        ?.let { out.addAll(listOf("-ac", it.toString())) }
    val gain = opts.audio.volumeDb.coerceIn(-MAX_VOLUME_DB, MAX_VOLUME_DB)
    if (kotlin.math.abs(gain) >= 0.1f) out.addAll(listOf("-af", "volume=${fixed(gain.toDouble(), 1)}dB"))
    return out
}

internal fun audioCodecForVideo(
    format: VideoFormat,
    opts: Options,
): List<String> {
    val br = audioRate(opts, "192k", "160k", "128k")
    val out =
        when (format) {
            VideoFormat.Gif, VideoFormat.Webp -> return listOf("-an")
            VideoFormat.Webm -> listOf("-c:a", "libopus", "-b:a", audioRate(opts, "160k", "128k", "96k"))
            VideoFormat.Avi -> listOf("-c:a", "libmp3lame", "-b:a", br)
            VideoFormat.Swf -> listOf("-c:a", "libmp3lame", "-b:a", br, "-ar", "44100")
            VideoFormat.Wmv -> listOf("-c:a", "wmav2", "-b:a", br)
            VideoFormat.Mpg -> listOf("-c:a", "mp2", "-b:a", audioRate(opts, "256k", "192k", "160k"))
            VideoFormat.Vob -> listOf("-c:a", "ac3", "-b:a", audioRate(opts, "384k", "256k", "192k"))
            VideoFormat.Ogv -> listOf("-c:a", "libvorbis", "-q:a", opts.quality.pick("7", "5", "3"))
            VideoFormat.ThreeGp -> listOf("-c:a", "aac", "-b:a", audioRate(opts, "96k", "96k", "64k"), "-ac", "1")
            else -> listOf("-c:a", "aac", "-b:a", br)
        }
    return out + audioTail(out, opts)
}

internal fun audioCodec(
    format: AudioFormat,
    opts: Options,
): List<String> {
    val br = audioRate(opts, "256k", "192k", "128k")
    val out =
        when (format) {
            AudioFormat.Mp3 -> listOf("-c:a", "libmp3lame", "-b:a", audioRate(opts, "320k", "192k", "128k"))
            AudioFormat.Aac, AudioFormat.M4a, AudioFormat.Mka -> listOf("-c:a", "aac", "-b:a", br)
            AudioFormat.M4r -> listOf("-c:a", "aac", "-b:a", br, "-f", "ipod")
            AudioFormat.Flac -> listOf("-c:a", "flac")
            AudioFormat.Wav -> listOf("-c:a", "pcm_s16le")
            AudioFormat.Aiff, AudioFormat.Caf, AudioFormat.Au -> listOf("-c:a", "pcm_s16be")
            AudioFormat.Alac -> listOf("-c:a", "alac")
            AudioFormat.Wv -> listOf("-c:a", "wavpack")
            AudioFormat.Ogg -> listOf("-c:a", "libvorbis", "-q:a", opts.quality.pick("8", "6", "4"))
            AudioFormat.Opus -> listOf("-c:a", "libopus", "-b:a", audioRate(opts, "160k", "128k", "96k"))
            AudioFormat.Wma -> listOf("-c:a", "wmav2", "-b:a", br)
            AudioFormat.Ac3 -> listOf("-c:a", "ac3", "-b:a", audioRate(opts, "448k", "384k", "256k"))
            AudioFormat.Mp2 -> listOf("-c:a", "mp2", "-b:a", br)
            AudioFormat.Mmf -> listOf("-c:a", "adpcm_yamaha", "-ar", "22050", "-ac", "1")
            AudioFormat.Amr -> listOf("-c:a", "libopencore_amrnb", "-ar", "8000", "-ac", "1", "-b:a", "12.2k")
        }
    return out + audioTail(out, opts)
}
