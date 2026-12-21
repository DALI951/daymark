package com.daymark.app.data.remote

import com.daymark.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class ApiException(
    val httpCode: Int,
    val errorCode: String,
    override val message: String
) : Exception(message)

class DayMarkApiClient(
    private val sessionStore: AuthSessionStore,
    private val baseUrl: String = BuildConfig.API_BASE_URL
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val refreshMutex = Mutex()

    // --- Auth ---

    suspend fun register(email: String, password: String): AuthResponse =
        request("POST", "/auth/register", json.encodeToString(EmailAuthRequest(email, password)), auth = false)

    suspend fun login(email: String, password: String): AuthResponse =
        request("POST", "/auth/login", json.encodeToString(EmailAuthRequest(email, password)), auth = false)

    suspend fun loginWithGoogle(idToken: String): AuthResponse =
        request("POST", "/auth/google", json.encodeToString(GoogleAuthRequest(idToken)), auth = false)

    suspend fun logout(refreshToken: String) {
        runCatching {
            requestRaw("POST", "/auth/logout", json.encodeToString(RefreshRequest(refreshToken)), auth = false)
        }
    }

    // --- Profile ---

    suspend fun getMe(): UserDto =
        request<UserEnvelope>("GET", "/profile/me").user

    suspend fun completeProfileSetup(displayName: String, username: String, notificationStyle: String): UserDto =
        request<UserEnvelope>(
            "POST",
            "/profile/setup",
            json.encodeToString(ProfileSetupRequest(displayName, username, notificationStyle))
        ).user

    suspend fun updateProfile(displayName: String? = null, notificationStyle: String? = null): UserDto =
        request<UserEnvelope>(
            "PATCH",
            "/profile/me",
            json.encodeToString(ProfileUpdateRequest(displayName, notificationStyle))
        ).user

    suspend fun registerDeviceToken(fcmToken: String) {
        requestRaw("POST", "/profile/device-token", json.encodeToString(DeviceTokenRequest(fcmToken)), auth = true)
    }

    suspend fun deleteMyAccount() {
        requestRaw("DELETE", "/profile/me", null, auth = true)
    }

    suspend fun getMyAwards(): ProfileAwardsResponse =
        request("GET", "/profile/awards")

    suspend fun claimReferralCode(friendCode: String): ClaimReferralResponse =
        request("POST", "/profile/claim-referral", json.encodeToString(ClaimReferralRequest(friendCode)))

    // --- Sync ---

    suspend fun pushSync(req: SyncPushRequest): SyncPushResponse =
        request("POST", "/sync/push", json.encodeToString(req))

    suspend fun pullSync(sinceMillis: Long): SyncPullResponse =
        request("GET", "/sync/pull?since=$sinceMillis")

    // --- Friends & Per-Friend Privacy ---

    suspend fun getFriends(): FriendsListResponse =
        request("GET", "/friends")

    suspend fun searchUsers(query: String): List<UserSearchHitDto> {
        val enc = URLEncoder.encode(query, "UTF-8")
        return request<UserSearchResponse>("GET", "/friends/search?q=$enc").users
    }

    suspend fun sendFriendRequest(targetUserId: Long? = null, username: String? = null, friendCode: String? = null) {
        requestRaw(
            "POST",
            "/friends/request",
            json.encodeToString(SendFriendRequestBody(targetUserId, username, friendCode)),
            auth = true
        )
    }

    suspend fun acceptFriendRequest(requestId: Long) {
        requestRaw("POST", "/friends/requests/$requestId/accept", "{}", auth = true)
    }

    suspend fun declineFriendRequest(requestId: Long) {
        requestRaw("POST", "/friends/requests/$requestId/decline", "{}", auth = true)
    }

    suspend fun unfriend(friendUserId: Long) {
        requestRaw("DELETE", "/friends/$friendUserId", null, auth = true)
    }

    suspend fun getFriendPrivacy(friendUserId: Long): List<HabitPrivacyItemDto> =
        request<FriendPrivacyResponse>("GET", "/friends/$friendUserId/privacy").habits

    suspend fun updateFriendPrivacy(
        friendUserId: Long,
        habitId: Long? = null,
        canView: Boolean? = null,
        setAll: Boolean? = null
    ): List<HabitPrivacyItemDto> =
        request<FriendPrivacyResponse>(
            "PUT",
            "/friends/$friendUserId/privacy",
            json.encodeToString(UpdatePrivacyRequest(habitId, canView, setAll))
        ).habits

    suspend fun getFriendProfile(friendUserId: Long): FriendProfileResponse =
        request("GET", "/friends/$friendUserId/profile")

    // --- Challenges ---

    suspend fun getChallenges(): ChallengesListResponse =
        request("GET", "/challenges")

    suspend fun designChallengeWithAi(prompt: String): AiChallengeDesignResponse =
        request("POST", "/challenges/ai-design", json.encodeToString(AiChallengeDesignRequest(prompt)))

    suspend fun createChallenge(req: CreateChallengeRequest): ChallengeDetailResponse =
        request("POST", "/challenges", json.encodeToString(req))

    suspend fun respondChallenge(challengeId: Long, accept: Boolean) {
        val action = if (accept) "ACCEPT" else "DECLINE"
        requestRaw("POST", "/challenges/$challengeId/respond", json.encodeToString(ChallengeRespondRequest(action)), auth = true)
    }

    suspend fun getChallengeDetail(challengeId: Long): ChallengeDetailResponse =
        request("GET", "/challenges/$challengeId")

    suspend fun updateChallenge(challengeId: Long, req: UpdateChallengeRequest): ChallengeDetailResponse =
        request("PATCH", "/challenges/$challengeId", req.toPatchJson())

    suspend fun inviteFriendsToChallenge(challengeId: Long, friendIds: List<Long>): InviteChallengeResponse =
        request("POST", "/challenges/$challengeId/invite", json.encodeToString(InviteChallengeFriendsRequest(friendIds)))

    suspend fun joinChallengeByCode(code: String): ChallengeDetailResponse =
        request("POST", "/challenges/invite/${URLEncoder.encode(code.trim(), "UTF-8")}/join")

    suspend fun deleteOrLeaveChallenge(challengeId: Long) {
        requestRaw("DELETE", "/challenges/$challengeId", null, auth = true)
    }

    suspend fun postChallengeProgress(challengeId: Long, req: ChallengeProgressRequest): ChallengeDetailResponse =
        request("POST", "/challenges/$challengeId/progress", json.encodeToString(req))

    suspend fun uncheckChallengeToday(challengeId: Long): ChallengeDetailResponse =
        request("DELETE", "/challenges/$challengeId/progress/today")

    suspend fun removeChallengeSubmission(challengeId: Long, targetUserId: Long): ChallengeDetailResponse =
        request("DELETE", "/challenges/$challengeId/checkins/$targetUserId/today")

    // --- Telemetry, Crash Reporting, Feedback & Roadmap ---

    suspend fun sendTelemetryPing(req: TelemetryPingRequest) {
        requestRaw("POST", "/telemetry/ping", json.encodeToString(req), auth = true)
    }

    suspend fun sendCrashReport(req: CrashReportRequest) {
        requestRaw("POST", "/telemetry/crash", json.encodeToString(req), auth = true)
    }

    suspend fun submitFeedback(req: FeedbackSubmitRequest) {
        requestRaw("POST", "/feedback", json.encodeToString(req), auth = true)
    }

    suspend fun fetchRoadmap(): RoadmapResponse =
        request("GET", "/roadmap")

    suspend fun toggleRoadmapVote(feedbackId: Long): RoadmapVoteResponse =
        request("POST", "/roadmap/$feedbackId/vote")

    // --- Core HTTP + Auto Refresh ---

    private suspend inline fun <reified T> request(
        method: String,
        path: String,
        bodyJson: String? = null,
        auth: Boolean = true
    ): T {
        val raw = requestRaw(method, path, bodyJson, auth)
        return json.decodeFromString(raw)
    }

    private suspend fun requestRaw(
        method: String,
        path: String,
        bodyJson: String?,
        auth: Boolean,
        retriedAfterRefresh: Boolean = false
    ): String = withContext(Dispatchers.IO) {
        val session = if (auth) sessionStore.currentSession() else null
        if (auth && session == null) {
            throw ApiException(401, "UNAUTHORIZED", "Please sign in first.")
        }

        val builder = Request.Builder()
            .url("${baseUrl.trimEnd('/')}$path")
            .header("Accept", "application/json")

        if (auth && session != null) {
            builder.header("Authorization", "Bearer ${session.accessToken}")
        }

        val reqBody = bodyJson?.toRequestBody(jsonMediaType)
        when (method) {
            "GET" -> builder.get()
            "DELETE" -> if (reqBody != null) builder.delete(reqBody) else builder.delete()
            "POST" -> builder.post(reqBody ?: "{}".toRequestBody(jsonMediaType))
            "PUT" -> builder.put(reqBody ?: "{}".toRequestBody(jsonMediaType))
            "PATCH" -> builder.patch(reqBody ?: "{}".toRequestBody(jsonMediaType))
            else -> builder.method(method, reqBody)
        }

        val response = try {
            client.newCall(builder.build()).execute()
        } catch (io: IOException) {
            throw ApiException(0, "NETWORK_ERROR", "No internet connection. Check your network and try again.")
        }

        val code = response.code
        val respBody = response.body?.string().orEmpty()
        response.close()

        if (code == 401 && auth && !retriedAfterRefresh && session != null) {
            val refreshed = tryRefreshToken(session.accessToken, session.refreshToken)
            if (refreshed) {
                return@withContext requestRaw(method, path, bodyJson, auth = true, retriedAfterRefresh = true)
            }
        }

        if (code !in 200..299) {
            val err = runCatching { json.decodeFromString<ApiErrorEnvelope>(respBody).error }.getOrNull()
            throw ApiException(
                httpCode = code,
                errorCode = err?.code ?: "HTTP_$code",
                message = err?.message ?: "Request failed ($code)"
            )
        }

        respBody
    }

    private suspend fun tryRefreshToken(failedAccessToken: String, refreshToken: String): Boolean =
        refreshMutex.withLock {
            // If another concurrent request already rotated the token while we waited, reuse it immediately
            val latest = sessionStore.currentSession()
            if (latest != null && latest.accessToken != failedAccessToken && latest.accessToken.isNotBlank()) {
                return@withLock true
            }
            val tokenToUse = latest?.refreshToken?.takeIf { it.isNotBlank() } ?: refreshToken
            runCatching {
                val req = Request.Builder()
                    .url("${baseUrl.trimEnd('/')}/auth/refresh")
                    .post(json.encodeToString(RefreshRequest(tokenToUse)).toRequestBody(jsonMediaType))
                    .build()
                val resp = client.newCall(req).execute()
                val ok = resp.isSuccessful
                val body = resp.body?.string().orEmpty()
                resp.close()
                if (ok) {
                    val parsed = json.decodeFromString<RefreshResponse>(body)
                    sessionStore.updateTokens(parsed.accessToken, parsed.refreshToken)
                    true
                } else {
                    false
                }
            }.getOrDefault(false)
        }
}
