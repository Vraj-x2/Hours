package vraj_x2.android.hours.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "hours_entries")
data class HoursEntryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val dateEpochDay: Long,      // LocalDate.toEpochDay()
    val hours: Double,
    val location: String,        // WorkLocation.name
    val createdAtEpochMilli: Long,
    val loggedAtEpochMilli: Long,
    val hourlyRate: Double = 17.60,
    val isStat: Boolean = false,
    val statMultiplier: Double = 1.0
)
