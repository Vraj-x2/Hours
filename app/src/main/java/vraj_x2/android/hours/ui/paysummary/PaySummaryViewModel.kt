package vraj_x2.android.hours.ui.paysummary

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
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private const val DEFAULT_HOURLY_RATE = 17.60
private const val DEFAULT_VACATION_RATE = 0.04

data class PaySummaryUiState(
    val payPeriodLabel: String = "",
    val totalHours: Double = 0.0,
    val regularHours: Double = 0.0,
    val stat1xHours: Double = 0.0,
    val stat1_5xHours: Double = 0.0,
    val primaryLocationHours: Double = 0.0,
    val secondaryLocationHours: Double = 0.0,
    val hourlyRate: Double = DEFAULT_HOURLY_RATE,
    val estimatedGrossPay: Double = 0.0,
    val vacationAccrued: Double = 0.0,
    val isLoading: Boolean = true
)

class PaySummaryViewModel(
    private val repository: HoursRepository,
    private val hourlyRate: Double = DEFAULT_HOURLY_RATE,
    private val vacationRate: Double = DEFAULT_VACATION_RATE
) : ViewModel() {

    private val _uiState = MutableStateFlow(PaySummaryUiState())
    val uiState: StateFlow<PaySummaryUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        val period = currentBiWeekRange(LocalDate.now())
        val label = formatPeriodLabel(period)
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, payPeriodLabel = label)
            runCatching { repository.getEntriesInRange(period.first, period.second) }
                .onSuccess { entries ->
                    val total = entries.sumOf { it.hours }
                    var stat1x = 0.0
                    var stat1_5x = 0.0
                    var regular = 0.0

                    entries.forEach { entry ->
                        if (entry.isStat) {
                            if (entry.statMultiplier >= 1.45) {
                                stat1_5x += entry.hours
                            } else {
                                stat1x += entry.hours
                            }
                        } else {
                            regular += entry.hours
                        }
                    }

                    val primaryHours = entries
                        .filter { it.location == WorkLocation.PRIMARY }
                        .sumOf { it.hours }
                    val secondaryHours = entries
                        .filter { it.location == WorkLocation.SECONDARY }
                        .sumOf { it.hours }

                    val gross = hourlyRate * (regular + stat1x * 1.0 + stat1_5x * 1.5)
                    val vacation = gross * vacationRate

                    _uiState.value = _uiState.value.copy(
                        payPeriodLabel = label,
                        totalHours = total,
                        regularHours = regular,
                        stat1xHours = stat1x,
                        stat1_5xHours = stat1_5x,
                        primaryLocationHours = primaryHours,
                        secondaryLocationHours = secondaryHours,
                        hourlyRate = hourlyRate,
                        estimatedGrossPay = gross,
                        vacationAccrued = vacation,
                        isLoading = false
                    )
                }
                .onFailure {
                    _uiState.value = _uiState.value.copy(
                        payPeriodLabel = label,
                        totalHours = 0.0,
                        regularHours = 0.0,
                        stat1xHours = 0.0,
                        stat1_5xHours = 0.0,
                        primaryLocationHours = 0.0,
                        secondaryLocationHours = 0.0,
                        hourlyRate = hourlyRate,
                        estimatedGrossPay = 0.0,
                        vacationAccrued = 0.0,
                        isLoading = false
                    )
                }
        }
    }

    companion object {
        private val BIWEEK_START: LocalDate = LocalDate.of(2024, 1, 1)
        private val PERIOD_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d")

        fun currentBiWeekRange(today: LocalDate): Pair<LocalDate, LocalDate> {
            val days = ChronoUnit.DAYS.between(BIWEEK_START, today).coerceAtLeast(0)
            val cycles = (days / 14) * 14
            val start = BIWEEK_START.plusDays(cycles)
            val end = start.plusDays(13)
            return start to end
        }

        fun formatPeriodLabel(range: Pair<LocalDate, LocalDate>): String {
            val (start, end) = range
            return "${start.format(PERIOD_FORMATTER)} - ${end.format(PERIOD_FORMATTER)}"
        }

        fun factory(
            repository: HoursRepository,
            hourlyRate: Double = DEFAULT_HOURLY_RATE,
            vacationRate: Double = DEFAULT_VACATION_RATE
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return PaySummaryViewModel(repository, hourlyRate, vacationRate) as T
                }
            }
    }
}
