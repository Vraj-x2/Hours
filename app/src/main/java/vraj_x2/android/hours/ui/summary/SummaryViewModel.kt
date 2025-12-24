package vraj_x2.android.hours.ui.summary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import vraj_x2.android.hours.data.model.HoursEntry
import vraj_x2.android.hours.data.model.WorkLocation
import vraj_x2.android.hours.data.repository.HoursRepository
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.Instant

data class PayPeriod(
    val label: String,
    val range: Pair<LocalDate, LocalDate>
)

data class DailyHoursPoint(
    val date: LocalDate,
    val hours: Double
)

data class SummaryUiState(
    val periods: List<PayPeriod> = emptyList(),
    val selectedIndex: Int = 0,
    val entries: List<HoursEntry> = emptyList(),
    val totalHours: Double = 0.0,
    val totalPrimary: Double = 0.0,
    val totalSecondary: Double = 0.0,
    val weeklyChart: List<DailyHoursPoint> = emptyList(),
    val biWeeklyChart: List<DailyHoursPoint> = emptyList(),
    val isChartLoading: Boolean = true,
    val chartError: String? = null,
    val isLoading: Boolean = true,
    val error: String? = null
)

class SummaryViewModel(
    private val repository: HoursRepository,
    private val zoneId: ZoneId = ZoneId.systemDefault()
) : ViewModel() {

    private val _uiState = MutableStateFlow(SummaryUiState())
    val uiState: StateFlow<SummaryUiState> = _uiState.asStateFlow()

    init {
        val periods = buildRecentPayPeriods(LocalDate.now(), 12)
        _uiState.value = _uiState.value.copy(periods = periods, selectedIndex = 0)
        refresh(periodIndex = 0)
    }

    fun onPeriodSelected(index: Int) {
        if (index == _uiState.value.selectedIndex) return
        _uiState.value = _uiState.value.copy(selectedIndex = index)
        refresh(periodIndex = index)
    }

    fun refresh(periodIndex: Int = _uiState.value.selectedIndex) {
        val periods = _uiState.value.periods
        if (periods.isEmpty() || periodIndex !in periods.indices) return
        val range = periods[periodIndex].range

        refreshCharts()

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            val result = runCatching {
                repository.getEntriesInRange(range.first, range.second)
                    .sortedByDescending { it.date }
            }
            result.onSuccess { entries ->
                _uiState.value = _uiState.value.copy(
                    entries = entries,
                    totalHours = entries.sumOf { it.hours },
                    totalPrimary = entries.filter { it.location == WorkLocation.PRIMARY }.sumOf { it.hours },
                    totalSecondary = entries.filter { it.location == WorkLocation.SECONDARY }.sumOf { it.hours },
                    isLoading = false,
                    error = null
                )
            }.onFailure { error ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = error.message ?: "Unable to load summary"
                    )
                }
        }
    }

    fun refreshCharts(referenceDate: LocalDate = LocalDate.now()) {
        val startDate = referenceDate.minusDays(13)
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isChartLoading = true, chartError = null)
            runCatching {
                repository.getEntriesInRange(startDate, referenceDate)
            }.onSuccess { entries ->
                val biWeeklyBuckets = buildDailyBuckets(startDate, referenceDate, entries)
                val weeklyBuckets = biWeeklyBuckets.takeLast(7)
                _uiState.value = _uiState.value.copy(
                    weeklyChart = weeklyBuckets,
                    biWeeklyChart = biWeeklyBuckets,
                    isChartLoading = false,
                    chartError = null
                )
            }.onFailure { error ->
                _uiState.value = _uiState.value.copy(
                    isChartLoading = false,
                    chartError = error.message ?: "Unable to load chart"
                )
            }
        }
    }

    fun deleteEntry(entry: HoursEntry) {
        viewModelScope.launch {
            val periodIndex = _uiState.value.selectedIndex
            _uiState.value = _uiState.value.copy(isLoading = true)
            runCatching { repository.deleteEntry(entry.id) }
                .onSuccess { refresh(periodIndex) }
                .onFailure { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = error.message ?: "Unable to delete entry"
                    )
                }
        }
    }

    fun updateEntry(
        entry: HoursEntry,
        date: LocalDate,
        hours: Double,
        location: WorkLocation,
        loggedAt: Instant
    ) {
        viewModelScope.launch {
            val periodIndex = _uiState.value.selectedIndex
            _uiState.value = _uiState.value.copy(isLoading = true)
            runCatching {
                repository.updateHoursEntry(
                    id = entry.id,
                    date = date,
                    hours = hours,
                    location = location,
                    loggedAt = loggedAt
                )
            }.onSuccess { refresh(periodIndex) }
                .onFailure { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = error.message ?: "Unable to update entry"
                    )
                }
        }
    }

    companion object {
        fun factory(repository: HoursRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SummaryViewModel(repository) as T
                }
            }
    }
}

private fun buildRecentPayPeriods(referenceDate: LocalDate, count: Int): List<PayPeriod> {
    val periods = mutableListOf<PayPeriod>()
    var start = if (referenceDate.dayOfMonth <= 15) {
        referenceDate.withDayOfMonth(1)
    } else {
        referenceDate.withDayOfMonth(16)
    }
    val formatter = DateTimeFormatter.ofPattern("MMM d")

    repeat(count) { index ->
        val end = if (start.dayOfMonth == 1) {
            start.withDayOfMonth(15)
        } else {
            start.withDayOfMonth(start.lengthOfMonth())
        }
        val label = when (index) {
            0 -> "This pay (${start.format(formatter)} - ${end.format(formatter)})"
            1 -> "Last pay (${start.format(formatter)} - ${end.format(formatter)})"
            else -> "${start.format(formatter)} - ${end.format(formatter)}"
        }
        periods.add(PayPeriod(label = label, range = start to end))

        // Move to previous period
        val prevEnd = start.minusDays(1)
        start = if (start.dayOfMonth == 1) {
            start.minusMonths(1).withDayOfMonth(16)
        } else {
            prevEnd.withDayOfMonth(1)
        }
    }

    return periods
}

private fun buildDailyBuckets(
    startDate: LocalDate,
    endDate: LocalDate,
    entries: List<HoursEntry>
): List<DailyHoursPoint> {
    val hoursByDate = entries.groupBy { it.date }
        .mapValues { (_, dayEntries) -> dayEntries.sumOf { it.hours } }

    val days = generateSequence(startDate) { it.plusDays(1) }
        .takeWhile { !it.isAfter(endDate) }

    return days.map { date ->
        DailyHoursPoint(
            date = date,
            hours = hoursByDate[date] ?: 0.0
        )
    }.toList()
}
