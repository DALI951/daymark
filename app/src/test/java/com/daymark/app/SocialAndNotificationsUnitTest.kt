package com.daymark.app

import com.daymark.app.data.model.HabitLogEntity
import com.daymark.app.data.model.NotificationStyle
import com.daymark.app.data.remote.SyncLogPayload
import com.daymark.app.data.remote.SyncPushRequest
import com.daymark.app.data.remote.toSyncPayload
import com.daymark.app.reminders.GenderedNotificationCopy
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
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
}
