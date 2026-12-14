package com.daymark.app.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.daymark.app.MainActivity
import com.daymark.app.R
import com.daymark.app.data.db.DayMarkDatabase
import com.daymark.app.data.model.HabitEntity
import com.daymark.app.data.model.HabitLogEntity
import com.daymark.app.data.model.TrackingType
import com.daymark.app.data.prefs.UserPreferences
import com.daymark.app.domain.HabitStreakEngine
import com.daymark.app.widget.DayMarkWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale

data class ReminderSlot(
    val targetDate: LocalDate,
    val offsetMinutes: Int,
    val triggerDateTime: LocalDateTime
)

/**
 * Pure Kotlin reminder cascade calculator (100% unit-testable):
 * - Pre-reminders: -60m, -45m, -30m, -15m, -5m before the scheduled reminder time
 * - Exact time: 0m ("Time for <Habit> NOW!")
 * - Persistent follow-ups: +15m, +30m, +45m, +60m ... every 15 minutes until checked off or day ends!
 * - Automatically skips days the habit isn't scheduled, or already completed/frozen!
 */
object ReminderCascadeEngine {

    val PRE_OFFSETS_MINUTES: List<Int> = listOf(-60, -45, -30, -15, -5)
    const val FOLLOW_UP_STEP_MINUTES: Int = 15
    const val MAX_FOLLOW_UP_STEPS: Int = 48 // up to 12 hours of 15-min nudges within the same day

    fun nextReminderSlot(
        habit: HabitEntity,
        logs: List<HabitLogEntity>,
        now: LocalDateTime,
        weekStartDay: Int = 1,
        snoozeUntil: LocalDateTime? = null
    ): ReminderSlot? {
        if (habit.isArchived || !habit.reminderEnabled) return null

        val effectiveNow = if (snoozeUntil != null && snoozeUntil.isAfter(now)) snoozeUntil else now
        val today = now.toLocalDate()
        val reminderTime = LocalTime.of(
            habit.reminderHour.coerceIn(0, 23),
            habit.reminderMinute.coerceIn(0, 59)
        )

        for (dayOffset in 0L..40L) {
            val targetDate = today.plusDays(dayOffset)
            if (!HabitStreakEngine.isDueOn(habit, logs, targetDate, weekStartDay)) {
                continue
            }
            val targetDateTime = LocalDateTime.of(targetDate, reminderTime)

            // 1. Pre-reminders (-60, -45, -30, -15, -5)
            for (offset in PRE_OFFSETS_MINUTES) {
                val trigger = targetDateTime.plusMinutes(offset.toLong())
                if (trigger.isAfter(effectiveNow)) {
                    return ReminderSlot(targetDate, offset, trigger)
                }
            }

            // 2. Exact scheduled time (0)
            if (targetDateTime.isAfter(effectiveNow)) {
                return ReminderSlot(targetDate, 0, targetDateTime)
            }

            // 3. Overdue persistent follow-ups every 15 min until end of targetDate
            for (step in 1..MAX_FOLLOW_UP_STEPS) {
                val offset = step * FOLLOW_UP_STEP_MINUTES
                val trigger = targetDateTime.plusMinutes(offset.toLong())
                if (trigger.toLocalDate() != targetDate) break
                if (trigger.isAfter(effectiveNow)) {
                    return ReminderSlot(targetDate, offset, trigger)
                }
            }
        }
        return null
    }

    fun buildNotificationCopy(habit: HabitEntity, offsetMinutes: Int): Pair<String, String> {
        val timeStr = String.format(Locale.US, "%02d:%02d", habit.reminderHour, habit.reminderMinute)
        val cueSuffix = habit.cueTrigger.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()

        return when {
            offsetMinutes <= -60 -> {
                "In 1 hour · ${habit.title}" to
                    "Scheduled at $timeStr$cueSuffix. Get ready so you don't miss it!"
            }
            offsetMinutes in -59..-40 -> {
                "45 min left · ${habit.title}" to
                    "Coming up at $timeStr$cueSuffix. Stay on track!"
            }
            offsetMinutes in -39..-25 -> {
                "30 min left · ${habit.title}" to
                    "Half an hour before $timeStr$cueSuffix — prepare now!"
            }
            offsetMinutes in -24..-10 -> {
                "Almost time! 15 min · ${habit.title}" to
                    "Starts soon at $timeStr$cueSuffix. Get set!"
            }
            offsetMinutes in -9..-1 -> {
                "Starting in ${-offsetMinutes} min! · ${habit.title}" to
                    "Right around the corner at $timeStr$cueSuffix — let's go!"
            }
            offsetMinutes == 0 -> {
                "Time for ${habit.title} NOW!" to
                    "It's $timeStr$cueSuffix. Tap ✓ Mark Done once you finish!"
            }
            else -> {
                val overdue = formatDurationShort(offsetMinutes)
                "Overdue ($overdue) · ${habit.title}" to
                    "Still unchecked since $timeStr! Check it off to stop reminders and keep your streak."
            }
        }
    }

    fun formatDurationShort(minutes: Int): String {
        val safe = minutes.coerceAtLeast(1)
        val h = safe / 60
        val m = safe % 60
        return when {
            h == 0 -> "$m min"
            m == 0 -> "${h}h"
            else -> "${h}h ${m}m"
        }
    }
}

/**
 * Exact AlarmManager receiver for habit cascade reminders and evening Streak Saver alerts.
 */
class HabitAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val action = intent.action

        CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
            try {
                when (action) {
                    ACTION_HABIT_REMINDER -> {
                        val habitId = intent.getLongExtra(EXTRA_HABIT_ID, -1L)
                        val offsetMinutes = intent.getIntExtra(EXTRA_OFFSET_MINUTES, 0)
                        val targetEpochDay = intent.getLongExtra(EXTRA_TARGET_EPOCH_DAY, LocalDate.now().toEpochDay())
                        if (habitId > 0L) {
                            handleHabitAlarm(appContext, habitId, offsetMinutes, LocalDate.ofEpochDay(targetEpochDay))
                        }
                    }
                    ACTION_STREAK_SAVER -> {
                        handleStreakSaverAlarm(appContext)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun handleHabitAlarm(
        context: Context,
        habitId: Long,
        offsetMinutes: Int,
        targetDate: LocalDate
    ) {
        val db = DayMarkDatabase.getInstance(context)
        val habit = db.dao().getHabitById(habitId) ?: return
        if (habit.isArchived || !habit.reminderEnabled) {
            HabitReminderScheduler.cancel(context, habitId)
            return
        }

        val allLogs = db.dao().getAllLogsSync()
        val settings = runCatching { UserPreferences(context).currentSettings() }.getOrNull()
        val weekStart = settings?.weekStartDay ?: 1

        if (HabitStreakEngine.isDueOn(habit, allLogs, targetDate, weekStart)) {
            HabitReminderScheduler.postHabitNotification(
                context = context,
                habit = habit,
                targetDate = targetDate,
                offsetMinutes = offsetMinutes
            )
        } else {
            HabitReminderScheduler.dismissNotification(context, habit.id)
        }

        // Advance cascade to the next slot (e.g. -60 -> -45 -> -30 -> -15 -> -5 -> 0 -> +15 -> +30 ...)
        HabitReminderScheduler.scheduleWithLogs(
            context = context,
            habit = habit,
            allLogs = allLogs,
            weekStartDay = weekStart,
            referenceNow = LocalDateTime.now().plusSeconds(20)
        )
    }

    private suspend fun handleStreakSaverAlarm(context: Context) {
        val prefs = UserPreferences(context)
        val settings = prefs.currentSettings()
        if (!settings.streakSaverEnabled) {
            HabitReminderScheduler.cancelStreakSaver(context)
            return
        }

        val db = DayMarkDatabase.getInstance(context)
        val activeHabits = db.dao().getActiveHabitsSync()
        val allLogs = db.dao().getAllLogsSync()
        val today = LocalDate.now()

        val dueToday = activeHabits.filter {
            HabitStreakEngine.isDueOn(it, allLogs, today, settings.weekStartDay)
        }
        if (dueToday.isNotEmpty()) {
            val atRisk = dueToday.filter { h ->
                HabitStreakEngine.computeStats(h, allLogs, today).currentStreak > 0
            }
            HabitReminderScheduler.postStreakSaverNotification(context, dueToday, atRisk)
        }

        // Schedule next evening's Streak Saver
        HabitReminderScheduler.scheduleStreakSaver(
            context = context,
            hour = settings.streakSaverHour,
            minute = settings.streakSaverMinute,
            referenceNow = LocalDateTime.now().plusMinutes(2)
        )
    }

    companion object {
        const val ACTION_HABIT_REMINDER = "com.daymark.app.ACTION_HABIT_REMINDER"
        const val ACTION_STREAK_SAVER = "com.daymark.app.ACTION_STREAK_SAVER"
        const val EXTRA_HABIT_ID = "extra_habit_id"
        const val EXTRA_OFFSET_MINUTES = "extra_offset_minutes"
        const val EXTRA_TARGET_EPOCH_DAY = "extra_target_epoch_day"
    }
}

/**
 * Handles one-tap "✓ Mark Done" and "Snooze 30m" directly from the Android notification shade.
 */
class HabitNotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val habitId = intent.getLongExtra(HabitAlarmReceiver.EXTRA_HABIT_ID, -1L)
        val targetEpochDay = intent.getLongExtra(HabitAlarmReceiver.EXTRA_TARGET_EPOCH_DAY, LocalDate.now().toEpochDay())

        CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
            try {
                if (habitId <= 0L) return@launch
                val db = DayMarkDatabase.getInstance(appContext)
                val habit = db.dao().getHabitById(habitId) ?: return@launch
                val weekStart = runCatching { UserPreferences(appContext).currentSettings().weekStartDay }.getOrDefault(1)

                when (intent.action) {
                    ACTION_MARK_DONE -> {
                        val existing = db.dao().getLog(habitId, targetEpochDay)
                        val completedLog = when (habit.trackingTypeEnum()) {
                            TrackingType.COUNT -> HabitLogEntity(
                                habitId = habitId,
                                epochDay = targetEpochDay,
                                completedCount = habit.targetCount.coerceAtLeast(1),
                                isCompleted = true,
                                completedChecklistJson = existing?.completedChecklistJson ?: "[]",
                                note = existing?.note ?: "",
                                isFrozen = false,
                                timerSecondsSpent = existing?.timerSecondsSpent ?: 0
                            )
                            TrackingType.CHECKLIST -> {
                                val allIdx = habit.checklistItems().indices.toSet()
                                HabitLogEntity(
                                    habitId = habitId,
                                    epochDay = targetEpochDay,
                                    completedCount = allIdx.size.coerceAtLeast(1),
                                    isCompleted = true,
                                    completedChecklistJson = HabitLogEntity.encodeCompletedIndices(allIdx),
                                    note = existing?.note ?: "",
                                    isFrozen = false,
                                    timerSecondsSpent = existing?.timerSecondsSpent ?: 0
                                )
                            }
                            TrackingType.TIMER -> HabitLogEntity(
                                habitId = habitId,
                                epochDay = targetEpochDay,
                                completedCount = 1,
                                isCompleted = true,
                                completedChecklistJson = existing?.completedChecklistJson ?: "[]",
                                note = existing?.note ?: "",
                                isFrozen = false,
                                timerSecondsSpent = maxOf(
                                    existing?.timerSecondsSpent ?: 0,
                                    habit.timerTargetMinutes.coerceAtLeast(1) * 60
                                )
                            )
                            TrackingType.TICK -> HabitLogEntity(
                                habitId = habitId,
                                epochDay = targetEpochDay,
                                completedCount = 1,
                                isCompleted = true,
                                completedChecklistJson = existing?.completedChecklistJson ?: "[]",
                                note = existing?.note ?: "",
                                isFrozen = false,
                                timerSecondsSpent = existing?.timerSecondsSpent ?: 0
                            )
                        }
                        db.dao().upsertLog(completedLog)
                        HabitReminderScheduler.dismissNotification(appContext, habitId)
                        val updatedLogs = db.dao().getAllLogsSync()
                        HabitReminderScheduler.scheduleWithLogs(appContext, habit, updatedLogs, weekStart)
                        DayMarkWidgetUpdater.updateAll(appContext)
                    }

                    ACTION_SNOOZE_30M -> {
                        HabitReminderScheduler.dismissNotification(appContext, habitId)
                        val targetDate = LocalDate.ofEpochDay(targetEpochDay)
                        val snoozeAt = LocalDateTime.now().plusMinutes(30)
                        val targetDt = LocalDateTime.of(
                            targetDate,
                            LocalTime.of(habit.reminderHour.coerceIn(0, 23), habit.reminderMinute.coerceIn(0, 59))
                        )
                        val offsetAtSnooze = ChronoUnit.MINUTES.between(targetDt, snoozeAt).toInt()
                        HabitReminderScheduler.scheduleExactSlot(
                            context = appContext,
                            habitId = habit.id,
                            slot = ReminderSlot(targetDate, offsetAtSnooze, snoozeAt)
                        )
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_MARK_DONE = "com.daymark.app.ACTION_NOTIFICATION_MARK_DONE"
        const val ACTION_SNOOZE_30M = "com.daymark.app.ACTION_NOTIFICATION_SNOOZE_30M"
    }
}

/**
 * Reschedules all exact habit alarms after reboot, app update, time/timezone change, or exact-alarm grant.
 */
class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
            try {
                HabitReminderScheduler.rescheduleAll(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

/**
 * Legacy WorkManager worker retained solely so existing enqueued WorkManager jobs from v1.0.x/v1.1.0
 * cleanly migrate to the new exact AlarmManager engine without crashing.
 */
class HabitReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result {
        HabitReminderScheduler.rescheduleAll(applicationContext)
        return Result.success()
    }

    companion object {
        const val KEY_HABIT_ID = "habit_id"
        const val CHANNEL_ID = HabitReminderScheduler.CHANNEL_ID
    }
}

class StreakSaverWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result {
        HabitReminderScheduler.rescheduleAll(applicationContext)
        return Result.success()
    }
}

object HabitReminderScheduler {

    // Fresh _v2 channel ID guarantees Android upgrades old IMPORTANCE_DEFAULT installs to IMPORTANCE_HIGH heads-up alerts!
    const val CHANNEL_ID = "daymark_habit_reminders_v2"
    private const val LEGACY_CHANNEL_ID = "daymark_habit_reminders"
    private const val STREAK_SAVER_NOTIF_ID = 9999
    private const val TEST_NOTIF_ID = 9998
    private const val STREAK_SAVER_REQ_CODE = 89999

    private val ioScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        runCatching { manager.deleteNotificationChannel(LEGACY_CHANNEL_ID) }

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val channel = NotificationChannel(
            CHANNEL_ID,
            "Habit Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Exact upcoming, on-time, and 15-minute persistent reminders until you check off your habit"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 260, 140, 260)
            enableLights(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setSound(soundUri, audioAttrs)
        }
        manager.createNotificationChannel(channel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        val runtimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return runtimeGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun schedule(context: Context, habit: HabitEntity) {
        val appContext = context.applicationContext
        ioScope.launch {
            val db = DayMarkDatabase.getInstance(appContext)
            val logs = db.dao().getAllLogsSync()
            val weekStart = runCatching { UserPreferences(appContext).currentSettings().weekStartDay }.getOrDefault(1)
            scheduleWithLogs(appContext, habit, logs, weekStart)
        }
    }

    fun scheduleWithLogs(
        context: Context,
        habit: HabitEntity,
        allLogs: List<HabitLogEntity>,
        weekStartDay: Int = 1,
        referenceNow: LocalDateTime = LocalDateTime.now()
    ) {
        ensureChannel(context)
        // Cancel any legacy WorkManager reminder for this habit
        runCatching { WorkManager.getInstance(context).cancelUniqueWork("daymark_reminder_${habit.id}") }

        if (habit.isArchived || !habit.reminderEnabled) {
            cancel(context, habit.id)
            return
        }

        val nextSlot = ReminderCascadeEngine.nextReminderSlot(
            habit = habit,
            logs = allLogs,
            now = referenceNow,
            weekStartDay = weekStartDay
        )
        if (nextSlot == null) {
            cancelAlarmOnly(context, habit.id)
            return
        }
        scheduleExactSlot(context, habit.id, nextSlot)
    }

    fun scheduleExactSlot(context: Context, habitId: Long, slot: ReminderSlot) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerMillis = slot.triggerDateTime
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        val pi = habitAlarmPendingIntent(
            context = context,
            habitId = habitId,
            offsetMinutes = slot.offsetMinutes,
            targetEpochDay = slot.targetDate.toEpochDay()
        )
        setExactOrFallback(alarmManager, triggerMillis, pi)
    }

    fun onHabitCompletedOrFrozenToday(context: Context, habit: HabitEntity) {
        dismissNotification(context, habit.id)
        if (habit.reminderEnabled && !habit.isArchived) {
            schedule(context, habit)
        }
    }

    fun cancel(context: Context, habitId: Long) {
        cancelAlarmOnly(context, habitId)
        dismissNotification(context, habitId)
        runCatching { WorkManager.getInstance(context).cancelUniqueWork("daymark_reminder_$habitId") }
    }

    private fun cancelAlarmOnly(context: Context, habitId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = habitAlarmPendingIntent(context, habitId, 0, LocalDate.now().toEpochDay())
        alarmManager.cancel(pi)
    }

    fun dismissNotification(context: Context, habitId: Long) {
        NotificationManagerCompat.from(context).cancel(notificationId(habitId))
    }

    fun scheduleStreakSaver(
        context: Context,
        hour: Int,
        minute: Int,
        referenceNow: LocalDateTime = LocalDateTime.now()
    ) {
        ensureChannel(context)
        runCatching { WorkManager.getInstance(context).cancelUniqueWork("daymark_streak_saver_daily") }

        var target = referenceNow.with(LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59))).withSecond(0).withNano(0)
        if (!target.isAfter(referenceNow)) {
            target = target.plusDays(1)
        }
        val triggerMillis = target.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        setExactOrFallback(alarmManager, triggerMillis, streakSaverPendingIntent(context))
    }

    fun cancelStreakSaver(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(streakSaverPendingIntent(context))
        NotificationManagerCompat.from(context).cancel(STREAK_SAVER_NOTIF_ID)
        runCatching { WorkManager.getInstance(context).cancelUniqueWork("daymark_streak_saver_daily") }
    }

    suspend fun rescheduleAll(context: Context) {
        ensureChannel(context)
        val db = DayMarkDatabase.getInstance(context)
        val settings = runCatching { UserPreferences(context).currentSettings() }.getOrNull()
        val weekStart = settings?.weekStartDay ?: 1
        val habits = db.dao().getAllHabitsSync()
        val logs = db.dao().getAllLogsSync()

        for (habit in habits) {
            if (habit.reminderEnabled && !habit.isArchived) {
                scheduleWithLogs(context, habit, logs, weekStart)
            } else {
                cancelAlarmOnly(context, habit.id)
            }
        }
        if (settings?.streakSaverEnabled == true) {
            scheduleStreakSaver(context, settings.streakSaverHour, settings.streakSaverMinute)
        } else {
            cancelStreakSaver(context)
        }
    }

    fun postHabitNotification(
        context: Context,
        habit: HabitEntity,
        targetDate: LocalDate,
        offsetMinutes: Int
    ) {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return

        val (title, body) = ReminderCascadeEngine.buildNotificationCopy(habit, offsetMinutes)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPi = PendingIntent.getActivity(
            context,
            habit.id.toInt() + 10_000,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val markDoneIntent = Intent(context, HabitNotificationActionReceiver::class.java).apply {
            action = HabitNotificationActionReceiver.ACTION_MARK_DONE
            putExtra(HabitAlarmReceiver.EXTRA_HABIT_ID, habit.id)
            putExtra(HabitAlarmReceiver.EXTRA_TARGET_EPOCH_DAY, targetDate.toEpochDay())
        }
        val markDonePi = PendingIntent.getBroadcast(
            context,
            habit.id.toInt() + 20_000,
            markDoneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, HabitNotificationActionReceiver::class.java).apply {
            action = HabitNotificationActionReceiver.ACTION_SNOOZE_30M
            putExtra(HabitAlarmReceiver.EXTRA_HABIT_ID, habit.id)
            putExtra(HabitAlarmReceiver.EXTRA_TARGET_EPOCH_DAY, targetDate.toEpochDay())
        }
        val snoozePi = PendingIntent.getBroadcast(
            context,
            habit.id.toInt() + 30_000,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_daymark)
            .setColor(habit.colorHex.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setOnlyAlertOnce(false) // Re-alert with sound & vibration on every 15-min nudge!
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .addAction(R.drawable.ic_stat_daymark, "✓ Mark Done", markDonePi)
            .addAction(R.drawable.ic_stat_daymark, "Snooze 30m", snoozePi)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId(habit.id), notification)
        }
    }

    fun postStreakSaverNotification(
        context: Context,
        dueToday: List<HabitEntity>,
        atRisk: List<HabitEntity>
    ) {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPi = PendingIntent.getActivity(
            context,
            STREAK_SAVER_NOTIF_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (atRisk.isNotEmpty()) {
            "Protect your streak!"
        } else {
            "${dueToday.size} habit${if (dueToday.size == 1) "" else "s"} left today"
        }
        val previewNames = (if (atRisk.isNotEmpty()) atRisk else dueToday).take(3).joinToString(", ") { it.title }
        val body = if (atRisk.isNotEmpty()) {
            "Don't break your streak on $previewNames — check them off or use a Streak Freeze before midnight."
        } else {
            "Still due today: $previewNames."
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_daymark)
            .setColor(0xFFFFD600.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setOnlyAlertOnce(false)
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(STREAK_SAVER_NOTIF_ID, notification)
        }
    }

    fun sendTestNotification(context: Context): Boolean {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return false

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPi = PendingIntent.getActivity(
            context,
            TEST_NOTIF_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val body = "Notifications are working! Reminders will alert you -60m, -45m, -30m, -15m, -5m, at your exact time, and every 15m after until you check it off."
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_daymark)
            .setColor(0xFFFFD600.toInt())
            .setContentTitle("DayMark Reminders Active ✓")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setOnlyAlertOnce(false)
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(TEST_NOTIF_ID, notification)
            true
        }.getOrDefault(false)
    }

    private fun setExactOrFallback(
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
        runCatching {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        }.onFailure {
            runCatching {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        }
    }

    private fun habitAlarmPendingIntent(
        context: Context,
        habitId: Long,
        offsetMinutes: Int,
        targetEpochDay: Long
    ): PendingIntent {
        val intent = Intent(context, HabitAlarmReceiver::class.java).apply {
            action = HabitAlarmReceiver.ACTION_HABIT_REMINDER
            putExtra(HabitAlarmReceiver.EXTRA_HABIT_ID, habitId)
            putExtra(HabitAlarmReceiver.EXTRA_OFFSET_MINUTES, offsetMinutes)
            putExtra(HabitAlarmReceiver.EXTRA_TARGET_EPOCH_DAY, targetEpochDay)
        }
        return PendingIntent.getBroadcast(
            context,
            alarmRequestCode(habitId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun streakSaverPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, HabitAlarmReceiver::class.java).apply {
            action = HabitAlarmReceiver.ACTION_STREAK_SAVER
        }
        return PendingIntent.getBroadcast(
            context,
            STREAK_SAVER_REQ_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun alarmRequestCode(habitId: Long): Int = (habitId.toInt() and 0x0FFFFFFF) + 50_000
    private fun notificationId(habitId: Long): Int = (habitId.toInt() and 0x0FFFFFFF) + 1_000
}
