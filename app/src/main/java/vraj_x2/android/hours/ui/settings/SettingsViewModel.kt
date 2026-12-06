package vraj_x2.android.hours.ui.settings

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vraj_x2.android.hours.data.repository.HoursRepository
import vraj_x2.android.hours.domain.HoursCsv
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import vraj_x2.android.hours.data.preferences.UserPreferencesRepository
import vraj_x2.android.hours.data.preferences.UserSettings
import vraj_x2.android.hours.geofence.WorkGeofence

class SettingsViewModel(
    private val appContext: Context,
    private val preferences: UserPreferencesRepository,
    private val repository: HoursRepository
) : ViewModel() {

    val settings: StateFlow<UserSettings> = preferences.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UserSettings())

    private val _isLocating = MutableStateFlow(false)
    val isLocating: StateFlow<Boolean> = _isLocating.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = _messages.receiveAsFlow()

    fun update(transform: (UserSettings) -> UserSettings) {
        viewModelScope.launch {
            runCatching { preferences.update(transform) }
                .onFailure { _messages.send("Couldn't save setting") }
        }
    }

    /** Call once location permissions are granted. Saves the current spot as work when asked or unset. */
    fun enableLeaveAlert(captureCurrentLocation: Boolean) {
        if (_isLocating.value) return
        viewModelScope.launch {
            _isLocating.value = true
            try {
                var workplace = preferences.settings.first().workplace
                if (captureCurrentLocation || workplace == null) {
                    workplace = runCatching { WorkGeofence.currentLocation(appContext) }.getOrNull()
                    if (workplace == null) {
                        _messages.send("Couldn't get your location. Is location turned on?")
                        return@launch
                    }
                }
                preferences.update { it.copy(workplace = workplace, leaveAlertEnabled = true) }
                if (WorkGeofence.sync(appContext, preferences.settings.first())) {
                    _messages.send(if (captureCurrentLocation) "Work location updated" else "Leave-work alert on")
                } else {
                    preferences.update { it.copy(leaveAlertEnabled = false) }
                    _messages.send("Couldn't start the alert. Check location access is \"Allow all the time\".")
                }
            } finally {
                _isLocating.value = false
            }
        }
    }

    fun disableLeaveAlert() {
        viewModelScope.launch {
            preferences.update { it.copy(leaveAlertEnabled = false) }
            WorkGeofence.sync(appContext, preferences.settings.first())
        }
    }

    fun exportBackup(uri: Uri) = withFile("Couldn't save backup") {
        val csv = repository.exportCsv()
        withContext(Dispatchers.IO) {
            appContext.contentResolver.openOutputStream(uri, "wt")?.use { it.write(csv.toByteArray()) }
                ?: error("Can't open file")
        }
        _messages.send("Backup saved")
    }

    fun restoreBackup(uri: Uri) = withFile("Couldn't read that file") {
        val text = withContext(Dispatchers.IO) {
            appContext.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() }
                ?: error("Can't open file")
        }
        try {
            val added = repository.importCsv(text)
            _messages.send(if (added == 0) "Nothing new to restore" else "Restored $added entries")
        } catch (e: HoursCsv.FormatException) {
            _messages.send(e.message ?: "Not a Hours backup file")
        }
    }

    private fun withFile(errorMessage: String, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _messages.send(errorMessage)
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
