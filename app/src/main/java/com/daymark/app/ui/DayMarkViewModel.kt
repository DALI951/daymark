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
import com.daymark.app.data.model.DashboardLayout
import com.daymark.app.data.model.HabitEntity
import com.daymark.app.data.model.HabitLogEntity
import com.daymark.app.data.prefs.UserSettings
import com.daymark.app.domain.HabitStats
import com.daymark.app.domain.HabitStreakEngine
import com.daymark.app.domain.TimelineEvent
import com.daymark.app.reminders.HabitReminderScheduler
import com.daymark.app.security.AppLockManager
import com.daymark.app.ui.screens.HabitTemplate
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

    private var updateCheckInFlight = false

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

    fun toggleFreeze(habit: HabitEntity, date: LocalDate) {
        viewModelScope.launch {
            val (_, msg) = repository.toggleFreeze(habit, date)
            notifyUser(msg)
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
            onDone()
        }
    }

    fun resetQuitHabit(habit: HabitEntity, triggerNote: String) {
        viewModelScope.launch {
            repository.resetQuitHabit(habit, triggerNote, uiState.value.today)
            notifyUser("Clean timer reset — fresh start!")
        }
    }

    fun addHabitFromTemplate(template: HabitTemplate) {
        viewModelScope.launch {
            repository.saveHabit(template.toHabitEntity())
            notifyUser("Added \"${template.title}\"")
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
            onSaved()
        }
    }

    fun archiveHabit(habitId: Long, archived: Boolean) {
        viewModelScope.launch {
            repository.archiveHabit(habitId, archived)
            notifyUser(if (archived) "Habit archived" else "Habit restored")
        }
    }

    fun deleteHabitPermanently(habitId: Long) {
        viewModelScope.launch {
            repository.deleteHabitPermanently(habitId)
            notifyUser("Habit deleted")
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
        }
    }

    fun deleteCategory(category: CategoryEntity) {
        viewModelScope.launch {
            if (selectedCategoryId.value == category.id) {
                selectedCategoryId.value = null
            }
            repository.deleteCategory(category)
            notifyUser("Category removed")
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
}
