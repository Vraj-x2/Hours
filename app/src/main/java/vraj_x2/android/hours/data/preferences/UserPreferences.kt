package vraj_x2.android.hours.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import vraj_x2.android.hours.domain.PayRates

val Context.userPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

data class Workplace(val latitude: Double, val longitude: Double)

data class UserSettings(
    val defaultHours: Double = DEFAULT_HOURS,
    val hourlyRate: Double = DEFAULT_HOURLY_RATE,
    val vacationRate: Double = DEFAULT_VACATION_RATE,
    val deductionRate: Double = DEFAULT_DEDUCTION_RATE,
    val workplace: Workplace? = null,
    val leaveAlertEnabled: Boolean = false
) {
    val payRates: PayRates get() = PayRates(hourlyRate, vacationRate, deductionRate)

    companion object {
        const val DEFAULT_HOURS = 8.0
        // From pay statements: $18.60/h, 4% vacation accrual, ~18% tax/CPP/EI.
        const val DEFAULT_HOURLY_RATE = 18.60
        const val DEFAULT_VACATION_RATE = 0.04
        const val DEFAULT_DEDUCTION_RATE = 0.18
    }
}

class UserPreferencesRepository(private val dataStore: DataStore<Preferences>) {

    val settings: Flow<UserSettings> = dataStore.data.map { it.toSettings() }

    suspend fun update(transform: (UserSettings) -> UserSettings) {
        dataStore.edit { prefs -> prefs.write(transform(prefs.toSettings())) }
    }

    private fun Preferences.toSettings(): UserSettings {
        val lat = this[WORK_LAT]
        val lng = this[WORK_LNG]
        return UserSettings(
            defaultHours = this[DEFAULT_HOURS] ?: UserSettings.DEFAULT_HOURS,
            hourlyRate = this[HOURLY_RATE] ?: UserSettings.DEFAULT_HOURLY_RATE,
            vacationRate = this[VACATION_RATE] ?: UserSettings.DEFAULT_VACATION_RATE,
            deductionRate = this[DEDUCTION_RATE] ?: UserSettings.DEFAULT_DEDUCTION_RATE,
            workplace = if (lat != null && lng != null) Workplace(lat, lng) else null,
            leaveAlertEnabled = this[LEAVE_ALERT] ?: false
        )
    }

    private fun MutablePreferences.write(s: UserSettings) {
        this[DEFAULT_HOURS] = s.defaultHours
        this[HOURLY_RATE] = s.hourlyRate
        this[VACATION_RATE] = s.vacationRate
        this[DEDUCTION_RATE] = s.deductionRate
        this[LEAVE_ALERT] = s.leaveAlertEnabled
        if (s.workplace != null) {
            this[WORK_LAT] = s.workplace.latitude
            this[WORK_LNG] = s.workplace.longitude
        } else {
            remove(WORK_LAT)
            remove(WORK_LNG)
        }
    }

    private companion object {
        val DEFAULT_HOURS = doublePreferencesKey("default_hours")
        val HOURLY_RATE = doublePreferencesKey("hourly_rate")
        val VACATION_RATE = doublePreferencesKey("vacation_rate")
        val DEDUCTION_RATE = doublePreferencesKey("deduction_rate")
        val WORK_LAT = doublePreferencesKey("work_lat")
        val WORK_LNG = doublePreferencesKey("work_lng")
        val LEAVE_ALERT = booleanPreferencesKey("leave_alert_enabled")
    }
}
