package vraj_x2.android.hours.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

@Dao
interface HoursEntryDao {

    @Insert
    suspend fun insert(entry: HoursEntryEntity): Long

    @Update
    suspend fun update(entry: HoursEntryEntity)

    @Query("DELETE FROM hours_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query(
        """
        SELECT * FROM hours_entries
        WHERE dateEpochDay >= :startEpochDay AND dateEpochDay <= :endEpochDay
        ORDER BY dateEpochDay DESC
        """
    )
    suspend fun getEntriesInRange(startEpochDay: Long, endEpochDay: Long): List<HoursEntryEntity>

    @Query("SELECT * FROM hours_entries WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): HoursEntryEntity?
}
