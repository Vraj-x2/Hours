package vraj_x2.android.hours.ui.addhours

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import vraj_x2.android.hours.data.model.HoursEntry
import vraj_x2.android.hours.data.model.WorkLocation
import vraj_x2.android.hours.data.repository.HoursRepository
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

enum class SaveState { Idle, Saving, Saved, Error }

data class AddHoursUiState(
    val date: LocalDate = LocalDate.now(),
    val time: LocalTime = LocalTime.now(),
    val hoursInput: String = "",
    val location: WorkLocation = WorkLocation.PRIMARY,
    val saveState: SaveState = SaveState.Idle,
    val isSaving: Boolean = false,
    val message: String? = null,
    val hoursInputError: String? = null,
    val todayTotal: Double = 0.0,
    val todayEntryCount: Int = 0,
    val isTodayLoading: Boolean = true
)

class AddHoursViewModel(
    private val repository: HoursRepository,
    private val zoneId: ZoneId = ZoneId.systemDefault()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddHoursUiState())
    val uiState: StateFlow<AddHoursUiState> = _uiState.asStateFlow()

    init {
        loadTodaySummary()
    }

    fun loadTodaySummary() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isTodayLoading = true)
            val today = LocalDate.now()
            runCatching {
                repository.getEntriesInRange(today, today)
            }.onSuccess { entries ->
                _uiState.value = _uiState.value.copy(
                    todayTotal = entries.sumOf { it.hours },
                    todayEntryCount = entries.size,
                    isTodayLoading = false
                )
            }.onFailure {
                _uiState.value = _uiState.value.copy(isTodayLoading = false)
            }
        }
    }

    fun onHoursChange(value: String) {
        _uiState.value = _uiState.value.copy(
            hoursInput = value,
            hoursInputError = null,
            saveState = if (_uiState.value.saveState == SaveState.Saved) SaveState.Idle else _uiState.value.saveState
        )
    }

    fun onDateChange(date: LocalDate) {
        _uiState.value = _uiState.value.copy(
            date = date,
            saveState = if (_uiState.value.saveState == SaveState.Saved) SaveState.Idle else _uiState.value.saveState
        )
    }

    fun onTimeChange(time: LocalTime) {
        _uiState.value = _uiState.value.copy(
            time = time,
            saveState = if (_uiState.value.saveState == SaveState.Saved) SaveState.Idle else _uiState.value.saveState
        )
    }

    fun onLocationChange(location: WorkLocation) {
        _uiState.value = _uiState.value.copy(
            location = location,
            saveState = if (_uiState.value.saveState == SaveState.Saved) SaveState.Idle else _uiState.value.saveState
        )
    }

    fun saveEntry() {
        val hours = _uiState.value.hoursInput.toDoubleOrNull()
        if (hours == null || hours <= 0) {
            _uiState.value = _uiState.value.copy(
                hoursInputError = "Enter a valid number of hours",
                message = "Enter a valid number of hours"
            )
            return
        }
        if (hours > 24) {
            _uiState.value = _uiState.value.copy(
                hoursInputError = "Hours cannot exceed 24",
                message = "Hours cannot exceed 24"
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isSaving = true,
                saveState = SaveState.Saving,
                message = null,
                hoursInputError = null
            )
            val state = _uiState.value
            val loggedInstant = state.date.atTime(state.time).atZone(zoneId).toInstant()

            val result = runCatching {
                repository.addHoursEntry(
                    date = state.date,
                    hours = hours,
                    location = state.location,
                    loggedAt = loggedInstant
                )
            }
            result.onSuccess {
                _uiState.value = _uiState.value.copy(
                    hoursInput = "",
                    time = LocalTime.now(),
                    isSaving = false,
                    saveState = SaveState.Saved,
                    message = "Saved"
                )
                // Refresh today's summary
                loadTodaySummary()
                // Reset save state back to idle after a delay
                delay(2500)
                if (_uiState.value.saveState == SaveState.Saved) {
                    _uiState.value = _uiState.value.copy(saveState = SaveState.Idle)
                }
            }.onFailure { error ->
                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    saveState = SaveState.Error,
                    message = error.message ?: "Unable to save entry"
                )
                delay(2000)
                if (_uiState.value.saveState == SaveState.Error) {
                    _uiState.value = _uiState.value.copy(saveState = SaveState.Idle)
                }
            }
        }
    }

    fun consumeMessage() {
        _uiState.value = _uiState.value.copy(message = null)
    }

    companion object {
        fun factory(repository: HoursRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AddHoursViewModel(repository) as T
                }
            }
    }
}
