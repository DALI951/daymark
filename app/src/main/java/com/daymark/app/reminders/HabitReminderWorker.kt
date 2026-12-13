package com.daymark.app.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.daymark.app.MainActivity
import com.daymark.app.R
import com.daymark.app.data.db.DayMarkDatabase
import com.daymark.app.data.model.HabitEntity
import com.daymark.app.data.prefs.UserPreferences
import com.daymark.app.domain.HabitStreakEngine
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

class HabitReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val habitId = inputData.getLong(KEY_HABIT_ID, -1L)
        if (habitId <= 0L) return Result.success()

        val db = DayMarkDatabase.getInstance(applicationContext)
        val habit = db.dao().getHabitById(habitId) ?: return Result.success()
        if (habit.isArchived || !habit.reminderEnabled) return Result.success()

        val today = LocalDate.now()
        val allLogs = db.dao().getAllLogsSync()
        val weekStart = runCatching { UserPreferences(applicationContext).currentSettings().weekStartDay }.getOrDefault(1)
        if (!HabitStreakEngine.isDueOn(habit, allLogs, today, weekStart)) return Result.success()

        showNotification(habit)
        return Result.success()
    }

    private fun showNotification(habit: HabitEntity) {
        HabitReminderScheduler.ensureChannel(applicationContext)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            applicationContext,
            habit.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bodyText = when {
            habit.cueTrigger.isNotBlank() -> "${habit.cueTrigger} — time to mark ${habit.title}!"
            habit.description.isNotBlank() -> habit.description
            else -> "Time to check off your habit and keep your streak alive!"
        }

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(habit.title)
            .setContentText(bodyText)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        NotificationManagerCompat.from(applicationContext).notify(habit.id.toInt() + 1000, notification)
    }

    companion object {
        const val KEY_HABIT_ID = "habit_id"
        const val CHANNEL_ID = "daymark_habit_reminders"
    }
}

/**
 * Smart evening Streak Saver worker: fires at the user's chosen time ONLY if scheduled habits remain unfinished today.
 */
class StreakSaverWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val prefs = UserPreferences(applicationContext)
        val settings = prefs.currentSettings()
        if (!settings.streakSaverEnabled) return Result.success()

        val db = DayMarkDatabase.getInstance(applicationContext)
        val activeHabits = db.dao().getActiveHabitsSync()
        if (activeHabits.isEmpty()) return Result.success()

        val allLogs = db.dao().getAllLogsSync()
        val today = LocalDate.now()
        val dueToday = activeHabits.filter {
            HabitStreakEngine.isDueOn(it, allLogs, today, settings.weekStartDay)
        }
        if (dueToday.isEmpty()) return Result.success()

        val atRisk = dueToday.filter { h ->
            HabitStreakEngine.computeStats(h, allLogs, today).currentStreak > 0
        }

        HabitReminderScheduler.ensureChannel(applicationContext)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return Result.success()
        }

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            applicationContext,
            9999,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (atRisk.isNotEmpty()) {
            "Protect your streak!"
        } else {
            "${dueToday.size} habit${if (dueToday.size == 1) "" else "s"} left today"
        }
        val previewNames = (if (atRisk.isNotEmpty()) atRisk else dueToday).take(3).joinToString(", ") { it.title }
        val body = if (atRisk.isNotEmpty()) {
            "Don't break your run on $previewNames — finish or freeze before midnight."
        } else {
            "Still due today: $previewNames."
        }

        val notification = NotificationCompat.Builder(applicationContext, HabitReminderWorker.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        NotificationManagerCompat.from(applicationContext).notify(9999, notification)
        return Result.success()
    }
}

object HabitReminderScheduler {

    private const val STREAK_SAVER_WORK = "daymark_streak_saver_daily"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            HabitReminderWorker.CHANNEL_ID,
            "Habit Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Daily reminders and Streak Saver alerts for DayMark"
        }
        manager.createNotificationChannel(channel)
    }

    fun schedule(context: Context, habit: HabitEntity) {
        ensureChannel(context)
        val initialDelayMinutes = minutesUntilNext(habit.reminderHour, habit.reminderMinute)

        val workData = Data.Builder()
            .putLong(HabitReminderWorker.KEY_HABIT_ID, habit.id)
            .build()

        val request = PeriodicWorkRequestBuilder<HabitReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelayMinutes, TimeUnit.MINUTES)
            .setInputData(workData)
            .addTag(workName(habit.id))
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            workName(habit.id),
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun cancel(context: Context, habitId: Long) {
        WorkManager.getInstance(context).cancelUniqueWork(workName(habitId))
    }

    fun scheduleStreakSaver(context: Context, hour: Int, minute: Int) {
        ensureChannel(context)
        val initialDelayMinutes = minutesUntilNext(hour, minute)
        val request = PeriodicWorkRequestBuilder<StreakSaverWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelayMinutes, TimeUnit.MINUTES)
            .addTag(STREAK_SAVER_WORK)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            STREAK_SAVER_WORK,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun cancelStreakSaver(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(STREAK_SAVER_WORK)
    }

    private fun minutesUntilNext(hour: Int, minute: Int): Long {
        val now = LocalDateTime.now()
        var target = now.with(LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59)))
        if (!target.isAfter(now)) {
            target = target.plusDays(1)
        }
        return Duration.between(now, target).toMinutes().coerceAtLeast(1L)
    }

    private fun workName(habitId: Long) = "daymark_reminder_$habitId"
}
