package vraj_x2.android.hours.geofence

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import vraj_x2.android.hours.hoursApp

/** Geofences are cleared on reboot and app update; re-register them. */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) return

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                WorkGeofence.sync(context, context.hoursApp.preferences.settings.first())
            } catch (e: Exception) {
                Log.e("BootReceiver", "Geofence re-register failed", e)
            } finally {
                pending.finish()
            }
        }
    }
}
