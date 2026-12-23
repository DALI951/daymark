package com.daymark.app.domain

import com.daymark.app.data.db.DayMarkDao
import com.daymark.app.data.model.CategoryEntity
import com.daymark.app.data.model.HabitEntity
import com.daymark.app.data.model.HabitLogEntity
import com.daymark.app.data.remote.AuthSessionStore
import com.daymark.app.data.remote.DayMarkApiClient
import com.daymark.app.data.remote.SyncPushRequest
import com.daymark.app.data.remote.toSyncPayload
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Bidirectional sync for personal categories, habits & logs.
 * - Preserves all existing offline categories & habits when signing in or updating.
 * - NEVER uploads personal daily notes (strictly local-only).
 * - Preserves local daily notes when pulling updates from the server.
 */
class SyncManager(
    private val dao: DayMarkDao,
    private val sessionStore: AuthSessionStore,
    private val api: DayMarkApiClient
) {
    private val syncMutex = Mutex()

    suspend fun syncNow(): Result<Unit> = syncMutex.withLock {
        withContext(Dispatchers.IO) {
            runCatching {
                val session = sessionStore.currentSession() ?: return@runCatching
                if (!session.user.profileCompleted) return@runCatching

                // 1. Ensure every local category & habit has a stable non-blank clientUuid
                val localCategories = dao.getAllCategoriesSync().map { c ->
                    if (c.clientUuid.isBlank() || c.updatedAtMillis <= 0L) {
                        val fixed = c.copy(
                            clientUuid = c.clientUuid.ifBlank { UUID.randomUUID().toString() },
                            updatedAtMillis = if (c.updatedAtMillis > 0L) c.updatedAtMillis else System.currentTimeMillis()
                        )
                        dao.upsertCategory(fixed)
                        fixed
                    } else c
                }
                val categoryUuidById = localCategories.associate { it.id to it.clientUuid }
                val categoryIdByUuid = localCategories.associate { it.clientUuid to it.id }.toMutableMap()

                val localHabits = dao.getAllHabitsSync().map { h ->
                    if (h.clientUuid.isBlank()) {
                        val fixed = h.copy(clientUuid = UUID.randomUUID().toString())
                        dao.upsertHabit(fixed)
                        fixed
                    } else h
                }
                val habitUuidById = localHabits.associate { it.id to it.clientUuid }
                val localLogs = dao.getAllLogsSync()

                val pendingDeletedUuids = sessionStore.getPendingDeletedHabitUuids()
                val pendingDeletedCatUuids = sessionStore.getPendingDeletedCategoryUuids()

                // 2. Push local categories, habits, logs (notes stripped), and pending deletions
                val pushReq = SyncPushRequest(
                    categories = localCategories.map { it.toSyncPayload() },
                    deletedCategoryUuids = pendingDeletedCatUuids,
                    habits = localHabits.map { it.toSyncPayload(categoryUuidById) },
                    logs = localLogs.mapNotNull { log ->
                        val uuid = habitUuidById[log.habitId] ?: return@mapNotNull null
                        log.toSyncPayload(uuid)
                    },
                    deletedHabitUuids = pendingDeletedUuids
                )
                if (
                    pushReq.categories.isNotEmpty() ||
                    pushReq.deletedCategoryUuids.isNotEmpty() ||
                    pushReq.habits.isNotEmpty() ||
                    pushReq.logs.isNotEmpty() ||
                    pushReq.deletedHabitUuids.isNotEmpty()
                ) {
                    api.pushSync(pushReq)
                    if (pendingDeletedUuids.isNotEmpty()) {
                        sessionStore.removePendingDeletedHabitUuids(pendingDeletedUuids)
                    }
                    if (pendingDeletedCatUuids.isNotEmpty()) {
                        sessionStore.removePendingDeletedCategoryUuids(pendingDeletedCatUuids)
                    }
                }

                // 3. Pull remote categories, habits & logs (supports multi-device & reinstall recovery)
                val pulled = api.pullSync(sinceMillis = 0L)
                for (rc in pulled.categories) {
                    val existing = dao.getCategoryByClientUuid(rc.clientUuid)
                    if (existing == null) {
                        val newId = dao.upsertCategory(
                            CategoryEntity(
                                name = rc.name,
                                colorHex = rc.colorHex,
                                iconKey = rc.iconKey,
                                sortOrder = rc.sortOrder,
                                clientUuid = rc.clientUuid,
                                updatedAtMillis = rc.updatedAtMillis
                            )
                        )
                        categoryIdByUuid[rc.clientUuid] = newId
                    } else if (rc.updatedAtMillis > existing.updatedAtMillis) {
                        dao.upsertCategory(
                            existing.copy(
                                name = rc.name,
                                colorHex = rc.colorHex,
                                iconKey = rc.iconKey,
                                sortOrder = rc.sortOrder,
                                updatedAtMillis = rc.updatedAtMillis
                            )
                        )
                        categoryIdByUuid[rc.clientUuid] = existing.id
                    } else {
                        categoryIdByUuid[rc.clientUuid] = existing.id
                    }
                }

                val uuidToLocalId = mutableMapOf<String, Long>()
                localHabits.forEach { uuidToLocalId[it.clientUuid] = it.id }

                for (rh in pulled.habits) {
                    val resolvedCategoryId = rh.categoryClientUuid
                        ?.takeIf { it.isNotBlank() }
                        ?.let { categoryIdByUuid[it] }
                    val existing = dao.getHabitByClientUuid(rh.clientUuid)
                    if (existing == null) {
                        val newId = dao.upsertHabit(
                            HabitEntity(
                                title = rh.title,
                                description = rh.description,
                                colorHex = rh.colorHex,
                                iconKey = rh.iconKey,
                                type = rh.type,
                                frequencyType = rh.frequencyType,
                                frequencyDaysCsv = rh.frequencyDaysCsv,
                                targetDaysPerPeriod = rh.targetDaysPerPeriod,
                                periodUnit = rh.periodUnit,
                                trackingType = rh.trackingType,
                                targetCount = rh.targetCount,
                                countUnit = rh.countUnit,
                                checklistItemsJson = rh.checklistItemsJson,
                                timerTargetMinutes = rh.timerTargetMinutes,
                                timeOfDay = rh.timeOfDay,
                                categoryId = resolvedCategoryId,
                                isArchived = rh.isArchived,
                                createdDateEpochDay = rh.createdDateEpochDay,
                                sortOrder = dao.nextHabitSortOrder(),
                                clientUuid = rh.clientUuid,
                                updatedAtMillis = rh.updatedAtMillis
                            )
                        )
                        uuidToLocalId[rh.clientUuid] = newId
                    } else if (rh.updatedAtMillis > existing.updatedAtMillis) {
                        dao.upsertHabit(
                            existing.copy(
                                title = rh.title,
                                description = rh.description,
                                colorHex = rh.colorHex,
                                iconKey = rh.iconKey,
                                type = rh.type,
                                frequencyType = rh.frequencyType,
                                frequencyDaysCsv = rh.frequencyDaysCsv,
                                targetDaysPerPeriod = rh.targetDaysPerPeriod,
                                periodUnit = rh.periodUnit,
                                trackingType = rh.trackingType,
                                targetCount = rh.targetCount,
                                countUnit = rh.countUnit,
                                checklistItemsJson = rh.checklistItemsJson,
                                timerTargetMinutes = rh.timerTargetMinutes,
                                timeOfDay = rh.timeOfDay,
                                categoryId = resolvedCategoryId,
                                isArchived = rh.isArchived,
                                updatedAtMillis = rh.updatedAtMillis
                            )
                        )
                    }
                }

                for (rl in pulled.logs) {
                    val localHabitId = uuidToLocalId[rl.habitClientUuid] ?: continue
                    val existingLog = dao.getLog(localHabitId, rl.epochDay)
                    if (existingLog == null || rl.updatedAtMillis > existingLog.updatedAtMillis) {
                        dao.upsertLog(
                            HabitLogEntity(
                                habitId = localHabitId,
                                epochDay = rl.epochDay,
                                completedCount = rl.completedCount,
                                isCompleted = rl.isCompleted,
                                completedChecklistJson = rl.completedChecklistJson,
                                note = existingLog?.note.orEmpty(), // ALWAYS preserve local private note
                                updatedAtMillis = rl.updatedAtMillis,
                                isFrozen = rl.isFrozen,
                                timerSecondsSpent = rl.timerSecondsSpent
                            )
                        )
                    }
                }

                sessionStore.updateLastSyncMillis(pulled.serverTimeMillis)
            }
        }
    }
}
