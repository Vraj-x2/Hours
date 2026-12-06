package vraj_x2.android.hours

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import vraj_x2.android.hours.data.model.WorkLocation
import vraj_x2.android.hours.domain.HoursCsv
import java.time.LocalDate

class HoursCsvTest {
    private val a = HoursCsv.Row(LocalDate.of(2026, 11, 17), 8.0, WorkLocation.PRIMARY, true)
    private val b = HoursCsv.Row(LocalDate.of(2026, 11, 18), 7.25, WorkLocation.SECONDARY, false)

    @Test
    fun `encode then decode round-trips`() {
        assertEquals(listOf(a, b), HoursCsv.decode(HoursCsv.encode(listOf(b, a))))
    }

    @Test
    fun `decode rejects files that are not backups`() {
        assertThrows(HoursCsv.FormatException::class.java) { HoursCsv.decode("name,age\nbob,3") }
    }

    @Test
    fun `decode rejects the whole file on a bad row`() {
        val text = "date,hours,location,stat\n2026-11-17,8,PRIMARY,false\n2026-11-18,30,PRIMARY,false"
        val error = assertThrows(HoursCsv.FormatException::class.java) { HoursCsv.decode(text) }
        assertEquals(true, error.message!!.startsWith("Line 3"))
    }

    @Test
    fun `re-importing the same backup adds nothing but keeps genuine duplicates`() {
        assertEquals(emptyList<HoursCsv.Row>(), HoursCsv.newRows(listOf(a, b), listOf(a, b)))
        assertEquals(listOf(a), HoursCsv.newRows(listOf(a, b), listOf(a, a, b)))
    }
}
