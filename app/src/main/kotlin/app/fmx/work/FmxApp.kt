package app.fmx.work

import android.app.Application
import android.content.Context
import android.system.Os
import android.system.OsConstants
import app.fmx.files.Inbox
import app.fmx.files.ResultStore
import app.fmx.queue.JobState
import app.fmx.queue.JobStore
import app.fmx.queue.MediaJobRunner
import app.fmx.queue.Queue
import app.fmx.run.ProcessRunner
import app.fmx.run.Programs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.io.File

/** The one of each thing the whole app shares. */
class FmxApp : Application() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    lateinit var programs: Programs
        private set
    lateinit var inbox: Inbox
        private set
    lateinit var store: ResultStore
        private set
    lateinit var queue: Queue
        private set

    override fun onCreate() {
        super.onCreate()
        programs = Programs(this, Dispatchers.IO)
        store = ResultStore(this, Dispatchers.IO)
        inbox =
            Inbox(
                resolver = contentResolver,
                folder = File(cacheDir, "inbox"),
                freeSpace = { cacheDir.usableSpace },
                io = Dispatchers.IO,
            )
        val runner =
            MediaJobRunner(
                context = this,
                programs = programs,
                inbox = inbox,
                store = store,
                processRunner =
                    ProcessRunner(cacheDir, Dispatchers.IO, kill = { pid ->
                        Os.kill(pid, OsConstants.SIGKILL)
                    }),
                io = Dispatchers.IO,
            )
        val jobs = JobStore(File(filesDir, "queue.json"))
        queue = Queue(runner, jobs, scope)
        val waiting = jobs.load()
        queue.restore(waiting)
        val keep = waiting.filter { it.state == JobState.Waiting }.map { it.spec.id }.toSet()
        inbox.clearAllExcept(keep)
    }
}

/** The app, as everything that needs the queue sees it. */
fun Context.fmxApp(): FmxApp = applicationContext as FmxApp
