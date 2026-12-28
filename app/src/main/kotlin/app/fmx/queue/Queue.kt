package app.fmx.queue

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.Job as CoroutineJob

/**
 * One conversion at a time, and one download beside it.
 * A job that ends and a Stop that comes at the same moment give one answer, never two.
 */
class Queue(
    private val runner: JobRunner,
    private val store: JobStore?,
    private val scope: CoroutineScope,
) {
    private val lock = Mutex()
    private val jobs = mutableListOf<Job>()
    private val running = mutableMapOf<String, CoroutineJob>()
    private val stopped = mutableSetOf<String>()
    private val state = MutableStateFlow<List<Job>>(emptyList())

    val jobsFlow: StateFlow<List<Job>> = state.asStateFlow()

    /** Asked before a job starts. A hot phone says no, and the job keeps waiting. */
    var gate: (() -> Boolean)? = null

    /** Asks again whether a waiting job can start now. */
    fun nudge() {
        scope.launch { pump() }
    }

    fun snapshot(): List<Job> = jobs.toList()

    fun add(specs: List<JobSpec>) {
        scope.launch {
            lock.withLock {
                specs.forEach { jobs.add(Job(it, JobState.Waiting)) }
                publish()
            }
            pump()
        }
    }

    fun stop(id: String) {
        scope.launch {
            lock.withLock {
                stopped.add(id)
                running[id]?.cancel()
                val index = jobs.indexOfFirst { it.spec.id == id }
                if (index >= 0 && !jobs[index].state.isFinished) {
                    jobs[index] = jobs[index].copy(state = JobState.Stopped)
                    publish()
                }
            }
            pump()
        }
    }

    fun stopAll() {
        scope.launch {
            lock.withLock {
                jobs.filterNot { it.state.isFinished }.forEach { stopped.add(it.spec.id) }
                running.values.toList().forEach { it.cancel() }
                for (index in jobs.indices) {
                    if (!jobs[index].state.isFinished) jobs[index] = jobs[index].copy(state = JobState.Stopped)
                }
                publish()
            }
        }
    }

    fun retry(
        id: String,
        keepLarger: Boolean = false,
    ) {
        scope.launch {
            lock.withLock {
                val index = jobs.indexOfFirst { it.spec.id == id }
                if (index >= 0) {
                    val spec = jobs[index].spec.copy(keepLarger = keepLarger)
                    stopped.remove(id)
                    jobs[index] = Job(spec, JobState.Waiting)
                    publish()
                }
            }
            pump()
        }
    }

    fun remove(id: String) {
        scope.launch {
            lock.withLock {
                running[id]?.cancel()
                running.remove(id)
                jobs.removeAll { it.spec.id == id }
                publish()
            }
        }
    }

    fun clearFinished() {
        scope.launch {
            lock.withLock {
                jobs.removeAll { it.state.isFinished }
                publish()
            }
        }
    }

    /** What the app has when it opens again: work that was in the middle is stopped, never lost. */
    fun restore(saved: List<Job>) {
        scope.launch {
            lock.withLock {
                jobs.clear()
                saved.forEach { job ->
                    val state =
                        when (job.state) {
                            is JobState.Copying, is JobState.Running -> JobState.Stopped
                            else -> job.state
                        }
                    jobs.add(Job(job.spec, state))
                }
                publish()
            }
            pump()
        }
    }

    private suspend fun pump() {
        if (gate?.invoke() == false) return
        val next =
            lock.withLock {
                val busy = running.keys.toList()
                val candidate =
                    jobs.firstOrNull { job ->
                        job.state == JobState.Waiting &&
                            job.spec.id !in busy &&
                            busy.none { runningId -> isDownload(runningId) == isDownload(job.spec.id) }
                    } ?: return
                val index = jobs.indexOfFirst { it.spec.id == candidate.spec.id }
                jobs[index] = jobs[index].copy(state = JobState.Copying(null))
                publish()
                candidate.spec
            }
        running[next.id] =
            scope.launch {
                val final =
                    try {
                        runner.run(next) { reported -> scope.launch { report(next.id, reported) } }
                    } catch (e: CancellationException) {
                        JobState.Stopped
                    } catch (e: Throwable) {
                        JobState.Failed(JobError.Unknown(e.message ?: e::class.simpleName ?: "unknown"))
                    }
                finish(next.id, final)
                lock.withLock { running.remove(next.id) }
                pump()
            }
    }

    private fun isDownload(id: String): Boolean = jobs.firstOrNull { it.spec.id == id }?.spec?.url != null

    private suspend fun report(
        id: String,
        reported: JobState,
    ) {
        lock.withLock {
            if (id in stopped) return
            val index = jobs.indexOfFirst { it.spec.id == id }
            if (index < 0 || jobs[index].state.isFinished) return
            jobs[index] = jobs[index].copy(state = reported)
            publish()
        }
    }

    private suspend fun finish(
        id: String,
        final: JobState,
    ) {
        lock.withLock {
            val index = jobs.indexOfFirst { it.spec.id == id }
            if (index < 0) return
            val already = jobs[index].state
            val state =
                when {
                    already.isFinished -> already
                    id in stopped -> JobState.Stopped
                    else -> final
                }
            jobs[index] = jobs[index].copy(state = state)
            stopped.remove(id)
            publish()
        }
    }

    private suspend fun publish() {
        state.value = jobs.toList()
        store?.save(jobs)
    }
}
