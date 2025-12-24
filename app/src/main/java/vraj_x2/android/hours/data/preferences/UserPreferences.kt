package vraj_x2.android.hours.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.userPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

class UserPreferencesRepository(
    private val dataStore: DataStore<Preferences>
) {
    private val hourlyRateKey = doublePreferencesKey("hourly_rate")
    private val vacationRateKey = doublePreferencesKey("vacation_rate")

    val hourlyRateFlow: Flow<Double> = dataStore.data.map { prefs ->
        prefs[hourlyRateKey] ?: DEFAULT_HOURLY_RATE
    }

    val vacationRateFlow: Flow<Double> = dataStore.data.map { prefs ->
        prefs[vacationRateKey] ?: DEFAULT_VACATION_RATE
    }

    suspend fun setHourlyRate(rate: Double) {
        dataStore.edit { prefs -> prefs[hourlyRateKey] = rate }
    }

    suspend fun setVacationRate(rate: Double) {
        dataStore.edit { prefs -> prefs[vacationRateKey] = rate }
    }

    companion object {
        const val DEFAULT_HOURLY_RATE = 17.60
        const val DEFAULT_VACATION_RATE = 0.04
    }
}
