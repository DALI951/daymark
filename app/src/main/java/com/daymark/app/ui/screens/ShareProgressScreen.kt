package com.daymark.app.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.daymark.app.ui.DayMarkUiState
import com.daymark.app.ui.HabitWithDetails
import com.daymark.app.ui.components.DayMarkLogoMark
import com.daymark.app.ui.theme.DayMarkPalette
import com.daymark.app.ui.theme.HabitIcons
import com.daymark.app.ui.theme.LocalDayMarkColors
import com.daymark.app.ui.theme.contrastContentColor
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class ShareAspect(val label: String) { FIT("Fit"), STORY("9:16"), SQUARE("1:1") }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareProgressScreen(
    uiState: DayMarkUiState,
    onBack: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    val context = LocalContext.current

    var selectedMonth by remember { mutableStateOf(YearMonth.from(uiState.today)) }
    var isMonthMode by remember { mutableStateOf(true) }
    var aspect by remember { mutableStateOf(ShareAspect.FIT) }
    var cardDark by remember { mutableStateOf(true) }
    var frameColorHex by remember { mutableLongStateOf(uiState.settings.accentColorHex) }
    var selectedHabitIds by remember(uiState.habits) {
        mutableStateOf(uiState.habits.map { it.habit.id }.toSet())
    }
    var showHabitPicker by remember { mutableStateOf(false) }

    BackHandler {
        if (showHabitPicker) showHabitPicker = false else onBack()
    }

    val chosenHabits = remember(uiState.habits, selectedHabitIds) {
        uiState.habits.filter { it.habit.id in selectedHabitIds }
    }
    val frameColor = Color(frameColorHex)
    val innerBg = if (cardDark) Color(0xFF111111) else Color(0xFFFFFFFF)
    val innerText = if (cardDark) Color.White else Color(0xFF111111)
    val innerMuted = if (cardDark) Color(0xFF7A7A7A) else Color(0xFF757575)

    val daysToShow: List<LocalDate> = remember(selectedMonth, isMonthMode, uiState.today) {
        if (isMonthMode) {
            (1..selectedMonth.lengthOfMonth()).map { selectedMonth.atDay(it) }
        } else {
            (6 downTo 0).map { uiState.today.minusDays(it.toLong()) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.textPrimary)
            }
            Text("Share Progress", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
        }

        // Live Share Card Preview (faithfully styled after reference Screenshot_20261201_213753)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            val aspectModifier = when (aspect) {
                ShareAspect.FIT -> Modifier.fillMaxWidth()
                ShareAspect.SQUARE -> Modifier
                    .fillMaxWidth(0.92f)
                    .aspectRatio(1f)
                ShareAspect.STORY -> Modifier
                    .fillMaxWidth(0.68f)
                    .aspectRatio(9f / 16f)
            }

            Box(
                modifier = aspectModifier
                    .background(frameColor)
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(innerBg)
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val monthName = selectedMonth.format(DateTimeFormatter.ofPattern("MMMM", Locale.ENGLISH))
                        val yearShort = "'${selectedMonth.year % 100}"
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = innerText, fontWeight = FontWeight.Bold)) {
                                    append("$monthName ")
                                }
                                withStyle(SpanStyle(color = frameColor, fontWeight = FontWeight.Bold)) {
                                    append(yearShort)
                                }
                            },
                            fontSize = 22.sp
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            DayMarkLogoMark(size = 18.dp, accentColor = frameColor)
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "DayMark",
                                color = innerText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Matrix Header & Rows
                    if (chosenHabits.isEmpty()) {
                        Text(
                            "Select habits to display on your card",
                            color = innerMuted,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(vertical = 18.dp)
                        )
                    } else {
                        // Day headers
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "HABITS",
                                color = innerMuted,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.width(86.dp)
                            )
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                daysToShow.forEach { d ->
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = d.dayOfWeek.name.first().toString(),
                                            color = innerMuted,
                                            fontSize = if (isMonthMode) 5.5.sp else 9.sp,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = d.dayOfMonth.toString(),
                                            color = innerMuted,
                                            fontSize = if (isMonthMode) 5.sp else 9.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        chosenHabits.take(8).forEach { h ->
                            val hc = Color(h.habit.colorHex)
                            val doneDays = remember(h.logs) { h.logs.filter { it.isCompleted }.map { it.epochDay }.toSet() }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.width(86.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        HabitIcons.resolve(h.habit.iconKey),
                                        contentDescription = null,
                                        tint = hc,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = h.habit.title,
                                        color = innerText,
                                        fontSize = 9.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Canvas(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(if (isMonthMode) 9.dp else 18.dp)
                                ) {
                                    val count = daysToShow.size.coerceAtLeast(1)
                                    val gap = 2.dp.toPx()
                                    val cellW = (size.width - gap * (count - 1)) / count
                                    val cellH = minOf(size.height, cellW)
                                    val topY = (size.height - cellH) / 2f
                                    val cr = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                                    daysToShow.forEachIndexed { idx, d ->
                                        val x = idx * (cellW + gap)
                                        if (d.toEpochDay() in doneDays) {
                                            drawRoundRect(
                                                color = hc,
                                                topLeft = Offset(x, topY),
                                                size = Size(cellW, cellH),
                                                cornerRadius = cr
                                            )
                                        } else {
                                            drawRoundRect(
                                                color = innerMuted.copy(alpha = 0.35f),
                                                topLeft = Offset(x, topY),
                                                size = Size(cellW, cellH),
                                                cornerRadius = cr,
                                                style = Stroke(width = 0.8.dp.toPx())
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Controls matching reference Screenshot_20261201_213753
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ControlPill(
                    onClick = { isMonthMode = !isMonthMode }
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isMonthMode) "Month" else "Week", color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                }

                ControlPill(onClick = {}) {
                    Icon(
                        Icons.Rounded.ChevronLeft,
                        contentDescription = "Previous Month",
                        tint = colors.textPrimary,
                        modifier = Modifier
                            .size(22.dp)
                            .clickable { selectedMonth = selectedMonth.minusMonths(1) }
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = selectedMonth.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)),
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = "Next Month",
                        tint = colors.textPrimary,
                        modifier = Modifier
                            .size(22.dp)
                            .clickable { selectedMonth = selectedMonth.plusMonths(1) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ControlPill(onClick = { showHabitPicker = true }) {
                    Icon(Icons.AutoMirrored.Rounded.FormatListBulleted, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Habits (${chosenHabits.size})", color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShareAspect.entries.forEach { opt ->
                        val active = aspect == opt
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) colors.accent else colors.surface)
                                .border(1.dp, if (active) colors.accent else colors.border, RoundedCornerShape(10.dp))
                                .clickable { aspect = opt }
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = opt.label,
                                color = if (active) colors.onAccent else colors.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            // Dark/Light card toggle + Frame color swatches
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                        .clickable { cardDark = !cardDark },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (cardDark) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                        contentDescription = "Toggle Card Theme",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DayMarkPalette.ShareFrameColors.forEach { hex ->
                        val c = Color(hex)
                        val sel = hex == frameColorHex
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(if (sel) 2.5.dp else 1.dp, if (sel) Color.White else colors.border, CircleShape)
                                .clickable { frameColorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (sel) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = contrastContentColor(c),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Full-width bright Share button
            Button(
                onClick = {
                    renderAndShareProgressCard(
                        context = context,
                        month = selectedMonth,
                        days = daysToShow,
                        habits = chosenHabits,
                        frameColorHex = frameColorHex,
                        cardDark = cardDark
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Share", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }

    if (showHabitPicker) {
        ModalBottomSheet(
            onDismissRequest = { showHabitPicker = false },
            containerColor = colors.surface
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                Text("Select Habits to Share", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                Spacer(Modifier.height(12.dp))
                uiState.habits.forEach { item ->
                    val checked = item.habit.id in selectedHabitIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val next = selectedHabitIds.toMutableSet()
                                if (checked) next.remove(item.habit.id) else next.add(item.habit.id)
                                selectedHabitIds = next
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                val next = selectedHabitIds.toMutableSet()
                                if (it) next.add(item.habit.id) else next.remove(item.habit.id)
                                selectedHabitIds = next
                            },
                            colors = CheckboxDefaults.colors(checkedColor = colors.accent, checkmarkColor = colors.onAccent)
                        )
                        Text(item.habit.title, color = colors.textPrimary)
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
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
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        content()
    }
}

private fun renderAndShareProgressCard(
    context: Context,
    month: YearMonth,
    days: List<LocalDate>,
    habits: List<HabitWithDetails>,
    frameColorHex: Long,
    cardDark: Boolean
) {
    val width = 1280
    val height = (460 + habits.size.coerceAtLeast(1) * 58).coerceIn(580, 1280)
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(bmp)

    // Frame background
    c.drawColor(frameColorHex.toInt())

    val pad = 42f
    val innerRect = RectF(pad, pad, width - pad, height - pad)
    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (cardDark) android.graphics.Color.parseColor("#111111") else android.graphics.Color.WHITE
    }
    c.drawRoundRect(innerRect, 36f, 36f, cardPaint)

    val textPrimary = if (cardDark) android.graphics.Color.WHITE else android.graphics.Color.parseColor("#111111")
    val textMuted = android.graphics.Color.parseColor("#888888")

    val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textPrimary
        textSize = 62f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val yearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = frameColorHex.toInt()
        textSize = 62f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textPrimary
        textSize = 34f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.RIGHT
    }

    val monthStr = month.format(DateTimeFormatter.ofPattern("MMMM", Locale.ENGLISH))
    val yearStr = " '${month.year % 100}"
    c.drawText(monthStr, pad + 44f, pad + 96f, headerPaint)
    val mw = headerPaint.measureText(monthStr)
    c.drawText(yearStr, pad + 44f + mw, pad + 96f, yearPaint)
    c.drawText("DayMark", width - pad - 44f, pad + 88f, brandPaint)

    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textPrimary
        textSize = 24f
    }
    val smallMutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textMuted
        textSize = 16f
        textAlign = Paint.Align.CENTER
    }

    val gridLeft = pad + 290f
    val gridRight = width - pad - 44f
    val count = days.size.coerceAtLeast(1)
    val gap = 6f
    val cellSize = ((gridRight - gridLeft - gap * (count - 1)) / count).coerceAtMost(28f)
    var y = pad + 170f

    days.forEachIndexed { i, d ->
        val cx = gridLeft + i * (cellSize + gap) + cellSize / 2f
        c.drawText(d.dayOfMonth.toString(), cx, y, smallMutedPaint)
    }
    y += 30f

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#383838")
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }

    habits.take(10).forEach { item ->
        val doneSet = item.logs.filter { it.isCompleted }.map { it.epochDay }.toSet()
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = item.habit.colorHex.toInt()
        }
        val title = if (item.habit.title.length > 18) item.habit.title.take(17) + "…" else item.habit.title
        c.drawText(title, pad + 44f, y + cellSize * 0.78f, labelPaint)
        days.forEachIndexed { i, d ->
            val x = gridLeft + i * (cellSize + gap)
            val rect = RectF(x, y, x + cellSize, y + cellSize)
            if (d.toEpochDay() in doneSet) {
                c.drawRoundRect(rect, 5f, 5f, fillPaint)
            } else {
                c.drawRoundRect(rect, 5f, 5f, borderPaint)
            }
        }
        y += cellSize + 24f
    }

    val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
    val outFile = File(dir, "daymark_progress_${month}.png")
    outFile.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }

    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, "My $monthStr habit progress on DayMark")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share Progress Card"))
}
