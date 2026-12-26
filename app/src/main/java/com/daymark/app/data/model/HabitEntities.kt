package com.daymark.app.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val colorHex: Long = 0xFFFFD600L,
    val iconKey: String = "category",
    val sortOrder: Int = 0,
    val clientUuid: String = java.util.UUID.randomUUID().toString(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "habits",
    indices = [Index(value = ["categoryId"])]
)
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val description: String = "",
    val colorHex: Long = 0xFFFFD600L,
    val iconKey: String = "sun",
    val type: String = HabitType.BUILD.name,
    val frequencyType: String = FrequencyType.EVERYDAY.name,
    val frequencyDaysCsv: String = "",
    val targetDaysPerPeriod: Int = 3,
    val periodUnit: String = PeriodUnit.WEEK.name,
    val trackingType: String = TrackingType.TICK.name,
    val targetCount: Int = 1,
    val countUnit: String = "",
    val checklistItemsJson: String = "[]",
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val categoryId: Long? = null,
    val showStreaksOnTimeline: Boolean = true,
    val sortOrder: Int = 0,
    val isArchived: Boolean = false,
    val createdDateEpochDay: Long = LocalDate.now().toEpochDay(),
    val timeOfDay: String = TimeOfDay.ANYTIME.name,
    val cueTrigger: String = "",
    val timerTargetMinutes: Int = 15,
    val quitStartEpochMillis: Long = 0L,
    val identityStatement: String = "",
    val microVersion: String = "",
    val scheduledHour: Int = -1,
    val clientUuid: String = java.util.UUID.randomUUID().toString(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun habitTypeEnum(): HabitType =
        HabitType.entries.firstOrNull { it.name == type } ?: HabitType.BUILD

    fun frequencyTypeEnum(): FrequencyType =
        FrequencyType.entries.firstOrNull { it.name == frequencyType } ?: FrequencyType.EVERYDAY

    fun periodUnitEnum(): PeriodUnit =
        PeriodUnit.entries.firstOrNull { it.name == periodUnit } ?: PeriodUnit.WEEK

    fun trackingTypeEnum(): TrackingType =
        TrackingType.entries.firstOrNull { it.name == trackingType } ?: TrackingType.TICK

    fun timeOfDayEnum(): TimeOfDay =
        TimeOfDay.entries.firstOrNull { it.name == timeOfDay } ?: TimeOfDay.ANYTIME

    fun selectedDays(): Set<Int> =
        frequencyDaysCsv.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()

    fun checklistItems(): List<String> = runCatching {
        Json.decodeFromString<List<String>>(checklistItemsJson)
    }.getOrDefault(emptyList())

    companion object {
        fun encodeChecklist(items: List<String>): String =
            Json.encodeToString(items.map { it.trim() }.filter { it.isNotEmpty() })
    }
}

@Entity(
    tableName = "habit_logs",
    primaryKeys = ["habitId", "epochDay"],
    indices = [Index(value = ["habitId"]), Index(value = ["epochDay"])]
)
data class HabitLogEntity(
    val habitId: Long,
    val epochDay: Long,
    val completedCount: Int = 0,
    val isCompleted: Boolean = false,
    val completedChecklistJson: String = "[]",
    val note: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val isFrozen: Boolean = false,
    val timerSecondsSpent: Int = 0,
    val isMicroWin: Boolean = false
) {
    fun completedChecklistIndices(): Set<Int> = runCatching {
        Json.decodeFromString<List<Int>>(completedChecklistJson).toSet()
    }.getOrDefault(emptySet())

    companion object {
        fun encodeCompletedIndices(indices: Set<Int>): String =
            Json.encodeToString(indices.sorted())
    }
}

@Entity(tableName = "daily_checkins")
data class DailyCheckInEntity(
    @PrimaryKey val epochDay: Long,
    val moodScore: Int = 3,
    val energyScore: Int = 3,
    val frictionTag: String = "",
    val reflection: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)
