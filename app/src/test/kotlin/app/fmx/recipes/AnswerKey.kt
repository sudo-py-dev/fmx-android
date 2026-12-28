package app.fmx.recipes

import app.fmx.tools.Input
import app.fmx.tools.MediaInfo
import app.fmx.tools.Options
import app.fmx.tools.OptionsJson
import app.fmx.tools.Tool
import app.fmx.tools.ToolSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

/** One line of the PC's answer key: the same tool, files and options, and what FFmpeg must be told. */
data class KeyCase(
    val name: String,
    val tool: Tool,
    val inputs: List<Input>,
    val output: String,
    val options: Options,
    val args: List<String>?,
    val expectedSecs: Double?,
    val memoryLimit: Long?,
    val error: String?,
) {
    val toolName: String
        get() =
            when (tool) {
                is Tool.ToVideo -> "ToVideo"
                is Tool.ToAudio -> "ToAudio"
                is Tool.ToImage -> "ToImage"
                is Tool.ToDevice -> "ToDevice"
                is Tool.Simple -> tool.name
            }
}

object AnswerKey {
    private val json = Json { ignoreUnknownKeys = true }

    fun read(text: String): List<KeyCase> {
        val root = json.parseToJsonElement(text).jsonObject
        val defaults = root.getValue("defaults").jsonObject
        return root.getValue("recipes").jsonArray.map { case ->
            val fields = case.jsonObject
            val merged = merge(defaults, fields["options"]?.jsonObject ?: JsonObject(emptyMap()))
            KeyCase(
                name = fields.getValue("name").jsonPrimitive.content,
                tool = ToolSerializer.fromJson(fields.getValue("tool")),
                inputs =
                    fields.getValue("inputs").jsonArray.map { input ->
                        Input(
                            input.jsonObject
                                .getValue("path")
                                .jsonPrimitive.content,
                            info(input.jsonObject),
                        )
                    },
                output = fields.getValue("output").jsonPrimitive.content,
                options = OptionsJson.decodeFromJsonElement(Options.serializer(), merged),
                args = fields["args"]?.jsonArray?.map { it.jsonPrimitive.content },
                expectedSecs = fields["expectedSecs"]?.jsonPrimitive?.doubleOrNull,
                memoryLimit = fields["memoryLimit"]?.jsonPrimitive?.longOrNull,
                error = fields["error"]?.jsonPrimitive?.content,
            )
        }
    }

    /** The case's own options over the defaults, also inside objects, as the plan says. */
    fun merge(
        base: JsonObject,
        extra: JsonObject,
    ): JsonObject {
        val result = base.toMutableMap()
        extra.forEach { (key, value) ->
            val before = result[key]
            result[key] = if (before is JsonObject && value is JsonObject) merge(before, value) else value
        }
        return JsonObject(result)
    }

    private fun info(input: JsonObject): MediaInfo =
        MediaInfo(
            duration = input["duration"]?.jsonPrimitive?.doubleOrNull,
            hasVideo = input.getValue("video").jsonPrimitive.boolean,
            hasAudio = input.getValue("audio").jsonPrimitive.boolean,
            width = input["width"]?.jsonPrimitive?.intOrNull,
            height = input["height"]?.jsonPrimitive?.intOrNull,
            fps = input["fps"]?.jsonPrimitive?.doubleOrNull,
            hasSubtitles = input.getValue("subtitles").jsonPrimitive.boolean,
            sampleRate = input["sampleRate"]?.jsonPrimitive?.intOrNull,
        )
}
