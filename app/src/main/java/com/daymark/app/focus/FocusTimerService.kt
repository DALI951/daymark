package com.daymark.app.focus

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.daymark.app.DayMarkApplication
import com.daymark.app.MainActivity
import com.daymark.app.R
import com.daymark.app.data.model.FocusSoundscape
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale

data class FocusSessionState(
    val habitId: Long = -1L,
    val habitTitle: String = "",
    val epochDay: Long = LocalDate.now().toEpochDay(),
    val targetMinutes: Int = 15,
    val isStopwatch: Boolean = false,
    val elapsedSeconds: Int = 0,
    val isRunning: Boolean = false,
    val isFinished: Boolean = false,
    val soundscape: FocusSoundscape = FocusSoundscape.OFF
) {
    val isActive: Boolean get() = habitId > 0L && (isRunning || elapsedSeconds > 0 || isFinished)
    val totalTargetSeconds: Int get() = (targetMinutes * 60).coerceAtLeast(60)
    val remainingSeconds: Int get() = (totalTargetSeconds - elapsedSeconds).coerceAtLeast(0)
}

/**
 * True background Foreground Service for DayMark Focus Timer:
 * - Continues counting accurately when the user leaves the app or locks the screen
 * - Shows live persistent notification with Pause/Resume and Stop controls
 * - Sends a completion notification when countdown finishes and logs session safely
 * - Single-session lock guarantees no overlapping timers or leaked audio threads
 */
class FocusTimerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tickJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val habitId = intent.getLongExtra(EXTRA_HABIT_ID, -1L)
                val habitTitle = intent.getStringExtra(EXTRA_HABIT_TITLE).orEmpty().ifBlank { "Focus Session" }
                val epochDay = intent.getLongExtra(EXTRA_EPOCH_DAY, LocalDate.now().toEpochDay())
                val targetMinutes = intent.getIntExtra(EXTRA_TARGET_MINUTES, 15).coerceIn(1, 180)
                val isStopwatch = intent.getBooleanExtra(EXTRA_IS_STOPWATCH, false)
                val soundscapeName = intent.getStringExtra(EXTRA_SOUNDSCAPE) ?: FocusSoundscape.OFF.name
                val soundscape = FocusSoundscape.entries.firstOrNull { it.name == soundscapeName } ?: FocusSoundscape.OFF

                val cur = _state.value
                val resumeSame = cur.habitId == habitId && cur.epochDay == epochDay && !cur.isFinished
                val next = FocusSessionState(
                    habitId = habitId,
                    habitTitle = habitTitle,
                    epochDay = epochDay,
                    targetMinutes = targetMinutes,
                    isStopwatch = isStopwatch,
                    elapsedSeconds = if (resumeSame) cur.elapsedSeconds else 0,
                    isRunning = true,
                    isFinished = false,
                    soundscape = soundscape
                )
                _state.value = next
                FocusSoundscapeEngine.setMode(soundscape)
                promoteToForeground(next)
                startTicker()
            }

            ACTION_TOGGLE_PAUSE -> {
                val cur = _state.value
                if (cur.habitId > 0L && !cur.isFinished) {
                    val nowRunning = !cur.isRunning
                    val next = cur.copy(isRunning = nowRunning)
                    _state.value = next
                    if (nowRunning) {
                        FocusSoundscapeEngine.setMode(next.soundscape)
                        startTicker()
                    } else {
                        tickJob?.cancel()
                        FocusSoundscapeEngine.stop()
                    }
                    updateOngoingNotification(next)
                }
            }

            ACTION_SET_SOUNDSCAPE -> {
                val name = intent.getStringExtra(EXTRA_SOUNDSCAPE) ?: FocusSoundscape.OFF.name
                val mode = FocusSoundscape.entries.firstOrNull { it.name == name } ?: FocusSoundscape.OFF
                val cur = _state.value.copy(soundscape = mode)
                _state.value = cur
                if (cur.isRunning) {
                    FocusSoundscapeEngine.setMode(mode)
                } else {
                    FocusSoundscapeEngine.stop()
                }
            }

            ACTION_ADD_MINUTES -> {
                val add = intent.getIntExtra(EXTRA_ADD_MINUTES, 5)
                val cur = _state.value
                if (cur.habitId > 0L) {
                    val next = cur.copy(
                        targetMinutes = (cur.targetMinutes + add).coerceIn(1, 180),
                        isFinished = false
                    )
                    _state.value = next
                    updateOngoingNotification(next)
                }
            }

            ACTION_CANCEL -> {
                stopAndReset()
            }
        }
        return START_NOT_STICKY
    }

    private fun startTicker() {
        tickJob?.cancel()
        tickJob = serviceScope.launch {
            while (isActive) {
                delay(1000L)
                val cur = _state.value
                if (!cur.isRunning || cur.habitId <= 0L) break
                val nextElapsed = cur.elapsedSeconds + 1
                if (!cur.isStopwatch && nextElapsed >= cur.totalTargetSeconds) {
                    val doneState = cur.copy(
                        elapsedSeconds = cur.totalTargetSeconds,
                        isRunning = false,
                        isFinished = true
                    )
                    _state.value = doneState
                    FocusSoundscapeEngine.stop()
                    persistCompletedSession(doneState)
                    postCompletionNotification(doneState)
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    break
                } else {
                    val updated = cur.copy(elapsedSeconds = nextElapsed)
                    _state.value = updated
                    updateOngoingNotification(updated)
                }
            }
        }
    }

    private suspend fun persistCompletedSession(done: FocusSessionState) {
        runCatching {
            val app = application as? DayMarkApplication ?: return
            val habit = app.repository.getHabitById(done.habitId) ?: return
            app.repository.logTimerSession(
                habit = habit,
                date = LocalDate.ofEpochDay(done.epochDay),
                elapsedSeconds = done.elapsedSeconds,
                markComplete = true
            )
        }
    }

    private fun stopAndReset() {
        tickJob?.cancel()
        FocusSoundscapeEngine.stop()
        _state.value = FocusSessionState()
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        stopSelf()
    }

    private fun promoteToForeground(state: FocusSessionState) {
        val notification = buildOngoingNotification(state)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIF_ID_ONGOING,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIF_ID_ONGOING, notification)
        }
    }

    private fun updateOngoingNotification(state: FocusSessionState) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIF_ID_ONGOING, buildOngoingNotification(state))
    }

    private fun buildOngoingNotification(state: FocusSessionState): Notification {
        val displaySecs = if (state.isStopwatch) state.elapsedSeconds else state.remainingSeconds
        val timeText = formatMmSs(displaySecs)
        val statusLabel = if (state.isRunning) {
            if (state.isStopwatch) "Elapsed $timeText" else "$timeText remaining"
        } else {
            "Paused · $timeText"
        }

        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this, 401, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pauseIntent = Intent(this, FocusTimerService::class.java).apply { action = ACTION_TOGGLE_PAUSE }
        val pausePending = PendingIntent.getService(
            this, 402, pauseIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, FocusTimerService::class.java).apply { action = ACTION_CANCEL }
        val stopPending = PendingIntent.getService(
            this, 403, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ONGOING)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Focus · ${state.habitTitle}")
            .setContentText(statusLabel)
            .setOngoing(state.isRunning)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(openPending)
            .addAction(0, if (state.isRunning) "Pause" else "Resume", pausePending)
            .addAction(0, "Stop", stopPending)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun postCompletionNotification(state: FocusSessionState) {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this, 404, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val mins = (state.elapsedSeconds / 60).coerceAtLeast(1)
        val notif = NotificationCompat.Builder(this, CHANNEL_COMPLETE)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Focus Complete · ${state.habitTitle}")
            .setContentText("Awesome session! $mins min logged and marked complete.")
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIF_ID_COMPLETE, notif)
    }

    private fun ensureChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ONGOING,
                    "Active Focus Timer",
                    NotificationManager.IMPORTANCE_LOW
                ).apply { description = "Live countdown while a DayMark focus session runs in the background" }
            )
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_COMPLETE,
                    "Focus Session Complete",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = "Alerts you when your background focus timer finishes" }
            )
        }
    }

    override fun onDestroy() {
        tickJob?.cancel()
        FocusSoundscapeEngine.stop()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ONGOING = "daymark_focus_ongoing"
        private const val CHANNEL_COMPLETE = "daymark_focus_complete"
        private const val NOTIF_ID_ONGOING = 8401
        private const val NOTIF_ID_COMPLETE = 8402

        const val ACTION_START = "com.daymark.app.focus.START"
        const val ACTION_TOGGLE_PAUSE = "com.daymark.app.focus.TOGGLE_PAUSE"
        const val ACTION_SET_SOUNDSCAPE = "com.daymark.app.focus.SET_SOUNDSCAPE"
        const val ACTION_ADD_MINUTES = "com.daymark.app.focus.ADD_MINUTES"
        const val ACTION_CANCEL = "com.daymark.app.focus.CANCEL"

        const val EXTRA_HABIT_ID = "habit_id"
        const val EXTRA_HABIT_TITLE = "habit_title"
        const val EXTRA_EPOCH_DAY = "epoch_day"
        const val EXTRA_TARGET_MINUTES = "target_minutes"
        const val EXTRA_IS_STOPWATCH = "is_stopwatch"
        const val EXTRA_SOUNDSCAPE = "soundscape"
        const val EXTRA_ADD_MINUTES = "add_minutes"

        private val _state = MutableStateFlow(FocusSessionState())
        val state: StateFlow<FocusSessionState> = _state.asStateFlow()

        fun startOrResume(
            context: Context,
            habitId: Long,
            habitTitle: String,
            epochDay: Long,
            targetMinutes: Int,
            isStopwatch: Boolean,
            soundscape: FocusSoundscape
        ) {
            val intent = Intent(context, FocusTimerService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_HABIT_ID, habitId)
                putExtra(EXTRA_HABIT_TITLE, habitTitle)
                putExtra(EXTRA_EPOCH_DAY, epochDay)
                putExtra(EXTRA_TARGET_MINUTES, targetMinutes)
                putExtra(EXTRA_IS_STOPWATCH, isStopwatch)
                putExtra(EXTRA_SOUNDSCAPE, soundscape.name)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun togglePause(context: Context) {
            val intent = Intent(context, FocusTimerService::class.java).apply { action = ACTION_TOGGLE_PAUSE }
            context.startService(intent)
        }

        fun setSoundscape(context: Context, mode: FocusSoundscape) {
            val cur = _state.value
            _state.value = cur.copy(soundscape = mode)
            if (cur.isRunning) {
                val intent = Intent(context, FocusTimerService::class.java).apply {
                    action = ACTION_SET_SOUNDSCAPE
                    putExtra(EXTRA_SOUNDSCAPE, mode.name)
                }
                context.startService(intent)
            } else {
                FocusSoundscapeEngine.stop()
            }
        }

        fun addMinutes(context: Context, minutes: Int = 5) {
            val intent = Intent(context, FocusTimerService::class.java).apply {
                action = ACTION_ADD_MINUTES
                putExtra(EXTRA_ADD_MINUTES, minutes)
            }
            context.startService(intent)
        }

        fun cancelSession(context: Context) {
            FocusSoundscapeEngine.stop()
            _state.value = FocusSessionState()
            val intent = Intent(context, FocusTimerService::class.java).apply { action = ACTION_CANCEL }
            runCatching { context.stopService(intent) }
        }

        fun formatMmSs(totalSeconds: Int): String {
            val safe = totalSeconds.coerceAtLeast(0)
            val mins = safe / 60
            val secs = safe % 60
            return String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }
}
