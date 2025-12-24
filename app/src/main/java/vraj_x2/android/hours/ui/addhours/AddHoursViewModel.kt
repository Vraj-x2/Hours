package vraj_x2.android.hours.ui.addhours

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import vraj_x2.android.hours.data.model.WorkLocation
import vraj_x2.android.hours.data.repository.HoursRepository
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

data class AddHoursUiState(
    val date: LocalDate = LocalDate.now(),
    val time: LocalTime = LocalTime.now(),
    val hoursInput: String = "",
    val location: WorkLocation = WorkLocation.PRIMARY,
    val isSaving: Boolean = false,
    val message: String? = null
)

class AddHoursViewModel(
    private val repository: HoursRepository,
    private val zoneId: ZoneId = ZoneId.systemDefault()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddHoursUiState())
    val uiState: StateFlow<AddHoursUiState> = _uiState.asStateFlow()

    fun onHoursChange(value: String) {
        _uiState.value = _uiState.value.copy(hoursInput = value)
    }

    fun onDateChange(date: LocalDate) {
        _uiState.value = _uiState.value.copy(date = date)
    }

    fun onTimeChange(time: LocalTime) {
        _uiState.value = _uiState.value.copy(time = time)
    }

    fun onLocationChange(location: WorkLocation) {
        _uiState.value = _uiState.value.copy(location = location)
    }

    fun saveEntry(onSaved: () -> Unit = {}) {
        val hours = _uiState.value.hoursInput.toDoubleOrNull()
        if (hours == null || hours <= 0) {
            _uiState.value = _uiState.value.copy(message = "Enter a valid number of hours")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true, message = null)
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
                    message = "Saved"
                )
                onSaved()
            }.onFailure { error ->
                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    message = error.message ?: "Unable to save entry"
                )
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
