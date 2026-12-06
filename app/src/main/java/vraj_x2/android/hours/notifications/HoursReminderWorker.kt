package vraj_x2.android.hours.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.first
import vraj_x2.android.hours.hoursApp
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Daily 10 PM reminder, skipped when hours are already logged for today. */
class HoursReminderWorker(appContext: Context, params: WorkerParameters) :
    CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext.hoursApp
        try {
            if (app.repository.totalHoursOn(LocalDate.now()) == 0.0) {
                Notifications.showLogPrompt(
                    applicationContext,
                    Notifications.REMINDER_ID,
                    title = "Log your hours",
                    text = "Nothing logged for today yet.",
                    quickLogHours = app.preferences.settings.first().defaultHours
                )
            }
        } finally {
            schedule(applicationContext)
        }
        return Result.success()
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "hours_reminder_daily"
        private val REMINDER_TIME: LocalTime = LocalTime.of(22, 0)

        fun schedule(context: Context) {
            val request = OneTimeWorkRequestBuilder<HoursReminderWorker>()
                .setInitialDelay(timeUntilNextReminder(LocalDateTime.now()))
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork(UNIQUE_WORK_NAME, ExistingWorkPolicy.REPLACE, request)
        }

        internal fun timeUntilNextReminder(now: LocalDateTime): Duration {
            val today = now.toLocalDate().atTime(REMINDER_TIME)
            return Duration.between(now, if (now < today) today else today.plusDays(1))
        }
    }
}
