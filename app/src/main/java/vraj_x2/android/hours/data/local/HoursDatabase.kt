package vraj_x2.android.hours.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [HoursEntryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class HoursDatabase : RoomDatabase() {

    abstract fun hoursEntryDao(): HoursEntryDao

    companion object {
        @Volatile
        private var INSTANCE: HoursDatabase? = null

        fun getInstance(context: Context): HoursDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HoursDatabase::class.java,
                    "hours_database"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
