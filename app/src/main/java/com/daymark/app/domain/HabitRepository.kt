package com.daymark.app.domain

import android.content.Context
import com.daymark.app.data.db.DayMarkDao
import com.daymark.app.data.model.CategoryEntity
import com.daymark.app.data.model.DailyCheckInEntity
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
    val dailyCheckInsFlow: Flow<List<DailyCheckInEntity>> = dao.observeDailyCheckIns()

    fun observeHabit(id: Long): Flow<HabitEntity?> = dao.observeHabitById(id)
    fun observeLogsForHabit(habitId: Long): Flow<List<HabitLogEntity>> = dao.observeLogsForHabit(habitId)

    suspend fun getHabitById(id: Long): HabitEntity? = dao.getHabitById(id)
    suspend fun getAllHabitsSync(): List<HabitEntity> = dao.getAllHabitsSync()
    suspend fun getActiveHabitsSync(): List<HabitEntity> = dao.getActiveHabitsSync()
    suspend fun getAllLogsSync(): List<HabitLogEntity> = dao.getAllLogsSync()
    suspend fun getAllCategoriesSync(): List<CategoryEntity> = dao.getAllCategoriesSync()

    suspend fun saveHabit(habit: HabitEntity): Long {
        val withQuitStart = if (habit.habitTypeEnum() == HabitType.QUIT && habit.quitStartEpochMillis == 0L) {
            habit.copy(quitStartEpochMillis = System.currentTimeMillis())
        } else {
            habit
        }
        val toSave = if (withQuitStart.id == 0L) {
            withQuitStart.copy(
                sortOrder = dao.nextHabitSortOrder(),
                updatedAtMillis = System.currentTimeMillis()
            )
        } else {
            withQuitStart.copy(updatedAtMillis = System.currentTimeMillis())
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
        dao.setArchived(habitId, archived, System.currentTimeMillis())
        if (archived) {
            HabitReminderScheduler.cancel(context, habitId)
        } else {
            dao.getHabitById(habitId)?.takeIf { it.reminderEnabled }?.let {
                HabitReminderScheduler.schedule(context, it)
            }
        }
        DayMarkWidgetUpdater.updateAll(context)
    }

    suspend fun deleteHabitPermanently(habitId: Long): String? {
        val deletedUuid = dao.getHabitById(habitId)?.clientUuid?.takeIf { it.isNotBlank() }
        HabitReminderScheduler.cancel(context, habitId)
        dao.deleteLogsForHabit(habitId)
        dao.deleteHabitById(habitId)
        DayMarkWidgetUpdater.updateAll(context)
        return deletedUuid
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
                    note = existing?.note ?: "",
                    isFrozen = false,
                    timerSecondsSpent = existing?.timerSecondsSpent ?: 0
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
                    note = existing?.note ?: "",
                    isFrozen = false,
                    timerSecondsSpent = existing?.timerSecondsSpent ?: 0
                )
            }
            TrackingType.TIMER -> {
                val nowCompleted = !wasCompleted
                val targetSeconds = habit.timerTargetMinutes.coerceAtLeast(1) * 60
                HabitLogEntity(
                    habitId = habit.id,
                    epochDay = epochDay,
                    completedCount = if (nowCompleted) 1 else 0,
                    isCompleted = nowCompleted,
                    completedChecklistJson = existing?.completedChecklistJson ?: "[]",
                    note = existing?.note ?: "",
                    isFrozen = false,
                    timerSecondsSpent = if (nowCompleted) maxOf(existing?.timerSecondsSpent ?: 0, targetSeconds) else 0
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
                    note = existing?.note ?: "",
                    isFrozen = false,
                    timerSecondsSpent = existing?.timerSecondsSpent ?: 0
                )
            }
        }

        dao.upsertLog(updated)
        syncReminderAfterChange(habit, date, updated.isCompleted || updated.isFrozen)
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
            note = existing?.note ?: "",
            isFrozen = false,
            timerSecondsSpent = existing?.timerSecondsSpent ?: 0
        )
        dao.upsertLog(updated)
        syncReminderAfterChange(habit, date, updated.isCompleted || updated.isFrozen)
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
            note = existing?.note ?: "",
            isFrozen = false,
            timerSecondsSpent = existing?.timerSecondsSpent ?: 0
        )
        dao.upsertLog(updated)
        syncReminderAfterChange(habit, date, updated.isCompleted || updated.isFrozen)
        DayMarkWidgetUpdater.updateAll(context)
        return !wasCompleted && updated.isCompleted
    }

    /**
     * Toggles a Streak Freeze shield for [date].
     * Returns true if frozen, false if unfrozen or unavailable.
     */
    suspend fun toggleFreeze(habit: HabitEntity, date: LocalDate): Pair<Boolean, String> {
        val epochDay = date.toEpochDay()
        val existing = dao.getLog(habit.id, epochDay)
        if (existing?.isFrozen == true && !existing.isCompleted) {
            dao.upsertLog(existing.copy(isFrozen = false, updatedAtMillis = System.currentTimeMillis()))
            syncReminderAfterChange(habit, date, fulfilled = false)
            DayMarkWidgetUpdater.updateAll(context)
            return false to "Streak Freeze removed"
        }
        if (existing?.isCompleted == true) {
            return false to "Already completed — no freeze needed"
        }
        val allLogs = dao.getAllLogsSync()
        val avail = HabitStreakEngine.availableFreezes(habit, allLogs)
        if (avail <= 0) {
            return false to "No Streak Freezes left (earn +1 every 7 check-ins)"
        }
        val updated = existing?.copy(
            isFrozen = true,
            isCompleted = false,
            updatedAtMillis = System.currentTimeMillis()
        ) ?: HabitLogEntity(
            habitId = habit.id,
            epochDay = epochDay,
            isCompleted = false,
            isFrozen = true
        )
        dao.upsertLog(updated)
        syncReminderAfterChange(habit, date, fulfilled = true)
        DayMarkWidgetUpdater.updateAll(context)
        return true to "Day frozen — streak protected ❄️"
    }

    /**
     * Toggles a compassionate "Micro-Win" (2-minute fallback credit) that protects streak momentum
     * on tough days without requiring a Streak Freeze.
     */
    suspend fun toggleMicroWin(habit: HabitEntity, date: LocalDate): Pair<Boolean, String> {
        val epochDay = date.toEpochDay()
        val existing = dao.getLog(habit.id, epochDay)
        if (existing?.isMicroWin == true && !existing.isCompleted) {
            dao.upsertLog(existing.copy(isMicroWin = false, updatedAtMillis = System.currentTimeMillis()))
            syncReminderAfterChange(habit, date, fulfilled = false)
            DayMarkWidgetUpdater.updateAll(context)
            return false to "Micro-Win cleared"
        }
        val updated = existing?.copy(
            isMicroWin = true,
            isCompleted = false,
            isFrozen = false,
            updatedAtMillis = System.currentTimeMillis()
        ) ?: HabitLogEntity(
            habitId = habit.id,
            epochDay = epochDay,
            isCompleted = false,
            isFrozen = false,
            isMicroWin = true
        )
        dao.upsertLog(updated)
        syncReminderAfterChange(habit, date, fulfilled = true)
        DayMarkWidgetUpdater.updateAll(context)
        val label = habit.microVersion.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
        return true to "Micro-Win logged$label · Momentum kept ✨"
    }

    suspend fun saveDailyCheckIn(
        date: LocalDate,
        moodScore: Int,
        energyScore: Int,
        frictionTag: String,
        reflection: String
    ) {
        dao.upsertDailyCheckIn(
            DailyCheckInEntity(
                epochDay = date.toEpochDay(),
                moodScore = moodScore.coerceIn(1, 5),
                energyScore = energyScore.coerceIn(1, 5),
                frictionTag = frictionTag.trim(),
                reflection = reflection.trim(),
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    /**
     * Logs a focus timer session for [habit] on [date].
     * Returns true if the habit newly became completed.
     */
    suspend fun logTimerSession(
        habit: HabitEntity,
        date: LocalDate,
        elapsedSeconds: Int,
        markComplete: Boolean = true
    ): Boolean {
        val epochDay = date.toEpochDay()
        val existing = dao.getLog(habit.id, epochDay)
        val wasCompleted = existing?.isCompleted == true
        val totalSeconds = (existing?.timerSecondsSpent ?: 0) + elapsedSeconds.coerceAtLeast(0)
        val targetSeconds = habit.timerTargetMinutes.coerceAtLeast(1) * 60
        val shouldComplete = markComplete ||
            (habit.trackingTypeEnum() == TrackingType.TIMER && totalSeconds >= targetSeconds) ||
            wasCompleted

        val updated = HabitLogEntity(
            habitId = habit.id,
            epochDay = epochDay,
            completedCount = if (shouldComplete && habit.trackingTypeEnum() == TrackingType.COUNT) {
                maxOf(existing?.completedCount ?: 0, habit.targetCount)
            } else if (shouldComplete) {
                maxOf(existing?.completedCount ?: 0, 1)
            } else {
                existing?.completedCount ?: 0
            },
            isCompleted = shouldComplete,
            completedChecklistJson = existing?.completedChecklistJson ?: "[]",
            note = existing?.note ?: "",
            isFrozen = false,
            timerSecondsSpent = totalSeconds,
            updatedAtMillis = System.currentTimeMillis()
        )
        dao.upsertLog(updated)
        syncReminderAfterChange(habit, date, updated.isCompleted || updated.isFrozen)
        DayMarkWidgetUpdater.updateAll(context)
        return !wasCompleted && updated.isCompleted
    }

    /**
     * Resets the live clean-time counter on a Quit habit and optionally logs a trigger reflection note.
     */
    suspend fun resetQuitHabit(
        habit: HabitEntity,
        triggerNote: String,
        today: LocalDate = LocalDate.now()
    ) {
        dao.updateHabit(habit.copy(quitStartEpochMillis = System.currentTimeMillis()))
        val epochDay = today.toEpochDay()
        val existing = dao.getLog(habit.id, epochDay)
        val encodedNote = if (triggerNote.isNotBlank()) {
            HabitStreakEngine.encodeNoteTitleAndBody("Relapse Reflection", triggerNote.trim())
        } else {
            existing?.note ?: ""
        }
        val updated = HabitLogEntity(
            habitId = habit.id,
            epochDay = epochDay,
            completedCount = 0,
            isCompleted = false,
            completedChecklistJson = existing?.completedChecklistJson ?: "[]",
            note = encodedNote,
            isFrozen = false,
            timerSecondsSpent = existing?.timerSecondsSpent ?: 0,
            updatedAtMillis = System.currentTimeMillis()
        )
        dao.upsertLog(updated)
        syncReminderAfterChange(habit, today, fulfilled = false)
        DayMarkWidgetUpdater.updateAll(context)
    }

    private fun syncReminderAfterChange(habit: HabitEntity, date: LocalDate, fulfilled: Boolean) {
        if (date != LocalDate.now()) return
        if (fulfilled) {
            HabitReminderScheduler.onHabitCompletedOrFrozenToday(context, habit)
        } else if (habit.reminderEnabled && !habit.isArchived) {
            HabitReminderScheduler.schedule(context, habit)
        }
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
        val withMeta = category.copy(
            clientUuid = category.clientUuid.ifBlank { java.util.UUID.randomUUID().toString() },
            updatedAtMillis = System.currentTimeMillis()
        )
        return dao.upsertCategory(withMeta)
    }

    suspend fun deleteCategory(category: CategoryEntity): String? {
        val deletedUuid = category.clientUuid.takeIf { it.isNotBlank() }
        dao.clearCategoryFromHabits(category.id, System.currentTimeMillis())
        dao.deleteCategory(category)
        return deletedUuid
    }

    suspend fun restoreAllData(
        categories: List<CategoryEntity>,
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>
    ) {
        dao.replaceAllData(categories, habits, logs)
        HabitReminderScheduler.rescheduleAll(context)
        DayMarkWidgetUpdater.updateAll(context)
    }
}
