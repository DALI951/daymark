package com.daymark.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.daymark.app.data.model.CategoryEntity
import com.daymark.app.data.model.HabitEntity
import com.daymark.app.data.model.HabitLogEntity

@Database(
    entities = [HabitEntity::class, HabitLogEntity::class, CategoryEntity::class],
    version = 2,
    exportSchema = false
)
abstract class DayMarkDatabase : RoomDatabase() {
    abstract fun dao(): DayMarkDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN timeOfDay TEXT NOT NULL DEFAULT 'ANYTIME'")
                db.execSQL("ALTER TABLE habits ADD COLUMN cueTrigger TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE habits ADD COLUMN timerTargetMinutes INTEGER NOT NULL DEFAULT 15")
                db.execSQL("ALTER TABLE habits ADD COLUMN quitStartEpochMillis INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE habit_logs ADD COLUMN isFrozen INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE habit_logs ADD COLUMN timerSecondsSpent INTEGER NOT NULL DEFAULT 0")
            }
        }

        @Volatile
        private var INSTANCE: DayMarkDatabase? = null

        fun getInstance(context: Context): DayMarkDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DayMarkDatabase::class.java,
                    "daymark_database.db"
                ).addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigrationOnDowngrade()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
