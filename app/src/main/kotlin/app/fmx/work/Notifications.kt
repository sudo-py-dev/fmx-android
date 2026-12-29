package app.fmx.work

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import app.fmx.MainActivity
import app.fmx.R
import app.fmx.ui.ROUTE_DONE
import app.fmx.ui.ROUTE_WORKING

/** What the one notification says while work runs. */
data class ProgressText(
    val name: String,
    val percent: Int?,
    val waiting: Int,
)

/**
 * One silent notification for the whole queue. The lock screen never shows a
 * file name: what someone is converting is their business. A tap opens the
 * screen the work is on: Working while it runs, Done when it is ready.
 */
object Notifications {
    const val CHANNEL = "work"
    const val ID = 1
    const val EXTRA_ROUTE = "app.fmx.ROUTE"

    fun channel(context: Context) {
        val name = context.getString(R.string.converting)
        val channel = NotificationChannel(CHANNEL, name, NotificationManager.IMPORTANCE_LOW)
        channel.setShowBadge(false)
        channel.lockscreenVisibility = Notification.VISIBILITY_PRIVATE
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** What anyone can read on a locked phone. */
    fun publicText(
        context: Context,
        progress: ProgressText,
    ): String {
        val percent = progress.percent
        return if (percent == null) {
            context.getString(R.string.notification_working)
        } else {
            context.getString(R.string.notification_working_percent, percent)
        }
    }

    /** What the person sees when the phone is open. */
    fun privateText(
        context: Context,
        progress: ProgressText,
    ): String {
        val more =
            if (progress.waiting > 0) {
                " · " + context.getString(R.string.notification_more_waiting, progress.waiting)
            } else {
                ""
            }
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
                .setContentTitle(context.getString(R.string.app_name))
                .setContentText(privateText(context, progress))
                .setStyle(Notification.BigTextStyle().bigText(privateText(context, progress)))
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setContentIntent(openIntent(context, ROUTE_WORKING))
                .setPublicVersion(
                    Notification
                        .Builder(context, CHANNEL)
                        .setSmallIcon(android.R.drawable.stat_sys_download)
                        .setContentTitle(context.getString(R.string.app_name))
                        .setContentText(publicText(context, progress))
                        .build(),
                ).setOnlyAlertOnce(true)
                .setOngoing(true)
                .setGroupAlertBehavior(Notification.GROUP_ALERT_SUMMARY)
        if (progress.percent != null) builder.setProgress(100, progress.percent, false)
        if (stop != null) {
            val label = context.getString(R.string.stop)
            builder.addAction(Notification.Action.Builder(null, label, stop).build())
        }
        return builder.build()
    }

    fun finished(
        context: Context,
        count: Int,
        @Suppress("UNUSED_PARAMETER") open: PendingIntent?,
    ): Notification {
        val text =
            if (count == 1) context.getString(R.string.ready_one) else context.getString(R.string.ready_many, count)
        return Notification
            .Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(text)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setContentIntent(openIntent(context, ROUTE_DONE))
            .setAutoCancel(true)
            .setGroupAlertBehavior(Notification.GROUP_ALERT_SUMMARY)
            .build()
    }

    fun paused(
        context: Context,
        open: PendingIntent?,
    ): Notification =
        Notification
            .Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_notify_sync_noanim)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(context.getString(R.string.notification_paused))
            .setContentIntent(open ?: openIntent(context, ROUTE_WORKING))
            .setAutoCancel(true)
            .build()

    fun stopIntent(
        context: Context,
        jobId: String,
    ): PendingIntent {
        val intent = Intent(context, QueueService::class.java).setAction(QueueService.ACTION_STOP).putExtra(QueueService.EXTRA_JOB, jobId)
        return PendingIntent.getService(context, jobId.hashCode(), intent, PendingIntent.FLAG_IMMUTABLE)
    }

    /** Opens FMX on the screen named by [route], reusing the running activity. */
    fun openIntent(
        context: Context,
        route: String = ROUTE_WORKING,
    ): PendingIntent {
        val intent =
            Intent(context, MainActivity::class.java)
                .putExtra(EXTRA_ROUTE, route)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getActivity(context, route.hashCode(), intent, flags)
    }
}
