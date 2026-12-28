package app.fmx.lab

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import app.fmx.run.Programs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Converts the same made-up video for an hour, to see if Android lets it finish. */
class LabService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        val channel = NotificationChannel(CHANNEL, "FMX Lab", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        val notification =
            Notification
                .Builder(this, CHANNEL)
                .setContentTitle("FMX Lab")
                .setContentText("Converting for an hour")
                .setSmallIcon(android.R.drawable.stat_sys_download)
                .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROCESSING)
        } else {
            startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        }
        scope.launch { convertForAnHour() }
        return START_NOT_STICKY
    }

    private suspend fun convertForAnHour() {
        val programs = Programs(applicationContext, Dispatchers.IO)
        programs.prepare()
        val work = File(filesDir, "lab").apply { mkdirs() }
        val lab = Lab(programs, work)
        val log = File(filesDir, "lab/hour.txt")
        val clock = SimpleDateFormat("HH:mm:ss", Locale.ROOT)
        val end = System.currentTimeMillis() + 60 * 60 * 1000
        var round = 0
        while (System.currentTimeMillis() < end) {
            round++
            val started = System.currentTimeMillis()
            val result = runCatching { lab.convert() }.getOrElse { "failed: ${it.message}" }
            val took = (System.currentTimeMillis() - started) / 1000
            log.appendText("${clock.format(Date())} round $round $result took $took s\n")
            delay(1_000)
        }
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private companion object {
        const val CHANNEL = "lab"
    }
}
