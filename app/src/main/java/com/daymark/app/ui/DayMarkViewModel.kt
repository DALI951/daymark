package com.daymark.app.ui

import android.app.Application
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.daymark.app.DayMarkApplication
import com.daymark.app.data.backup.BackupExportManager
import com.daymark.app.data.model.AppearanceMode
import com.daymark.app.data.model.AutoLockTimeout
import com.daymark.app.data.model.CategoryEntity
import com.daymark.app.data.model.DashboardLayout
import com.daymark.app.data.model.HabitEntity
import com.daymark.app.data.model.HabitLogEntity
import com.daymark.app.data.prefs.UserSettings
import com.daymark.app.domain.HabitStats
import com.daymark.app.domain.HabitStreakEngine
import com.daymark.app.domain.TimelineEvent
import com.daymark.app.security.AppLockManager
import com.daymark.app.update.AppUpdateManager
import com.daymark.app.update.UpdateCheckState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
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
    val timelineEvents: List<TimelineEvent> = emptyList(),
    val settings: UserSettings = UserSettings(),
    val selectedCategoryId: Long? = null,
    val today: LocalDate = LocalDate.now(),
    val selectedDate: LocalDate = LocalDate.now()
)

class DayMarkViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as DayMarkApplication
    private val repository = app.repository
    private val prefs = app.preferences
    private val updateManager = AppUpdateManager(application)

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

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    val uiState: StateFlow<DayMarkUiState> = combine(
        combine(
            repository.activeHabitsFlow,
            repository.archivedHabitsFlow,
            repository.allLogsFlow,
            repository.categoriesFlow
        ) { active, archived, logs, cats -> Quad(active, archived, logs, cats) },
        prefs.settingsFlow,
        selectedCategoryId,
        todayFlow,
        selectedDateFlow
    ) { data, settings, selCat, today, selDate ->
        val (active, archived, logs, cats) = data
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
            timelineEvents = timeline,
            settings = settings,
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
        checkForUpdates(silent = true)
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

    fun onAppForegrounded() {
        refreshToday()
        viewModelScope.launch {
            val s = prefs.currentSettings()
            if (!s.appLockEnabled) {
                _isLocked.value = false
                return@launch
            }
            if (s.autoLockTimeout == AutoLockTimeout.OFF) return@launch
            val lastBg = s.lastBackgroundTimeMs
            if (lastBg > 0L) {
                val elapsed = System.currentTimeMillis() - lastBg
                if (elapsed >= s.autoLockTimeout.delayMs) {
                    _isLocked.value = true
                }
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
    fun toggleHabit(habit: HabitEntity, date: LocalDate = LocalDate.now()) {
        viewModelScope.launch {
            val becameCompleted = repository.toggleOrIncrementHabit(habit, date)
            if (becameCompleted) {
                triggerCelebration()
            }
        }
    }

    fun setHabitCount(habit: HabitEntity, date: LocalDate, count: Int) {
        viewModelScope.launch {
            val becameCompleted = repository.setHabitCount(habit, date, count)
            if (becameCompleted) {
                triggerCelebration()
            }
        }
    }

    fun toggleChecklistItem(habit: HabitEntity, date: LocalDate, itemIndex: Int) {
        viewModelScope.launch {
            val becameCompleted = repository.toggleChecklistItem(habit, date, itemIndex)
            if (becameCompleted) {
                triggerCelebration()
            }
        }
    }

    fun saveHabitNote(habitId: Long, date: LocalDate, note: String) {
        viewModelScope.launch {
            repository.saveNote(habitId, date, note)
            _snackbarEvents.tryEmit("Note saved")
        }
    }

    fun saveHabit(habit: HabitEntity, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveHabit(habit)
            _snackbarEvents.tryEmit(if (habit.id == 0L) "Habit added" else "Habit updated")
            onSaved()
        }
    }

    fun archiveHabit(habitId: Long, archived: Boolean) {
        viewModelScope.launch {
            repository.archiveHabit(habitId, archived)
            _snackbarEvents.tryEmit(if (archived) "Habit archived" else "Habit restored")
        }
    }

    fun deleteHabitPermanently(habitId: Long) {
        viewModelScope.launch {
            repository.deleteHabitPermanently(habitId)
            _snackbarEvents.tryEmit("Habit deleted")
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
            _snackbarEvents.tryEmit("Category saved")
        }
    }

    fun deleteCategory(category: CategoryEntity) {
        viewModelScope.launch {
            if (selectedCategoryId.value == category.id) {
                selectedCategoryId.value = null
            }
            repository.deleteCategory(category)
            _snackbarEvents.tryEmit("Category removed")
        }
    }

    // Settings
    fun setAccentColor(colorHex: Long) = viewModelScope.launch { prefs.setAccentColor(colorHex) }
    fun setAppearanceMode(mode: AppearanceMode) = viewModelScope.launch { prefs.setAppearanceMode(mode) }
    fun setDashboardLayout(layout: DashboardLayout) = viewModelScope.launch { prefs.setDashboardLayout(layout) }
    fun setWeekStartDay(dayIso: Int) = viewModelScope.launch { prefs.setWeekStartDay(dayIso) }
    fun setShowAddNoteButton(enabled: Boolean) = viewModelScope.launch { prefs.setShowAddNoteButton(enabled) }
    fun setConfettiEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setConfettiEnabled(enabled) }
    fun setSoundEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setSoundEnabled(enabled) }
    fun setLanguageLabel(label: String) = viewModelScope.launch { prefs.setLanguageLabel(label) }

    // App Lock Settings
    fun setAppLockEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setAppLockEnabled(enabled) }
    fun setBiometricEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setBiometricEnabled(enabled) }
    fun setAutoLockTimeout(timeout: AutoLockTimeout) = viewModelScope.launch { prefs.setAutoLockTimeout(timeout) }
    fun setNewPin(pin: String) = viewModelScope.launch {
        val (hash, salt) = AppLockManager.createSaltedPinHash(pin)
        prefs.setPin(hash, salt)
        _snackbarEvents.tryEmit("4-digit PIN saved")
    }
    fun clearPin() = viewModelScope.launch {
        prefs.clearPin()
        _snackbarEvents.tryEmit("PIN removed")
    }

    // Backup & Export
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
                _snackbarEvents.tryEmit("JSON backup saved")
            }.onFailure {
                _snackbarEvents.tryEmit("Backup failed: ${it.message}")
            }
        }
    }

    fun restoreBackup(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val (cats, habits, logs) = BackupExportManager.readAnyBackup(app, uri)
                repository.restoreAllData(cats, habits, logs)
                Triple(cats.size, habits.size, logs.size)
            }.onSuccess { (_, habitCount, logCount) ->
                _snackbarEvents.tryEmit("Imported $habitCount habits & $logCount check-ins")
            }.onFailure {
                _snackbarEvents.tryEmit("Import failed: ${it.message}")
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
                _snackbarEvents.tryEmit("CSV exported")
            }.onFailure {
                _snackbarEvents.tryEmit("CSV export failed: ${it.message}")
            }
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
                _snackbarEvents.tryEmit("PDF report exported")
            }.onFailure {
                _snackbarEvents.tryEmit("PDF export failed: ${it.message}")
            }
        }
    }

    // Auto-Updater
    fun checkForUpdates(silent: Boolean = false) {
        viewModelScope.launch {
            _updateState.value = UpdateCheckState.Checking
            val state = updateManager.checkAndAutoDownload(
                onProgress = { ver, pct ->
                    _updateState.value = UpdateCheckState.Downloading(ver, pct)
                }
            )
            _updateState.value = state
            when (state) {
                is UpdateCheckState.ReadyToInstall -> {
                    _showUpdateModal.value = true
                }
                is UpdateCheckState.UpToDate -> {
                    if (!silent) _snackbarEvents.tryEmit("You're on the latest version")
                }
                is UpdateCheckState.Error -> {
                    if (!silent) _snackbarEvents.tryEmit(state.message)
                }
                else -> Unit
            }
        }
    }

    fun dismissUpdateModal() {
        _showUpdateModal.value = false
    }

    fun installDownloadedUpdate(apkFile: File) {
        updateManager.installApk(apkFile)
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
}
