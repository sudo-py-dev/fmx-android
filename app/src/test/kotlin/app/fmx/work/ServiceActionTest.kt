package app.fmx.work

import app.fmx.queue.JobRunner
import app.fmx.queue.JobSpec
import app.fmx.queue.JobState
import app.fmx.queue.Queue
import app.fmx.queue.Source
import app.fmx.tools.Options
import app.fmx.tools.Tool
import app.fmx.tools.VideoFormat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ServiceActionTest {
    private fun spec(id: String): JobSpec =
        JobSpec(
            id = id,
            tool = Tool.ToVideo(VideoFormat.Mp4),
            sources = listOf(Source("content://$id", "$id.mkv", 1000, "video/x-matroska")),
            options = Options(),
        )

    private class Hangs(
        private val go: CompletableDeferred<Unit>,
    ) : JobRunner {
        override suspend fun run(
            spec: JobSpec,
            onState: (JobState) -> Unit,
        ): JobState {
            go.await()
            return JobState.Done(emptyList(), null)
        }
    }

    @Test
    fun aStartIsAStart() {
        assertEquals(ServiceAction.Start, ServiceAction.of(null, null))
        assertEquals(ServiceAction.Start, ServiceAction.of(QueueService.ACTION_STOP, null))
        assertEquals(ServiceAction.Start, ServiceAction.of("app.fmx.SOMETHING", "a"))
    }

    @Test
    fun theStopButtonNamesTheJobItStops() {
        assertEquals(ServiceAction.Stop("a"), ServiceAction.of(QueueService.ACTION_STOP, "a"))
    }

    @Test
    fun stopInTheNotificationStopsThatJobAndLeavesTheOther() =
        runTest {
            val go = CompletableDeferred<Unit>()
            val queue = Queue(Hangs(go), null, this)
            queue.add(listOf(spec("a"), spec("b")))
            advanceUntilIdle()
            val stop = ServiceAction.of(QueueService.ACTION_STOP, "a") as ServiceAction.Stop
            queue.stop(stop.jobId)
            advanceUntilIdle()
            val byId = queue.snapshot().associateBy { it.spec.id }
            assertEquals(JobState.Stopped, byId.getValue("a").state)
            assertEquals(JobState.Copying(null), byId.getValue("b").state)
            go.complete(Unit)
            advanceUntilIdle()
        }

    @Test
    fun aTimeoutLeavesEveryJobStopped() =
        runTest {
            val go = CompletableDeferred<Unit>()
            val queue = Queue(Hangs(go), null, this)
            queue.add(listOf(spec("a"), spec("b")))
            advanceUntilIdle()
            queue.stopAll()
            advanceUntilIdle()
            assertEquals(listOf(JobState.Stopped, JobState.Stopped), queue.snapshot().map { it.state })
            go.complete(Unit)
            advanceUntilIdle()
        }
}
