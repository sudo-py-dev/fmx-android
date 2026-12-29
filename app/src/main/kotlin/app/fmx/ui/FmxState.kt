package app.fmx.ui

import app.fmx.queue.JobState
import app.fmx.queue.Source
import app.fmx.tools.Options
import app.fmx.tools.OptionsJson
import app.fmx.tools.Catalog
import app.fmx.tools.FileKind
import app.fmx.tools.Tool
import app.fmx.tools.ToolSerializer
import kotlinx.serialization.json.Json

/** Where the person is: the way in, the files they picked, or the work going on. */
enum class Screen { Home, Choose, Options, Working, Done, Settings, Link }

/** Saved-state keys, in one place. */
object SavedKeys {
    const val KEY_SCREEN = "screen"
    const val KEY_FILES = "files"
    const val KEY_TOOL = "tool"
    const val KEY_PENDING = "pendingTool"
    const val KEY_OPTIONS = "options"
    const val KEY_FINISHED = "finishedId"
    const val KEY_WATCH = "watchId"
}



/** Where a watched job sends the person when it ends. */
enum class WatchRoute { Stay, Done, Failed }

/** Done only for Done: a failure goes to the error UI, never to the Done screen. */
fun watchRoute(state: JobState): WatchRoute =
    when (state) {
        is JobState.Done -> WatchRoute.Done
        is JobState.Failed -> WatchRoute.Failed
        else -> WatchRoute.Stay
    }

/**
 * The screen Android brings back after it killed the app, made whole: a screen
 * whose tool, files or finished job did not survive falls back instead of
 * rendering nothing. Done with a finished id waits for the queue to publish it.
 */
fun repairedScreen(
    screen: Screen,
    hasFiles: Boolean,
    hasTool: Boolean,
    hasFinishedId: Boolean,
): Screen =
    when (screen) {
        Screen.Options -> {
            when {
                hasTool && hasFiles -> Screen.Options
                hasFiles -> Screen.Choose
                else -> Screen.Home
            }
        }

        Screen.Choose -> {
            if (hasFiles) Screen.Choose else Screen.Home
        }

        Screen.Done -> {
            if (hasFinishedId) Screen.Done else Screen.Home
        }

        Screen.Home, Screen.Working, Screen.Settings -> {
            screen
        }

        Screen.Link -> {
            Screen.Home
        }
    }

/** A tool as saved-state text, in the PC's own shape. */
fun toolToText(tool: Tool?): String? = tool?.let { ToolSerializer.toJson(it).toString() }

fun toolOfText(text: String?): Tool? = text?.let { runCatching { ToolSerializer.fromJson(Json.parseToJsonElement(it)) }.getOrNull() }

/** The options as saved-state text, so a killed app returns with them set. */
fun optionsToText(options: Options): String = OptionsJson.encodeToString(Options.serializer(), options)

fun optionsOfText(text: String?): Options =
    text
        ?.let { runCatching { OptionsJson.decodeFromString(Options.serializer(), it) }.getOrNull() }
        ?: Options()

/** Which screen a notification tap asked for, or null for a plain launch. */
fun screenForRoute(route: String?): Screen? =
    when (route) {
        ROUTE_WORKING -> Screen.Working
        ROUTE_DONE -> Screen.Done
        else -> null
    }

const val ROUTE_WORKING = "working"
const val ROUTE_DONE = "done"

fun screenOfText(text: String?): Screen = Screen.entries.firstOrNull { it.name == text } ?: Screen.Home

fun filesOfText(saved: List<String>?): List<Source> =
    saved.orEmpty().mapNotNull { line ->
        val parts = line.split('\u001F')
        if (parts.size < 4) return@mapNotNull null
        Source(
            uri = parts[0],
            name = parts[1],
            size = parts[2].toLongOrNull()?.takeIf { it >= 0 },
            mime = parts[3].ifEmpty { null },
        )
    }

fun toolFits(
    tool: Tool,
    sources: List<Source>,
): Boolean {
    val kinds = sources.map { kindOf(it.name, it.mime) }
    return sources.size >= Catalog.needsFiles(tool) && Catalog.skipped(tool, kinds) == 0
}

/** The kind by name first for files whose mime is often generic. */
fun kindOf(
    name: String,
    mime: String?,
): FileKind =
    when (name.substringAfterLast('.', "").lowercase()) {
        "webp", "png", "gif" -> FileKind.Picture
        "webm" -> FileKind.Video
        else -> kindOfMime(mime)
    }

fun kindOfMime(mime: String?): FileKind =
    when {
        mime == null -> FileKind.Other
        mime.startsWith("video/") -> FileKind.Video
        mime.startsWith("audio/") -> FileKind.Audio
        mime.startsWith("image/") -> FileKind.Picture
        else -> FileKind.Other
    }

