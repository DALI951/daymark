package com.daymark.app.data.backup

import com.daymark.app.data.model.CategoryEntity
import com.daymark.app.data.model.FrequencyType
import com.daymark.app.data.model.HabitEntity
import com.daymark.app.data.model.HabitLogEntity
import com.daymark.app.data.model.HabitType
import com.daymark.app.data.model.PeriodUnit
import com.daymark.app.data.model.TrackingType
import com.daymark.app.ui.theme.DayMarkPalette
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Pure-Kotlin MDBX + Isar v3 binary backup importer.
 * Reads `.isar` database backup files directly without native libraries,
 * supporting Category, Habit, HabitCompleted, Checklist, ChecklistCompleted, and Note collections.
 */
object IsarBackupImporter {

    private const val PAGE_HEADER_SIZE = 20
    private const val P_BRANCH = 0x01
    private const val P_LEAF = 0x02
    private const val N_BIG = 0x01
    private const val N_TREE = 0x02
    private const val MDBX_MAGIC_LE = 0x59659DBDEF4C1103L // 03 11 4c ef bd 9d 65 59
    private val CANDIDATE_PAGE_SIZES = listOf(4096, 8192, 16384, 32768, 65536)

    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    private data class IsarSchema(
        val name: String,
        val properties: List<IsarProperty> = emptyList()
    )

    @Serializable
    private data class IsarProperty(
        val name: String,
        val type: String
    )

    private fun detectPageSize(bytes: ByteArray): Int? {
        if (bytes.size < 4096 * 2) return null
        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        if (bb.getLong(PAGE_HEADER_SIZE) != MDBX_MAGIC_LE) return null
        for (ps in CANDIDATE_PAGE_SIZES) {
            if (bytes.size >= ps * 2 + PAGE_HEADER_SIZE + 8 &&
                bb.getLong(ps + PAGE_HEADER_SIZE) == MDBX_MAGIC_LE
            ) {
                return ps
            }
        }
        return 4096
    }

    fun isIsarBinary(bytes: ByteArray): Boolean = detectPageSize(bytes) != null

    fun parse(
        bytes: ByteArray,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Triple<List<CategoryEntity>, List<HabitEntity>, List<HabitLogEntity>> {
        val pageSize = detectPageSize(bytes)
            ?: throw IllegalArgumentException("Not a valid .isar backup database file")

        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)

        // Pick active MDBX meta page (highest txnid_a among pages 0, 1, 2 with valid main tree root)
        var bestTxnid = -1L
        var mainRoot = -1
        for (p in 0..2) {
            val mOff = p * pageSize + PAGE_HEADER_SIZE
            if (mOff + 136 > bytes.size) continue
            val magic = bb.getLong(mOff)
            if (magic != MDBX_MAGIC_LE) continue
            val txnidA = bb.getLong(mOff + 8)
            val root = bb.getInt(mOff + 88 + 8)
            if (root != -1 && txnidA >= bestTxnid) {
                bestTxnid = txnidA
                mainRoot = root
            }
        }
        require(mainRoot >= 0) { "Backup file contains no readable database tables" }

        // Read sub-database table roots from main B-tree
        val tableRoots = mutableMapOf<String, Int>()
        for (entry in walkTree(bytes, bb, mainRoot, pageSize)) {
            if ((entry.flags and N_TREE) != 0 && entry.value.size >= 12) {
                val tName = entry.key.toString(Charsets.UTF_8)
                val vbb = ByteBuffer.wrap(entry.value).order(ByteOrder.LITTLE_ENDIAN)
                val root = vbb.getInt(8)
                tableRoots[tName] = root
            }
        }

        // Read Isar collection schemas from `_info`
        val schemas = mutableMapOf<String, IsarSchema>()
        val infoRoot = tableRoots["_info"] ?: error("Missing Isar _info schema table")
        for (entry in walkTree(bytes, bb, infoRoot, pageSize)) {
            val raw = entry.value.toString(Charsets.UTF_8)
            val braceIdx = raw.indexOf('{')
            if (braceIdx >= 0) {
                runCatching {
                    val schema = json.decodeFromString<IsarSchema>(raw.substring(braceIdx))
                    schemas[schema.name] = schema
                }
            }
        }

        fun readTable(name: String): List<Map<String, Any?>> {
            val root = tableRoots[name] ?: return emptyList()
            val schema = schemas[name] ?: return emptyList()
            if (root == -1) return emptyList()
            return walkTree(bytes, bb, root, pageSize).mapNotNull { entry ->
                runCatching { decodeRecord(schema, entry.key, entry.value) }.getOrNull()
            }
        }

        // 1. Categories
        val rawCategories = readTable("Category")
        val categories = rawCategories.mapIndexed { idx, rec ->
            val id = (rec["_id"] as? Long) ?: (idx + 1L)
            val name = (rec["name"] as? String)?.trim().orEmpty().ifBlank { "Category $id" }
            val colorIdx = (rec["colorIndex"] as? Long)?.toInt() ?: idx
            val iconKey = mapIconKey(rec["iconKey"] as? String)
            val pos = (rec["position"] as? Long)?.toInt() ?: idx
            CategoryEntity(
                id = id,
                name = name,
                colorHex = mapColorIndex(colorIdx),
                iconKey = iconKey,
                sortOrder = pos
            )
        }.sortedBy { it.sortOrder }

        // 2. Checklists grouped by habitId (sorted by position)
        val rawChecklists = readTable("Checklist")
        val checklistsByHabit = rawChecklists
            .groupBy { (it["habitId"] as? Long) ?: -1L }
            .mapValues { (_, items) ->
                items.sortedBy { (it["position"] as? Long) ?: 0L }
            }

        // Map checklistId -> (habitId, itemIndex)
        val checklistIndexLookup = mutableMapOf<Long, Pair<Long, Int>>()
        checklistsByHabit.forEach { (hId, items) ->
            items.forEachIndexed { idx, rec ->
                val cid = rec["_id"] as? Long
                if (cid != null) checklistIndexLookup[cid] = hId to idx
            }
        }

        // 3. Habits
        val rawHabits = readTable("Habit")
        val habitTargetCountById = mutableMapOf<Long, Int>()
        val habitChecklistCountById = mutableMapOf<Long, Int>()

        val habits = rawHabits.mapIndexed { idx, rec ->
            val id = (rec["_id"] as? Long) ?: (idx + 1L)
            val title = (rec["title"] as? String)?.trim().orEmpty().ifBlank { "Habit $id" }
            val description = (rec["description"] as? String)?.trim().orEmpty()
            val colorIdx = (rec["colorIndex"] as? Long)?.toInt() ?: 0
            val iconKey = mapIconKey(rec["iconKey"] as? String)
            val quitStart = rec["quitStartDate"] as? Long
            val habitType = if (quitStart != null) HabitType.QUIT else HabitType.BUILD

            val rawFreq = (rec["habitFrequencyType"] as? String)?.lowercase().orEmpty()
            val rawDays = (rec["days"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
            val rawValidDays = (rec["validDaysOfPeriod"] as? List<*>)?.mapNotNull { (it as? Long)?.toInt() }.orEmpty()
            val daysPerPeriod = (rec["daysPerPeriod"] as? Long)?.toInt() ?: 3

            val (freqType, freqCsv, periodUnit) = mapFrequency(rawFreq, rawDays, rawValidDays)

            val rawTrack = (rec["habitType"] as? String)?.lowercase().orEmpty()
            val checklistTitles = checklistsByHabit[id]
                ?.mapNotNull { (it["title"] as? String)?.trim()?.takeIf { s -> s.isNotEmpty() } }
                .orEmpty()

            val trackingType = when {
                rawTrack.contains("count") -> TrackingType.COUNT
                rawTrack.contains("check") || checklistTitles.isNotEmpty() -> TrackingType.CHECKLIST
                else -> TrackingType.TICK
            }
            val targetCount = ((rec["countGoal"] as? Long)?.toInt() ?: 1).coerceAtLeast(1)
            val countUnit = (rec["countUnit"] as? String)?.trim().orEmpty()

            habitTargetCountById[id] = targetCount
            habitChecklistCountById[id] = checklistTitles.size

            val reminderEnabled = (rec["isEnableNotification"] as? Boolean) == true
            val startTimeUs = rec["startTime"] as? Long
            val (remHour, remMin) = if (startTimeUs != null && startTimeUs > 0L) {
                val lt = Instant.ofEpochMilli(startTimeUs / 1000L).atZone(zoneId).toLocalTime()
                lt.hour to lt.minute
            } else {
                9 to 0
            }

            val catId = (rec["categoryId"] as? Long)
                ?: (rec["categoryIds"] as? List<*>)?.firstNotNullOfOrNull { it as? Long }

            val hideOnTimeline = (rec["isNoStreakOnTimeline"] as? Boolean) == true
            val isArchived = (rec["isArchived"] as? Boolean) == true
            val position = (rec["position"] as? Long)?.toInt() ?: idx

            val createdAtUs = rec["createdAt"] as? Long
            val createdEpochDay = if (createdAtUs != null && createdAtUs > 0L) {
                Instant.ofEpochMilli(createdAtUs / 1000L).atZone(zoneId).toLocalDate().toEpochDay()
            } else {
                LocalDate.now().toEpochDay()
            }

            HabitEntity(
                id = id,
                title = title,
                description = description,
                colorHex = mapColorIndex(colorIdx),
                iconKey = iconKey,
                type = habitType.name,
                frequencyType = freqType.name,
                frequencyDaysCsv = freqCsv,
                targetDaysPerPeriod = daysPerPeriod.coerceAtLeast(1),
                periodUnit = periodUnit.name,
                trackingType = trackingType.name,
                targetCount = targetCount,
                countUnit = countUnit,
                checklistItemsJson = HabitEntity.encodeChecklist(checklistTitles),
                reminderEnabled = reminderEnabled,
                reminderHour = remHour,
                reminderMinute = remMin,
                categoryId = catId?.takeIf { cid -> categories.any { it.id == cid } },
                showStreaksOnTimeline = !hideOnTimeline,
                sortOrder = position,
                isArchived = isArchived,
                createdDateEpochDay = createdEpochDay
            )
        }.sortedBy { it.sortOrder }

        val validHabitIds = habits.map { it.id }.toSet()

        // 4. Logs map keyed by (habitId, epochDay)
        val logsMap = linkedMapOf<Pair<Long, Long>, HabitLogEntity>()

        fun epochDayFromMicros(us: Long?): Long? {
            if (us == null || us <= 0L) return null
            return Instant.ofEpochMilli(us / 1000L).atZone(zoneId).toLocalDate().toEpochDay()
        }

        // 4a. HabitCompleted
        for (rec in readTable("HabitCompleted")) {
            val habitId = rec["habitId"] as? Long ?: continue
            if (habitId !in validHabitIds) continue
            val epochDay = epochDayFromMicros((rec["completedAt"] as? Long) ?: (rec["createdAt"] as? Long))
                ?: continue
            val target = habitTargetCountById[habitId] ?: 1
            val rawValue = (rec["value"] as? Long)?.toInt()
            val count = rawValue ?: target
            val isCompleted = count >= target
            val updatedMs = ((rec["updatedAt"] as? Long) ?: (rec["createdAt"] as? Long))?.div(1000L)
                ?: System.currentTimeMillis()

            val key = habitId to epochDay
            val existing = logsMap[key]
            logsMap[key] = HabitLogEntity(
                habitId = habitId,
                epochDay = epochDay,
                completedCount = maxOf(count, existing?.completedCount ?: 0),
                isCompleted = isCompleted || (existing?.isCompleted == true),
                completedChecklistJson = existing?.completedChecklistJson ?: "[]",
                note = existing?.note.orEmpty(),
                updatedAtMillis = updatedMs
            )
        }

        // 4b. ChecklistCompleted
        for (rec in readTable("ChecklistCompleted")) {
            val cid = rec["checklistId"] as? Long ?: continue
            val (mappedHabitId, itemIdx) = checklistIndexLookup[cid] ?: continue
            val habitId = (rec["habitId"] as? Long) ?: mappedHabitId
            if (habitId !in validHabitIds) continue
            val epochDay = epochDayFromMicros((rec["completedAt"] as? Long) ?: (rec["createdAt"] as? Long))
                ?: continue
            val key = habitId to epochDay
            val existing = logsMap[key]
            val set = existing?.completedChecklistIndices()?.toMutableSet() ?: mutableSetOf()
            set.add(itemIdx)
            val totalItems = habitChecklistCountById[habitId] ?: 1
            logsMap[key] = HabitLogEntity(
                habitId = habitId,
                epochDay = epochDay,
                completedCount = set.size,
                isCompleted = set.size >= totalItems || (existing?.isCompleted == true),
                completedChecklistJson = HabitLogEntity.encodeCompletedIndices(set),
                note = existing?.note.orEmpty(),
                updatedAtMillis = existing?.updatedAtMillis ?: System.currentTimeMillis()
            )
        }

        // 4c. Note
        for (rec in readTable("Note")) {
            val habitId = rec["habitId"] as? Long ?: continue
            if (habitId !in validHabitIds) continue
            val text = ((rec["plainText"] as? String) ?: (rec["text"] as? String))?.trim().orEmpty()
            if (text.isEmpty()) continue
            val epochDay = epochDayFromMicros((rec["createdAt"] as? Long) ?: (rec["updatedAt"] as? Long))
                ?: continue
            val key = habitId to epochDay
            val existing = logsMap[key]
            logsMap[key] = existing?.copy(
                note = if (existing.note.isBlank()) text else "${existing.note}\n$text"
            ) ?: HabitLogEntity(
                habitId = habitId,
                epochDay = epochDay,
                completedCount = 0,
                isCompleted = false,
                note = text
            )
        }

        return Triple(categories, habits, logsMap.values.toList())
    }

    private data class TreeEntry(val key: ByteArray, val value: ByteArray, val flags: Int)

    private fun walkTree(bytes: ByteArray, bb: ByteBuffer, rootPgno: Int, pageSize: Int): List<TreeEntry> {
        if (rootPgno < 0) return emptyList()
        val offLong = rootPgno.toLong() * pageSize.toLong()
        if (offLong < 0L || offLong + PAGE_HEADER_SIZE > bytes.size) return emptyList()
        val off = offLong.toInt()

        val flags = bb.getShort(off + 10).toInt() and 0xFFFF
        val lower = bb.getShort(off + 12).toInt() and 0xFFFF
        val numKeys = lower / 2
        val result = mutableListOf<TreeEntry>()

        if ((flags and P_LEAF) != 0) {
            for (i in 0 until numKeys) {
                val nodeRel = bb.getShort(off + PAGE_HEADER_SIZE + i * 2).toInt() and 0xFFFF
                val nOff = off + PAGE_HEADER_SIZE + nodeRel
                if (nOff + 8 > bytes.size) continue
                val dSize = bb.getInt(nOff)
                val nFlags = bytes[nOff + 4].toInt() and 0xFF
                val kSize = bb.getShort(nOff + 6).toInt() and 0xFFFF
                val keyStart = nOff + 8
                val valStart = keyStart + kSize
                if (valStart > bytes.size) continue
                val key = bytes.copyOfRange(keyStart, valStart)
                val value = if ((nFlags and N_BIG) != 0) {
                    val ovPgno = bb.getInt(valStart)
                    val ovStartLong = ovPgno.toLong() * pageSize.toLong() + PAGE_HEADER_SIZE
                    val ovEndLong = (ovStartLong + dSize).coerceAtMost(bytes.size.toLong())
                    if (ovStartLong in 0L..ovEndLong) {
                        bytes.copyOfRange(ovStartLong.toInt(), ovEndLong.toInt())
                    } else ByteArray(0)
                } else {
                    val valEnd = (valStart + dSize).coerceAtMost(bytes.size)
                    bytes.copyOfRange(valStart, valEnd)
                }
                result += TreeEntry(key, value, nFlags)
            }
        } else if ((flags and P_BRANCH) != 0) {
            for (i in 0 until numKeys) {
                val nodeRel = bb.getShort(off + PAGE_HEADER_SIZE + i * 2).toInt() and 0xFFFF
                val nOff = off + PAGE_HEADER_SIZE + nodeRel
                if (nOff + 4 > bytes.size) continue
                val childPgno = bb.getInt(nOff)
                result += walkTree(bytes, bb, childPgno, pageSize)
            }
        }
        return result
    }

    private fun propStaticSize(type: String): Int = when (type) {
        "Bool", "Byte" -> 1
        "Int", "Float" -> 4
        "Long", "Double", "DateTime" -> 8
        else -> 3 // String, Bytes, Object, *List -> 3-byte offset
    }

    private fun readU24(buf: ByteArray, pos: Int): Int {
        if (pos + 3 > buf.size) return 0
        return (buf[pos].toInt() and 0xFF) or
            ((buf[pos + 1].toInt() and 0xFF) shl 8) or
            ((buf[pos + 2].toInt() and 0xFF) shl 16)
    }

    private fun decodeRecord(schema: IsarSchema, key: ByteArray, buf: ByteArray): Map<String, Any?> {
        val out = linkedMapOf<String, Any?>()
        if (key.size == 8) {
            val kbb = ByteBuffer.wrap(key).order(ByteOrder.LITTLE_ENDIAN)
            out["_id"] = kbb.getLong(0) xor Long.MIN_VALUE
        }
        if (buf.size < 2) return out
        val bb = ByteBuffer.wrap(buf).order(ByteOrder.LITTLE_ENDIAN)
        val staticSize = bb.getShort(0).toInt() and 0xFFFF
        var pos = 2

        for (prop in schema.properties) {
            val sz = propStaticSize(prop.type)
            if (pos + sz > staticSize || pos + sz > buf.size) {
                out[prop.name] = null
                pos += sz
                continue
            }
            out[prop.name] = when (prop.type) {
                "Bool" -> when (buf[pos].toInt() and 0xFF) {
                    0 -> null
                    2 -> true
                    else -> false
                }
                "Byte" -> buf[pos].toInt() and 0xFF
                "Int" -> {
                    val v = bb.getInt(pos)
                    if (v == Int.MIN_VALUE) null else v
                }
                "Float" -> {
                    val v = bb.getFloat(pos)
                    if (v.isNaN()) null else v
                }
                "Long", "DateTime" -> {
                    val v = bb.getLong(pos)
                    if (v == Long.MIN_VALUE) null else v
                }
                "Double" -> {
                    val v = bb.getDouble(pos)
                    if (v.isNaN()) null else v
                }
                "String" -> {
                    val off = readU24(buf, pos)
                    if (off == 0 || off + 3 > buf.size) null else {
                        val len = readU24(buf, off)
                        val end = (off + 3 + len).coerceAtMost(buf.size)
                        String(buf, off + 3, end - (off + 3), Charsets.UTF_8)
                    }
                }
                "StringList" -> {
                    val off = readU24(buf, pos)
                    if (off == 0 || off + 3 > buf.size) null else {
                        val cnt = readU24(buf, off)
                        (0 until cnt).map { idx ->
                            val soff = readU24(buf, off + 3 + idx * 3)
                            if (soff == 0 || soff + 3 > buf.size) null else {
                                val len = readU24(buf, soff)
                                val end = (soff + 3 + len).coerceAtMost(buf.size)
                                String(buf, soff + 3, end - (soff + 3), Charsets.UTF_8)
                            }
                        }
                    }
                }
                "LongList", "DateTimeList" -> {
                    val off = readU24(buf, pos)
                    if (off == 0 || off + 3 > buf.size) null else {
                        val cnt = readU24(buf, off)
                        (0 until cnt).mapNotNull { idx ->
                            val eOff = off + 3 + idx * 8
                            if (eOff + 8 > buf.size) null else {
                                val v = bb.getLong(eOff)
                                if (v == Long.MIN_VALUE) null else v
                            }
                        }
                    }
                }
                else -> null
            }
            pos += sz
        }
        return out
    }

    private fun mapFrequency(
        rawFreq: String,
        rawDays: List<String>,
        rawValidDays: List<Int>
    ): Triple<FrequencyType, String, PeriodUnit> {
        val weekMap = mapOf("MO" to 1, "TU" to 2, "WE" to 3, "TH" to 4, "FR" to 5, "SA" to 6, "SU" to 7)
        val parsedWeekDays = rawDays.mapNotNull { weekMap[it.trim().uppercase()] }.toSet()

        return when {
            rawFreq.contains("month") && rawFreq.contains("day") -> {
                val monthDays = rawValidDays.filter { it in 1..31 }.sorted().joinToString(",")
                Triple(FrequencyType.SPECIFIC_DAYS_OF_MONTH, monthDays, PeriodUnit.MONTH)
            }
            rawFreq.contains("period") || rawFreq.contains("some") -> {
                val unit = if (rawFreq.contains("month")) PeriodUnit.MONTH else PeriodUnit.WEEK
                Triple(FrequencyType.SOME_DAYS_PER_PERIOD, "", unit)
            }
            rawFreq.contains("week") || parsedWeekDays.isNotEmpty() -> {
                val days = if (parsedWeekDays.isNotEmpty()) parsedWeekDays else setOf(1, 2, 3, 4, 5)
                Triple(FrequencyType.SPECIFIC_DAYS_OF_WEEK, days.sorted().joinToString(","), PeriodUnit.WEEK)
            }
            else -> Triple(FrequencyType.EVERYDAY, "", PeriodUnit.WEEK)
        }
    }

    private fun mapColorIndex(index: Int): Long {
        // Explicit known color indices from reference theme palette + full fallback
        return when (index) {
            0 -> 0xFFFFD600L // Vibrant Yellow
            64 -> 0xFFC62828L // Crimson Red
            else -> {
                val swatches = DayMarkPalette.AccentSwatches
                swatches[((index % swatches.size) + swatches.size) % swatches.size]
            }
        }
    }

    private fun mapIconKey(raw: String?): String {
        val k = raw?.trim()?.lowercase().orEmpty()
        return when {
            k.contains("fitness") || k.contains("gym") || k.contains("dumbbell") -> "dumbbell"
            k.contains("home") || k.contains("house") -> "home"
            k.contains("run") || k.contains("walk") -> "run"
            k.contains("bike") || k.contains("cycle") -> "bike"
            k.contains("water") || k.contains("drink") || k.contains("drop") -> "water"
            k.contains("book") || k.contains("read") -> "book"
            k.contains("code") || k.contains("laptop") -> "code"
            k.contains("meditat") || k.contains("self_improvement") || k.contains("yoga") -> "meditate"
            k.contains("bed") || k.contains("sleep") || k.contains("night") -> "sleep"
            k.contains("heart") || k.contains("favorite") -> "heart"
            k.contains("brain") || k.contains("psych") -> "brain"
            k.contains("food") || k.contains("restaurant") || k.contains("meal") -> "food"
            k.contains("spa") || k.contains("skin") -> "spa"
            k.contains("school") || k.contains("study") -> "study"
            k.contains("work") || k.contains("briefcase") -> "work"
            k.contains("money") || k.contains("saving") -> "savings"
            k.contains("music") -> "music"
            k.contains("brush") || k.contains("art") -> "art"
            k.contains("eco") || k.contains("leaf") -> "leaf"
            k.contains("coffee") -> "coffee"
            k.contains("med") || k.contains("pill") -> "pill"
            k.contains("pet") -> "pets"
            k.contains("smoke") -> "smoke_free"
            k.contains("phone") -> "no_phone"
            k.contains("star") -> "star"
            else -> "sun"
        }
    }
}
