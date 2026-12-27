package com.daymark.app.data.remote

import com.daymark.app.data.model.CategoryEntity
import com.daymark.app.data.model.HabitEntity
import com.daymark.app.data.model.HabitLogEntity
import com.daymark.app.data.model.NotificationStyle
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

@Serializable
data class ApiErrorEnvelope(
    val error: ApiErrorDetail? = null
)

@Serializable
data class ApiErrorDetail(
    val code: String = "UNKNOWN",
    val message: String = "Something went wrong."
)

@Serializable
data class UserDto(
    val id: Long = 0L,
    val email: String = "",
    val username: String? = null,
    val displayName: String = "",
    val friendCode: String = "",
    val inviteUrl: String = "",
    val notificationStyle: String = NotificationStyle.MALE.name,
    val referralPoints: Int = 0,
    val hasClaimedReferral: Boolean = false,
    val profileCompleted: Boolean = false,
    val isAdmin: Boolean = false,
    val isSuspended: Boolean = false
) {
    fun styleEnum(): NotificationStyle =
        NotificationStyle.entries.firstOrNull { it.name.equals(notificationStyle, ignoreCase = true) }
            ?: NotificationStyle.MALE
}

@Serializable
data class AuthResponse(
    val accessToken: String,
    val refreshToken: String,
    val user: UserDto
)

@Serializable
data class RefreshResponse(
    val accessToken: String,
    val refreshToken: String
)

@Serializable
data class UserEnvelope(
    val user: UserDto
)

@Serializable
data class EmailAuthRequest(
    val email: String,
    val password: String
)

@Serializable
data class GoogleAuthRequest(
    val idToken: String
)

@Serializable
data class RefreshRequest(
    val refreshToken: String
)

@Serializable
data class ProfileSetupRequest(
    val displayName: String,
    val username: String,
    val notificationStyle: String
)

@Serializable
data class ProfileUpdateRequest(
    val displayName: String? = null,
    val notificationStyle: String? = null
)

@Serializable
data class DeviceTokenRequest(
    val fcmToken: String
)

// --- Sync DTOs (strictly NO 'note' field anywhere) ---

@Serializable
data class SyncCategoryPayload(
    val serverId: Long = 0L,
    val clientUuid: String,
    val name: String,
    val colorHex: Long = 0xFFFFD600L,
    val iconKey: String = "category",
    val sortOrder: Int = 0,
    val updatedAtMillis: Long = 0L
)

fun CategoryEntity.toSyncPayload(): SyncCategoryPayload = SyncCategoryPayload(
    clientUuid = clientUuid,
    name = name,
    colorHex = colorHex,
    iconKey = iconKey,
    sortOrder = sortOrder,
    updatedAtMillis = updatedAtMillis
)

@Serializable
data class SyncHabitPayload(
    val serverId: Long = 0L,
    val clientUuid: String,
    val categoryClientUuid: String? = null,
    val title: String,
    val description: String = "",
    val colorHex: Long = 0xFFFFD600L,
    val iconKey: String = "sun",
    val type: String = "BUILD",
    val frequencyType: String = "EVERYDAY",
    val frequencyDaysCsv: String = "",
    val targetDaysPerPeriod: Int = 3,
    val periodUnit: String = "WEEK",
    val trackingType: String = "TICK",
    val targetCount: Int = 1,
    val countUnit: String = "",
    val checklistItemsJson: String = "[]",
    val timerTargetMinutes: Int = 15,
    val timeOfDay: String = "ANYTIME",
    val isArchived: Boolean = false,
    val createdDateEpochDay: Long = 0L,
    val updatedAtMillis: Long = 0L
)

@Serializable
data class SyncLogPayload(
    val habitClientUuid: String,
    val epochDay: Long,
    val completedCount: Int = 0,
    val isCompleted: Boolean = false,
    val completedChecklistJson: String = "[]",
    val isFrozen: Boolean = false,
    val timerSecondsSpent: Int = 0,
    val updatedAtMillis: Long = 0L
)

fun HabitEntity.toSyncPayload(categoryUuidById: Map<Long, String> = emptyMap()): SyncHabitPayload = SyncHabitPayload(
    clientUuid = clientUuid,
    categoryClientUuid = categoryId?.let { categoryUuidById[it] },
    title = title,
    description = description,
    colorHex = colorHex,
    iconKey = iconKey,
    type = type,
    frequencyType = frequencyType,
    frequencyDaysCsv = frequencyDaysCsv,
    targetDaysPerPeriod = targetDaysPerPeriod,
    periodUnit = periodUnit,
    trackingType = trackingType,
    targetCount = targetCount,
    countUnit = countUnit,
    checklistItemsJson = checklistItemsJson,
    timerTargetMinutes = timerTargetMinutes,
    timeOfDay = timeOfDay,
    isArchived = isArchived,
    createdDateEpochDay = createdDateEpochDay,
    updatedAtMillis = updatedAtMillis
)

/**
 * Intentionally omits [HabitLogEntity.note] so personal daily notes never leave the device.
 */
fun HabitLogEntity.toSyncPayload(habitClientUuid: String): SyncLogPayload = SyncLogPayload(
    habitClientUuid = habitClientUuid,
    epochDay = epochDay,
    completedCount = completedCount,
    isCompleted = isCompleted,
    completedChecklistJson = completedChecklistJson,
    isFrozen = isFrozen,
    timerSecondsSpent = timerSecondsSpent,
    updatedAtMillis = updatedAtMillis
)

@Serializable
data class SyncPushRequest(
    val categories: List<SyncCategoryPayload> = emptyList(),
    val deletedCategoryUuids: List<String> = emptyList(),
    val habits: List<SyncHabitPayload>,
    val logs: List<SyncLogPayload>,
    val deletedHabitUuids: List<String> = emptyList()
)

@Serializable
data class SyncPushResponse(
    val serverTimeMillis: Long = 0L,
    val syncedLogCount: Int = 0
)

@Serializable
data class SyncPullResponse(
    val serverTimeMillis: Long = 0L,
    val categories: List<SyncCategoryPayload> = emptyList(),
    val habits: List<SyncHabitPayload> = emptyList(),
    val logs: List<SyncLogPayload> = emptyList()
)

// --- Friends & Per-Friend Privacy ---

@Serializable
data class FriendItemDto(
    val friendshipId: Long = 0L,
    val userId: Long,
    val username: String? = null,
    val displayName: String = "",
    val friendCode: String = "",
    val notificationStyle: String = "MALE",
    val lastActiveAt: String = "",
    val sharedByMeCount: Int = 0,
    val sharedWithMeCount: Int = 0
)

@Serializable
data class FriendRequestDto(
    val requestId: Long,
    val userId: Long,
    val username: String? = null,
    val displayName: String = "",
    val friendCode: String = "",
    val createdAt: String = ""
)

@Serializable
data class FriendsListResponse(
    val friends: List<FriendItemDto> = emptyList(),
    val incomingRequests: List<FriendRequestDto> = emptyList(),
    val outgoingRequests: List<FriendRequestDto> = emptyList()
)

@Serializable
data class UserSearchHitDto(
    val userId: Long,
    val username: String? = null,
    val displayName: String = "",
    val friendCode: String = ""
)

@Serializable
data class UserSearchResponse(
    val users: List<UserSearchHitDto> = emptyList()
)

@Serializable
data class SendFriendRequestBody(
    val targetUserId: Long? = null,
    val username: String? = null,
    val friendCode: String? = null
)

@Serializable
data class HabitPrivacyItemDto(
    val habitId: Long,
    val title: String,
    val iconKey: String = "sun",
    val colorHex: Long = 0xFFFFD600L,
    val canView: Boolean = false
)

@Serializable
data class FriendPrivacyResponse(
    val habits: List<HabitPrivacyItemDto> = emptyList()
)

@Serializable
data class UpdatePrivacyRequest(
    val habitId: Long? = null,
    val canView: Boolean? = null,
    val setAll: Boolean? = null
)

@Serializable
data class FriendHabitLogDto(
    val epochDay: Long,
    val isCompleted: Boolean = false,
    val isFrozen: Boolean = false,
    val completedCount: Int = 0
)

@Serializable
data class FriendSharedHabitDto(
    val habitId: Long,
    val title: String,
    val iconKey: String = "sun",
    val colorHex: Long = 0xFFFFD600L,
    val type: String = "BUILD",
    val trackingType: String = "TICK",
    val targetCount: Int = 1,
    val countUnit: String = "",
    val frequencyType: String = "EVERYDAY",
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val totalCompleted: Int = 0,
    val completionRate: Double = 0.0,
    val completedToday: Boolean = false,
    val recentLogs: List<FriendHabitLogDto> = emptyList()
)

@Serializable
data class FriendProfileHeaderDto(
    val userId: Long,
    val username: String? = null,
    val displayName: String = "",
    val friendCode: String = "",
    val referralPoints: Int = 0,
    val lastActiveAt: String = ""
)

@Serializable
data class ChallengeAwardDto(
    val id: Long = 0L,
    val challengeId: Long = 0L,
    val userId: Long = 0L,
    val displayName: String = "",
    val username: String? = null,
    val periodKey: String = "",
    val challengeTitle: String = "",
    val rankPosition: Int = 1,
    val points: Int = 0,
    val createdAt: String = ""
)

@Serializable
data class ProfileAwardsResponse(
    val awards: List<ChallengeAwardDto> = emptyList(),
    val referralPoints: Int = 0,
    val referredCount: Int = 0
)

@Serializable
data class ClaimReferralRequest(
    val friendCode: String
)

@Serializable
data class ClaimReferralResponse(
    val ok: Boolean = true,
    val inviterName: String = "",
    val inviterPointsAwarded: Int = 25,
    val yourBonusPoints: Int = 10,
    val user: UserDto? = null
)

@Serializable
data class FriendProfileResponse(
    val friend: FriendProfileHeaderDto,
    val sharedHabits: List<FriendSharedHabitDto> = emptyList(),
    val awards: List<ChallengeAwardDto> = emptyList()
)

// --- Challenges & Leaderboards ---

@Serializable
data class ChallengeSummaryDto(
    val id: Long,
    val title: String,
    val iconKey: String = "trophy",
    val colorHex: Long = 0xFFFFD600L,
    val habitType: String = "BUILD",
    val trackingType: String = "TICK",
    val targetCount: Int = 1,
    val maxAllowedValue: Int? = null,
    val countUnit: String = "",
    val timerTargetMinutes: Int = 15,
    val durationType: String = "ONGOING",
    val resetCadence: String = "NONE",
    val scoringMode: String = "SPEED",
    val verificationSource: String = "MANUAL",
    val specialKey: String? = null,
    val specialMonth: String? = null,
    val startEpochDay: Long = 0L,
    val endEpochDay: Long? = null,
    val serverTodayEpochDay: Long = 0L,
    val checkinOpenMinute: Int? = null,
    val checkinCloseMinute: Int? = null,
    val checkinWindowLabel: String = "All day",
    val isCheckinOpenNow: Boolean = true,
    val status: String = "ACTIVE",
    val inviteCode: String = "",
    val inviteUrl: String = "",
    val creatorName: String = "",
    val memberCount: Int = 1,
    val myPoints: Int = 0,
    val myRank: Int = 0,
    val todayCompleted: Boolean = false,
    val todayRank: Int? = null,
    val leaderName: String = "",
    val leaderPoints: Int = 0,
    val allowFreeze: Boolean = false
)

@Serializable
data class MonthlySpecialDto(
    val specialKey: String = "SOCIAL_MEDIA_DETOX",
    val specialMonth: String = "",
    val monthLabel: String = "",
    val badge: String = "NEW SPECIAL MODE",
    val isPermanent: Boolean = true,
    val title: String = "Social Media Detox",
    val subtitle: String = "Instagram & TikTok · Least Time Wins",
    val description: String = "",
    val habitType: String = "QUIT",
    val trackingType: String = "APP_USAGE",
    val scoringMode: String = "LEAST_WINS",
    val verificationSource: String = "APP_USAGE",
    val defaultMaxAllowedMinutes: Int = 60,
    val limitPresetsMinutes: List<Int> = listOf(30, 45, 60, 90, 120),
    val trackedPackages: List<String> = emptyList(),
    val trackedAppNames: List<String> = listOf("Instagram", "TikTok"),
    val iconKey: String = "phone",
    val colorHex: Long = 0xFFFF4081L,
    val durationType: String = "FIXED",
    val defaultDurationDays: Int = 30,
    val resetCadence: String = "WEEKLY",
    val rulesSummary: List<String> = emptyList(),
    val nextMonthTeaser: String = ""
)

@Serializable
data class AiChallengeDesignRequest(
    val prompt: String
)

@Serializable
data class AiChallengeBlueprintDto(
    val title: String = "",
    val description: String = "",
    val habitType: String = "BUILD",
    val trackingType: String = "TICK",
    val scoringMode: String = "SPEED",
    val targetCount: Int = 1,
    val maxAllowedValue: Int? = null,
    val countUnit: String = "",
    val timerTargetMinutes: Int = 15,
    val checklistItems: List<String> = emptyList(),
    val verificationSource: String = "MANUAL",
    val trackedPackages: List<String> = emptyList(),
    val durationType: String = "ONGOING",
    val durationDays: Int? = null,
    val resetCadence: String = "NONE",
    val checkinOpenMinute: Int? = null,
    val checkinCloseMinute: Int? = null,
    val iconKey: String = "trophy",
    val colorHex: Long = 0xFFFFD600L
)

@Serializable
data class AiChallengeDesignResponse(
    val blueprint: AiChallengeBlueprintDto,
    val poweredBy: String = "smart_engine",
    val reasoning: String = ""
)

@Serializable
data class ChallengesListResponse(
    val active: List<ChallengeSummaryDto> = emptyList(),
    val completed: List<ChallengeSummaryDto> = emptyList(),
    val invites: List<ChallengeSummaryDto> = emptyList(),
    val monthlySpecial: MonthlySpecialDto? = null,
    val specialModes: List<MonthlySpecialDto> = emptyList()
)

@Serializable
data class CreateChallengeRequest(
    val title: String,
    val description: String = "",
    val iconKey: String = "trophy",
    val colorHex: Long = 0xFFFFD600L,
    val habitType: String = "BUILD",
    val trackingType: String = "TICK",
    val targetCount: Int = 1,
    val maxAllowedValue: Int? = null,
    val countUnit: String = "",
    val timerTargetMinutes: Int = 15,
    val checklistItemsJson: String = "[]",
    val frequencyType: String = "EVERYDAY",
    val frequencyDaysCsv: String = "",
    val targetDaysPerPeriod: Int = 3,
    val periodUnit: String = "WEEK",
    val durationType: String = "ONGOING",
    val durationDays: Int? = null,
    val resetCadence: String = "NONE",
    val scoringMode: String = "SPEED",
    val verificationSource: String = "MANUAL",
    val trackedPackages: List<String> = emptyList(),
    val specialMonth: String? = null,
    val specialKey: String? = null,
    val aiPrompt: String = "",
    val timezone: String = "UTC",
    val checkinOpenMinute: Int? = null,
    val checkinCloseMinute: Int? = null,
    val inviteFriendIds: List<Long> = emptyList()
)

data class UpdateChallengeRequest(
    val description: String = "",
    val iconKey: String = "trophy",
    val colorHex: Long = 0xFFFFD600L,
    val habitType: String? = null,
    val trackingType: String? = null,
    val scoringMode: String? = null,
    val targetCount: Int? = null,
    val maxAllowedValue: Int? = null,
    val includeMaxAllowedValue: Boolean = false,
    val countUnit: String? = null,
    val timerTargetMinutes: Int? = null,
    val checklistItemsJson: String? = null,
    val trackedPackages: List<String>? = null,
    val frequencyType: String? = null,
    val frequencyDaysCsv: String? = null,
    val durationType: String? = null,
    val resetCadence: String? = null,
    val checkinOpenMinute: Int? = null,
    val checkinCloseMinute: Int? = null,
    val endEpochDay: Long? = null
) {
    fun toPatchJson(): String = buildJsonObject {
        put("description", description)
        put("iconKey", iconKey)
        put("colorHex", colorHex)
        habitType?.let { put("habitType", it) }
        trackingType?.let { put("trackingType", it) }
        scoringMode?.let { put("scoringMode", it) }
        targetCount?.let { put("targetCount", it) }
        if (includeMaxAllowedValue || maxAllowedValue != null) {
            put("maxAllowedValue", maxAllowedValue?.let { JsonPrimitive(it) } ?: JsonNull)
        }
        countUnit?.let { put("countUnit", it) }
        timerTargetMinutes?.let { put("timerTargetMinutes", it) }
        checklistItemsJson?.let { put("checklistItemsJson", it) }
        trackedPackages?.let { list ->
            putJsonArray("trackedPackages") {
                list.forEach { add(it) }
            }
        }
        frequencyType?.let { put("frequencyType", it) }
        frequencyDaysCsv?.let { put("frequencyDaysCsv", it) }
        durationType?.let { put("durationType", it) }
        resetCadence?.let { put("resetCadence", it) }
        put("checkinOpenMinute", checkinOpenMinute?.let { JsonPrimitive(it) } ?: JsonNull)
        put("checkinCloseMinute", checkinCloseMinute?.let { JsonPrimitive(it) } ?: JsonNull)
        if (endEpochDay != null) {
            put("endEpochDay", endEpochDay)
        }
    }.toString()
}

object ChallengeWindowFormat {
    fun formatMinute(minute: Int): String {
        val clamped = minute.coerceIn(0, 1439)
        return "%02d:%02d".format(clamped / 60, clamped % 60)
    }

    fun label(open: Int?, close: Int?): String = when {
        open == null -> "All day"
        close == null -> "From ${formatMinute(open)}"
        else -> "${formatMinute(open)}–${formatMinute(close)}"
    }
}

@Serializable
data class ChallengeRespondRequest(
    val action: String // "ACCEPT" or "DECLINE"
)

@Serializable
data class InviteChallengeFriendsRequest(
    val friendIds: List<Long>
)

@Serializable
data class InviteChallengeResponse(
    val invitedCount: Int = 0,
    val detail: ChallengeDetailResponse
)

@Serializable
data class ChallengeProgressRequest(
    val epochDay: Long,
    val completedCount: Int = 0,
    val completedChecklistJson: String = "[]",
    val timerSecondsSpent: Int = 0,
    val metricValue: Int? = null,
    val isCompleted: Boolean = false,
    val isFrozen: Boolean = false,
    val verifiedSource: String = "MANUAL",
    val usageBreakdownJson: String? = null,
    val isAutoSync: Boolean = false
)

@Serializable
data class ChallengeMetaDto(
    val id: Long,
    val creatorId: Long = 0L,
    val creatorName: String = "",
    val title: String,
    val description: String = "",
    val iconKey: String = "trophy",
    val colorHex: Long = 0xFFFFD600L,
    val habitType: String = "BUILD",
    val trackingType: String = "TICK",
    val targetCount: Int = 1,
    val maxAllowedValue: Int? = null,
    val countUnit: String = "",
    val timerTargetMinutes: Int = 15,
    val checklistItemsJson: String = "[]",
    val frequencyType: String = "EVERYDAY",
    val frequencyDaysCsv: String = "",
    val targetDaysPerPeriod: Int = 3,
    val periodUnit: String = "WEEK",
    val durationType: String = "ONGOING",
    val resetCadence: String = "NONE",
    val scoringMode: String = "SPEED",
    val verificationSource: String = "MANUAL",
    val trackedPackages: List<String> = emptyList(),
    val specialMonth: String? = null,
    val specialKey: String? = null,
    val startEpochDay: Long = 0L,
    val endEpochDay: Long? = null,
    val timezone: String = "UTC",
    val checkinOpenMinute: Int? = null,
    val checkinCloseMinute: Int? = null,
    val isCheckinOpenNow: Boolean = true,
    val checkinWindowLabel: String = "All day",
    val serverTodayEpochDay: Long = 0L,
    val status: String = "ACTIVE",
    val inviteCode: String = "",
    val inviteUrl: String = "",
    val allowFreeze: Boolean = false,
    val winnerUserIds: List<Long> = emptyList()
)

@Serializable
data class LeaderboardEntryDto(
    val position: Int,
    val userId: Long,
    val username: String? = null,
    val displayName: String = "",
    val totalPoints: Int = 0,
    val currentStreak: Int = 0,
    val isWinner: Boolean = false,
    val todayCompleted: Boolean = false,
    val todaySynced: Boolean = false,
    val todayRank: Int? = null,
    val todayTied: Boolean = false,
    val todayPoints: Int = 0,
    val todayCheckedInAt: String? = null,
    val todayCount: Int = 0,
    val todayChecklistJson: String = "[]",
    val todayTimerSeconds: Int = 0,
    val todayMetricValue: Int = 0,
    val todayVerifiedSource: String = "MANUAL",
    val todayUsageBreakdownJson: String? = null,
    val suspendedUntil: String? = null,
    val suspensionReason: String = ""
)

@Serializable
data class FinalizedDayResultDto(
    val userId: Long,
    val displayName: String = "",
    val username: String? = null,
    val metricValue: Int = 0,
    val isWinner: Boolean = false,
    val rank: Int? = null,
    val pointsAwarded: Int = 0,
    val usageBreakdownJson: String? = null
)

@Serializable
data class ChallengeDetailResponse(
    val challenge: ChallengeMetaDto,
    val myProgress: LeaderboardEntryDto? = null,
    val leaderboard: List<LeaderboardEntryDto> = emptyList(),
    val todayRace: List<LeaderboardEntryDto> = emptyList(),
    val recentAwards: List<ChallengeAwardDto> = emptyList(),
    val latestFinalizedEpochDay: Long? = null,
    val latestFinalizedResults: List<FinalizedDayResultDto> = emptyList()
)

// --- Telemetry, Crash Reporting, Feedback & Public Roadmap ---

@Serializable
data class TelemetryPingRequest(
    val appVersion: String,
    val osVersion: String,
    val deviceBrand: String,
    val deviceModel: String,
    val layoutMode: String,
    val habitCount: Int,
    val buildCount: Int,
    val quitCount: Int,
    val tickCount: Int,
    val countTypeCount: Int,
    val timerCount: Int,
    val checklistCount: Int,
    val everydayCount: Int,
    val weeklyCount: Int,
    val monthlyCount: Int,
    val xdaysCount: Int,
    val remindersEnabledCount: Int,
    val appLockEnabled: Boolean,
    val widgetsCount: Int,
    val freezesUsedTotal: Int,
    val focusSessionsTotal: Int,
    val notifPermissionGranted: Boolean
)

@Serializable
data class CrashReportRequest(
    val appVersion: String,
    val osVersion: String,
    val deviceModel: String,
    val exceptionType: String,
    val message: String,
    val stackTrace: String
)

@Serializable
data class FeedbackSubmitRequest(
    val category: String,
    val message: String,
    val showUsernamePublicly: Boolean = false,
    val metadata: Map<String, String> = emptyMap()
)

@Serializable
data class RoadmapItemDto(
    val id: Long,
    val category: String = "IDEA",
    val title: String = "",
    val description: String = "",
    val status: String = "PLANNED",
    val adminNote: String = "",
    val authorHandle: String? = null,
    val voteCount: Int = 0,
    val hasVoted: Boolean = false,
    val createdAt: String = ""
)

@Serializable
data class RoadmapResponse(
    val items: List<RoadmapItemDto> = emptyList()
)

@Serializable
data class RoadmapVoteResponse(
    val id: Long,
    val hasVoted: Boolean,
    val voteCount: Int
)
