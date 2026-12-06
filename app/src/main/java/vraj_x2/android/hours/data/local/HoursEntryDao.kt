package vraj_x2.android.hours.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HoursEntryDao {

    @Insert
    suspend fun insert(entry: HoursEntryEntity): Long

    @Insert
    suspend fun insertAll(entries: List<HoursEntryEntity>)

    @Query("SELECT * FROM hours_entries ORDER BY dateEpochDay")
    suspend fun getAll(): List<HoursEntryEntity>

    @Update
    suspend fun update(entry: HoursEntryEntity)

    @Query("DELETE FROM hours_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM hours_entries WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): HoursEntryEntity?

    @Query(
        """
        SELECT * FROM hours_entries
        WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay
        ORDER BY dateEpochDay DESC, loggedAtEpochMilli DESC
        """
    )
    fun observeInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<HoursEntryEntity>>

    @Query("SELECT COALESCE(SUM(hours), 0) FROM hours_entries WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay")
    suspend fun totalHoursBetween(startEpochDay: Long, endEpochDay: Long): Double

    /** Re-emits after every write to the table; used to keep the widget current. */
    @Query("SELECT COUNT(*) FROM hours_entries")
    fun observeChanges(): Flow<Int>

    @Query("SELECT COALESCE(SUM(hours), 0) FROM hours_entries WHERE dateEpochDay = :epochDay")
    suspend fun totalHoursOn(epochDay: Long): Double
}
