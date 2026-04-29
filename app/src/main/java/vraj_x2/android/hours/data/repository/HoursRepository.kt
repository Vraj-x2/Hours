package vraj_x2.android.hours.data.repository

import vraj_x2.android.hours.data.local.HoursEntryDao
import vraj_x2.android.hours.data.local.HoursEntryEntity
import vraj_x2.android.hours.data.model.HoursEntry
import vraj_x2.android.hours.data.model.WorkLocation
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class HoursRepository(
    private val dao: HoursEntryDao,
    private val zoneId: ZoneId = ZoneId.systemDefault()
) {

    suspend fun addHoursEntry(
        date: LocalDate,
        hours: Double,
        location: WorkLocation,
        loggedAt: Instant
    ): String {
        val entity = HoursEntryEntity(
            dateEpochDay = date.toEpochDay(),
            hours = hours,
            location = location.name,
            createdAtEpochMilli = Instant.now().toEpochMilli(),
            loggedAtEpochMilli = loggedAt.toEpochMilli()
        )
        val id = dao.insert(entity)
        return id.toString()
    }

    suspend fun updateHoursEntry(
        id: String,
        date: LocalDate,
        hours: Double,
        location: WorkLocation,
        loggedAt: Instant
    ) {
        val existing = dao.getById(id.toLong()) ?: return
        val updated = existing.copy(
            dateEpochDay = date.toEpochDay(),
            hours = hours,
            location = location.name,
            loggedAtEpochMilli = loggedAt.toEpochMilli()
        )
        dao.update(updated)
    }

    suspend fun deleteEntry(id: String) {
        dao.deleteById(id.toLong())
    }

    suspend fun getEntriesInRange(
        startDate: LocalDate,
        endDate: LocalDate
    ): List<HoursEntry> {
        val entities = dao.getEntriesInRange(
            startEpochDay = startDate.toEpochDay(),
            endEpochDay = endDate.toEpochDay()
        )
        return entities.mapNotNull { it.toHoursEntry() }
    }

    private fun HoursEntryEntity.toHoursEntry(): HoursEntry? {
        val loc = runCatching { WorkLocation.valueOf(location) }.getOrElse { return null }
        return HoursEntry(
            id = id.toString(),
            date = LocalDate.ofEpochDay(dateEpochDay),
            hours = hours,
            location = loc,
            createdAt = Instant.ofEpochMilli(createdAtEpochMilli),
            loggedAt = Instant.ofEpochMilli(loggedAtEpochMilli),
            hourlyRate = hourlyRate,
            isStat = isStat,
            statMultiplier = statMultiplier
        )
    }
}
