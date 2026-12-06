package vraj_x2.android.hours.geofence

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import vraj_x2.android.hours.hoursApp
import vraj_x2.android.hours.notifications.Notifications
import java.time.LocalDate

/** On leaving work, prompt to log hours unless today already has hours. */
class GeofenceReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val event = GeofencingEvent.fromIntent(intent) ?: return
        if (event.hasError()) {
            Log.w(TAG, "Geofence error ${event.errorCode}")
            return
        }
        if (event.geofenceTransition != Geofence.GEOFENCE_TRANSITION_EXIT) return

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.hoursApp
                if (app.repository.totalHoursOn(LocalDate.now()) == 0.0) {
                    Notifications.showLogPrompt(
                        context,
                        Notifications.LEAVE_WORK_ID,
                        title = "Done for the day?",
                        text = "You just left work. Log today's hours.",
                        quickLogHours = app.preferences.settings.first().defaultHours
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Leave-work prompt failed", e)
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        const val TAG = "GeofenceReceiver"
    }
}
