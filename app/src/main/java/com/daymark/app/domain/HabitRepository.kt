package com.daymark.app.domain

import android.content.Context
import com.daymark.app.data.db.DayMarkDao
import com.daymark.app.data.model.CategoryEntity
import com.daymark.app.data.model.FrequencyType
import com.daymark.app.data.model.HabitEntity
import com.daymark.app.data.model.HabitLogEntity
import com.daymark.app.data.model.HabitType
import com.daymark.app.data.model.TrackingType
import com.daymark.app.data.prefs.UserPreferences
import com.daymark.app.reminders.HabitReminderScheduler
import com.daymark.app.widget.DayMarkWidgetUpdater
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class HabitRepository(
    private val context: Context,
    private val dao: DayMarkDao,
    private val prefs: UserPreferences
) {
    val activeHabitsFlow: Flow<List<HabitEntity>> = dao.observeActiveHabits()
    val archivedHabitsFlow: Flow<List<HabitEntity>> = dao.observeArchivedHabits()
    val allHabitsFlow: Flow<List<HabitEntity>> = dao.observeAllHabits()
    val allLogsFlow: Flow<List<HabitLogEntity>> = dao.observeAllLogs()
    val categoriesFlow: Flow<List<CategoryEntity>> = dao.observeCategories()

    fun observeHabit(id: Long): Flow<HabitEntity?> = dao.observeHabitById(id)
    fun observeLogsForHabit(habitId: Long): Flow<List<HabitLogEntity>> = dao.observeLogsForHabit(habitId)

    suspend fun getHabitById(id: Long): HabitEntity? = dao.getHabitById(id)
    suspend fun getAllHabitsSync(): List<HabitEntity> = dao.getAllHabitsSync()
    suspend fun getActiveHabitsSync(): List<HabitEntity> = dao.getActiveHabitsSync()
    suspend fun getAllLogsSync(): List<HabitLogEntity> = dao.getAllLogsSync()
    suspend fun getAllCategoriesSync(): List<CategoryEntity> = dao.getAllCategoriesSync()

    suspend fun saveHabit(habit: HabitEntity): Long {
        val toSave = if (habit.id == 0L) {
            habit.copy(sortOrder = dao.nextHabitSortOrder())
        } else {
            habit
        }
        val id = dao.upsertHabit(toSave)
        val saved = toSave.copy(id = if (toSave.id == 0L) id else toSave.id)
        if (saved.reminderEnabled && !saved.isArchived) {
            HabitReminderScheduler.schedule(context, saved)
        } else {
            HabitReminderScheduler.cancel(context, saved.id)
        }
        DayMarkWidgetUpdater.updateAll(context)
        return saved.id
    }

    suspend fun archiveHabit(habitId: Long, archived: Boolean) {
        dao.setArchived(habitId, archived)
        if (archived) {
            HabitReminderScheduler.cancel(context, habitId)
        } else {
            dao.getHabitById(habitId)?.takeIf { it.reminderEnabled }?.let {
                HabitReminderScheduler.schedule(context, it)
            }
        }
        DayMarkWidgetUpdater.updateAll(context)
    }

    suspend fun deleteHabitPermanently(habitId: Long) {
        HabitReminderScheduler.cancel(context, habitId)
        dao.deleteLogsForHabit(habitId)
        dao.deleteHabitById(habitId)
        DayMarkWidgetUpdater.updateAll(context)
    }

    suspend fun reorderHabits(orderedIds: List<Long>) {
        orderedIds.forEachIndexed { idx, habitId ->
            dao.updateSortOrder(habitId, idx)
        }
        DayMarkWidgetUpdater.updateAll(context)
    }

    /**
     * Toggles or advances a habit on a given date.
     * Returns true if the habit transitioned into a completed state (for confetti/sound).
     */
    suspend fun toggleOrIncrementHabit(
        habit: HabitEntity,
        date: LocalDate = LocalDate.now()
    ): Boolean {
        val epochDay = date.toEpochDay()
        val existing = dao.getLog(habit.id, epochDay)
        val wasCompleted = existing?.isCompleted == true

        val updated = when (habit.trackingTypeEnum()) {
            TrackingType.TICK -> {
                val nowCompleted = !wasCompleted
                HabitLogEntity(
                    habitId = habit.id,
                    epochDay = epochDay,
                    completedCount = if (nowCompleted) 1 else 0,
                    isCompleted = nowCompleted,
                    completedChecklistJson = existing?.completedChecklistJson ?: "[]",
                    note = existing?.note ?: ""
                )
            }
            TrackingType.COUNT -> {
                val target = habit.targetCount.coerceAtLeast(1)
                val current = existing?.completedCount ?: 0
                val next = if (current >= target) 0 else current + 1
                HabitLogEntity(
                    habitId = habit.id,
                    epochDay = epochDay,
                    completedCount = next,
                    isCompleted = next >= target,
                    completedChecklistJson = existing?.completedChecklistJson ?: "[]",
                    note = existing?.note ?: ""
                )
            }
            TrackingType.CHECKLIST -> {
                val items = habit.checklistItems()
                val nowCompleted = !wasCompleted
                val indices = if (nowCompleted) items.indices.toSet() else emptySet()
                HabitLogEntity(
                    habitId = habit.id,
                    epochDay = epochDay,
                    completedCount = indices.size,
                    isCompleted = nowCompleted,
                    completedChecklistJson = HabitLogEntity.encodeCompletedIndices(indices),
                    note = existing?.note ?: ""
                )
            }
        }

        dao.upsertLog(updated)
        DayMarkWidgetUpdater.updateAll(context)
        return !wasCompleted && updated.isCompleted
    }

    suspend fun setHabitCount(habit: HabitEntity, date: LocalDate, count: Int): Boolean {
        val epochDay = date.toEpochDay()
        val existing = dao.getLog(habit.id, epochDay)
        val wasCompleted = existing?.isCompleted == true
        val clamped = count.coerceAtLeast(0)
        val target = habit.targetCount.coerceAtLeast(1)
        val updated = HabitLogEntity(
            habitId = habit.id,
            epochDay = epochDay,
            completedCount = clamped,
            isCompleted = clamped >= target,
            completedChecklistJson = existing?.completedChecklistJson ?: "[]",
            note = existing?.note ?: ""
        )
        dao.upsertLog(updated)
        DayMarkWidgetUpdater.updateAll(context)
        return !wasCompleted && updated.isCompleted
    }

    suspend fun toggleChecklistItem(habit: HabitEntity, date: LocalDate, itemIndex: Int): Boolean {
        val epochDay = date.toEpochDay()
        val existing = dao.getLog(habit.id, epochDay)
        val wasCompleted = existing?.isCompleted == true
        val items = habit.checklistItems()
        val current = existing?.completedChecklistIndices()?.toMutableSet() ?: mutableSetOf()
        if (itemIndex in current) current.remove(itemIndex) else current.add(itemIndex)
        val isComplete = items.isNotEmpty() && current.size >= items.size
        val updated = HabitLogEntity(
            habitId = habit.id,
            epochDay = epochDay,
            completedCount = current.size,
            isCompleted = isComplete,
            completedChecklistJson = HabitLogEntity.encodeCompletedIndices(current),
            note = existing?.note ?: ""
        )
        dao.upsertLog(updated)
        DayMarkWidgetUpdater.updateAll(context)
        return !wasCompleted && updated.isCompleted
    }

    suspend fun saveNote(habitId: Long, date: LocalDate, note: String) {
        val epochDay = date.toEpochDay()
        val existing = dao.getLog(habitId, epochDay)
        val updated = existing?.copy(note = note.trim(), updatedAtMillis = System.currentTimeMillis())
            ?: HabitLogEntity(
                habitId = habitId,
                epochDay = epochDay,
                completedCount = 0,
                isCompleted = false,
                note = note.trim()
            )
        dao.upsertLog(updated)
    }

    suspend fun saveCategory(category: CategoryEntity): Long {
        return dao.upsertCategory(category)
    }

    suspend fun deleteCategory(category: CategoryEntity) {
        dao.clearCategoryFromHabits(category.id)
        dao.deleteCategory(category)
    }

    suspend fun restoreAllData(
        categories: List<CategoryEntity>,
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>
    ) {
        dao.replaceAllData(categories, habits, logs)
        habits.filter { !it.isArchived && it.reminderEnabled }.forEach {
            HabitReminderScheduler.schedule(context, it)
        }
        DayMarkWidgetUpdater.updateAll(context)
    }

    /**
     * Seeds 3 crisp, realistic starter habits on first launch so the dashboard, heatmaps,
     * timeline, analytics, and widgets feel immediately alive and rewarding (user can edit/delete freely).
     */
    suspend fun seedStarterHabitsIfFirstLaunch() {
        val settings = prefs.currentSettings()
        if (settings.seededInitialData) return
        if (dao.getAllHabitsSync().isNotEmpty()) {
            prefs.markInitialDataSeeded()
            return
        }

        val today = LocalDate.now()
        val healthCatId = dao.upsertCategory(
            CategoryEntity(name = "Health", colorHex = 0xFFEF5350L, iconKey = "dumbbell", sortOrder = 0)
        )
        val routineCatId = dao.upsertCategory(
            CategoryEntity(name = "Daily Routine", colorHex = 0xFFFFD600L, iconKey = "sun", sortOrder = 1)
        )

        val h1Id = dao.upsertHabit(
            HabitEntity(
                title = "Morning Hydration",
                description = "Drink a full glass of water right after waking up",
                colorHex = 0xFFFFD600L,
                iconKey = "water",
                type = HabitType.BUILD.name,
                frequencyType = FrequencyType.EVERYDAY.name,
                trackingType = TrackingType.TICK.name,
                categoryId = routineCatId,
                showStreaksOnTimeline = true,
                sortOrder = 0,
                createdDateEpochDay = today.minusDays(14).toEpochDay()
            )
        )

        val h2Id = dao.upsertHabit(
            HabitEntity(
                title = "Workout & Push-ups",
                description = "30 minutes of strength or cardio",
                colorHex = 0xFFE53935L,
                iconKey = "dumbbell",
                type = HabitType.BUILD.name,
                frequencyType = FrequencyType.EVERYDAY.name,
                trackingType = TrackingType.TICK.name,
                categoryId = healthCatId,
                showStreaksOnTimeline = true,
                sortOrder = 1,
                createdDateEpochDay = today.minusDays(12).toEpochDay()
            )
        )

        val h3Id = dao.upsertHabit(
            HabitEntity(
                title = "Deep Focus Reading",
                description = "Read 20 pages without distractions",
                colorHex = 0xFF29B6F6L,
                iconKey = "book",
                type = HabitType.BUILD.name,
                frequencyType = FrequencyType.EVERYDAY.name,
                trackingType = TrackingType.COUNT.name,
                targetCount = 20,
                countUnit = "pages",
                categoryId = routineCatId,
                showStreaksOnTimeline = true,
                sortOrder = 2,
                createdDateEpochDay = today.minusDays(10).toEpochDay()
            )
        )

        val seedLogs = mutableListOf<HabitLogEntity>()
        // Morning Hydration: 4-day past streak + 3-day ongoing streak including today
        listOf(13, 12, 11, 10, 6, 5, 2, 1, 0).forEach { offset ->
            seedLogs += HabitLogEntity(
                habitId = h1Id,
                epochDay = today.minusDays(offset.toLong()).toEpochDay(),
                completedCount = 1,
                isCompleted = true
            )
        }
        // Workout: several completed days + today
        listOf(11, 9, 8, 7, 4, 2, 1, 0).forEach { offset ->
            seedLogs += HabitLogEntity(
                habitId = h2Id,
                epochDay = today.minusDays(offset.toLong()).toEpochDay(),
                completedCount = 1,
                isCompleted = true
            )
        }
        // Reading: partial today (10/20) and some completed prior days
        listOf(9, 8, 5, 4, 3, 1).forEach { offset ->
            seedLogs += HabitLogEntity(
                habitId = h3Id,
                epochDay = today.minusDays(offset.toLong()).toEpochDay(),
                completedCount = 20,
                isCompleted = true
            )
        }
        seedLogs += HabitLogEntity(
            habitId = h3Id,
            epochDay = today.toEpochDay(),
            completedCount = 10,
            isCompleted = false
        )

        dao.upsertLogs(seedLogs)
        prefs.markInitialDataSeeded()
        DayMarkWidgetUpdater.updateAll(context)
    }
}
