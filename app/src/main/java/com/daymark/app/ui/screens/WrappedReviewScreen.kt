package com.daymark.app.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.daymark.app.domain.HabitStreakEngine
import com.daymark.app.ui.DayMarkUiState
import com.daymark.app.ui.components.MaskedReveal
import com.daymark.app.ui.components.stagedReveal
import com.daymark.app.ui.theme.LocalDayMarkColors
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private data class WrappedSummary(
    val periodTitle: String,
    val dateRangeLabel: String,
    val completionPercent: Int,
    val perfectDays: Int,
    val totalDays: Int,
    val totalCheckins: Int,
    val bestStreak: Int,
    val topHabitTitle: String,
    val topHabitCount: Int
)

@Composable
fun WrappedReviewScreen(
    uiState: DayMarkUiState,
    onSharePng: (Uri) -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    val context = LocalContext.current
    var isMonthly by remember { mutableStateOf(false) }

    val summary = remember(uiState.habits, uiState.allLogs, uiState.today, isMonthly) {
        computeWrappedSummary(uiState, isMonthly)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.textPrimary)
            }
            Text(
                text = "Wrapped Review",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        // Weekly / Monthly selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                .padding(4.dp)
        ) {
            listOf(false to "Last 7 Days", true to "Last 30 Days").forEach { (monthly, label) ->
                val sel = isMonthly == monthly
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) colors.accent else Color.Transparent)
                        .clickable { isMonthly = monthly }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = if (sel) colors.onAccent else colors.textSecondary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Cinema Wrapped Poster Card
            MaskedReveal(visible = true) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    colors.accent.copy(alpha = 0.22f),
                                    Color(0xFF10121A),
                                    Color(0xFF07080C)
                                )
                            )
                        )
                        .border(1.5.dp, colors.accent.copy(alpha = 0.45f), RoundedCornerShape(26.dp))
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(colors.accent)
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "DAYMARK WRAPPED",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.onAccent,
                                letterSpacing = 1.sp
                            )
                        }
                        Text(summary.dateRangeLabel, fontSize = 12.sp, color = Color(0xFFA7B0C6))
                    }

                    Column(modifier = Modifier.stagedReveal(0)) {
                        Text(summary.periodTitle, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFFDCE1EE))
                        Text(
                            text = "${summary.completionPercent}%",
                            fontSize = 56.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.accent
                        )
                        Text("Overall Consistency Score", fontSize = 13.sp, color = Color(0xFF9AA3B8))
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth().stagedReveal(1)
                    ) {
                        WrappedStatTile("Perfect Days", "${summary.perfectDays} / ${summary.totalDays}", colors.accent, Modifier.weight(1f))
                        WrappedStatTile("Check-Ins", "${summary.totalCheckins}", Color(0xFF60A5FA), Modifier.weight(1f))
                        WrappedStatTile("Top Streak", "${summary.bestStreak}d", Color(0xFFF472B6), Modifier.weight(1f))
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .stagedReveal(2)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = colors.accent, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("MVP Habit", fontSize = 11.sp, color = Color(0xFF9AA3B8))
                            Text(
                                text = summary.topHabitTitle,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (summary.topHabitCount > 0) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.LocalFireDepartment, null, tint = colors.accent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("${summary.topHabitCount}x", fontWeight = FontWeight.Bold, color = colors.accent)
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val uri = renderWrappedCardPng(context, summary, colors.accent.toArgb())
                    if (uri != null) onSharePng(uri)
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
            ) {
                Icon(Icons.Rounded.Share, null, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(8.dp))
                Text("Share Wrapped Card (PNG)", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            }
        }
    }
}

@Composable
private fun WrappedStatTile(label: String, value: String, tint: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .padding(12.dp)
    ) {
        Text(value, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = tint, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Text(label, fontSize = 11.sp, color = Color(0xFF9AA3B8), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun computeWrappedSummary(uiState: DayMarkUiState, monthly: Boolean): WrappedSummary {
    val totalDays = if (monthly) 30 else 7
    val today = uiState.today
    val start = today.minusDays((totalDays - 1).toLong())
    val fmt = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
    val habits = uiState.habits.map { it.habit }
    val logs = uiState.allLogs
    val weekStart = uiState.settings.weekStartDay

    val doneByDay = logs.filter { it.isCompleted || it.isFrozen }
        .groupBy { it.epochDay }
        .mapValues { (_, list) -> list.map { it.habitId }.toSet() }

    var scheduledTotal = 0
    var fulfilledTotal = 0
    var perfectDays = 0
    for (offset in 0 until totalDays) {
        val day = start.plusDays(offset.toLong())
        val sched = habits.filter { HabitStreakEngine.isVisibleForDay(it, logs, day, weekStart) }
        if (sched.isEmpty()) continue
        val doneSet = doneByDay[day.toEpochDay()].orEmpty()
        val doneCount = sched.count { it.id in doneSet }
        scheduledTotal += sched.size
        fulfilledTotal += doneCount
        if (doneCount == sched.size) perfectDays++
    }

    val pct = if (scheduledTotal == 0) 0 else ((fulfilledTotal.toDouble() / scheduledTotal.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
    val startEpoch = start.toEpochDay()
    val endEpoch = today.toEpochDay()
    val periodLogs = logs.filter { it.epochDay in startEpoch..endEpoch && it.isCompleted }
    val totalCheckins = periodLogs.size
    val bestStreak = uiState.habits.maxOfOrNull { it.stats.bestStreak } ?: 0

    val topPair = periodLogs.groupingBy { it.habitId }.eachCount().maxByOrNull { it.value }
    val topHabitTitle = topPair?.let { (hid, _) -> habits.firstOrNull { it.id == hid }?.title } ?: "Keep Building!"
    val topHabitCount = topPair?.value ?: 0

    return WrappedSummary(
        periodTitle = if (monthly) "Your Month in Review" else "Your Week in Review",
        dateRangeLabel = "${start.format(fmt)} – ${today.format(fmt)}",
        completionPercent = pct,
        perfectDays = perfectDays,
        totalDays = totalDays,
        totalCheckins = totalCheckins,
        bestStreak = bestStreak,
        topHabitTitle = topHabitTitle,
        topHabitCount = topHabitCount
    )
}

private fun renderWrappedCardPng(context: Context, summary: WrappedSummary, accentArgb: Int): Uri? {
    return runCatching {
        val w = 1080
        val h = 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, h.toFloat(), intArrayOf(0xFF171A24.toInt(), 0xFF07080C.toInt()), null, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = accentArgb
        }
        canvas.drawRoundRect(RectF(48f, 48f, w - 48f, h - 48f), 56f, 56f, borderPaint)

        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentArgb }
        canvas.drawRoundRect(RectF(100f, 110f, 490f, 178f), 34f, 34f, pillPaint)

        val darkText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF07080C.toInt()
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("DAYMARK WRAPPED", 136f, 155f, darkText)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF9AA3B8.toInt()
            textSize = 36f
        }
        canvas.drawText(summary.dateRangeLabel, 100f, 260f, subPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 62f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(summary.periodTitle, 100f, 350f, titlePaint)

        val bigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentArgb
            textSize = 210f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("${summary.completionPercent}%", 100f, 600f, bigPaint)
        canvas.drawText("Overall Consistency Score", 100f, 670f, subPaint)

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF151824.toInt() }
        val statValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 64f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val stats = listOf(
            "Perfect Days" to "${summary.perfectDays}/${summary.totalDays}",
            "Check-Ins" to "${summary.totalCheckins}",
            "Best Streak" to "${summary.bestStreak}d"
        )
        stats.forEachIndexed { i, (lbl, v) ->
            val left = 100f + i * 300f
            canvas.drawRoundRect(RectF(left, 760f, left + 275f, 940f), 32f, 32f, cardPaint)
            canvas.drawText(v, left + 28f, 848f, statValPaint)
            canvas.drawText(lbl, left + 28f, 905f, subPaint.apply { textSize = 28f })
        }

        canvas.drawRoundRect(RectF(100f, 1000f, w - 100f, 1170f), 32f, 32f, cardPaint)
        canvas.drawText("MVP HABIT", 140f, 1060f, subPaint.apply { textSize = 26f })
        canvas.drawText(summary.topHabitTitle.take(26), 140f, 1130f, titlePaint.apply { textSize = 48f })

        val brandLeft = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val brandRight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF9AA3B8.toInt()
            textSize = 26f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("DayMark", 100f, 1264f, brandLeft)
        canvas.drawText("modali.powerpme.com/daymark", w - 100f, 1264f, brandRight)

        val outFile = File(context.cacheDir, "daymark_wrapped_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    }.getOrNull()
}
