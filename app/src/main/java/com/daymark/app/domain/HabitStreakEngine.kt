package com.daymark.app.domain

import com.daymark.app.data.model.FrequencyType
import com.daymark.app.data.model.HabitEntity
import com.daymark.app.data.model.HabitLogEntity
import com.daymark.app.data.model.PeriodUnit
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class TimelineEventKind {
    STREAK_UNLOCKED,
    ONGOING_STREAK,
    STREAK_ENDED,
    TASK_STARTED
}

data class TimelineEvent(
    val id: String,
    val habitId: Long,
    val habitTitle: String,
    val habitColorHex: Long,
    val habitIconKey: String,
    val kind: TimelineEventKind,
    val streakDays: Int,
    val date: LocalDate,
    val message: String
)

data class HabitStats(
    val currentStreak: Int,
    val bestStreak: Int,
    val totalCompleted: Int,
    val completionRatePercent: Int,
    val completedToday: Boolean,
    val scheduledToday: Boolean
)

object HabitStreakEngine {

    private val milestones = listOf(1, 3, 7, 14, 21, 30, 50, 60, 90, 100, 180, 365)

    fun isScheduledOn(habit: HabitEntity, date: LocalDate): Boolean {
        return when (habit.frequencyTypeEnum()) {
            FrequencyType.EVERYDAY -> true
            FrequencyType.SPECIFIC_DAYS_OF_WEEK -> {
                val days = habit.selectedDays()
                if (days.isEmpty()) true else date.dayOfWeek.value in days
            }
            FrequencyType.SPECIFIC_DAYS_OF_MONTH -> {
                val days = habit.selectedDays()
                if (days.isEmpty()) true else date.dayOfMonth in days
            }
            FrequencyType.SOME_DAYS_PER_PERIOD -> true
        }
    }

    fun computeStats(
        habit: HabitEntity,
        logs: List<HabitLogEntity>,
        today: LocalDate = LocalDate.now()
    ): HabitStats {
        val completedDays = logs.asSequence()
            .filter { it.habitId == habit.id && it.isCompleted }
            .map { LocalDate.ofEpochDay(it.epochDay) }
            .filter { !it.isAfter(today) }
            .toSet()

        val completedToday = today in completedDays
        val scheduledToday = isScheduledOn(habit, today)
        val currentStreak = computeCurrentStreak(habit, completedDays, today)
        val bestStreak = computeBestStreak(habit, completedDays, today)
        val rate = computeCompletionRate(habit, completedDays, today)

        return HabitStats(
            currentStreak = currentStreak,
            bestStreak = maxOf(bestStreak, currentStreak),
            totalCompleted = completedDays.size,
            completionRatePercent = rate,
            completedToday = completedToday,
            scheduledToday = scheduledToday
        )
    }

    fun computeCurrentStreak(
        habit: HabitEntity,
        completedDays: Set<LocalDate>,
        today: LocalDate = LocalDate.now()
    ): Int {
        if (completedDays.isEmpty()) return 0

        if (habit.frequencyTypeEnum() == FrequencyType.SOME_DAYS_PER_PERIOD) {
            return computePeriodicCurrentStreak(habit, completedDays, today)
        }

        var cursor = today
        // If today is scheduled and not yet completed, allow streak to continue from previous scheduled day
        if (cursor !in completedDays) {
            cursor = cursor.minusDays(1)
        }

        var streak = 0
        val startLimit = LocalDate.ofEpochDay(minOf(habit.createdDateEpochDay, completedDays.min().toEpochDay())).minusDays(1)
        var safety = 0
        while (!cursor.isBefore(startLimit) && safety < 2000) {
            safety++
            if (isScheduledOn(habit, cursor)) {
                if (cursor in completedDays) {
                    streak++
                } else {
                    break
                }
            } else if (cursor in completedDays) {
                streak++
            }
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    private fun computePeriodicCurrentStreak(
        habit: HabitEntity,
        completedDays: Set<LocalDate>,
        today: LocalDate
    ): Int {
        // Count consecutive completed days backwards or active period count
        var cursor = if (today in completedDays) today else today.minusDays(1)
        var streak = 0
        while (cursor in completedDays) {
            streak++
            cursor = cursor.minusDays(1)
        }
        if (streak > 0) return streak
        // Fallback: if they already hit their target in the current period, show count in current period
        val periodStart = when (habit.periodUnitEnum()) {
            PeriodUnit.WEEK -> today.minusDays((today.dayOfWeek.value - 1).toLong())
            PeriodUnit.MONTH -> today.withDayOfMonth(1)
        }
        val countInPeriod = completedDays.count { !it.isBefore(periodStart) && !it.isAfter(today) }
        return if (countInPeriod >= habit.targetDaysPerPeriod) countInPeriod else 0
    }

    fun computeBestStreak(
        habit: HabitEntity,
        completedDays: Set<LocalDate>,
        today: LocalDate = LocalDate.now()
    ): Int {
        if (completedDays.isEmpty()) return 0
        val earliest = completedDays.min()
        var best = 0
        var run = 0
        var cursor = earliest
        var safety = 0
        while (!cursor.isAfter(today) && safety < 3650) {
            safety++
            if (cursor in completedDays) {
                run++
                if (run > best) best = run
            } else if (isScheduledOn(habit, cursor)) {
                run = 0
            }
            cursor = cursor.plusDays(1)
        }
        return best
    }

    fun computeCompletionRate(
        habit: HabitEntity,
        completedDays: Set<LocalDate>,
        today: LocalDate = LocalDate.now()
    ): Int {
        val created = LocalDate.ofEpochDay(habit.createdDateEpochDay)
        val start = if (completedDays.isNotEmpty()) minOf(created, completedDays.min()) else created
        if (start.isAfter(today)) return 0

        if (habit.frequencyTypeEnum() == FrequencyType.SOME_DAYS_PER_PERIOD) {
            val totalDays = (today.toEpochDay() - start.toEpochDay() + 1).coerceAtLeast(1)
            val expected = when (habit.periodUnitEnum()) {
                PeriodUnit.WEEK -> ((totalDays / 7.0) * habit.targetDaysPerPeriod).coerceAtLeast(1.0)
                PeriodUnit.MONTH -> ((totalDays / 30.0) * habit.targetDaysPerPeriod).coerceAtLeast(1.0)
            }
            return ((completedDays.size / expected) * 100.0).toInt().coerceIn(0, 100)
        }

        var scheduledCount = 0
        var cursor = start
        var safety = 0
        while (!cursor.isAfter(today) && safety < 3650) {
            safety++
            if (isScheduledOn(habit, cursor)) {
                scheduledCount++
            }
            cursor = cursor.plusDays(1)
        }
        if (scheduledCount == 0) return 0
        val completedScheduled = completedDays.count { !it.isBefore(start) && !it.isAfter(today) }
        return ((completedScheduled * 100.0) / scheduledCount).toInt().coerceIn(0, 100)
    }

    /**
     * Generates rich milestone timeline events faithfully mirroring the vertical Timeline screen:
     * - Task Started
     * - N day ongoing streak
     * - N day streak ended
     * - Unlocked N day streak (milestone badges)
     */
    fun buildTimelineEvents(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        today: LocalDate = LocalDate.now()
    ): List<TimelineEvent> {
        val events = mutableListOf<TimelineEvent>()
        val logsByHabit = logs.filter { it.isCompleted }.groupBy { it.habitId }

        for (habit in habits.filter { !it.isArchived && it.showStreaksOnTimeline }) {
            val created = LocalDate.ofEpochDay(habit.createdDateEpochDay)
            events += TimelineEvent(
                id = "start_${habit.id}",
                habitId = habit.id,
                habitTitle = habit.title,
                habitColorHex = habit.colorHex,
                habitIconKey = habit.iconKey,
                kind = TimelineEventKind.TASK_STARTED,
                streakDays = 0,
                date = created,
                message = "Task Started"
            )

            val completedDays = logsByHabit[habit.id]
                .orEmpty()
                .map { LocalDate.ofEpochDay(it.epochDay) }
                .filter { !it.isAfter(today) }
                .toSet()

            if (completedDays.isEmpty()) continue

            // Find all contiguous streak runs
            data class StreakRun(val start: LocalDate, val end: LocalDate, val length: Int, val isOngoing: Boolean)
            val runs = mutableListOf<StreakRun>()
            val earliest = completedDays.min()
            var cursor = earliest
            var runStart: LocalDate? = null
            var lastDone: LocalDate? = null
            var runLen = 0
            var safety = 0
            while (!cursor.isAfter(today) && safety < 3650) {
                safety++
                if (cursor in completedDays) {
                    if (runStart == null) runStart = cursor
                    lastDone = cursor
                    runLen++
                } else if (isScheduledOn(habit, cursor)) {
                    if (runStart != null && lastDone != null && runLen > 0) {
                        val ongoing = cursor == today
                        runs += StreakRun(runStart, lastDone, runLen, ongoing)
                        runStart = null
                        lastDone = null
                        runLen = 0
                    }
                }
                cursor = cursor.plusDays(1)
            }
            if (runStart != null && lastDone != null && runLen > 0) {
                runs += StreakRun(runStart, lastDone, runLen, true)
            }

            val unlockedMilestones = mutableSetOf<Int>()
            for ((idx, run) in runs.withIndex()) {
                val dayWord = if (run.length == 1) "day" else "days"
                if (run.isOngoing) {
                    events += TimelineEvent(
                        id = "ongoing_${habit.id}_$idx",
                        habitId = habit.id,
                        habitTitle = habit.title,
                        habitColorHex = habit.colorHex,
                        habitIconKey = habit.iconKey,
                        kind = TimelineEventKind.ONGOING_STREAK,
                        streakDays = run.length,
                        date = run.end,
                        message = "${run.length} $dayWord ongoing streak"
                    )
                } else {
                    events += TimelineEvent(
                        id = "ended_${habit.id}_$idx",
                        habitId = habit.id,
                        habitTitle = habit.title,
                        habitColorHex = habit.colorHex,
                        habitIconKey = habit.iconKey,
                        kind = TimelineEventKind.STREAK_ENDED,
                        streakDays = run.length,
                        date = run.end,
                        message = "${run.length} $dayWord streak ended"
                    )
                }

                // Highest new milestones reached in this run
                for (m in milestones) {
                    if (run.length >= m && m !in unlockedMilestones) {
                        unlockedMilestones += m
                        val mWord = if (m == 1) "day" else "days"
                        events += TimelineEvent(
                            id = "unlock_${habit.id}_$m",
                            habitId = habit.id,
                            habitTitle = habit.title,
                            habitColorHex = habit.colorHex,
                            habitIconKey = habit.iconKey,
                            kind = TimelineEventKind.STREAK_UNLOCKED,
                            streakDays = m,
                            date = run.end,
                            message = "Unlocked $m $mWord streak"
                        )
                    }
                }
            }
        }

        // Order: newest date first; within same date: UNLOCKED -> ONGOING -> ENDED -> STARTED
        val kindPriority = mapOf(
            TimelineEventKind.STREAK_UNLOCKED to 0,
            TimelineEventKind.ONGOING_STREAK to 1,
            TimelineEventKind.STREAK_ENDED to 2,
            TimelineEventKind.TASK_STARTED to 3
        )
        return events.sortedWith(
            compareByDescending<TimelineEvent> { it.date.toEpochDay() }
                .thenBy { kindPriority[it.kind] ?: 9 }
                .thenByDescending { it.streakDays }
                .thenByDescending { it.habitId }
        )
    }

    fun formatMonthHeader(date: LocalDate): String =
        date.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))

    fun formatShortDate(date: LocalDate): String =
        date.format(DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH))

    fun formatOrdinalDayMonth(date: LocalDate): String {
        val d = date.dayOfMonth
        val suffix = when {
            d in 11..13 -> "th"
            d % 10 == 1 -> "st"
            d % 10 == 2 -> "nd"
            d % 10 == 3 -> "rd"
            else -> "th"
        }
        val monthShort = date.format(DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH))
        return "$d$suffix $monthShort"
    }

    fun daysInMonth(ym: YearMonth): List<LocalDate> =
        (1..ym.lengthOfMonth()).map { ym.atDay(it) }
}
