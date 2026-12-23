package com.daymark.app.data.remote

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.authDataStore: DataStore<Preferences> by preferencesDataStore(name = "daymark_auth")

data class AuthSession(
    val accessToken: String,
    val refreshToken: String,
    val user: UserDto,
    val lastSyncMillis: Long = 0L
)

class AuthSessionStore(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private object Keys {
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val USER_JSON = stringPreferencesKey("user_json")
        val LAST_SYNC_MILLIS = longPreferencesKey("last_sync_millis")
        val DELETED_HABIT_UUIDS_JSON = stringPreferencesKey("deleted_habit_uuids_json")
        val DELETED_CATEGORY_UUIDS_JSON = stringPreferencesKey("deleted_category_uuids_json")
    }

    val sessionFlow: Flow<AuthSession?> = context.authDataStore.data.map { p ->
        val access = p[Keys.ACCESS_TOKEN].orEmpty()
        val refresh = p[Keys.REFRESH_TOKEN].orEmpty()
        val userRaw = p[Keys.USER_JSON].orEmpty()
        if (access.isBlank() || refresh.isBlank() || userRaw.isBlank()) {
            null
        } else {
            runCatching {
                AuthSession(
                    accessToken = access,
                    refreshToken = refresh,
                    user = json.decodeFromString<UserDto>(userRaw),
                    lastSyncMillis = p[Keys.LAST_SYNC_MILLIS] ?: 0L
                )
            }.getOrNull()
        }
    }

    suspend fun currentSession(): AuthSession? = sessionFlow.first()

    suspend fun saveSession(accessToken: String, refreshToken: String, user: UserDto) {
        context.authDataStore.edit { p ->
            p[Keys.ACCESS_TOKEN] = accessToken
            p[Keys.REFRESH_TOKEN] = refreshToken
            p[Keys.USER_JSON] = json.encodeToString(user)
        }
    }

    suspend fun updateTokens(accessToken: String, refreshToken: String) {
        context.authDataStore.edit { p ->
            p[Keys.ACCESS_TOKEN] = accessToken
            p[Keys.REFRESH_TOKEN] = refreshToken
        }
    }

    suspend fun updateUser(user: UserDto) {
        context.authDataStore.edit { p ->
            p[Keys.USER_JSON] = json.encodeToString(user)
        }
    }

    suspend fun updateLastSyncMillis(millis: Long) {
        context.authDataStore.edit { p ->
            p[Keys.LAST_SYNC_MILLIS] = millis
        }
    }

    suspend fun addPendingDeletedHabitUuid(uuid: String) {
        if (uuid.isBlank()) return
        context.authDataStore.edit { p ->
            val current = runCatching {
                json.decodeFromString<List<String>>(p[Keys.DELETED_HABIT_UUIDS_JSON] ?: "[]")
            }.getOrDefault(emptyList()).toMutableSet()
            current.add(uuid)
            p[Keys.DELETED_HABIT_UUIDS_JSON] = json.encodeToString(current.toList())
        }
    }

    suspend fun getPendingDeletedHabitUuids(): List<String> {
        val raw = context.authDataStore.data.first()[Keys.DELETED_HABIT_UUIDS_JSON] ?: "[]"
        return runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
    }

    suspend fun removePendingDeletedHabitUuids(synced: Collection<String>) {
        if (synced.isEmpty()) return
        val toRemove = synced.toSet()
        context.authDataStore.edit { p ->
            val current = runCatching {
                json.decodeFromString<List<String>>(p[Keys.DELETED_HABIT_UUIDS_JSON] ?: "[]")
            }.getOrDefault(emptyList()).filterNot { it in toRemove }
            p[Keys.DELETED_HABIT_UUIDS_JSON] = json.encodeToString(current)
        }
    }

    suspend fun addPendingDeletedCategoryUuid(uuid: String) {
        if (uuid.isBlank()) return
        context.authDataStore.edit { p ->
            val current = runCatching {
                json.decodeFromString<List<String>>(p[Keys.DELETED_CATEGORY_UUIDS_JSON] ?: "[]")
            }.getOrDefault(emptyList()).toMutableSet()
            current.add(uuid)
            p[Keys.DELETED_CATEGORY_UUIDS_JSON] = json.encodeToString(current.toList())
        }
    }

    suspend fun getPendingDeletedCategoryUuids(): List<String> {
        val raw = context.authDataStore.data.first()[Keys.DELETED_CATEGORY_UUIDS_JSON] ?: "[]"
        return runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
    }

    suspend fun removePendingDeletedCategoryUuids(synced: Collection<String>) {
        if (synced.isEmpty()) return
        val toRemove = synced.toSet()
        context.authDataStore.edit { p ->
            val current = runCatching {
                json.decodeFromString<List<String>>(p[Keys.DELETED_CATEGORY_UUIDS_JSON] ?: "[]")
            }.getOrDefault(emptyList()).filterNot { it in toRemove }
            p[Keys.DELETED_CATEGORY_UUIDS_JSON] = json.encodeToString(current)
        }
    }

    suspend fun clearSession() {
        context.authDataStore.edit { it.clear() }
    }
}
