package vraj_x2.android.hours.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import vraj_x2.android.hours.data.model.WorkLocation
import vraj_x2.android.hours.domain.OntarioHolidays
import vraj_x2.android.hours.domain.formatHours
import vraj_x2.android.hours.hoursApp
import java.time.LocalDate

/** Handles the "Log 8 h" notification action without opening the app. */
class QuickLogReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val hours = intent.getDoubleExtra(EXTRA_HOURS, -1.0)
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, Notifications.REMINDER_ID)
        if (hours <= 0 || hours > MAX_HOURS) return

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val today = LocalDate.now()
                val isStat = OntarioHolidays.nameOf(today) != null
                context.hoursApp.repository.add(today, hours, WorkLocation.PRIMARY, isStat)
                Notifications.showConfirmation(context, notificationId, "${hours.formatHours()} h added for today.")
            } catch (e: Exception) {
                Log.e(TAG, "Quick log failed", e)
                Notifications.showConfirmation(context, notificationId, "Couldn't save. Open the app to log hours.")
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private const val TAG = "QuickLogReceiver"
        private const val EXTRA_HOURS = "hours"
        private const val EXTRA_NOTIFICATION_ID = "notification_id"
        private const val MAX_HOURS = 24.0

        fun intent(context: Context, hours: Double, notificationId: Int) =
            Intent(context, QuickLogReceiver::class.java)
                .putExtra(EXTRA_HOURS, hours)
                .putExtra(EXTRA_NOTIFICATION_ID, notificationId)
    }
}
