package vraj_x2.android.hours

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import vraj_x2.android.hours.geofence.WorkGeofence
import vraj_x2.android.hours.notifications.HoursReminderWorker
import vraj_x2.android.hours.notifications.Notifications
import vraj_x2.android.hours.ui.HoursRoot
import vraj_x2.android.hours.ui.theme.HoursTheme

class MainActivity : ComponentActivity() {

    private val requestNotifications =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        HoursReminderWorker.schedule(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !Notifications.canPost(this)) {
            requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        lifecycleScope.launch {
            WorkGeofence.sync(applicationContext, hoursApp.preferences.settings.first())
        }

        setContent {
            HoursTheme { HoursRoot() }
        }
    }
}
