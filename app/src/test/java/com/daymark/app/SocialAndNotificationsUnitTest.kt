package com.daymark.app

import com.daymark.app.data.model.HabitLogEntity
import com.daymark.app.data.model.NotificationStyle
import com.daymark.app.data.remote.ChallengeDetailResponse
import com.daymark.app.data.remote.ChallengeWindowFormat
import com.daymark.app.data.remote.SyncLogPayload
import com.daymark.app.data.remote.SyncPushRequest
import com.daymark.app.data.remote.UpdateChallengeRequest
import com.daymark.app.data.remote.toSyncPayload
import com.daymark.app.reminders.GenderedNotificationCopy
import com.daymark.app.ui.components.computeHabitGridSpec
import com.daymark.app.ui.shouldAutoShowWalkthrough
import java.time.LocalDate
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SocialAndNotificationsUnitTest {

    @Test
    fun syncLogPayloadNeverSerializesPrivateNote() {
        val log = HabitLogEntity(
            habitId = 7L,
            epochDay = 20500L,
            completedCount = 1,
            isCompleted = true,
            note = "SUPER_PRIVATE_DIARY_ENTRY"
        )
        val payload: SyncLogPayload = log.toSyncPayload("habit-uuid-123")
        val json = Json.encodeToString(payload)
        assertFalse("Sync payload must never contain private note text", json.contains("SUPER_PRIVATE_DIARY_ENTRY"))
        assertFalse("Sync payload must never include a note JSON key", json.contains("\"note\""))
        assertEquals("habit-uuid-123", payload.habitClientUuid)
        assertTrue(payload.isCompleted)
    }

    @Test
    fun femaleNotificationCopyIsWarmAndEncouragingAcrossAllOffsets() {
        val offsets = listOf(-60, -15, 0, 30)
        for (offset in offsets) {
            val (title, body) = GenderedNotificationCopy.buildHabitReminder(
                style = NotificationStyle.FEMALE,
                habitTitle = "Read 20 Pages",
                timeStr = "09:00",
                cueSuffix = "",
                offsetMinutes = offset,
                seed = 1L
            )
            val combined = "$title $body"
            assertTrue("Should mention habit title at offset $offset", combined.contains("Read 20 Pages"))
            assertFalse("Women style must never use harsh banter", combined.lowercase().contains("bastard"))
        }

        val (ssTitle, ssBody) = GenderedNotificationCopy.buildStreakSaver(
            style = NotificationStyle.FEMALE,
            dueTodayTitles = listOf("Read 20 Pages"),
            atRiskTitles = listOf("Read 20 Pages"),
            seed = 1L
        )
        assertTrue(ssBody.contains("Read 20 Pages"))
        assertFalse("$ssTitle $ssBody".lowercase().contains("bastard"))
    }

    @Test
    fun maleNotificationCopyIsCompetitiveAndDistinctFromFemale() {
        val (femaleTitle, femaleBody) = GenderedNotificationCopy.buildHabitReminder(
            style = NotificationStyle.FEMALE,
            habitTitle = "Gym",
            timeStr = "18:00",
            cueSuffix = "",
            offsetMinutes = 30,
            seed = 2L
        )
        val (maleTitle, maleBody) = GenderedNotificationCopy.buildHabitReminder(
            style = NotificationStyle.MALE,
            habitTitle = "Gym",
            timeStr = "18:00",
            cueSuffix = "",
            offsetMinutes = 30,
            seed = 2L
        )
        assertTrue("$maleTitle $maleBody".contains("Gym"))
        assertNotEquals(femaleBody, maleBody)

        val (ssTitle, ssBody) = GenderedNotificationCopy.buildStreakSaver(
            style = NotificationStyle.MALE,
            dueTodayTitles = listOf("Gym"),
            atRiskTitles = listOf("Gym"),
            seed = 2L
        )
        assertTrue("$ssTitle $ssBody".contains("Gym"))
    }

    @Test
    fun syncPushRequestSerializesDeletedHabitUuids() {
        val req = SyncPushRequest(
            habits = emptyList(),
            logs = emptyList(),
            deletedHabitUuids = listOf("del-uuid-1", "del-uuid-2")
        )
        val encoded = Json.encodeToString(req)
        assertTrue(encoded.contains("del-uuid-1"))
        assertTrue(encoded.contains("del-uuid-2"))
    }

    @Test
    fun challengeDetailDecodesLegacyJsonWithSafeDefaults() {
        val json = Json { ignoreUnknownKeys = true }
        val legacy = """
            {
              "challenge": { "id": 10, "title": "Read" },
              "myProgress": { "position": 1, "userId": 5, "displayName": "Sam" },
              "leaderboard": [{ "position": 1, "userId": 5, "displayName": "Sam" }],
              "todayRace": []
            }
        """.trimIndent()
        val parsed = json.decodeFromString<ChallengeDetailResponse>(legacy)
        assertNull(parsed.challenge.checkinOpenMinute)
        assertNull(parsed.challenge.checkinCloseMinute)
        assertTrue(parsed.challenge.isCheckinOpenNow)
        assertEquals("All day", parsed.challenge.checkinWindowLabel)
        assertNull(parsed.myProgress?.suspendedUntil)
        assertEquals("", parsed.myProgress?.suspensionReason)
    }

    @Test
    fun challengeDetailDecodesWindowAndSuspensionFields() {
        val json = Json { ignoreUnknownKeys = true }
        val payload = """
            {
              "challenge": {
                "id": 11,
                "title": "Wake Up",
                "checkinOpenMinute": 360,
                "checkinCloseMinute": 1320,
                "isCheckinOpenNow": false,
                "checkinWindowLabel": "06:00–22:00"
              },
              "myProgress": {
                "position": 1,
                "userId": 5,
                "displayName": "Sam",
                "suspendedUntil": "2026-12-22T10:00:00Z",
                "suspensionReason": "Cheating"
              },
              "leaderboard": [],
              "todayRace": []
            }
        """.trimIndent()
        val parsed = json.decodeFromString<ChallengeDetailResponse>(payload)
        assertEquals(360, parsed.challenge.checkinOpenMinute)
        assertEquals(1320, parsed.challenge.checkinCloseMinute)
        assertFalse(parsed.challenge.isCheckinOpenNow)
        assertEquals("06:00–22:00", parsed.challenge.checkinWindowLabel)
        assertEquals("2026-12-22T10:00:00Z", parsed.myProgress?.suspendedUntil)
        assertEquals("Cheating", parsed.myProgress?.suspensionReason)
    }

    @Test
    fun challengeWindowFormatLabelsAndMinutes() {
        assertEquals("All day", ChallengeWindowFormat.label(null, null))
        assertEquals("From 06:00", ChallengeWindowFormat.label(360, null))
        assertEquals("06:00–22:00", ChallengeWindowFormat.label(360, 1320))
        assertEquals("01:05", ChallengeWindowFormat.formatMinute(65))
    }

    @Test
    fun updateChallengeRequestLocksTitleAndEmitsAllEditableFields() {
        val req = UpdateChallengeRequest(
            description = "Let's go",
            iconKey = "run",
            colorHex = 0xFFFFD600L,
            scoringMode = "LEAST_WINS",
            trackingType = "APP_USAGE",
            maxAllowedValue = 45,
            includeMaxAllowedValue = true,
            trackedPackages = listOf("com.instagram.android", "com.zhiliaoapp.musically"),
            checkinOpenMinute = null,
            checkinCloseMinute = null,
            endEpochDay = null
        )
        val body = req.toPatchJson()
        assertFalse("Challenge name (title) must stay locked and never be patched: $body", body.contains("\"title\""))
        assertTrue("Must explicitly include null checkinOpenMinute: $body", body.contains("\"checkinOpenMinute\":null"))
        assertTrue("Must explicitly include null checkinCloseMinute: $body", body.contains("\"checkinCloseMinute\":null"))
        assertTrue("Must include updated maxAllowedValue: $body", body.contains("\"maxAllowedValue\":45"))
        assertTrue("Must include trackedPackages: $body", body.contains("com.instagram.android"))
        assertFalse("Should omit null endEpochDay: $body", body.contains("endEpochDay"))

        val withEnd = req.copy(checkinOpenMinute = 420, endEpochDay = 20900L).toPatchJson()
        assertTrue(withEnd.contains("\"checkinOpenMinute\":420"))
        assertTrue(withEnd.contains("\"endEpochDay\":20900"))
    }

    @Test
    fun walkthroughAutoShowWaitsForSettingsLoadedAndNeverRepeats() {
        // Race-condition frame: authenticated before DataStore has loaded -> must NOT show
        assertFalse(
            shouldAutoShowWalkthrough(
                isAuthenticated = true,
                isSettingsLoaded = false,
                hasCompletedWalkthrough = false,
                alreadyPrompted = false
            )
        )
        // Returning user after DataStore loaded -> must NOT show
        assertFalse(
            shouldAutoShowWalkthrough(
                isAuthenticated = true,
                isSettingsLoaded = true,
                hasCompletedWalkthrough = true,
                alreadyPrompted = false
            )
        )
        // Brand-new user after DataStore loaded -> SHOULD show once
        assertTrue(
            shouldAutoShowWalkthrough(
                isAuthenticated = true,
                isSettingsLoaded = true,
                hasCompletedWalkthrough = false,
                alreadyPrompted = false
            )
        )
        // Already prompted this session -> must NOT show again
        assertFalse(
            shouldAutoShowWalkthrough(
                isAuthenticated = true,
                isSettingsLoaded = true,
                hasCompletedWalkthrough = false,
                alreadyPrompted = true
            )
        )
        // Unauthenticated -> must NOT show
        assertFalse(
            shouldAutoShowWalkthrough(
                isAuthenticated = false,
                isSettingsLoaded = true,
                hasCompletedWalkthrough = false,
                alreadyPrompted = false
            )
        )
    }

    @Test
    fun habitGridYearModeCoversFullYearWith12MonthMarkersAndPreviousYearSupport() {
        val today = LocalDate.of(2026, 12, 20)
        val currentYear = computeHabitGridSpec(today = today, yearMode = true, displayYear = 2026)
        assertEquals(2026, currentYear.filterYear)
        assertEquals(12, currentYear.monthMarkers.size)
        assertEquals("Jan", currentYear.monthMarkers.first().label)
        assertEquals("Dec", currentYear.monthMarkers.last().label)
        assertEquals(0, currentYear.monthMarkers.first().column)
        assertTrue(currentYear.weekColumns in 52..54)
        assertTrue((currentYear.todayColumn ?: -1) in 50..53)

        // Viewing previous year preserves full history without todayColumn
        val prevYear = computeHabitGridSpec(today = today, yearMode = true, displayYear = 2025)
        assertEquals(2025, prevYear.filterYear)
        assertEquals(12, prevYear.monthMarkers.size)
        assertNull(prevYear.todayColumn)
    }

    @Test
    fun habitGridContinuousModeSpans56WeeksWithoutYearReset() {
        val today = LocalDate.of(2027, 1, 5)
        val continuous = computeHabitGridSpec(today = today, yearMode = false, rollingWeeks = 56)
        assertNull(continuous.filterYear)
        assertEquals(56, continuous.weekColumns)
        assertEquals(55, continuous.todayColumn)
        // Must include December 2026 and January 2027 continuously
        assertTrue(continuous.monthMarkers.any { it.label == "Dec" })
        assertTrue(continuous.monthMarkers.any { it.label == "Jan" })
    }

    @Test
    fun socialUsageFormattingAndStrictCombinedLimitAreAccurate() {
        assertEquals("0m", com.daymark.app.usage.SocialUsageTracker.formatDurationMinutes(0))
        assertEquals("45m", com.daymark.app.usage.SocialUsageTracker.formatDurationMinutes(45))
        assertEquals("1h", com.daymark.app.usage.SocialUsageTracker.formatDurationMinutes(60))
        assertEquals("1h 25m", com.daymark.app.usage.SocialUsageTracker.formatDurationMinutes(85))

        // Combined selected apps must be STRICTLY LESS THAN the set limit (< 60m)
        assertTrue(com.daymark.app.usage.SocialUsageTracker.isUnderCombinedLimit(59, 60))
        assertFalse(com.daymark.app.usage.SocialUsageTracker.isLimitExceeded(59, 60))
        assertFalse(com.daymark.app.usage.SocialUsageTracker.isUnderCombinedLimit(60, 60))
        assertTrue(com.daymark.app.usage.SocialUsageTracker.isLimitExceeded(60, 60))
        assertTrue(com.daymark.app.usage.SocialUsageTracker.isLimitExceeded(61, 60))
        assertTrue(com.daymark.app.usage.SocialUsageTracker.isUnderCombinedLimit(0, 0))
        assertTrue(com.daymark.app.usage.SocialUsageTracker.isLimitExceeded(1, 0))
        assertFalse(com.daymark.app.usage.SocialUsageTracker.isLimitExceeded(200, null))
        assertEquals("Instagram", com.daymark.app.usage.SocialUsageTracker.friendlyAppName("com.instagram.android"))
        assertEquals("TikTok", com.daymark.app.usage.SocialUsageTracker.friendlyAppName("com.zhiliaoapp.musically"))
    }

    @Test
    fun adaptiveChallengeDetailDecodesMostLeastAndAppUsageFields() {
        val json = Json { ignoreUnknownKeys = true }
        val payload = """
            {
              "challenge": {
                "id": 42,
                "title": "Social Media Detox",
                "habitType": "QUIT",
                "trackingType": "APP_USAGE",
                "scoringMode": "LEAST_WINS",
                "verificationSource": "APP_USAGE",
                "maxAllowedValue": 60,
                "resetCadence": "WEEKLY",
                "specialKey": "SOCIAL_MEDIA_DETOX",
                "specialMonth": "2026-12",
                "trackedPackages": ["com.instagram.android", "com.zhiliaoapp.musically"]
              },
              "myProgress": {
                "position": 1,
                "userId": 7,
                "displayName": "Dali",
                "todayCompleted": true,
                "todayMetricValue": 24,
                "todayVerifiedSource": "ANDROID_USAGE_STATS"
              },
              "leaderboard": [],
              "todayRace": [],
              "recentAwards": [
                {
                  "id": 1,
                  "challengeId": 42,
                  "userId": 7,
                  "displayName": "Dali",
                  "periodKey": "2026-W51",
                  "challengeTitle": "Social Media Detox",
                  "rankPosition": 1,
                  "points": 50
                }
              ]
            }
        """.trimIndent()
        val parsed = json.decodeFromString<ChallengeDetailResponse>(payload)
        assertEquals("APP_USAGE", parsed.challenge.trackingType)
        assertEquals("LEAST_WINS", parsed.challenge.scoringMode)
        assertEquals(60, parsed.challenge.maxAllowedValue)
        assertEquals("WEEKLY", parsed.challenge.resetCadence)
        assertEquals("SOCIAL_MEDIA_DETOX", parsed.challenge.specialKey)
        assertEquals(2, parsed.challenge.trackedPackages.size)
        assertEquals(24, parsed.myProgress?.todayMetricValue)
        assertEquals(1, parsed.recentAwards.size)
        assertEquals("2026-W51", parsed.recentAwards.first().periodKey)
    }

    @Test
    fun socialUsageComputationHandlesMultiActivityStopScreenOffAndMidnight() {
        val ig = "com.instagram.android"
        val tt = "com.zhiliaoapp.musically"
        val tracked = setOf(ig, tt)
        val midnight = 1_000_000_000L
        val min = 60_000L

        // 1. Delayed ACTIVITY_STOPPED from Activity A must NOT kill newly resumed Activity B
        val multiActivityEvents = listOf(
            com.daymark.app.usage.UsageEventRecord(ig, "MainActivity", com.daymark.app.usage.SocialUsageTracker.EVENT_ACTIVITY_RESUMED, midnight + 1 * min),
            com.daymark.app.usage.UsageEventRecord(ig, "MainActivity", com.daymark.app.usage.SocialUsageTracker.EVENT_ACTIVITY_PAUSED, midnight + 2 * min),
            com.daymark.app.usage.UsageEventRecord(ig, "ReelsActivity", com.daymark.app.usage.SocialUsageTracker.EVENT_ACTIVITY_RESUMED, midnight + 2 * min + 100L),
            com.daymark.app.usage.UsageEventRecord(ig, "MainActivity", com.daymark.app.usage.SocialUsageTracker.EVENT_ACTIVITY_STOPPED, midnight + 2 * min + 600L),
            com.daymark.app.usage.UsageEventRecord(ig, "ReelsActivity", com.daymark.app.usage.SocialUsageTracker.EVENT_ACTIVITY_PAUSED, midnight + 12 * min)
        )
        val multiRes = com.daymark.app.usage.SocialUsageTracker.computePackageForegroundMillis(
            events = multiActivityEvents,
            trackedPackages = tracked,
            windowStartMs = midnight,
            windowEndMs = midnight + 60 * min
        )
        // 1m + (10m - 0.1s) = 10m 59.9s
        assertEquals(11 * min - 100L, multiRes[ig])

        // 2. SCREEN_NON_INTERACTIVE / KEYGUARD_SHOWN closes open session so screen-off hours are NEVER counted
        val screenOffEvents = listOf(
            com.daymark.app.usage.UsageEventRecord(tt, "MainActivity", com.daymark.app.usage.SocialUsageTracker.EVENT_ACTIVITY_RESUMED, midnight + 10 * min),
            com.daymark.app.usage.UsageEventRecord("android", null, com.daymark.app.usage.SocialUsageTracker.EVENT_SCREEN_NON_INTERACTIVE, midnight + 15 * min)
        )
        val screenOffRes = com.daymark.app.usage.SocialUsageTracker.computePackageForegroundMillis(
            events = screenOffEvents,
            trackedPackages = tracked,
            windowStartMs = midnight,
            windowEndMs = midnight + 180 * min
        )
        assertEquals(5 * min, screenOffRes[tt])

        // 3. Switching to another app (e.g. DayMark) when ACTIVITY_PAUSED was missed closes the tracked app
        val missedPauseEvents = listOf(
            com.daymark.app.usage.UsageEventRecord(ig, "MainActivity", com.daymark.app.usage.SocialUsageTracker.EVENT_ACTIVITY_RESUMED, midnight + 20 * min),
            com.daymark.app.usage.UsageEventRecord("com.daymark.app", "MainActivity", com.daymark.app.usage.SocialUsageTracker.EVENT_ACTIVITY_RESUMED, midnight + 27 * min)
        )
        val missedPauseRes = com.daymark.app.usage.SocialUsageTracker.computePackageForegroundMillis(
            events = missedPauseEvents,
            trackedPackages = tracked,
            windowStartMs = midnight,
            windowEndMs = midnight + 120 * min
        )
        assertEquals(7 * min, missedPauseRes[ig])

        // 4. Session starting before midnight and ending after midnight is clamped strictly to today
        val crossMidnightEvents = listOf(
            com.daymark.app.usage.UsageEventRecord(ig, "MainActivity", com.daymark.app.usage.SocialUsageTracker.EVENT_ACTIVITY_RESUMED, midnight - 20 * min),
            com.daymark.app.usage.UsageEventRecord(ig, "MainActivity", com.daymark.app.usage.SocialUsageTracker.EVENT_ACTIVITY_PAUSED, midnight + 15 * min)
        )
        val todayCrossRes = com.daymark.app.usage.SocialUsageTracker.computePackageForegroundMillis(
            events = crossMidnightEvents,
            trackedPackages = tracked,
            windowStartMs = midnight,
            windowEndMs = midnight + 60 * min
        )
        assertEquals(15 * min, todayCrossRes[ig])

        // 5. Overlapping activities in the same package are merged without double-counting
        val overlapEvents = listOf(
            com.daymark.app.usage.UsageEventRecord(ig, "ActivityA", com.daymark.app.usage.SocialUsageTracker.EVENT_ACTIVITY_RESUMED, midnight + 5 * min),
            com.daymark.app.usage.UsageEventRecord(ig, "ActivityB", com.daymark.app.usage.SocialUsageTracker.EVENT_ACTIVITY_RESUMED, midnight + 8 * min),
            com.daymark.app.usage.UsageEventRecord(ig, "ActivityA", com.daymark.app.usage.SocialUsageTracker.EVENT_ACTIVITY_PAUSED, midnight + 10 * min),
            com.daymark.app.usage.UsageEventRecord(ig, "ActivityB", com.daymark.app.usage.SocialUsageTracker.EVENT_ACTIVITY_PAUSED, midnight + 15 * min)
        )
        val overlapRes = com.daymark.app.usage.SocialUsageTracker.computePackageForegroundMillis(
            events = overlapEvents,
            trackedPackages = tracked,
            windowStartMs = midnight,
            windowEndMs = midnight + 60 * min
        )
        assertEquals(10 * min, overlapRes[ig])
    }

    @Test
    fun tiedMostWinsLeaderboardDecodesTodayTiedAndStepDownPoints() {
        val json = Json { ignoreUnknownKeys = true }
        val payload = """
            {
              "challenge": {
                "id": 99,
                "title": "Most Push-Ups",
                "trackingType": "COUNT",
                "scoringMode": "MOST_WINS",
                "targetCount": 1,
                "countUnit": "reps"
              },
              "myProgress": {
                "position": 1,
                "userId": 1,
                "displayName": "Alice",
                "totalPoints": 7,
                "todayCompleted": true,
                "todayRank": 1,
                "todayTied": true,
                "todayPoints": 7,
                "todayMetricValue": 100
              },
              "leaderboard": [
                {
                  "position": 1,
                  "userId": 1,
                  "displayName": "Alice",
                  "totalPoints": 7,
                  "todayCompleted": true,
                  "todayRank": 1,
                  "todayTied": true,
                  "todayPoints": 7,
                  "todayMetricValue": 100
                },
                {
                  "position": 2,
                  "userId": 2,
                  "displayName": "Bob",
                  "totalPoints": 7,
                  "todayCompleted": true,
                  "todayRank": 1,
                  "todayTied": true,
                  "todayPoints": 7,
                  "todayMetricValue": 100
                }
              ],
              "todayRace": [
                {
                  "position": 1,
                  "userId": 1,
                  "displayName": "Alice",
                  "todayCompleted": true,
                  "todayRank": 1,
                  "todayTied": true,
                  "todayPoints": 7,
                  "todayMetricValue": 100
                },
                {
                  "position": 2,
                  "userId": 2,
                  "displayName": "Bob",
                  "todayCompleted": true,
                  "todayRank": 1,
                  "todayTied": true,
                  "todayPoints": 7,
                  "todayMetricValue": 100
                }
              ]
            }
        """.trimIndent()
        val parsed = json.decodeFromString<ChallengeDetailResponse>(payload)
        assertEquals("MOST_WINS", parsed.challenge.scoringMode)
        assertEquals(1, parsed.challenge.targetCount)
        assertTrue(parsed.myProgress?.todayTied == true)
        assertEquals(7, parsed.myProgress?.todayPoints)
        assertEquals(2, parsed.todayRace.size)
        assertTrue(parsed.todayRace.all { it.todayTied && it.todayRank == 1 && it.todayPoints == 7 })
    }
}
