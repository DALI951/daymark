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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dayMarkDataStore: DataStore<Preferences> by preferencesDataStore(name = "daymark_prefs")

data class UserSettings(
    val accentColorHex: Long = 0xFFFFD600L,
    val appearanceMode: AppearanceMode = AppearanceMode.DARK,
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
    val seededInitialData: Boolean = false
) {
    val hasPin: Boolean get() = pinHash.isNotBlank() && pinSalt.isNotBlank()
}

class UserPreferences(private val context: Context) {

    private object Keys {
        val ACCENT_COLOR = longPreferencesKey("accent_color")
        val APPEARANCE_MODE = stringPreferencesKey("appearance_mode")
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
    }

    val settingsFlow: Flow<UserSettings> = context.dayMarkDataStore.data.map { p ->
        UserSettings(
            accentColorHex = p[Keys.ACCENT_COLOR] ?: 0xFFFFD600L,
            appearanceMode = AppearanceMode.entries.firstOrNull { it.name == p[Keys.APPEARANCE_MODE] }
                ?: AppearanceMode.DARK,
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
            seededInitialData = p[Keys.SEEDED_INITIAL] ?: false
        )
    }

    suspend fun currentSettings(): UserSettings = settingsFlow.first()

    suspend fun setAccentColor(colorHex: Long) {
        context.dayMarkDataStore.edit { it[Keys.ACCENT_COLOR] = colorHex }
    }

    suspend fun setAppearanceMode(mode: AppearanceMode) {
        context.dayMarkDataStore.edit { it[Keys.APPEARANCE_MODE] = mode.name }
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
}
