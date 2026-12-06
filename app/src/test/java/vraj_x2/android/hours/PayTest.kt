package vraj_x2.android.hours

import org.junit.Assert.assertEquals
import org.junit.Test
import vraj_x2.android.hours.data.model.HoursEntry
import vraj_x2.android.hours.data.model.WorkLocation
import vraj_x2.android.hours.domain.PayPeriod
import vraj_x2.android.hours.domain.PayRates
import vraj_x2.android.hours.domain.buildHoursReport
import vraj_x2.android.hours.domain.calculatePay
import vraj_x2.android.hours.domain.formatHours
import java.time.LocalDate

class PayTest {

    private val rates = PayRates(hourly = 18.60, vacationRate = 0.04, deductionRate = 0.18)

    private fun entry(hours: Double, isStat: Boolean = false) =
        HoursEntry(0, LocalDate.of(2026, 7, 1), hours, WorkLocation.PRIMARY, isStat)

    @Test
    fun `first half period spans 1st to 15th`() {
        assertEquals(
            PayPeriod(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 15)),
            PayPeriod.containing(LocalDate.of(2026, 11, 15))
        )
    }

    @Test
    fun `second half period ends on last day of month including leap February`() {
        assertEquals(LocalDate.of(2028, 2, 29), PayPeriod.containing(LocalDate.of(2028, 2, 16)).end)
    }

    @Test
    fun `previous and next cross month and year boundaries`() {
        val jan1 = PayPeriod.containing(LocalDate.of(2027, 1, 3))
        assertEquals(PayPeriod(LocalDate.of(2026, 12, 16), LocalDate.of(2026, 12, 31)), jan1.previous())
        assertEquals(jan1, jan1.previous().next())
    }

    @Test
    fun `regular pay matches Jun 1-15 statement`() {
        // Statement: 88.50 h regular -> $1,646.10 gross, $65.84 vacation
        val pay = calculatePay(listOf(entry(40.0), entry(48.5)), rates)
        assertEquals(1646.10, pay.gross, 0.005)
        assertEquals(65.84, pay.vacation, 0.005)
    }

    @Test
    fun `stat hours are paid at one and a half times`() {
        // Statement Jul 1-15: 80 h regular ($1,488.00) + 8 h TM Stat @1.5 ($223.20)
        val pay = calculatePay(listOf(entry(80.0), entry(8.0, isStat = true)), rates)
        assertEquals(1711.20, pay.gross, 0.005)
        assertEquals(88.0, pay.totalHours, 0.0)
        assertEquals(8.0, pay.statHours, 0.0)
    }

    @Test
    fun `empty period is zero`() {
        assertEquals(0.0, calculatePay(emptyList(), rates).estimatedNet, 0.0)
    }

    @Test
    fun `hours format drops trailing zeros`() {
        assertEquals("8", 8.0.formatHours())
        assertEquals("7.25", 7.25.formatHours())
        assertEquals("8.5", 8.50.formatHours())
    }
}

class HoursReportTest {
    private val period = PayPeriod.containing(LocalDate.of(2026, 11, 20))

    @Test
    fun `report lists days in order with combined entries and totals`() {
        val entries = listOf(
            HoursEntry(1, LocalDate.of(2026, 11, 18), 2.0, WorkLocation.SECONDARY, false),
            HoursEntry(2, LocalDate.of(2026, 11, 18), 6.0, WorkLocation.PRIMARY, false),
            HoursEntry(3, LocalDate.of(2026, 11, 17), 8.0, WorkLocation.PRIMARY, true)
        )
        val expected = """
            Hours: Nov 16, 2026 – Nov 30, 2026

            Tue, Nov 17: 8 h  (59166 8 h stat)
            Wed, Nov 18: 8 h  (Other 2 h, 59166 6 h)

            Total: 16 h over 2 days, incl. 8 h stat holiday
        """.trimIndent()
        assertEquals(expected, buildHoursReport(period, entries))
    }
}
