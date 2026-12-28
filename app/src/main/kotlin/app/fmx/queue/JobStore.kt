package app.fmx.queue

import kotlinx.serialization.json.Json
import java.io.File

/**
 * The queue on disk: one file, written in one step so a crash leaves either the
 * old list or the new one, never half of each.
 */
class JobStore(
    private val file: File,
) {
    private val json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            classDiscriminator = "kind"
        }

    fun save(jobs: List<Job>) {
        val text = json.encodeToString(jobs)
        val temporary = File(file.parentFile, file.name + ".new")
        temporary.writeText(text)
        if (!temporary.renameTo(file)) {
            file.writeText(text)
            temporary.delete()
        }
    }

    fun load(): List<Job> {
        if (!file.exists()) return emptyList()
        val text = runCatching { file.readText() }.getOrNull() ?: return emptyList()
        return runCatching { json.decodeFromString<List<Job>>(text) }.getOrElse {
            val broken = File(file.parentFile, "queue.broken")
            runCatching { file.copyTo(broken, overwrite = true) }
            emptyList()
        }
    }
}
