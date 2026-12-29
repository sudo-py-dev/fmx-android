package app.fmx.run

import app.fmx.tools.MediaInfo
import app.fmx.tools.StreamInfo
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.io.File

private const val MAX_INFO_STREAMS = 64

/** Probe output past this is tags nobody reads; it is not kept. */
private const val MAX_PROBE_CHARS = 4 * 1024 * 1024

/**
 * What FFprobe said about a file, or null when it said nothing usable.
 * A cover picture is not video, and a phone's turn swaps width and height.
 */
fun parseProbe(json: String): MediaInfo? {
    val root = runCatching { Json.parseToJsonElement(json) as? JsonObject }.getOrNull() ?: return null
    val format = root["format"] as? JsonObject
    var hasVideo = false
    var hasAudio = false
    var hasSubtitles = false
    var width: Int? = null
    var height: Int? = null
    var fps: Double? = null
    var sampleRate: Int? = null
    val streams = mutableListOf<StreamInfo>()
    val tags = audioTags(root)

    val list = root["streams"] as? JsonArray
    if (list != null) {
        list.take(MAX_INFO_STREAMS).forEachIndexed { index, element ->
            val stream = element as? JsonObject ?: return@forEachIndexed
            val cover = flag(stream.path("disposition", "attached_pic"))
            streams.add(
                StreamInfo(
                    index = int(stream["index"]) ?: index,
                    kind = text(stream["codec_type"]) ?: "unknown",
                    codec = text(stream["codec_name"]),
                    language = text(stream.path("tags", "language")),
                    isCover = cover,
                ),
            )
        }
        list.forEach { element ->
            val stream = element as? JsonObject ?: return@forEach
            when (text(stream["codec_type"])) {
                "audio" -> {
                    hasAudio = true
                    if (sampleRate == null) sampleRate = int(stream["sample_rate"])
                }

                "subtitle" -> {
                    hasSubtitles = true
                }

                "video" -> {
                    if (!hasVideo && !flag(stream.path("disposition", "attached_pic"))) {
                        hasVideo = true
                        var w = int(stream["width"])
                        var h = int(stream["height"])
                        if (onItsSide(rotation(stream))) {
                            val swap = w
                            w = h
                            h = swap
                        }
                        width = w
                        height = h
                        fps = rate(stream["avg_frame_rate"]) ?: rate(stream["r_frame_rate"])
                    }
                }
            }
        }
    }
    return MediaInfo(
        duration = duration(format?.get("duration")),
        hasVideo = hasVideo,
        hasAudio = hasAudio,
        width = width,
        height = height,
        fps = fps,
        hasSubtitles = hasSubtitles,
        sampleRate = sampleRate,
        streams = streams,
        tags = tags,
    )
}

/** Asks FFprobe about a file. Gives up after ten seconds. */
class Probe(
    private val runner: ProcessRunner,
    private val programs: Programs,
) {
    /** Why the last file could not be read: the program's own words. */
    @Volatile
    var lastReason: String = ""
        private set

    suspend fun inspect(file: File): MediaInfo? {
        lastReason = ""
        val lines = mutableListOf<String>()
        var kept = 0
        val result =
            withTimeoutOrNull(10_000) {
                runner.run(
                    listOf(
                        programs.ffprobe.path,
                        "-hide_banner",
                        "-v",
                        "error",
                        "-print_format",
                        "json",
                        "-show_format",
                        "-show_streams",
                        "-max_alloc",
                        "67108864",
                        // A crafted playlist must not make the probe reach
                        // the network or another file: local files only,
                        // the same guard the conversion inputs carry.
                        "-protocol_whitelist",
                        "file,pipe",
                        "file:" + file.path,
                    ),
                    programs.environment,
                ) { line ->
                    if (kept < MAX_PROBE_CHARS) {
                        lines.add(line)
                        kept += line.length
                    }
                }
            } ?: return null
        if (result.exitCode != 0) {
            lastReason = "ffprobe exit ${result.exitCode}: ${result.errorTail.takeLast(400)}".trim()
            return null
        }
        val info = parseProbe(lines.joinToString("\n"))
        if (info == null) lastReason = "ffprobe said nothing usable: ${lines.joinToString(" ").takeLast(300)}"
        return info
    }
}

private fun JsonObject.path(vararg keys: String): JsonElement? {
    var current: JsonElement = this
    keys.forEach { key ->
        current = (current as? JsonObject)?.get(key) ?: return null
    }
    return current
}

private fun text(value: JsonElement?): String? = (value as? JsonPrimitive)?.takeIf { it.isString }?.content?.takeIf { it.isNotBlank() }

private fun int(value: JsonElement?): Int? = (value as? JsonPrimitive)?.let { it.intOrNull ?: it.content.toIntOrNull() }?.takeIf { it > 0 }

private fun flag(value: JsonElement?): Boolean {
    val primitive = value as? JsonPrimitive ?: return false
    return primitive.content == "true" || (primitive.intOrNull ?: 0) != 0
}

private fun duration(value: JsonElement?): Double? {
    val primitive = value as? JsonPrimitive ?: return null
    val secs = primitive.doubleOrNull ?: primitive.content.toDoubleOrNull() ?: return null
    return if (secs.isFinite() && secs >= 0.0) secs else null
}

/** FFprobe writes a rate as `num/den`. */
private fun rate(value: JsonElement?): Double? {
    val raw = text(value) ?: return null
    val parts = raw.split('/')
    if (parts.size != 2) return null
    val num = parts[0].toDoubleOrNull() ?: return null
    val den = parts[1].toDoubleOrNull() ?: return null
    return if (den > 0.0 && num.isFinite()) num / den else null
}

private fun rotation(stream: JsonObject): Double? {
    val sides = stream["side_data_list"] as? JsonArray ?: return null
    return sides.firstNotNullOfOrNull { side ->
        (side as? JsonObject)?.get("rotation")?.jsonPrimitive?.doubleOrNull
    }
}

private fun onItsSide(degrees: Double?): Boolean = degrees != null && kotlin.math.abs(kotlin.math.abs(degrees) % 180.0 - 90.0) < 45.0

/** The three names people look for, from the file's tags or the sound stream's. */
private fun audioTags(root: JsonObject): Map<String, String> {
    val formatTags = (root["format"] as? JsonObject)?.get("tags") as? JsonObject
    val audio =
        (root["streams"] as? JsonArray)
            ?.mapNotNull { it as? JsonObject }
            ?.firstOrNull { text(it["codec_type"]) == "audio" }
    val audioTags = audio?.get("tags") as? JsonObject
    val found = mutableMapOf<String, String>()
    listOf("title", "artist", "album").forEach { key ->
        val value = tag(formatTags, key) ?: tag(audioTags, key)
        if (value != null) found[key] = value
    }
    return found
}

private fun tag(
    tags: JsonObject?,
    key: String,
): String? {
    val entry = tags?.entries?.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: return null
    return (entry.value as? JsonPrimitive)?.content?.takeIf { it.isNotBlank() }
}
