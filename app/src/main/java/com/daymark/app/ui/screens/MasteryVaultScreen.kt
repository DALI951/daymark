package com.daymark.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daymark.app.data.model.MasteryTier
import com.daymark.app.ui.DayMarkUiState
import com.daymark.app.ui.HabitWithDetails
import com.daymark.app.ui.components.ExpressiveBadgePolygon
import com.daymark.app.ui.components.RollingNumberText
import com.daymark.app.ui.components.bouncyClick
import com.daymark.app.ui.components.stagedReveal
import com.daymark.app.ui.theme.HabitIcons
import com.daymark.app.ui.theme.LocalDayMarkColors
import com.daymark.app.ui.theme.studioCardSurface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class RadarAxis(
    val label: String,
    val score: Float, // 0f..1f
    val color: Color
)

@Composable
fun MasteryVaultScreen(
    uiState: DayMarkUiState,
    onOpenHabitDetail: (Long) -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    BackHandler { onBack() }

    val habits = uiState.habits
    val bestGlobalStreak = remember(habits) { habits.maxOfOrNull { it.stats.bestStreak } ?: 0 }
    val totalCheckIns = remember(habits) { habits.sumOf { it.stats.totalCompleted } }
    val unlockedTiers = remember(bestGlobalStreak) {
        MasteryTier.entries.filter { bestGlobalStreak >= it.minStreakDays }
    }
    val nextTier = remember(bestGlobalStreak) { MasteryTier.nextTier(bestGlobalStreak) }

    val identityHabits = remember(habits) {
        habits.filter { it.habit.identityStatement.isNotBlank() }
    }

    val radarAxes = remember(habits, uiState.categories, colors.accent) {
        val grouped = uiState.categories.mapNotNull { cat ->
            val catHabits = habits.filter { it.habit.categoryId == cat.id }
            if (catHabits.isEmpty()) null
            else RadarAxis(
                label = cat.name.take(10),
                score = (catHabits.map { it.stats.habitScorePercent }.average() / 100.0).toFloat().coerceIn(0.08f, 1f),
                color = Color(cat.colorHex)
            )
        }
        if (grouped.size >= 3) {
            grouped.take(6)
        } else {
            habits.sortedByDescending { it.stats.habitScorePercent }
                .take(6)
                .map { h ->
                    RadarAxis(
                        label = h.habit.title.take(10),
                        score = (h.stats.habitScorePercent / 100.0).toFloat().coerceIn(0.08f, 1f),
                        color = Color(h.habit.colorHex)
                    )
                }
        }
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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Mastery & Identity Vault",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${unlockedTiers.size}/${MasteryTier.entries.size} seals unlocked · $totalCheckIns total check-ins",
                    fontSize = 12.sp,
                    color = colors.textSecondary
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Mastery Banner
            item(key = "mastery_hero") {
                val topTier = MasteryTier.forBestStreak(bestGlobalStreak)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .stagedReveal(0)
                        .studioCardSurface(
                            cornerRadius = 24.dp,
                            highlightColor = topTier?.let { Color(it.primaryHex) } ?: colors.accent,
                            isActiveGlow = topTier != null
                        )
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ExpressiveBadgePolygon(
                            primaryColor = topTier?.let { Color(it.primaryHex) } ?: colors.accent,
                            secondaryColor = topTier?.let { Color(it.secondaryHex) } ?: colors.accent.copy(alpha = 0.5f),
                            lobes = topTier?.sides ?: 8,
                            size = 74.dp,
                            unlocked = topTier != null
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = if (topTier != null) Color.White else colors.textMuted,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = (topTier?.label ?: "Unranked").uppercase() + " MASTERY",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp,
                                color = topTier?.let { Color(it.primaryHex) } ?: colors.accent
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                RollingNumberText(
                                    text = "$bestGlobalStreak",
                                    color = colors.textPrimary,
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "day peak streak",
                                    fontSize = 13.sp,
                                    color = colors.textSecondary,
                                    modifier = Modifier.padding(bottom = 5.dp)
                                )
                            }
                            if (nextTier != null) {
                                val remaining = (nextTier.minStreakDays - bestGlobalStreak).coerceAtLeast(1)
                                Text(
                                    text = "$remaining more day${if (remaining == 1) "" else "s"} to unlock ${nextTier.label} Seal (${nextTier.minStreakDays}d)",
                                    fontSize = 12.sp,
                                    color = colors.textSecondary
                                )
                            } else {
                                Text(
                                    text = "Peak Obsidian Mastery achieved!",
                                    fontSize = 12.sp,
                                    color = colors.accent,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // Sculpted Mastery Tier Seals
            item(key = "tier_seals") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "SCULPTED MASTERY SEALS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(MasteryTier.entries, key = { it.name }) { tier ->
                            val unlocked = bestGlobalStreak >= tier.minStreakDays
                            Column(
                                modifier = Modifier
                                    .width(104.dp)
                                    .studioCardSurface(
                                        cornerRadius = 18.dp,
                                        highlightColor = Color(tier.primaryHex),
                                        isActiveGlow = unlocked
                                    )
                                    .padding(vertical = 14.dp, horizontal = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                ExpressiveBadgePolygon(
                                    primaryColor = Color(tier.primaryHex),
                                    secondaryColor = Color(tier.secondaryHex),
                                    lobes = tier.sides,
                                    size = 56.dp,
                                    unlocked = unlocked
                                ) {
                                    Text(
                                        text = "${tier.minStreakDays}d",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (unlocked) Color.White else colors.textMuted
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = tier.label,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (unlocked) colors.textPrimary else colors.textMuted,
                                    maxLines = 1
                                )
                                Text(
                                    text = if (unlocked) "Unlocked" else "Locked",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (unlocked) Color(tier.primaryHex) else colors.textMuted
                                )
                            }
                        }
                    }
                }
            }

            // Life Balance Radar Chart (when >= 3 categories or habits)
            if (radarAxes.size >= 3) {
                item(key = "life_balance_radar") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .stagedReveal(1)
                            .studioCardSurface(cornerRadius = 22.dp)
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Life Balance Radar",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "Strength balance across your core habits",
                                    fontSize = 12.sp,
                                    color = colors.textSecondary
                                )
                            }
                            Icon(Icons.Rounded.AutoAwesome, null, tint = colors.accent, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.height(14.dp))
                        LifeBalanceRadarCanvas(
                            axes = radarAxes,
                            accentColor = colors.accent,
                            gridColor = colors.border,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            radarAxes.take(3).forEach { axis ->
                                RadarLegendPill(axis)
                            }
                        }
                        if (radarAxes.size > 3) {
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                radarAxes.drop(3).forEach { axis ->
                                    RadarLegendPill(axis)
                                }
                            }
                        }
                    }
                }
            }

            // Identity Wall ("Who I'm Becoming")
            item(key = "identity_header") {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.SelfImprovement, null, tint = colors.accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "IDENTITY STATEMENTS · WHO YOU'RE BECOMING",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.9.sp,
                        color = colors.textSecondary
                    )
                }
            }

            if (identityHabits.isEmpty()) {
                item(key = "identity_empty") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .studioCardSurface(cornerRadius = 18.dp)
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No identity statements yet",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Edit any habit and add an \"I am becoming...\" statement to anchor your daily votes.",
                            fontSize = 12.sp,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                items(identityHabits, key = { "id_${it.habit.id}" }) { item ->
                    val hc = Color(item.habit.colorHex)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .studioCardSurface(
                                cornerRadius = 18.dp,
                                highlightColor = hc,
                                isActiveGlow = item.stats.completedToday
                            )
                            .bouncyClick { onOpenHabitDetail(item.habit.id) }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(hc.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(HabitIcons.resolve(item.habit.iconKey), null, tint = hc, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "\"${item.habit.identityStatement}\"",
                                fontSize = 14.sp,
                                fontStyle = FontStyle.Italic,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "${item.habit.title} · ${item.stats.totalCompleted} votes cast",
                                fontSize = 11.5.sp,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }

            // Per-Habit Mastery Breakdown
            if (habits.isNotEmpty()) {
                item(key = "per_habit_header") {
                    Text(
                        text = "HABIT MASTERY RANKS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.9.sp,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
                items(habits.sortedByDescending { it.stats.bestStreak }, key = { "rank_${it.habit.id}" }) { item ->
                    HabitMasteryRow(item = item, onClick = { onOpenHabitDetail(item.habit.id) })
                }
            }
        }
    }
}

@Composable
private fun RadarLegendPill(axis: RadarAxis) {
    val colors = LocalDayMarkColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(colors.surfaceElevated)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(axis.color)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = "${axis.label} ${(axis.score * 100).toInt()}%",
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary,
            maxLines = 1
        )
    }
}

@Composable
private fun LifeBalanceRadarCanvas(
    axes: List<RadarAxis>,
    accentColor: Color,
    gridColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val count = axes.size.coerceAtLeast(3)
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = minOf(size.width, size.height) * 0.42f

        // Concentric guide webs
        for (ring in 1..4) {
            val r = radius * (ring / 4f)
            val web = Path()
            for (i in 0 until count) {
                val angle = -PI / 2.0 + (2.0 * PI * i / count)
                val x = cx + (r * cos(angle)).toFloat()
                val y = cy + (r * sin(angle)).toFloat()
                if (i == 0) web.moveTo(x, y) else web.lineTo(x, y)
            }
            web.close()
            drawPath(web, color = gridColor.copy(alpha = 0.65f), style = Stroke(width = 1.dp.toPx()))
        }

        // Spokes
        for (i in 0 until count) {
            val angle = -PI / 2.0 + (2.0 * PI * i / count)
            val x = cx + (radius * cos(angle)).toFloat()
            val y = cy + (radius * sin(angle)).toFloat()
            drawLine(gridColor.copy(alpha = 0.5f), Offset(cx, cy), Offset(x, y), strokeWidth = 1.dp.toPx())
        }

        // Data polygon
        val dataPath = Path()
        val points = mutableListOf<Offset>()
        for (i in 0 until count) {
            val angle = -PI / 2.0 + (2.0 * PI * i / count)
            val r = radius * axes[i].score.coerceIn(0.08f, 1f)
            val pt = Offset(cx + (r * cos(angle)).toFloat(), cy + (r * sin(angle)).toFloat())
            points += pt
            if (i == 0) dataPath.moveTo(pt.x, pt.y) else dataPath.lineTo(pt.x, pt.y)
        }
        dataPath.close()

        drawPath(
            path = dataPath,
            brush = Brush.radialGradient(
                colors = listOf(accentColor.copy(alpha = 0.36f), accentColor.copy(alpha = 0.12f)),
                center = Offset(cx, cy),
                radius = radius
            )
        )
        drawPath(
            path = dataPath,
            color = accentColor,
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
        )
        points.forEachIndexed { idx, pt ->
            drawCircle(color = axes[idx].color, radius = 4.5.dp.toPx(), center = pt)
            drawCircle(color = Color.White, radius = 1.8.dp.toPx(), center = pt)
        }
    }
}

@Composable
private fun HabitMasteryRow(
    item: HabitWithDetails,
    onClick: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    val hc = Color(item.habit.colorHex)
    val tier = MasteryTier.forBestStreak(item.stats.bestStreak)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .studioCardSurface(cornerRadius = 18.dp)
            .bouncyClick(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ExpressiveBadgePolygon(
            primaryColor = tier?.let { Color(it.primaryHex) } ?: hc,
            secondaryColor = tier?.let { Color(it.secondaryHex) } ?: hc.copy(alpha = 0.5f),
            lobes = tier?.sides ?: 6,
            size = 44.dp,
            unlocked = tier != null
        ) {
            Icon(
                HabitIcons.resolve(item.habit.iconKey),
                contentDescription = null,
                tint = if (tier != null) Color.White else colors.textMuted,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.habit.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${tier?.label ?: "New"} · Best ${item.stats.bestStreak}d · ${item.stats.totalCompleted} check-ins",
                fontSize = 12.sp,
                color = colors.textSecondary
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(hc.copy(alpha = 0.14f))
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Icon(Icons.Rounded.LocalFireDepartment, null, tint = hc, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(3.dp))
            Text(
                text = "${item.stats.currentStreak}d",
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = hc
            )
        }
    }
}
