package com.daymark.app.ui

import android.app.Application
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.daymark.app.DayMarkApplication
import com.daymark.app.data.backup.BackupExportManager
import com.daymark.app.data.model.AppearanceMode
import com.daymark.app.data.model.AutoLockTimeout
import com.daymark.app.data.model.CategoryEntity
import com.daymark.app.data.model.DailyCheckInEntity
import com.daymark.app.data.model.DashboardLayout
import com.daymark.app.data.model.HabitEntity
import com.daymark.app.data.model.HabitLogEntity
import com.daymark.app.data.model.NotificationStyle
import com.daymark.app.data.model.ThemeAtmosphere
import com.daymark.app.data.prefs.UserSettings
import com.daymark.app.data.remote.AiChallengeDesignResponse
import com.daymark.app.data.remote.ApiException
import com.daymark.app.data.remote.ChallengeAwardDto
import com.daymark.app.data.remote.ChallengeDetailResponse
import com.daymark.app.data.remote.ChallengeProgressRequest
import com.daymark.app.data.remote.ChallengeSummaryDto
import com.daymark.app.data.remote.CreateChallengeRequest
import com.daymark.app.data.remote.MonthlySpecialDto
import com.daymark.app.data.remote.UpdateChallengeRequest
import com.daymark.app.data.remote.FeedbackSubmitRequest
import com.daymark.app.data.remote.FriendItemDto
import com.daymark.app.data.remote.FriendProfileResponse
import com.daymark.app.data.remote.FriendRequestDto
import com.daymark.app.data.remote.HabitPrivacyItemDto
import com.daymark.app.data.remote.RoadmapItemDto
import com.daymark.app.data.remote.TelemetryManager
import com.daymark.app.data.remote.UserDto
import com.daymark.app.data.remote.UserSearchHitDto
import com.daymark.app.domain.HabitStats
import com.daymark.app.domain.HabitStreakEngine
import com.daymark.app.domain.TimelineEvent
import com.daymark.app.reminders.HabitReminderScheduler
import com.daymark.app.security.AppLockManager
import com.daymark.app.ui.screens.HabitTemplate
import com.daymark.app.update.AppUpdateCheckWorker
import com.daymark.app.update.AppUpdateManager
import com.daymark.app.update.UpdateCheckState
import com.daymark.app.usage.SocialUsageSyncWorker
import com.daymark.app.usage.SocialUsageTracker
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate

data class HabitWithDetails(
    val habit: HabitEntity,
    val logs: List<HabitLogEntity>,
    val todayLog: HabitLogEntity?,
    val stats: HabitStats
)

data class DayMarkUiState(
    val habits: List<HabitWithDetails> = emptyList(),
    val archivedHabits: List<HabitEntity> = emptyList(),
    val allLogs: List<HabitLogEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val dailyCheckIns: List<DailyCheckInEntity> = emptyList(),
    val todayCheckIn: DailyCheckInEntity? = null,
    val timelineEvents: List<TimelineEvent> = emptyList(),
    val settings: UserSettings = UserSettings(),
    val isSettingsLoaded: Boolean = false,
    val selectedCategoryId: Long? = null,
    val today: LocalDate = LocalDate.now(),
    val selectedDate: LocalDate = LocalDate.now()
)

internal fun shouldAutoShowWalkthrough(
    isAuthenticated: Boolean,
    isSettingsLoaded: Boolean,
    hasCompletedWalkthrough: Boolean,
    alreadyPrompted: Boolean
): Boolean = isAuthenticated && isSettingsLoaded && !hasCompletedWalkthrough && !alreadyPrompted

sealed interface AuthGateState {
    data object Loading : AuthGateState
    data class Unauthenticated(val suspended: Boolean = false) : AuthGateState
    data class NeedsProfileSetup(val user: UserDto) : AuthGateState
    data class Authenticated(val user: UserDto) : AuthGateState
}

data class SocialUiState(
    val authLoading: Boolean = false,
    val authError: String? = null,
    val isSyncing: Boolean = false,
    val friendsLoading: Boolean = false,
    val friends: List<FriendItemDto> = emptyList(),
    val incomingRequests: List<FriendRequestDto> = emptyList(),
    val outgoingRequests: List<FriendRequestDto> = emptyList(),
    val searchResults: List<UserSearchHitDto> = emptyList(),
    val friendProfileLoading: Boolean = false,
    val activeFriendProfile: FriendProfileResponse? = null,
    val activeFriendPrivacy: List<HabitPrivacyItemDto> = emptyList(),
    val challengesLoading: Boolean = false,
    val activeChallenges: List<ChallengeSummaryDto> = emptyList(),
    val completedChallenges: List<ChallengeSummaryDto> = emptyList(),
    val challengeInvites: List<ChallengeSummaryDto> = emptyList(),
    val monthlySpecial: MonthlySpecialDto? = null,
    val specialModes: List<MonthlySpecialDto> = emptyList(),
    val aiDesigning: Boolean = false,
    val aiDesignResult: AiChallengeDesignResponse? = null,
    val aiDesignError: String? = null,
    val myAwards: List<ChallengeAwardDto> = emptyList(),
    val referredCount: Int = 0,
    val challengeDetailLoading: Boolean = false,
    val activeChallengeDetail: ChallengeDetailResponse? = null,
    val pendingInviteCode: String? = null,
    val pendingChallengeInviteCode: String? = null,
    val roadmapItems: List<RoadmapItemDto> = emptyList(),
    val roadmapLoading: Boolean = false,
    val feedbackSubmitting: Boolean = false
)

data class UndoEvent(
    val message: String,
    val onUndo: () -> Unit
)

class DayMarkViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as DayMarkApplication
    private val repository = app.repository
    private val prefs = app.preferences
    private val sessionStore = app.sessionStore
    private val api = app.apiClient
    private val syncManager = app.syncManager
    private val updateManager = AppUpdateManager(application)

    private val _authGate = MutableStateFlow<AuthGateState>(AuthGateState.Loading)
    val authGate: StateFlow<AuthGateState> = _authGate.asStateFlow()

    private val _socialState = MutableStateFlow(SocialUiState())
    val socialState: StateFlow<SocialUiState> = _socialState.asStateFlow()

    private val selectedCategoryId = MutableStateFlow<Long?>(null)
    private val todayFlow = MutableStateFlow(LocalDate.now())
    private val selectedDateFlow = MutableStateFlow(LocalDate.now())

    private val _confettiCounter = MutableStateFlow(0)
    val confettiCounter: StateFlow<Int> = _confettiCounter.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateCheckState>(UpdateCheckState.Idle)
    val updateState: StateFlow<UpdateCheckState> = _updateState.asStateFlow()

    private val _showUpdateModal = MutableStateFlow(false)
    val showUpdateModal: StateFlow<Boolean> = _showUpdateModal.asStateFlow()

    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _undoEvents = MutableSharedFlow<UndoEvent>(extraBufferCapacity = 4)
    val undoEvents: SharedFlow<UndoEvent> = _undoEvents.asSharedFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    private val _shortcutRoute = MutableStateFlow<String?>(null)
    val shortcutRoute: StateFlow<String?> = _shortcutRoute.asStateFlow()

    fun dispatchShortcutAction(action: String?) {
        if (!action.isNullOrBlank()) _shortcutRoute.value = action
    }

    fun consumeShortcutAction() {
        _shortcutRoute.value = null
    }

    private var updateCheckInFlight = false

    val uiState: StateFlow<DayMarkUiState> = combine(
        combine(
            repository.activeHabitsFlow,
            repository.archivedHabitsFlow,
            repository.allLogsFlow,
            repository.categoriesFlow,
            repository.dailyCheckInsFlow
        ) { active, archived, logs, cats, checkIns -> Quint(active, archived, logs, cats, checkIns) },
        prefs.settingsFlow,
        selectedCategoryId,
        todayFlow,
        selectedDateFlow
    ) { data, settings, selCat, today, selDate ->
        val (active, archived, logs, cats, checkIns) = data
        val logsByHabit = logs.groupBy { it.habitId }
        val selEpoch = selDate.toEpochDay()
        val detailed = active.map { habit ->
            val hLogs = logsByHabit[habit.id].orEmpty()
            HabitWithDetails(
                habit = habit,
                logs = hLogs,
                todayLog = hLogs.firstOrNull { it.epochDay == selEpoch },
                stats = HabitStreakEngine.computeStats(habit, hLogs, today)
            )
        }
        val timeline = HabitStreakEngine.buildTimelineEvents(active, logs, today)
        DayMarkUiState(
            habits = detailed,
            archivedHabits = archived,
            allLogs = logs,
            categories = cats,
            dailyCheckIns = checkIns,
            todayCheckIn = checkIns.firstOrNull { it.epochDay == selEpoch },
            timelineEvents = timeline,
            settings = settings,
            isSettingsLoaded = true,
            selectedCategoryId = selCat,
            today = today,
            selectedDate = selDate
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DayMarkUiState()
    )

    init {
        viewModelScope.launch {
            val settings = prefs.currentSettings()
            if (settings.appLockEnabled) {
                _isLocked.value = true
            }
        }
        viewModelScope.launch {
            bootstrapSession()
        }
        checkForUpdates(silent = true)
    }

    private suspend fun bootstrapSession() {
        val session = sessionStore.currentSession()
        if (session == null) {
            _authGate.value = AuthGateState.Unauthenticated(suspended = false)
            return
        }
        val user = session.user
        prefs.setNotificationStyle(user.styleEnum())
        _authGate.value = if (user.profileCompleted) {
            AuthGateState.Authenticated(user)
        } else {
            AuthGateState.NeedsProfileSetup(user)
        }
        // Refresh profile & sync in background; detect suspension immediately
        runCatching { api.getMe() }
            .onSuccess { fresh ->
                sessionStore.updateUser(fresh)
                prefs.setNotificationStyle(fresh.styleEnum())
                _authGate.value = if (fresh.profileCompleted) {
                    AuthGateState.Authenticated(fresh)
                } else {
                    AuthGateState.NeedsProfileSetup(fresh)
                }
                if (fresh.profileCompleted) {
                    triggerBackgroundSync()
                    registerFcmTokenIfAvailable()
                }
            }
            .onFailure { handlePossibleSuspension(it) }
    }

    private fun handlePossibleSuspension(err: Throwable) {
        if (err is ApiException && (err.errorCode == "ACCOUNT_SUSPENDED" || err.httpCode == 401)) {
            val suspended = err.errorCode == "ACCOUNT_SUSPENDED"
            viewModelScope.launch {
                sessionStore.clearSession()
                _socialState.value = SocialUiState()
                _authGate.value = AuthGateState.Unauthenticated(suspended = suspended)
                notifyUser(
                    if (suspended) "Your account has been suspended." else "Session expired. Please sign in again.",
                    longToast = true
                )
            }
        }
    }

    fun setAuthError(msg: String?) {
        _socialState.value = _socialState.value.copy(authError = msg)
    }

    fun loginWithEmail(email: String, password: String) {
        viewModelScope.launch {
            _socialState.value = _socialState.value.copy(authLoading = true, authError = null)
            runCatching { api.login(email, password) }
                .onSuccess { onAuthSuccess(it.accessToken, it.refreshToken, it.user) }
                .onFailure { err ->
                    val suspended = err is ApiException && err.errorCode == "ACCOUNT_SUSPENDED"
                    if (suspended) _authGate.value = AuthGateState.Unauthenticated(suspended = true)
                    _socialState.value = _socialState.value.copy(authLoading = false, authError = err.message ?: "Login failed")
                }
        }
    }

    fun registerWithEmail(email: String, password: String) {
        viewModelScope.launch {
            _socialState.value = _socialState.value.copy(authLoading = true, authError = null)
            runCatching { api.register(email, password) }
                .onSuccess { onAuthSuccess(it.accessToken, it.refreshToken, it.user) }
                .onFailure { err ->
                    _socialState.value = _socialState.value.copy(authLoading = false, authError = err.message ?: "Registration failed")
                }
        }
    }

    fun loginWithGoogleIdToken(idToken: String) {
        viewModelScope.launch {
            _socialState.value = _socialState.value.copy(authLoading = true, authError = null)
            runCatching { api.loginWithGoogle(idToken) }
                .onSuccess { onAuthSuccess(it.accessToken, it.refreshToken, it.user) }
                .onFailure { err ->
                    val suspended = err is ApiException && err.errorCode == "ACCOUNT_SUSPENDED"
                    if (suspended) _authGate.value = AuthGateState.Unauthenticated(suspended = true)
                    _socialState.value = _socialState.value.copy(authLoading = false, authError = err.message ?: "Google Sign-In failed")
                }
        }
    }

    private suspend fun onAuthSuccess(accessToken: String, refreshToken: String, user: UserDto) {
        sessionStore.saveSession(accessToken, refreshToken, user)
        prefs.setNotificationStyle(user.styleEnum())
        _socialState.value = _socialState.value.copy(authLoading = false, authError = null)
        _authGate.value = if (user.profileCompleted) {
            AuthGateState.Authenticated(user)
        } else {
            AuthGateState.NeedsProfileSetup(user)
        }
        if (user.profileCompleted) {
            triggerBackgroundSync()
            registerFcmTokenIfAvailable()
            sendDailyTelemetryAndFlushCrashes()
        }
    }

    fun completeProfileSetup(displayName: String, username: String, style: NotificationStyle) {
        viewModelScope.launch {
            _socialState.value = _socialState.value.copy(authLoading = true, authError = null)
            runCatching { api.completeProfileSetup(displayName, username, style.name) }
                .onSuccess { user ->
                    sessionStore.updateUser(user)
                    prefs.setNotificationStyle(user.styleEnum())
                    _socialState.value = _socialState.value.copy(authLoading = false, authError = null)
                    _authGate.value = AuthGateState.Authenticated(user)
                    triggerBackgroundSync()
                    registerFcmTokenIfAvailable()
                }
                .onFailure { err ->
                    handlePossibleSuspension(err)
                    _socialState.value = _socialState.value.copy(authLoading = false, authError = err.message ?: "Profile setup failed")
                }
        }
    }

    fun setNotificationStyle(style: NotificationStyle) {
        viewModelScope.launch {
            prefs.setNotificationStyle(style)
            runCatching { api.updateProfile(notificationStyle = style.name) }
                .onSuccess { updated ->
                    sessionStore.updateUser(updated)
                    if (_authGate.value is AuthGateState.Authenticated) {
                        _authGate.value = AuthGateState.Authenticated(updated)
                    }
                    notifyUser("Profile updated ✓")
                }
                .onFailure {
                    handlePossibleSuspension(it)
                    notifyUser("Updated locally (will sync when online)")
                }
        }
    }

    fun logout() {
        viewModelScope.launch {
            val refresh = sessionStore.currentSession()?.refreshToken.orEmpty()
            if (refresh.isNotBlank()) {
                api.logout(refresh)
            }
            sessionStore.clearSession()
            _socialState.value = SocialUiState()
            _authGate.value = AuthGateState.Unauthenticated(suspended = false)
            notifyUser("Signed out")
        }
    }

    fun deleteMyAccount(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching { api.deleteMyAccount() }
                .onSuccess {
                    sessionStore.clearSession()
                    _socialState.value = SocialUiState()
                    _authGate.value = AuthGateState.Unauthenticated(suspended = false)
                    notifyUser("Account and server data permanently deleted", longToast = true)
                    onDone()
                }
                .onFailure { err ->
                    handlePossibleSuspension(err)
                    notifyUser(err.message ?: "Could not delete account", longToast = true)
                }
        }
    }

    fun triggerBackgroundSync(showToast: Boolean = false) {
        viewModelScope.launch {
            _socialState.value = _socialState.value.copy(isSyncing = true)
            val res = syncManager.syncNow()
            _socialState.value = _socialState.value.copy(isSyncing = false)
            if (showToast) {
                res.onSuccess { notifyUser("Synced with cloud ✓") }
                    .onFailure {
                        handlePossibleSuspension(it)
                        notifyUser("Sync failed: ${it.message}")
                    }
            } else {
                res.onFailure { handlePossibleSuspension(it) }
            }
        }
    }

    private fun registerFcmTokenIfAvailable() {
        runCatching {
            if (FirebaseApp.getApps(app).isEmpty()) return
            FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                if (!token.isNullOrBlank()) {
                    viewModelScope.launch {
                        runCatching { api.registerDeviceToken(token) }
                    }
                }
            }
        }
    }

    // --- Friends & Per-Friend Privacy ---

    fun handleInviteCode(code: String) {
        val clean = code.trim()
        if (clean.isNotEmpty()) {
            _socialState.value = _socialState.value.copy(pendingInviteCode = clean)
        }
    }

    fun dismissPendingInviteCode() {
        _socialState.value = _socialState.value.copy(pendingInviteCode = null)
    }

    fun handleChallengeInviteCode(raw: String) {
        val cleaned = extractChallengeCode(raw)
        if (cleaned.isNotEmpty()) {
            _socialState.value = _socialState.value.copy(pendingChallengeInviteCode = cleaned)
        }
    }

    fun dismissPendingChallengeInviteCode() {
        _socialState.value = _socialState.value.copy(pendingChallengeInviteCode = null)
    }

    fun joinChallengeByCode(rawInput: String, onJoined: (Long) -> Unit = {}) {
        val code = extractChallengeCode(rawInput)
        if (code.isEmpty()) {
            notifyUser("Enter a valid challenge invite code")
            return
        }
        viewModelScope.launch {
            _socialState.value = _socialState.value.copy(
                challengesLoading = true,
                pendingChallengeInviteCode = null
            )
            runCatching { api.joinChallengeByCode(code) }
                .onSuccess { det ->
                    _socialState.value = _socialState.value.copy(
                        challengesLoading = false,
                        activeChallengeDetail = det
                    )
                    notifyUser("Joined \"${det.challenge.title}\"! Let's go 🔥")
                    refreshChallenges()
                    onJoined(det.challenge.id)
                }
                .onFailure { err ->
                    handlePossibleSuspension(err)
                    _socialState.value = _socialState.value.copy(challengesLoading = false)
                    notifyUser(err.message ?: "Could not join challenge", longToast = true)
                }
        }
    }

    private fun extractChallengeCode(raw: String): String {
        val trimmed = raw.trim()
        val afterPath = trimmed.substringAfterLast("/c/", trimmed).substringAfterLast("/", trimmed)
        return afterPath.substringBefore("?").filter { it.isLetterOrDigit() || it == '_' || it == '-' }.uppercase()
    }

    fun refreshFriends() {
        viewModelScope.launch {
            _socialState.value = _socialState.value.copy(friendsLoading = true)
            runCatching { api.getFriends() }
                .onSuccess { resp ->
                    _socialState.value = _socialState.value.copy(
                        friendsLoading = false,
                        friends = resp.friends,
                        incomingRequests = resp.incomingRequests,
                        outgoingRequests = resp.outgoingRequests
                    )
                }
                .onFailure { err ->
                    handlePossibleSuspension(err)
                    _socialState.value = _socialState.value.copy(friendsLoading = false)
                }
        }
    }

    fun searchUsers(query: String) {
        if (query.length < 2) {
            _socialState.value = _socialState.value.copy(searchResults = emptyList())
            return
        }
        viewModelScope.launch {
            runCatching { api.searchUsers(query) }
                .onSuccess { list ->
                    _socialState.value = _socialState.value.copy(searchResults = list)
                }
                .onFailure { handlePossibleSuspension(it) }
        }
    }

    fun sendFriendRequestByUserId(userId: Long) {
        viewModelScope.launch {
            runCatching { api.sendFriendRequest(targetUserId = userId) }
                .onSuccess {
                    notifyUser("Friend request sent!")
                    _socialState.value = _socialState.value.copy(searchResults = emptyList())
                    refreshFriends()
                }
                .onFailure { err ->
                    handlePossibleSuspension(err)
                    notifyUser(err.message ?: "Could not send request")
                }
        }
    }

    fun sendFriendRequestByCodeOrUsername(input: String) {
        val clean = input.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val isCode = clean.length == 8 && clean.all { it.isLetterOrDigit() } && !clean.startsWith("@")
            val result = runCatching {
                if (isCode) {
                    try {
                        api.sendFriendRequest(friendCode = clean.uppercase())
                    } catch (e: ApiException) {
                        if (e.errorCode == "USER_NOT_FOUND") {
                            api.sendFriendRequest(username = clean.removePrefix("@"))
                        } else throw e
                    }
                } else {
                    api.sendFriendRequest(username = clean.removePrefix("@"))
                }
            }
            result.onSuccess {
                notifyUser("Friend request sent!")
                _socialState.value = _socialState.value.copy(pendingInviteCode = null, searchResults = emptyList())
                refreshFriends()
            }.onFailure { err ->
                handlePossibleSuspension(err)
                notifyUser(err.message ?: "User not found")
            }
        }
    }

    fun acceptFriendRequest(requestId: Long) {
        viewModelScope.launch {
            runCatching { api.acceptFriendRequest(requestId) }
                .onSuccess {
                    notifyUser("Friend added!")
                    refreshFriends()
                }
                .onFailure { handlePossibleSuspension(it); notifyUser(it.message ?: "Failed") }
        }
    }

    fun declineFriendRequest(requestId: Long) {
        viewModelScope.launch {
            runCatching { api.declineFriendRequest(requestId) }
                .onSuccess { refreshFriends() }
                .onFailure { handlePossibleSuspension(it) }
        }
    }

    fun loadFriendProfileAndPrivacy(friendUserId: Long) {
        viewModelScope.launch {
            _socialState.value = _socialState.value.copy(
                friendProfileLoading = true,
                activeFriendProfile = null,
                activeFriendPrivacy = emptyList()
            )
            // Ensure local habits are pushed so privacy list is up-to-date
            runCatching { syncManager.syncNow() }
            val profRes = runCatching { api.getFriendProfile(friendUserId) }
            val privRes = runCatching { api.getFriendPrivacy(friendUserId) }
            profRes.onFailure { err ->
                handlePossibleSuspension(err)
                notifyUser(err.message ?: "Could not load friend profile")
            }
            privRes.onFailure { err -> handlePossibleSuspension(err) }
            _socialState.value = _socialState.value.copy(
                friendProfileLoading = false,
                activeFriendProfile = profRes.getOrNull(),
                activeFriendPrivacy = privRes.getOrDefault(emptyList())
            )
        }
    }

    fun toggleFriendHabitVisibility(friendUserId: Long, habitId: Long, canView: Boolean) {
        viewModelScope.launch {
            runCatching { api.updateFriendPrivacy(friendUserId, habitId = habitId, canView = canView) }
                .onSuccess { updated ->
                    _socialState.value = _socialState.value.copy(activeFriendPrivacy = updated)
                }
                .onFailure { handlePossibleSuspension(it); notifyUser(it.message ?: "Update failed") }
        }
    }

    fun setAllFriendHabitVisibility(friendUserId: Long, shareAll: Boolean) {
        viewModelScope.launch {
            runCatching { api.updateFriendPrivacy(friendUserId, setAll = shareAll) }
                .onSuccess { updated ->
                    _socialState.value = _socialState.value.copy(activeFriendPrivacy = updated)
                    notifyUser(if (shareAll) "Shared all habits with friend" else "Hid all habits from friend")
                }
                .onFailure { handlePossibleSuspension(it); notifyUser(it.message ?: "Update failed") }
        }
    }

    fun unfriend(friendUserId: Long, onDone: () -> Unit) {
        viewModelScope.launch {
            runCatching { api.unfriend(friendUserId) }
                .onSuccess {
                    notifyUser("Friend removed")
                    refreshFriends()
                    onDone()
                }
                .onFailure { handlePossibleSuspension(it); notifyUser(it.message ?: "Failed") }
        }
    }

    // --- Challenges & Leaderboards ---

    fun refreshChallenges() {
        viewModelScope.launch {
            _socialState.value = _socialState.value.copy(challengesLoading = true)
            runCatching { api.getChallenges() }
                .onSuccess { resp ->
                    _socialState.value = _socialState.value.copy(
                        challengesLoading = false,
                        activeChallenges = resp.active,
                        completedChallenges = resp.completed,
                        challengeInvites = resp.invites,
                        monthlySpecial = resp.monthlySpecial ?: _socialState.value.monthlySpecial,
                        specialModes = resp.specialModes.ifEmpty {
                            listOfNotNull(resp.monthlySpecial ?: _socialState.value.monthlySpecial)
                        }
                    )
                }
                .onFailure { err ->
                    handlePossibleSuspension(err)
                    _socialState.value = _socialState.value.copy(challengesLoading = false)
                }
        }
    }

    fun designChallengeWithAi(prompt: String, onDesigned: (AiChallengeDesignResponse) -> Unit = {}) {
        val clean = prompt.trim()
        if (clean.length < 3) {
            _socialState.value = _socialState.value.copy(aiDesignError = "Describe your habit idea first.")
            return
        }
        viewModelScope.launch {
            _socialState.value = _socialState.value.copy(aiDesigning = true, aiDesignError = null)
            runCatching { api.designChallengeWithAi(clean) }
                .onSuccess { res ->
                    _socialState.value = _socialState.value.copy(
                        aiDesigning = false,
                        aiDesignResult = res,
                        aiDesignError = null
                    )
                    onDesigned(res)
                }
                .onFailure { err ->
                    handlePossibleSuspension(err)
                    _socialState.value = _socialState.value.copy(
                        aiDesigning = false,
                        aiDesignError = err.message ?: "Could not adapt challenge right now."
                    )
                }
        }
    }

    fun clearAiDesignState() {
        _socialState.value = _socialState.value.copy(aiDesignResult = null, aiDesignError = null, aiDesigning = false)
    }

    fun refreshMyAwards() {
        viewModelScope.launch {
            runCatching { api.getMyAwards() }
                .onSuccess { res ->
                    _socialState.value = _socialState.value.copy(
                        myAwards = res.awards,
                        referredCount = res.referredCount
                    )
                }
                .onFailure { handlePossibleSuspension(it) }
        }
    }

    fun claimReferralCode(code: String) {
        val clean = code.trim().uppercase()
        if (clean.length < 4) {
            notifyUser("Enter a valid friend invite code")
            return
        }
        viewModelScope.launch {
            runCatching { api.claimReferralCode(clean) }
                .onSuccess { res ->
                    res.user?.let { fresh ->
                        sessionStore.updateUser(fresh)
                        if (_authGate.value is AuthGateState.Authenticated) {
                            _authGate.value = AuthGateState.Authenticated(fresh)
                        }
                    }
                    notifyUser("Code applied! +${res.yourBonusPoints} pts for you & +${res.inviterPointsAwarded} pts for ${res.inviterName} 🎉", longToast = true)
                    refreshMyAwards()
                }
                .onFailure { err ->
                    handlePossibleSuspension(err)
                    notifyUser(err.message ?: "Could not apply invite code", longToast = true)
                }
        }
    }

    fun syncPhoneUsageForChallenge(
        challengeId: Long,
        serverTodayEpoch: Long,
        startEpochDay: Long,
        trackedPackages: List<String>,
        timezone: String,
        silent: Boolean = false
    ) {
        val zone = runCatching { java.time.ZoneId.of(timezone) }.getOrDefault(java.time.ZoneId.systemDefault())
        val pkgs = trackedPackages.ifEmpty { SocialUsageTracker.DEFAULT_SOCIAL_PACKAGES }
        if (!SocialUsageTracker.hasUsageAccessPermission(app)) {
            if (!silent) {
                notifyUser("Allow Phone Usage Access so DayMark can read your screen time automatically.", longToast = true)
            }
            return
        }
        SocialUsageSyncWorker.schedulePeriodic(app)
        viewModelScope.launch {
            if (!silent) _socialState.value = _socialState.value.copy(challengeDetailLoading = true)
            // 1. Finalize yesterday's exact 00:00–23:59:59 phone data if midnight passed since challenge start
            val yesterdayEpoch = serverTodayEpoch - 1L
            if (yesterdayEpoch >= startEpochDay) {
                val ySnap = SocialUsageTracker.readUsageForEpochDay(app, yesterdayEpoch, pkgs, zone)
                runCatching {
                    api.postChallengeProgress(
                        challengeId,
                        ChallengeProgressRequest(
                            epochDay = yesterdayEpoch,
                            completedCount = ySnap.totalMinutes,
                            metricValue = ySnap.totalMinutes,
                            isCompleted = false,
                            verifiedSource = "ANDROID_USAGE_STATS",
                            usageBreakdownJson = ySnap.breakdownJson,
                            isAutoSync = true
                        )
                    )
                }
            }
            // 2. Sync today's live combined usage (provisional until midnight)
            val todaySnap = SocialUsageTracker.readUsageForEpochDay(app, serverTodayEpoch, pkgs, zone)
            runCatching {
                api.postChallengeProgress(
                    challengeId,
                    ChallengeProgressRequest(
                        epochDay = serverTodayEpoch,
                        completedCount = todaySnap.totalMinutes,
                        metricValue = todaySnap.totalMinutes,
                        isCompleted = false,
                        verifiedSource = "ANDROID_USAGE_STATS",
                        usageBreakdownJson = todaySnap.breakdownJson,
                        isAutoSync = true
                    )
                )
            }.onSuccess { det ->
                _socialState.value = _socialState.value.copy(
                    challengeDetailLoading = false,
                    activeChallengeDetail = det
                )
                if (!silent) notifyUser("Synced live phone screen time (${SocialUsageTracker.formatDurationMinutes(todaySnap.totalMinutes)}) ✓")
                refreshChallenges()
            }.onFailure { err ->
                handlePossibleSuspension(err)
                _socialState.value = _socialState.value.copy(challengeDetailLoading = false)
                if (!silent) notifyUser(err.message ?: "Could not sync phone data", longToast = true)
            }
        }
    }

    fun removeMemberSubmission(challengeId: Long, targetUserId: Long, displayName: String) {
        viewModelScope.launch {
            _socialState.value = _socialState.value.copy(challengeDetailLoading = true)
            runCatching { api.removeChallengeSubmission(challengeId, targetUserId) }
                .onSuccess { det ->
                    _socialState.value = _socialState.value.copy(
                        challengeDetailLoading = false,
                        activeChallengeDetail = det
                    )
                    notifyUser("Removed $displayName's submission for today")
                    refreshChallenges()
                }
                .onFailure { err ->
                    handlePossibleSuspension(err)
                    _socialState.value = _socialState.value.copy(challengeDetailLoading = false)
                    notifyUser(err.message ?: "Could not remove submission", longToast = true)
                }
        }
    }

    fun createChallenge(req: CreateChallengeRequest, onCreated: (Long) -> Unit) {
        viewModelScope.launch {
            _socialState.value = _socialState.value.copy(challengesLoading = true)
            runCatching { api.createChallenge(req) }
                .onSuccess { det ->
                    _socialState.value = _socialState.value.copy(
                        challengesLoading = false,
                        activeChallengeDetail = det
                    )
                    notifyUser("Challenge launched!")
                    refreshChallenges()
                    onCreated(det.challenge.id)
                }
                .onFailure { err ->
                    handlePossibleSuspension(err)
                    _socialState.value = _socialState.value.copy(challengesLoading = false)
                    notifyUser(err.message ?: "Failed to create challenge", longToast = true)
                }
        }
    }

    fun respondChallengeInvite(challengeId: Long, accept: Boolean) {
        viewModelScope.launch {
            runCatching { api.respondChallenge(challengeId, accept) }
                .onSuccess {
                    notifyUser(if (accept) "Challenge accepted! Let's go 🔥" else "Invite declined")
                    refreshChallenges()
                }
                .onFailure { handlePossibleSuspension(it); notifyUser(it.message ?: "Failed") }
        }
    }

    fun loadChallengeDetail(challengeId: Long) {
        viewModelScope.launch {
            _socialState.value = _socialState.value.copy(challengeDetailLoading = true)
            runCatching { api.getChallengeDetail(challengeId) }
                .onSuccess { det ->
                    _socialState.value = _socialState.value.copy(
                        challengeDetailLoading = false,
                        activeChallengeDetail = det
                    )
                }
                .onFailure { err ->
                    handlePossibleSuspension(err)
                    _socialState.value = _socialState.value.copy(challengeDetailLoading = false)
                    notifyUser(err.message ?: "Could not load challenge")
                }
        }
    }

    fun updateChallenge(challengeId: Long, req: UpdateChallengeRequest, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _socialState.value = _socialState.value.copy(challengeDetailLoading = true)
            val prevTracking = _socialState.value.activeChallengeDetail
                ?.takeIf { it.challenge.id == challengeId }
                ?.challenge?.trackingType
            runCatching { api.updateChallenge(challengeId, req) }
                .onSuccess { det ->
                    _socialState.value = _socialState.value.copy(
                        challengeDetailLoading = false,
                        activeChallengeDetail = det
                    )
                    val requestedTracking = req.trackingType
                    val trackingMismatch = !requestedTracking.isNullOrBlank() &&
                        !det.challenge.trackingType.equals(requestedTracking, ignoreCase = true)
                    val trackingChanged = prevTracking != null &&
                        !det.challenge.trackingType.equals(prevTracking, ignoreCase = true)
                    when {
                        trackingMismatch -> notifyUser(
                            "Server did not apply tracking mode (${requestedTracking}); backend update may be pending.",
                            longToast = true
                        )
                        trackingChanged -> notifyUser("Challenge updated! Today's check-ins were reset for the new tracking mode.", longToast = true)
                        else -> notifyUser("Challenge updated!")
                    }
                    refreshChallenges()
                    onDone()
                }
                .onFailure { err ->
                    handlePossibleSuspension(err)
                    _socialState.value = _socialState.value.copy(challengeDetailLoading = false)
                    notifyUser(err.message ?: "Could not update challenge", longToast = true)
                }
        }
    }

    fun submitChallengeProgress(challengeId: Long, req: ChallengeProgressRequest) {
        val currentMeta = _socialState.value.activeChallengeDetail
            ?.takeIf { it.challenge.id == challengeId }
            ?.challenge
        val isAppUsage = currentMeta != null && (
            currentMeta.trackingType.equals("APP_USAGE", ignoreCase = true) ||
                currentMeta.verificationSource.equals("APP_USAGE", ignoreCase = true)
            )
        if (isAppUsage && req.verifiedSource != "ANDROID_USAGE_STATS") {
            notifyUser("Phone Usage challenges are tracked automatically — manual check-ins are disabled.", longToast = true)
            return
        }
        viewModelScope.launch {
            _socialState.value = _socialState.value.copy(challengeDetailLoading = true)
            val prevCompleted = _socialState.value.activeChallengeDetail?.myProgress?.todayCompleted == true
            runCatching { api.postChallengeProgress(challengeId, req) }
                .onSuccess { det ->
                    _socialState.value = _socialState.value.copy(
                        challengeDetailLoading = false,
                        activeChallengeDetail = det
                    )
                    val nowCompleted = det.myProgress?.todayCompleted == true
                    if (!prevCompleted && nowCompleted) {
                        triggerCelebration()
                        val rank = det.myProgress?.todayRank ?: 1
                        val pts = det.myProgress?.todayPoints ?: 0
                        notifyUser("Finished #$rank today! +$pts pts 🏆")
                    }
                    refreshChallenges()
                }
                .onFailure { err ->
                    handlePossibleSuspension(err)
                    _socialState.value = _socialState.value.copy(challengeDetailLoading = false)
                    notifyUser(err.message ?: "Check-in failed", longToast = true)
                    if (err is ApiException && (err.errorCode == "CHECKIN_SUSPENDED" || err.errorCode == "CHECKIN_WINDOW_CLOSED" || err.errorCode == "LIMIT_EXCEEDED")) {
                        loadChallengeDetail(challengeId)
                    }
                }
        }
    }

    fun uncheckChallengeToday(challengeId: Long) {
        val currentMeta = _socialState.value.activeChallengeDetail
            ?.takeIf { it.challenge.id == challengeId }
            ?.challenge
        val isAppUsage = currentMeta != null && (
            currentMeta.trackingType.equals("APP_USAGE", ignoreCase = true) ||
                currentMeta.verificationSource.equals("APP_USAGE", ignoreCase = true)
            )
        if (isAppUsage) {
            notifyUser("Phone Usage challenges are tracked automatically — manual check-in changes are disabled.", longToast = true)
            return
        }
        viewModelScope.launch {
            _socialState.value = _socialState.value.copy(challengeDetailLoading = true)
            runCatching { api.uncheckChallengeToday(challengeId) }
                .onSuccess { det ->
                    _socialState.value = _socialState.value.copy(
                        challengeDetailLoading = false,
                        activeChallengeDetail = det
                    )
                    notifyUser("Today's check-in removed")
                    refreshChallenges()
                }
                .onFailure { err ->
                    handlePossibleSuspension(err)
                    _socialState.value = _socialState.value.copy(challengeDetailLoading = false)
                    notifyUser(err.message ?: "Could not uncheck", longToast = true)
                    if (err is ApiException && (err.errorCode == "CHECKIN_SUSPENDED" || err.errorCode == "CHECKIN_WINDOW_CLOSED" || err.errorCode == "LIMIT_EXCEEDED")) {
                        loadChallengeDetail(challengeId)
                    }
                }
        }
    }

    fun inviteFriendsToChallenge(challengeId: Long, friendIds: List<Long>) {
        if (friendIds.isEmpty()) return
        viewModelScope.launch {
            _socialState.value = _socialState.value.copy(challengeDetailLoading = true)
            runCatching { api.inviteFriendsToChallenge(challengeId, friendIds) }
                .onSuccess { res ->
                    _socialState.value = _socialState.value.copy(
                        challengeDetailLoading = false,
                        activeChallengeDetail = res.detail
                    )
                    notifyUser(
                        if (res.invitedCount > 0) "Invited ${res.invitedCount} friend${if (res.invitedCount == 1) "" else "s"}!"
                        else "Selected friends are already in this challenge"
                    )
                    refreshChallenges()
                }
                .onFailure { err ->
                    handlePossibleSuspension(err)
                    _socialState.value = _socialState.value.copy(challengeDetailLoading = false)
                    notifyUser(err.message ?: "Could not send invites", longToast = true)
                }
        }
    }

    fun deleteOrLeaveChallenge(challengeId: Long, isCreator: Boolean, onDone: () -> Unit) {
        viewModelScope.launch {
            _socialState.value = _socialState.value.copy(challengeDetailLoading = true)
            runCatching { api.deleteOrLeaveChallenge(challengeId) }
                .onSuccess {
                    _socialState.value = _socialState.value.copy(
                        challengeDetailLoading = false,
                        activeChallengeDetail = null
                    )
                    notifyUser(if (isCreator) "Challenge deleted" else "Left challenge")
                    refreshChallenges()
                    onDone()
                }
                .onFailure { err ->
                    handlePossibleSuspension(err)
                    _socialState.value = _socialState.value.copy(challengeDetailLoading = false)
                    notifyUser(err.message ?: "Action failed", longToast = true)
                }
        }
    }

    fun showToast(msg: String) = notifyUser(msg)

    private fun notifyUser(msg: String, longToast: Boolean = false) {
        _snackbarEvents.tryEmit(msg)
        Toast.makeText(app, msg, if (longToast) Toast.LENGTH_LONG else Toast.LENGTH_SHORT).show()
    }

    fun refreshToday() {
        val now = LocalDate.now()
        todayFlow.value = now
        if (selectedDateFlow.value.isAfter(now)) {
            selectedDateFlow.value = now
        }
    }

    fun selectDate(date: LocalDate) {
        if (!date.isAfter(todayFlow.value)) {
            selectedDateFlow.value = date
        }
    }

    fun selectCategoryFilter(categoryId: Long?) {
        selectedCategoryId.value = categoryId
    }

    fun onAppBackgrounded() {
        viewModelScope.launch {
            prefs.setLastBackgroundTime(System.currentTimeMillis())
        }
    }

    fun onAppForegrounded(checkUpdates: Boolean = false) {
        refreshToday()
        viewModelScope.launch {
            val s = prefs.currentSettings()
            if (!s.appLockEnabled) {
                _isLocked.value = false
            } else if (s.autoLockTimeout != AutoLockTimeout.OFF) {
                val lastBg = s.lastBackgroundTimeMs
                if (lastBg > 0L) {
                    val elapsed = System.currentTimeMillis() - lastBg
                    if (elapsed >= s.autoLockTimeout.delayMs) {
                        _isLocked.value = true
                    }
                }
            }
        }
        if (checkUpdates) {
            checkForUpdates(silent = true)
            sendDailyTelemetryAndFlushCrashes()
        }
    }

    fun completeWalkthrough() {
        viewModelScope.launch {
            prefs.setWalkthroughCompleted(true)
        }
    }

    fun sendDailyTelemetryAndFlushCrashes() {
        viewModelScope.launch {
            if (_authGate.value !is AuthGateState.Authenticated) return@launch
            runCatching { TelemetryManager.flushPendingCrash(app, api) }
            val todayEpoch = LocalDate.now().toEpochDay()
            val settings = prefs.currentSettings()
            if (settings.lastTelemetryEpochDay == todayEpoch) return@launch
            val state = uiState.value
            val ping = TelemetryManager.buildPing(
                context = app,
                settings = settings,
                habits = state.habits.map { it.habit },
                logs = state.allLogs
            )
            runCatching { api.sendTelemetryPing(ping) }
                .onSuccess { prefs.setLastTelemetryEpochDay(todayEpoch) }
        }
    }

    fun refreshRoadmap() {
        viewModelScope.launch {
            _socialState.value = _socialState.value.copy(roadmapLoading = true)
            runCatching { api.fetchRoadmap() }
                .onSuccess { res ->
                    _socialState.value = _socialState.value.copy(roadmapLoading = false, roadmapItems = res.items)
                }
                .onFailure {
                    _socialState.value = _socialState.value.copy(roadmapLoading = false)
                }
        }
    }

    fun submitFeedback(
        category: String,
        message: String,
        showUsernamePublicly: Boolean,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _socialState.value = _socialState.value.copy(feedbackSubmitting = true)
            val meta = TelemetryManager.buildFeedbackMetadata(app, uiState.value.settings, uiState.value.habits.size)
            runCatching {
                api.submitFeedback(
                    FeedbackSubmitRequest(
                        category = category,
                        message = message,
                        showUsernamePublicly = showUsernamePublicly,
                        metadata = meta
                    )
                )
            }.onSuccess {
                _socialState.value = _socialState.value.copy(feedbackSubmitting = false)
                notifyUser("Thank you! Your feedback was sent.")
                onSuccess()
                refreshRoadmap()
            }.onFailure { err ->
                _socialState.value = _socialState.value.copy(feedbackSubmitting = false)
                notifyUser(err.message ?: "Could not send feedback")
            }
        }
    }

    fun toggleRoadmapVote(feedbackId: Long) {
        // Doherty Threshold: instant optimistic UI update before server round-trip
        val current = _socialState.value.roadmapItems
        val optimistic = current.map { item ->
            if (item.id == feedbackId) {
                val nowVoted = !item.hasVoted
                item.copy(hasVoted = nowVoted, voteCount = (item.voteCount + if (nowVoted) 1 else -1).coerceAtLeast(0))
            } else item
        }
        _socialState.value = _socialState.value.copy(roadmapItems = optimistic)
        viewModelScope.launch {
            runCatching { api.toggleRoadmapVote(feedbackId) }
                .onSuccess { res ->
                    _socialState.value = _socialState.value.copy(
                        roadmapItems = _socialState.value.roadmapItems.map { item ->
                            if (item.id == res.id) item.copy(hasVoted = res.hasVoted, voteCount = res.voteCount) else item
                        }
                    )
                }
                .onFailure {
                    _socialState.value = _socialState.value.copy(roadmapItems = current)
                }
        }
    }

    fun unlockApp() {
        _isLocked.value = false
    }

    fun verifyPinAndUnlock(pin: String): Boolean {
        val s = uiState.value.settings
        val ok = AppLockManager.verifyPin(pin, s.pinHash, s.pinSalt)
        if (ok) _isLocked.value = false
        return ok
    }

    // Habit CRUD & check-ins
    fun toggleHabit(habit: HabitEntity, date: LocalDate = LocalDate.now(), emitUndo: Boolean = true) {
        viewModelScope.launch {
            val becameCompleted = repository.toggleOrIncrementHabit(habit, date)
            if (becameCompleted) {
                triggerCelebration()
                val prevStreak = uiState.value.habits.firstOrNull { it.habit.id == habit.id }?.stats?.currentStreak ?: 0
                val estStreak = prevStreak + 1
                if (date == LocalDate.now() && estStreak in setOf(3, 7, 14, 30, 50, 100)) {
                    notifyUser("🔥 $estStreak-day streak on \"${habit.title}\"! Tap Share to celebrate or challenge a friend", longToast = true)
                }
            }
            if (emitUndo) {
                _undoEvents.tryEmit(
                    UndoEvent(
                        message = if (becameCompleted) "Marked \"${habit.title}\" done" else "Unchecked \"${habit.title}\"",
                        onUndo = { toggleHabit(habit, date, emitUndo = false) }
                    )
                )
            }
            triggerBackgroundSync()
        }
    }

    fun setHabitCount(habit: HabitEntity, date: LocalDate, count: Int) {
        viewModelScope.launch {
            val becameCompleted = repository.setHabitCount(habit, date, count)
            if (becameCompleted) {
                triggerCelebration()
            }
            triggerBackgroundSync()
        }
    }

    fun toggleChecklistItem(habit: HabitEntity, date: LocalDate, itemIndex: Int) {
        viewModelScope.launch {
            val becameCompleted = repository.toggleChecklistItem(habit, date, itemIndex)
            if (becameCompleted) {
                triggerCelebration()
            }
            triggerBackgroundSync()
        }
    }

    fun toggleFreeze(habit: HabitEntity, date: LocalDate) {
        viewModelScope.launch {
            val (_, msg) = repository.toggleFreeze(habit, date)
            notifyUser(msg)
            triggerBackgroundSync()
        }
    }

    fun toggleMicroWin(habit: HabitEntity, date: LocalDate) {
        viewModelScope.launch {
            val (activated, msg) = repository.toggleMicroWin(habit, date)
            if (activated) playCompletionSoundIfEnabled()
            notifyUser(msg)
            triggerBackgroundSync()
        }
    }

    fun saveDailyCheckIn(
        date: LocalDate,
        moodScore: Int,
        energyScore: Int,
        frictionTag: String,
        reflection: String
    ) {
        viewModelScope.launch {
            repository.saveDailyCheckIn(date, moodScore, energyScore, frictionTag, reflection)
            notifyUser("Daily pulse saved ✨")
        }
    }

    fun logTimerSession(
        habit: HabitEntity,
        date: LocalDate,
        elapsedSeconds: Int,
        markComplete: Boolean = true,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val becameCompleted = repository.logTimerSession(habit, date, elapsedSeconds, markComplete)
            if (becameCompleted) {
                triggerCelebration()
            }
            val mins = (elapsedSeconds / 60).coerceAtLeast(1)
            notifyUser("Logged ${mins}m focus session!")
            triggerBackgroundSync()
            onDone()
        }
    }

    fun resetQuitHabit(habit: HabitEntity, triggerNote: String) {
        viewModelScope.launch {
            repository.resetQuitHabit(habit, triggerNote, uiState.value.today)
            notifyUser("Clean timer reset — fresh start!")
            triggerBackgroundSync()
        }
    }

    fun addHabitFromTemplate(template: HabitTemplate) {
        viewModelScope.launch {
            repository.saveHabit(template.toHabitEntity())
            notifyUser("Added \"${template.title}\"")
            triggerBackgroundSync()
        }
    }

    fun saveHabitNote(habitId: Long, date: LocalDate, note: String) {
        viewModelScope.launch {
            repository.saveNote(habitId, date, note)
            notifyUser("Note saved")
        }
    }

    fun saveHabit(habit: HabitEntity, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveHabit(habit)
            notifyUser(if (habit.id == 0L) "Habit added" else "Habit updated")
            triggerBackgroundSync()
            onSaved()
        }
    }

    fun archiveHabit(habitId: Long, archived: Boolean) {
        viewModelScope.launch {
            repository.archiveHabit(habitId, archived)
            notifyUser(if (archived) "Habit archived" else "Habit restored")
            triggerBackgroundSync()
        }
    }

    fun deleteHabitPermanently(habitId: Long) {
        viewModelScope.launch {
            val deletedUuid = repository.deleteHabitPermanently(habitId)
            if (!deletedUuid.isNullOrBlank()) {
                sessionStore.addPendingDeletedHabitUuid(deletedUuid)
            }
            notifyUser("Habit deleted")
            triggerBackgroundSync()
        }
    }

    fun moveHabitOrder(fromIndex: Int, toIndex: Int) {
        val list = uiState.value.habits.map { it.habit.id }.toMutableList()
        if (fromIndex !in list.indices || toIndex !in list.indices) return
        val moved = list.removeAt(fromIndex)
        list.add(toIndex, moved)
        viewModelScope.launch {
            repository.reorderHabits(list)
        }
    }

    // Categories
    fun saveCategory(category: CategoryEntity) {
        viewModelScope.launch {
            repository.saveCategory(category)
            notifyUser("Category saved")
            triggerBackgroundSync()
        }
    }

    fun deleteCategory(category: CategoryEntity) {
        viewModelScope.launch {
            if (selectedCategoryId.value == category.id) {
                selectedCategoryId.value = null
            }
            val deletedUuid = repository.deleteCategory(category)
            if (!deletedUuid.isNullOrBlank()) {
                sessionStore.addPendingDeletedCategoryUuid(deletedUuid)
            }
            notifyUser("Category removed")
            triggerBackgroundSync()
        }
    }

    // Settings
    fun setAccentColor(colorHex: Long) = viewModelScope.launch { prefs.setAccentColor(colorHex) }
    fun setAppearanceMode(mode: AppearanceMode) = viewModelScope.launch { prefs.setAppearanceMode(mode) }
    fun setThemeAtmosphere(atmosphere: ThemeAtmosphere) = viewModelScope.launch { prefs.setThemeAtmosphere(atmosphere) }
    fun setReducedMotion(enabled: Boolean) = viewModelScope.launch { prefs.setReducedMotion(enabled) }
    fun setDashboardLayout(layout: DashboardLayout) = viewModelScope.launch { prefs.setDashboardLayout(layout) }
    fun setShowGridMonthLabels(enabled: Boolean) = viewModelScope.launch { prefs.setShowGridMonthLabels(enabled) }
    fun setGridYearMode(enabled: Boolean) = viewModelScope.launch { prefs.setGridYearMode(enabled) }
    fun dismissRoadmapBanner() = viewModelScope.launch { prefs.setDismissedRoadmapBanner(true) }
    fun setWeekStartDay(dayIso: Int) = viewModelScope.launch { prefs.setWeekStartDay(dayIso) }
    fun setShowAddNoteButton(enabled: Boolean) = viewModelScope.launch { prefs.setShowAddNoteButton(enabled) }
    fun setConfettiEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setConfettiEnabled(enabled) }
    fun setSoundEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setSoundEnabled(enabled) }
    fun setHapticsEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setHapticsEnabled(enabled) }
    fun setStreakSaverEnabled(enabled: Boolean) = viewModelScope.launch {
        prefs.setStreakSaverEnabled(enabled)
        val s = prefs.currentSettings()
        if (enabled) {
            HabitReminderScheduler.scheduleStreakSaver(app, s.streakSaverHour, s.streakSaverMinute)
            notifyUser("Streak Saver alert scheduled for %02d:%02d".format(s.streakSaverHour, s.streakSaverMinute))
        } else {
            HabitReminderScheduler.cancelStreakSaver(app)
            notifyUser("Streak Saver alert turned off")
        }
    }
    fun setStreakSaverTime(hour: Int, minute: Int) = viewModelScope.launch {
        prefs.setStreakSaverTime(hour, minute)
        val s = prefs.currentSettings()
        if (s.streakSaverEnabled) {
            HabitReminderScheduler.scheduleStreakSaver(app, hour, minute)
        }
    }

    // App Lock Settings
    fun setAppLockEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setAppLockEnabled(enabled) }
    fun setBiometricEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setBiometricEnabled(enabled) }
    fun setAutoLockTimeout(timeout: AutoLockTimeout) = viewModelScope.launch { prefs.setAutoLockTimeout(timeout) }
    fun setNewPin(pin: String) = viewModelScope.launch {
        val (hash, salt) = AppLockManager.createSaltedPinHash(pin)
        prefs.setPin(hash, salt)
        notifyUser("4-digit PIN saved")
    }
    fun clearPin() = viewModelScope.launch {
        prefs.clearPin()
        notifyUser("PIN removed")
    }

    // Backup & Export (SAF Save + Direct Share)
    fun exportJsonBackup(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                BackupExportManager.writeJsonBackup(
                    context = app,
                    uri = uri,
                    categories = repository.getAllCategoriesSync(),
                    habits = repository.getAllHabitsSync(),
                    logs = repository.getAllLogsSync()
                )
            }.onSuccess {
                notifyUser("JSON backup saved successfully")
            }.onFailure {
                notifyUser("Backup failed: ${it.message}", longToast = true)
            }
        }
    }

    fun shareJsonBackup(onReady: (Uri) -> Unit) {
        viewModelScope.launch {
            runCatching {
                BackupExportManager.createShareableJsonBackup(
                    context = app,
                    categories = repository.getAllCategoriesSync(),
                    habits = repository.getAllHabitsSync(),
                    logs = repository.getAllLogsSync()
                )
            }.onSuccess(onReady)
                .onFailure { notifyUser("Backup export failed: ${it.message}", longToast = true) }
        }
    }

    fun restoreBackup(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val (cats, habits, logs) = BackupExportManager.readAnyBackup(app, uri)
                repository.restoreAllData(cats, habits, logs)
                selectedCategoryId.value = null
                selectedDateFlow.value = LocalDate.now()
                Triple(cats.size, habits.size, logs.size)
            }.onSuccess { (_, habitCount, logCount) ->
                notifyUser("Imported $habitCount habits & $logCount check-ins", longToast = true)
                triggerBackgroundSync()
            }.onFailure {
                notifyUser("Import failed: ${it.message}", longToast = true)
            }
        }
    }

    fun exportCsv(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                BackupExportManager.writeCsvExport(
                    context = app,
                    uri = uri,
                    habits = repository.getAllHabitsSync(),
                    logs = repository.getAllLogsSync(),
                    categories = repository.getAllCategoriesSync()
                )
            }.onSuccess {
                notifyUser("CSV exported successfully")
            }.onFailure {
                notifyUser("CSV export failed: ${it.message}", longToast = true)
            }
        }
    }

    fun shareCsvExport(onReady: (Uri) -> Unit) {
        viewModelScope.launch {
            runCatching {
                BackupExportManager.createShareableCsv(
                    context = app,
                    habits = repository.getAllHabitsSync(),
                    logs = repository.getAllLogsSync(),
                    categories = repository.getAllCategoriesSync()
                )
            }.onSuccess(onReady)
                .onFailure { notifyUser("CSV export failed: ${it.message}", longToast = true) }
        }
    }

    fun exportPdf(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                BackupExportManager.writePdfReport(
                    context = app,
                    uri = uri,
                    habits = repository.getAllHabitsSync(),
                    logs = repository.getAllLogsSync(),
                    today = LocalDate.now()
                )
            }.onSuccess {
                notifyUser("PDF report saved successfully")
            }.onFailure {
                notifyUser("PDF export failed: ${it.message}", longToast = true)
            }
        }
    }

    fun sharePdfReport(onReady: (Uri) -> Unit) {
        viewModelScope.launch {
            runCatching {
                BackupExportManager.createShareablePdfReport(
                    context = app,
                    habits = repository.getAllHabitsSync(),
                    logs = repository.getAllLogsSync(),
                    today = LocalDate.now()
                )
            }.onSuccess(onReady)
                .onFailure { notifyUser("PDF export failed: ${it.message}", longToast = true) }
        }
    }

    // Auto-Updater (checks on every app open + manual check; caches by version so "Later" never redownloads)
    fun checkForUpdates(silent: Boolean = false) {
        // If already cached and ready, show modal immediately without re-hitting network on manual tap
        val existing = _updateState.value
        if (!silent && existing is UpdateCheckState.ReadyToInstall && existing.apkFile.exists()) {
            _showUpdateModal.value = true
            return
        }
        if (updateCheckInFlight) return
        updateCheckInFlight = true

        viewModelScope.launch {
            try {
                if (!silent) notifyUser("Checking for updates...")
                _updateState.value = UpdateCheckState.Checking
                val finalState = updateManager.checkAndAutoDownload(
                    onState = { progressState ->
                        _updateState.value = progressState
                        if (!silent && progressState is UpdateCheckState.Downloading) {
                            _showUpdateModal.value = true
                        }
                    }
                )
                _updateState.value = finalState
                when (finalState) {
                    is UpdateCheckState.ReadyToInstall -> {
                        _showUpdateModal.value = true
                        AppUpdateCheckWorker.notifyNewUpdateIfNeeded(app, finalState.version, finalState.features)
                    }
                    is UpdateCheckState.UpToDate -> {
                        if (!silent) notifyUser("You're already on the latest version")
                    }
                    is UpdateCheckState.Error -> {
                        if (!silent) notifyUser(finalState.message, longToast = true)
                    }
                    else -> Unit
                }
            } finally {
                updateCheckInFlight = false
            }
        }
    }

    fun dismissUpdateModal() {
        _showUpdateModal.value = false
    }

    fun installDownloadedUpdate(apkFile: File): Boolean {
        return updateManager.installApk(apkFile)
    }

    private fun triggerCelebration() {
        val settings = uiState.value.settings
        if (settings.confettiEnabled) {
            _confettiCounter.value = _confettiCounter.value + 1
        }
        if (settings.soundEnabled) {
            runCatching {
                val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 60)
                tone.startTone(ToneGenerator.TONE_PROP_ACK, 120)
            }
        }
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
private data class Quint<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)
}
