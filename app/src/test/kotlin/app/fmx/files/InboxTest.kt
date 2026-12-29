package app.fmx.files

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream

class InboxTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val uri = "content://test/1"
    private var room = 1_000L * 1024 * 1024

    private fun inbox(source: InputStream?) =
        Inbox(
            resolver = null,
            folder = folder.root,
            freeSpace = { room },
            io = Dispatchers.Default,
            opener = { source },
        )

    private fun bytes(count: Int): InputStream = ByteArrayInputStream(ByteArray(count) { it.toByte() })

    @Test
    fun aFileThatCannotFitIsRefusedBeforeCopying() =
        runBlocking {
            var opened = false
            val inbox =
                Inbox(
                    resolver = null,
                    folder = folder.root,
                    freeSpace = { 150L * 1024 * 1024 },
                    io = Dispatchers.Default,
                    opener = {
                        opened = true
                        bytes(10)
                    },
                )
            val picked = Picked(uri, "big.mkv", 100L * 1024 * 1024, "video/x-matroska")
            val result = inbox.copyIn(picked, "job1") { }
            assertTrue(result is CopyResult.NoSpace)
            assertTrue("it copied first", !opened)
            assertEquals(0, File(folder.root, "job1").listFiles()?.size ?: 0)
        }

    @Test
    fun anUnknownSizeThatFillsThePhoneLeavesNothing() =
        runBlocking {
            room = 150L * 1024 * 1024
            val filling =
                object : InputStream() {
                    var sent = 0

                    override fun read(): Int = throw UnsupportedOperationException()

                    override fun read(
                        b: ByteArray,
                        off: Int,
                        len: Int,
                    ): Int {
                        if (sent > 200 * 1024 * 1024) return -1
                        sent += len
                        room = 0
                        return len
                    }
                }
            val result = inbox(filling).copyIn(Picked(uri, "unknown.bin", null, null), "job2") { }
            assertTrue("$result", result is CopyResult.NoSpace)
            assertTrue(File(folder.root, "job2").listFiles().isNullOrEmpty() || emptyDirs("job2"))
        }

    @Test
    fun aGoneAddressIsSaid() =
        runBlocking {
            val result = inbox(null).copyIn(Picked(uri, "x.mp4", 10, "video/mp4"), "job3") { }
            assertEquals(CopyResult.Gone, result)
        }

    @Test
    fun anEmptyFileIsSaid() =
        runBlocking {
            val result = inbox(bytes(0)).copyIn(Picked(uri, "x.mp4", 0, "video/mp4"), "job4") { }
            assertEquals(CopyResult.Empty, result)
            assertTrue(File(folder.root, "job4").listFiles().isNullOrEmpty() || emptyDirs("job4"))
        }

    @Test
    fun theFileArrivesWithASafeName() =
        runBlocking {
            val result = inbox(bytes(1000)).copyIn(Picked(uri, "../../trip.mov", 1000, "video/quicktime"), "job5") { }
            assertTrue(result is CopyResult.Copied)
            val file = (result as CopyResult.Copied).file
            assertEquals("trip.mov", file.name)
            assertEquals(1000L, file.length())
        }

    @Test
    fun twoFilesWithOneNameBothArrive() =
        runBlocking {
            val first = inbox(bytes(10)).copyIn(Picked(uri, "same.mp4", 10, "video/mp4"), "job6") { }
            val second = inbox(bytes(20)).copyIn(Picked(uri, "same.mp4", 20, "video/mp4"), "job6") { }
            assertTrue(first is CopyResult.Copied && second is CopyResult.Copied)
            val paths = listOf(first, second).map { (it as CopyResult.Copied).file.absolutePath }
            assertEquals(2, paths.toSet().size)
        }

    @Test
    fun aCancelLeavesNothing() =
        runBlocking {
            val slow =
                object : InputStream() {
                    override fun read(): Int = throw UnsupportedOperationException()

                    override fun read(
                        b: ByteArray,
                        off: Int,
                        len: Int,
                    ): Int {
                        Thread.sleep(50)
                        return len
                    }
                }
            val scope = CoroutineScope(Dispatchers.Default)
            val job = scope.launch { inbox(slow).copyIn(Picked(uri, "slow.mp4", null, null), "job7") { } }
            delay(120)
            job.cancel()
            job.join()
            scope.cancel()
            assertTrue(File(folder.root, "job7").listFiles().isNullOrEmpty() || emptyDirs("job7"))
        }

    @Test
    fun aSizeTheProviderUnderstatedNeverPassesTheWhole() =
        runBlocking {
            val shares = mutableListOf<Float?>()
            val result =
                inbox(bytes(10_000)).copyIn(Picked(uri, "x.mp4", 100, "video/mp4"), "job8") {
                    shares.add(it)
                }
            assertTrue(result is CopyResult.Copied)
            assertTrue(shares.isNotEmpty())
            assertTrue("share past the whole: $shares", shares.all { it == null || it <= 1f })
            assertEquals(1f, shares.last())
        }

    @Test
    fun aFileOverHalfTheFreeSpaceStillFits() =
        runBlocking {
            // 140 MB into 250 MB free with 100 MB kept back: it fits, even
            // though written bytes were once counted against shrinking room.
            room = 250L * 1024 * 1024
            val size = 140L * 1024 * 1024
            val shrinking =
                object : InputStream() {
                    var sent = 0L

                    override fun read(): Int = throw UnsupportedOperationException()

                    override fun read(
                        b: ByteArray,
                        off: Int,
                        len: Int,
                    ): Int {
                        if (sent >= size) return -1
                        val read = minOf(len.toLong(), size - sent).toInt()
                        sent += read
                        room -= read
                        return read
                    }
                }
            val result = inbox(shrinking).copyIn(Picked(uri, "big.mkv", size, "video/x-matroska"), "job9") { }
            assertTrue("$result", result is CopyResult.Copied)
            assertEquals(size, (result as CopyResult.Copied).file.length())
        }

    @Test
    fun clearingOneJobLeavesTheOthers() {
        File(folder.root, "a").mkdirs()
        File(folder.root, "b").mkdirs()
        inbox(null).clear("a")
        assertTrue(!File(folder.root, "a").exists())
        assertTrue(File(folder.root, "b").exists())
        inbox(null).clearAllExcept(setOf("b"))
        assertTrue(File(folder.root, "b").exists())
    }

    private fun emptyDirs(job: String): Boolean = File(folder.root, job).walkTopDown().all { it.isDirectory }
}
