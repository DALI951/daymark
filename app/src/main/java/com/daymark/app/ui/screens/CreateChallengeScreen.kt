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
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.daymark.app.data.remote.AiChallengeDesignResponse
import com.daymark.app.data.remote.CreateChallengeRequest
import com.daymark.app.data.remote.FriendItemDto
import com.daymark.app.data.remote.MonthlySpecialDto
import com.daymark.app.ui.theme.DayMarkPalette
import com.daymark.app.ui.theme.HabitIcons
import com.daymark.app.ui.theme.LocalDayMarkColors
import com.daymark.app.ui.theme.contrastContentColor
import com.daymark.app.usage.SocialUsageTracker
import java.time.ZoneId

private data class TrackableAppGroup(
    val label: String,
    val packages: List<String>
)

private val TRACKABLE_APP_GROUPS = listOf(
    TrackableAppGroup("Instagram", listOf("com.instagram.android", "com.instagram.lite")),
    TrackableAppGroup("TikTok", listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "com.zhiliaoapp.musically.go")),
    TrackableAppGroup("YouTube", listOf("com.google.android.youtube")),
    TrackableAppGroup("Snapchat", listOf("com.snapchat.android")),
    TrackableAppGroup("X", listOf("com.twitter.android")),
    TrackableAppGroup("Facebook", listOf("com.facebook.katana"))
)

@Composable
fun CreateChallengeScreen(
    friends: List<FriendItemDto>,
    initialSpecial: MonthlySpecialDto?,
    aiDesigning: Boolean,
    aiDesignResult: AiChallengeDesignResponse?,
    aiDesignError: String?,
    isLoading: Boolean,
    onDesignWithAi: (String) -> Unit,
    onClearAiResult: () -> Unit,
    onCreate: (CreateChallengeRequest) -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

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

    var aiPrompt by remember { mutableStateOf("") }
    var aiReasoningBanner by remember { mutableStateOf<String?>(null) }

    var title by remember { mutableStateOf(initialSpecial?.title ?: "") }
    var description by remember { mutableStateOf(initialSpecial?.description ?: "") }
    var colorHex by remember { mutableLongStateOf(initialSpecial?.colorHex ?: 0xFFFFD600L) }
    var iconKey by remember { mutableStateOf(initialSpecial?.iconKey ?: "trophy") }
    var habitType by remember {
        mutableStateOf(
            if (initialSpecial?.habitType == "QUIT") HabitType.QUIT else HabitType.BUILD
        )
    }
    var trackingMode by remember {
        mutableStateOf(
            ChallengeTrackingMode.entries.firstOrNull { it.name == initialSpecial?.trackingType }
                ?: ChallengeTrackingMode.TICK
        )
    }
    var scoringMode by remember {
        mutableStateOf(
            ChallengeScoringMode.entries.firstOrNull { it.name == initialSpecial?.scoringMode }
                ?: ChallengeScoringMode.SPEED
        )
    }
    var resetCadence by remember {
        mutableStateOf(
            if (initialSpecial?.resetCadence == "WEEKLY") ChallengeResetCadence.WEEKLY
            else ChallengeResetCadence.NONE
        )
    }
    var targetCountStr by remember { mutableStateOf("20") }
    var maxAllowedStr by remember {
        mutableStateOf(initialSpecial?.defaultMaxAllowedMinutes?.toString() ?: "60")
    }
    var countUnit by remember {
        mutableStateOf(if (initialSpecial?.trackingType == "APP_USAGE") "min" else "")
    }
    var timerMinsStr by remember { mutableStateOf("15") }
    val checklistItems = remember { mutableStateListOf("Step 1", "Step 2") }
    var newChecklistItem by remember { mutableStateOf("") }

    var selectedAppLabels by remember {
        mutableStateOf(
            if (initialSpecial != null) initialSpecial.trackedAppNames.toSet().ifEmpty { setOf("Instagram", "TikTok") }
            else setOf("Instagram", "TikTok")
        )
    }
    var specialKey by remember { mutableStateOf(initialSpecial?.specialKey) }
    var specialMonth by remember { mutableStateOf(initialSpecial?.specialMonth) }

    var durationType by remember {
        mutableStateOf(
            if (initialSpecial?.durationType == "FIXED") ChallengeDurationType.FIXED
            else ChallengeDurationType.ONGOING
        )
    }
    var durationDaysStr by remember {
        mutableStateOf((initialSpecial?.defaultDurationDays ?: 7).toString())
    }
    var checkinOpenMinute by remember { mutableStateOf<Int?>(null) }
    var checkinCloseMinute by remember { mutableStateOf<Int?>(null) }
    var frequencyType by remember { mutableStateOf(FrequencyType.EVERYDAY) }
    var selectedWeekDays by remember { mutableStateOf(setOf(1, 2, 3, 4, 5)) }
    val selectedFriendIds = remember { mutableStateListOf<Long>() }
    var validationError by remember { mutableStateOf<String?>(null) }

    // Proactively ask for Phone Usage Permission whenever Phone Usage mode is chosen without permission!
    LaunchedEffect(trackingMode, hasUsagePermission) {
        if (trackingMode == ChallengeTrackingMode.APP_USAGE && !hasUsagePermission) {
            showUsagePermissionDialog = true
        }
    }

    // Apply AI-adapted blueprint automatically whenever AI returns a design
    LaunchedEffect(aiDesignResult) {
        val res = aiDesignResult ?: return@LaunchedEffect
        val bp = res.blueprint
        title = bp.title
        description = bp.description
        colorHex = bp.colorHex
        iconKey = bp.iconKey
        habitType = if (bp.habitType.equals("QUIT", ignoreCase = true)) HabitType.QUIT else HabitType.BUILD
        trackingMode = ChallengeTrackingMode.entries.firstOrNull { it.name.equals(bp.trackingType, ignoreCase = true) }
            ?: ChallengeTrackingMode.TICK
        scoringMode = ChallengeScoringMode.entries.firstOrNull { it.name.equals(bp.scoringMode, ignoreCase = true) }
            ?: ChallengeScoringMode.SPEED
        resetCadence = if (bp.resetCadence.equals("WEEKLY", ignoreCase = true)) ChallengeResetCadence.WEEKLY
        else ChallengeResetCadence.NONE
        targetCountStr = bp.targetCount.coerceAtLeast(1).toString()
        if (bp.maxAllowedValue != null) {
            maxAllowedStr = bp.maxAllowedValue.toString()
        }
        countUnit = bp.countUnit
        timerMinsStr = bp.timerTargetMinutes.coerceAtLeast(1).toString()
        if (bp.checklistItems.isNotEmpty()) {
            checklistItems.clear()
            checklistItems.addAll(bp.checklistItems)
        }
        if (bp.trackedPackages.isNotEmpty()) {
            val matchedLabels = TRACKABLE_APP_GROUPS.filter { grp ->
                grp.packages.any { it in bp.trackedPackages }
            }.map { it.label }.toSet()
            if (matchedLabels.isNotEmpty()) {
                selectedAppLabels = matchedLabels
            }
        }
        durationType = if (bp.durationType.equals("FIXED", ignoreCase = true)) ChallengeDurationType.FIXED
        else ChallengeDurationType.ONGOING
        if (bp.durationDays != null) {
            durationDaysStr = bp.durationDays.toString()
        }
        checkinOpenMinute = bp.checkinOpenMinute
        checkinCloseMinute = bp.checkinCloseMinute
        specialKey = null
        specialMonth = null
        aiReasoningBanner = res.reasoning.ifBlank { "Adapted challenge rules to match your habit!" }
        onClearAiResult()
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.accent,
        unfocusedBorderColor = colors.border,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        focusedContainerColor = colors.surface,
        unfocusedContainerColor = colors.surface
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .imePadding()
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
                text = if (specialKey != null) "Monthly Special Challenge" else "New Challenge",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // AI-Adaptive Any-Habit Designer Box
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.accent.copy(alpha = 0.08f))
                    .border(1.2.dp, colors.accent.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Adapt to ANY Habit with AI",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = colors.accent
                    )
                }
                Text(
                    text = "Describe any habit — even one not built into DayMark. AI configures tracking, limits & who wins!",
                    fontSize = 12.sp,
                    color = colors.textSecondary
                )
                OutlinedTextField(
                    value = aiPrompt,
                    onValueChange = { aiPrompt = it },
                    placeholder = { Text("e.g. Under 45 min on Instagram & TikTok, least wins", fontSize = 12.sp) },
                    minLines = 1,
                    maxLines = 3,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { onDesignWithAi(aiPrompt) },
                    enabled = !aiDesigning && aiPrompt.trim().length >= 3,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp)
                ) {
                    if (aiDesigning) {
                        CircularProgressIndicator(
                            color = colors.onAccent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Adapting rules...", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Auto-Configure Challenge", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                    }
                }
                if (!aiDesignError.isNullOrBlank()) {
                    Text(aiDesignError, color = colors.danger, fontSize = 12.sp)
                }
                if (!aiReasoningBanner.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF1B2E1E))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "✓ $aiReasoningBanner",
                            fontSize = 12.sp,
                            color = Color(0xFF81C784),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it; validationError = null },
                label = { Text("Challenge Title") },
                placeholder = { Text("e.g., Social Media Detox, Most Push-Ups") },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description (optional)") },
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Habit Type: BUILD / QUIT
            Text("Habit Type", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colors.textPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                HabitType.entries.forEach { t ->
                    val sel = habitType == t
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (sel) colors.accent.copy(alpha = 0.18f) else colors.surface)
                            .border(1.5.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(12.dp))
                            .clickable {
                                habitType = t
                                if (t == HabitType.QUIT && scoringMode == ChallengeScoringMode.MOST_WINS) {
                                    scoringMode = ChallengeScoringMode.LEAST_WINS
                                }
                            }
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = t.label,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (sel) colors.accent else colors.textSecondary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Scoring Mode: Speed / Most Wins / Least Wins
            Text("How Points Are Awarded", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colors.textPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ChallengeScoringMode.entries.forEach { sm ->
                    val sel = scoringMode == sm
                    val enabled = trackingMode != ChallengeTrackingMode.APP_USAGE || sm == ChallengeScoringMode.LEAST_WINS
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (sel) colors.accent else colors.surface)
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
                            .padding(horizontal = 8.dp, vertical = 11.dp),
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
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Text(
                text = scoringMode.helperText,
                fontSize = 11.sp,
                color = colors.textSecondary
            )

            // Tracking Mode (Tick / Count / Timer / Checklist / Phone Usage)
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
                                    .background(if (sel) colors.accent else colors.surface)
                                    .border(1.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(12.dp))
                                    .clickable {
                                        trackingMode = tm
                                        if (tm == ChallengeTrackingMode.APP_USAGE) {
                                            habitType = HabitType.QUIT
                                            scoringMode = ChallengeScoringMode.LEAST_WINS
                                            iconKey = "phone"
                                            countUnit = "min"
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (tm == ChallengeTrackingMode.APP_USAGE) "📱 ${tm.label}" else tm.label,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (sel) colors.onAccent else colors.textSecondary,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (rowItems.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            // Mode-specific config
            when (trackingMode) {
                ChallengeTrackingMode.APP_USAGE -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surface)
                            .border(1.dp, Color(0xFFFF4081).copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.VerifiedUser, null, tint = Color(0xFFFF4081), modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Real Android Screen-Time Verification",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = colors.textPrimary
                            )
                        }
                        Text(
                            text = "All selected apps COMBINED must stay strictly LESS THAN the limit below. No manual check-in — DayMark reads your phone data automatically and counts winners at midnight (00:00)!",
                            fontSize = 12.sp,
                            color = colors.textSecondary
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (hasUsagePermission) Color(0xFF1B2E1E) else colors.danger.copy(alpha = 0.16f))
                                .clickable {
                                    if (!hasUsagePermission) showUsagePermissionDialog = true
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    Icons.Rounded.PhoneAndroid,
                                    null,
                                    tint = if (hasUsagePermission) Color(0xFF81C784) else colors.danger,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (hasUsagePermission) "Phone Usage Access Granted ✓" else "Permission needed to read phone data",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (hasUsagePermission) Color(0xFF81C784) else colors.danger
                                )
                            }
                            if (!hasUsagePermission) {
                                Text("Allow →", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent)
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TRACKABLE_APP_GROUPS.forEach { grp ->
                                val sel = grp.label in selectedAppLabels
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (sel) Color(0xFFFF4081).copy(alpha = 0.22f) else colors.surfaceElevated)
                                        .border(1.dp, if (sel) Color(0xFFFF4081) else colors.border, RoundedCornerShape(10.dp))
                                        .clickable {
                                            selectedAppLabels = if (sel && selectedAppLabels.size > 1) {
                                                selectedAppLabels - grp.label
                                            } else {
                                                selectedAppLabels + grp.label
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = if (sel) "✓ ${grp.label}" else grp.label,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (sel) Color(0xFFFF4081) else colors.textSecondary
                                    )
                                }
                            }
                        }
                        Text("Combined Daily Limit (all selected apps must stay strictly under)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf(30, 45, 60, 90, 120).forEach { preset ->
                                val sel = maxAllowedStr == preset.toString()
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(if (sel) Color(0xFFFF4081) else colors.surfaceElevated)
                                        .clickable { maxAllowedStr = preset.toString() }
                                        .padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = SocialUsageTracker.formatDurationMinutes(preset),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (sel) Color.White else colors.textPrimary
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = maxAllowedStr,
                            onValueChange = { maxAllowedStr = it.filter(Char::isDigit).take(4) },
                            label = { Text("Custom Max Minutes / Day") },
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
                                text = "No target count needed — everyone logs their total today and highest wins.",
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
                                    if (scoringMode == ChallengeScoringMode.LEAST_WINS) maxAllowedStr = clean
                                    else targetCountStr = clean
                                },
                                label = {
                                    Text(if (scoringMode == ChallengeScoringMode.LEAST_WINS) "Max Daily Cap" else "Min Target")
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = fieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = countUnit,
                                onValueChange = { countUnit = it.take(24) },
                                label = { Text("Unit (e.g. pages, reps)") },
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
                                .background(colors.surface)
                                .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "No target duration needed — everyone logs their daily minutes and highest total wins.",
                                fontSize = 12.sp,
                                color = colors.textSecondary
                            )
                        }
                    } else {
                        OutlinedTextField(
                            value = if (scoringMode == ChallengeScoringMode.LEAST_WINS) maxAllowedStr else timerMinsStr,
                            onValueChange = { v ->
                                val clean = v.filter(Char::isDigit).take(4)
                                if (scoringMode == ChallengeScoringMode.LEAST_WINS) maxAllowedStr = clean
                                else timerMinsStr = clean
                            },
                            label = {
                                Text(if (scoringMode == ChallengeScoringMode.LEAST_WINS) "Max Allowed Minutes / Day" else "Daily Target Minutes")
                            },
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
                                    .background(colors.surface)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${idx + 1}. $item", color = colors.textPrimary, modifier = Modifier.weight(1f))
                                IconButton(onClick = { if (checklistItems.size > 1) checklistItems.removeAt(idx) }) {
                                    Icon(Icons.Rounded.Close, null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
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

            // Leaderboard Season Reset (Weekly vs Ongoing Totals)
            Text("Leaderboard Cycle", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colors.textPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ChallengeResetCadence.entries.forEach { rc ->
                    val sel = resetCadence == rc
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (sel) colors.accent else colors.surface)
                            .border(1.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(12.dp))
                            .clickable { resetCadence = rc }
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = rc.label,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = if (sel) colors.onAccent else colors.textSecondary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Schedule / Frequency
            Text("Schedule", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colors.textPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(
                    FrequencyType.EVERYDAY to "Everyday",
                    FrequencyType.SPECIFIC_DAYS_OF_WEEK to "Specific Days"
                ).forEach { (ft, lbl) ->
                    val sel = frequencyType == ft
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (sel) colors.accent else colors.surface)
                            .border(1.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(12.dp))
                            .clickable { frequencyType = ft }
                            .padding(11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = lbl,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (sel) colors.onAccent else colors.textSecondary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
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
                                .height(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) colors.accent.copy(alpha = 0.22f) else colors.surface)
                                .border(1.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(10.dp))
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

            // Duration: Ongoing vs Fixed
            Text("Duration", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colors.textPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ChallengeDurationType.entries.forEach { d ->
                    val sel = durationType == d
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (sel) colors.accent else colors.surface)
                            .border(1.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(12.dp))
                            .clickable { durationType = d }
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = d.label,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (sel) colors.onAccent else colors.textSecondary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (durationType == ChallengeDurationType.FIXED) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(7, 14, 30).forEach { preset ->
                            val sel = durationDaysStr == preset.toString()
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (sel) colors.accent.copy(alpha = 0.2f) else colors.surface)
                                    .border(1.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(10.dp))
                                    .clickable { durationDaysStr = preset.toString() }
                                    .padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$preset Days",
                                    color = if (sel) colors.accent else colors.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = durationDaysStr,
                        onValueChange = { durationDaysStr = it.filter(Char::isDigit).take(3) },
                        label = { Text("Custom Duration (Days)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Check-in Time Window (not needed for auto-tracked Phone Usage challenges)
            if (trackingMode != ChallengeTrackingMode.APP_USAGE) {
                ChallengeWindowSection(
                    openMinute = checkinOpenMinute,
                    closeMinute = checkinCloseMinute,
                    onWindowChange = { o, c ->
                        checkinOpenMinute = o
                        checkinCloseMinute = c
                        validationError = null
                    }
                )
            }

            // Color & Icon quick pickers
            Text("Color & Icon", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colors.textPrimary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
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
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val quickIcons = listOf("phone", "trophy", "dumbbell", "run", "book", "water", "sun", "code", "meditate", "alarm", "star")
                quickIcons.forEach { key ->
                    val sel = iconKey == key
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (sel) Color(colorHex).copy(alpha = 0.24f) else colors.surface)
                            .border(1.dp, if (sel) Color(colorHex) else colors.border, RoundedCornerShape(12.dp))
                            .clickable { iconKey = key },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(HabitIcons.resolve(key), null, tint = if (sel) Color(colorHex) else colors.textSecondary, modifier = Modifier.size(20.dp))
                    }
                }
            }

            // Invite Friends
            Text("Invite Friends (${selectedFriendIds.size} selected)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colors.textPrimary)
            if (friends.isEmpty()) {
                Text("Add friends in the Friends tab first to invite them!", fontSize = 13.sp, color = colors.textSecondary)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    friends.forEach { f ->
                        val checked = f.userId in selectedFriendIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surface)
                                .clickable {
                                    if (checked) selectedFriendIds.remove(f.userId) else selectedFriendIds.add(f.userId)
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    if (it) selectedFriendIds.add(f.userId) else selectedFriendIds.remove(f.userId)
                                },
                                colors = CheckboxDefaults.colors(checkedColor = colors.accent, checkmarkColor = colors.onAccent)
                            )
                            Spacer(Modifier.width(6.dp))
                            Column {
                                Text(f.displayName, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                                Text("@${f.username.orEmpty()}", fontSize = 12.sp, color = colors.textSecondary)
                            }
                        }
                    }
                }
            }

            if (!validationError.isNullOrBlank()) {
                Text(validationError!!, color = colors.danger, fontSize = 13.sp)
            }

            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    if (cleanTitle.isEmpty()) {
                        validationError = "Please enter a challenge title."
                        return@Button
                    }
                    if (checkinOpenMinute != null && checkinCloseMinute != null && checkinCloseMinute!! <= checkinOpenMinute!!) {
                        validationError = "Closing time must be after opening time."
                        return@Button
                    }
                    val pkgs = if (trackingMode == ChallengeTrackingMode.APP_USAGE) {
                        TRACKABLE_APP_GROUPS
                            .filter { it.label in selectedAppLabels }
                            .flatMap { it.packages }
                            .ifEmpty { SocialUsageTracker.DEFAULT_SOCIAL_PACKAGES }
                    } else emptyList()

                    val capValue = when {
                        trackingMode == ChallengeTrackingMode.APP_USAGE -> maxAllowedStr.toIntOrNull()?.coerceIn(1, 1440) ?: 60
                        scoringMode == ChallengeScoringMode.LEAST_WINS -> maxAllowedStr.toIntOrNull()?.coerceAtLeast(0)
                        else -> null
                    }

                    val req = CreateChallengeRequest(
                        title = cleanTitle,
                        description = description.trim(),
                        iconKey = iconKey,
                        colorHex = colorHex,
                        habitType = habitType.name,
                        trackingType = trackingMode.name,
                        targetCount = if (scoringMode == ChallengeScoringMode.MOST_WINS) 1 else (targetCountStr.toIntOrNull()?.coerceAtLeast(1) ?: 1),
                        maxAllowedValue = capValue,
                        countUnit = countUnit.trim().ifBlank { if (trackingMode == ChallengeTrackingMode.APP_USAGE) "min" else "" },
                        timerTargetMinutes = if (scoringMode == ChallengeScoringMode.MOST_WINS) 1 else (timerMinsStr.toIntOrNull()?.coerceAtLeast(1) ?: 15),
                        checklistItemsJson = if (trackingMode == ChallengeTrackingMode.CHECKLIST) HabitEntity.encodeChecklist(checklistItems) else "[]",
                        frequencyType = frequencyType.name,
                        frequencyDaysCsv = if (frequencyType == FrequencyType.SPECIFIC_DAYS_OF_WEEK) selectedWeekDays.sorted().joinToString(",") else "",
                        durationType = durationType.name,
                        durationDays = if (durationType == ChallengeDurationType.FIXED) durationDaysStr.toIntOrNull()?.coerceIn(1, 365) ?: 7 else null,
                        resetCadence = resetCadence.name,
                        scoringMode = scoringMode.name,
                        verificationSource = if (trackingMode == ChallengeTrackingMode.APP_USAGE) "APP_USAGE" else "MANUAL",
                        trackedPackages = pkgs,
                        specialMonth = specialMonth,
                        specialKey = specialKey,
                        aiPrompt = aiPrompt.trim(),
                        timezone = ZoneId.systemDefault().id,
                        checkinOpenMinute = checkinOpenMinute,
                        checkinCloseMinute = checkinCloseMinute,
                        inviteFriendIds = selectedFriendIds.toList()
                    )
                    onCreate(req)
                },
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
            ) {
                Text(
                    text = if (isLoading) "Creating..." else "Launch Challenge",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Spacer(Modifier.height(28.dp))
        }
    }

    if (showUsagePermissionDialog && !hasUsagePermission) {
        AlertDialog(
            onDismissRequest = { showUsagePermissionDialog = false },
            containerColor = colors.surface,
            title = {
                Text("Allow Phone Usage Access?", fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)
            },
            text = {
                Text(
                    text = "To run Social Media Detox automatically without manual check-ins, DayMark needs Android Usage Access to read how many minutes you spend on the selected apps (like Instagram & TikTok).\n\nDayMark never reads messages, content, or other apps — only total daily foreground minutes.",
                    fontSize = 13.sp,
                    color = colors.textSecondary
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
                    Text("Later", color = colors.textSecondary)
                }
            }
        )
    }
}
