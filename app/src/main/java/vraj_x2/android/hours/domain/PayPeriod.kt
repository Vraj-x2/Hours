package vraj_x2.android.hours.domain

import java.time.LocalDate

/** Semi-monthly pay period (1st–15th, 16th–end of month), matching the employer's payroll. */
data class PayPeriod(val start: LocalDate, val end: LocalDate) {

    fun previous(): PayPeriod = containing(start.minusDays(1))

    fun next(): PayPeriod = containing(end.plusDays(1))

    operator fun contains(date: LocalDate): Boolean = !date.isBefore(start) && !date.isAfter(end)

    companion object {
        private const val FIRST_HALF_END = 15

        fun containing(date: LocalDate): PayPeriod =
            if (date.dayOfMonth <= FIRST_HALF_END) {
                PayPeriod(date.withDayOfMonth(1), date.withDayOfMonth(FIRST_HALF_END))
            } else {
                PayPeriod(date.withDayOfMonth(FIRST_HALF_END + 1), date.withDayOfMonth(date.lengthOfMonth()))
            }
    }
}
