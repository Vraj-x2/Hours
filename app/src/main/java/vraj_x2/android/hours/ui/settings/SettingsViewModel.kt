package vraj_x2.android.hours.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import vraj_x2.android.hours.data.preferences.UserPreferencesRepository

data class SettingsUiState(
    val hourlyRateInput: String = UserPreferencesRepository.DEFAULT_HOURLY_RATE.toString(),
    val vacationRateInput: String = (UserPreferencesRepository.DEFAULT_VACATION_RATE * 100).toString(),
    val isSaving: Boolean = false,
    val message: String? = null
)

class SettingsViewModel(
    private val preferences: UserPreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                preferences.hourlyRateFlow,
                preferences.vacationRateFlow
            ) { hourly, vacation ->
                SettingsUiState(
                    hourlyRateInput = hourly.format(2),
                    vacationRateInput = (vacation * 100).format(2)
                )
            }.collect { _uiState.value = it }
        }
    }

    fun onHourlyRateChange(value: String) {
        _uiState.value = _uiState.value.copy(hourlyRateInput = value)
    }

    fun onVacationRateChange(value: String) {
        _uiState.value = _uiState.value.copy(vacationRateInput = value)
    }

    fun save() {
        val hourly = _uiState.value.hourlyRateInput.toDoubleOrNull()
        val vacationPercent = _uiState.value.vacationRateInput.toDoubleOrNull()
        if (hourly == null || vacationPercent == null) {
            _uiState.value = _uiState.value.copy(message = "Enter valid numbers")
            return
        }
        val vacationRate = vacationPercent / 100.0

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true, message = null)
            runCatching {
                preferences.setHourlyRate(hourly)
                preferences.setVacationRate(vacationRate)
            }.onSuccess {
                _uiState.value = _uiState.value.copy(isSaving = false, message = "Saved")
            }.onFailure { error ->
                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    message = error.message ?: "Unable to save"
                )
            }
        }
    }

    fun consumeMessage() {
        _uiState.value = _uiState.value.copy(message = null)
    }

    companion object {
        fun factory(preferences: UserPreferencesRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SettingsViewModel(preferences) as T
                }
            }
    }
}

private fun Double.format(decimals: Int): String = "%.${decimals}f".format(this)
