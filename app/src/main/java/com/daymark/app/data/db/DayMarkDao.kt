package com.daymark.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.daymark.app.data.model.CategoryEntity
import com.daymark.app.data.model.DailyCheckInEntity
import com.daymark.app.data.model.HabitEntity
import com.daymark.app.data.model.HabitLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DayMarkDao {

    // Habits
    @Query("SELECT * FROM habits WHERE isArchived = 0 ORDER BY sortOrder ASC, id ASC")
    fun observeActiveHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE isArchived = 1 ORDER BY sortOrder ASC, id DESC")
    fun observeArchivedHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits ORDER BY sortOrder ASC, id ASC")
    fun observeAllHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllHabitsSync(): List<HabitEntity>

    @Query("SELECT * FROM habits WHERE isArchived = 0 ORDER BY sortOrder ASC, id ASC")
    suspend fun getActiveHabitsSync(): List<HabitEntity>

    @Query("SELECT * FROM habits WHERE id = :id")
    suspend fun getHabitById(id: Long): HabitEntity?

    @Query("SELECT * FROM habits WHERE clientUuid = :clientUuid LIMIT 1")
    suspend fun getHabitByClientUuid(clientUuid: String): HabitEntity?

    @Query("SELECT * FROM habits WHERE id = :id")
    fun observeHabitById(id: Long): Flow<HabitEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabit(habit: HabitEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabits(habits: List<HabitEntity>)

    @Update
    suspend fun updateHabit(habit: HabitEntity)

    @Query("UPDATE habits SET isArchived = :archived, updatedAtMillis = :updatedAtMillis WHERE id = :habitId")
    suspend fun setArchived(habitId: Long, archived: Boolean, updatedAtMillis: Long = System.currentTimeMillis())

    @Query("UPDATE habits SET sortOrder = :sortOrder WHERE id = :habitId")
    suspend fun updateSortOrder(habitId: Long, sortOrder: Int)

    @Query("DELETE FROM habits WHERE id = :habitId")
    suspend fun deleteHabitById(habitId: Long)

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM habits")
    suspend fun nextHabitSortOrder(): Int

    // Logs
    @Query("SELECT * FROM habit_logs ORDER BY epochDay DESC")
    fun observeAllLogs(): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs ORDER BY epochDay DESC")
    suspend fun getAllLogsSync(): List<HabitLogEntity>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId ORDER BY epochDay DESC")
    fun observeLogsForHabit(habitId: Long): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND epochDay = :epochDay")
    suspend fun getLog(habitId: Long, epochDay: Long): HabitLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(log: HabitLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLogs(logs: List<HabitLogEntity>)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND epochDay = :epochDay")
    suspend fun deleteLog(habitId: Long, epochDay: Long)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId")
    suspend fun deleteLogsForHabit(habitId: Long)

    // Categories
    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, id ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    // Daily Mood / Energy Check-Ins
    @Query("SELECT * FROM daily_checkins ORDER BY epochDay DESC")
    fun observeDailyCheckIns(): Flow<List<DailyCheckInEntity>>

    @Query("SELECT * FROM daily_checkins WHERE epochDay = :epochDay LIMIT 1")
    suspend fun getDailyCheckIn(epochDay: Long): DailyCheckInEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyCheckIn(checkIn: DailyCheckInEntity)

    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllCategoriesSync(): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE id = :id LIMIT 1")
    suspend fun getCategoryById(id: Long): CategoryEntity?

    @Query("SELECT * FROM categories WHERE clientUuid = :clientUuid LIMIT 1")
    suspend fun getCategoryByClientUuid(clientUuid: String): CategoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategory(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategories(categories: List<CategoryEntity>)

    @Delete
    suspend fun deleteCategory(category: CategoryEntity)

    @Query("UPDATE habits SET categoryId = NULL, updatedAtMillis = :updatedAtMillis WHERE categoryId = :categoryId")
    suspend fun clearCategoryFromHabits(categoryId: Long, updatedAtMillis: Long = System.currentTimeMillis())

    // Full restore transaction
    @Query("DELETE FROM habit_logs")
    suspend fun deleteAllLogs()

    @Query("DELETE FROM habits")
    suspend fun deleteAllHabits()

    @Query("DELETE FROM categories")
    suspend fun deleteAllCategories()

    @Transaction
    suspend fun replaceAllData(
        categories: List<CategoryEntity>,
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>
    ) {
        deleteAllLogs()
        deleteAllHabits()
        deleteAllCategories()
        if (categories.isNotEmpty()) upsertCategories(categories)
        if (habits.isNotEmpty()) upsertHabits(habits)
        if (logs.isNotEmpty()) upsertLogs(logs)
    }
}
