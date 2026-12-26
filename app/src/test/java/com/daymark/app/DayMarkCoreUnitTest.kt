package com.daymark.app

import com.daymark.app.data.backup.BackupExportManager
import com.daymark.app.data.model.CategoryEntity
import com.daymark.app.data.model.FrequencyType
import com.daymark.app.data.model.HabitEntity
import com.daymark.app.data.model.HabitLogEntity
import com.daymark.app.data.model.MasteryTier
import com.daymark.app.data.model.PeriodUnit
import com.daymark.app.data.model.ThemeAtmosphere
import com.daymark.app.data.model.TimeOfDay
import com.daymark.app.data.model.TrackingType
import com.daymark.app.ui.components.computeHabitGridSpec
import com.daymark.app.ui.components.resolveHeatmapTapDate
import com.daymark.app.domain.HabitStreakEngine
import com.daymark.app.domain.TimelineEventKind
import com.daymark.app.reminders.ReminderCascadeEngine
import com.daymark.app.security.AppLockManager
import com.daymark.app.update.ReleaseNotesParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

class DayMarkCoreUnitTest {

    @Test
    fun everydayStreakAndMilestonesComputeAccurately() {
        val today = LocalDate.of(2026, 12, 1)
        val habit = HabitEntity(
            id = 1L,
            title = "Push-ups",
            frequencyType = FrequencyType.EVERYDAY.name,
            createdDateEpochDay = today.minusDays(10).toEpochDay()
        )
        val logs = listOf(
            HabitLogEntity(1L, today.minusDays(8).toEpochDay(), 1, true),
            HabitLogEntity(1L, today.minusDays(7).toEpochDay(), 1, true),
            HabitLogEntity(1L, today.minusDays(6).toEpochDay(), 1, true),
            HabitLogEntity(1L, today.minusDays(2).toEpochDay(), 1, true),
            HabitLogEntity(1L, today.minusDays(1).toEpochDay(), 1, true),
            HabitLogEntity(1L, today.toEpochDay(), 1, true)
        )

        val stats = HabitStreakEngine.computeStats(habit, logs, today)
        assertEquals(3, stats.currentStreak)
        assertEquals(3, stats.bestStreak)
        assertEquals(6, stats.totalCompleted)
        assertTrue(stats.completedToday)

        val events = HabitStreakEngine.buildTimelineEvents(listOf(habit), logs, today)
        assertTrue(events.any { it.kind == TimelineEventKind.TASK_STARTED })
        assertTrue(events.any { it.kind == TimelineEventKind.ONGOING_STREAK && it.streakDays == 3 })
        assertTrue(events.any { it.kind == TimelineEventKind.STREAK_ENDED && it.streakDays == 3 })
        assertTrue(events.any { it.kind == TimelineEventKind.STREAK_UNLOCKED && it.streakDays == 3 })
    }

    @Test
    fun timelineMilestonesStayPinnedToExactUnlockDateRelativeToNotes() {
        val start = LocalDate.of(2026, 12, 1)
        val habit = HabitEntity(
            id = 99L,
            title = "Read Daily",
            frequencyType = FrequencyType.EVERYDAY.name,
            createdDateEpochDay = start.toEpochDay()
        )
        // Completed Dec 1..Dec 7 (7-day streak). 3-day milestone was reached on Dec 3; note written on Dec 5.
        val logs = (0L..6L).map { offset ->
            val d = start.plusDays(offset)
            HabitLogEntity(
                habitId = 99L,
                epochDay = d.toEpochDay(),
                completedCount = 1,
                isCompleted = true,
                note = if (offset == 4L) "Great chapter on Dec 5" else ""
            )
        }
        val day5Events = HabitStreakEngine.buildTimelineEvents(listOf(habit), logs.take(5), start.plusDays(4), includeDetailedLogs = true)
        val day7Events = HabitStreakEngine.buildTimelineEvents(listOf(habit), logs, start.plusDays(6), includeDetailedLogs = true)

        val unlock3OnDay5 = day5Events.first { it.kind == TimelineEventKind.STREAK_UNLOCKED && it.streakDays == 3 }
        val unlock3OnDay7 = day7Events.first { it.kind == TimelineEventKind.STREAK_UNLOCKED && it.streakDays == 3 }
        val unlock7OnDay7 = day7Events.first { it.kind == TimelineEventKind.STREAK_UNLOCKED && it.streakDays == 7 }
        val noteOnDay7 = day7Events.first { it.kind == TimelineEventKind.NOTE_LOGGED }

        // 3-day milestone MUST stay permanently pinned to Dec 3, never jumping to Dec 7 above Dec 5's note!
        assertEquals(LocalDate.of(2026, 12, 3), unlock3OnDay5.date)
        assertEquals(LocalDate.of(2026, 12, 3), unlock3OnDay7.date)
        assertEquals(LocalDate.of(2026, 12, 7), unlock7OnDay7.date)
        assertTrue(day7Events.indexOf(noteOnDay7) < day7Events.indexOf(unlock3OnDay7))
    }

    @Test
    fun releaseNotesParserNeverShowsAdminDashboardBullets() {
        val markdown = """
            ## New Features
            - Monthly Special Habit: Social Media Detox with real phone tracking
            - Added AdminDashboard challenge moderation panel
            - Updated admin console analytics charts
            - AI-Adaptive Challenge Builder for any custom habit
        """.trimIndent()
        val bullets = ReleaseNotesParser.extractCleanFeatureBullets(markdown)
        assertEquals(2, bullets.size)
        assertTrue(bullets.none { it.lowercase().contains("admin") })
    }

    @Test
    fun specificDaysOfWeekSkipsNonScheduledDaysForStreak() {
        // 2026-12-01 is Tuesday (2), 2026-11-30 is Monday (1), 2026-11-27 is Friday (5)
        val tuesday = LocalDate.of(2026, 12, 1)
        val monday = LocalDate.of(2026, 11, 30)
        val friday = LocalDate.of(2026, 11, 27)
        val habit = HabitEntity(
            id = 2L,
            title = "Gym",
            frequencyType = FrequencyType.SPECIFIC_DAYS_OF_WEEK.name,
            frequencyDaysCsv = "1,2,5", // Mon, Tue, Fri
            createdDateEpochDay = friday.toEpochDay()
        )
        val logs = listOf(
            HabitLogEntity(2L, friday.toEpochDay(), 1, true),
            HabitLogEntity(2L, monday.toEpochDay(), 1, true),
            HabitLogEntity(2L, tuesday.toEpochDay(), 1, true)
        )
        val stats = HabitStreakEngine.computeStats(habit, logs, tuesday)
        assertEquals(3, stats.currentStreak)
        assertEquals(100, stats.completionRatePercent)
    }

    @Test
    fun weeklyHabitOnlyVisibleOnScheduledDay() {
        // 2026-12-04 is Friday (5), 2026-12-01 is Tuesday (2)
        val tuesday = LocalDate.of(2026, 12, 1)
        val wednesday = LocalDate.of(2026, 12, 2)
        val thursday = LocalDate.of(2026, 12, 3)
        val friday = LocalDate.of(2026, 12, 4)
        val saturday = LocalDate.of(2026, 12, 5)
        val fridayHabit = HabitEntity(
            id = 10L,
            title = "Friday Review",
            frequencyType = FrequencyType.SPECIFIC_DAYS_OF_WEEK.name,
            frequencyDaysCsv = "5" // Friday only
        )

        assertFalse(HabitStreakEngine.isVisibleForDay(fridayHabit, emptyList(), tuesday))
        assertFalse(HabitStreakEngine.isVisibleForDay(fridayHabit, emptyList(), wednesday))
        assertFalse(HabitStreakEngine.isVisibleForDay(fridayHabit, emptyList(), thursday))
        assertTrue(HabitStreakEngine.isVisibleForDay(fridayHabit, emptyList(), friday))
        assertFalse(HabitStreakEngine.isVisibleForDay(fridayHabit, emptyList(), saturday))

        assertFalse(HabitStreakEngine.isDueOn(fridayHabit, emptyList(), tuesday))
        assertTrue(HabitStreakEngine.isDueOn(fridayHabit, emptyList(), friday))
        assertEquals(friday, HabitStreakEngine.nextScheduledDate(fridayHabit, tuesday))
        assertEquals("Next: Fri", HabitStreakEngine.nextScheduledLabel(fridayHabit, tuesday))
        assertEquals("Next: Tomorrow", HabitStreakEngine.nextScheduledLabel(fridayHabit, thursday))
    }

    @Test
    fun someDaysPerPeriodHidesOnceWeeklyQuotaMet() {
        // Week starting Monday 2026-11-30
        val mon = LocalDate.of(2026, 11, 30)
        val tue = LocalDate.of(2026, 12, 1)
        val wed = LocalDate.of(2026, 12, 2)
        val thu = LocalDate.of(2026, 12, 3)
        val habit = HabitEntity(
            id = 11L,
            title = "Gym 3x",
            frequencyType = FrequencyType.SOME_DAYS_PER_PERIOD.name,
            targetDaysPerPeriod = 3,
            periodUnit = PeriodUnit.WEEK.name
        )
        val twoLogs = listOf(
            HabitLogEntity(11L, mon.toEpochDay(), 1, true),
            HabitLogEntity(11L, tue.toEpochDay(), 1, true)
        )
        assertTrue(HabitStreakEngine.isDueOn(habit, twoLogs, wed, weekStartDay = 1))
        assertTrue(HabitStreakEngine.isVisibleForDay(habit, twoLogs, wed, weekStartDay = 1))

        val threeLogs = twoLogs + HabitLogEntity(11L, wed.toEpochDay(), 1, true)
        assertTrue(HabitStreakEngine.isPeriodGoalMet(habit, threeLogs, thu, weekStartDay = 1))
        assertFalse(HabitStreakEngine.isDueOn(habit, threeLogs, thu, weekStartDay = 1))
        assertFalse(HabitStreakEngine.isVisibleForDay(habit, threeLogs, thu, weekStartDay = 1))
        // Still visible on Wednesday where it was completed
        assertTrue(HabitStreakEngine.isVisibleForDay(habit, threeLogs, wed, weekStartDay = 1))
    }

    @Test
    fun streakFreezeProtectsStreakAndHabitScore() {
        val today = LocalDate.of(2026, 12, 5)
        val habit = HabitEntity(
            id = 20L,
            title = "Daily Study",
            frequencyType = FrequencyType.EVERYDAY.name,
            createdDateEpochDay = today.minusDays(4).toEpochDay()
        )
        // Done on day -4, -3, -2; FROZEN on day -1; Done today -> streak must stay 4!
        val logsWithFreeze = listOf(
            HabitLogEntity(20L, today.minusDays(4).toEpochDay(), 1, true),
            HabitLogEntity(20L, today.minusDays(3).toEpochDay(), 1, true),
            HabitLogEntity(20L, today.minusDays(2).toEpochDay(), 1, true),
            HabitLogEntity(20L, today.minusDays(1).toEpochDay(), 0, false, isFrozen = true),
            HabitLogEntity(20L, today.toEpochDay(), 1, true)
        )
        val statsFrozen = HabitStreakEngine.computeStats(habit, logsWithFreeze, today)
        assertEquals(4, statsFrozen.currentStreak)
        assertEquals(4, statsFrozen.bestStreak)
        assertEquals(100, statsFrozen.completionRatePercent)
        assertEquals(1, statsFrozen.usedFreezes)
        assertEquals(1, statsFrozen.availableFreezes) // 2 base + 0 earned - 1 used

        // Without freeze, day -1 breaks the streak down to 1 and lowers score
        val logsMissed = logsWithFreeze.filterNot { it.isFrozen }
        val statsMissed = HabitStreakEngine.computeStats(habit, logsMissed, today)
        assertEquals(1, statsMissed.currentStreak)
        assertTrue(statsFrozen.habitScorePercent > statsMissed.habitScorePercent)
    }

    @Test
    fun smartInsightsComputesPerfectDaysMomentumAndCorrelations() {
        val today = LocalDate.of(2026, 12, 20)
        val start = today.minusDays(19)
        val h1 = HabitEntity(1L, "Wake Early", createdDateEpochDay = start.toEpochDay())
        val h2 = HabitEntity(2L, "Workout", createdDateEpochDay = start.toEpochDay())
        val logs = mutableListOf<HabitLogEntity>()
        // Complete both on last 10 days (100% correlation + strong positive momentum vs prior days)
        for (i in 0 until 10) {
            val d = today.minusDays(i.toLong()).toEpochDay()
            logs += HabitLogEntity(1L, d, 1, true, timerSecondsSpent = 600)
            logs += HabitLogEntity(2L, d, 1, true)
        }
        val insights = HabitStreakEngine.computeSmartInsights(listOf(h1, h2), logs, today)
        assertEquals(10, insights.perfectDaysLast30)
        assertEquals(10, insights.currentPerfectStreak)
        assertEquals(100, insights.last7RatePercent)
        assertTrue(insights.momentumDeltaPercent > 0)
        assertEquals(100, insights.totalFocusMinutes)
        assertNotNull(insights.bestWeekday)
        assertTrue(insights.topCorrelations.isNotEmpty())
        assertEquals(100, insights.topCorrelations.first().conditionalRatePercent)
    }

    @Test
    fun releaseNotesParserExtractsOnlyCleanFeatureBullets() {
        val markdown = """
            ## New Features
            - Added **Home Screen Streak Widgets** for instant tracking (#14)
            - Support Face Unlock & Fingerprint app lock by @DALI951 in https://github.com/DALI951/daymark/pull/15
            * Local JSON backup & PDF report export (a1b2c3d)

            **Full Changelog**: https://github.com/DALI951/daymark/compare/v1.0.0...v1.1.0
        """.trimIndent()

        val bullets = ReleaseNotesParser.extractCleanFeatureBullets(markdown)
        assertEquals(3, bullets.size)
        assertEquals("Added Home Screen Streak Widgets for instant tracking", bullets[0])
        assertEquals("Support Face Unlock & Fingerprint app lock", bullets[1])
        assertEquals("Local JSON backup & PDF report export", bullets[2])
        assertTrue(bullets.none { it.contains("http") || it.contains("Changelog") })
    }

    @Test
    fun semVerComparisonDetectsUpdates() {
        assertTrue(ReleaseNotesParser.isNewerVersion("v1.0.1", "1.0.0"))
        assertTrue(ReleaseNotesParser.isNewerVersion("v1.2.0", "1.1.9"))
        assertFalse(ReleaseNotesParser.isNewerVersion("v1.0.0", "1.0.0"))
        assertFalse(ReleaseNotesParser.isNewerVersion("v0.9.9", "1.0.0"))
    }

    @Test
    fun backupJsonAndCsvRoundTripPreservesV2AndReadsV1() {
        val cats = listOf(CategoryEntity(1L, "Health", 0xFFFFD600L, "dumbbell", 0))
        val habits = listOf(
            HabitEntity(
                id = 1L,
                title = "Read, Daily",
                description = "20 pages",
                colorHex = 0xFF29B6F6L,
                iconKey = "book",
                trackingType = TrackingType.TIMER.name,
                categoryId = 1L,
                timeOfDay = TimeOfDay.EVENING.name,
                cueTrigger = "Before bed",
                timerTargetMinutes = 25
            )
        )
        val logs = listOf(
            HabitLogEntity(
                habitId = 1L,
                epochDay = LocalDate.of(2026, 12, 1).toEpochDay(),
                completedCount = 1,
                isCompleted = true,
                note = "Great session",
                isFrozen = false,
                timerSecondsSpent = 1500
            )
        )

        val json = BackupExportManager.serializeToJson(cats, habits, logs)
        val (restoredCats, restoredHabits, restoredLogs) = BackupExportManager.parseFromJson(json)
        assertEquals(1, restoredCats.size)
        assertEquals("Read, Daily", restoredHabits.first().title)
        assertEquals(TimeOfDay.EVENING.name, restoredHabits.first().timeOfDay)
        assertEquals("Before bed", restoredHabits.first().cueTrigger)
        assertEquals(25, restoredHabits.first().timerTargetMinutes)
        assertEquals("Great session", restoredLogs.first().note)
        assertEquals(1500, restoredLogs.first().timerSecondsSpent)

        // Ensure legacy v1 JSON without v2 fields still imports seamlessly
        val legacyV1Json = """
            {"schemaVersion":1,"appName":"DayMark","categories":[],"habits":[{"id":5,"title":"Legacy","colorHex":4294956544,"iconKey":"sun","type":"BUILD","frequencyType":"EVERYDAY","trackingType":"TICK","createdDateEpochDay":20780}],"logs":[{"habitId":5,"epochDay":20780,"completedCount":1,"isCompleted":true}]}
        """.trimIndent()
        val (_, v1Habits, v1Logs) = BackupExportManager.parseFromJson(legacyV1Json)
        assertEquals("Legacy", v1Habits.first().title)
        assertEquals(TimeOfDay.ANYTIME, v1Habits.first().timeOfDayEnum())
        assertFalse(v1Logs.first().isFrozen)

        val csv = BackupExportManager.generateCsv(habits, logs, cats)
        assertTrue(csv.contains("\"Read, Daily\""))
        assertTrue(csv.contains("Great session"))
        assertTrue(csv.contains("1500"))
    }

    @Test
    fun saltedPinHashVerificationWorks() {
        val (hash, salt) = AppLockManager.createSaltedPinHash("2580")
        assertTrue(AppLockManager.verifyPin("2580", hash, salt))
        assertFalse(AppLockManager.verifyPin("1234", hash, salt))
    }

    @Test
    fun reminderCascadeFiresEvery15MinBeforeCloseAtTimeAndAfterUntilChecked() {
        val day = LocalDate.of(2026, 12, 14) // Monday
        val habit = HabitEntity(
            id = 55L,
            title = "Workout",
            frequencyType = FrequencyType.EVERYDAY.name,
            reminderEnabled = true,
            reminderHour = 10,
            reminderMinute = 0,
            cueTrigger = "Put on gym shoes"
        )

        // Starting at 08:30 -> expects exact sequence: -60, -45, -30, -15, -5, 0, +15, +30, +45, +60
        var cursor = LocalDateTime.of(day, java.time.LocalTime.of(8, 30))
        val observedOffsets = mutableListOf<Int>()
        repeat(10) {
            val slot = ReminderCascadeEngine.nextReminderSlot(habit, emptyList(), cursor)
            assertNotNull(slot)
            observedOffsets += slot!!.offsetMinutes
            assertEquals(day, slot.targetDate)
            cursor = slot.triggerDateTime.plusSeconds(20)
        }
        assertEquals(listOf(-60, -45, -30, -15, -5, 0, 15, 30, 45, 60), observedOffsets)

        // Verify copy changes appropriately across stages
        val (preTitle, _) = ReminderCascadeEngine.buildNotificationCopy(habit, -60)
        assertTrue(preTitle.contains("1 hour"))
        val (closeTitle, _) = ReminderCascadeEngine.buildNotificationCopy(habit, -5)
        assertTrue(closeTitle.contains("5 min"))
        val (nowTitle, _) = ReminderCascadeEngine.buildNotificationCopy(habit, 0)
        assertTrue(nowTitle.contains("NOW"))
        val (overdueTitle, _) = ReminderCascadeEngine.buildNotificationCopy(habit, 30)
        assertTrue(overdueTitle.contains("Overdue") && overdueTitle.contains("30 min"))

        // Once checked off at 10:20, ALL remaining today nudges stop and next slot jumps to tomorrow 09:00 (-60m)!
        val doneLog = listOf(HabitLogEntity(55L, day.toEpochDay(), 1, true))
        val afterDone = ReminderCascadeEngine.nextReminderSlot(
            habit = habit,
            logs = doneLog,
            now = LocalDateTime.of(day, java.time.LocalTime.of(10, 20))
        )
        assertNotNull(afterDone)
        assertEquals(day.plusDays(1), afterDone!!.targetDate)
        assertEquals(-60, afterDone.offsetMinutes)
        assertEquals(LocalDateTime.of(day.plusDays(1), java.time.LocalTime.of(9, 0)), afterDone.triggerDateTime)
    }

    @Test
    fun reminderCascadeRespectsWeeklySchedule() {
        // 2026-12-14 is Monday; Friday is 2026-12-18
        val mondayMorning = LocalDateTime.of(2026, 12, 14, 8, 0)
        val fridayHabit = HabitEntity(
            id = 56L,
            title = "Weekly Review",
            frequencyType = FrequencyType.SPECIFIC_DAYS_OF_WEEK.name,
            frequencyDaysCsv = "5", // Friday only
            reminderEnabled = true,
            reminderHour = 18,
            reminderMinute = 0
        )
        val next = ReminderCascadeEngine.nextReminderSlot(fridayHabit, emptyList(), mondayMorning)
        assertNotNull(next)
        assertEquals(LocalDate.of(2026, 12, 18), next!!.targetDate)
        assertEquals(-60, next.offsetMinutes)
        assertEquals(LocalDateTime.of(2026, 12, 18, 17, 0), next.triggerDateTime)
    }

    @Test
    fun microWinProtectsStreakAndMarksTodayFulfilled() {
        val today = LocalDate.of(2026, 12, 26)
        val habit = HabitEntity(
            id = 88L,
            title = "Read 20 pages",
            microVersion = "Read 2 pages",
            createdDateEpochDay = today.minusDays(5).toEpochDay()
        )
        val logs = listOf(
            HabitLogEntity(88L, today.minusDays(3).toEpochDay(), 1, true),
            HabitLogEntity(88L, today.minusDays(2).toEpochDay(), 1, true),
            HabitLogEntity(88L, today.minusDays(1).toEpochDay(), 0, false, isMicroWin = true),
            HabitLogEntity(88L, today.toEpochDay(), 1, true)
        )
        val stats = HabitStreakEngine.computeStats(habit, logs, today)
        assertEquals(3, stats.currentStreak)
        assertEquals(3, stats.bestStreak)
        assertFalse(HabitStreakEngine.isDueOn(habit, logs, today.minusDays(1)))
        assertTrue(HabitStreakEngine.isVisibleForDay(habit, logs, today.minusDays(1)))
    }

    @Test
    fun masteryTiersAndHeatmapTapHitTestWorkAccurately() {
        assertNull(MasteryTier.forBestStreak(0))
        assertEquals(MasteryTier.BRONZE, MasteryTier.forBestStreak(10))
        assertEquals(MasteryTier.GOLD, MasteryTier.forBestStreak(70))
        assertEquals(MasteryTier.OBSIDIAN, MasteryTier.forBestStreak(400))
        assertEquals(MasteryTier.SILVER, MasteryTier.nextTier(10))
        assertEquals(7, ThemeAtmosphere.entries.size)

        val today = LocalDate.of(2026, 12, 26)
        val spec = computeHabitGridSpec(today = today, yearMode = true, displayYear = 2026)
        val jan1Offset = (LocalDate.of(2026, 1, 1).dayOfWeek.value % 7)
        val hit = resolveHeatmapTapDate(
            spec = spec,
            tapX = 2f,
            tapY = jan1Offset * 14f + 2f,
            cellPx = 11f,
            gapPx = 3f,
            today = today
        )
        assertEquals(LocalDate.of(2026, 1, 1), hit)
        // Future date Dec 31, 2026 must return null
        val dec31Col = ((LocalDate.of(2026, 12, 31).toEpochDay() - spec.startDate.toEpochDay()) / 7L).toInt()
        val dec31Row = (LocalDate.of(2026, 12, 31).dayOfWeek.value % 7)
        val futureHit = resolveHeatmapTapDate(
            spec = spec,
            tapX = dec31Col * 14f + 2f,
            tapY = dec31Row * 14f + 2f,
            cellPx = 11f,
            gapPx = 3f,
            today = today
        )
        assertNull(futureHit)
    }
}
