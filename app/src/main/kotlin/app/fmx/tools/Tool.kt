package app.fmx.tools

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

enum class Device { Iphone, Ipad, AndroidPhone, AndroidTablet, Psp, PsVita, Xbox, SmartTv, Youtube, Whatsapp }

/** What the person asked for. The names are the PC's `Tool`, so the answer key decodes. */
@Serializable(with = ToolSerializer::class)
sealed interface Tool {
    @Serializable
    data class ToVideo(
        val format: VideoFormat,
    ) : Tool

    @Serializable
    data class ToAudio(
        val format: AudioFormat,
    ) : Tool

    @Serializable
    data class ToImage(
        val format: ImageFormat,
    ) : Tool

    @Serializable
    data class ToDevice(
        val device: Device,
    ) : Tool

    enum class Simple : Tool {
        JoinVideo,
        VideoMix,
        Mux,
        Crop,
        Rotate,
        Compress,
        RemoveAudio,
        Stabilize,
        Denoise,
        Sharpen,
        Delogo,
        AddSubtitles,
        ExtractSubtitles,
        Slideshow,
        ExtractFrames,
        ThumbnailSheet,
        JoinAudio,
        AudioMix,
        Volume,
        EditTags,
        WaveformVideo,
        AudioDenoise,
        TrimSilence,
        Karaoke,
        Normalize,
        Trim,
        Split,
        Speed,
        Reverse,
        Fade,
        Repair,
        JoinImages,
        RemoveImageMetadata,
        MediaInfo,
        Download,
    }
}

/** Reads and writes the PC's shape: `{"ToVideo": "Mp4"}` for a format, `"Trim"` for a plain tool. */
object ToolSerializer : KSerializer<Tool> {
    override val descriptor: SerialDescriptor = JsonElement.serializer().descriptor

    override fun serialize(
        encoder: Encoder,
        value: Tool,
    ) {
        (encoder as JsonEncoder).encodeJsonElement(toJson(value))
    }

    override fun deserialize(decoder: Decoder): Tool = fromJson((decoder as JsonDecoder).decodeJsonElement())

    fun toJson(tool: Tool): JsonElement =
        when (tool) {
            is Tool.ToVideo -> buildJsonObject { put("ToVideo", JsonPrimitive(tool.format.name)) }
            is Tool.ToAudio -> buildJsonObject { put("ToAudio", JsonPrimitive(tool.format.name)) }
            is Tool.ToImage -> buildJsonObject { put("ToImage", JsonPrimitive(tool.format.name)) }
            is Tool.ToDevice -> buildJsonObject { put("ToDevice", JsonPrimitive(tool.device.name)) }
            is Tool.Simple -> JsonPrimitive(tool.name)
        }

    fun fromJson(element: JsonElement): Tool =
        when (element) {
            is JsonPrimitive -> simple(element.content)
            is JsonObject -> {
                val entry =
                    element.entries.singleOrNull()
                        ?: throw SerializationException("a tool has one name")
                val value =
                    (entry.value as? JsonPrimitive)?.content
                        ?: throw SerializationException("a tool has one name")
                when (entry.key) {
                    "ToVideo" -> Tool.ToVideo(VideoFormat.valueOf(value))
                    "ToAudio" -> Tool.ToAudio(AudioFormat.valueOf(value))
                    "ToImage" -> Tool.ToImage(ImageFormat.valueOf(value))
                    "ToDevice" -> Tool.ToDevice(Device.valueOf(value))
                    else -> throw SerializationException("unknown tool ${entry.key}")
                }
            }
            else -> throw SerializationException("unknown tool")
        }

    private fun simple(name: String): Tool =
        Tool.Simple.entries.firstOrNull { it.name == name }
            ?: throw SerializationException("unknown tool $name")
}
