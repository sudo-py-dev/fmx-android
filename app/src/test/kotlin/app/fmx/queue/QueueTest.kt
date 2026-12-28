package app.fmx.queue

import app.fmx.tools.Options
import app.fmx.tools.Tool
import app.fmx.tools.VideoFormat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

@OptIn(ExperimentalCoroutinesApi::class)
class QueueTest {
    private fun spec(
        id: String,
        url: String? = null,
    ): JobSpec =
        JobSpec(
            id = id,
            tool = Tool.ToVideo(VideoFormat.Mp4),
            sources = listOf(Source("content://$id", "$id.mkv", 1000, "video/x-matroska")),
            options = Options(),
            url = url,
        )

    private class Pretend(
        private val finish: suspend (JobSpec) -> JobState,
    ) : JobRunner {
        val started = mutableListOf<String>()

        override suspend fun run(
            spec: JobSpec,
            onState: (JobState) -> Unit,
        ): JobState {
            synchronized(started) { started.add(spec.id) }
            return finish(spec)
        }
    }

    @Test
    fun oneConversionAtATimeAndOneDownloadBesideIt() =
        runTest {
            val gate = CompletableDeferred<Unit>()
            val running = AtomicInteger()
            val most = AtomicInteger()
            val runner =
                object : JobRunner {
                    override suspend fun run(
                        spec: JobSpec,
                        onState: (JobState) -> Unit,
                    ): JobState {
                        val now = running.incrementAndGet()
                        most.updateAndGet { max -> maxOf(max, now) }
                        gate.await()
                        running.decrementAndGet()
                        return JobState.Done(emptyList(), null)
                    }
                }
            val queue = Queue(runner, null, this)
            queue.add(listOf(spec("a"), spec("b"), spec("c")))
            queue.add(listOf(spec("d", url = "https://example.com/x")))
            advanceUntilIdle()
            val started = queue.snapshot().count { it.state != JobState.Waiting }
            assertEquals("a conversion and a download started", 2, started)
            assertTrue(most.get() <= 2)
            gate.complete(Unit)
            advanceUntilIdle()
            assertTrue(queue.snapshot().all { it.state is JobState.Done })
        }

    @Test
    fun aFailedJobDoesNotStopTheNextOne() =
        runTest {
            val runner =
                Pretend { job ->
                    if (job.id == "one") JobState.Failed(JobError.EmptyFile) else JobState.Done(emptyList(), null)
                }
            val queue = Queue(runner, null, this)
            queue.add(listOf(spec("one"), spec("two")))
            advanceUntilIdle()
            assertEquals(JobState.Failed(JobError.EmptyFile), queue.snapshot()[0].state)
            assertTrue(queue.snapshot()[1].state is JobState.Done)
        }

    @Test
    fun aRunnerThatThrowsGivesUnknown() =
        runTest {
            val runner =
                object : JobRunner {
                    override suspend fun run(
                        spec: JobSpec,
                        onState: (JobState) -> Unit,
                    ): JobState = throw IllegalStateException("boom")
                }
            val queue = Queue(runner, null, this)
            queue.add(listOf(spec("one")))
            advanceUntilIdle()
            val state = queue.snapshot()[0].state
            assertTrue("$state", state is JobState.Failed && (state.error as JobError.Unknown).log == "boom")
        }

    @Test
    fun stoppingAWaitingJobLetsTheNextOneStart() =
        runTest {
            val gate = CompletableDeferred<Unit>()
            val runner =
                object : JobRunner {
                    override suspend fun run(
                        spec: JobSpec,
                        onState: (JobState) -> Unit,
                    ): JobState {
                        gate.await()
                        return JobState.Done(emptyList(), null)
                    }
                }
            val queue = Queue(runner, null, this)
            queue.add(listOf(spec("a"), spec("b")))
            advanceUntilIdle()
            queue.stop("b")
            advanceUntilIdle()
            assertEquals(JobState.Stopped, queue.snapshot()[1].state)
            gate.complete(Unit)
            advanceUntilIdle()
            assertTrue(queue.snapshot()[0].state is JobState.Done)
        }

    @Test
    fun retryStartsFromTheBeginning() =
        runTest {
            val runner = Pretend { JobState.Failed(JobError.NoInternet) }
            val queue = Queue(runner, null, this)
            queue.add(listOf(spec("one")))
            advanceUntilIdle()
            queue.retry("one", keepLarger = true)
            advanceUntilIdle()
            assertEquals(2, runner.started.count { it == "one" })
            assertTrue(queue.snapshot()[0].spec.keepLarger)
        }

    @Test
    fun afterAndroidClosedTheApp() =
        runTest {
            val queue = Queue(Pretend { JobState.Done(emptyList(), null) }, null, this)
            queue.restore(
                listOf(
                    Job(spec("copying"), JobState.Copying(0.5f)),
                    Job(spec("running"), JobState.Running(0.2f, null)),
                    Job(spec("waiting"), JobState.Waiting),
                    Job(spec("done"), JobState.Done(emptyList(), 10)),
                ),
            )
            advanceUntilIdle()
            val states = queue.snapshot().associate { it.spec.id to it.state }
            assertEquals(JobState.Stopped, states["copying"])
            assertEquals(JobState.Stopped, states["running"])
            assertTrue("${states["waiting"]}", states["waiting"] is JobState.Done)
        }

    @Test
    fun removingARunningJobStopsItFirst() =
        runTest {
            val gate = CompletableDeferred<Unit>()
            val runner =
                object : JobRunner {
                    override suspend fun run(
                        spec: JobSpec,
                        onState: (JobState) -> Unit,
                    ): JobState {
                        gate.await()
                        return JobState.Done(emptyList(), null)
                    }
                }
            val queue = Queue(runner, null, this)
            queue.add(listOf(spec("a")))
            advanceUntilIdle()
            queue.remove("a")
            advanceUntilIdle()
            assertTrue(queue.snapshot().isEmpty())
        }
}
