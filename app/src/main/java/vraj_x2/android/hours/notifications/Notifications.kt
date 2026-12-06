package vraj_x2.android.hours.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import vraj_x2.android.hours.MainActivity
import vraj_x2.android.hours.R
import vraj_x2.android.hours.domain.formatHours

/** Owns the notification channel and the "log your hours" prompt shared by the reminder and leave alert. */
object Notifications {
    private const val CHANNEL_ID = "hours_reminder_channel"
    private const val CONFIRMATION_TIMEOUT_MS = 10_000L
    const val REMINDER_ID = 1001
    const val LEAVE_WORK_ID = 1002
    const val WIDGET_ID = 1003

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(CHANNEL_ID, "Reminders", NotificationManager.IMPORTANCE_DEFAULT)
            .apply { description = "Reminders to log your work hours." }
        context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
    }

    fun canPost(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    /** Prompt with a one-tap action that logs [quickLogHours] at the primary location for today. */
    fun showLogPrompt(context: Context, id: Int, title: String, text: String, quickLogHours: Double) {
        val quickLog = PendingIntent.getBroadcast(
            context,
            id,
            QuickLogReceiver.intent(context, quickLogHours, id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        post(
            context,
            id,
            builder(context, title, text)
                .addAction(0, "Log ${quickLogHours.formatHours()} h", quickLog)
                .addAction(0, "Open app", openAppIntent(context))
        )
    }

    fun showConfirmation(context: Context, id: Int, text: String) {
        post(context, id, builder(context, "Hours", text).setTimeoutAfter(CONFIRMATION_TIMEOUT_MS))
    }

    private fun builder(context: Context, title: String, text: String) =
        NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)

    fun openAppIntent(context: Context): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    @SuppressLint("MissingPermission") // guarded by canPost
    private fun post(context: Context, id: Int, builder: NotificationCompat.Builder) {
        if (!canPost(context)) return
        NotificationManagerCompat.from(context).notify(id, builder.build())
    }
}
