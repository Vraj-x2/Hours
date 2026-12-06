package vraj_x2.android.hours.ui.summary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vraj_x2.android.hours.data.model.HoursEntry
import vraj_x2.android.hours.data.preferences.UserPreferencesRepository
import vraj_x2.android.hours.data.repository.HoursRepository
import vraj_x2.android.hours.domain.PayBreakdown
import vraj_x2.android.hours.domain.PayPeriod
import vraj_x2.android.hours.domain.PayRates
import vraj_x2.android.hours.domain.calculatePay
import java.time.LocalDate

data class SummaryUiState(
    val period: PayPeriod,
    val isCurrent: Boolean,
    val pay: PayBreakdown,
    val entries: List<HoursEntry>,
    val isLoading: Boolean,
    val error: String? = null
)

sealed interface SummaryEvent {
    data class Deleted(val entry: HoursEntry) : SummaryEvent
    data class Failed(val message: String) : SummaryEvent
}

private val EmptyPay = calculatePay(emptyList(), PayRates(0.0, 0.0, 0.0))

@OptIn(ExperimentalCoroutinesApi::class)
class SummaryViewModel(
    private val repository: HoursRepository,
    preferences: UserPreferencesRepository
) : ViewModel() {

    private val currentPeriod = PayPeriod.containing(LocalDate.now())
    private val period = MutableStateFlow(currentPeriod)

    private val _events = Channel<SummaryEvent>(Channel.BUFFERED)
    val events: Flow<SummaryEvent> = _events.receiveAsFlow()

    val state: StateFlow<SummaryUiState> = period
        .flatMapLatest { p ->
            combine(repository.observeRange(p.start, p.end), preferences.settings) { entries, settings ->
                SummaryUiState(
                    period = p,
                    isCurrent = p == currentPeriod,
                    pay = calculatePay(entries, settings.payRates),
                    entries = entries,
                    isLoading = false
                )
            }.catch {
                emit(SummaryUiState(p, p == currentPeriod, EmptyPay, emptyList(), false, "Couldn't load hours"))
            }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            SummaryUiState(currentPeriod, true, EmptyPay, emptyList(), isLoading = true)
        )

    fun previousPeriod() = period.update { it.previous() }

    fun nextPeriod() = period.update { if (it == currentPeriod) it else it.next() }

    fun update(entry: HoursEntry) = launchCatching("Couldn't save changes") { repository.update(entry) }

    fun delete(entry: HoursEntry) = launchCatching("Couldn't delete") {
        repository.delete(entry.id)
        _events.send(SummaryEvent.Deleted(entry))
    }

    fun restore(entry: HoursEntry) = launchCatching("Couldn't restore") {
        repository.add(entry.date, entry.hours, entry.location, entry.isStat)
    }

    private fun launchCatching(errorMessage: String, block: suspend () -> Unit) {
        viewModelScope.launch {
            runCatching { block() }.onFailure { _events.send(SummaryEvent.Failed(errorMessage)) }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
