package app.fmx.queue

import app.fmx.recipes.PlanError
import app.fmx.tools.Options
import app.fmx.tools.Tool
import kotlinx.serialization.Serializable

@Serializable
data class Source(
    val uri: String,
    val name: String,
    val size: Long?,
    val mime: String?,
)

@Serializable
data class JobSpec(
    val id: String,
    val tool: Tool,
    val sources: List<Source>,
    val options: Options,
    val url: String? = null,
    val keepLarger: Boolean = false,
)

@Serializable
data class Result(
    val uri: String,
    val name: String,
    val size: Long,
)

@Serializable
sealed interface JobError {
    @Serializable
    data class NoSpace(
        val missing: Long,
    ) : JobError

    @Serializable
    data object FileGone : JobError

    @Serializable
    data object EmptyFile : JobError

    @Serializable
    data class BadFile(
        val reason: String = "",
    ) : JobError

    @Serializable
    data class Plan(
        val error: PlanError,
    ) : JobError

    @Serializable
    data object TooBigForMemory : JobError

    @Serializable
    data class ToolFailed(
        val log: String,
    ) : JobError

    @Serializable
    data object NoResult : JobError

    @Serializable
    data class SiteChanged(
        val log: String,
    ) : JobError

    @Serializable
    data object NoInternet : JobError

    @Serializable
    data class NotSmaller(
        val before: Long,
        val after: Long,
    ) : JobError

    @Serializable
    data class Unknown(
        val log: String,
    ) : JobError
}

@Serializable
sealed interface JobState {
    @Serializable
    data object Waiting : JobState

    @Serializable
    data class Copying(
        val progress: Float?,
    ) : JobState

    @Serializable
    data class Running(
        val progress: Float?,
        val detail: String?,
    ) : JobState

    @Serializable
    data class Done(
        val results: List<Result>,
        val sizeBefore: Long?,
    ) : JobState

    @Serializable
    data class Failed(
        val error: JobError,
    ) : JobState

    @Serializable
    data object Stopped : JobState
}

val JobState.isFinished: Boolean
    get() = this is JobState.Done || this is JobState.Failed || this is JobState.Stopped

@Serializable
data class Job(
    val spec: JobSpec,
    val state: JobState,
)

interface JobRunner {
    suspend fun run(
        spec: JobSpec,
        onState: (JobState) -> Unit,
    ): JobState
}
