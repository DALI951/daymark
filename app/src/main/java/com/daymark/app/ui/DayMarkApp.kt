package com.daymark.app.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Timeline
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
import com.daymark.app.ui.components.ConfettiBurstOverlay
import com.daymark.app.ui.components.UpdateReadyDialog
import com.daymark.app.ui.screens.AddEditHabitScreen
import com.daymark.app.ui.screens.AppLockSettingsScreen
import com.daymark.app.ui.screens.ArchiveScreen
import com.daymark.app.ui.screens.CategoriesScreen
import com.daymark.app.ui.screens.GeneralSettingsScreen
import com.daymark.app.ui.screens.HabitDetailScreen
import com.daymark.app.ui.screens.HabitsDashboardScreen
import com.daymark.app.ui.screens.LayoutBottomSheet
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
import java.time.LocalDate

private sealed interface ScreenRoute {
    data object Home : ScreenRoute
    data class AddEditHabit(val habitId: Long? = null) : ScreenRoute
    data class HabitDetail(val habitId: Long) : ScreenRoute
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
    onRequestBiometricUnlock: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val confettiCounter by viewModel.confettiCounter.collectAsState()
    val updateState by viewModel.updateState.collectAsState()
    val showUpdateModal by viewModel.showUpdateModal.collectAsState()
    val isLocked by viewModel.isLocked.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Habits, 1 = Timeline & Analytics
    var backStack by remember { mutableStateOf<List<ScreenRoute>>(listOf(ScreenRoute.Home)) }
    val currentRoute = backStack.lastOrNull() ?: ScreenRoute.Home

    var showThemeSheet by remember { mutableStateOf(false) }
    var showLayoutSheet by remember { mutableStateOf(false) }
    var showWidgetsSheet by remember { mutableStateOf(false) }

    fun navigateTo(route: ScreenRoute) {
        backStack = backStack + route
    }

    fun navigateBack() {
        if (backStack.size > 1) {
            backStack = backStack.dropLast(1)
        }
    }

    // SAF Backup / Restore / Export launchers
    val backupJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let { viewModel.exportJsonBackup(it) } }

    val restoreJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { viewModel.restoreBackup(it) } }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> uri?.let { viewModel.exportCsv(it) } }

    val exportPdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri -> uri?.let { viewModel.exportPdf(it) } }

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

        // Smooth BackHandler across modals, sub-screens, and tabs
        BackHandler(
            enabled = showThemeSheet || showLayoutSheet || showWidgetsSheet || showUpdateModal ||
                backStack.size > 1 || activeTab != 0
        ) {
            when {
                showUpdateModal -> viewModel.dismissUpdateModal()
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
                                        onToggleChecklistItem = { h, date, idx -> viewModel.toggleChecklistItem(h, date, idx) },
                                        onSaveNote = { id, date, note -> viewModel.saveHabitNote(id, date, note) },
                                        onOpenHabitDetail = { navigateTo(ScreenRoute.HabitDetail(it)) },
                                        onSelectCategory = { viewModel.selectCategoryFilter(it) },
                                        onOpenLayoutPicker = { showLayoutSheet = true },
                                        onOpenShareProgress = { navigateTo(ScreenRoute.ShareProgress) },
                                        onOpenSettings = { navigateTo(ScreenRoute.Settings) },
                                        onOpenAddHabit = { navigateTo(ScreenRoute.AddEditHabit(null)) },
                                        onImportBackup = { restoreJsonLauncher.launch(arrayOf("*/*")) }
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
                                    onBack = ::navigateBack,
                                    onSave = { entity ->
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
                                        onToggleDate = { date -> viewModel.toggleHabit(detail.habit, date) }
                                    )
                                } else {
                                    LaunchedEffect(Unit) { navigateBack() }
                                }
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
                                    onBackupJson = { backupJsonLauncher.launch("daymark-backup-${LocalDate.now()}.json") },
                                    onRestoreJson = { restoreJsonLauncher.launch(arrayOf("*/*")) },
                                    onExportCsv = { exportCsvLauncher.launch("daymark-habits-${LocalDate.now()}.csv") },
                                    onExportPdf = { exportPdfLauncher.launch("daymark-report-${LocalDate.now()}.pdf") },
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
                                    onSoundChange = viewModel::setSoundEnabled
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

            // Bottom sheets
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

            // In-App Auto-Updater Modal (clean "New Features" bullets only + one-tap Install Now)
            val ready = updateState as? UpdateCheckState.ReadyToInstall
            if (showUpdateModal && ready != null) {
                UpdateReadyDialog(
                    version = ready.version,
                    features = ready.features,
                    onInstallNow = { viewModel.installDownloadedUpdate(ready.apkFile) },
                    onLater = viewModel::dismissUpdateModal
                )
            }

            // Confetti overlay
            ConfettiBurstOverlay(trigger = confettiCounter)

            // Full-screen Biometric / PIN App Lock Overlay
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

/**
 * Signature 3-item bottom navigation bar matching reference Screenshot_20261201_213611:
 * Left: Habits Grid | Center: White Rounded-Square (+) FAB | Right: Timeline & Analytics
 */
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
            .padding(horizontal = 36.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Habits Grid tab (matches reference Screenshot_20261201_213611)
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { onSelectTab(0) },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.GridView,
                contentDescription = "Habits",
                tint = if (activeTab == 0) colors.accent else colors.textMuted,
                modifier = Modifier.size(30.dp)
            )
        }

        // Center: Signature White Rounded-Square (+) FAB
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(if (colors.isDark) Color.White else Color(0xFF121212))
                .border(1.dp, colors.border, RoundedCornerShape(15.dp))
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

        // Right: Timeline & Analytics tab (rounded accent badge when active, matching reference)
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (activeTab == 1) colors.accent else Color.Transparent)
                .clickable { onSelectTab(1) },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Timeline,
                contentDescription = "Timeline & Analytics",
                tint = if (activeTab == 1) colors.onAccent else colors.textMuted,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
