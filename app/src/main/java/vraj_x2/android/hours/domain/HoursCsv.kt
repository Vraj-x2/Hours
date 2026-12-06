package vraj_x2.android.hours.domain

import vraj_x2.android.hours.data.model.HoursEntry
import vraj_x2.android.hours.data.model.WorkLocation
import java.time.LocalDate

/** Backup format: one row per entry. Also opens cleanly in Sheets/Excel. */
object HoursCsv {
    private const val HEADER = "date,hours,location,stat"
    private const val MAX_HOURS = 24.0

    /** An entry without identity, so backups can be restored into any database. */
    data class Row(val date: LocalDate, val hours: Double, val location: WorkLocation, val isStat: Boolean)

    class FormatException(message: String) : Exception(message)

    fun HoursEntry.toRow() = Row(date, hours, location, isStat)

    fun encode(rows: List<Row>): String = buildString {
        appendLine(HEADER)
        rows.sortedBy { it.date }.forEach { appendLine("${it.date},${it.hours},${it.location.name},${it.isStat}") }
    }

    /** Parses the whole file or throws [FormatException] naming the first bad line; never partially applies. */
    fun decode(text: String): List<Row> {
        val lines = text.lineSequence().map { it.trim() }.toList()
        if (lines.firstOrNull()?.removePrefix("\uFEFF") != HEADER) throw FormatException("Not a Hours backup file")
        return lines.drop(1).mapIndexedNotNull { index, line ->
            if (line.isEmpty()) null else parseRow(line) ?: throw FormatException("Line ${index + 2} is invalid: $line")
        }
    }

    /** Rows from [incoming] not already present, counting duplicates so re-importing a backup adds nothing. */
    fun newRows(existing: List<Row>, incoming: List<Row>): List<Row> {
        val remaining = existing.groupingBy { it }.eachCount().toMutableMap()
        return incoming.filter { row ->
            val count = remaining[row] ?: 0
            if (count > 0) remaining[row] = count - 1
            count == 0
        }
    }

    private fun parseRow(line: String): Row? {
        val parts = line.split(',')
        if (parts.size != 4) return null
        val date = runCatching { LocalDate.parse(parts[0]) }.getOrNull() ?: return null
        val hours = parts[1].toDoubleOrNull()?.takeIf { it > 0 && it <= MAX_HOURS } ?: return null
        val location = WorkLocation.entries.firstOrNull { it.name == parts[2] } ?: return null
        val isStat = parts[3].toBooleanStrictOrNull() ?: return null
        return Row(date, hours, location, isStat)
    }
}
