package app.fmx.queue

import app.fmx.tools.Options
import app.fmx.tools.Tool
import app.fmx.tools.VideoFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class JobStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun job(
        id: String,
        state: JobState,
    ): Job =
        Job(
            JobSpec(
                id = id,
                tool = Tool.ToVideo(VideoFormat.Mp4),
                sources = listOf(Source("content://$id", "$id.mkv", 1000, "video/x-matroska")),
                options = Options(),
            ),
            state,
        )

    @Test
    fun whatWasSavedComesBack() {
        val store = JobStore(File(folder.root, "queue.json"))
        val jobs =
            listOf(
                job("one", JobState.Done(listOf(Result("content://out", "one.mp4", 10)), 100)),
                job("two", JobState.Failed(JobError.NoSpace(5000))),
                job("three", JobState.Running(0.4f, "half")),
            )
        store.save(jobs)
        val back = store.load()
        assertEquals(3, back.size)
        assertEquals("one.mp4", (back[0].state as JobState.Done).results[0].name)
        assertEquals(JobError.NoSpace(5000), (back[1].state as JobState.Failed).error)
        assertEquals(0.4f, (back[2].state as JobState.Running).progress ?: 0f, 0.0001f)
        assertEquals(Tool.ToVideo(VideoFormat.Mp4), back[0].spec.tool)
    }

    @Test
    fun aBrokenFileGivesAnEmptyQueueAndIsKept() {
        val file = File(folder.root, "queue.json")
        file.writeText("{not json at all")
        val store = JobStore(file)
        assertTrue(store.load().isEmpty())
        assertTrue(File(folder.root, "queue.broken").exists())
    }

    @Test
    fun noFileMeansNothingWaiting() {
        assertTrue(JobStore(File(folder.root, "nothing.json")).load().isEmpty())
    }

    @Test
    fun theFileIsReplacedInOneStep() {
        val file = File(folder.root, "queue.json")
        val store = JobStore(file)
        store.save(listOf(job("one", JobState.Waiting)))
        store.save(listOf(job("two", JobState.Waiting)))
        assertEquals(
            "two",
            store
                .load()
                .single()
                .spec.id,
        )
        assertTrue(!File(folder.root, "queue.json.new").exists())
    }
}
