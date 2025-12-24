package vraj_x2.android.hours.data.model

import java.time.Instant
import java.time.LocalDate

data class HoursEntry(
    val id: String,
    val date: LocalDate,
    val hours: Double,
    val location: WorkLocation,
    val createdAt: Instant,
    val loggedAt: Instant,
    val hourlyRate: Double = 17.60,
    val isStat: Boolean = false,
    val statMultiplier: Double = 1.0
)
