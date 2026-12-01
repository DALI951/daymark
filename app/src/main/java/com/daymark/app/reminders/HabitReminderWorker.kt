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
        if (!HabitStreakEngine.isScheduledOn(habit, today)) return Result.success()
        val existingLog = db.dao().getLog(habit.id, today.toEpochDay())
        if (existingLog?.isCompleted == true) return Result.success()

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

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(habit.title)
            .setContentText(
                habit.description.ifBlank { "Time to check off your habit and keep your streak alive!" }
            )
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

object HabitReminderScheduler {

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            HabitReminderWorker.CHANNEL_ID,
            "Habit Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Daily reminders for your scheduled DayMark habits"
        }
        manager.createNotificationChannel(channel)
    }

    fun schedule(context: Context, habit: HabitEntity) {
        ensureChannel(context)
        val now = LocalDateTime.now()
        var target = now.with(LocalTime.of(habit.reminderHour.coerceIn(0, 23), habit.reminderMinute.coerceIn(0, 59)))
        if (!target.isAfter(now)) {
            target = target.plusDays(1)
        }
        val initialDelayMinutes = Duration.between(now, target).toMinutes().coerceAtLeast(1L)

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

    private fun workName(habitId: Long) = "daymark_reminder_$habitId"
}
