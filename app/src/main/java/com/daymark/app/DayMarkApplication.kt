package com.daymark.app

import android.app.Application
import com.daymark.app.data.db.DayMarkDatabase
import com.daymark.app.data.prefs.UserPreferences
import com.daymark.app.domain.HabitRepository
import com.daymark.app.reminders.HabitReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class DayMarkApplication : Application() {

    lateinit var database: DayMarkDatabase
        private set
    lateinit var preferences: UserPreferences
        private set
    lateinit var repository: HabitRepository
        private set

    private val appScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    override fun onCreate() {
        super.onCreate()
        database = DayMarkDatabase.getInstance(this)
        preferences = UserPreferences(this)
        repository = HabitRepository(this, database.dao(), preferences)
        HabitReminderScheduler.ensureChannel(this)
        appScope.launch {
            runCatching { HabitReminderScheduler.rescheduleAll(this@DayMarkApplication) }
        }
    }
}
