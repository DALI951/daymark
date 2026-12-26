package com.daymark.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daymark.app.data.model.DailyCheckInEntity
import com.daymark.app.data.model.HabitLogEntity
import com.daymark.app.domain.HabitCorrelation
import com.daymark.app.domain.HabitStreakEngine
import com.daymark.app.domain.SmartInsights
import com.daymark.app.ui.DayMarkUiState
import com.daymark.app.ui.HabitWithDetails
import com.daymark.app.ui.theme.LocalDayMarkColors
import com.daymark.app.ui.theme.studioCardSurface
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HabitScoreScreen(
    uiState: DayMarkUiState,
    onBack: () -> Unit,
    onOpenShareProgress: () -> Unit,
    onOpenHabitDetail: (Long) -> Unit
) {
    val colors = LocalDayMarkColors.current
    var showInfoDialog by remember { mutableStateOf(false) }

    BackHandler {
        if (showInfoDialog) showInfoDialog = false else onBack()
    }

    val habits = uiState.habits
    val overallScore = remember(habits) {
        if (habits.isEmpty()) 0.0 else habits.map { it.stats.habitScorePercent }.average()
    }
    val insights = remember(habits, uiState.allLogs, uiState.today, uiState.settings.weekStartDay) {
        HabitStreakEngine.computeSmartInsights(
            habits = habits.map { it.habit },
            logs = uiState.allLogs,
            today = uiState.today,
            weekStartDay = uiState.settings.weekStartDay
        )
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
                text = "Habit Score",
                fontSize = 22.sp,
                fontWeight = FontWeight.Normal,
                color = colors.textPrimary
            )
            IconButton(onClick = { showInfoDialog = true }) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = "About Habit Score",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .padding(end = 8.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.surface)
                    .clickable(onClick = onOpenShareProgress),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Share, contentDescription = "Share", tint = colors.textPrimary, modifier = Modifier.size(20.dp))
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Big Overall Score card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 22.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Overall Score",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Spacer(Modifier.height(14.dp))
                        OverallSpeedometerGauge(
                            scorePercent = overallScore.toFloat(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(colors.accent.copy(alpha = 0.14f))
                                .padding(horizontal = 18.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.2f out of 100", overallScore),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }

            // 2-column grid of per-habit mini Speedometer cards
            val rows = habits.chunked(2)
            items(rows.size) { rowIdx ->
                val pair = rows[rowIdx]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { item ->
                        HabitMiniScoreCard(
                            item = item,
                            onClick = { onOpenHabitDetail(item.habit.id) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }

            // Smart Insights Engine section
            if (habits.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Smart Insights",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                }

                item {
                    MomentumAndPerfectRow(insights = insights)
                }

                if (insights.weekdayStats.any { it.scheduledCount > 0 }) {
                    item {
                        WeekdayRhythmCard(insights = insights)
                    }
                }

                if (insights.topCorrelations.isNotEmpty()) {
                    item {
                        HabitCorrelationsCard(correlations = insights.topCorrelations)
                    }
                }

                if (uiState.dailyCheckIns.isNotEmpty()) {
                    item {
                        MoodEnergyInsightCard(
                            checkIns = uiState.dailyCheckIns,
                            habits = habits,
                            allLogs = uiState.allLogs
                        )
                    }
                }

                if (insights.totalFocusMinutes > 0 || insights.totalCheckIns > 0) {
                    item {
                        FocusAndTotalsCard(insights = insights)
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            containerColor = colors.surface,
            title = { Text("What is Habit Score?", color = colors.textPrimary) },
            text = {
                Text(
                    "Habit Score measures the strength of your habits from 0 to 100 based on your consistency over time. Checking off habits daily builds strength steadily, frozen days protect your score, and missing scheduled days gently lowers it.",
                    color = colors.textSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showInfoDialog = false }) {
                    Text("Got it", color = colors.accent, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun MomentumAndPerfectRow(insights: SmartInsights) {
    val colors = LocalDayMarkColors.current
    val delta = insights.momentumDeltaPercent
    val positive = delta >= 0
    val deltaColor = if (positive) Color(0xFF4CAF50) else Color(0xFFEF5350)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.surface,
            modifier = Modifier.weight(1f)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = colors.accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Perfect Days", fontSize = 12.sp, color = colors.textSecondary)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "${insights.perfectDaysLast30}",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                Text(
                    text = if (insights.currentPerfectStreak > 0) {
                        "Last 30d · ${insights.currentPerfectStreak}d streak"
                    } else {
                        "In the last 30 days"
                    },
                    fontSize = 11.sp,
                    color = colors.textMuted
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.surface,
            modifier = Modifier.weight(1f)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (positive) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown,
                        contentDescription = null,
                        tint = deltaColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("7-Day Momentum", fontSize = 12.sp, color = colors.textSecondary)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "${if (positive) "+" else ""}$delta%",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = deltaColor
                )
                Text(
                    text = "${insights.last7RatePercent}% vs ${insights.prior7RatePercent}% last wk",
                    fontSize = 11.sp,
                    color = colors.textMuted
                )
            }
        }
    }
}

@Composable
private fun WeekdayRhythmCard(insights: SmartInsights) {
    val colors = LocalDayMarkColors.current
    val best = insights.bestWeekday
    val weak = insights.weakestWeekday

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Weekly Rhythm", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                if (best != null) {
                    Text(
                        text = "Peak: ${best.shortLabel} (${best.ratePercent}%)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.accent
                    )
                }
            }
            Spacer(Modifier.height(14.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp)
            ) {
                val stats = insights.weekdayStats
                val count = stats.size.coerceAtLeast(1)
                val barW = size.width / (count * 2.1f)
                val gap = (size.width - barW * count) / (count + 1)
                val cr = CornerRadius(6.dp.toPx(), 6.dp.toPx())

                stats.forEachIndexed { idx, st ->
                    val x = gap + idx * (barW + gap)
                    drawRoundRect(
                        color = Color(0xFF1F1F1F),
                        topLeft = Offset(x, 0f),
                        size = Size(barW, size.height),
                        cornerRadius = cr
                    )
                    val ratio = (st.ratePercent / 100f).coerceIn(0f, 1f)
                    val h = size.height * ratio
                    if (h > 0f) {
                        val barColor = when {
                            best != null && st.dayOfWeek == best.dayOfWeek -> colors.accent
                            weak != null && st.dayOfWeek == weak.dayOfWeek && weak.ratePercent < (best?.ratePercent ?: 100) -> Color(0xFFE57358)
                            else -> colors.accent.copy(alpha = 0.50f)
                        }
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(x, size.height - h),
                            size = Size(barW, h),
                            cornerRadius = cr
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                insights.weekdayStats.forEach { st ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(st.shortLabel, fontSize = 11.sp, color = colors.textSecondary)
                        Text("${st.ratePercent}%", fontSize = 10.sp, color = colors.textMuted)
                    }
                }
            }

            if (best != null && weak != null && best.dayOfWeek != weak.dayOfWeek && best.ratePercent > weak.ratePercent) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "You're strongest on ${best.fullLabel}s (${best.ratePercent}%) and dip most on ${weak.fullLabel}s (${weak.ratePercent}%).",
                    fontSize = 12.sp,
                    color = colors.textSecondary
                )
            }
        }
    }
}

@Composable
private fun HabitCorrelationsCard(correlations: List<HabitCorrelation>) {
    val colors = LocalDayMarkColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Link, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Habit Power Pairs", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
            }
            correlations.forEach { c ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceElevated)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color(c.anchorColorHex))
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Doing \"${c.anchorHabitTitle}\" boosts \"${c.linkedHabitTitle}\"",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "${c.conditionalRatePercent}% completion (+${c.liftPercent}% above average)",
                            fontSize = 12.sp,
                            color = Color(0xFF4CAF50)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FocusAndTotalsCard(insights: SmartInsights) {
    val colors = LocalDayMarkColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(colors.accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Lifetime Totals", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                    Text(
                        text = "${insights.totalCheckIns} check-ins · ${insights.totalFocusMinutes}m focused",
                        fontSize = 12.sp,
                        color = colors.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun OverallSpeedometerGauge(
    scorePercent: Float,
    modifier: Modifier = Modifier
) {
    val clamped = scorePercent.coerceIn(0f, 100f)
    Canvas(modifier = modifier) {
        val strokeW = 20.dp.toPx()
        val arcDiameter = minOf(size.width * 0.72f, size.height * 1.38f)
        val topLeft = Offset((size.width - arcDiameter) / 2f, strokeW * 0.8f)
        val arcSize = Size(arcDiameter, arcDiameter)
        val center = Offset(topLeft.x + arcDiameter / 2f, topLeft.y + arcDiameter / 2f)
        val radius = arcDiameter / 2f

        val stroke = Stroke(width = strokeW, cap = StrokeCap.Round)
        drawArc(
            color = Color(0xFFE55947),
            startAngle = 175f,
            sweepAngle = 40f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        drawArc(
            color = Color(0xFF7D6224),
            startAngle = 231f,
            sweepAngle = 78f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        drawArc(
            color = Color(0xFF2E6A42),
            startAngle = 324f,
            sweepAngle = 41f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )

        val angleDeg = 175.0 + (clamped / 100.0) * 190.0
        drawTaperedNeedle(
            center = center,
            angleDeg = angleDeg,
            length = radius * 0.86f,
            baseRadius = 9.dp.toPx(),
            color = Color(0xFF6B6B6B)
        )
    }
}

@Composable
private fun HabitMiniScoreCard(
    item: HabitWithDetails,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDayMarkColors.current
    val hc = Color(item.habit.colorHex)
    val score = item.stats.habitScorePercent.toFloat().coerceIn(0f, 100f)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
            ) {
                val strokeW = 11.dp.toPx()
                val arcDiameter = minOf(size.width * 0.78f, size.height * 1.45f)
                val topLeft = Offset((size.width - arcDiameter) / 2f, strokeW * 0.6f)
                val arcSize = Size(arcDiameter, arcDiameter)
                val center = Offset(topLeft.x + arcDiameter / 2f, topLeft.y + arcDiameter / 2f)
                val radius = arcDiameter / 2f

                val startA = 215f
                val totalSweep = 110f
                drawArc(
                    color = hc.copy(alpha = 0.16f),
                    startAngle = startA,
                    sweepAngle = totalSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeW)
                )
                val progSweep = (totalSweep * (score / 100f)).coerceAtLeast(if (score > 0f) 4f else 0f)
                if (progSweep > 0f) {
                    drawArc(
                        color = hc,
                        startAngle = startA,
                        sweepAngle = progSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW)
                    )
                }

                val angleDeg = startA + (score / 100.0) * totalSweep
                drawTaperedNeedle(
                    center = center,
                    angleDeg = angleDeg,
                    length = radius * 0.90f,
                    baseRadius = 5.5.dp.toPx(),
                    color = Color(0xFF6B6B6B)
                )
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = item.habit.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(hc.copy(alpha = 0.14f))
                    .padding(horizontal = 14.dp, vertical = 5.dp)
            ) {
                Text(
                    text = String.format(Locale.US, "%.1f%%", item.stats.habitScorePercent),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary
                )
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTaperedNeedle(
    center: Offset,
    angleDeg: Double,
    length: Float,
    baseRadius: Float,
    color: Color
) {
    val rad = Math.toRadians(angleDeg)
    val tip = Offset(
        x = center.x + (cos(rad) * length).toFloat(),
        y = center.y + (sin(rad) * length).toFloat()
    )
    val perp1 = rad + Math.PI / 2.0
    val perp2 = rad - Math.PI / 2.0
    val b1 = Offset(center.x + (cos(perp1) * baseRadius).toFloat(), center.y + (sin(perp1) * baseRadius).toFloat())
    val b2 = Offset(center.x + (cos(perp2) * baseRadius).toFloat(), center.y + (sin(perp2) * baseRadius).toFloat())
    val path = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(b1.x, b1.y)
        lineTo(b2.x, b2.y)
        close()
    }
    drawPath(path, color)
    drawCircle(color, radius = baseRadius, center = center)
}

@Composable
private fun MoodEnergyInsightCard(
    checkIns: List<DailyCheckInEntity>,
    habits: List<HabitWithDetails>,
    allLogs: List<HabitLogEntity>
) {
    val colors = LocalDayMarkColors.current
    val recent = remember(checkIns) { checkIns.take(30) }
    val avgMood = remember(recent) { recent.map { it.moodScore }.average() }
    val avgEnergy = remember(recent) { recent.map { it.energyScore }.average() }
    val topFriction = remember(recent) {
        recent.map { it.frictionTag }.filter { it.isNotBlank() && it != "Smooth Day" }
            .groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
    }
    val highCompletionMoodLift = remember(recent, habits, allLogs) {
        if (recent.size < 2 || habits.isEmpty()) null
        else {
            val doneByDay = allLogs.filter { it.isCompleted || it.isMicroWin }.groupBy { it.epochDay }
            val highDays = recent.filter { ci ->
                val doneCount = doneByDay[ci.epochDay]?.size ?: 0
                doneCount.toFloat() / habits.size.coerceAtLeast(1) >= 0.7f
            }
            val lowDays = recent.filterNot { it in highDays }
            if (highDays.isNotEmpty() && lowDays.isNotEmpty()) {
                val lift = highDays.map { it.moodScore }.average() - lowDays.map { it.moodScore }.average()
                lift
            } else null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .studioCardSurface(cornerRadius = 20.dp, highlightColor = colors.freeze, isActiveGlow = true)
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Mood & Energy Pulse", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                Text("${recent.size}d logged", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = colors.freeze)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surfaceElevated)
                        .padding(12.dp)
                ) {
                    Text("AVG MOOD", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = colors.textSecondary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = String.format(Locale.US, "%.1f / 5", avgMood),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.accent
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surfaceElevated)
                        .padding(12.dp)
                ) {
                    Text("AVG ENERGY", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = colors.textSecondary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = String.format(Locale.US, "%.1f / 5", avgEnergy),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.freeze
                    )
                }
            }
            if (highCompletionMoodLift != null && highCompletionMoodLift > 0.15) {
                Text(
                    text = String.format(Locale.US, "On days you finish 70%%+ of your habits, your mood averages +%.1f higher.", highCompletionMoodLift),
                    fontSize = 12.5.sp,
                    color = colors.textPrimary
                )
            }
            if (!topFriction.isNullOrBlank()) {
                Text(
                    text = "Top skip friction: $topFriction · Try setting a 2-min Micro-Win fallback.",
                    fontSize = 12.sp,
                    color = colors.textSecondary
                )
            }
        }
    }
}
