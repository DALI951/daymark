package com.daymark.app

import com.daymark.app.data.backup.BackupExportManager
import com.daymark.app.data.model.CategoryEntity
import com.daymark.app.data.model.FrequencyType
import com.daymark.app.data.model.HabitEntity
import com.daymark.app.data.model.HabitLogEntity
import com.daymark.app.domain.HabitStreakEngine
import com.daymark.app.domain.TimelineEventKind
import com.daymark.app.security.AppLockManager
import com.daymark.app.update.ReleaseNotesParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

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
    fun backupJsonAndCsvRoundTrip() {
        val cats = listOf(CategoryEntity(1L, "Health", 0xFFFFD600L, "dumbbell", 0))
        val habits = listOf(HabitEntity(1L, "Read, Daily", "20 pages", 0xFF29B6F6L, "book", categoryId = 1L))
        val logs = listOf(HabitLogEntity(1L, LocalDate.of(2026, 12, 1).toEpochDay(), 1, true, note = "Great session"))

        val json = BackupExportManager.serializeToJson(cats, habits, logs)
        val (restoredCats, restoredHabits, restoredLogs) = BackupExportManager.parseFromJson(json)
        assertEquals(1, restoredCats.size)
        assertEquals("Read, Daily", restoredHabits.first().title)
        assertEquals("Great session", restoredLogs.first().note)

        val csv = BackupExportManager.generateCsv(habits, logs, cats)
        assertTrue(csv.contains("\"Read, Daily\""))
        assertTrue(csv.contains("Great session"))
    }

    @Test
    fun saltedPinHashVerificationWorks() {
        val (hash, salt) = AppLockManager.createSaltedPinHash("2580")
        assertTrue(AppLockManager.verifyPin("2580", hash, salt))
        assertFalse(AppLockManager.verifyPin("1234", hash, salt))
    }
}
