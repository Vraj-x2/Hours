package vraj_x2.android.hours.data.model

import java.time.LocalDate

data class HoursEntry(
    val id: Long,
    val date: LocalDate,
    val hours: Double,
    val location: WorkLocation,
    /** Hours worked on a statutory holiday, paid at [vraj_x2.android.hours.domain.STAT_MULTIPLIER]. */
    val isStat: Boolean
)
