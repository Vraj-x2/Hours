package vraj_x2.android.hours.domain

import vraj_x2.android.hours.data.model.HoursEntry
import java.time.format.DateTimeFormatter

private val dayFormatter = DateTimeFormatter.ofPattern("EEE, MMM d")
private val rangeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy")

/** Plain-text, day-by-day hours report for sharing (e.g. with a manager). Pay is deliberately excluded. */
fun buildHoursReport(period: PayPeriod, entries: List<HoursEntry>): String = buildString {
    appendLine("Hours: ${period.start.format(rangeFormatter)} – ${period.end.format(rangeFormatter)}")
    appendLine()
    entries.groupBy { it.date }.toSortedMap().forEach { (date, day) ->
        append("${date.format(dayFormatter)}: ${day.sumOf { it.hours }.formatHours()} h")
        appendLine("  (${day.joinToString(", ") { it.describe() }})")
    }
    if (entries.isEmpty()) appendLine("No hours logged.")
    appendLine()
    val stat = entries.filter { it.isStat }.sumOf { it.hours }
    append("Total: ${entries.sumOf { it.hours }.formatHours()} h")
    append(" over ${entries.map { it.date }.distinct().size} days")
    if (stat > 0) append(", incl. ${stat.formatHours()} h stat holiday")
}

private fun HoursEntry.describe(): String =
    "${location.label} ${hours.formatHours()} h" + if (isStat) " stat" else ""
