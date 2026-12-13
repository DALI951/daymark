package com.daymark.app.data.backup

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.daymark.app.data.model.CategoryEntity
import com.daymark.app.data.model.HabitEntity
import com.daymark.app.data.model.HabitLogEntity
import com.daymark.app.domain.HabitStreakEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Serializable
data class BackupCategory(
    val id: Long,
    val name: String,
    val colorHex: Long,
    val iconKey: String,
    val sortOrder: Int
)

@Serializable
data class BackupHabit(
    val id: Long,
    val title: String,
    val description: String = "",
    val colorHex: Long,
    val iconKey: String,
    val type: String,
    val frequencyType: String,
    val frequencyDaysCsv: String = "",
    val targetDaysPerPeriod: Int = 3,
    val periodUnit: String = "WEEK",
    val trackingType: String,
    val targetCount: Int = 1,
    val countUnit: String = "",
    val checklistItemsJson: String = "[]",
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val categoryId: Long? = null,
    val showStreaksOnTimeline: Boolean = true,
    val sortOrder: Int = 0,
    val isArchived: Boolean = false,
    val createdDateEpochDay: Long,
    val timeOfDay: String = "ANYTIME",
    val cueTrigger: String = "",
    val timerTargetMinutes: Int = 15,
    val quitStartEpochMillis: Long = 0L
)

@Serializable
data class BackupLog(
    val habitId: Long,
    val epochDay: Long,
    val completedCount: Int,
    val isCompleted: Boolean,
    val completedChecklistJson: String = "[]",
    val note: String = "",
    val updatedAtMillis: Long = 0L,
    val isFrozen: Boolean = false,
    val timerSecondsSpent: Int = 0
)

@Serializable
data class DayMarkBackupPayload(
    val schemaVersion: Int = 2,
    val appName: String = "DayMark",
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val categories: List<BackupCategory> = emptyList(),
    val habits: List<BackupHabit> = emptyList(),
    val logs: List<BackupLog> = emptyList()
)

object BackupExportManager {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun serializeToJson(
        categories: List<CategoryEntity>,
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>
    ): String {
        val payload = DayMarkBackupPayload(
            categories = categories.map { BackupCategory(it.id, it.name, it.colorHex, it.iconKey, it.sortOrder) },
            habits = habits.map {
                BackupHabit(
                    id = it.id,
                    title = it.title,
                    description = it.description,
                    colorHex = it.colorHex,
                    iconKey = it.iconKey,
                    type = it.type,
                    frequencyType = it.frequencyType,
                    frequencyDaysCsv = it.frequencyDaysCsv,
                    targetDaysPerPeriod = it.targetDaysPerPeriod,
                    periodUnit = it.periodUnit,
                    trackingType = it.trackingType,
                    targetCount = it.targetCount,
                    countUnit = it.countUnit,
                    checklistItemsJson = it.checklistItemsJson,
                    reminderEnabled = it.reminderEnabled,
                    reminderHour = it.reminderHour,
                    reminderMinute = it.reminderMinute,
                    categoryId = it.categoryId,
                    showStreaksOnTimeline = it.showStreaksOnTimeline,
                    sortOrder = it.sortOrder,
                    isArchived = it.isArchived,
                    createdDateEpochDay = it.createdDateEpochDay,
                    timeOfDay = it.timeOfDay,
                    cueTrigger = it.cueTrigger,
                    timerTargetMinutes = it.timerTargetMinutes,
                    quitStartEpochMillis = it.quitStartEpochMillis
                )
            },
            logs = logs.map {
                BackupLog(
                    habitId = it.habitId,
                    epochDay = it.epochDay,
                    completedCount = it.completedCount,
                    isCompleted = it.isCompleted,
                    completedChecklistJson = it.completedChecklistJson,
                    note = it.note,
                    updatedAtMillis = it.updatedAtMillis,
                    isFrozen = it.isFrozen,
                    timerSecondsSpent = it.timerSecondsSpent
                )
            }
        )
        return json.encodeToString(payload)
    }

    fun parseFromJson(raw: String): Triple<List<CategoryEntity>, List<HabitEntity>, List<HabitLogEntity>> {
        val payload = json.decodeFromString<DayMarkBackupPayload>(raw)
        val categories = payload.categories.map {
            CategoryEntity(it.id, it.name, it.colorHex, it.iconKey, it.sortOrder)
        }
        val habits = payload.habits.map {
            HabitEntity(
                id = it.id,
                title = it.title,
                description = it.description,
                colorHex = it.colorHex,
                iconKey = it.iconKey,
                type = it.type,
                frequencyType = it.frequencyType,
                frequencyDaysCsv = it.frequencyDaysCsv,
                targetDaysPerPeriod = it.targetDaysPerPeriod,
                periodUnit = it.periodUnit,
                trackingType = it.trackingType,
                targetCount = it.targetCount,
                countUnit = it.countUnit,
                checklistItemsJson = it.checklistItemsJson,
                reminderEnabled = it.reminderEnabled,
                reminderHour = it.reminderHour,
                reminderMinute = it.reminderMinute,
                categoryId = it.categoryId,
                showStreaksOnTimeline = it.showStreaksOnTimeline,
                sortOrder = it.sortOrder,
                isArchived = it.isArchived,
                createdDateEpochDay = it.createdDateEpochDay,
                timeOfDay = it.timeOfDay,
                cueTrigger = it.cueTrigger,
                timerTargetMinutes = it.timerTargetMinutes,
                quitStartEpochMillis = it.quitStartEpochMillis
            )
        }
        val logs = payload.logs.map {
            HabitLogEntity(
                habitId = it.habitId,
                epochDay = it.epochDay,
                completedCount = it.completedCount,
                isCompleted = it.isCompleted,
                completedChecklistJson = it.completedChecklistJson,
                note = it.note,
                updatedAtMillis = it.updatedAtMillis,
                isFrozen = it.isFrozen,
                timerSecondsSpent = it.timerSecondsSpent
            )
        }
        return Triple(categories, habits, logs)
    }

    suspend fun writeJsonBackup(
        context: Context,
        uri: Uri,
        categories: List<CategoryEntity>,
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>
    ) = withContext(Dispatchers.IO) {
        val content = serializeToJson(categories, habits, logs)
        val outStream = runCatching { context.contentResolver.openOutputStream(uri, "wt") }.getOrNull()
            ?: context.contentResolver.openOutputStream(uri)
            ?: error("Unable to open destination file")
        outStream.use { out ->
            out.write(content.toByteArray(Charsets.UTF_8))
            out.flush()
        }
    }

    suspend fun createShareableJsonBackup(
        context: Context,
        categories: List<CategoryEntity>,
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>
    ): Uri = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "DayMark_backup_${LocalDate.now()}.json")
        file.writeText(serializeToJson(categories, habits, logs), Charsets.UTF_8)
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    suspend fun readAnyBackup(
        context: Context,
        uri: Uri
    ): Triple<List<CategoryEntity>, List<HabitEntity>, List<HabitLogEntity>> = withContext(Dispatchers.IO) {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Unable to read backup file")
        if (bytes.isEmpty()) error("Selected file is empty")
        if (IsarBackupImporter.isIsarBinary(bytes)) {
            IsarBackupImporter.parse(bytes)
        } else {
            val raw = bytes.toString(Charsets.UTF_8).trimStart('\uFEFF').trim()
            if (!raw.startsWith("{")) {
                error("Unsupported file format. Choose a DayMark .json or .isar backup file.")
            }
            parseFromJson(raw)
        }
    }

    fun generateCsv(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        categories: List<CategoryEntity>
    ): String {
        val catById = categories.associateBy { it.id }
        val habitById = habits.associateBy { it.id }
        val sb = StringBuilder()
        sb.appendLine("Date,Habit,Category,Type,Tracking,Completed,Frozen,Count,Target,TimerSeconds,Note")
        val sortedLogs = logs.sortedWith(compareByDescending<HabitLogEntity> { it.epochDay }.thenBy { it.habitId })
        for (log in sortedLogs) {
            val habit = habitById[log.habitId] ?: continue
            val cat = habit.categoryId?.let { catById[it]?.name }.orEmpty()
            val date = LocalDate.ofEpochDay(log.epochDay).format(DateTimeFormatter.ISO_LOCAL_DATE)
            sb.appendLine(
                listOf(
                    date,
                    csvEscape(habit.title),
                    csvEscape(cat),
                    habit.type,
                    habit.trackingType,
                    log.isCompleted.toString(),
                    log.isFrozen.toString(),
                    log.completedCount.toString(),
                    habit.targetCount.toString(),
                    log.timerSecondsSpent.toString(),
                    csvEscape(log.note)
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    private fun csvEscape(value: String): String {
        val clean = value.replace("\r", " ").replace("\n", " ")
        return if (clean.contains(",") || clean.contains("\"")) {
            "\"${clean.replace("\"", "\"\"")}\""
        } else {
            clean
        }
    }

    suspend fun writeCsvExport(
        context: Context,
        uri: Uri,
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        categories: List<CategoryEntity>
    ) = withContext(Dispatchers.IO) {
        val csv = generateCsv(habits, logs, categories)
        val outStream = runCatching { context.contentResolver.openOutputStream(uri, "wt") }.getOrNull()
            ?: context.contentResolver.openOutputStream(uri)
            ?: error("Unable to open CSV destination")
        outStream.use { out ->
            out.write(csv.toByteArray(Charsets.UTF_8))
            out.flush()
        }
    }

    suspend fun createShareableCsv(
        context: Context,
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        categories: List<CategoryEntity>
    ): Uri = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "DayMark_habits_${LocalDate.now()}.csv")
        file.writeText(generateCsv(habits, logs, categories), Charsets.UTF_8)
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    suspend fun createShareablePdfReport(
        context: Context,
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        today: LocalDate = LocalDate.now()
    ): Uri = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "DayMark_report_${today}.pdf")
        buildPdfDocument(habits, logs, today) { doc ->
            FileOutputStream(file).use { doc.writeTo(it) }
        }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    suspend fun writePdfReport(
        context: Context,
        uri: Uri,
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        today: LocalDate = LocalDate.now()
    ) = withContext(Dispatchers.IO) {
        buildPdfDocument(habits, logs, today) { doc ->
            val outStream = runCatching { context.contentResolver.openOutputStream(uri, "wt") }.getOrNull()
                ?: context.contentResolver.openOutputStream(uri)
                ?: error("Unable to open PDF destination")
            outStream.use { doc.writeTo(it) }
        }
    }

    private fun buildPdfDocument(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        today: LocalDate,
        write: (PdfDocument) -> Unit
    ) {
        val document = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        var pageNum = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111111")
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#555555")
            textSize = 11f
        }
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111111")
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#222222")
            textSize = 11f
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFD600")
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E0E0E0")
            strokeWidth = 1f
        }

        // Accent header banner
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 76f, accentPaint)
        canvas.drawText("DayMark Habit Progress Report", 36f, 38f, titlePaint)
        canvas.drawText(
            "Generated on ${today.format(DateTimeFormatter.ofPattern("MMMM d, yyyy"))}",
            36f,
            58f,
            subtitlePaint
        )

        val activeHabits = habits.filter { !it.isArchived }
        val totalCheckIns = logs.count { it.isCompleted }
        val statsByHabit = activeHabits.associateWith { HabitStreakEngine.computeStats(it, logs, today) }
        val avgCompletion = if (statsByHabit.isEmpty()) 0 else {
            statsByHabit.values.map { it.completionRatePercent }.average().toInt()
        }
        val bestOverallStreak = statsByHabit.values.maxOfOrNull { it.bestStreak } ?: 0

        var y = 110f
        canvas.drawText("Overview", 36f, y, headerPaint)
        y += 22f
        canvas.drawText("Active Habits: ${activeHabits.size}    |    Total Check-ins: $totalCheckIns", 36f, y, bodyPaint)
        y += 18f
        canvas.drawText("Average Completion Rate: $avgCompletion%    |    Best Streak: $bestOverallStreak days", 36f, y, bodyPaint)
        y += 18f
        canvas.drawLine(36f, y, pageWidth - 36f, y, dividerPaint)
        y += 26f

        canvas.drawText("Habit Breakdown", 36f, y, headerPaint)
        y += 22f

        for ((habit, stats) in statsByHabit) {
            if (y > pageHeight - 80) {
                document.finishPage(page)
                pageNum++
                page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = 48f
            }
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = habit.colorHex.toInt()
            }
            canvas.drawCircle(44f, y - 4f, 5f, dotPaint)
            canvas.drawText(habit.title, 58f, y, headerPaint.apply { textSize = 12f })
            y += 16f
            canvas.drawText(
                "Current Streak: ${stats.currentStreak}d   |   Best: ${stats.bestStreak}d   |   Total: ${stats.totalCompleted}   |   Rate: ${stats.completionRatePercent}%",
                58f,
                y,
                bodyPaint
            )
            y += 14f
            canvas.drawLine(36f, y, pageWidth - 36f, y, dividerPaint)
            y += 20f
        }

        document.finishPage(page)
        try {
            write(document)
        } finally {
            document.close()
        }
    }
}
