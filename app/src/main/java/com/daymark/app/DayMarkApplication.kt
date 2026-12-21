package com.daymark.app

import android.app.Application
import com.daymark.app.data.db.DayMarkDatabase
import com.daymark.app.data.prefs.UserPreferences
import com.daymark.app.data.remote.AuthSessionStore
import com.daymark.app.data.remote.DayMarkApiClient
import com.daymark.app.data.remote.TelemetryManager
import com.daymark.app.domain.HabitRepository
import com.daymark.app.domain.SyncManager
import com.daymark.app.reminders.DayMarkFirebaseMessagingService
import com.daymark.app.reminders.HabitReminderScheduler
import com.daymark.app.update.AppUpdateCheckWorker
import com.daymark.app.usage.SocialUsageSyncWorker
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
    lateinit var sessionStore: AuthSessionStore
        private set
    lateinit var apiClient: DayMarkApiClient
        private set
    lateinit var syncManager: SyncManager
        private set

    private val appScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    override fun onCreate() {
        super.onCreate()
        TelemetryManager.installCrashHandler(this)
        database = DayMarkDatabase.getInstance(this)
        preferences = UserPreferences(this)
        repository = HabitRepository(this, database.dao(), preferences)
        sessionStore = AuthSessionStore(this)
        apiClient = DayMarkApiClient(sessionStore)
        syncManager = SyncManager(database.dao(), sessionStore, apiClient)

        HabitReminderScheduler.ensureChannel(this)
        DayMarkFirebaseMessagingService.ensureSocialChannel(this)
        SocialUsageSyncWorker.schedulePeriodic(this)
        AppUpdateCheckWorker.schedulePeriodic(this)
        appScope.launch {
            runCatching { HabitReminderScheduler.rescheduleAll(this@DayMarkApplication) }
        }
    }
}
