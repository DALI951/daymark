package com.daymark.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.daymark.app.data.model.CategoryEntity
import com.daymark.app.data.model.HabitEntity
import com.daymark.app.data.model.HabitLogEntity

@Database(
    entities = [HabitEntity::class, HabitLogEntity::class, CategoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class DayMarkDatabase : RoomDatabase() {
    abstract fun dao(): DayMarkDao

    companion object {
        @Volatile
        private var INSTANCE: DayMarkDatabase? = null

        fun getInstance(context: Context): DayMarkDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DayMarkDatabase::class.java,
                    "daymark_database.db"
                ).fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
