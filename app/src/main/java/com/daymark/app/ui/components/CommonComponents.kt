package com.daymark.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.daymark.app.data.model.HabitEntity
import com.daymark.app.data.model.HabitLogEntity
import com.daymark.app.ui.theme.LocalDayMarkColors
import com.daymark.app.ui.theme.contrastContentColor
import java.time.LocalDate
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Original DayMark 2x2 geometric habit-grid emblem with completed checkmark tiles.
 */
@Composable
fun DayMarkLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    accentColor: Color = Color(0xFFFFD600)
) {
    Canvas(modifier = modifier.size(size)) {
        val s = this.size.minDimension
        val bgRadius = s * 0.22f
        drawRoundRect(
            color = accentColor,
            size = Size(s, s),
            cornerRadius = CornerRadius(bgRadius, bgRadius)
        )
        val dark = Color(0xFF111111)
        val tile = s * 0.27f
        val gap = s * 0.068f
        val start = (s - (2f * tile + gap)) / 2f
        val tr = CornerRadius(s * 0.055f, s * 0.055f)

        // Top-left completed
        drawRoundRect(dark, Offset(start, start), Size(tile, tile), tr)
        // Top-right faint
        drawRoundRect(dark.copy(alpha = 0.30f), Offset(start + tile + gap, start), Size(tile, tile), tr)
        // Bottom-left mid
        drawRoundRect(dark.copy(alpha = 0.58f), Offset(start, start + tile + gap), Size(tile, tile), tr)
        // Bottom-right completed
        drawRoundRect(dark, Offset(start + tile + gap, start + tile + gap), Size(tile, tile), tr)

        val stroke = Stroke(width = s * 0.044f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun drawTick(ox: Float, oy: Float) {
            val p = Path().apply {
                moveTo(ox + tile * 0.24f, oy + tile * 0.52f)
                lineTo(ox + tile * 0.43f, oy + tile * 0.71f)
                lineTo(ox + tile * 0.77f, oy + tile * 0.30f)
            }
            drawPath(p, accentColor, style = stroke)
        }
        drawTick(start, start)
        drawTick(start + tile + gap, start + tile + gap)
    }
}

/**
 * Compact GitHub-style streak heatmap rendered cleanly with Compose Canvas.
 */
@Composable
fun HabitHeatmapGrid(
    habit: HabitEntity,
    logs: List<HabitLogEntity>,
    today: LocalDate,
    weeks: Int = 16,
    modifier: Modifier = Modifier
) {
    val colors = LocalDayMarkColors.current
    val habitColor = Color(habit.colorHex)
    val logMap = remember(logs) { logs.associateBy { it.epochDay } }
    val totalDays = weeks * 7
    val startDate = remember(today, weeks) {
        val endOfWeekOffset = 7 - today.dayOfWeek.value
        today.plusDays(endOfWeekOffset.toLong()).minusDays((totalDays - 1).toLong())
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
    ) {
        val gap = 3.5.dp.toPx()
        val cellW = (size.width - gap * (weeks - 1)) / weeks
        val cellH = (size.height - gap * 6) / 7f
        val cellSize = minOf(cellW, cellH)
        val totalGridW = cellSize * weeks + gap * (weeks - 1)
        val offsetX = (size.width - totalGridW) / 2f
        val cr = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
        val emptyColor = if (colors.isDark) habitColor.copy(alpha = 0.13f) else habitColor.copy(alpha = 0.16f)
        val futureColor = if (colors.isDark) Color(0xFF1A1A1A) else Color(0xFFEAEAEA)

        for (col in 0 until weeks) {
            for (row in 0 until 7) {
                val dayIndex = col * 7 + row
                val date = startDate.plusDays(dayIndex.toLong())
                val x = offsetX + col * (cellSize + gap)
                val y = row * (cellSize + gap)
                val log = logMap[date.toEpochDay()]
                val cellColor = when {
                    date.isAfter(today) -> futureColor
                    log?.isCompleted == true -> habitColor
                    (log?.completedCount ?: 0) > 0 -> habitColor.copy(alpha = 0.50f)
                    else -> emptyColor
                }
                drawRoundRect(
                    color = cellColor,
                    topLeft = Offset(x, y),
                    size = Size(cellSize, cellSize),
                    cornerRadius = cr
                )
            }
        }
    }
}

@Composable
fun ConfettiBurstOverlay(trigger: Int) {
    if (trigger <= 0) return
    val progress = remember(trigger) { Animatable(0f) }
    val particles = remember(trigger) {
        val palette = listOf(
            Color(0xFFFFD600), Color(0xFFEF5350), Color(0xFF29B6F6),
            Color(0xFF4CAF50), Color(0xFFAB47BC), Color(0xFFFF9800)
        )
        List(36) {
            val angle = Random.nextFloat() * 360f
            val speed = 0.25f + Random.nextFloat() * 0.75f
            Triple(angle, speed, palette[it % palette.size])
        }
    }

    LaunchedEffect(trigger) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(durationMillis = 850, easing = LinearEasing))
    }

    val t = progress.value
    if (t <= 0f || t >= 1f) return

    Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height * 0.35f
        val maxDist = size.minDimension * 0.45f
        particles.forEach { (angleDeg, speed, color) ->
            val rad = Math.toRadians(angleDeg.toDouble())
            val dist = maxDist * speed * t
            val gravity = size.height * 0.22f * t * t
            val x = cx + (cos(rad) * dist).toFloat()
            val y = cy + (sin(rad) * dist).toFloat() + gravity
            drawCircle(
                color = color.copy(alpha = (1f - t).coerceIn(0f, 1f)),
                radius = 5.dp.toPx() * (1f - t * 0.35f),
                center = Offset(x, y)
            )
        }
    }
}

/**
 * Clean dark-themed "Update Ready" modal displaying ONLY the clean "New Features" bullet points
 * and one-tap "Install Now" / "Later" buttons (no raw GitHub changelog/URLs).
 */
@Composable
fun UpdateReadyDialog(
    version: String,
    features: List<String>,
    onInstallNow: () -> Unit,
    onLater: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    Dialog(
        onDismissRequest = onLater,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF141414),
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .border(1.dp, Color(0xFF282828), RoundedCornerShape(24.dp))
                    .padding(24.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "Update Ready",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = "DayMark v$version",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.accent
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                Text(
                    text = "New Features",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF9E9E9E)
                )
                Spacer(Modifier.height(10.dp))

                features.forEach { bullet ->
                    Row(
                        modifier = Modifier.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 7.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(colors.accent)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = bullet,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color(0xFFEDEDED)
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onLater,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Later", color = Color(0xFFBDBDBD))
                    }
                    Button(
                        onClick = onInstallNow,
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = contrastContentColor(colors.accent)
                        )
                    ) {
                        Text("Install Now", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AddNoteDialog(
    habitTitle: String,
    initialNote: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val colors = LocalDayMarkColors.current
    var text by remember(initialNote) { mutableStateOf(initialNote) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = {
            Text(
                text = "Note for $habitTitle",
                color = colors.textPrimary,
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text("How did it go today?", color = colors.textSecondary) },
                minLines = 3,
                maxLines = 5,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.border,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(text) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                )
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.textSecondary)
            }
        }
    )
}

@Composable
fun ChecklistCheckInDialog(
    habit: HabitEntity,
    log: HabitLogEntity?,
    onToggleItem: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    val items = remember(habit) { habit.checklistItems() }
    val completed = log?.completedChecklistIndices() ?: emptySet()
    val habitColor = Color(habit.colorHex)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = {
            Text(habit.title, color = colors.textPrimary, style = MaterialTheme.typography.titleMedium)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (items.isEmpty()) {
                    Text("No checklist items yet.", color = colors.textSecondary)
                } else {
                    items.forEachIndexed { idx, item ->
                        val checked = idx in completed
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surfaceElevated)
                                .clickable { onToggleItem(idx) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { onToggleItem(idx) },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = habitColor,
                                    checkmarkColor = contrastContentColor(habitColor)
                                )
                            )
                            Text(
                                text = item,
                                color = colors.textPrimary,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = colors.accent, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun AppLockScreenOverlay(
    biometricAvailable: Boolean,
    hasPin: Boolean,
    onRequestBiometric: () -> Unit,
    onVerifyPin: (String) -> Boolean
) {
    val colors = LocalDayMarkColors.current
    var enteredPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (biometricAvailable) {
            onRequestBiometric()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.Black
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(24.dp))
                DayMarkLogoMark(size = 64.dp, accentColor = colors.accent)
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "DayMark is Locked",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (hasPin) "Enter your 4-digit PIN or use Biometrics" else "Authenticate with Face Unlock or Fingerprint",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF9E9E9E),
                    textAlign = TextAlign.Center
                )
            }

            if (hasPin) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        repeat(4) { idx ->
                            val filled = idx < enteredPin.length
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(if (filled) colors.accent else Color(0xFF2B2B2B))
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = errorMsg.orEmpty(),
                        color = colors.danger,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.height(20.dp)
                    )
                    Spacer(Modifier.height(16.dp))

                    val rows = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                        listOf("BIO", "0", "DEL")
                    )
                    rows.forEach { row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(22.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            row.forEach { key ->
                                Box(
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (key == "BIO" || key == "DEL") Color.Transparent
                                            else Color(0xFF181818)
                                        )
                                        .clickable {
                                            when (key) {
                                                "BIO" -> if (biometricAvailable) onRequestBiometric()
                                                "DEL" -> {
                                                    if (enteredPin.isNotEmpty()) {
                                                        enteredPin = enteredPin.dropLast(1)
                                                        errorMsg = null
                                                    }
                                                }
                                                else -> {
                                                    if (enteredPin.length < 4) {
                                                        enteredPin += key
                                                        errorMsg = null
                                                        if (enteredPin.length == 4) {
                                                            if (!onVerifyPin(enteredPin)) {
                                                                errorMsg = "Incorrect PIN. Try again."
                                                                enteredPin = ""
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    when (key) {
                                        "BIO" -> if (biometricAvailable) {
                                            Icon(
                                                Icons.Rounded.Fingerprint,
                                                contentDescription = "Biometric Unlock",
                                                tint = colors.accent,
                                                modifier = Modifier.size(30.dp)
                                            )
                                        }
                                        "DEL" -> Icon(
                                            Icons.AutoMirrored.Rounded.Backspace,
                                            contentDescription = "Backspace",
                                            tint = Color.White,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        else -> Text(
                                            text = key,
                                            color = Color.White,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Button(
                    onClick = onRequestBiometric,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = contrastContentColor(colors.accent)
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Icon(Icons.Rounded.Fingerprint, contentDescription = null)
                    Spacer(Modifier.width(10.dp))
                    Text("Unlock with Face / Fingerprint", fontWeight = FontWeight.Bold)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = Color(0xFF666666),
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "100% Offline & Private",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF666666)
                )
            }
        }
    }
}
