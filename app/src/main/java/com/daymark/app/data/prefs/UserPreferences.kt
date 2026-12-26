package com.daymark.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.daymark.app.data.model.AppearanceMode
import com.daymark.app.data.model.AutoLockTimeout
import com.daymark.app.data.model.DashboardLayout
import com.daymark.app.data.model.NotificationStyle
import com.daymark.app.data.model.ThemeAtmosphere
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dayMarkDataStore: DataStore<Preferences> by preferencesDataStore(name = "daymark_prefs")

data class UserSettings(
    val accentColorHex: Long = 0xFFFFD600L,
    val appearanceMode: AppearanceMode = AppearanceMode.DARK,
    val themeAtmosphere: ThemeAtmosphere = ThemeAtmosphere.OBSIDIAN,
    val reducedMotion: Boolean = false,
    val dashboardLayout: DashboardLayout = DashboardLayout.GRID,
    val weekStartDay: Int = 1, // 1=Monday, 7=Sunday, 6=Saturday
    val showAddNoteButton: Boolean = true,
    val confettiEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val languageLabel: String = "English",
    val appLockEnabled: Boolean = false,
    val biometricEnabled: Boolean = true,
    val pinHash: String = "",
    val pinSalt: String = "",
    val autoLockTimeout: AutoLockTimeout = AutoLockTimeout.IMMEDIATE,
    val lastBackgroundTimeMs: Long = 0L,
    val seededInitialData: Boolean = false,
    val streakSaverEnabled: Boolean = false,
    val streakSaverHour: Int = 21,
    val streakSaverMinute: Int = 0,
    val hapticsEnabled: Boolean = true,
    val notificationStyle: NotificationStyle = NotificationStyle.MALE,
    val hasCompletedWalkthrough: Boolean = false,
    val lastTelemetryEpochDay: Long = 0L,
    val showGridMonthLabels: Boolean = true,
    val gridYearMode: Boolean = true,
    val dismissedRoadmapBanner: Boolean = false
) {
    val hasPin: Boolean get() = pinHash.isNotBlank() && pinSalt.isNotBlank()
}

class UserPreferences(private val context: Context) {

    private object Keys {
        val ACCENT_COLOR = longPreferencesKey("accent_color")
        val APPEARANCE_MODE = stringPreferencesKey("appearance_mode")
        val THEME_ATMOSPHERE = stringPreferencesKey("theme_atmosphere")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val DASHBOARD_LAYOUT = stringPreferencesKey("dashboard_layout")
        val WEEK_START_DAY = intPreferencesKey("week_start_day")
        val SHOW_ADD_NOTE = booleanPreferencesKey("show_add_note")
        val CONFETTI_ENABLED = booleanPreferencesKey("confetti_enabled")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val LANGUAGE_LABEL = stringPreferencesKey("language_label")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val AUTO_LOCK_TIMEOUT = stringPreferencesKey("auto_lock_timeout")
        val LAST_BG_TIME = longPreferencesKey("last_bg_time")
        val SEEDED_INITIAL = booleanPreferencesKey("seeded_initial")
        val STREAK_SAVER_ENABLED = booleanPreferencesKey("streak_saver_enabled")
        val STREAK_SAVER_HOUR = intPreferencesKey("streak_saver_hour")
        val STREAK_SAVER_MINUTE = intPreferencesKey("streak_saver_minute")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val NOTIFICATION_STYLE = stringPreferencesKey("notification_style")
        val WALKTHROUGH_DONE = booleanPreferencesKey("walkthrough_done")
        val LAST_TELEMETRY_DAY = longPreferencesKey("last_telemetry_day")
        val GRID_SHOW_MONTHS = booleanPreferencesKey("grid_show_months")
        val GRID_YEAR_MODE = booleanPreferencesKey("grid_year_mode")
        val ROADMAP_BANNER_DISMISSED = booleanPreferencesKey("roadmap_banner_dismissed")
    }

    val settingsFlow: Flow<UserSettings> = context.dayMarkDataStore.data.map { p ->
        val resolvedAppearance = AppearanceMode.entries.firstOrNull { it.name == p[Keys.APPEARANCE_MODE] }
            ?: AppearanceMode.DARK
        val resolvedAtmosphere = ThemeAtmosphere.entries.firstOrNull { it.name == p[Keys.THEME_ATMOSPHERE] }
            ?: when (resolvedAppearance) {
                AppearanceMode.LIGHT -> ThemeAtmosphere.SWISS_PAPER
                AppearanceMode.SYSTEM -> ThemeAtmosphere.SYSTEM
                AppearanceMode.DARK -> ThemeAtmosphere.OBSIDIAN
            }
        UserSettings(
            accentColorHex = p[Keys.ACCENT_COLOR] ?: 0xFFFFD600L,
            appearanceMode = resolvedAppearance,
            themeAtmosphere = resolvedAtmosphere,
            reducedMotion = p[Keys.REDUCED_MOTION] ?: false,
            dashboardLayout = DashboardLayout.entries.firstOrNull { it.name == p[Keys.DASHBOARD_LAYOUT] }
                ?: DashboardLayout.GRID,
            weekStartDay = p[Keys.WEEK_START_DAY] ?: 1,
            showAddNoteButton = p[Keys.SHOW_ADD_NOTE] ?: true,
            confettiEnabled = p[Keys.CONFETTI_ENABLED] ?: true,
            soundEnabled = p[Keys.SOUND_ENABLED] ?: true,
            languageLabel = p[Keys.LANGUAGE_LABEL] ?: "English",
            appLockEnabled = p[Keys.APP_LOCK_ENABLED] ?: false,
            biometricEnabled = p[Keys.BIOMETRIC_ENABLED] ?: true,
            pinHash = p[Keys.PIN_HASH] ?: "",
            pinSalt = p[Keys.PIN_SALT] ?: "",
            autoLockTimeout = AutoLockTimeout.entries.firstOrNull { it.name == p[Keys.AUTO_LOCK_TIMEOUT] }
                ?: AutoLockTimeout.IMMEDIATE,
            lastBackgroundTimeMs = p[Keys.LAST_BG_TIME] ?: 0L,
            seededInitialData = p[Keys.SEEDED_INITIAL] ?: false,
            streakSaverEnabled = p[Keys.STREAK_SAVER_ENABLED] ?: false,
            streakSaverHour = p[Keys.STREAK_SAVER_HOUR] ?: 21,
            streakSaverMinute = p[Keys.STREAK_SAVER_MINUTE] ?: 0,
            hapticsEnabled = p[Keys.HAPTICS_ENABLED] ?: true,
            notificationStyle = NotificationStyle.entries.firstOrNull { it.name == p[Keys.NOTIFICATION_STYLE] }
                ?: NotificationStyle.MALE,
            hasCompletedWalkthrough = p[Keys.WALKTHROUGH_DONE] ?: false,
            lastTelemetryEpochDay = p[Keys.LAST_TELEMETRY_DAY] ?: 0L,
            showGridMonthLabels = p[Keys.GRID_SHOW_MONTHS] ?: true,
            gridYearMode = p[Keys.GRID_YEAR_MODE] ?: true,
            dismissedRoadmapBanner = p[Keys.ROADMAP_BANNER_DISMISSED] ?: false
        )
    }

    suspend fun currentSettings(): UserSettings = settingsFlow.first()

    suspend fun setAccentColor(colorHex: Long) {
        context.dayMarkDataStore.edit { it[Keys.ACCENT_COLOR] = colorHex }
    }

    suspend fun setAppearanceMode(mode: AppearanceMode) {
        context.dayMarkDataStore.edit {
            it[Keys.APPEARANCE_MODE] = mode.name
            it[Keys.THEME_ATMOSPHERE] = when (mode) {
                AppearanceMode.LIGHT -> ThemeAtmosphere.SWISS_PAPER.name
                AppearanceMode.SYSTEM -> ThemeAtmosphere.SYSTEM.name
                AppearanceMode.DARK -> ThemeAtmosphere.OBSIDIAN.name
            }
        }
    }

    suspend fun setThemeAtmosphere(atmosphere: ThemeAtmosphere) {
        context.dayMarkDataStore.edit {
            it[Keys.THEME_ATMOSPHERE] = atmosphere.name
            it[Keys.APPEARANCE_MODE] = when {
                atmosphere.isSystemAuto -> AppearanceMode.SYSTEM.name
                atmosphere.isDark -> AppearanceMode.DARK.name
                else -> AppearanceMode.LIGHT.name
            }
        }
    }

    suspend fun setReducedMotion(enabled: Boolean) {
        context.dayMarkDataStore.edit { it[Keys.REDUCED_MOTION] = enabled }
    }

    suspend fun setDashboardLayout(layout: DashboardLayout) {
        context.dayMarkDataStore.edit { it[Keys.DASHBOARD_LAYOUT] = layout.name }
    }

    suspend fun setWeekStartDay(dayOfWeekIso: Int) {
        context.dayMarkDataStore.edit { it[Keys.WEEK_START_DAY] = dayOfWeekIso }
    }

    suspend fun setShowAddNoteButton(enabled: Boolean) {
        context.dayMarkDataStore.edit { it[Keys.SHOW_ADD_NOTE] = enabled }
    }

    suspend fun setConfettiEnabled(enabled: Boolean) {
        context.dayMarkDataStore.edit { it[Keys.CONFETTI_ENABLED] = enabled }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dayMarkDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setLanguageLabel(label: String) {
        context.dayMarkDataStore.edit { it[Keys.LANGUAGE_LABEL] = label }
    }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        context.dayMarkDataStore.edit { it[Keys.APP_LOCK_ENABLED] = enabled }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dayMarkDataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setPin(hash: String, salt: String) {
        context.dayMarkDataStore.edit {
            it[Keys.PIN_HASH] = hash
            it[Keys.PIN_SALT] = salt
        }
    }

    suspend fun clearPin() {
        context.dayMarkDataStore.edit {
            it[Keys.PIN_HASH] = ""
            it[Keys.PIN_SALT] = ""
        }
    }

    suspend fun setAutoLockTimeout(timeout: AutoLockTimeout) {
        context.dayMarkDataStore.edit { it[Keys.AUTO_LOCK_TIMEOUT] = timeout.name }
    }

    suspend fun setLastBackgroundTime(millis: Long) {
        context.dayMarkDataStore.edit { it[Keys.LAST_BG_TIME] = millis }
    }

    suspend fun markInitialDataSeeded() {
        context.dayMarkDataStore.edit { it[Keys.SEEDED_INITIAL] = true }
    }

    suspend fun setStreakSaverEnabled(enabled: Boolean) {
        context.dayMarkDataStore.edit { it[Keys.STREAK_SAVER_ENABLED] = enabled }
    }

    suspend fun setStreakSaverTime(hour: Int, minute: Int) {
        context.dayMarkDataStore.edit {
            it[Keys.STREAK_SAVER_HOUR] = hour.coerceIn(0, 23)
            it[Keys.STREAK_SAVER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dayMarkDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setNotificationStyle(style: NotificationStyle) {
        context.dayMarkDataStore.edit { it[Keys.NOTIFICATION_STYLE] = style.name }
    }

    suspend fun setWalkthroughCompleted(done: Boolean = true) {
        context.dayMarkDataStore.edit { it[Keys.WALKTHROUGH_DONE] = done }
    }

    suspend fun setLastTelemetryEpochDay(epochDay: Long) {
        context.dayMarkDataStore.edit { it[Keys.LAST_TELEMETRY_DAY] = epochDay }
    }

    suspend fun setShowGridMonthLabels(enabled: Boolean) {
        context.dayMarkDataStore.edit { it[Keys.GRID_SHOW_MONTHS] = enabled }
    }

    suspend fun setGridYearMode(enabled: Boolean) {
        context.dayMarkDataStore.edit { it[Keys.GRID_YEAR_MODE] = enabled }
    }

    suspend fun setDismissedRoadmapBanner(dismissed: Boolean = true) {
        context.dayMarkDataStore.edit { it[Keys.ROADMAP_BANNER_DISMISSED] = dismissed }
    }
}
