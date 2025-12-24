package vraj_x2.android.hours.notifications

import android.Manifest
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
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import vraj_x2.android.hours.MainActivity
import vraj_x2.android.hours.navigation.ScreenRoutes
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime

class HoursReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        createNotificationChannel()
        showNotification()
        scheduleDailyReminder(applicationContext)
        return Result.success()
    }

    private fun showNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val pendingIntent = createAddHoursPendingIntent()
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_edit)
            .setContentTitle("Log your hours")
            .setContentText("Reminder to add today's hours.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID, notification)
    }

    private fun createAddHoursPendingIntent(): PendingIntent {
        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TARGET_ROUTE, ScreenRoutes.AddHours.route)
        }

        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_IMMUTABLE else 0

        return PendingIntent.getActivity(applicationContext, 0, intent, flags)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = CHANNEL_DESCRIPTION
            }
            val manager = applicationContext.getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    companion object {
        private const val CHANNEL_ID = "hours_reminder_channel"
        private const val CHANNEL_NAME = "Hours Reminder"
        private const val CHANNEL_DESCRIPTION = "Daily reminder to log work hours."
        private const val NOTIFICATION_ID = 1001
        const val EXTRA_TARGET_ROUTE = "extra_target_route"
        private const val UNIQUE_WORK_NAME = "hours_reminder_daily"
        private val REMINDER_TIME: LocalTime = LocalTime.of(22, 0)

        fun scheduleDailyReminder(context: Context) {
            val initialDelay = timeUntilNextReminder()
            val request = OneTimeWorkRequestBuilder<HoursReminderWorker>()
                .setInitialDelay(initialDelay)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                UNIQUE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }

        private fun timeUntilNextReminder(
            now: LocalDateTime = LocalDateTime.now(),
            reminderTime: LocalTime = REMINDER_TIME
        ): Duration {
            val todayReminder = now.toLocalDate().atTime(reminderTime)
            val nextRun = if (now >= todayReminder) {
                todayReminder.plusDays(1)
            } else {
                todayReminder
            }
            return Duration.between(now, nextRun)
        }
    }
}
