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
    version = 4,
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

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN clientUuid TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE habits ADD COLUMN updatedAtMillis INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE habits SET clientUuid = 'local-' || id || '-' || createdDateEpochDay WHERE clientUuid = ''")
                val now = System.currentTimeMillis()
                db.execSQL("UPDATE habits SET updatedAtMillis = $now WHERE updatedAtMillis = 0")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE categories ADD COLUMN clientUuid TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE categories ADD COLUMN updatedAtMillis INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE categories SET clientUuid = 'cat-local-' || id WHERE clientUuid = ''")
                val now = System.currentTimeMillis()
                db.execSQL("UPDATE categories SET updatedAtMillis = $now WHERE updatedAtMillis = 0")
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
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigrationOnDowngrade()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
