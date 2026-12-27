package com.daymark.app.ui.screens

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.daymark.app.data.model.ChallengeDurationType
import com.daymark.app.data.model.ChallengeResetCadence
import com.daymark.app.data.model.ChallengeScoringMode
import com.daymark.app.data.model.ChallengeTrackingMode
import com.daymark.app.data.model.FrequencyType
import com.daymark.app.data.model.HabitEntity
import com.daymark.app.data.model.HabitType
import com.daymark.app.data.remote.ChallengeMetaDto
import com.daymark.app.data.remote.UpdateChallengeRequest
import com.daymark.app.ui.theme.DayMarkPalette
import com.daymark.app.ui.theme.HabitIcons
import com.daymark.app.ui.theme.LocalDayMarkColors
import com.daymark.app.ui.theme.contrastContentColor
import com.daymark.app.usage.SocialUsageTracker
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val EDIT_TRACKABLE_APPS = listOf(
    "Instagram" to listOf("com.instagram.android", "com.instagram.lite"),
    "TikTok" to listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "com.zhiliaoapp.musically.go"),
    "YouTube" to listOf("com.google.android.youtube"),
    "Snapchat" to listOf("com.snapchat.android"),
    "X" to listOf("com.twitter.android"),
    "Facebook" to listOf("com.facebook.katana")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditChallengeSheet(
    challenge: ChallengeMetaDto,
    isLoading: Boolean,
    onSave: (UpdateChallengeRequest) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var hasUsagePermission by remember { mutableStateOf(SocialUsageTracker.hasUsageAccessPermission(context)) }
    var showUsagePermissionDialog by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasUsagePermission = SocialUsageTracker.hasUsageAccessPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var description by remember(challenge.id) { mutableStateOf(challenge.description) }
    var colorHex by remember(challenge.id) { mutableLongStateOf(challenge.colorHex) }
    var iconKey by remember(challenge.id) { mutableStateOf(challenge.iconKey) }
    var habitType by remember(challenge.id) {
        mutableStateOf(if (challenge.habitType.equals("QUIT", ignoreCase = true)) HabitType.QUIT else HabitType.BUILD)
    }
    var trackingMode by remember(challenge.id) {
        mutableStateOf(
            ChallengeTrackingMode.entries.firstOrNull { it.name.equals(challenge.trackingType, ignoreCase = true) }
                ?: ChallengeTrackingMode.TICK
        )
    }
    var scoringMode by remember(challenge.id) {
        mutableStateOf(
            ChallengeScoringMode.entries.firstOrNull { it.name.equals(challenge.scoringMode, ignoreCase = true) }
                ?: ChallengeScoringMode.SPEED
        )
    }
    var targetCountStr by remember(challenge.id) { mutableStateOf(challenge.targetCount.coerceAtLeast(1).toString()) }
    var maxAllowedStr by remember(challenge.id) {
        mutableStateOf((challenge.maxAllowedValue ?: 60).toString())
    }
    var countUnit by remember(challenge.id) { mutableStateOf(challenge.countUnit) }
    var timerMinsStr by remember(challenge.id) { mutableStateOf(challenge.timerTargetMinutes.coerceAtLeast(1).toString()) }
    val checklistItems = remember(challenge.id) {
        val parsed = runCatching { Json.decodeFromString<List<String>>(challenge.checklistItemsJson) }.getOrDefault(emptyList())
        mutableStateListOf<String>().apply { addAll(parsed.ifEmpty { listOf("Step 1", "Step 2") }) }
    }
    var newChecklistItem by remember { mutableStateOf("") }
    var selectedAppLabels by remember(challenge.id) {
        val matched = EDIT_TRACKABLE_APPS.filter { (_, pkgs) ->
            pkgs.any { it in challenge.trackedPackages }
        }.map { it.first }.toSet()
        mutableStateOf(matched.ifEmpty { setOf("Instagram", "TikTok") })
    }
    var frequencyType by remember(challenge.id) {
        mutableStateOf(
            if (challenge.frequencyType == FrequencyType.SPECIFIC_DAYS_OF_WEEK.name) FrequencyType.SPECIFIC_DAYS_OF_WEEK
            else FrequencyType.EVERYDAY
        )
    }
    var selectedWeekDays by remember(challenge.id) {
        val parsed = challenge.frequencyDaysCsv.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
        mutableStateOf(parsed.ifEmpty { setOf(1, 2, 3, 4, 5) })
    }
    var durationType by remember(challenge.id) {
        mutableStateOf(
            if (challenge.durationType == ChallengeDurationType.FIXED.name) ChallengeDurationType.FIXED
            else ChallengeDurationType.ONGOING
        )
    }
    var resetCadence by remember(challenge.id) {
        mutableStateOf(
            if (challenge.resetCadence.equals("WEEKLY", ignoreCase = true)) ChallengeResetCadence.WEEKLY
            else ChallengeResetCadence.NONE
        )
    }
    var openMinute by remember(challenge.id) { mutableStateOf(challenge.checkinOpenMinute) }
    var closeMinute by remember(challenge.id) { mutableStateOf(challenge.checkinCloseMinute) }
    var endEpochDay by remember(challenge.id) {
        mutableStateOf((challenge.endEpochDay ?: (challenge.serverTodayEpochDay + 6L)).coerceAtLeast(challenge.serverTodayEpochDay))
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val trackingModeChanged = !trackingMode.name.equals(challenge.trackingType, ignoreCase = true)

    // Proactively prompt for Usage Access permission whenever Phone Usage mode is selected without permission
    LaunchedEffect(trackingMode, hasUsagePermission) {
        if (trackingMode == ChallengeTrackingMode.APP_USAGE && !hasUsagePermission) {
            showUsagePermissionDialog = true
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.accent,
        unfocusedBorderColor = colors.border,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        disabledTextColor = colors.textSecondary,
        disabledBorderColor = colors.border,
        focusedContainerColor = colors.surfaceElevated,
        unfocusedContainerColor = colors.surfaceElevated,
        disabledContainerColor = colors.surfaceElevated.copy(alpha = 0.6f)
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Edit Challenge",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary
            )
            Text(
                text = "You can edit all rules, apps, limits, scoring & schedule below. Only the challenge name stays locked.",
                fontSize = 12.sp,
                color = colors.textSecondary
            )

            // Locked Name Field
            OutlinedTextField(
                value = challenge.title,
                onValueChange = {},
                enabled = false,
                readOnly = true,
                label = { Text("Challenge Name (Locked)") },
                trailingIcon = { Icon(Icons.Rounded.Lock, contentDescription = "Locked", tint = colors.textMuted, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it.take(500) },
                label = { Text("Description (optional)") },
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Habit Type
            Text("Habit Type", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colors.textPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                HabitType.entries.forEach { t ->
                    val sel = habitType == t
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (sel) colors.accent.copy(alpha = 0.18f) else colors.surfaceElevated)
                            .border(1.5.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(12.dp))
                            .clickable {
                                habitType = t
                                if (t == HabitType.QUIT && scoringMode == ChallengeScoringMode.MOST_WINS) {
                                    scoringMode = ChallengeScoringMode.LEAST_WINS
                                }
                            }
                            .padding(11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(t.label, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = if (sel) colors.accent else colors.textSecondary, maxLines = 1)
                    }
                }
            }

            // Scoring Mode
            Text("How Points Are Awarded", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colors.textPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ChallengeScoringMode.entries.forEach { sm ->
                    val sel = scoringMode == sm
                    val enabled = trackingMode != ChallengeTrackingMode.APP_USAGE || sm == ChallengeScoringMode.LEAST_WINS
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (sel) colors.accent else colors.surfaceElevated)
                            .border(1.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(12.dp))
                            .clickable(enabled = enabled) {
                                scoringMode = sm
                                if (sm == ChallengeScoringMode.MOST_WINS) {
                                    if (habitType == HabitType.QUIT) {
                                        habitType = HabitType.BUILD
                                    }
                                    if (trackingMode == ChallengeTrackingMode.TICK) {
                                        trackingMode = ChallengeTrackingMode.COUNT
                                    }
                                }
                            }
                            .padding(horizontal = 6.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = sm.label,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = when {
                                sel -> colors.onAccent
                                enabled -> colors.textSecondary
                                else -> colors.textMuted
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Tracking Mode
            Text("Tracking Mode", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colors.textPrimary)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ChallengeTrackingMode.entries.chunked(2).forEach { rowItems ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        rowItems.forEach { tm ->
                            val sel = trackingMode == tm
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (sel) colors.accent else colors.surfaceElevated)
                                    .border(1.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(12.dp))
                                    .clickable {
                                        trackingMode = tm
                                        if (tm == ChallengeTrackingMode.APP_USAGE) {
                                            habitType = HabitType.QUIT
                                            scoringMode = ChallengeScoringMode.LEAST_WINS
                                            countUnit = "min"
                                            hasUsagePermission = SocialUsageTracker.hasUsageAccessPermission(context)
                                            if (!hasUsagePermission) {
                                                showUsagePermissionDialog = true
                                            }
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (tm == ChallengeTrackingMode.APP_USAGE) "📱 ${tm.label}" else tm.label,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (sel) colors.onAccent else colors.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                        if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            if (trackingModeChanged) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.accent.copy(alpha = 0.14f))
                        .border(1.dp, colors.accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Changing tracking mode will reset today's check-ins for all members.",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.accent
                    )
                }
            }

            // Mode-specific config
            when (trackingMode) {
                ChallengeTrackingMode.APP_USAGE -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surfaceElevated)
                            .border(1.dp, Color(0xFFFF4081).copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.VerifiedUser, null, tint = Color(0xFFFF4081), modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Tracked Apps (Combined Limit)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colors.textPrimary)
                        }
                        Text(
                            text = "All selected apps combined must stay strictly less than the limit below. No manual check-ins — winners are counted automatically at midnight.",
                            fontSize = 11.sp,
                            color = colors.textSecondary
                        )
                        if (!hasUsagePermission) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFFF4081).copy(alpha = 0.14f))
                                    .border(1.dp, Color(0xFFFF4081).copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.PhoneAndroid, null, tint = Color(0xFFFF4081), modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Phone Usage Access is required for automatic tracking.",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = { SocialUsageTracker.openUsageAccessSettings(context) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text("Grant", color = Color(0xFFFF4081), fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                                }
                            }
                        } else {
                            Text(
                                text = "✓ Phone Usage Access granted",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF81C784)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EDIT_TRACKABLE_APPS.forEach { (label, _) ->
                                val sel = label in selectedAppLabels
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(if (sel) Color(0xFFFF4081).copy(alpha = 0.22f) else colors.surface)
                                        .border(1.dp, if (sel) Color(0xFFFF4081) else colors.border, RoundedCornerShape(9.dp))
                                        .clickable {
                                            selectedAppLabels = if (sel && selectedAppLabels.size > 1) selectedAppLabels - label else selectedAppLabels + label
                                        }
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Text(if (sel) "✓ $label" else label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (sel) Color(0xFFFF4081) else colors.textSecondary)
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf(30, 45, 60, 90, 120).forEach { preset ->
                                val sel = maxAllowedStr == preset.toString()
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (sel) Color(0xFFFF4081) else colors.surface)
                                        .clickable { maxAllowedStr = preset.toString() }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(SocialUsageTracker.formatDurationMinutes(preset), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else colors.textPrimary)
                                }
                            }
                        }
                        OutlinedTextField(
                            value = maxAllowedStr,
                            onValueChange = { maxAllowedStr = it.filter(Char::isDigit).take(4) },
                            label = { Text("Combined Limit (minutes, must stay strictly under)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                ChallengeTrackingMode.COUNT -> {
                    if (scoringMode == ChallengeScoringMode.MOST_WINS) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = countUnit,
                                onValueChange = { countUnit = it.take(24) },
                                label = { Text("Unit (optional, e.g. push-ups, pages)") },
                                singleLine = true,
                                colors = fieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "No target count needed — highest daily total wins.",
                                fontSize = 11.sp,
                                color = colors.textSecondary
                            )
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = if (scoringMode == ChallengeScoringMode.LEAST_WINS) maxAllowedStr else targetCountStr,
                                onValueChange = { v ->
                                    val clean = v.filter(Char::isDigit).take(5)
                                    if (scoringMode == ChallengeScoringMode.LEAST_WINS) maxAllowedStr = clean else targetCountStr = clean
                                },
                                label = { Text(if (scoringMode == ChallengeScoringMode.LEAST_WINS) "Max Cap" else "Target Count") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = fieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = countUnit,
                                onValueChange = { countUnit = it.take(24) },
                                label = { Text("Unit") },
                                colors = fieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                ChallengeTrackingMode.TIMER -> {
                    if (scoringMode == ChallengeScoringMode.MOST_WINS) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surfaceElevated)
                                .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "No target duration needed — highest daily minutes wins.",
                                fontSize = 12.sp,
                                color = colors.textSecondary
                            )
                        }
                    } else {
                        OutlinedTextField(
                            value = if (scoringMode == ChallengeScoringMode.LEAST_WINS) maxAllowedStr else timerMinsStr,
                            onValueChange = { v ->
                                val clean = v.filter(Char::isDigit).take(4)
                                if (scoringMode == ChallengeScoringMode.LEAST_WINS) maxAllowedStr = clean else timerMinsStr = clean
                            },
                            label = { Text(if (scoringMode == ChallengeScoringMode.LEAST_WINS) "Max Minutes / Day" else "Daily Target Minutes") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                ChallengeTrackingMode.CHECKLIST -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        checklistItems.forEachIndexed { idx, item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.surfaceElevated)
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${idx + 1}. $item", color = colors.textPrimary, modifier = Modifier.weight(1f), fontSize = 13.sp)
                                IconButton(onClick = { if (checklistItems.size > 1) checklistItems.removeAt(idx) }) {
                                    Icon(Icons.Rounded.Close, null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = newChecklistItem,
                                onValueChange = { newChecklistItem = it },
                                placeholder = { Text("Add checklist item") },
                                singleLine = true,
                                colors = fieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = {
                                val clean = newChecklistItem.trim()
                                if (clean.isNotEmpty()) {
                                    checklistItems.add(clean)
                                    newChecklistItem = ""
                                }
                            }) {
                                Icon(Icons.Rounded.Add, contentDescription = "Add item", tint = colors.accent)
                            }
                        }
                    }
                }

                ChallengeTrackingMode.TICK -> Unit
            }

            // Leaderboard Cycle
            Text("Leaderboard Cycle", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colors.textPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ChallengeResetCadence.entries.forEach { rc ->
                    val sel = resetCadence == rc
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (sel) colors.accent else colors.surfaceElevated)
                            .border(1.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(12.dp))
                            .clickable { resetCadence = rc }
                            .padding(horizontal = 10.dp, vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(rc.label, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = if (sel) colors.onAccent else colors.textSecondary, maxLines = 1)
                    }
                }
            }

            // Schedule
            Text("Schedule", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colors.textPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(FrequencyType.EVERYDAY to "Everyday", FrequencyType.SPECIFIC_DAYS_OF_WEEK to "Specific Days").forEach { (ft, lbl) ->
                    val sel = frequencyType == ft
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (sel) colors.accent else colors.surfaceElevated)
                            .border(1.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(12.dp))
                            .clickable { frequencyType = ft }
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(lbl, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = if (sel) colors.onAccent else colors.textSecondary)
                    }
                }
            }
            if (frequencyType == FrequencyType.SPECIFIC_DAYS_OF_WEEK) {
                val dayLabels = listOf(1 to "M", 2 to "T", 3 to "W", 4 to "T", 5 to "F", 6 to "S", 7 to "S")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    dayLabels.forEach { (iso, lbl) ->
                        val sel = iso in selectedWeekDays
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (sel) colors.accent.copy(alpha = 0.22f) else colors.surfaceElevated)
                                .border(1.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(9.dp))
                                .clickable {
                                    selectedWeekDays = if (sel && selectedWeekDays.size > 1) selectedWeekDays - iso else selectedWeekDays + iso
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(lbl, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = if (sel) colors.accent else colors.textSecondary)
                        }
                    }
                }
            }

            // Duration
            Text("Duration", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colors.textPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ChallengeDurationType.entries.forEach { d ->
                    val sel = durationType == d
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (sel) colors.accent else colors.surfaceElevated)
                            .border(1.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(12.dp))
                            .clickable { durationType = d }
                            .padding(11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(d.label, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = if (sel) colors.onAccent else colors.textSecondary)
                    }
                }
            }

            if (durationType == ChallengeDurationType.FIXED) {
                val curEnd = endEpochDay
                val minEnd = challenge.serverTodayEpochDay
                val remainingDays = (curEnd - minEnd + 1).coerceAtLeast(1)
                val formattedDate = remember(curEnd) {
                    LocalDate.ofEpochDay(curEnd).format(DateTimeFormatter.ofPattern("MMM d, yyyy"))
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("End Date", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colors.textPrimary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceElevated)
                            .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { if (curEnd > minEnd) endEpochDay = curEnd - 1 },
                            enabled = curEnd > minEnd
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Shorten by 1 day", tint = if (curEnd > minEnd) colors.textPrimary else colors.textMuted)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(formattedDate, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = colors.textPrimary)
                            Text("$remainingDays day${if (remainingDays == 1L) "" else "s"} left (incl. today)", fontSize = 11.sp, color = colors.textSecondary)
                        }
                        IconButton(onClick = { endEpochDay = curEnd + 1 }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Extend by 1 day", tint = colors.accent)
                        }
                    }
                }
            }

            if (trackingMode != ChallengeTrackingMode.APP_USAGE) {
                ChallengeWindowSection(
                    openMinute = openMinute,
                    closeMinute = closeMinute,
                    onWindowChange = { o, c ->
                        openMinute = o
                        closeMinute = c
                        validationError = null
                    }
                )
            }

            // Color & Icon pickers
            Text("Color & Icon", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colors.textPrimary)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                (listOf(0xFFFF4081L) + DayMarkPalette.TopRowSwatches.take(12)).distinct().forEach { hex ->
                    val c = Color(hex)
                    val sel = colorHex == hex
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(c)
                            .border(if (sel) 2.5.dp else 0.dp, Color.White, CircleShape)
                            .clickable { colorHex = hex },
                        contentAlignment = Alignment.Center
                    ) {
                        if (sel) Icon(Icons.Rounded.Check, null, tint = contrastContentColor(c), modifier = Modifier.size(16.dp))
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val quickIcons = listOf("phone", "trophy", "dumbbell", "run", "book", "water", "sun", "code", "meditate", "alarm", "star")
                quickIcons.forEach { key ->
                    val sel = iconKey == key
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (sel) Color(colorHex).copy(alpha = 0.24f) else colors.surfaceElevated)
                            .border(1.dp, if (sel) Color(colorHex) else colors.border, RoundedCornerShape(12.dp))
                            .clickable { iconKey = key },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(HabitIcons.resolve(key), null, tint = if (sel) Color(colorHex) else colors.textSecondary, modifier = Modifier.size(20.dp))
                    }
                }
            }

            if (!validationError.isNullOrBlank()) {
                Text(validationError!!, color = colors.danger, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }

            Button(
                onClick = {
                    if (trackingMode != ChallengeTrackingMode.APP_USAGE && openMinute != null && closeMinute != null && closeMinute!! <= openMinute!!) {
                        validationError = "Closing time must be after opening time."
                        return@Button
                    }
                    val pkgs = if (trackingMode == ChallengeTrackingMode.APP_USAGE) {
                        EDIT_TRACKABLE_APPS
                            .filter { (lbl, _) -> lbl in selectedAppLabels }
                            .flatMap { it.second }
                            .ifEmpty { SocialUsageTracker.DEFAULT_SOCIAL_PACKAGES }
                    } else emptyList()

                    val capVal = when {
                        trackingMode == ChallengeTrackingMode.APP_USAGE -> maxAllowedStr.toIntOrNull()?.coerceIn(1, 1440) ?: 60
                        scoringMode == ChallengeScoringMode.LEAST_WINS -> maxAllowedStr.toIntOrNull()?.coerceAtLeast(0)
                        else -> null
                    }

                    onSave(
                        UpdateChallengeRequest(
                            description = description.trim(),
                            iconKey = iconKey,
                            colorHex = colorHex,
                            habitType = habitType.name,
                            trackingType = trackingMode.name,
                            scoringMode = if (trackingMode == ChallengeTrackingMode.APP_USAGE) ChallengeScoringMode.LEAST_WINS.name else scoringMode.name,
                            targetCount = if (scoringMode == ChallengeScoringMode.MOST_WINS) 1 else (targetCountStr.toIntOrNull()?.coerceAtLeast(1) ?: 1),
                            maxAllowedValue = capVal,
                            includeMaxAllowedValue = true,
                            countUnit = countUnit.trim().ifBlank { if (trackingMode == ChallengeTrackingMode.APP_USAGE) "min" else "" },
                            timerTargetMinutes = if (scoringMode == ChallengeScoringMode.MOST_WINS) 1 else (timerMinsStr.toIntOrNull()?.coerceAtLeast(1) ?: 15),
                            checklistItemsJson = if (trackingMode == ChallengeTrackingMode.CHECKLIST) HabitEntity.encodeChecklist(checklistItems) else "[]",
                            trackedPackages = pkgs,
                            frequencyType = frequencyType.name,
                            frequencyDaysCsv = if (frequencyType == FrequencyType.SPECIFIC_DAYS_OF_WEEK) selectedWeekDays.sorted().joinToString(",") else "",
                            durationType = durationType.name,
                            resetCadence = resetCadence.name,
                            checkinOpenMinute = if (trackingMode == ChallengeTrackingMode.APP_USAGE) null else openMinute,
                            checkinCloseMinute = if (trackingMode == ChallengeTrackingMode.APP_USAGE) null else closeMinute,
                            endEpochDay = if (durationType == ChallengeDurationType.FIXED) endEpochDay else null
                        )
                    )
                },
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
            ) {
                Text(
                    text = if (isLoading) "Saving..." else "Save Changes",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp
                )
            }

            Spacer(Modifier.height(20.dp))
        }
    }

    if (showUsagePermissionDialog) {
        AlertDialog(
            onDismissRequest = { showUsagePermissionDialog = false },
            containerColor = colors.surface,
            title = {
                Text("Allow Phone Usage Access", fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)
            },
            text = {
                Text(
                    text = "Phone Usage challenges automatically read your real combined screen time directly from Android — manual check-ins are disabled.\n\nTap Grant Permission below, enable Usage Access for DayMark, and come right back!",
                    color = colors.textSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showUsagePermissionDialog = false
                        SocialUsageTracker.openUsageAccessSettings(context)
                    }
                ) {
                    Text("Grant Permission", color = colors.accent, fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showUsagePermissionDialog = false }) {
                    Text("Not Now", color = colors.textSecondary)
                }
            }
        )
    }
}
