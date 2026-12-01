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
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Share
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
import com.daymark.app.ui.DayMarkUiState
import com.daymark.app.ui.HabitWithDetails
import com.daymark.app.ui.theme.LocalDayMarkColors
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

/**
 * Exact Habit Score screen matching uploaded Habit Score screenshot:
 * Top bar: <- | "Habit Score" (i) | Share circle
 * Overall Score card with 3-segment speedometer gauge (Red, Amber, Green) + tapered needle + "X.XX out of 100" pill
 * 2-column grid of per-habit mini speedometer cards with habit-colored arc + needle + "X.X%" pill.
 */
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
                    "Habit Score measures the strength of your habits from 0 to 100 based on your consistency over time. Checking off habits daily builds strength steadily, while missing days gently lowers it.",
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

/**
 * 3-segment speedometer gauge (Red, Amber, Green) with smooth tapered needle matching the reference screenshot.
 */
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

        // Gauge spans from 175° (left) clockwise 190° to 365° (right)
        // 3 distinct rounded-cap segments with gaps
        val stroke = Stroke(width = strokeW, cap = StrokeCap.Round)
        // Left Red segment (175° to 216°)
        drawArc(
            color = Color(0xFFE55947),
            startAngle = 175f,
            sweepAngle = 40f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        // Middle Gold/Olive segment (231° to 309°)
        drawArc(
            color = Color(0xFF7D6224),
            startAngle = 231f,
            sweepAngle = 78f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        // Right Green segment (324° to 365°)
        drawArc(
            color = Color(0xFF2E6A42),
            startAngle = 324f,
            sweepAngle = 41f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )

        // Tapered gray needle pointing to angle mapped from 0..100 across 175°..365°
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

                // Mini arc spans 220° to 320° (100° sweep across top)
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
