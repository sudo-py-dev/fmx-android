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
import kotlinx.coroutines.launch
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
        // filesDir, not the cache: Android may purge the cache under a
        // running conversion, and a copied source is not cache.
        inbox =
            Inbox(
                resolver = contentResolver,
                folder = File(filesDir, "inbox"),
                freeSpace = { filesDir.usableSpace },
                io = Dispatchers.IO,
            )
        val runner =
            MediaJobRunner(
                context = this,
                programs = programs,
                inbox = inbox,
                store = store,
                processRunner =
                    ProcessRunner(filesDir, Dispatchers.IO, kill = { pid ->
                        Os.kill(pid, OsConstants.SIGKILL)
                    }),
                io = Dispatchers.IO,
            )
        val jobs = JobStore(File(filesDir, "queue.json"))
        queue = Queue(runner, jobs, scope, clock = { System.currentTimeMillis() })
        val saved = jobs.load()
        queue.restore(saved)
        // Waiting work from before Android closed the app goes on under the
        // service, not bare in this process.
        if (saved.any { it.state == JobState.Waiting }) {
            try {
                QueueService.start(this)
            } catch (e: IllegalStateException) {
                // why: Android refused a foreground start from here; the
                // queue still runs, and the next conversion starts it
            }
        }
        // Deleting old copies can be gigabytes: never on the main thread.
        val keep = saved.filter { it.state == JobState.Waiting }.map { it.spec.id }.toSet()
        scope.launch(Dispatchers.IO) { inbox.clearAllExcept(keep) }
    }
}

/** The app, as everything that needs the queue sees it. */
fun Context.fmxApp(): FmxApp = applicationContext as FmxApp
