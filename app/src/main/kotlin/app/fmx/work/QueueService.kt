package app.fmx.work

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import app.fmx.queue.JobState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Keeps the queue running while the app is away. It ends by itself when
 * nothing waits and nothing runs, and it stops cleanly when Android says
 * the time is up. An empty queue is believed only after a grace period:
 * the job a start was asked for may not have landed in the queue yet.
 */
class QueueService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var watcher: kotlinx.coroutines.Job? = null
    private val heat =
        HeatGate(
            status = { getSystemService(PowerManager::class.java).currentThermalStatus },
            clock = { System.currentTimeMillis() },
            pause = { ms -> delay(ms) },
        )

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        Notifications.channel(this)
        app().queue.gate = { !heat.isTooHot() }
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        val asked = ServiceAction.of(intent?.action, intent?.getStringExtra(EXTRA_JOB))
        if (asked is ServiceAction.Stop) {
            app().queue.stop(asked.jobId)
            return START_NOT_STICKY
        }
        startForegroundForQueue()
        if (watcher == null) {
            watcher = scope.launch { watch() }
        }
        return START_NOT_STICKY
    }

    private fun app(): FmxApp = application as FmxApp

    private fun startForegroundForQueue() {
        val open = app().queue.snapshot().filterNot { it.state.isFinishedNow() }
        // Only a queue of downloads alone is data sync. An empty snapshot is
        // the job still landing, and a conversion is the usual case, so it
        // takes the media type rather than the wrong one from the race.
        val downloadsOnly = open.isNotEmpty() && open.all { it.spec.url != null }
        val type =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM && !downloadsOnly) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROCESSING
            } else {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            }
        startForeground(Notifications.ID, Notifications.progress(this, ProgressText("FMX", null, 0), null), type)
    }

    private suspend fun watch() {
        var lastUpdate = 0L
        var emptySince: Long? = null
        // Jobs this run of the service watched: the finished note counts
        // these, never every result the queue remembers.
        val watched = mutableSetOf<String>()
        while (true) {
            val jobs = app().queue.snapshot()
            val open = jobs.filterNot { it.state.isFinishedNow() }
            if (open.isEmpty()) {
                val since = emptySince ?: System.currentTimeMillis().also { emptySince = it }
                if (System.currentTimeMillis() - since >= EMPTY_GRACE_MS) {
                    val ready = jobs.count { it.spec.id in watched && it.state is JobState.Done }
                    if (ready > 0) {
                        getSystemService(NotificationManager::class.java)
                            .notify(Notifications.ID, Notifications.finished(this, ready, Notifications.openIntent(this)))
                    }
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    return
                }
            } else {
                emptySince = null
                watched.addAll(open.map { it.spec.id })
            }
            val current = open.firstOrNull { it.state is JobState.Running || it.state is JobState.Copying }
            val now = System.currentTimeMillis()
            if (open.isNotEmpty() && now - lastUpdate >= 1_000) {
                lastUpdate = now
                val percent =
                    when (val state = current?.state) {
                        is JobState.Running -> {
                            state.progress
                                ?.times(100)
                                ?.toInt()
                                ?.coerceIn(0, 100)
                        }

                        is JobState.Copying -> {
                            state.progress
                                ?.times(100)
                                ?.toInt()
                                ?.coerceIn(0, 100)
                        }

                        else -> {
                            null
                        }
                    }
                val text =
                    ProgressText(
                        name =
                            current
                                ?.spec
                                ?.sources
                                ?.firstOrNull()
                                ?.name ?: "FMX",
                        percent = percent,
                        waiting = (open.size - 1).coerceAtLeast(0),
                    )
                getSystemService(NotificationManager::class.java).notify(
                    Notifications.ID,
                    Notifications.progress(this, text, current?.spec?.id?.let { Notifications.stopIntent(this, it) }),
                )
            }
            // A hot phone waits: the gate keeps new jobs from starting, and
            // the watcher keeps its notification and its eyes open.
            if (!heat.isTooHot()) app().queue.nudge()
            delay(500)
        }
    }

    override fun onTimeout(
        startId: Int,
        fgsType: Int,
    ) {
        // Synchronous: the stopped states are on disk before the service goes.
        app().queue.stopAll()
        getSystemService(NotificationManager::class.java)
            .notify(Notifications.ID, Notifications.paused(this, Notifications.openIntent(this)))
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        app().queue.gate = null
        watcher = null
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "app.fmx.STOP"
        const val EXTRA_JOB = "job"

        /** How long an empty queue is doubted, for a job still landing. */
        private const val EMPTY_GRACE_MS = 2_000L

        fun start(context: Context) {
            context.startForegroundService(Intent(context, QueueService::class.java))
        }
    }
}

private fun JobState.isFinishedNow(): Boolean = this is JobState.Done || this is JobState.Failed || this is JobState.Stopped
