package vraj_x2.android.hours.ui.log

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vraj_x2.android.hours.data.model.HoursEntry
import vraj_x2.android.hours.data.model.WorkLocation
import vraj_x2.android.hours.data.preferences.UserPreferencesRepository
import vraj_x2.android.hours.data.preferences.UserSettings
import vraj_x2.android.hours.data.repository.HoursRepository
import vraj_x2.android.hours.domain.OntarioHolidays
import vraj_x2.android.hours.ui.components.clampHours
import java.time.LocalDate

data class LogUiState(
    val date: LocalDate = LocalDate.now(),
    val hours: Double = UserSettings.DEFAULT_HOURS,
    val location: WorkLocation = WorkLocation.PRIMARY,
    val isStat: Boolean = OntarioHolidays.nameOf(date) != null,
    val dayEntries: List<HoursEntry> = emptyList(),
    val isSaving: Boolean = false
) {
    val holidayName: String? get() = OntarioHolidays.nameOf(date)
}

sealed interface LogEvent {
    data class Saved(val id: Long, val hours: Double) : LogEvent
    data class Failed(val message: String) : LogEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class LogViewModel(
    private val repository: HoursRepository,
    preferences: UserPreferencesRepository
) : ViewModel() {

    private val _state = MutableStateFlow(LogUiState())
    val state: StateFlow<LogUiState> = _state.asStateFlow()

    private val _events = Channel<LogEvent>(Channel.BUFFERED)
    val events: Flow<LogEvent> = _events.receiveAsFlow()

    private var defaultHours = UserSettings.DEFAULT_HOURS

    init {
        viewModelScope.launch {
            preferences.settings.map { it.defaultHours }.distinctUntilChanged().collect { newDefault ->
                // Follow the default unless the user has already changed the value.
                _state.update { if (it.hours == defaultHours) it.copy(hours = newDefault) else it }
                defaultHours = newDefault
            }
        }
        viewModelScope.launch {
            _state.map { it.date }
                .distinctUntilChanged()
                .flatMapLatest { repository.observeRange(it, it) }
                .catch { _events.send(LogEvent.Failed("Couldn't load entries")) }
                .collect { entries -> _state.update { it.copy(dayEntries = entries) } }
        }
    }

    fun setDate(date: LocalDate) =
        _state.update { it.copy(date = date, isStat = OntarioHolidays.nameOf(date) != null) }
    fun setHours(hours: Double) = _state.update { it.copy(hours = hours.clampHours()) }
    fun setLocation(location: WorkLocation) = _state.update { it.copy(location = location) }
    fun setStat(isStat: Boolean) = _state.update { it.copy(isStat = isStat) }

    fun save() {
        val current = _state.value
        if (current.isSaving) return
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            runCatching {
                repository.add(current.date, current.hours, current.location, current.isStat)
            }.onSuccess { id ->
                _state.update {
                    it.copy(isSaving = false, hours = defaultHours, isStat = it.holidayName != null)
                }
                _events.send(LogEvent.Saved(id, current.hours))
            }.onFailure {
                _state.update { it.copy(isSaving = false) }
                _events.send(LogEvent.Failed("Couldn't save. Try again."))
            }
        }
    }

    fun undo(id: Long) {
        viewModelScope.launch {
            runCatching { repository.delete(id) }
                .onFailure { _events.send(LogEvent.Failed("Couldn't undo")) }
        }
    }
}
