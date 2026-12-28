package app.fmx.run

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList

class ProcessRunnerTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val io = Dispatchers.Default
    private val sh = "/bin/sh"

    private fun runner(kill: (Int) -> Unit = { pid -> ProcessHandle.of(pid.toLong()).ifPresent { it.destroyForcibly() } }) =
        ProcessRunner(folder.root, io, kill)

    @Test
    fun linesArriveWhileItRuns() =
        runBlocking {
            val lines = CopyOnWriteArrayList<String>()
            val result = runner().run(listOf(sh, "-c", "echo a; sleep 0.2; echo b"), emptyMap()) { lines.add(it) }
            assertEquals(0, result.exitCode)
            assertEquals(listOf("a", "b"), lines.toList())
        }

    @Test
    fun theExitCodeAndTheLastLinesOfTheErrorComeBack() =
        runBlocking {
            val result = runner().run(listOf(sh, "-c", "echo bad >&2; exit 3"), emptyMap()) { }
            assertEquals(3, result.exitCode)
            assertEquals("bad", result.errorTail)
        }

    @Test
    fun aLotOfErrorTextDoesNotBlockIt() =
        runBlocking {
            val script = "i=0; while [ \$i -lt 20000 ]; do echo \"line \$i of the error text\" >&2; i=\$((i+1)); done"
            val result = withTimeout(60_000) { runner().run(listOf(sh, "-c", script), emptyMap()) { } }
            assertEquals(0, result.exitCode)
            val tail = result.errorTail.lines()
            assertTrue(tail.size <= 6)
            assertEquals("line 19999 of the error text", tail.last())
        }

    @Test
    fun cancellingStopsTheProgramAndItsChildren() =
        runBlocking {
            val pidFile = File(folder.root, "pid.txt")
            val script = "sleep 60 & echo \$! > \$1; wait"
            val scope = CoroutineScope(io)
            val job =
                scope.launch {
                    runner().run(listOf(sh, "-c", script, "sh", pidFile.absolutePath), emptyMap()) { }
                }
            var waited = 0
            while (!pidFile.exists() && waited < 5_000) {
                delay(50)
                waited += 50
            }
            assertTrue("the child never started", pidFile.exists())
            val child = pidFile.readText().trim().toInt()
            assertTrue("the child is not running", ProcessHandle.of(child.toLong()).isPresent)

            job.cancel()
            job.join()
            scope.cancel()

            var gone = false
            var tries = 0
            while (!gone && tries < 40) {
                gone = ProcessHandle.of(child.toLong()).map { !it.isAlive }.orElse(true)
                if (!gone) delay(50)
                tries++
            }
            assertTrue("the child lived on", gone)
        }

    @Test
    fun cancellingThrowsCancellation() =
        runBlocking {
            val scope = CoroutineScope(io)
            var thrown: Throwable? = null
            val job =
                scope.launch {
                    try {
                        runner().run(listOf(sh, "-c", "sleep 60"), emptyMap()) { }
                    } catch (e: Throwable) {
                        thrown = e
                        throw e
                    }
                }
            delay(300)
            job.cancel()
            job.join()
            scope.cancel()
            assertTrue(thrown is CancellationException)
        }

    @Test
    fun argumentsAreData() =
        runBlocking {
            val result = runner().run(listOf("/bin/echo", "$(touch x)"), emptyMap()) { }
            assertEquals(0, result.exitCode)
            assertFalse("the argument was run as a command", File(folder.root, "x").exists())
        }
}
