package vraj_x2.android.hours.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import vraj_x2.android.hours.data.local.HoursEntryDao
import vraj_x2.android.hours.data.local.HoursEntryEntity
import vraj_x2.android.hours.data.model.HoursEntry
import vraj_x2.android.hours.data.model.WorkLocation
import vraj_x2.android.hours.domain.HoursCsv
import vraj_x2.android.hours.domain.HoursCsv.toRow
import java.time.LocalDate

class HoursRepository(private val dao: HoursEntryDao) {

    suspend fun add(date: LocalDate, hours: Double, location: WorkLocation, isStat: Boolean): Long =
        dao.insert(newEntity(HoursCsv.Row(date, hours, location, isStat)))

    suspend fun exportCsv(): String = HoursCsv.encode(dao.getAll().mapNotNull { it.toDomain()?.toRow() })

    /** Adds backup rows that aren't already here; returns how many were added. */
    suspend fun importCsv(text: String): Int {
        val incoming = HoursCsv.decode(text)
        val existing = dao.getAll().mapNotNull { it.toDomain()?.toRow() }
        val toAdd = HoursCsv.newRows(existing, incoming)
        dao.insertAll(toAdd.map(::newEntity))
        return toAdd.size
    }

    private fun newEntity(row: HoursCsv.Row): HoursEntryEntity {
        val now = System.currentTimeMillis()
        return HoursEntryEntity(
            dateEpochDay = row.date.toEpochDay(),
            hours = row.hours,
            location = row.location.name,
            createdAtEpochMilli = now,
            loggedAtEpochMilli = now,
            isStat = row.isStat,
            statMultiplier = if (row.isStat) STAT_MULTIPLIER_STORED else 1.0
        )
    }

    suspend fun update(entry: HoursEntry) {
        val existing = dao.getById(entry.id) ?: return
        dao.update(
            existing.copy(
                dateEpochDay = entry.date.toEpochDay(),
                hours = entry.hours,
                location = entry.location.name,
                isStat = entry.isStat,
                statMultiplier = if (entry.isStat) STAT_MULTIPLIER_STORED else 1.0
            )
        )
    }

    suspend fun delete(id: Long) = dao.deleteById(id)

    suspend fun totalHoursOn(date: LocalDate): Double = dao.totalHoursOn(date.toEpochDay())

    suspend fun totalHoursBetween(start: LocalDate, end: LocalDate): Double =
        dao.totalHoursBetween(start.toEpochDay(), end.toEpochDay())

    fun observeChanges(): Flow<Unit> = dao.observeChanges().map { }

    fun observeRange(start: LocalDate, end: LocalDate): Flow<List<HoursEntry>> =
        dao.observeInRange(start.toEpochDay(), end.toEpochDay())
            .map { rows -> rows.mapNotNull { it.toDomain() } }

    private fun HoursEntryEntity.toDomain(): HoursEntry? {
        val loc = WorkLocation.entries.firstOrNull { it.name == location } ?: return null
        return HoursEntry(
            id = id,
            date = LocalDate.ofEpochDay(dateEpochDay),
            hours = hours,
            location = loc,
            isStat = isStat
        )
    }

    private companion object {
        const val STAT_MULTIPLIER_STORED = 1.5
    }
}
