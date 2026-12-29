package app.fmx.queue

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job as CoroutineJob

/**
 * One conversion at a time, and one download beside it.
 *
 * Every change happens under one lock, and a run is registered there before
 * it starts, so two pumps can never start two conversions. Each run carries
 * a generation: Stop, Retry and Remove move the generation on, so a runner
 * that ends late can never overwrite the newer answer. Its place stays taken
 * until it really ends, so the next conversion never overlaps a dying one.
 *
 * Progress is throttled and only moves forward within a phase, and it is
 * never written to disk: the queue file changes on state changes only.
 */
class Queue(
    private val runner: JobRunner,
    private val store: JobStore?,
    private val scope: CoroutineScope,
    private val clock: () -> Long,
) {
    private val lock = Any()
    private val jobs = mutableListOf<Job>()
    private val running = mutableMapOf<String, CoroutineJob>()
    private val runningIsDownload = mutableMapOf<String, Boolean>()
    private val generations = mutableMapOf<String, Long>()
    private val marks = mutableMapOf<String, Mark>()
    private var nextGeneration = 0L
    private val state = MutableStateFlow<List<Job>>(emptyList())

    val jobsFlow: StateFlow<List<Job>> = state.asStateFlow()

    /** Asked before a job starts. A hot phone says no, and the job keeps waiting. */
    var gate: (() -> Boolean)? = null

    /** Asks again whether a waiting job can start now. */
    fun nudge() = pump()

    /** The last published list; the flow is the one synchronized copy. */
    fun snapshot(): List<Job> = state.value

    fun add(specs: List<JobSpec>) {
        scope.launch {
            synchronized(lock) {
                specs.forEach { jobs.add(Job(it, JobState.Waiting)) }
                publish(persist = true)
            }
            pump()
        }
    }

    fun stop(id: String) {
        scope.launch {
            synchronized(lock) {
                invalidate(id)
                running[id]?.cancel()
                val index = jobs.indexOfFirst { it.spec.id == id }
                if (index >= 0 && !jobs[index].state.isFinished) {
                    jobs[index] = jobs[index].copy(state = JobState.Stopped)
                    publish(persist = true)
                }
            }
            pump()
        }
    }

    /**
     * Stops everything and writes it down before returning, for Android's
     * timeout, where there may be no later moment to save in.
     */
    fun stopAll() {
        synchronized(lock) {
            jobs.forEach { job ->
                if (!job.state.isFinished) {
                    invalidate(job.spec.id)
                    running[job.spec.id]?.cancel()
                }
            }
            for (index in jobs.indices) {
                if (!jobs[index].state.isFinished) jobs[index] = jobs[index].copy(state = JobState.Stopped)
            }
            publish(persist = true)
        }
    }

    fun retry(
        id: String,
        keepLarger: Boolean = false,
    ) {
        scope.launch {
            synchronized(lock) {
                val index = jobs.indexOfFirst { it.spec.id == id }
                if (index >= 0) {
                    invalidate(id)
                    running[id]?.cancel()
                    marks.remove(id)
                    val spec = jobs[index].spec.copy(keepLarger = keepLarger)
                    jobs[index] = Job(spec, JobState.Waiting)
                    publish(persist = true)
                }
            }
            pump()
        }
    }

    fun remove(id: String) {
        scope.launch {
            synchronized(lock) {
                invalidate(id)
                running[id]?.cancel()
                marks.remove(id)
                jobs.removeAll { it.spec.id == id }
                publish(persist = true)
            }
            pump()
        }
    }

    fun clearFinished() {
        scope.launch {
            synchronized(lock) {
                jobs.removeAll { it.state.isFinished }
                publish(persist = true)
            }
        }
    }

    /**
     * What the app has when it opens again: work that was in the middle is
     * stopped, never lost, and waiting work goes on. Synchronous, so the
     * first screen and the service see the real list at once.
     */
    fun restore(saved: List<Job>) {
        synchronized(lock) {
            jobs.clear()
            saved.forEach { job ->
                val restored =
                    when (job.state) {
                        is JobState.Copying, is JobState.Running -> JobState.Stopped
                        else -> job.state
                    }
                jobs.add(Job(job.spec, restored))
            }
            publish(persist = true)
        }
        pump()
    }

    private fun invalidate(id: String) {
        generations[id] = ++nextGeneration
    }

    private fun pump() {
        val starting = mutableListOf<CoroutineJob>()
        synchronized(lock) {
            if (gate?.invoke() == false) return
            while (true) {
                val candidate =
                    jobs.firstOrNull { job ->
                        job.state == JobState.Waiting &&
                            job.spec.id !in running &&
                            runningIsDownload.values.none { it == (job.spec.url != null) }
                    } ?: break
                val spec = candidate.spec
                val generation = ++nextGeneration
                generations[spec.id] = generation
                marks.remove(spec.id)
                val index = jobs.indexOfFirst { it.spec.id == spec.id }
                jobs[index] = jobs[index].copy(state = JobState.Copying(null))
                // Registered under the lock, started after it: no second
                // pump can see this class as free in between.
                val run =
                    scope.launch(start = CoroutineStart.LAZY) {
                        val final =
                            try {
                                runner.run(spec) { reported -> report(spec.id, generation, reported) }
                            } catch (e: CancellationException) {
                                JobState.Stopped
                            } catch (e: Throwable) {
                                JobState.Failed(
                                    JobError.Unknown(e.message ?: e::class.simpleName ?: "unknown"),
                                )
                            }
                        finish(spec.id, generation, final)
                        pump()
                    }
                running[spec.id] = run
                runningIsDownload[spec.id] = spec.url != null
                starting.add(run)
            }
            if (starting.isNotEmpty()) publish(persist = true)
        }
        starting.forEach { it.start() }
    }

    private fun report(
        id: String,
        generation: Long,
        reported: JobState,
    ) {
        val phase =
            when (reported) {
                is JobState.Copying -> Phase.Copying
                is JobState.Running -> Phase.Running
                else -> return // why: the runner's return value is the final state, not a report
            }
        val raw =
            when (reported) {
                is JobState.Copying -> reported.progress
                is JobState.Running -> reported.progress
                else -> null
            }
        synchronized(lock) {
            if (generations[id] != generation) return
            val index = jobs.indexOfFirst { it.spec.id == id }
            if (index < 0 || jobs[index].state.isFinished) return
            val mark = marks[id]
            val samePhase = mark?.phase == phase
            var progress = raw?.takeIf { it.isFinite() }?.coerceIn(0f, 1f)
            if (samePhase && mark != null) {
                // Never backwards, and never back to "unknown" once known.
                if (progress == null || (mark.progress != null && progress < mark.progress)) {
                    progress = mark.progress
                }
                val last = mark.progress
                val tooSoon = clock() - mark.atMs < PROGRESS_MS
                val tooSmall = last != null && progress != null && progress - last < PROGRESS_STEP
                if (tooSoon && tooSmall && progress != 1f) return
                if (progress == last && jobs[index].state == reported.copyProgress(progress)) return
            }
            marks[id] = Mark(phase, progress, clock())
            jobs[index] = jobs[index].copy(state = reported.copyProgress(progress))
            publish(persist = false)
        }
    }

    private fun finish(
        id: String,
        generation: Long,
        final: JobState,
    ) {
        synchronized(lock) {
            running.remove(id)
            runningIsDownload.remove(id)
            marks.remove(id)
            // A stale run only frees its place; the newer answer stands.
            if (generations[id] != generation) return
            val index = jobs.indexOfFirst { it.spec.id == id }
            if (index < 0) return
            if (!jobs[index].state.isFinished) {
                jobs[index] = jobs[index].copy(state = final)
                publish(persist = true)
            }
        }
    }

    private fun publish(persist: Boolean) {
        val copy = jobs.toList()
        state.value = copy
        if (persist) store?.save(copy)
    }

    private enum class Phase { Copying, Running }

    private data class Mark(
        val phase: Phase,
        val progress: Float?,
        val atMs: Long,
    )

    private companion object {
        /** At most about four progress updates a second, or one percent. */
        const val PROGRESS_MS = 250L
        const val PROGRESS_STEP = 0.01f
    }
}

private fun JobState.copyProgress(progress: Float?): JobState =
    when (this) {
        is JobState.Copying -> copy(progress = progress)
        is JobState.Running -> copy(progress = progress)
        else -> this
    }
