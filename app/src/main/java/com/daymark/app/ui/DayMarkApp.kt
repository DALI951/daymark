package com.daymark.app.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.sp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.daymark.app.ui.components.AppLockScreenOverlay
import com.daymark.app.ui.components.BottomGridIcon
import com.daymark.app.ui.components.BottomTimelineIcon
import com.daymark.app.ui.components.ConfettiBurstOverlay
import com.daymark.app.ui.components.DailyMoodPulseSheet
import com.daymark.app.ui.components.UpdateReadyDialog
import com.daymark.app.ui.components.bouncyClick
import com.daymark.app.ui.screens.AddEditHabitScreen
import com.daymark.app.ui.screens.MasteryVaultScreen
import com.daymark.app.ui.screens.AppLockSettingsScreen
import com.daymark.app.ui.screens.ArchiveScreen
import com.daymark.app.ui.screens.AuthScreen
import com.daymark.app.ui.screens.CategoriesScreen
import com.daymark.app.ui.screens.ChallengeDetailScreen
import com.daymark.app.ui.screens.ChallengesScreen
import com.daymark.app.ui.screens.CreateChallengeScreen
import com.daymark.app.ui.screens.FeedbackRoadmapScreen
import com.daymark.app.ui.screens.FocusTimerScreen
import com.daymark.app.ui.screens.FriendProfileScreen
import com.daymark.app.ui.screens.FriendsScreen
import com.daymark.app.ui.screens.GeneralSettingsScreen
import com.daymark.app.ui.screens.GuideHubScreen
import com.daymark.app.ui.screens.HabitAnalyticsScreen
import com.daymark.app.ui.screens.HabitDetailScreen
import com.daymark.app.ui.screens.HabitScoreScreen
import com.daymark.app.ui.screens.HabitTemplatesSheet
import com.daymark.app.ui.screens.HabitsDashboardScreen
import com.daymark.app.ui.screens.LayoutBottomSheet
import com.daymark.app.ui.screens.NoteEditorScreen
import com.daymark.app.ui.screens.ProfileSetupScreen
import com.daymark.app.ui.screens.RearrangeHabitsScreen
import com.daymark.app.ui.screens.RoutineRunnerScreen
import com.daymark.app.ui.screens.SettingsScreen
import com.daymark.app.ui.screens.ShareProgressScreen
import com.daymark.app.ui.screens.ThemeBottomSheet
import com.daymark.app.ui.screens.TimelineAnalyticsScreen
import com.daymark.app.ui.screens.WalkthroughScreen
import com.daymark.app.ui.screens.WidgetsGalleryBottomSheet
import com.daymark.app.ui.screens.WrappedReviewScreen
import com.daymark.app.ui.theme.DayMarkTheme
import com.daymark.app.ui.theme.LocalDayMarkColors
import com.daymark.app.update.UpdateCheckState
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate

private sealed interface ScreenRoute {
    data object Home : ScreenRoute
    data class AddEditHabit(val habitId: Long? = null) : ScreenRoute
    data class HabitDetail(val habitId: Long) : ScreenRoute
    data class HabitAnalytics(val habitId: Long) : ScreenRoute
    data class FocusTimer(val habitId: Long, val epochDay: Long) : ScreenRoute
    data class NoteEditor(val habitId: Long, val epochDay: Long) : ScreenRoute
    data object HabitScore : ScreenRoute
    data object ShareProgress : ScreenRoute
    data object Settings : ScreenRoute
    data object GeneralSettings : ScreenRoute
    data object Categories : ScreenRoute
    data object Rearrange : ScreenRoute
    data object Archive : ScreenRoute
    data object AppLockSettings : ScreenRoute
    data class FriendProfile(val friendUserId: Long) : ScreenRoute
    data class CreateChallenge(val specialPreset: com.daymark.app.data.remote.MonthlySpecialDto? = null) : ScreenRoute
    data class ChallengeDetail(val challengeId: Long) : ScreenRoute
    data object Walkthrough : ScreenRoute
    data object GuideHub : ScreenRoute
    data object FeedbackRoadmap : ScreenRoute
    data object WrappedReview : ScreenRoute
    data object MasteryVault : ScreenRoute
    data class RoutineRunner(val routineLabel: String) : ScreenRoute
}

@Composable
fun DayMarkApp(
    viewModel: DayMarkViewModel,
    biometricAvailable: Boolean,
    onSuppressRelock: () -> Unit,
    onRequestNotificationPermission: (openSettingsIfBlocked: Boolean, onGranted: (() -> Unit)?) -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onShareFile: (Uri, String, String) -> Unit,
    onInstallUpdateApk: (File) -> Unit,
    onRequestBiometricUnlock: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val authGate by viewModel.authGate.collectAsState()
    val socialState by viewModel.socialState.collectAsState()
    val confettiCounter by viewModel.confettiCounter.collectAsState()
    val updateState by viewModel.updateState.collectAsState()
    val showUpdateModal by viewModel.showUpdateModal.collectAsState()
    val isLocked by viewModel.isLocked.collectAsState()
    val shortcutRoute by viewModel.shortcutRoute.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Habits, 1 = Timeline, 2 = Friends, 3 = Challenges
    var backStack by remember { mutableStateOf<List<ScreenRoute>>(listOf(ScreenRoute.Home)) }
    val currentRoute = backStack.lastOrNull() ?: ScreenRoute.Home

    var showThemeSheet by remember { mutableStateOf(false) }
    var showLayoutSheet by remember { mutableStateOf(false) }
    var showWidgetsSheet by remember { mutableStateOf(false) }
    var showTemplatesSheet by remember { mutableStateOf(false) }
    var showMoodSheet by remember { mutableStateOf(false) }
    var showSpeedDial by remember { mutableStateOf(false) }

    fun navigateTo(route: ScreenRoute) {
        backStack = backStack + route
    }

    fun navigateBack() {
        if (backStack.size > 1) {
            backStack = backStack.dropLast(1)
        }
    }

    val backupJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let { viewModel.exportJsonBackup(it) } }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { viewModel.restoreBackup(it) } }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.undoEvents.collect { undo ->
            snackbarHostState.currentSnackbarData?.dismiss()
            val res = snackbarHostState.showSnackbar(
                message = undo.message,
                actionLabel = "Undo",
                duration = SnackbarDuration.Short
            )
            if (res == SnackbarResult.ActionPerformed) {
                undo.onUndo()
            }
        }
    }

    LaunchedEffect(authGate) {
        if (authGate is AuthGateState.Unauthenticated) {
            activeTab = 0
            backStack = listOf(ScreenRoute.Home)
        }
    }

    var promptedWalkthrough by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(authGate, uiState.isSettingsLoaded, uiState.settings.hasCompletedWalkthrough) {
        if (shouldAutoShowWalkthrough(
                isAuthenticated = authGate is AuthGateState.Authenticated,
                isSettingsLoaded = uiState.isSettingsLoaded,
                hasCompletedWalkthrough = uiState.settings.hasCompletedWalkthrough,
                alreadyPrompted = promptedWalkthrough
            )
        ) {
            promptedWalkthrough = true
            if (currentRoute == ScreenRoute.Home) {
                navigateTo(ScreenRoute.Walkthrough)
            }
        }
    }

    LaunchedEffect(shortcutRoute, authGate) {
        if (authGate is AuthGateState.Authenticated && !shortcutRoute.isNullOrBlank()) {
            when (shortcutRoute) {
                "new_habit" -> navigateTo(ScreenRoute.AddEditHabit(null))
                "routine" -> navigateTo(ScreenRoute.RoutineRunner("Today's Routine"))
                "vault" -> navigateTo(ScreenRoute.MasteryVault)
                "mood" -> showMoodSheet = true
                "focus" -> {
                    val firstTimer = uiState.habits.firstOrNull {
                        it.habit.trackingType == "TIMER"
                    } ?: uiState.habits.firstOrNull()
                    if (firstTimer != null) {
                        navigateTo(ScreenRoute.FocusTimer(firstTimer.habit.id, uiState.today.toEpochDay()))
                    }
                }
            }
            viewModel.consumeShortcutAction()
        }
    }

    DayMarkTheme(
        appearanceMode = uiState.settings.appearanceMode,
        themeAtmosphere = uiState.settings.themeAtmosphere,
        accentColorHex = uiState.settings.accentColorHex,
        reducedMotion = uiState.settings.reducedMotion
    ) {
        val colors = LocalDayMarkColors.current

        BackHandler(
            enabled = showSpeedDial || showMoodSheet || showThemeSheet || showLayoutSheet || showWidgetsSheet || showTemplatesSheet ||
                backStack.size > 1 || activeTab != 0
        ) {
            when {
                showSpeedDial -> showSpeedDial = false
                showMoodSheet -> showMoodSheet = false
                showTemplatesSheet -> showTemplatesSheet = false
                showThemeSheet -> showThemeSheet = false
                showLayoutSheet -> showLayoutSheet = false
                showWidgetsSheet -> showWidgetsSheet = false
                backStack.size > 1 -> {
                    if (currentRoute == ScreenRoute.Walkthrough) {
                        viewModel.completeWalkthrough()
                    }
                    navigateBack()
                }
                activeTab != 0 -> activeTab = 0
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
        ) {
            when (val gate = authGate) {
                AuthGateState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colors.accent)
                    }
                }

                is AuthGateState.Unauthenticated -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    ) {
                        AuthScreen(
                            isLoading = socialState.authLoading,
                            errorMessage = socialState.authError,
                            suspendedBanner = gate.suspended,
                            onLoginEmail = viewModel::loginWithEmail,
                            onRegisterEmail = viewModel::registerWithEmail,
                            onGoogleIdToken = viewModel::loginWithGoogleIdToken,
                            onError = viewModel::setAuthError
                        )
                    }
                }

                is AuthGateState.NeedsProfileSetup -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    ) {
                        ProfileSetupScreen(
                            initialDisplayName = gate.user.displayName,
                            isLoading = socialState.authLoading,
                            errorMessage = socialState.authError,
                            onComplete = viewModel::completeProfileSetup
                        )
                    }
                }

                is AuthGateState.Authenticated -> {
            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                containerColor = colors.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (currentRoute == ScreenRoute.Home) {
                        DayMarkBottomNavBar(
                            activeTab = activeTab,
                            hapticsEnabled = uiState.settings.hapticsEnabled,
                            speedDialOpen = showSpeedDial,
                            onSelectTab = {
                                showSpeedDial = false
                                activeTab = it
                            },
                            onAddClick = {
                                if (showSpeedDial) {
                                    showSpeedDial = false
                                } else if (activeTab == 3) {
                                    viewModel.refreshFriends()
                                    viewModel.clearAiDesignState()
                                    navigateTo(ScreenRoute.CreateChallenge(null))
                                } else {
                                    navigateTo(ScreenRoute.AddEditHabit(null))
                                }
                            },
                            onAddLongClick = { showSpeedDial = !showSpeedDial }
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    AnimatedContent(
                        targetState = currentRoute,
                        transitionSpec = {
                            if (uiState.settings.reducedMotion) {
                                fadeIn(tween(120)).togetherWith(fadeOut(tween(100)))
                            } else {
                                (fadeIn(tween(210, easing = FastOutSlowInEasing)) + scaleIn(initialScale = 0.975f, animationSpec = tween(210)))
                                    .togetherWith(fadeOut(tween(140)))
                            }
                        },
                        label = "screen_route"
                    ) { route ->
                        when (route) {
                            ScreenRoute.Home -> {
                                when (activeTab) {
                                    0 -> HabitsDashboardScreen(
                                        uiState = uiState,
                                        isRefreshing = socialState.isSyncing,
                                        onRefresh = { viewModel.triggerBackgroundSync(showToast = true) },
                                        onSelectDate = viewModel::selectDate,
                                        onToggleHabit = { habit, date -> viewModel.toggleHabit(habit, date) },
                                        onSetHabitCount = { habit, date, c -> viewModel.setHabitCount(habit, date, c) },
                                        onToggleChecklistItem = { h, date, idx -> viewModel.toggleChecklistItem(h, date, idx) },
                                        onToggleFreeze = { habit, date -> viewModel.toggleFreeze(habit, date) },
                                        onToggleMicroWin = { habit, date -> viewModel.toggleMicroWin(habit, date) },
                                        onOpenDailyMood = { showMoodSheet = true },
                                        onOpenMasteryVault = { navigateTo(ScreenRoute.MasteryVault) },
                                        onOpenFocusTimer = { id, date ->
                                            navigateTo(ScreenRoute.FocusTimer(id, date.toEpochDay()))
                                        },
                                        onOpenNoteEditor = { id, date ->
                                            navigateTo(ScreenRoute.NoteEditor(id, date.toEpochDay()))
                                        },
                                        onOpenHabitDetail = { navigateTo(ScreenRoute.HabitDetail(it)) },
                                        onEditHabit = { navigateTo(ScreenRoute.AddEditHabit(it)) },
                                        onArchiveHabit = { viewModel.archiveHabit(it, true) },
                                        onOpenHabitScore = { navigateTo(ScreenRoute.HabitScore) },
                                        onSelectCategory = { viewModel.selectCategoryFilter(it) },
                                        onOpenShareProgress = { navigateTo(ScreenRoute.ShareProgress) },
                                        onOpenGuide = { navigateTo(ScreenRoute.GuideHub) },
                                        onOpenFeedbackRoadmap = { navigateTo(ScreenRoute.FeedbackRoadmap) },
                                        onDismissRoadmapBanner = viewModel::dismissRoadmapBanner,
                                        onStartRoutine = { label -> navigateTo(ScreenRoute.RoutineRunner(label)) },
                                        onOpenSettings = { navigateTo(ScreenRoute.Settings) },
                                        onOpenAddHabit = { navigateTo(ScreenRoute.AddEditHabit(null)) },
                                        onOpenTemplates = { showTemplatesSheet = true },
                                        onImportBackup = {
                                            onSuppressRelock()
                                            restoreBackupLauncher.launch(arrayOf("*/*"))
                                        }
                                    )
                                    1 -> TimelineAnalyticsScreen(
                                        uiState = uiState,
                                        onOpenHabitDetail = { navigateTo(ScreenRoute.HabitDetail(it)) },
                                        onOpenShareProgress = { navigateTo(ScreenRoute.ShareProgress) },
                                        onOpenSettings = { navigateTo(ScreenRoute.Settings) }
                                    )
                                    2 -> FriendsScreen(
                                        currentUser = gate.user,
                                        friends = socialState.friends,
                                        incomingRequests = socialState.incomingRequests,
                                        outgoingRequests = socialState.outgoingRequests,
                                        searchResults = socialState.searchResults,
                                        isLoading = socialState.friendsLoading,
                                        onRefresh = viewModel::refreshFriends,
                                        onSearchUsers = viewModel::searchUsers,
                                        onSendRequestByUserId = viewModel::sendFriendRequestByUserId,
                                        onSendRequestByCodeOrUsername = viewModel::sendFriendRequestByCodeOrUsername,
                                        onAcceptRequest = viewModel::acceptFriendRequest,
                                        onDeclineRequest = viewModel::declineFriendRequest,
                                        onOpenFriendProfile = { fid -> navigateTo(ScreenRoute.FriendProfile(fid)) },
                                        onClaimReferralCode = viewModel::claimReferralCode,
                                        onCopyToast = viewModel::showToast
                                    )
                                    else -> ChallengesScreen(
                                        active = socialState.activeChallenges,
                                        completed = socialState.completedChallenges,
                                        invites = socialState.challengeInvites,
                                        monthlySpecial = socialState.monthlySpecial,
                                        specialModes = socialState.specialModes,
                                        myAwards = socialState.myAwards,
                                        isLoading = socialState.challengesLoading,
                                        onRefresh = {
                                            viewModel.refreshChallenges()
                                            viewModel.refreshMyAwards()
                                        },
                                        onCreateChallenge = {
                                            viewModel.refreshFriends()
                                            viewModel.clearAiDesignState()
                                            navigateTo(ScreenRoute.CreateChallenge(null))
                                        },
                                        onLaunchMonthlySpecial = { special ->
                                            viewModel.refreshFriends()
                                            viewModel.clearAiDesignState()
                                            navigateTo(ScreenRoute.CreateChallenge(special))
                                        },
                                        onJoinByCode = { code ->
                                            viewModel.joinChallengeByCode(code) { cid ->
                                                navigateTo(ScreenRoute.ChallengeDetail(cid))
                                            }
                                        },
                                        onRespondInvite = viewModel::respondChallengeInvite,
                                        onOpenChallenge = { cid ->
                                            viewModel.refreshFriends()
                                            navigateTo(ScreenRoute.ChallengeDetail(cid))
                                        }
                                    )
                                }
                            }

                            is ScreenRoute.AddEditHabit -> {
                                val existing = route.habitId?.let { id ->
                                    uiState.habits.firstOrNull { it.habit.id == id }?.habit
                                }
                                AddEditHabitScreen(
                                    existingHabit = existing,
                                    categories = uiState.categories,
                                    defaultAccentHex = uiState.settings.accentColorHex,
                                    onRequestNotificationPermission = { openIfBlocked, onGranted ->
                                        onRequestNotificationPermission(openIfBlocked, onGranted)
                                    },
                                    onBack = ::navigateBack,
                                    onSave = { entity ->
                                        if (entity.reminderEnabled) {
                                            onRequestNotificationPermission(false, null)
                                        }
                                        viewModel.saveHabit(entity) { navigateBack() }
                                    }
                                )
                            }

                            is ScreenRoute.HabitDetail -> {
                                val detail = uiState.habits.firstOrNull { it.habit.id == route.habitId }
                                if (detail != null) {
                                    HabitDetailScreen(
                                        item = detail,
                                        today = uiState.today,
                                        weekStartDayIso = uiState.settings.weekStartDay,
                                        onBack = ::navigateBack,
                                        onEdit = { navigateTo(ScreenRoute.AddEditHabit(detail.habit.id)) },
                                        onArchive = {
                                            viewModel.archiveHabit(detail.habit.id, true)
                                            navigateBack()
                                        },
                                        onDelete = {
                                            viewModel.deleteHabitPermanently(detail.habit.id)
                                            navigateBack()
                                        },
                                        onOpenAnalytics = { navigateTo(ScreenRoute.HabitAnalytics(detail.habit.id)) },
                                        onOpenFocusTimer = { date ->
                                            navigateTo(ScreenRoute.FocusTimer(detail.habit.id, date.toEpochDay()))
                                        },
                                        onOpenNoteEditor = { date ->
                                            navigateTo(ScreenRoute.NoteEditor(detail.habit.id, date.toEpochDay()))
                                        },
                                        onToggleDate = { date -> viewModel.toggleHabit(detail.habit, date) },
                                        onToggleFreezeDate = { date -> viewModel.toggleFreeze(detail.habit, date) },
                                        onSetCount = { date, c -> viewModel.setHabitCount(detail.habit, date, c) },
                                        onToggleChecklistItem = { date, idx -> viewModel.toggleChecklistItem(detail.habit, date, idx) },
                                        onResetQuitHabit = { note -> viewModel.resetQuitHabit(detail.habit, note) }
                                    )
                                } else {
                                    LaunchedEffect(Unit) { navigateBack() }
                                }
                            }

                            is ScreenRoute.HabitAnalytics -> {
                                val detail = uiState.habits.firstOrNull { it.habit.id == route.habitId }
                                if (detail != null) {
                                    HabitAnalyticsScreen(
                                        item = detail,
                                        today = uiState.today,
                                        onBack = ::navigateBack
                                    )
                                } else {
                                    LaunchedEffect(Unit) { navigateBack() }
                                }
                            }

                            is ScreenRoute.FocusTimer -> {
                                val detail = uiState.habits.firstOrNull { it.habit.id == route.habitId }
                                if (detail != null) {
                                    val date = LocalDate.ofEpochDay(route.epochDay)
                                    val alreadySpent = detail.logs.firstOrNull { it.epochDay == route.epochDay }?.timerSecondsSpent ?: 0
                                    FocusTimerScreen(
                                        habit = detail.habit,
                                        date = date,
                                        alreadySpentSeconds = alreadySpent,
                                        hapticsEnabled = uiState.settings.hapticsEnabled,
                                        onBack = ::navigateBack,
                                        onCompleteSession = { secs, markComplete ->
                                            viewModel.logTimerSession(detail.habit, date, secs, markComplete) {
                                                navigateBack()
                                            }
                                        }
                                    )
                                } else {
                                    LaunchedEffect(Unit) { navigateBack() }
                                }
                            }

                            is ScreenRoute.NoteEditor -> {
                                val detail = uiState.habits.firstOrNull { it.habit.id == route.habitId }
                                if (detail != null) {
                                    val date = LocalDate.ofEpochDay(route.epochDay)
                                    val existingNote = detail.logs.firstOrNull { it.epochDay == route.epochDay }?.note.orEmpty()
                                    NoteEditorScreen(
                                        habit = detail.habit,
                                        date = date,
                                        initialRawNote = existingNote,
                                        onSaveAndBack = { encoded ->
                                            if (encoded != existingNote) {
                                                viewModel.saveHabitNote(detail.habit.id, date, encoded)
                                            }
                                            navigateBack()
                                        },
                                        onDeleteAndBack = {
                                            if (existingNote.isNotBlank()) {
                                                viewModel.saveHabitNote(detail.habit.id, date, "")
                                            }
                                            navigateBack()
                                        }
                                    )
                                } else {
                                    LaunchedEffect(Unit) { navigateBack() }
                                }
                            }

                            ScreenRoute.HabitScore -> {
                                HabitScoreScreen(
                                    uiState = uiState,
                                    onBack = ::navigateBack,
                                    onOpenShareProgress = { navigateTo(ScreenRoute.ShareProgress) },
                                    onOpenHabitDetail = { navigateTo(ScreenRoute.HabitDetail(it)) }
                                )
                            }

                            ScreenRoute.ShareProgress -> {
                                ShareProgressScreen(
                                    uiState = uiState,
                                    onBack = ::navigateBack
                                )
                            }

                            ScreenRoute.Settings -> {
                                SettingsScreen(
                                    uiState = uiState,
                                    currentUser = gate.user,
                                    updateState = updateState,
                                    onBack = ::navigateBack,
                                    onChangeNotificationStyle = viewModel::setNotificationStyle,
                                    onSyncNow = { viewModel.triggerBackgroundSync(showToast = true) },
                                    onSignOut = {
                                        backStack = listOf(ScreenRoute.Home)
                                        activeTab = 0
                                        viewModel.logout()
                                    },
                                    onDeleteAccount = {
                                        backStack = listOf(ScreenRoute.Home)
                                        activeTab = 0
                                        viewModel.deleteMyAccount()
                                    },
                                    onOpenShareProgress = { navigateTo(ScreenRoute.ShareProgress) },
                                    onOpenWrapped = { navigateTo(ScreenRoute.WrappedReview) },
                                    onOpenMasteryVault = { navigateTo(ScreenRoute.MasteryVault) },
                                    onOpenGuideHub = { navigateTo(ScreenRoute.GuideHub) },
                                    onOpenFeedbackRoadmap = { navigateTo(ScreenRoute.FeedbackRoadmap) },
                                    onOpenThemeSheet = { showThemeSheet = true },
                                    onOpenLayoutSheet = { showLayoutSheet = true },
                                    onOpenWidgetsSheet = { showWidgetsSheet = true },
                                    onOpenGeneral = { navigateTo(ScreenRoute.GeneralSettings) },
                                    onOpenRearrange = { navigateTo(ScreenRoute.Rearrange) },
                                    onOpenCategories = { navigateTo(ScreenRoute.Categories) },
                                    onOpenArchive = { navigateTo(ScreenRoute.Archive) },
                                    onOpenAppLock = { navigateTo(ScreenRoute.AppLockSettings) },
                                    onSaveJsonBackup = {
                                        onSuppressRelock()
                                        backupJsonLauncher.launch("DayMark_backup_${LocalDate.now()}.json")
                                    },
                                    onShareJsonBackup = {
                                        viewModel.shareJsonBackup { uri ->
                                            onShareFile(uri, "application/json", "Share DayMark Backup")
                                        }
                                    },
                                    onRestoreBackup = {
                                        onSuppressRelock()
                                        restoreBackupLauncher.launch(arrayOf("*/*"))
                                    },
                                    onShareCsv = {
                                        viewModel.shareCsvExport { uri ->
                                            onShareFile(uri, "text/csv", "Export DayMark CSV")
                                        }
                                    },
                                    onSharePdf = {
                                        viewModel.sharePdfReport { uri ->
                                            onShareFile(uri, "application/pdf", "Export DayMark PDF Report")
                                        }
                                    },
                                    onCheckUpdates = { viewModel.checkForUpdates(silent = false) }
                                )
                            }

                            ScreenRoute.GeneralSettings -> {
                                GeneralSettingsScreen(
                                    settings = uiState.settings,
                                    onBack = ::navigateBack,
                                    onWeekStartChange = viewModel::setWeekStartDay,
                                    onShowNoteChange = viewModel::setShowAddNoteButton,
                                    onConfettiChange = viewModel::setConfettiEnabled,
                                    onSoundChange = viewModel::setSoundEnabled,
                                    onHapticsChange = viewModel::setHapticsEnabled,
                                    onReducedMotionChange = viewModel::setReducedMotion,
                                    onStreakSaverChange = { enabled ->
                                        if (enabled) onRequestNotificationPermission(false, null)
                                        viewModel.setStreakSaverEnabled(enabled)
                                    },
                                    onStreakSaverTimeChange = viewModel::setStreakSaverTime,
                                    onRequestNotificationPermission = onRequestNotificationPermission,
                                    onOpenExactAlarmSettings = onOpenExactAlarmSettings,
                                    onOpenBatterySettings = onOpenBatterySettings
                                )
                            }

                            ScreenRoute.Categories -> {
                                CategoriesScreen(
                                    categories = uiState.categories,
                                    onBack = ::navigateBack,
                                    onSaveCategory = viewModel::saveCategory,
                                    onDeleteCategory = viewModel::deleteCategory
                                )
                            }

                            ScreenRoute.Rearrange -> {
                                RearrangeHabitsScreen(
                                    habits = uiState.habits.map { it.habit },
                                    onBack = ::navigateBack,
                                    onMove = viewModel::moveHabitOrder
                                )
                            }

                            ScreenRoute.Archive -> {
                                ArchiveScreen(
                                    archivedHabits = uiState.archivedHabits,
                                    onBack = ::navigateBack,
                                    onRestore = { viewModel.archiveHabit(it, false) },
                                    onDelete = viewModel::deleteHabitPermanently
                                )
                            }

                            ScreenRoute.AppLockSettings -> {
                                AppLockSettingsScreen(
                                    settings = uiState.settings,
                                    onBack = ::navigateBack,
                                    onToggleAppLock = viewModel::setAppLockEnabled,
                                    onToggleBiometric = viewModel::setBiometricEnabled,
                                    onSavePin = viewModel::setNewPin,
                                    onClearPin = viewModel::clearPin,
                                    onSelectAutoLock = viewModel::setAutoLockTimeout
                                )
                            }

                            is ScreenRoute.FriendProfile -> {
                                val matchedProfile = socialState.activeFriendProfile?.takeIf { it.friend.userId == route.friendUserId }
                                FriendProfileScreen(
                                    friendUserId = route.friendUserId,
                                    profile = matchedProfile,
                                    privacyItems = if (matchedProfile != null) socialState.activeFriendPrivacy else emptyList(),
                                    isLoading = socialState.friendProfileLoading,
                                    onLoad = { viewModel.loadFriendProfileAndPrivacy(route.friendUserId) },
                                    onToggleHabitVisibility = { hid, canView ->
                                        viewModel.toggleFriendHabitVisibility(route.friendUserId, hid, canView)
                                    },
                                    onSetAllVisibility = { shareAll ->
                                        viewModel.setAllFriendHabitVisibility(route.friendUserId, shareAll)
                                    },
                                    onUnfriend = { viewModel.unfriend(route.friendUserId) { navigateBack() } },
                                    onBack = ::navigateBack
                                )
                            }

                            is ScreenRoute.CreateChallenge -> {
                                CreateChallengeScreen(
                                    friends = socialState.friends,
                                    initialSpecial = route.specialPreset,
                                    aiDesigning = socialState.aiDesigning,
                                    aiDesignResult = socialState.aiDesignResult,
                                    aiDesignError = socialState.aiDesignError,
                                    isLoading = socialState.challengesLoading,
                                    onDesignWithAi = { prompt -> viewModel.designChallengeWithAi(prompt) },
                                    onClearAiResult = viewModel::clearAiDesignState,
                                    onCreate = { req ->
                                        viewModel.createChallenge(req) { newId ->
                                            backStack = backStack.dropLast(1) + ScreenRoute.ChallengeDetail(newId)
                                        }
                                    },
                                    onBack = ::navigateBack
                                )
                            }

                            is ScreenRoute.ChallengeDetail -> {
                                ChallengeDetailScreen(
                                    challengeId = route.challengeId,
                                    currentUserId = gate.user.id,
                                    detail = socialState.activeChallengeDetail?.takeIf { it.challenge.id == route.challengeId },
                                    friends = socialState.friends,
                                    isLoading = socialState.challengeDetailLoading,
                                    onLoad = {
                                        viewModel.loadChallengeDetail(route.challengeId)
                                        if (socialState.friends.isEmpty()) viewModel.refreshFriends()
                                    },
                                    onSubmitProgress = { req -> viewModel.submitChallengeProgress(route.challengeId, req) },
                                    onSyncPhoneUsage = { serverToday, startEpoch, pkgs, tz, silent ->
                                        viewModel.syncPhoneUsageForChallenge(
                                            challengeId = route.challengeId,
                                            serverTodayEpoch = serverToday,
                                            startEpochDay = startEpoch,
                                            trackedPackages = pkgs,
                                            timezone = tz,
                                            silent = silent
                                        )
                                    },
                                    onRemoveMemberSubmission = { uid, name ->
                                        viewModel.removeMemberSubmission(route.challengeId, uid, name)
                                    },
                                    onUncheckToday = { viewModel.uncheckChallengeToday(route.challengeId) },
                                    onInviteFriends = { ids -> viewModel.inviteFriendsToChallenge(route.challengeId, ids) },
                                    onUpdateChallenge = { req, onDone -> viewModel.updateChallenge(route.challengeId, req, onDone) },
                                    onDeleteOrLeave = { isCreator ->
                                        viewModel.deleteOrLeaveChallenge(route.challengeId, isCreator) {
                                            navigateBack()
                                        }
                                    },
                                    onBack = ::navigateBack
                                )
                            }

                            ScreenRoute.Walkthrough -> {
                                WalkthroughScreen(
                                    onAllowNotifications = { onRequestNotificationPermission(false, null) },
                                    onCreateFirstHabit = {
                                        viewModel.completeWalkthrough()
                                        backStack = listOf(ScreenRoute.Home, ScreenRoute.AddEditHabit(null))
                                    },
                                    onBrowseTemplates = {
                                        viewModel.completeWalkthrough()
                                        backStack = listOf(ScreenRoute.Home)
                                        showTemplatesSheet = true
                                    },
                                    onFinish = {
                                        viewModel.completeWalkthrough()
                                        navigateBack()
                                    }
                                )
                            }

                            ScreenRoute.GuideHub -> {
                                GuideHubScreen(
                                    onReplayWalkthrough = { navigateTo(ScreenRoute.Walkthrough) },
                                    onOpenFeedback = { navigateTo(ScreenRoute.FeedbackRoadmap) },
                                    onBack = ::navigateBack
                                )
                            }

                            ScreenRoute.FeedbackRoadmap -> {
                                FeedbackRoadmapScreen(
                                    roadmapItems = socialState.roadmapItems,
                                    isLoading = socialState.roadmapLoading,
                                    isSubmitting = socialState.feedbackSubmitting,
                                    onRefreshRoadmap = viewModel::refreshRoadmap,
                                    onSubmitFeedback = viewModel::submitFeedback,
                                    onToggleVote = viewModel::toggleRoadmapVote,
                                    onBack = ::navigateBack
                                )
                            }

                            ScreenRoute.WrappedReview -> {
                                WrappedReviewScreen(
                                    uiState = uiState,
                                    onSharePng = { uri ->
                                        onShareFile(uri, "image/png", "Share DayMark Wrapped")
                                    },
                                    onBack = ::navigateBack
                                )
                            }

                            ScreenRoute.MasteryVault -> {
                                MasteryVaultScreen(
                                    uiState = uiState,
                                    onOpenHabitDetail = { navigateTo(ScreenRoute.HabitDetail(it)) },
                                    onBack = ::navigateBack
                                )
                            }

                            is ScreenRoute.RoutineRunner -> {
                                val dueNow = uiState.habits.filter { item ->
                                    com.daymark.app.domain.HabitStreakEngine.isDueOn(
                                        item.habit,
                                        uiState.allLogs,
                                        uiState.today,
                                        uiState.settings.weekStartDay
                                    )
                                }
                                RoutineRunnerScreen(
                                    routineLabel = route.routineLabel,
                                    habits = dueNow,
                                    today = uiState.today,
                                    onCompleteHabit = { habit -> viewModel.toggleHabit(habit, uiState.today, emitUndo = false) },
                                    onLaunchTimer = { hid -> navigateTo(ScreenRoute.FocusTimer(hid, uiState.today.toEpochDay())) },
                                    onBack = ::navigateBack
                                )
                            }
                        }
                    }
                }
            }

            if (socialState.pendingChallengeInviteCode != null && authGate is AuthGateState.Authenticated) {
                val cCode = socialState.pendingChallengeInviteCode!!
                AlertDialog(
                    onDismissRequest = viewModel::dismissPendingChallengeInviteCode,
                    containerColor = colors.surface,
                    title = { Text("Join Challenge?", fontWeight = FontWeight.ExtraBold, color = colors.textPrimary) },
                    text = {
                        Text(
                            "Join DayMark challenge \"$cCode\" and compete on the daily leaderboard?",
                            color = colors.textSecondary
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            viewModel.joinChallengeByCode(cCode) { cid ->
                                activeTab = 3
                                navigateTo(ScreenRoute.ChallengeDetail(cid))
                            }
                        }) {
                            Text("Join Challenge", color = colors.accent, fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = viewModel::dismissPendingChallengeInviteCode) {
                            Text("Cancel", color = colors.textSecondary)
                        }
                    }
                )
            }

            if (socialState.pendingInviteCode != null) {
                val inviteCode = socialState.pendingInviteCode!!
                AlertDialog(
                    onDismissRequest = viewModel::dismissPendingInviteCode,
                    containerColor = colors.surface,
                    title = { Text("Friend Invite", color = colors.textPrimary) },
                    text = {
                        Text(
                            "Send a friend request to invite code \"$inviteCode\"?",
                            color = colors.textSecondary
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = { viewModel.sendFriendRequestByCodeOrUsername(inviteCode) }) {
                            Text("Add Friend", color = colors.accent)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = viewModel::dismissPendingInviteCode) {
                            Text("Cancel", color = colors.textSecondary)
                        }
                    }
                )
            }
                } // end Authenticated
            } // end when(authGate)

            if (showThemeSheet) {
                ThemeBottomSheet(
                    settings = uiState.settings,
                    onSelectColor = viewModel::setAccentColor,
                    onSelectAppearance = viewModel::setAppearanceMode,
                    onSelectAtmosphere = viewModel::setThemeAtmosphere,
                    onDismiss = { showThemeSheet = false }
                )
            }
            if (showMoodSheet) {
                DailyMoodPulseSheet(
                    date = uiState.selectedDate,
                    existing = uiState.todayCheckIn,
                    onSave = { m, e, f, r ->
                        viewModel.saveDailyCheckIn(uiState.selectedDate, m, e, f, r)
                    },
                    onDismiss = { showMoodSheet = false }
                )
            }
            AnimatedVisibility(
                visible = showSpeedDial && currentRoute == ScreenRoute.Home,
                enter = fadeIn(tween(160)),
                exit = fadeOut(tween(130))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.56f))
                        .clickable { showSpeedDial = false }
                        .padding(bottom = 104.dp, start = 24.dp, end = 24.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(colors.surfaceOverlay)
                            .border(
                                1.dp,
                                Brush.verticalGradient(listOf(colors.specularTop, colors.specularBottom)),
                                RoundedCornerShape(24.dp)
                            )
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "QUICK LAUNCH",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp,
                            color = colors.accent,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            SpeedDialTile(
                                icon = Icons.Rounded.Add,
                                label = "New Habit",
                                tint = colors.accent,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    showSpeedDial = false
                                    navigateTo(ScreenRoute.AddEditHabit(null))
                                }
                            )
                            SpeedDialTile(
                                icon = Icons.Rounded.AutoAwesome,
                                label = "Templates",
                                tint = Color(0xFF42A5F5),
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    showSpeedDial = false
                                    showTemplatesSheet = true
                                }
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            SpeedDialTile(
                                icon = Icons.Rounded.PlayArrow,
                                label = "Routine",
                                tint = colors.success,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    showSpeedDial = false
                                    navigateTo(ScreenRoute.RoutineRunner("Today's Routine"))
                                }
                            )
                            SpeedDialTile(
                                icon = Icons.Rounded.WorkspacePremium,
                                label = "Vault",
                                tint = Color(0xFFE0B0FF),
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    showSpeedDial = false
                                    navigateTo(ScreenRoute.MasteryVault)
                                }
                            )
                            SpeedDialTile(
                                icon = Icons.Rounded.Mood,
                                label = "Mood",
                                tint = colors.freeze,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    showSpeedDial = false
                                    showMoodSheet = true
                                }
                            )
                        }
                    }
                }
            }
            if (showLayoutSheet) {
                LayoutBottomSheet(
                    currentLayout = uiState.settings.dashboardLayout,
                    showGridMonthLabels = uiState.settings.showGridMonthLabels,
                    gridYearMode = uiState.settings.gridYearMode,
                    onSelectLayout = viewModel::setDashboardLayout,
                    onToggleGridMonthLabels = viewModel::setShowGridMonthLabels,
                    onToggleGridYearMode = viewModel::setGridYearMode,
                    onDismiss = { showLayoutSheet = false }
                )
            }
            if (showWidgetsSheet) {
                WidgetsGalleryBottomSheet(
                    onDismiss = { showWidgetsSheet = false },
                    onStatusMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                )
            }
            if (showTemplatesSheet) {
                HabitTemplatesSheet(
                    actionLabel = "Add",
                    onSelectTemplate = { tpl ->
                        viewModel.addHabitFromTemplate(tpl)
                        showTemplatesSheet = false
                    },
                    onDismiss = { showTemplatesSheet = false }
                )
            }

            // Mandatory update modal whenever a new release is downloading or ready to install
            when (val u = updateState) {
                is UpdateCheckState.ReadyToInstall -> UpdateReadyDialog(
                    version = u.version,
                    features = u.features,
                    downloadProgressPercent = null,
                    onInstallNow = { onInstallUpdateApk(u.apkFile) },
                    onLater = {}
                )
                is UpdateCheckState.Downloading -> UpdateReadyDialog(
                    version = u.version,
                    features = u.features,
                    downloadProgressPercent = u.progressPercent,
                    onInstallNow = {},
                    onLater = {}
                )
                else -> Unit
            }

            ConfettiBurstOverlay(trigger = confettiCounter)

            if (isLocked && uiState.settings.appLockEnabled) {
                AppLockScreenOverlay(
                    biometricAvailable = biometricAvailable && uiState.settings.biometricEnabled,
                    hasPin = uiState.settings.hasPin,
                    onRequestBiometric = onRequestBiometricUnlock,
                    onVerifyPin = viewModel::verifyPinAndUnlock
                )
            }
        }
    }
}

@Composable
private fun SpeedDialTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surfaceElevated)
            .border(1.dp, colors.border, RoundedCornerShape(16.dp))
            .bouncyClick(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary, maxLines = 1)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DayMarkBottomNavBar(
    activeTab: Int,
    hapticsEnabled: Boolean = true,
    speedDialOpen: Boolean = false,
    onSelectTab: (Int) -> Unit,
    onAddClick: () -> Unit,
    onAddLongClick: () -> Unit = {}
) {
    val colors = LocalDayMarkColors.current
    val haptics = LocalHapticFeedback.current
    val fabRotation by animateFloatAsState(
        targetValue = if (speedDialOpen) 45f else 0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "fab_rot"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Transparent)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surfaceOverlay)
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(listOf(colors.specularTop, colors.specularBottom)),
                    shape = RoundedCornerShape(28.dp)
                )
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            DockTabButton(
                label = "Habits",
                active = activeTab == 0,
                onClick = {
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectTab(0)
                }
            ) {
                BottomGridIcon(
                    tint = if (activeTab == 0) colors.accent else colors.textMuted,
                    size = 21.dp
                )
            }

            DockTabButton(
                label = "Feed",
                active = activeTab == 1,
                onClick = {
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectTab(1)
                }
            ) {
                BottomTimelineIcon(
                    active = activeTab == 1,
                    activeColor = colors.accent,
                    inactiveColor = colors.textMuted,
                    size = 22.dp
                )
            }

            // Center glowing + button (Tap = New Habit/Challenge, Hold = Quick Speed-Dial)
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(colors.accent, colors.accent.copy(alpha = 0.82f))
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(18.dp))
                    .combinedClickable(
                        onClick = {
                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAddClick()
                        },
                        onLongClick = {
                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onAddLongClick()
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = if (activeTab == 3) "Create Challenge" else "Add Habit (hold for quick menu)",
                    tint = colors.onAccent,
                    modifier = Modifier
                        .size(26.dp)
                        .graphicsLayer { rotationZ = fabRotation }
                )
            }

            DockTabButton(
                label = "Friends",
                active = activeTab == 2,
                onClick = {
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectTab(2)
                }
            ) {
                Icon(
                    imageVector = Icons.Rounded.Groups,
                    contentDescription = "Friends",
                    tint = if (activeTab == 2) colors.accent else colors.textMuted,
                    modifier = Modifier.size(22.dp)
                )
            }

            DockTabButton(
                label = "Compete",
                active = activeTab == 3,
                onClick = {
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectTab(3)
                }
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = "Challenges",
                    tint = if (activeTab == 3) colors.accent else colors.textMuted,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun DockTabButton(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    val colors = LocalDayMarkColors.current
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (active) colors.accent.copy(alpha = 0.14f) else Color.Transparent)
            .bouncyClick(pressedScale = 0.92f, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        icon()
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
            color = if (active) colors.accent else colors.textMuted,
            maxLines = 1
        )
    }
}
