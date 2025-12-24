package vraj_x2.android.hours.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import vraj_x2.android.hours.data.model.HoursEntry
import vraj_x2.android.hours.data.model.WorkLocation
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date

class HoursRepository(
    private val firestore: FirebaseFirestore,
    private val zoneId: ZoneId = ZoneId.systemDefault()
    // Inject a different ZoneId for testing if needed.
) {
    private val collection = firestore.collection(COLLECTION_HOURS_ENTRIES)

    suspend fun addHoursEntry(
        date: LocalDate,
        hours: Double,
        location: WorkLocation,
        loggedAt: Instant
    ): String {
        val documentRef = collection.add(
            mapOf(
                FIELD_DATE to date.toStartOfDayTimestamp(),
                FIELD_HOURS to hours,
                FIELD_LOCATION to location.name,
                FIELD_CREATED_AT to Timestamp.now(),
                FIELD_LOGGED_AT to Timestamp(Date.from(loggedAt))
            )
        ).await()
        return documentRef.id
    }

    suspend fun updateHoursEntry(
        id: String,
        date: LocalDate,
        hours: Double,
        location: WorkLocation,
        loggedAt: Instant
    ) {
        collection.document(id).update(
            mapOf(
                FIELD_DATE to date.toStartOfDayTimestamp(),
                FIELD_HOURS to hours,
                FIELD_LOCATION to location.name,
                FIELD_LOGGED_AT to Timestamp(Date.from(loggedAt))
            )
        ).await()
    }

    suspend fun deleteEntry(id: String) {
        collection.document(id).delete().await()
    }

    suspend fun getEntriesInRange(
        startDate: LocalDate,
        endDate: LocalDate
    ): List<HoursEntry> {
        val startInclusive = startDate.toStartOfDayTimestamp()
        val endExclusive = endDate.plusDays(1).toStartOfDayTimestamp()

        return collection
            .whereGreaterThanOrEqualTo(FIELD_DATE, startInclusive)
            .whereLessThan(FIELD_DATE, endExclusive)
            .get()
            .await()
            .documents
            .mapNotNull { it.toHoursEntry() }
    }

    fun firestoreTimestampToLocalDate(timestamp: Timestamp): LocalDate {
        return timestamp.toDate().toInstant().atZone(zoneId).toLocalDate()
    }

    private fun LocalDate.toStartOfDayTimestamp(): Timestamp {
        val instant = atStartOfDay(zoneId).toInstant()
        return Timestamp(Date.from(instant))
    }

    private fun DocumentSnapshot.toHoursEntry(): HoursEntry? {
        val dateTimestamp = getTimestamp(FIELD_DATE) ?: return null
        val createdTimestamp = getTimestamp(FIELD_CREATED_AT) ?: return null
        val loggedTimestamp = getTimestamp(FIELD_LOGGED_AT) ?: createdTimestamp
        val hoursValue = getDouble(FIELD_HOURS) ?: return null
        val locationValue = getString(FIELD_LOCATION) ?: return null
        val location = runCatching { WorkLocation.valueOf(locationValue) }.getOrElse { return null }

        return HoursEntry(
            id = id,
            date = firestoreTimestampToLocalDate(dateTimestamp),
            hours = hoursValue,
            location = location,
            createdAt = createdTimestamp.toDate().toInstant(),
            loggedAt = loggedTimestamp.toDate().toInstant()
        )
    }

    private companion object {
        const val COLLECTION_HOURS_ENTRIES = "hours_entries"
        const val FIELD_DATE = "date"
        const val FIELD_HOURS = "hours"
        const val FIELD_LOCATION = "location"
        const val FIELD_CREATED_AT = "createdAt"
        const val FIELD_LOGGED_AT = "loggedAt"
    }
}
