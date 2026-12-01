package com.daymark.app

import android.app.Application
import com.daymark.app.data.db.DayMarkDatabase
import com.daymark.app.data.prefs.UserPreferences
import com.daymark.app.domain.HabitRepository
import com.daymark.app.reminders.HabitReminderScheduler

class DayMarkApplication : Application() {

    lateinit var database: DayMarkDatabase
        private set
    lateinit var preferences: UserPreferences
        private set
    lateinit var repository: HabitRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = DayMarkDatabase.getInstance(this)
        preferences = UserPreferences(this)
        repository = HabitRepository(this, database.dao(), preferences)
        HabitReminderScheduler.ensureChannel(this)
    }
}
