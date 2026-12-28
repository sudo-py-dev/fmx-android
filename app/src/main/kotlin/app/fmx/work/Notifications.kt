package app.fmx.work

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

/** What the one notification says while work runs. */
data class ProgressText(
    val name: String,
    val percent: Int?,
    val waiting: Int,
)

/**
 * One silent notification for the whole queue. The lock screen never shows a
 * file name: what someone is converting is their business.
 */
object Notifications {
    const val CHANNEL = "work"
    const val ID = 1

    fun channel(context: Context) {
        val channel = NotificationChannel(CHANNEL, "Converting", NotificationManager.IMPORTANCE_LOW)
        channel.setShowBadge(false)
        channel.lockscreenVisibility = Notification.VISIBILITY_PRIVATE
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** What anyone can read on a locked phone. */
    fun publicText(progress: ProgressText): String {
        val percent = progress.percent
        return if (percent == null) "FMX is working" else "FMX, $percent%"
    }

    /** What the person sees when the phone is open. */
    fun privateText(progress: ProgressText): String {
        val more = if (progress.waiting > 0) " · ${progress.waiting} more waiting" else ""
        val percent = progress.percent
        return if (percent == null) "${progress.name}$more" else "${progress.name}, $percent%$more"
    }

    fun progress(
        context: Context,
        progress: ProgressText,
        stop: PendingIntent?,
    ): Notification {
        val builder =
            Notification
                .Builder(context, CHANNEL)
                .setSmallIcon(android.R.drawable.stat_sys_download)
                .setContentTitle(context.getString(android.R.string.ok).let { "FMX" })
                .setContentText(privateText(progress))
                .setStyle(Notification.BigTextStyle().bigText(privateText(progress)))
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setPublicVersion(
                    Notification
                        .Builder(context, CHANNEL)
                        .setSmallIcon(android.R.drawable.stat_sys_download)
                        .setContentTitle("FMX")
                        .setContentText(publicText(progress))
                        .build(),
                ).setOnlyAlertOnce(true)
                .setOngoing(true)
                .setGroupAlertBehavior(Notification.GROUP_ALERT_SUMMARY)
        if (progress.percent != null) builder.setProgress(100, progress.percent, false)
        if (stop != null) builder.addAction(Notification.Action.Builder(null, "Stop", stop).build())
        return builder.build()
    }

    fun finished(
        context: Context,
        count: Int,
        open: PendingIntent?,
    ): Notification {
        val text = if (count == 1) "1 file ready" else "$count files ready"
        val builder =
            Notification
                .Builder(context, CHANNEL)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle("FMX")
                .setContentText(text)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setAutoCancel(true)
                .setGroupAlertBehavior(Notification.GROUP_ALERT_SUMMARY)
        if (open != null) builder.setContentIntent(open)
        return builder.build()
    }

    fun paused(
        context: Context,
        open: PendingIntent?,
    ): Notification {
        val builder =
            Notification
                .Builder(context, CHANNEL)
                .setSmallIcon(android.R.drawable.stat_notify_sync_noanim)
                .setContentTitle("FMX")
                .setContentText("Android paused FMX. Open it to go on.")
                .setAutoCancel(true)
        if (open != null) builder.setContentIntent(open)
        return builder.build()
    }

    fun stopIntent(
        context: Context,
        jobId: String,
    ): PendingIntent {
        val intent = Intent(context, QueueService::class.java).setAction(QueueService.ACTION_STOP).putExtra(QueueService.EXTRA_JOB, jobId)
        return PendingIntent.getService(context, jobId.hashCode(), intent, PendingIntent.FLAG_IMMUTABLE)
    }

    fun openIntent(context: Context): PendingIntent {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
        val safe = intent ?: Intent()
        return PendingIntent.getActivity(context, 0, safe, PendingIntent.FLAG_IMMUTABLE)
    }
}
