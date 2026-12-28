package app.fmx.run

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.runInterruptible
import java.io.BufferedReader
import java.io.File
import java.io.InputStream
import java.io.InputStreamReader

data class RunResult(
    val exitCode: Int,
    val errorTail: String,
)

/**
 * Runs one program and reads its two outputs while it runs.
 * The program is started through a shell so that its own number is known,
 * which is what makes it possible to kill it and the children it started.
 */
class ProcessRunner(
    private val workDir: File,
    private val io: CoroutineDispatcher,
    private val kill: (Int) -> Unit,
    private val shell: String = defaultShell(),
) {
    suspend fun run(
        command: List<String>,
        environment: Map<String, String>,
        onLine: (String) -> Unit,
    ): RunResult =
        runInterruptible(io) {
            val pidFile = File.createTempFile("fmx", ".pid", workDir)
            val argv = listOf(shell, "-c", PID_SCRIPT, pidFile.absolutePath) + command
            val process =
                ProcessBuilder(argv)
                    .directory(workDir)
                    .apply {
                        environment().clear()
                        environment().putAll(environment)
                    }.start()
            process.outputStream.close()
            val errors = ErrorTail()
            val out = pump(process.inputStream, onLine)
            val err = pump(process.errorStream, errors::add)
            val code =
                try {
                    process.waitFor()
                } catch (e: InterruptedException) {
                    stop(pidFile, process)
                    throw CancellationException("stopped")
                }
            out.join()
            err.join()
            pidFile.delete()
            RunResult(code, errors.text())
        }

    private fun stop(
        pidFile: File,
        process: Process,
    ) {
        val pid = runCatching { pidFile.readText().trim().toInt() }.getOrNull()
        if (pid != null) {
            ProcTree.children(pid).asReversed().forEach { child ->
                runCatching { kill(child) }
            }
            runCatching { kill(pid) }
        }
        process.destroyForcibly()
        pidFile.delete()
    }

    private fun pump(
        stream: InputStream,
        onLine: (String) -> Unit,
    ): Thread =
        Thread {
            BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
                while (true) {
                    val line = reader.readLine() ?: break
                    onLine(line)
                }
            }
        }.apply {
            isDaemon = true
            start()
        }

    private class ErrorTail {
        private val lines = ArrayDeque<String>()

        @Synchronized
        fun add(line: String) {
            lines.addLast(line)
            if (lines.size > KEPT) lines.removeFirst()
        }

        @Synchronized
        fun text(): String = lines.joinToString("\n")
    }

    private companion object {
        const val KEPT = 6
        const val PID_SCRIPT = "echo \$\$ > \"\$0\"; exec \"\$@\""

        fun defaultShell(): String = if (File("/system/bin/sh").exists()) "/system/bin/sh" else "/bin/sh"
    }
}
