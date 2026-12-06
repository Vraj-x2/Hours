package vraj_x2.android.hours.domain

import vraj_x2.android.hours.data.model.HoursEntry

/** Hours worked on a stat holiday are paid at 1.5x ("TM Stat @1.5" on the pay statement). */
const val STAT_MULTIPLIER = 1.5

data class PayRates(val hourly: Double, val vacationRate: Double, val deductionRate: Double)

data class PayBreakdown(
    val regularHours: Double,
    val statHours: Double,
    val gross: Double,
    val vacation: Double,
    val estimatedNet: Double
) {
    val totalHours: Double get() = regularHours + statHours
}

fun calculatePay(entries: List<HoursEntry>, rates: PayRates): PayBreakdown {
    val statHours = entries.filter { it.isStat }.sumOf { it.hours }
    val regularHours = entries.filterNot { it.isStat }.sumOf { it.hours }
    val gross = rates.hourly * (regularHours + statHours * STAT_MULTIPLIER)
    return PayBreakdown(
        regularHours = regularHours,
        statHours = statHours,
        gross = gross,
        vacation = gross * rates.vacationRate,
        estimatedNet = gross * (1 - rates.deductionRate)
    )
}
