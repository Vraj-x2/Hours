package vraj_x2.android.hours.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.temporal.TemporalAdjusters

/** Ontario public holidays under the Employment Standards Act (Civic Holiday is not one). */
object OntarioHolidays {

    fun nameOf(date: LocalDate): String? = holidaysIn(date.year)[date]

    fun holidaysIn(year: Int): Map<LocalDate, String> {
        val easter = easterSunday(year)
        return mapOf(
            LocalDate.of(year, Month.JANUARY, 1) to "New Year's Day",
            nthWeekday(year, Month.FEBRUARY, DayOfWeek.MONDAY, 3) to "Family Day",
            easter.minusDays(2) to "Good Friday",
            // Monday on or before May 24
            LocalDate.of(year, Month.MAY, 25).with(TemporalAdjusters.previous(DayOfWeek.MONDAY)) to "Victoria Day",
            LocalDate.of(year, Month.JULY, 1) to "Canada Day",
            nthWeekday(year, Month.SEPTEMBER, DayOfWeek.MONDAY, 1) to "Labour Day",
            nthWeekday(year, Month.OCTOBER, DayOfWeek.MONDAY, 2) to "Thanksgiving",
            LocalDate.of(year, Month.DECEMBER, 25) to "Christmas Day",
            LocalDate.of(year, Month.DECEMBER, 26) to "Boxing Day"
        )
    }

    private fun nthWeekday(year: Int, month: Month, day: DayOfWeek, n: Int): LocalDate =
        LocalDate.of(year, month, 1).with(TemporalAdjusters.dayOfWeekInMonth(n, day))

    /** Anonymous Gregorian algorithm (Meeus/Jones/Butcher). */
    private fun easterSunday(year: Int): LocalDate {
        val a = year % 19
        val b = year / 100
        val c = year % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31
        val day = (h + l - 7 * m + 114) % 31 + 1
        return LocalDate.of(year, month, day)
    }
}
