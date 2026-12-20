package com.daymark.app.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.daymark.app.ui.DayMarkUiState
import com.daymark.app.ui.components.DayMarkLogoMark
import com.daymark.app.ui.components.MaskedReveal
import com.daymark.app.ui.components.stagedReveal
import com.daymark.app.ui.theme.DayMarkPalette
import com.daymark.app.ui.theme.HabitIcons
import com.daymark.app.ui.theme.LocalDayMarkColors
import com.daymark.app.ui.theme.contrastContentColor
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class ShareAspect(val label: String, val outWidth: Int, val outHeight: Int) {
    POSTER("Poster", 1080, 1350),
    SQUARE("Square", 1080, 1080),
    STORY("Story", 1080, 1920)
}

private data class ProgressHabitRowSummary(
    val title: String,
    val iconKey: String,
    val colorHex: Long,
    val completedDays: Int,
    val totalDays: Int,
    val currentStreak: Int,
    val dayFlags: List<Boolean>
) {
    val percent: Int get() = if (totalDays <= 0) 0 else ((completedDays * 100f) / totalDays).toInt().coerceIn(0, 100)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareProgressScreen(
    uiState: DayMarkUiState,
    onBack: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    val context = LocalContext.current

    var isMonthMode by remember { mutableStateOf(true) }
    var selectedMonth by remember { mutableStateOf(YearMonth.from(uiState.today)) }
    var aspect by remember { mutableStateOf(ShareAspect.POSTER) }
    var accentColorHex by remember { mutableLongStateOf(uiState.settings.accentColorHex) }
    var cardDark by remember { mutableStateOf(true) }
    var selectedHabitIds by remember(uiState.habits) {
        mutableStateOf(uiState.habits.take(6).map { it.habit.id }.toSet())
    }
    var showHabitPicker by remember { mutableStateOf(false) }

    val chosenHabits = remember(uiState.habits, selectedHabitIds) {
        uiState.habits.filter { it.habit.id in selectedHabitIds }
    }

    val accentColor = Color(accentColorHex)
    val onAccentColor = contrastContentColor(accentColor)

    val daysToShow = remember(isMonthMode, selectedMonth, uiState.today) {
        if (isMonthMode) {
            val endDay = if (selectedMonth == YearMonth.from(uiState.today)) {
                uiState.today.dayOfMonth
            } else {
                selectedMonth.lengthOfMonth()
            }
            (1..endDay.coerceAtLeast(1)).map { selectedMonth.atDay(it) }
        } else {
            (6 downTo 0).map { uiState.today.minusDays(it.toLong()) }
        }
    }

    val periodLabel = remember(isMonthMode, selectedMonth, daysToShow) {
        if (isMonthMode) {
            selectedMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))
        } else {
            val fmt = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
            "${daysToShow.first().format(fmt)} – ${daysToShow.last().format(fmt)}"
        }
    }

    val habitSummaries = remember(chosenHabits, daysToShow) {
        chosenHabits.take(6).map { item ->
            val doneSet = item.logs.filter { it.isCompleted }.map { it.epochDay }.toSet()
            val flags = daysToShow.map { it.toEpochDay() in doneSet }
            ProgressHabitRowSummary(
                title = item.habit.title,
                iconKey = item.habit.iconKey,
                colorHex = item.habit.colorHex,
                completedDays = flags.count { it },
                totalDays = daysToShow.size.coerceAtLeast(1),
                currentStreak = item.stats.currentStreak,
                dayFlags = flags
            )
        }
    }

    val totalCheckins = habitSummaries.sumOf { it.completedDays }
    val totalPossible = (habitSummaries.size * daysToShow.size).coerceAtLeast(1)
    val overallPercent = if (habitSummaries.isEmpty()) 0 else ((totalCheckins * 100f) / totalPossible).toInt().coerceIn(0, 100)
    val bestStreak = habitSummaries.maxOfOrNull { it.currentStreak } ?: 0

    val cardBgGradient = remember(cardDark, accentColor) {
        if (cardDark) {
            Brush.verticalGradient(
                listOf(
                    accentColor.copy(alpha = 0.24f),
                    Color(0xFF10121A),
                    Color(0xFF07080C)
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    accentColor.copy(alpha = 0.22f),
                    Color(0xFFFAFBFD),
                    Color(0xFFF0F3F8)
                )
            )
        }
    }
    val cardTextPrimary = if (cardDark) Color.White else Color(0xFF10131C)
    val cardTextSecondary = if (cardDark) Color(0xFFA7B0C6) else Color(0xFF566074)
    val cardTileBg = if (cardDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.045f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Top Bar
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
                text = "Share Progress",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        // Clean Segmented Period Selector (matches WrappedReviewScreen)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                .padding(4.dp)
        ) {
            listOf(false to "Last 7 Days", true to "Monthly").forEach { (monthly, label) ->
                val sel = isMonthMode == monthly
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) colors.accent else Color.Transparent)
                        .clickable { isMonthMode = monthly }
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
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (isMonthMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { selectedMonth = selectedMonth.minusMonths(1) }) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month", tint = colors.textPrimary)
                    }
                    Text(
                        text = periodLabel,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = colors.textPrimary
                    )
                    val canNext = selectedMonth.isBefore(YearMonth.from(uiState.today))
                    IconButton(
                        onClick = { if (canNext) selectedMonth = selectedMonth.plusMonths(1) },
                        enabled = canNext
                    ) {
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = "Next month",
                            tint = if (canNext) colors.textPrimary else colors.textMuted
                        )
                    }
                }
            }

            // Cinema-grade Progress Poster Card (matching WrappedReviewScreen)
            MaskedReveal(visible = true) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(cardBgGradient)
                        .border(1.5.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(26.dp))
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Header badge + period
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(accentColor)
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "DAYMARK PROGRESS",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = onAccentColor,
                                letterSpacing = 1.sp
                            )
                        }
                        Text(
                            text = periodLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = cardTextSecondary
                        )
                    }

                    // Hero Score
                    Column(modifier = Modifier.stagedReveal(0)) {
                        Text(
                            text = if (isMonthMode) "Monthly Consistency" else "Weekly Consistency",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = cardTextPrimary.copy(alpha = 0.85f)
                        )
                        Text(
                            text = "$overallPercent%",
                            fontSize = 52.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = accentColor
                        )
                    }

                    // 3 Clean Glass Stat Tiles
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth().stagedReveal(1)
                    ) {
                        ProgressStatTile("Check-Ins", "$totalCheckins", accentColor, cardTileBg, cardTextSecondary, Modifier.weight(1f))
                        ProgressStatTile("Best Streak", "${bestStreak}d", Color(0xFFF472B6), cardTileBg, cardTextSecondary, Modifier.weight(1f))
                        ProgressStatTile("Habits", "${habitSummaries.size}", Color(0xFF60A5FA), cardTileBg, cardTextSecondary, Modifier.weight(1f))
                    }

                    // Habit Breakdown (spacious, never cramped)
                    if (habitSummaries.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(cardTileBg)
                                .padding(18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Tap \"Habits\" below to pick which habits appear on your card.",
                                fontSize = 13.sp,
                                color = cardTextSecondary
                            )
                        }
                    } else {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.stagedReveal(2)
                        ) {
                            habitSummaries.forEach { row ->
                                val hColor = Color(row.colorHex)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(cardTileBg)
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(hColor.copy(alpha = 0.2f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                HabitIcons.resolve(row.iconKey),
                                                contentDescription = null,
                                                tint = hColor,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = row.title,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = cardTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        if (row.currentStreak > 0) {
                                            Icon(
                                                Icons.Rounded.LocalFireDepartment,
                                                contentDescription = null,
                                                tint = hColor,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "${row.currentStreak}d · ",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = hColor
                                            )
                                        }
                                        Text(
                                            text = "${row.completedDays}/${row.totalDays}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = cardTextPrimary
                                        )
                                    }

                                    if (!isMonthMode) {
                                        // 7 spacious day pills for Weekly view
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            daysToShow.forEachIndexed { idx, d ->
                                                val done = row.dayFlags.getOrElse(idx) { false }
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(26.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(if (done) hColor else cardTextSecondary.copy(alpha = 0.14f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = d.dayOfWeek.name.first().toString(),
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = if (done) contrastContentColor(hColor) else cardTextSecondary
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        // Clean progress bar for Monthly view (no cramped 31 micro-dots!)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(8.dp)
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(cardTextSecondary.copy(alpha = 0.18f))
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth(fraction = (row.percent / 100f).coerceIn(0f, 1f))
                                                        .height(8.dp)
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .background(hColor)
                                                )
                                            }
                                            Text(
                                                text = "${row.percent}%",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = hColor
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Clean Footer Watermark
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            DayMarkLogoMark(size = 16.dp, accentColor = accentColor)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "DayMark",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = cardTextPrimary
                            )
                        }
                        Text(
                            text = "modali.powerpme.com/daymark",
                            fontSize = 11.sp,
                            color = cardTextSecondary
                        )
                    }
                }
            }

            // Customization Controls Row (Habits picker + Aspect + Dark/Light)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ControlPill(onClick = { showHabitPicker = true }) {
                    Icon(Icons.Rounded.Checklist, null, tint = colors.accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Habits (${chosenHabits.size})", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                        .padding(3.dp)
                ) {
                    ShareAspect.entries.forEach { a ->
                        val sel = aspect == a
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (sel) colors.accent else Color.Transparent)
                                .clickable { aspect = a }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = a.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (sel) colors.onAccent else colors.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                        .clickable { cardDark = !cardDark },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (cardDark) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                        contentDescription = "Toggle Card Theme",
                        tint = colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Accent Color Swatches
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DayMarkPalette.TopRowSwatches.take(10).forEach { hex ->
                    val swatch = Color(hex)
                    val sel = accentColorHex == hex
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .border(if (sel) 2.5.dp else 0.dp, Color.White, CircleShape)
                            .clickable { accentColorHex = hex },
                        contentAlignment = Alignment.Center
                    ) {
                        if (sel) {
                            Icon(Icons.Rounded.Check, null, tint = contrastContentColor(swatch), modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // Full-width Share Button
            Button(
                onClick = {
                    renderAndShareProgressCard(
                        context = context,
                        periodLabel = periodLabel,
                        isMonthMode = isMonthMode,
                        overallPercent = overallPercent,
                        totalCheckins = totalCheckins,
                        bestStreak = bestStreak,
                        days = daysToShow,
                        habits = habitSummaries,
                        accentColorHex = accentColorHex,
                        cardDark = cardDark,
                        aspect = aspect
                    )
                },
                enabled = habitSummaries.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
            ) {
                Icon(Icons.Rounded.Share, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Share Progress Card (PNG)",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp
                )
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showHabitPicker) {
        ModalBottomSheet(
            onDismissRequest = { showHabitPicker = false },
            containerColor = colors.surface
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text("Select Habits (up to 6)", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                Spacer(Modifier.height(10.dp))
                uiState.habits.forEach { item ->
                    val checked = item.habit.id in selectedHabitIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val next = selectedHabitIds.toMutableSet()
                                if (checked) next.remove(item.habit.id) else if (next.size < 6) next.add(item.habit.id)
                                selectedHabitIds = next
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                val next = selectedHabitIds.toMutableSet()
                                if (it && next.size < 6) next.add(item.habit.id) else next.remove(item.habit.id)
                                selectedHabitIds = next
                            },
                            colors = CheckboxDefaults.colors(checkedColor = colors.accent, checkmarkColor = colors.onAccent)
                        )
                        Text(item.habit.title, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun ProgressStatTile(
    label: String,
    value: String,
    valueColor: Color,
    tileBg: Color,
    labelColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(tileBg)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = valueColor, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Text(label, fontSize = 10.sp, color = labelColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ControlPill(
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = LocalDayMarkColors.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        content()
    }
}

private fun renderAndShareProgressCard(
    context: Context,
    periodLabel: String,
    isMonthMode: Boolean,
    overallPercent: Int,
    totalCheckins: Int,
    bestStreak: Int,
    days: List<LocalDate>,
    habits: List<ProgressHabitRowSummary>,
    accentColorHex: Long,
    cardDark: Boolean,
    aspect: ShareAspect
) {
    val width = aspect.outWidth
    val height = aspect.outHeight
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(bmp)

    val accentInt = accentColorHex.toInt()
    val topGlow = android.graphics.Color.argb(
        if (cardDark) 64 else 56,
        android.graphics.Color.red(accentInt),
        android.graphics.Color.green(accentInt),
        android.graphics.Color.blue(accentInt)
    )
    val bgTop = if (cardDark) android.graphics.Color.parseColor("#11131C") else android.graphics.Color.parseColor("#FAFBFD")
    val bgBottom = if (cardDark) android.graphics.Color.parseColor("#07080C") else android.graphics.Color.parseColor("#EEF2F7")

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(0f, 0f, 0f, height.toFloat(), bgTop, bgBottom, Shader.TileMode.CLAMP)
    }
    c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(0f, 0f, 0f, height * 0.42f, topGlow, android.graphics.Color.TRANSPARENT, Shader.TileMode.CLAMP)
    }
    c.drawRect(0f, 0f, width.toFloat(), height * 0.42f, glowPaint)

    val pad = 72f
    val textPrimary = if (cardDark) android.graphics.Color.WHITE else android.graphics.Color.parseColor("#10131C")
    val textMuted = if (cardDark) android.graphics.Color.parseColor("#9AA3B8") else android.graphics.Color.parseColor("#566074")
    val tileFill = if (cardDark) android.graphics.Color.argb(22, 255, 255, 255) else android.graphics.Color.argb(14, 0, 0, 0)
    val trackFill = if (cardDark) android.graphics.Color.argb(38, 255, 255, 255) else android.graphics.Color.argb(28, 0, 0, 0)

    // Badge pill
    val badgeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentInt }
    val badgeText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (contrastContentColor(Color(accentColorHex)) == Color.Black) android.graphics.Color.BLACK else android.graphics.Color.WHITE
        textSize = 24f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val pillW = badgeText.measureText("DAYMARK PROGRESS") + 48f
    c.drawRoundRect(RectF(pad, pad, pad + pillW, pad + 54f), 999f, 999f, badgeBg)
    c.drawText("DAYMARK PROGRESS", pad + 24f, pad + 36f, badgeText)

    val periodPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textMuted
        textSize = 28f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.RIGHT
    }
    c.drawText(periodLabel, width - pad, pad + 38f, periodPaint)

    // Hero score
    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textPrimary
        textSize = 36f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val heroPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentInt
        textSize = 136f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    var y = pad + 132f
    c.drawText(if (isMonthMode) "Monthly Consistency" else "Weekly Consistency", pad, y, subPaint)
    y += 126f
    c.drawText("$overallPercent%", pad, y, heroPaint)

    // 3 Stat Tiles
    y += 42f
    val tileGap = 20f
    val tileW = (width - pad * 2 - tileGap * 2) / 3f
    val tileH = 112f
    val tilePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tileFill }
    val statValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 42f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    val statLblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textMuted
        textSize = 22f
        textAlign = Paint.Align.CENTER
    }
    val stats = listOf(
        Triple("$totalCheckins", "Check-Ins", accentInt),
        Triple("${bestStreak}d", "Best Streak", android.graphics.Color.parseColor("#F472B6")),
        Triple("${habits.size}", "Habits", android.graphics.Color.parseColor("#60A5FA"))
    )
    stats.forEachIndexed { idx, (v, l, col) ->
        val x = pad + idx * (tileW + tileGap)
        c.drawRoundRect(RectF(x, y, x + tileW, y + tileH), 24f, 24f, tilePaint)
        statValPaint.color = col
        c.drawText(v, x + tileW / 2f, y + 54f, statValPaint)
        c.drawText(l, x + tileW / 2f, y + 90f, statLblPaint)
    }

    // Habit rows
    y += tileH + 34f
    val maxRows = if (aspect == ShareAspect.SQUARE) 4 else 6
    val rowH = if (aspect == ShareAspect.SQUARE) 92f else 108f
    val rowGap = 16f
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textPrimary
        textSize = 30f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val countPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textPrimary
        textSize = 26f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.RIGHT
    }
    val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = trackFill }

    habits.take(maxRows).forEach { row ->
        if (y + rowH > height - 110f) return@forEach
        val rect = RectF(pad, y, width - pad, y + rowH)
        c.drawRoundRect(rect, 24f, 24f, tilePaint)

        val hInt = row.colorHex.toInt()
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = hInt }
        val cleanTitle = if (row.title.length > 26) row.title.take(25) + "…" else row.title
        c.drawText(cleanTitle, pad + 28f, y + 42f, titlePaint)
        val rightTxt = if (row.currentStreak > 0) "${row.currentStreak}d · ${row.completedDays}/${row.totalDays}" else "${row.completedDays}/${row.totalDays}"
        c.drawText(rightTxt, width - pad - 28f, y + 42f, countPaint)

        val barLeft = pad + 28f
        val barRight = width - pad - 28f
        if (!isMonthMode) {
            val pillGap = 12f
            val n = days.size.coerceAtLeast(1)
            val pw = (barRight - barLeft - pillGap * (n - 1)) / n
            val barTop = y + 58f
            val barH = 26f
            days.forEachIndexed { i, _ ->
                val px = barLeft + i * (pw + pillGap)
                val done = row.dayFlags.getOrElse(i) { false }
                c.drawRoundRect(RectF(px, barTop, px + pw, barTop + barH), 8f, 8f, if (done) fillPaint else trackPaint)
            }
        } else {
            val barTop = y + 66f
            val barH = 14f
            c.drawRoundRect(RectF(barLeft, barTop, barRight, barTop + barH), 999f, 999f, trackPaint)
            val fillW = (barRight - barLeft) * (row.percent / 100f).coerceIn(0f, 1f)
            if (fillW > 0f) {
                c.drawRoundRect(RectF(barLeft, barTop, barLeft + fillW, barTop + barH), 999f, 999f, fillPaint)
            }
        }
        y += rowH + rowGap
    }

    // Footer watermark
    val footerLeft = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textPrimary
        textSize = 28f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val footerRight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textMuted
        textSize = 24f
        textAlign = Paint.Align.RIGHT
    }
    c.drawText("DayMark", pad, height - 48f, footerLeft)
    c.drawText("modali.powerpme.com/daymark", width - pad, height - 48f, footerRight)

    val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
    val safeName = periodLabel.replace(Regex("[^A-Za-z0-9_-]"), "_")
    val outFile = File(dir, "daymark_progress_$safeName.png")
    outFile.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }

    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, "My $periodLabel progress on DayMark ($overallPercent%) — modali.powerpme.com/daymark")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share Progress Card"))
}
