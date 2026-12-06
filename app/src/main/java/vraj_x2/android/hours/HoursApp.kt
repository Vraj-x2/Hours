package vraj_x2.android.hours

import android.app.Application
import android.content.Context
import vraj_x2.android.hours.data.local.HoursDatabase
import vraj_x2.android.hours.data.preferences.UserPreferencesRepository
import vraj_x2.android.hours.data.preferences.userPrefsDataStore
import vraj_x2.android.hours.data.repository.HoursRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import vraj_x2.android.hours.notifications.Notifications
import vraj_x2.android.hours.widget.HoursWidget

/** Single owner of app-wide dependencies, shared by UI, workers and receivers. */
class HoursApp : Application() {

    val repository: HoursRepository by lazy {
        HoursRepository(HoursDatabase.getInstance(this).hoursEntryDao())
    }

    val preferences: UserPreferencesRepository by lazy {
        UserPreferencesRepository(userPrefsDataStore)
    }

    override fun onCreate() {
        super.onCreate()
        Notifications.createChannel(this)
        // Any write (app, notification action, widget) refreshes the widget. Settings too, for "Log 8 h".
        appScope.launch {
            merge(repository.observeChanges(), preferences.settings.map { })
                .collect { HoursWidget.refresh(this@HoursApp) }
        }
    }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
}

val Context.hoursApp: HoursApp get() = applicationContext as HoursApp
