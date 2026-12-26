package com.daymark.app.domain

import com.daymark.app.data.model.FrequencyType
import com.daymark.app.data.model.HabitEntity
import com.daymark.app.data.model.HabitLogEntity
import com.daymark.app.data.model.PeriodUnit
import com.daymark.app.data.model.TrackingType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt

enum class TimelineEventKind {
    STREAK_UNLOCKED,
    ONGOING_STREAK,
    STREAK_ENDED,
    STREAK_FROZEN,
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
    val scheduledToday: Boolean,
    val frozenToday: Boolean = false,
    val microWinToday: Boolean = false,
    val availableFreezes: Int = 0,
    val usedFreezes: Int = 0
)

data class WeekdayStat(
    val dayOfWeek: DayOfWeek,
    val shortLabel: String,
    val fullLabel: String,
    val ratePercent: Int,
    val scheduledCount: Int,
    val completedCount: Int
)

data class HabitCorrelation(
    val anchorHabitTitle: String,
    val anchorColorHex: Long,
    val linkedHabitTitle: String,
    val linkedColorHex: Long,
    val conditionalRatePercent: Int,
    val baselineRatePercent: Int,
    val liftPercent: Int,
    val sampleDays: Int
)

data class SmartInsights(
    val perfectDaysLast30: Int,
    val currentPerfectStreak: Int,
    val last7RatePercent: Int,
    val prior7RatePercent: Int,
    val momentumDeltaPercent: Int,
    val bestWeekday: WeekdayStat?,
    val weakestWeekday: WeekdayStat?,
    val weekdayStats: List<WeekdayStat>,
    val strongestHabitTitle: String?,
    val strongestHabitScore: Double,
    val needsAttentionTitle: String?,
    val needsAttentionScore: Double,
    val topCorrelations: List<HabitCorrelation>,
    val totalFocusMinutes: Int,
    val totalCheckIns: Int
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

    /**
     * Bounds [start, end] (inclusive) of the current week or month containing [date].
     * [weekStartDay]: 1 = Monday, 7 = Sunday, 6 = Saturday.
     */
    fun periodBounds(
        habit: HabitEntity,
        date: LocalDate,
        weekStartDay: Int = 1
    ): Pair<LocalDate, LocalDate> {
        return when (habit.periodUnitEnum()) {
            PeriodUnit.WEEK -> {
                val offset = (date.dayOfWeek.value - weekStartDay + 7) % 7
                val start = date.minusDays(offset.toLong())
                start to start.plusDays(6)
            }
            PeriodUnit.MONTH -> {
                date.withDayOfMonth(1) to date.withDayOfMonth(date.lengthOfMonth())
            }
        }
    }

    /**
     * Returns (completedCountInPeriod, targetDaysPerPeriod) for SOME_DAYS_PER_PERIOD habits.
     */
    fun periodProgress(
        habit: HabitEntity,
        logs: List<HabitLogEntity>,
        date: LocalDate,
        weekStartDay: Int = 1
    ): Pair<Int, Int> {
        val target = habit.targetDaysPerPeriod.coerceAtLeast(1)
        val (start, end) = periodBounds(habit, date, weekStartDay)
        val startEpoch = start.toEpochDay()
        val endEpoch = end.toEpochDay()
        val done = logs.asSequence()
            .filter { it.habitId == habit.id && it.isCompleted && it.epochDay in startEpoch..endEpoch }
            .map { it.epochDay }
            .distinct()
            .count()
        return done to target
    }

    fun isPeriodGoalMet(
        habit: HabitEntity,
        logs: List<HabitLogEntity>,
        date: LocalDate,
        weekStartDay: Int = 1
    ): Boolean {
        if (habit.frequencyTypeEnum() != FrequencyType.SOME_DAYS_PER_PERIOD) return false
        val (done, target) = periodProgress(habit, logs, date, weekStartDay)
        return done >= target
    }

    /**
     * Whether a habit belongs on the "Today / Scheduled" tab for [date]:
     * - Specific weekday/month habits ONLY appear on their scheduled days (or if already logged/frozen that day).
     * - Some-days-per-period habits appear until the period quota is met (or if logged/frozen that day).
     */
    fun isVisibleForDay(
        habit: HabitEntity,
        logs: List<HabitLogEntity>,
        date: LocalDate,
        weekStartDay: Int = 1
    ): Boolean {
        val epoch = date.toEpochDay()
        val dayLog = logs.firstOrNull { it.habitId == habit.id && it.epochDay == epoch }
        if (dayLog?.isCompleted == true || dayLog?.isFrozen == true || dayLog?.isMicroWin == true) return true
        if (!isScheduledOn(habit, date)) return false
        if (habit.frequencyTypeEnum() == FrequencyType.SOME_DAYS_PER_PERIOD) {
            return !isPeriodGoalMet(habit, logs, date, weekStartDay)
        }
        return true
    }

    /**
     * Whether a habit is actively DUE (still needs action) on [date].
     */
    fun isDueOn(
        habit: HabitEntity,
        logs: List<HabitLogEntity>,
        date: LocalDate,
        weekStartDay: Int = 1
    ): Boolean {
        if (!isScheduledOn(habit, date)) return false
        val epoch = date.toEpochDay()
        val dayLog = logs.firstOrNull { it.habitId == habit.id && it.epochDay == epoch }
        if (dayLog?.isCompleted == true || dayLog?.isFrozen == true || dayLog?.isMicroWin == true) return false
        if (habit.frequencyTypeEnum() == FrequencyType.SOME_DAYS_PER_PERIOD &&
            isPeriodGoalMet(habit, logs, date, weekStartDay)
        ) {
            return false
        }
        return true
    }

    fun nextScheduledDate(
        habit: HabitEntity,
        fromDate: LocalDate,
        maxLookaheadDays: Int = 45
    ): LocalDate? {
        for (offset in 1..maxLookaheadDays) {
            val candidate = fromDate.plusDays(offset.toLong())
            if (isScheduledOn(habit, candidate)) return candidate
        }
        return null
    }

    fun nextScheduledLabel(habit: HabitEntity, fromDate: LocalDate): String {
        val next = nextScheduledDate(habit, fromDate) ?: return "Rest day"
        val daysAway = next.toEpochDay() - fromDate.toEpochDay()
        return when {
            daysAway == 1L -> "Next: Tomorrow"
            daysAway in 2L..6L -> "Next: ${next.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)}"
            else -> "Next: ${formatShortDate(next)}"
        }
    }

    /**
     * Streak Freeze economy: 2 base shields + 1 earned per 7 completed days, minus used freezes (capped at 5).
     */
    fun availableFreezes(
        habit: HabitEntity,
        logs: List<HabitLogEntity>,
        today: LocalDate = LocalDate.now()
    ): Int {
        val habitLogs = logs.filter { it.habitId == habit.id }
        val completedCount = habitLogs.count {
            it.isCompleted && !LocalDate.ofEpochDay(it.epochDay).isAfter(today)
        }
        val usedCount = habitLogs.count { it.isFrozen && !it.isCompleted }
        return (2 + completedCount / 7 - usedCount).coerceIn(0, 5)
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
        val frozenDays = habitLogs.asSequence()
            .filter { (it.isFrozen || it.isMicroWin) && !it.isCompleted }
            .map { LocalDate.ofEpochDay(it.epochDay) }
            .filter { !it.isAfter(today) }
            .toSet()
        val microWinDays = habitLogs.asSequence()
            .filter { it.isMicroWin && !it.isCompleted }
            .map { LocalDate.ofEpochDay(it.epochDay) }
            .filter { !it.isAfter(today) }
            .toSet()

        val completedToday = today in completedDays
        val frozenToday = habitLogs.any { it.epochDay == today.toEpochDay() && it.isFrozen && !it.isCompleted }
        val microWinToday = today in microWinDays
        val scheduledToday = isScheduledOn(habit, today)
        val currentStreak = computeCurrentStreak(habit, completedDays, today, frozenDays)
        val bestStreak = maxOf(computeBestStreak(habit, completedDays, today, frozenDays), currentStreak)
        val created = LocalDate.ofEpochDay(habit.createdDateEpochDay)
        val start = if (completedDays.isNotEmpty()) minOf(created, completedDays.min()) else created
        val totalDaysTracked = ((today.toEpochDay() - start.toEpochDay()) + 1L).coerceAtLeast(1L).toInt()
        val rate = computeCompletionRate(habit, completedDays, today, frozenDays)
        val score = computeHabitScore(habit, completedDays, today, frozenDays)
        val usedFreezes = habitLogs.count { it.isFrozen && !it.isCompleted }
        val availFreezes = (2 + completedDays.size / 7 - usedFreezes).coerceIn(0, 5)

        return HabitStats(
            currentStreak = currentStreak,
            bestStreak = bestStreak,
            totalCompleted = completedDays.size,
            totalDaysTracked = totalDaysTracked,
            completionRatePercent = rate,
            habitScorePercent = score,
            completedToday = completedToday,
            scheduledToday = scheduledToday,
            frozenToday = frozenToday,
            microWinToday = microWinToday,
            availableFreezes = availFreezes,
            usedFreezes = usedFreezes
        )
    }

    /**
     * Exponential habit strength formula (0.0..100.0):
     * Each completed scheduled day increases strength by ~(1 - multiplier) * (1 - score),
     * Frozen days preserve score without decay.
     */
    fun computeHabitScore(
        habit: HabitEntity,
        completedDays: Set<LocalDate>,
        today: LocalDate = LocalDate.now(),
        frozenDays: Set<LocalDate> = emptySet()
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
            val frozen = cursor in frozenDays
            if (done) {
                score = score * multiplier + (1.0 - multiplier)
            } else if (!frozen && isScheduledOn(habit, cursor)) {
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
        val habitLogs = logs.filter { it.habitId == habit.id }
        val completedDays = habitLogs.asSequence()
            .filter { it.isCompleted }
            .map { LocalDate.ofEpochDay(it.epochDay) }
            .toSet()
        val frozenDays = habitLogs.asSequence()
            .filter { it.isFrozen && !it.isCompleted }
            .map { LocalDate.ofEpochDay(it.epochDay) }
            .toSet()
        return (daysBack - 1 downTo 0).map { offset ->
            val d = today.minusDays(offset.toLong())
            d to computeHabitScore(habit, completedDays, d, frozenDays)
        }
    }

    fun computeCurrentStreak(
        habit: HabitEntity,
        completedDays: Set<LocalDate>,
        today: LocalDate = LocalDate.now(),
        frozenDays: Set<LocalDate> = emptySet()
    ): Int {
        if (completedDays.isEmpty()) return 0

        if (habit.frequencyTypeEnum() == FrequencyType.SOME_DAYS_PER_PERIOD) {
            return computePeriodicCurrentStreak(habit, completedDays, today, frozenDays)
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
            if (cursor in completedDays) {
                streak++
            } else if (cursor in frozenDays) {
                // Streak freeze shield: preserves streak without incrementing
            } else if (isScheduledOn(habit, cursor)) {
                break
            }
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    private fun computePeriodicCurrentStreak(
        habit: HabitEntity,
        completedDays: Set<LocalDate>,
        today: LocalDate,
        frozenDays: Set<LocalDate> = emptySet()
    ): Int {
        var cursor = if (today in completedDays) today else today.minusDays(1)
        var streak = 0
        var safety = 0
        while ((cursor in completedDays || cursor in frozenDays) && safety < 2000) {
            safety++
            if (cursor in completedDays) streak++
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
        today: LocalDate = LocalDate.now(),
        frozenDays: Set<LocalDate> = emptySet()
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
            } else if (cursor in frozenDays) {
                // Preserves current run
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
        today: LocalDate = LocalDate.now(),
        frozenDays: Set<LocalDate> = emptySet()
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
            if (isScheduledOn(habit, cursor) && cursor !in frozenDays) {
                scheduledCount++
            }
            cursor = cursor.plusDays(1)
        }
        if (scheduledCount == 0) return 0
        val completedScheduled = completedDays.count { !it.isBefore(start) && !it.isAfter(today) }
        return ((completedScheduled * 100.0) / scheduledCount).toInt().coerceIn(0, 100)
    }

    /**
     * Global Timeline events.
     * When [includeDetailedLogs] is true (Habit Detail screen), also includes per-day Count entries, Frozen days & Notes.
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
                    if (log.isFrozen && !log.isCompleted) {
                        events += TimelineEvent(
                            id = "freeze_${habit.id}_${log.epochDay}",
                            habitId = habit.id,
                            habitTitle = habit.title,
                            habitColorHex = habit.colorHex,
                            habitIconKey = habit.iconKey,
                            kind = TimelineEventKind.STREAK_FROZEN,
                            streakDays = 0,
                            date = d,
                            message = "Streak Freeze used",
                            secondaryText = "Streak protected for this day"
                        )
                    }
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
                    } else if (habit.trackingTypeEnum() == TrackingType.TIMER && log.timerSecondsSpent > 0) {
                        val mins = (log.timerSecondsSpent / 60).coerceAtLeast(1)
                        events += TimelineEvent(
                            id = "timer_${habit.id}_${log.epochDay}",
                            habitId = habit.id,
                            habitTitle = habit.title,
                            habitColorHex = habit.colorHex,
                            habitIconKey = habit.iconKey,
                            kind = TimelineEventKind.COUNT_LOGGED,
                            streakDays = mins,
                            date = d,
                            message = "${mins}m focus logged"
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
            val frozenDays = hLogs
                .filter { it.isFrozen && !it.isCompleted }
                .map { LocalDate.ofEpochDay(it.epochDay) }
                .filter { !it.isAfter(today) }
                .toSet()

            if (completedDays.isEmpty()) continue

            data class StreakRun(
                val start: LocalDate,
                val end: LocalDate,
                val length: Int,
                val isOngoing: Boolean,
                val milestoneDates: Map<Int, LocalDate>
            )
            val runs = mutableListOf<StreakRun>()
            val earliest = completedDays.min()
            var cursor = earliest
            var runStart: LocalDate? = null
            var lastDone: LocalDate? = null
            var runLen = 0
            var currentMilestones = mutableMapOf<Int, LocalDate>()
            var safety = 0
            while (!cursor.isAfter(today) && safety < 3650) {
                safety++
                if (cursor in completedDays) {
                    if (runStart == null) runStart = cursor
                    lastDone = cursor
                    runLen++
                    if (runLen in timelineMilestones && runLen !in currentMilestones) {
                        currentMilestones[runLen] = cursor
                    }
                } else if (cursor in frozenDays) {
                    // Protected day; do not end the run
                } else if (isScheduledOn(habit, cursor)) {
                    if (runStart != null && lastDone != null && runLen > 0) {
                        val ongoing = cursor == today
                        runs += StreakRun(runStart, lastDone, runLen, ongoing, currentMilestones.toMap())
                        runStart = null
                        lastDone = null
                        runLen = 0
                        currentMilestones = mutableMapOf()
                    }
                }
                cursor = cursor.plusDays(1)
            }
            if (runStart != null && lastDone != null && runLen > 0) {
                runs += StreakRun(runStart, lastDone, runLen, true, currentMilestones.toMap())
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
                        val unlockDate = run.milestoneDates[m] ?: run.end
                        events += TimelineEvent(
                            id = "unlock_${habit.id}_$m",
                            habitId = habit.id,
                            habitTitle = habit.title,
                            habitColorHex = habit.colorHex,
                            habitIconKey = habit.iconKey,
                            kind = TimelineEventKind.STREAK_UNLOCKED,
                            streakDays = m,
                            date = unlockDate,
                            message = "Unlocked $m day streak"
                        )
                    }
                }
            }
        }

        val kindPriority = mapOf(
            TimelineEventKind.STREAK_UNLOCKED to 0,
            TimelineEventKind.COUNT_LOGGED to 1,
            TimelineEventKind.STREAK_FROZEN to 2,
            TimelineEventKind.NOTE_LOGGED to 3,
            TimelineEventKind.ONGOING_STREAK to 4,
            TimelineEventKind.STREAK_ENDED to 5,
            TimelineEventKind.TASK_STARTED to 6
        )
        return events.sortedWith(
            compareByDescending<TimelineEvent> { it.date.toEpochDay() }
                .thenBy { kindPriority[it.kind] ?: 9 }
                .thenByDescending { it.streakDays }
                .thenByDescending { it.habitId }
                .thenBy { it.id }
        )
    }

    /**
     * Deep behavioral analytics: Perfect Days, 7-day momentum delta, Best/Weakest Weekday,
     * Strongest/Needs-Attention habits, and automatic Habit Stacking correlations.
     */
    fun computeSmartInsights(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        today: LocalDate = LocalDate.now(),
        weekStartDay: Int = 1
    ): SmartInsights {
        val activeHabits = habits.filter { !it.isArchived }
        if (activeHabits.isEmpty()) {
            return SmartInsights(
                perfectDaysLast30 = 0,
                currentPerfectStreak = 0,
                last7RatePercent = 0,
                prior7RatePercent = 0,
                momentumDeltaPercent = 0,
                bestWeekday = null,
                weakestWeekday = null,
                weekdayStats = emptyList(),
                strongestHabitTitle = null,
                strongestHabitScore = 0.0,
                needsAttentionTitle = null,
                needsAttentionScore = 0.0,
                topCorrelations = emptyList(),
                totalFocusMinutes = 0,
                totalCheckIns = 0
            )
        }

        val logsByHabitAndDay = logs.associateBy { it.habitId to it.epochDay }
        val earliestLogByHabit = logs.groupBy { it.habitId }.mapValues { (_, list) ->
            list.minOfOrNull { it.epochDay }
        }
        val habitStartDay = activeHabits.associate { h ->
            val earliest = earliestLogByHabit[h.id]
            h.id to if (earliest != null) minOf(h.createdDateEpochDay, earliest) else h.createdDateEpochDay
        }

        fun isDayPerfect(date: LocalDate): Boolean {
            val epoch = date.toEpochDay()
            val relevant = activeHabits.filter { h ->
                val start = habitStartDay[h.id] ?: h.createdDateEpochDay
                epoch >= start && isVisibleForDay(h, logs, date, weekStartDay)
            }
            if (relevant.isEmpty()) return false
            return relevant.all { h ->
                val log = logsByHabitAndDay[h.id to epoch]
                log?.isCompleted == true || log?.isFrozen == true
            }
        }

        // Perfect days in last 30 days
        var perfect30 = 0
        for (i in 0 until 30) {
            if (isDayPerfect(today.minusDays(i.toLong()))) perfect30++
        }

        // Current consecutive Perfect Day streak
        var perfectStreak = 0
        var cursor = if (isDayPerfect(today)) today else today.minusDays(1)
        for (i in 0 until 180) {
            if (isDayPerfect(cursor)) {
                perfectStreak++
                cursor = cursor.minusDays(1)
            } else {
                break
            }
        }

        // 7-day momentum: last 7 days vs prior 7 days
        fun windowRate(endOffsetDays: Int, lengthDays: Int): Int {
            var sched = 0
            var done = 0
            for (i in endOffsetDays until endOffsetDays + lengthDays) {
                val d = today.minusDays(i.toLong())
                val epoch = d.toEpochDay()
                for (h in activeHabits) {
                    val start = habitStartDay[h.id] ?: h.createdDateEpochDay
                    if (epoch < start) continue
                    if (isScheduledOn(h, d)) {
                        val log = logsByHabitAndDay[h.id to epoch]
                        if (log?.isFrozen == true && !log.isCompleted) continue
                        sched++
                        if (log?.isCompleted == true) done++
                    }
                }
            }
            return if (sched == 0) 0 else ((done * 100.0) / sched).roundToInt()
        }

        val last7 = windowRate(0, 7)
        val prior7 = windowRate(7, 7)
        val momentum = last7 - prior7

        // Weekday breakdown over last 60 days
        val schedPerDow = mutableMapOf<DayOfWeek, Int>()
        val donePerDow = mutableMapOf<DayOfWeek, Int>()
        for (i in 0 until 60) {
            val d = today.minusDays(i.toLong())
            val epoch = d.toEpochDay()
            for (h in activeHabits) {
                val start = habitStartDay[h.id] ?: h.createdDateEpochDay
                if (epoch < start) continue
                if (isScheduledOn(h, d)) {
                    val log = logsByHabitAndDay[h.id to epoch]
                    if (log?.isFrozen == true && !log.isCompleted) continue
                    schedPerDow[d.dayOfWeek] = (schedPerDow[d.dayOfWeek] ?: 0) + 1
                    if (log?.isCompleted == true) {
                        donePerDow[d.dayOfWeek] = (donePerDow[d.dayOfWeek] ?: 0) + 1
                    }
                }
            }
        }

        val weekdayStats = DayOfWeek.entries.map { dow ->
            val s = schedPerDow[dow] ?: 0
            val c = donePerDow[dow] ?: 0
            val pct = if (s == 0) 0 else ((c * 100.0) / s).roundToInt()
            WeekdayStat(
                dayOfWeek = dow,
                shortLabel = dow.getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
                fullLabel = dow.getDisplayName(TextStyle.FULL, Locale.ENGLISH),
                ratePercent = pct,
                scheduledCount = s,
                completedCount = c
            )
        }
        val activeWeekdays = weekdayStats.filter { it.scheduledCount > 0 }
        val bestWeekday = activeWeekdays.maxWithOrNull(compareBy<WeekdayStat> { it.ratePercent }.thenBy { it.completedCount })
        val weakestWeekday = if (activeWeekdays.size >= 2) {
            activeWeekdays.minWithOrNull(compareBy<WeekdayStat> { it.ratePercent }.thenByDescending { it.scheduledCount })
        } else null

        // Strongest & Needs Attention habits
        val habitScores = activeHabits.map { h -> h to computeStats(h, logs, today).habitScorePercent }
        val strongest = habitScores.maxByOrNull { it.second }
        val weakest = if (habitScores.size >= 2) habitScores.minByOrNull { it.second } else null

        // Automatic Habit Correlation / Stacking Discovery (last 60 days)
        val correlations = mutableListOf<HabitCorrelation>()
        if (activeHabits.size >= 2) {
            val recentDays = (0 until 60).map { today.minusDays(it.toLong()) }
            for (i in activeHabits.indices) {
                for (j in i + 1 until activeHabits.size) {
                    val a = activeHabits[i]
                    val b = activeHabits[j]
                    val startMax = maxOf(
                        habitStartDay[a.id] ?: a.createdDateEpochDay,
                        habitStartDay[b.id] ?: b.createdDateEpochDay
                    )
                    val sharedDays = recentDays.filter { d ->
                        d.toEpochDay() >= startMax && isScheduledOn(a, d) && isScheduledOn(b, d)
                    }
                    if (sharedDays.size < 6) continue

                    fun evalDir(anchor: HabitEntity, linked: HabitEntity): HabitCorrelation? {
                        val anchorDoneDays = sharedDays.filter { d ->
                            logsByHabitAndDay[anchor.id to d.toEpochDay()]?.isCompleted == true
                        }
                        if (anchorDoneDays.size < 4) return null
                        val linkedGivenAnchor = anchorDoneDays.count { d ->
                            logsByHabitAndDay[linked.id to d.toEpochDay()]?.isCompleted == true
                        }
                        val linkedOverall = sharedDays.count { d ->
                            logsByHabitAndDay[linked.id to d.toEpochDay()]?.isCompleted == true
                        }
                        val condPct = ((linkedGivenAnchor * 100.0) / anchorDoneDays.size).roundToInt()
                        val basePct = ((linkedOverall * 100.0) / sharedDays.size).roundToInt()
                        val lift = condPct - basePct
                        if (condPct < 65 || lift < 8) return null
                        return HabitCorrelation(
                            anchorHabitTitle = anchor.title,
                            anchorColorHex = anchor.colorHex,
                            linkedHabitTitle = linked.title,
                            linkedColorHex = linked.colorHex,
                            conditionalRatePercent = condPct,
                            baselineRatePercent = basePct,
                            liftPercent = lift,
                            sampleDays = anchorDoneDays.size
                        )
                    }

                    val ab = evalDir(a, b)
                    val ba = evalDir(b, a)
                    val best = listOfNotNull(ab, ba).maxByOrNull { it.liftPercent * 100 + it.conditionalRatePercent }
                    if (best != null) correlations += best
                }
            }
        }

        val totalFocusMinutes = logs.sumOf { it.timerSecondsSpent } / 60
        val totalCheckIns = logs.count { it.isCompleted }

        return SmartInsights(
            perfectDaysLast30 = perfect30,
            currentPerfectStreak = perfectStreak,
            last7RatePercent = last7,
            prior7RatePercent = prior7,
            momentumDeltaPercent = momentum,
            bestWeekday = bestWeekday,
            weakestWeekday = weakestWeekday,
            weekdayStats = weekdayStats,
            strongestHabitTitle = strongest?.first?.title,
            strongestHabitScore = strongest?.second ?: 0.0,
            needsAttentionTitle = weakest?.first?.title,
            needsAttentionScore = weakest?.second ?: 0.0,
            topCorrelations = correlations
                .sortedWith(compareByDescending<HabitCorrelation> { it.liftPercent }.thenByDescending { it.conditionalRatePercent })
                .take(2),
            totalFocusMinutes = totalFocusMinutes,
            totalCheckIns = totalCheckIns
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
