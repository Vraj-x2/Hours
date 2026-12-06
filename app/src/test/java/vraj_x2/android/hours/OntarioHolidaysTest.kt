package vraj_x2.android.hours

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import vraj_x2.android.hours.domain.OntarioHolidays
import java.time.LocalDate

class OntarioHolidaysTest {

    @Test
    fun `2026 Ontario holidays match the official calendar`() {
        val expected = listOf(
            "2026-01-01", "2026-02-16", "2026-04-03", "2026-05-18", "2026-07-01",
            "2026-09-07", "2026-10-12", "2026-12-25", "2026-12-26"
        ).map(LocalDate::parse)
        assertEquals(expected, OntarioHolidays.holidaysIn(2026).keys.sorted())
    }

    @Test
    fun `Victoria Day falls on May 24 when that is a Monday`() {
        assertEquals("Victoria Day", OntarioHolidays.nameOf(LocalDate.of(2027, 5, 24)))
    }

    @Test
    fun `Good Friday 2027 is March 26`() {
        assertEquals("Good Friday", OntarioHolidays.nameOf(LocalDate.of(2027, 3, 26)))
    }

    @Test
    fun `Civic Holiday is not a public holiday`() {
        assertNull(OntarioHolidays.nameOf(LocalDate.of(2026, 8, 3)))
    }
}
