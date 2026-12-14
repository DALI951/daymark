package com.daymark.app.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.daymark.app.ui.components.AppLockScreenOverlay
import com.daymark.app.ui.components.BottomGridIcon
import com.daymark.app.ui.components.BottomTimelineIcon
import com.daymark.app.ui.components.ConfettiBurstOverlay
import com.daymark.app.ui.components.UpdateReadyDialog
import com.daymark.app.ui.screens.AddEditHabitScreen
import com.daymark.app.ui.screens.AppLockSettingsScreen
import com.daymark.app.ui.screens.ArchiveScreen
import com.daymark.app.ui.screens.CategoriesScreen
import com.daymark.app.ui.screens.FocusTimerScreen
import com.daymark.app.ui.screens.GeneralSettingsScreen
import com.daymark.app.ui.screens.HabitAnalyticsScreen
import com.daymark.app.ui.screens.HabitDetailScreen
import com.daymark.app.ui.screens.HabitScoreScreen
import com.daymark.app.ui.screens.HabitTemplatesSheet
import com.daymark.app.ui.screens.HabitsDashboardScreen
import com.daymark.app.ui.screens.LayoutBottomSheet
import com.daymark.app.ui.screens.NoteEditorScreen
import com.daymark.app.ui.screens.RearrangeHabitsScreen
import com.daymark.app.ui.screens.SettingsScreen
import com.daymark.app.ui.screens.ShareProgressScreen
import com.daymark.app.ui.screens.ThemeBottomSheet
import com.daymark.app.ui.screens.TimelineAnalyticsScreen
import com.daymark.app.ui.screens.WidgetsGalleryBottomSheet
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
    val confettiCounter by viewModel.confettiCounter.collectAsState()
    val updateState by viewModel.updateState.collectAsState()
    val showUpdateModal by viewModel.showUpdateModal.collectAsState()
    val isLocked by viewModel.isLocked.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Habits, 1 = Timeline
    var backStack by remember { mutableStateOf<List<ScreenRoute>>(listOf(ScreenRoute.Home)) }
    val currentRoute = backStack.lastOrNull() ?: ScreenRoute.Home

    var showThemeSheet by remember { mutableStateOf(false) }
    var showLayoutSheet by remember { mutableStateOf(false) }
    var showWidgetsSheet by remember { mutableStateOf(false) }
    var showTemplatesSheet by remember { mutableStateOf(false) }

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

    DayMarkTheme(
        appearanceMode = uiState.settings.appearanceMode,
        accentColorHex = uiState.settings.accentColorHex
    ) {
        val colors = LocalDayMarkColors.current

        BackHandler(
            enabled = showThemeSheet || showLayoutSheet || showWidgetsSheet || showTemplatesSheet || showUpdateModal ||
                backStack.size > 1 || activeTab != 0
        ) {
            when {
                showUpdateModal -> viewModel.dismissUpdateModal()
                showTemplatesSheet -> showTemplatesSheet = false
                showThemeSheet -> showThemeSheet = false
                showLayoutSheet -> showLayoutSheet = false
                showWidgetsSheet -> showWidgetsSheet = false
                backStack.size > 1 -> navigateBack()
                activeTab != 0 -> activeTab = 0
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
        ) {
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
                            onSelectTab = { activeTab = it },
                            onAddHabitClick = { navigateTo(ScreenRoute.AddEditHabit(null)) }
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    Crossfade(targetState = currentRoute, label = "screen_route") { route ->
                        when (route) {
                            ScreenRoute.Home -> {
                                if (activeTab == 0) {
                                    HabitsDashboardScreen(
                                        uiState = uiState,
                                        onSelectDate = viewModel::selectDate,
                                        onToggleHabit = { habit, date -> viewModel.toggleHabit(habit, date) },
                                        onSetHabitCount = { habit, date, c -> viewModel.setHabitCount(habit, date, c) },
                                        onToggleChecklistItem = { h, date, idx -> viewModel.toggleChecklistItem(h, date, idx) },
                                        onToggleFreeze = { habit, date -> viewModel.toggleFreeze(habit, date) },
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
                                        onOpenSettings = { navigateTo(ScreenRoute.Settings) },
                                        onOpenAddHabit = { navigateTo(ScreenRoute.AddEditHabit(null)) },
                                        onOpenTemplates = { showTemplatesSheet = true },
                                        onImportBackup = {
                                            onSuppressRelock()
                                            restoreBackupLauncher.launch(arrayOf("*/*"))
                                        }
                                    )
                                } else {
                                    TimelineAnalyticsScreen(
                                        uiState = uiState,
                                        onOpenHabitDetail = { navigateTo(ScreenRoute.HabitDetail(it)) },
                                        onOpenShareProgress = { navigateTo(ScreenRoute.ShareProgress) },
                                        onOpenSettings = { navigateTo(ScreenRoute.Settings) }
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
                                    updateState = updateState,
                                    onBack = ::navigateBack,
                                    onOpenShareProgress = { navigateTo(ScreenRoute.ShareProgress) },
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
                        }
                    }
                }
            }

            if (showThemeSheet) {
                ThemeBottomSheet(
                    settings = uiState.settings,
                    onSelectColor = viewModel::setAccentColor,
                    onSelectAppearance = viewModel::setAppearanceMode,
                    onDismiss = { showThemeSheet = false }
                )
            }
            if (showLayoutSheet) {
                LayoutBottomSheet(
                    currentLayout = uiState.settings.dashboardLayout,
                    onSelectLayout = viewModel::setDashboardLayout,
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

            if (showUpdateModal) {
                when (val u = updateState) {
                    is UpdateCheckState.ReadyToInstall -> UpdateReadyDialog(
                        version = u.version,
                        features = u.features,
                        downloadProgressPercent = null,
                        onInstallNow = { onInstallUpdateApk(u.apkFile) },
                        onLater = viewModel::dismissUpdateModal
                    )
                    is UpdateCheckState.Downloading -> UpdateReadyDialog(
                        version = u.version,
                        features = u.features,
                        downloadProgressPercent = u.progressPercent,
                        onInstallNow = {},
                        onLater = viewModel::dismissUpdateModal
                    )
                    else -> Unit
                }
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
private fun DayMarkBottomNavBar(
    activeTab: Int,
    onSelectTab: (Int) -> Unit,
    onAddHabitClick: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.background)
            .padding(horizontal = 48.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { onSelectTab(0) },
            contentAlignment = Alignment.Center
        ) {
            BottomGridIcon(
                tint = if (activeTab == 0) colors.accent else colors.textMuted,
                size = 27.dp
            )
        }

        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (colors.isDark) Color.White else Color(0xFF121212))
                .clickable(onClick = onAddHabitClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Add Habit",
                tint = if (colors.isDark) Color.Black else Color.White,
                modifier = Modifier.size(28.dp)
            )
        }

        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { onSelectTab(1) },
            contentAlignment = Alignment.Center
        ) {
            BottomTimelineIcon(
                active = activeTab == 1,
                activeColor = colors.accent,
                inactiveColor = colors.textMuted,
                size = 28.dp
            )
        }
    }
}
