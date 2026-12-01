package com.daymark.app.domain

import com.daymark.app.data.model.FrequencyType
import com.daymark.app.data.model.HabitEntity
import com.daymark.app.data.model.HabitLogEntity
import com.daymark.app.data.model.PeriodUnit
import com.daymark.app.data.model.TrackingType
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.pow

enum class TimelineEventKind {
    STREAK_UNLOCKED,
    ONGOING_STREAK,
    STREAK_ENDED,
    COUNT_LOGGED,
    NOTE_LOGGED,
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
    val message: String,
    val secondaryText: String = ""
)

data class HabitStats(
    val currentStreak: Int,
    val bestStreak: Int,
    val totalCompleted: Int,
    val totalDaysTracked: Int,
    val completionRatePercent: Int,
    val habitScorePercent: Double, // Exponential habit strength 0.0..100.0
    val completedToday: Boolean,
    val scheduledToday: Boolean
)

object HabitStreakEngine {

    // Exact 9 streak achievement milestones matching Achievements sheet screenshot
    val achievementMilestones = listOf(1, 7, 14, 30, 50, 100, 200, 365, 730)
    private val timelineMilestones = listOf(1, 3, 7, 14, 21, 30, 50, 100, 200, 365, 730)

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
        val habitLogs = logs.filter { it.habitId == habit.id }
        val completedDays = habitLogs.asSequence()
            .filter { it.isCompleted }
            .map { LocalDate.ofEpochDay(it.epochDay) }
            .filter { !it.isAfter(today) }
            .toSet()

        val completedToday = today in completedDays
        val scheduledToday = isScheduledOn(habit, today)
        val currentStreak = computeCurrentStreak(habit, completedDays, today)
        val bestStreak = maxOf(computeBestStreak(habit, completedDays, today), currentStreak)
        val created = LocalDate.ofEpochDay(habit.createdDateEpochDay)
        val start = if (completedDays.isNotEmpty()) minOf(created, completedDays.min()) else created
        val totalDaysTracked = ((today.toEpochDay() - start.toEpochDay()) + 1L).coerceAtLeast(1L).toInt()
        val rate = computeCompletionRate(habit, completedDays, today)
        val score = computeHabitScore(habit, completedDays, today)

        return HabitStats(
            currentStreak = currentStreak,
            bestStreak = bestStreak,
            totalCompleted = completedDays.size,
            totalDaysTracked = totalDaysTracked,
            completionRatePercent = rate,
            habitScorePercent = score,
            completedToday = completedToday,
            scheduledToday = scheduledToday
        )
    }

    /**
     * Exponential habit strength formula (0.0..100.0):
     * Each completed scheduled day increases strength by ~(1 - multiplier) * (1 - score),
     * matching the classic habit-score curve (~5.2% on day 1, ~9.9% after 2 days, approaching 100% over ~66 days).
     */
    fun computeHabitScore(
        habit: HabitEntity,
        completedDays: Set<LocalDate>,
        today: LocalDate = LocalDate.now()
    ): Double {
        if (completedDays.isEmpty()) return 0.0
        val created = LocalDate.ofEpochDay(habit.createdDateEpochDay)
        val earliest = minOf(created, completedDays.min())
        val windowStart = maxOf(earliest, today.minusDays(180))
        val multiplier = 0.5.pow(1.0 / 13.0) // ~0.948 -> 1st day ~5.2%, 2 days ~9.9%
        var score = 0.0
        var cursor = windowStart
        while (!cursor.isAfter(today)) {
            val done = cursor in completedDays
            if (done) {
                score = score * multiplier + (1.0 - multiplier)
            } else if (isScheduledOn(habit, cursor)) {
                score *= multiplier
            }
            cursor = cursor.plusDays(1)
        }
        return (score * 100.0).coerceIn(0.0, 100.0)
    }

    fun computeHabitScoreHistory(
        habit: HabitEntity,
        logs: List<HabitLogEntity>,
        today: LocalDate,
        daysBack: Int = 14
    ): List<Pair<LocalDate, Double>> {
        val completedDays = logs.asSequence()
            .filter { it.habitId == habit.id && it.isCompleted }
            .map { LocalDate.ofEpochDay(it.epochDay) }
            .toSet()
        return (daysBack - 1 downTo 0).map { offset ->
            val d = today.minusDays(offset.toLong())
            d to computeHabitScore(habit, completedDays, d)
        }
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
        var cursor = if (today in completedDays) today else today.minusDays(1)
        var streak = 0
        while (cursor in completedDays) {
            streak++
            cursor = cursor.minusDays(1)
        }
        if (streak > 0) return streak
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
     * Global Timeline events (matches Screenshot_20261201_213611).
     * When [includeDetailedLogs] is true (Habit Detail screen), also includes per-day Count entries & Notes!
     */
    fun buildTimelineEvents(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        today: LocalDate = LocalDate.now(),
        includeDetailedLogs: Boolean = false
    ): List<TimelineEvent> {
        val events = mutableListOf<TimelineEvent>()
        val logsByHabit = logs.groupBy { it.habitId }

        for (habit in habits.filter { !it.isArchived && (includeDetailedLogs || it.showStreaksOnTimeline) }) {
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

            val hLogs = logsByHabit[habit.id].orEmpty()

            if (includeDetailedLogs) {
                for (log in hLogs) {
                    val d = LocalDate.ofEpochDay(log.epochDay)
                    if (d.isAfter(today)) continue
                    if (habit.trackingTypeEnum() == TrackingType.COUNT && log.completedCount > 0) {
                        val unitStr = habit.countUnit.takeIf { it.isNotBlank() }?.let { " $it" }.orEmpty()
                        events += TimelineEvent(
                            id = "count_${habit.id}_${log.epochDay}",
                            habitId = habit.id,
                            habitTitle = habit.title,
                            habitColorHex = habit.colorHex,
                            habitIconKey = habit.iconKey,
                            kind = TimelineEventKind.COUNT_LOGGED,
                            streakDays = log.completedCount,
                            date = d,
                            message = "${log.completedCount}$unitStr"
                        )
                    }
                    if (log.note.isNotBlank()) {
                        val (nTitle, nBody) = splitNoteTitleAndBody(log.note)
                        events += TimelineEvent(
                            id = "note_${habit.id}_${log.epochDay}",
                            habitId = habit.id,
                            habitTitle = habit.title,
                            habitColorHex = habit.colorHex,
                            habitIconKey = habit.iconKey,
                            kind = TimelineEventKind.NOTE_LOGGED,
                            streakDays = 0,
                            date = d,
                            message = nTitle.ifBlank { nBody },
                            secondaryText = if (nTitle.isNotBlank()) nBody else ""
                        )
                    }
                }
            }

            val completedDays = hLogs
                .filter { it.isCompleted }
                .map { LocalDate.ofEpochDay(it.epochDay) }
                .filter { !it.isAfter(today) }
                .toSet()

            if (completedDays.isEmpty()) continue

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
                        message = "${run.length} day ongoing streak"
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
                        message = "${run.length} day streak ended"
                    )
                }

                for (m in timelineMilestones) {
                    if (run.length >= m && m !in unlockedMilestones) {
                        unlockedMilestones += m
                        events += TimelineEvent(
                            id = "unlock_${habit.id}_$m",
                            habitId = habit.id,
                            habitTitle = habit.title,
                            habitColorHex = habit.colorHex,
                            habitIconKey = habit.iconKey,
                            kind = TimelineEventKind.STREAK_UNLOCKED,
                            streakDays = m,
                            date = run.end,
                            message = "Unlocked $m day streak"
                        )
                    }
                }
            }
        }

        val kindPriority = mapOf(
            TimelineEventKind.STREAK_UNLOCKED to 0,
            TimelineEventKind.COUNT_LOGGED to 1,
            TimelineEventKind.NOTE_LOGGED to 2,
            TimelineEventKind.ONGOING_STREAK to 3,
            TimelineEventKind.STREAK_ENDED to 4,
            TimelineEventKind.TASK_STARTED to 5
        )
        return events.sortedWith(
            compareByDescending<TimelineEvent> { it.date.toEpochDay() }
                .thenBy { kindPriority[it.kind] ?: 9 }
                .thenByDescending { it.streakDays }
                .thenByDescending { it.habitId }
        )
    }

    private const val NOTE_SEP = "\n---DAYMARK_NOTE---\n"

    fun encodeNoteTitleAndBody(title: String, body: String): String {
        val t = title.trim()
        val b = body.trim()
        return when {
            t.isEmpty() && b.isEmpty() -> ""
            t.isEmpty() -> b
            else -> "$t$NOTE_SEP$b"
        }
    }

    fun splitNoteTitleAndBody(raw: String): Pair<String, String> {
        if (raw.isBlank()) return "" to ""
        val idx = raw.indexOf(NOTE_SEP)
        return if (idx >= 0) {
            raw.substring(0, idx) to raw.substring(idx + NOTE_SEP.length)
        } else {
            "" to raw
        }
    }

    fun formatMonthHeader(date: LocalDate): String =
        date.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))

    fun formatShortDate(date: LocalDate): String =
        date.format(DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH))

    fun formatFullDate(date: LocalDate): String =
        date.format(DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.ENGLISH))

    fun formatMediumDate(date: LocalDate): String =
        date.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH))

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
