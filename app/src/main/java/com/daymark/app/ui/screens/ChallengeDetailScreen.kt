package com.daymark.app.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.daymark.app.data.model.ChallengeTrackingMode
import com.daymark.app.data.model.HabitLogEntity
import com.daymark.app.data.remote.ChallengeDetailResponse
import com.daymark.app.data.remote.ChallengeProgressRequest
import com.daymark.app.data.remote.FriendItemDto
import com.daymark.app.data.remote.LeaderboardEntryDto
import com.daymark.app.data.remote.UpdateChallengeRequest
import com.daymark.app.ui.theme.LocalDayMarkColors
import com.daymark.app.usage.DailyAppUsageSnapshot
import com.daymark.app.usage.SocialUsageTracker
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChallengeDetailScreen(
    challengeId: Long,
    currentUserId: Long,
    detail: ChallengeDetailResponse?,
    friends: List<FriendItemDto>,
    isLoading: Boolean,
    onLoad: () -> Unit,
    onSubmitProgress: (ChallengeProgressRequest) -> Unit,
    onSyncPhoneUsage: (serverTodayEpoch: Long, startEpochDay: Long, trackedPackages: List<String>, timezone: String, silent: Boolean) -> Unit,
    onRemoveMemberSubmission: (targetUserId: Long, displayName: String) -> Unit,
    onUncheckToday: () -> Unit,
    onInviteFriends: (List<Long>) -> Unit,
    onUpdateChallenge: (UpdateChallengeRequest, onDone: () -> Unit) -> Unit,
    onDeleteOrLeave: (isCreator: Boolean) -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    val context = LocalContext.current
    var showInviteDialog by remember { mutableStateOf(false) }
    var showEditSheet by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showUsagePermDialog by remember { mutableStateOf(false) }
    var removeSubmissionTarget by remember { mutableStateOf<LeaderboardEntryDto?>(null) }

    LaunchedEffect(challengeId) {
        onLoad()
    }

    val isCreator = detail?.challenge?.creatorId == currentUserId
    val isEnded = detail?.challenge?.status == "COMPLETED"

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
                    text = detail?.challenge?.title ?: "Challenge",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                detail?.challenge?.let { c ->
                    val modeLabel = when (c.scoringMode.uppercase()) {
                        "MOST_WINS" -> "Most Wins"
                        "LEAST_WINS" -> "Least Wins"
                        else -> "Speed Race"
                    }
                    val extra = buildList {
                        add(modeLabel)
                        if (c.trackingType.equals("APP_USAGE", ignoreCase = true)) add("📱 Phone Verified")
                        if (c.resetCadence.equals("WEEKLY", ignoreCase = true)) add("Weekly Reset")
                        add("No Freezes")
                    }
                    Text(
                        text = extra.joinToString(" · "),
                        fontSize = 11.sp,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (detail != null && isCreator && !isEnded) {
                IconButton(onClick = { showEditSheet = true }) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit Challenge", tint = colors.accent)
                }
            }
            if (detail != null && !isEnded && detail.challenge.inviteUrl.isNotBlank()) {
                IconButton(onClick = {
                    val c = detail.challenge
                    val shareText = "Join my DayMark challenge \"${c.title}\" 🏆\nBeat me on the daily podium: ${c.inviteUrl}"
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "Share Challenge Invite"))
                }) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share Invite Link", tint = colors.accent)
                }
            }
            if (detail != null && !isEnded) {
                IconButton(onClick = { showInviteDialog = true }) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = "Invite Friends", tint = colors.accent)
                }
            }
            if (detail != null) {
                IconButton(onClick = { showDeleteDialog = true }) {
                    Icon(
                        imageVector = if (isCreator) Icons.Rounded.Delete else Icons.AutoMirrored.Rounded.ExitToApp,
                        contentDescription = if (isCreator) "Delete Challenge" else "Leave Challenge",
                        tint = colors.danger
                    )
                }
            }
        }

        if (detail == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = colors.accent)
            }
            return
        }

        val challenge = detail.challenge
        val accent = Color(challenge.colorHex)
        val myProg = detail.myProgress
        val todayEpoch = challenge.serverTodayEpochDay
        val isSuspended = !myProg?.suspendedUntil.isNullOrBlank()
        val isWindowClosed = !challenge.isCheckinOpenNow
        val canCheckIn = !isLoading && !isSuspended && !isWindowClosed
        val isAppUsage = challenge.trackingType.equals("APP_USAGE", ignoreCase = true) ||
            challenge.verificationSource.equals("APP_USAGE", ignoreCase = true)
        val isLeastWins = challenge.scoringMode.equals("LEAST_WINS", ignoreCase = true)
        val isMostWins = challenge.scoringMode.equals("MOST_WINS", ignoreCase = true)
        val tiedTodayRanks = remember(detail.todayRace) {
            detail.todayRace
                .mapNotNull { it.todayRank }
                .groupingBy { it }
                .eachCount()
                .filterValues { it > 1 }
                .keys
        }
        val tiedFinalizedRanks = remember(detail.latestFinalizedResults) {
            detail.latestFinalizedResults
                .filter { it.isWinner }
                .mapNotNull { it.rank }
                .groupingBy { it }
                .eachCount()
                .filterValues { it > 1 }
                .keys
        }

        var usageRefreshTick by remember { mutableIntStateOf(0) }
        var promptedUsagePermOnce by remember(challenge.id, isAppUsage) { mutableStateOf(false) }
        val lifecycleOwner = LocalLifecycleOwner.current
        DisposableEffect(lifecycleOwner, isAppUsage) {
            if (!isAppUsage) return@DisposableEffect onDispose {}
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    usageRefreshTick++
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        val hasUsagePermission = remember(challenge.id, isAppUsage, usageRefreshTick) {
            if (!isAppUsage) false else SocialUsageTracker.hasUsageAccessPermission(context)
        }

        val liveUsage: DailyAppUsageSnapshot? = remember(challenge.id, isAppUsage, todayEpoch, challenge.trackedPackages, challenge.timezone, usageRefreshTick, hasUsagePermission) {
            if (!isAppUsage) null
            else {
                val zone = runCatching { ZoneId.of(challenge.timezone) }.getOrDefault(ZoneId.systemDefault())
                SocialUsageTracker.readUsageForEpochDay(
                    context = context,
                    epochDay = todayEpoch,
                    trackedPackages = challenge.trackedPackages.ifEmpty { SocialUsageTracker.DEFAULT_SOCIAL_PACKAGES },
                    zoneId = zone
                )
            }
        }

        // Proactively ask for Phone Usage Permission OR auto-sync real phone data when viewing an APP_USAGE challenge!
        LaunchedEffect(challenge.id, isAppUsage, isEnded, hasUsagePermission, usageRefreshTick) {
            if (!isAppUsage || isEnded) return@LaunchedEffect
            if (!hasUsagePermission) {
                if (!promptedUsagePermOnce) {
                    promptedUsagePermOnce = true
                    showUsagePermDialog = true
                }
            } else {
                showUsagePermDialog = false
                onSyncPhoneUsage(
                    todayEpoch,
                    challenge.startEpochDay,
                    challenge.trackedPackages,
                    challenge.timezone,
                    true
                )
            }
        }

        PullToRefreshBox(
            isRefreshing = isLoading,
            onRefresh = onLoad,
            modifier = Modifier.weight(1f)
        ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top-3 Podium
            if (detail.leaderboard.isNotEmpty()) {
                item {
                    PodiumSection(leaderboard = detail.leaderboard.take(3), isEnded = isEnded)
                }
            }

            // Description & Check-in Window info chip
            if (challenge.description.isNotBlank() || challenge.checkinOpenMinute != null) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (challenge.description.isNotBlank()) {
                            Text(
                                text = challenge.description,
                                fontSize = 13.sp,
                                color = colors.textPrimary
                            )
                        }
                        if (challenge.checkinOpenMinute != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.AccessTime,
                                    contentDescription = null,
                                    tint = if (challenge.isCheckinOpenNow) accent else colors.danger,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Check-ins: ${challenge.checkinWindowLabel} (${challenge.timezone})",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (challenge.isCheckinOpenNow) colors.textSecondary else colors.danger
                                )
                            }
                        }
                    }
                }
            }

            // Today's Check-In Card (Online, Today-Only, NO Streak Freeze!)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.surface)
                        .border(1.5.dp, if (myProg?.todayCompleted == true) accent else colors.border, RoundedCornerShape(18.dp))
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when {
                                isEnded -> "Challenge Finished"
                                isAppUsage -> "Today's Combined Phone Usage"
                                else -> "Today's Check-In"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (myProg?.todayCompleted == true && myProg.todayRank != null) {
                            val isMyRankTied = myProg.todayTied || myProg.todayRank in tiedTodayRanks
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isMyRankTied) "Tied #${myProg.todayRank} (+${myProg.todayPoints} pts)"
                                else "#${myProg.todayRank} (+${myProg.todayPoints} pts)",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                color = accent,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    if (isEnded) {
                        val winners = detail.leaderboard.filter { it.isWinner }
                        Text(
                            text = if (winners.isNotEmpty()) {
                                "👑 Winner: ${winners.joinToString(", ") { it.displayName }}!"
                            } else {
                                "This challenge has ended."
                            },
                            color = colors.accent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    } else {
                        if (isSuspended) {
                            val untilText = remember(myProg?.suspendedUntil) {
                                formatSuspendedUntilLocal(myProg?.suspendedUntil)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.danger.copy(alpha = 0.14f))
                                    .border(1.dp, colors.danger.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Block, null, tint = colors.danger, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "You're suspended from this challenge until $untilText",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.danger
                                    )
                                    if (!myProg?.suspensionReason.isNullOrBlank()) {
                                        Text(
                                            text = "Reason: ${myProg?.suspensionReason}",
                                            fontSize = 11.sp,
                                            color = colors.textSecondary
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                        } else if (isWindowClosed) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.accent.copy(alpha = 0.12f))
                                    .border(1.dp, colors.accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.AccessTime, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Check-ins are closed right now. Open ${challenge.checkinWindowLabel} (${challenge.timezone}).",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.accent
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                        }

                        val trackMode = if (isAppUsage) {
                            ChallengeTrackingMode.APP_USAGE
                        } else {
                            ChallengeTrackingMode.entries.firstOrNull {
                                it.name.equals(challenge.trackingType, ignoreCase = true)
                            } ?: ChallengeTrackingMode.TICK
                        }
                        when (trackMode) {
                            ChallengeTrackingMode.APP_USAGE -> {
                                val snapshot = liveUsage
                                val maxMins = challenge.maxAllowedValue ?: 60
                                if (snapshot == null || !snapshot.hasPermission) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(accent.copy(alpha = 0.12f))
                                            .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.PhoneAndroid, null, tint = accent, modifier = Modifier.size(20.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = "Phone Usage Permission Required",
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 14.sp,
                                                color = colors.textPrimary
                                            )
                                        }
                                        Text(
                                            text = "This challenge reads real combined screen time directly from your phone (no manual check-in). Grant Usage Access so DayMark can count you at midnight.",
                                            fontSize = 12.sp,
                                            color = colors.textSecondary
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { SocialUsageTracker.openUsageAccessSettings(context) },
                                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("Grant Permission", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            }
                                            OutlinedButton(
                                                onClick = { usageRefreshTick++ },
                                                shape = RoundedCornerShape(10.dp)
                                            ) {
                                                Icon(Icons.Rounded.Refresh, null, tint = colors.textPrimary, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                } else {
                                    val usedMins = snapshot.totalMinutes
                                    val underLimit = SocialUsageTracker.isUnderCombinedLimit(usedMins, maxMins)
                                    val exceeded = !underLimit
                                    val ratio = (usedMins.toFloat() / maxMins.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    Icons.Rounded.VerifiedUser,
                                                    null,
                                                    tint = if (exceeded) colors.danger else Color(0xFF81C784),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = "Auto-Tracked · No Manual Check-In",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = colors.textSecondary
                                                )
                                            }
                                            TextButton(
                                                onClick = {
                                                    usageRefreshTick++
                                                    onSyncPhoneUsage(
                                                        todayEpoch,
                                                        challenge.startEpochDay,
                                                        challenge.trackedPackages,
                                                        challenge.timezone,
                                                        false
                                                    )
                                                },
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                            ) {
                                                Icon(Icons.Rounded.Refresh, null, tint = accent, modifier = Modifier.size(15.dp))
                                                Spacer(Modifier.width(3.dp))
                                                Text("Sync Now", fontSize = 11.sp, color = accent, fontWeight = FontWeight.Bold)
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.Bottom
                                        ) {
                                            Text(
                                                text = SocialUsageTracker.formatDurationMinutes(usedMins),
                                                fontSize = 28.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (exceeded) colors.danger else colors.textPrimary
                                            )
                                            Text(
                                                text = "Combined must be < ${SocialUsageTracker.formatDurationMinutes(maxMins)}",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (exceeded) colors.danger else colors.textSecondary
                                            )
                                        }

                                        LinearProgressIndicator(
                                            progress = { ratio },
                                            color = if (exceeded) colors.danger else Color(0xFF81C784),
                                            trackColor = colors.surfaceElevated,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                        )

                                        if (snapshot.perAppMinutes.isNotEmpty()) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                snapshot.perAppMinutes.entries.take(4).forEach { (appLabel, mins) ->
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(9.dp))
                                                            .background(colors.surfaceElevated)
                                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                                    ) {
                                                        Text(
                                                            text = "$appLabel: ${SocialUsageTracker.formatDurationMinutes(mins)}",
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = colors.textPrimary
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // Status banner (NO manual check-in button — winners are counted automatically at midnight!)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    if (exceeded) colors.danger.copy(alpha = 0.14f)
                                                    else Color(0xFF1B2E1E)
                                                )
                                                .border(
                                                    1.dp,
                                                    if (exceeded) colors.danger.copy(alpha = 0.45f) else Color(0xFF81C784).copy(alpha = 0.45f),
                                                    RoundedCornerShape(12.dp)
                                                )
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = if (exceeded) Icons.Rounded.Block else Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = if (exceeded) colors.danger else Color(0xFF81C784),
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = if (exceeded) {
                                                    "Combined time reached ${SocialUsageTracker.formatDurationMinutes(usedMins)} (limit is strictly < ${SocialUsageTracker.formatDurationMinutes(maxMins)}). 0 pts will be counted at midnight."
                                                } else {
                                                    "Under combined limit! Stay under ${SocialUsageTracker.formatDurationMinutes(maxMins)} until midnight (00:00) — winners & points are counted automatically tomorrow."
                                                },
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (exceeded) colors.danger else Color(0xFF81C784)
                                            )
                                        }
                                    }
                                }
                            }

                            ChallengeTrackingMode.TICK -> {
                                val done = myProg?.todayCompleted == true
                                Button(
                                    onClick = {
                                        if (done) onUncheckToday()
                                        else onSubmitProgress(ChallengeProgressRequest(epochDay = todayEpoch, completedCount = 1, metricValue = 1, isCompleted = true))
                                    },
                                    enabled = canCheckIn,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (done) colors.surfaceElevated else accent,
                                        contentColor = if (done) colors.textPrimary else Color.Black
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        text = if (done) "✓ Done Today · Tap to Undo" else "Check In & Claim Points",
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            ChallengeTrackingMode.COUNT -> {
                                val cur = myProg?.todayCount ?: 0
                                val target = challenge.targetCount.coerceAtLeast(1)
                                val maxCap = challenge.maxAllowedValue
                                var leastInput by remember(myProg?.todayCount) { mutableStateOf(cur.toString()) }

                                if (isLeastWins) {
                                    val parsedVal = leastInput.toIntOrNull() ?: 0
                                    val overCap = maxCap != null && parsedVal > maxCap
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedTextField(
                                            value = leastInput,
                                            onValueChange = { leastInput = it.filter(Char::isDigit).take(5) },
                                            label = {
                                                Text(
                                                    if (maxCap != null) "Today's ${challenge.countUnit.ifBlank { "count" }} (max $maxCap)"
                                                    else "Today's ${challenge.countUnit.ifBlank { "count" }} (lowest wins)"
                                                )
                                            },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = if (overCap) colors.danger else accent,
                                                unfocusedBorderColor = colors.border,
                                                focusedTextColor = colors.textPrimary,
                                                unfocusedTextColor = colors.textPrimary
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        if (overCap) {
                                            Text(
                                                text = "Exceeded daily cap ($parsedVal / $maxCap ${challenge.countUnit}). Check-in blocked today.",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.danger
                                            )
                                        }
                                        Button(
                                            onClick = {
                                                onSubmitProgress(
                                                    ChallengeProgressRequest(
                                                        epochDay = todayEpoch,
                                                        completedCount = parsedVal,
                                                        metricValue = parsedVal,
                                                        isCompleted = true
                                                    )
                                                )
                                            },
                                            enabled = canCheckIn && !overCap,
                                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
                                        ) {
                                            Text(
                                                text = if (myProg?.todayCompleted == true) "Update Today's Value ($parsedVal ${challenge.countUnit})" else "Log $parsedVal ${challenge.countUnit} & Rank",
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                } else if (isMostWins) {
                                    var mostInput by remember(myProg?.todayCount) {
                                        mutableStateOf(if (cur > 0) cur.toString() else "")
                                    }
                                    val parsedVal = mostInput.toIntOrNull() ?: 0
                                    val unitSuffix = if (challenge.countUnit.isNotBlank()) " ${challenge.countUnit}" else ""
                                    val doneToday = myProg?.todayCompleted == true
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedTextField(
                                            value = mostInput,
                                            onValueChange = { mostInput = it.filter(Char::isDigit).take(6) },
                                            label = { Text("Today's ${challenge.countUnit.ifBlank { "count" }} (highest wins)") },
                                            placeholder = { Text("e.g. 100") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = accent,
                                                unfocusedBorderColor = colors.border,
                                                focusedTextColor = colors.textPrimary,
                                                unfocusedTextColor = colors.textPrimary
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            listOf(1, 5, 10, 25).forEach { delta ->
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 40.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(colors.surfaceElevated)
                                                        .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                                                        .clickable(enabled = canCheckIn) {
                                                            mostInput = (parsedVal + delta).coerceAtMost(999_999).toString()
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = "+$delta",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp,
                                                        color = if (canCheckIn) accent else colors.textMuted,
                                                        style = TextStyle(fontFeatureSettings = "tnum")
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = "No daily target — highest total wins +10 pts (tied scores step down a tier).",
                                            fontSize = 11.sp,
                                            color = colors.textSecondary
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            Button(
                                                onClick = {
                                                    onSubmitProgress(
                                                        ChallengeProgressRequest(
                                                            epochDay = todayEpoch,
                                                            completedCount = parsedVal,
                                                            metricValue = parsedVal,
                                                            isCompleted = true
                                                        )
                                                    )
                                                },
                                                enabled = canCheckIn && parsedVal > 0,
                                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.weight(1f).heightIn(min = 46.dp)
                                            ) {
                                                Text(
                                                    text = if (doneToday) "Update ($parsedVal$unitSuffix)" else "Log $parsedVal$unitSuffix & Rank",
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (doneToday) {
                                                OutlinedButton(
                                                    onClick = onUncheckToday,
                                                    enabled = canCheckIn,
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.heightIn(min = 46.dp)
                                                ) {
                                                    Text("Undo", color = colors.textSecondary, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = {
                                                val next = (cur - 1).coerceAtLeast(0)
                                                if (next == 0 && myProg?.todayCompleted == true) onUncheckToday()
                                                else onSubmitProgress(
                                                    ChallengeProgressRequest(
                                                        epochDay = todayEpoch,
                                                        completedCount = next,
                                                        metricValue = next,
                                                        isCompleted = next >= target
                                                    )
                                                )
                                            },
                                            enabled = canCheckIn && cur > 0
                                        ) {
                                            Icon(Icons.Rounded.Remove, null, tint = if (canCheckIn && cur > 0) colors.textPrimary else colors.textMuted)
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "$cur / $target ${challenge.countUnit}",
                                                fontSize = 20.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = colors.textPrimary,
                                                style = TextStyle(fontFeatureSettings = "tnum")
                                            )
                                            Text(
                                                text = "Reach $target to lock your speed rank",
                                                fontSize = 11.sp,
                                                color = colors.textSecondary
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                val next = cur + 1
                                                onSubmitProgress(
                                                    ChallengeProgressRequest(
                                                        epochDay = todayEpoch,
                                                        completedCount = next,
                                                        metricValue = next,
                                                        isCompleted = next >= target
                                                    )
                                                )
                                            },
                                            enabled = canCheckIn
                                        ) {
                                            Icon(Icons.Rounded.Add, null, tint = if (canCheckIn) accent else colors.textMuted)
                                        }
                                    }
                                }
                            }

                            ChallengeTrackingMode.TIMER -> {
                                val targetMins = challenge.timerTargetMinutes.coerceAtLeast(1)
                                val currentMins = (myProg?.todayTimerSeconds ?: 0) / 60
                                var minsInput by remember(currentMins, isMostWins) {
                                    mutableStateOf(
                                        when {
                                            currentMins > 0 -> currentMins.toString()
                                            isMostWins -> ""
                                            else -> targetMins.toString()
                                        }
                                    )
                                }
                                val done = myProg?.todayCompleted == true
                                if (isMostWins || isLeastWins) {
                                    val enteredMins = minsInput.toIntOrNull() ?: 0
                                    val overCap = isLeastWins && challenge.maxAllowedValue != null && enteredMins > challenge.maxAllowedValue
                                    val validEntry = if (isMostWins) enteredMins > 0 else !overCap
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedTextField(
                                            value = minsInput,
                                            onValueChange = { minsInput = it.filter(Char::isDigit).take(4) },
                                            label = {
                                                Text(
                                                    if (isLeastWins && challenge.maxAllowedValue != null) "Minutes Today (max ${challenge.maxAllowedValue}m)"
                                                    else "Minutes Logged Today (highest wins)"
                                                )
                                            },
                                            placeholder = { if (isMostWins) Text("e.g. 45") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = if (overCap) colors.danger else accent,
                                                unfocusedBorderColor = colors.border,
                                                focusedTextColor = colors.textPrimary,
                                                unfocusedTextColor = colors.textPrimary
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        if (overCap) {
                                            Text(
                                                text = "Exceeded daily limit (${enteredMins}m / ${challenge.maxAllowedValue}m max). Check-in blocked.",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.danger
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            Button(
                                                onClick = {
                                                    onSubmitProgress(
                                                        ChallengeProgressRequest(
                                                            epochDay = todayEpoch,
                                                            timerSecondsSpent = enteredMins * 60,
                                                            metricValue = enteredMins,
                                                            isCompleted = true
                                                        )
                                                    )
                                                },
                                                enabled = canCheckIn && validEntry,
                                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                            ) {
                                                Text(
                                                    text = if (done) "Update ${enteredMins}m & Re-Rank" else "Log ${enteredMins}m & Claim Points",
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (done) {
                                                OutlinedButton(
                                                    onClick = onUncheckToday,
                                                    enabled = canCheckIn,
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                ) {
                                                    Text("Undo", color = colors.textSecondary, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            if (done) onUncheckToday()
                                            else onSubmitProgress(
                                                ChallengeProgressRequest(
                                                    epochDay = todayEpoch,
                                                    timerSecondsSpent = targetMins * 60,
                                                    metricValue = targetMins,
                                                    isCompleted = true
                                                )
                                            )
                                        },
                                        enabled = canCheckIn,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (done) colors.surfaceElevated else accent,
                                            contentColor = if (done) colors.textPrimary else Color.Black
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    ) {
                                        Text(
                                            text = if (done) "✓ ${targetMins}m Done · Tap to Undo" else "Log ${targetMins}m & Claim Points",
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }

                            ChallengeTrackingMode.CHECKLIST -> {
                                val items = remember(challenge.checklistItemsJson) {
                                    runCatching { Json.decodeFromString<List<String>>(challenge.checklistItemsJson) }.getOrDefault(emptyList())
                                }
                                val checkedSet = remember(myProg?.todayChecklistJson) {
                                    runCatching { Json.decodeFromString<List<Int>>(myProg?.todayChecklistJson ?: "[]").toSet() }.getOrDefault(emptySet())
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items.forEachIndexed { idx, label ->
                                        val isChk = idx in checkedSet
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(colors.surfaceElevated)
                                                .clickable(enabled = canCheckIn) {
                                                    val next = checkedSet.toMutableSet().apply {
                                                        if (isChk) remove(idx) else add(idx)
                                                    }
                                                    onSubmitProgress(
                                                        ChallengeProgressRequest(
                                                            epochDay = todayEpoch,
                                                            completedCount = next.size,
                                                            metricValue = next.size,
                                                            completedChecklistJson = HabitLogEntity.encodeCompletedIndices(next),
                                                            isCompleted = items.isNotEmpty() && next.size >= items.size
                                                        )
                                                    )
                                                }
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Checkbox(
                                                checked = isChk,
                                                onCheckedChange = null,
                                                enabled = canCheckIn,
                                                colors = CheckboxDefaults.colors(checkedColor = accent, checkmarkColor = Color.Black)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(label, color = if (canCheckIn) colors.textPrimary else colors.textMuted, fontSize = 14.sp)
                                        }
                                    }
                                    if (myProg?.todayCompleted == true) {
                                        OutlinedButton(
                                            onClick = onUncheckToday,
                                            enabled = canCheckIn,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Uncheck Today", color = colors.textSecondary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Today's Standings / Speed Race
            item {
                val raceHeading = when {
                    isAppUsage -> "Today's Live Screen Time (Counted at 00:00)"
                    isMostWins -> "Today's Top Performers (Most Wins)"
                    isLeastWins -> "Today's Lowest Scores (Least Wins)"
                    else -> "Today's Speed Race"
                }
                Text(raceHeading, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = colors.textPrimary)
            }
            if (detail.todayRace.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surface)
                            .padding(16.dp)
                    ) {
                        val emptyPrompt = when {
                            isAppUsage -> "Waiting for members' phones to sync today — winners under the limit are counted automatically at midnight!"
                            isMostWins -> "Nobody has logged yet today — highest total takes +10 pts (tied scores step down a tier)!"
                            isLeastWins -> "Nobody has checked in yet today — lowest count under the cap takes +10 pts (tied scores step down a tier)!"
                            else -> "Nobody has checked in yet today — be 1st for +10 pts!"
                        }
                        Text(emptyPrompt, color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            } else {
                items(detail.todayRace, key = { "race_${it.userId}" }) { entry ->
                    val maxCap = challenge.maxAllowedValue ?: 60
                    val entryUnderCap = !isAppUsage || SocialUsageTracker.isUnderCombinedLimit(entry.todayMetricValue, maxCap)
                    val isEntryTied = entry.todayTied || (entry.todayRank != null && entry.todayRank in tiedTodayRanks)
                    val baseSubtitle = when {
                        isAppUsage -> {
                            val timeStr = SocialUsageTracker.formatDurationMinutes(entry.todayMetricValue)
                            if (entryUnderCap) "$timeStr combined · On track (under cap)" else "$timeStr combined · Over limit"
                        }
                        isMostWins || isLeastWins -> {
                            val unit = challenge.countUnit.ifBlank { if (challenge.trackingType == "TIMER") "min" else "" }
                            if (challenge.trackingType == "TIMER") SocialUsageTracker.formatDurationMinutes(entry.todayMetricValue)
                            else "${entry.todayMetricValue}${if (unit.isNotBlank()) " $unit" else ""}"
                        }
                        else -> "@${entry.username.orEmpty()}"
                    }
                    val metricSubtitle = if (isEntryTied && entryUnderCap) "$baseSubtitle · Tied" else baseSubtitle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surface)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when {
                                isAppUsage && !entryUnderCap -> "🚫"
                                isEntryTied && entry.todayRank != null -> "T#${entry.todayRank}"
                                entry.todayRank == 1 -> "🥇"
                                entry.todayRank == 2 -> "🥈"
                                entry.todayRank == 3 -> "🥉"
                                entry.todayRank != null -> "#${entry.todayRank}"
                                else -> "·"
                            },
                            fontSize = if (isEntryTied) 14.sp else 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isEntryTied) accent else colors.textPrimary,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            modifier = Modifier.width(38.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.displayName,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = metricSubtitle,
                                fontSize = 11.sp,
                                color = when {
                                    isAppUsage && !entryUnderCap -> colors.danger
                                    isAppUsage -> Color(0xFF81C784)
                                    else -> colors.textSecondary
                                },
                                fontWeight = if (isAppUsage || isMostWins || isLeastWins) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        if (isAppUsage) {
                            Text(
                                text = if (entryUnderCap) "00:00" else "0 pts",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (entryUnderCap) colors.textSecondary else colors.danger,
                                maxLines = 1,
                                softWrap = false
                            )
                        } else {
                            Text("+${entry.todayPoints} pts", fontWeight = FontWeight.ExtraBold, color = accent, maxLines = 1, softWrap = false)
                            if (isCreator && !isEnded) {
                                IconButton(
                                    onClick = { removeSubmissionTarget = entry },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PersonRemove,
                                        contentDescription = "Remove unverified submission",
                                        tint = colors.danger.copy(alpha = 0.85f),
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Latest Midnight-Counted Results (APP_USAGE challenges)
            if (isAppUsage && detail.latestFinalizedResults.isNotEmpty() && detail.latestFinalizedEpochDay != null) {
                item {
                    Spacer(Modifier.height(4.dp))
                    val dateLabel = remember(detail.latestFinalizedEpochDay) {
                        LocalDate.ofEpochDay(detail.latestFinalizedEpochDay)
                            .format(DateTimeFormatter.ofPattern("MMM d"))
                    }
                    Text(
                        text = "Last Counted Results ($dateLabel · Finalized at 00:00)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = accent
                    )
                }
                items(detail.latestFinalizedResults, key = { "fin_${it.userId}" }) { res ->
                    val isFinTied = res.isWinner && res.rank != null && res.rank in tiedFinalizedRanks
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surface)
                            .border(
                                1.dp,
                                if (res.isWinner) Color(0xFF81C784).copy(alpha = 0.4f) else colors.border,
                                RoundedCornerShape(14.dp)
                            )
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when {
                                !res.isWinner -> "🚫"
                                isFinTied -> "T#${res.rank}"
                                res.rank == 1 -> "🏆"
                                res.rank == 2 -> "🥈"
                                res.rank == 3 -> "🥉"
                                else -> "#${res.rank}"
                            },
                            fontSize = if (isFinTied) 14.sp else 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isFinTied) accent else colors.textPrimary,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            modifier = Modifier.width(38.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(res.displayName, fontWeight = FontWeight.Bold, color = colors.textPrimary, fontSize = 14.sp)
                            Text(
                                text = "${SocialUsageTracker.formatDurationMinutes(res.metricValue)} combined · ${if (res.isWinner) (if (isFinTied) "Tied (under limit)" else "Winner (under limit)") else "Over limit"}",
                                fontSize = 11.sp,
                                color = if (res.isWinner) Color(0xFF81C784) else colors.danger
                            )
                        }
                        Text(
                            text = if (res.isWinner) "+${res.pointsAwarded} pts" else "0 pts",
                            fontWeight = FontWeight.ExtraBold,
                            color = if (res.isWinner) accent else colors.textMuted,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            // Full Leaderboard
            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (challenge.resetCadence.equals("WEEKLY", ignoreCase = true)) {
                        "This Week's Leaderboard (Resets Monday)"
                    } else {
                        "Full Leaderboard"
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = colors.textPrimary
                )
            }
            items(detail.leaderboard, key = { "lb_${it.userId}" }) { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surface)
                        .border(1.dp, if (row.position == 1) colors.accent.copy(alpha = 0.5f) else colors.border, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "#${row.position}",
                        fontWeight = FontWeight.ExtraBold,
                        color = if (row.position == 1) colors.accent else colors.textSecondary,
                        modifier = Modifier.width(32.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = (if (row.isWinner) "👑 " else "") + row.displayName,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.LocalFireDepartment, null, tint = colors.accent, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "${row.currentStreak}d streak · ${if (row.todayCompleted) "Done today ✓" else "Pending"}${if (!row.suspendedUntil.isNullOrBlank()) " · Suspended" else ""}",
                                fontSize = 11.sp,
                                color = if (!row.suspendedUntil.isNullOrBlank()) colors.danger else colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Text("${row.totalPoints} pts", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = colors.accent, maxLines = 1, softWrap = false)
                }
            }

            if (detail.recentAwards.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(6.dp))
                    Text("Hall of Fame Awards", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = colors.accent)
                }
                items(detail.recentAwards, key = { "hall_${it.id}" }) { aw ->
                    val medal = when (aw.rankPosition) {
                        1 -> "🏆"
                        2 -> "🥈"
                        else -> "🥉"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(medal, fontSize = 20.sp, modifier = Modifier.width(32.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(aw.displayName, fontWeight = FontWeight.Bold, color = colors.textPrimary, fontSize = 14.sp)
                            Text("${aw.periodKey} · ${aw.points} pts", fontSize = 11.sp, color = colors.textSecondary)
                        }
                        if (aw.userId == currentUserId) {
                            IconButton(onClick = {
                                val text = "$medal Won #${aw.rankPosition} in \"${challenge.title}\" (${aw.periodKey}) with ${aw.points} pts on DayMark! 🔥"
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share Trophy"))
                            }) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share Award", tint = colors.accent, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(28.dp)) }
        }
        } // end PullToRefreshBox
    }

    if (showEditSheet && detail != null && isCreator && !isEnded) {
        EditChallengeSheet(
            challenge = detail.challenge,
            isLoading = isLoading,
            onSave = { req ->
                onUpdateChallenge(req) { showEditSheet = false }
            },
            onDismiss = { showEditSheet = false }
        )
    }

    if (showInviteDialog && detail != null) {
        val existingIds = remember(detail.leaderboard) { detail.leaderboard.map { it.userId }.toSet() }
        val eligibleFriends = remember(friends, existingIds) {
            friends.filter { it.userId !in existingIds }
        }
        var selectedIds by remember(showInviteDialog) { mutableStateOf(setOf<Long>()) }

        AlertDialog(
            onDismissRequest = { showInviteDialog = false },
            containerColor = colors.surface,
            title = {
                Text("Invite Friends", fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)
            },
            text = {
                if (eligibleFriends.isEmpty()) {
                    Text(
                        "All of your friends are already in this challenge (or add more friends first from the Friends tab).",
                        color = colors.textSecondary,
                        fontSize = 13.sp
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Select friends to invite to \"${detail.challenge.title}\":",
                            color = colors.textSecondary,
                            fontSize = 12.sp
                        )
                        eligibleFriends.forEach { f ->
                            val checked = f.userId in selectedIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.surfaceElevated)
                                    .clickable {
                                        selectedIds = if (checked) selectedIds - f.userId else selectedIds + f.userId
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = null,
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = colors.accent,
                                        checkmarkColor = colors.onAccent
                                    )
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(f.displayName, fontWeight = FontWeight.SemiBold, color = colors.textPrimary, fontSize = 14.sp)
                                    Text("@${f.username.orEmpty()}", color = colors.textSecondary, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (eligibleFriends.isNotEmpty()) {
                    TextButton(
                        enabled = selectedIds.isNotEmpty() && !isLoading,
                        onClick = {
                            val ids = selectedIds.toList()
                            showInviteDialog = false
                            onInviteFriends(ids)
                        }
                    ) {
                        Text(
                            "Send Invites (${selectedIds.size})",
                            color = if (selectedIds.isNotEmpty()) colors.accent else colors.textMuted,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showInviteDialog = false }) {
                    Text("Close", color = colors.textSecondary)
                }
            }
        )
    }

    if (showUsagePermDialog && detail != null) {
        AlertDialog(
            onDismissRequest = { showUsagePermDialog = false },
            containerColor = colors.surface,
            title = {
                Text("Allow Phone Usage Access", fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)
            },
            text = {
                Text(
                    text = "\"${detail.challenge.title}\" automatically reads your real combined screen time for the selected apps directly from your phone — no manual check-ins.\n\nTap Grant Permission below, enable Usage Access for DayMark, and come right back!",
                    color = colors.textSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showUsagePermDialog = false
                        SocialUsageTracker.openUsageAccessSettings(context)
                    }
                ) {
                    Text("Grant Permission", color = colors.accent, fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showUsagePermDialog = false }) {
                    Text("Not Now", color = colors.textSecondary)
                }
            }
        )
    }

    removeSubmissionTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { removeSubmissionTarget = null },
            containerColor = colors.surface,
            title = {
                Text("Remove Submission?", fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)
            },
            text = {
                Text(
                    text = "Remove ${target.displayName}'s check-in for today? Use this if they marked it done without actually doing the challenge. Points & ranks will recalculate immediately.",
                    color = colors.textSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !isLoading,
                    onClick = {
                        val uid = target.userId
                        val name = target.displayName
                        removeSubmissionTarget = null
                        onRemoveMemberSubmission(uid, name)
                    }
                ) {
                    Text("Remove Submission", color = colors.danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { removeSubmissionTarget = null }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    if (showDeleteDialog && detail != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = colors.surface,
            title = {
                Text(
                    if (isCreator) "Delete Challenge?" else "Leave Challenge?",
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.textPrimary
                )
            },
            text = {
                Text(
                    text = if (isCreator) {
                        "This will permanently delete \"${detail.challenge.title}\" for all participants and send them a notification. This cannot be undone."
                    } else {
                        "Leave \"${detail.challenge.title}\"? Your points and streak in this challenge will be removed."
                    },
                    color = colors.textSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !isLoading,
                    onClick = {
                        showDeleteDialog = false
                        onDeleteOrLeave(isCreator)
                    }
                ) {
                    Text(
                        if (isCreator) "Delete" else "Leave",
                        color = colors.danger,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun PodiumSection(leaderboard: List<LeaderboardEntryDto>, isEnded: Boolean) {
    val colors = LocalDayMarkColors.current
    val first = leaderboard.getOrNull(0)
    val second = leaderboard.getOrNull(1)
    val third = leaderboard.getOrNull(2)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(18.dp))
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        if (second != null) {
            PodiumSlot(entry = second, medal = "🥈", barHeight = 64, tint = Color(0xFFC0C0C0), modifier = Modifier.weight(1f))
        }
        if (first != null) {
            PodiumSlot(
                entry = first,
                medal = if (isEnded) "👑" else "🥇",
                barHeight = 88,
                tint = Color(0xFFFFD600),
                modifier = Modifier.weight(1f)
            )
        }
        if (third != null) {
            PodiumSlot(entry = third, medal = "🥉", barHeight = 52, tint = Color(0xFFCD7F32), modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun PodiumSlot(
    entry: LeaderboardEntryDto,
    medal: String,
    barHeight: Int,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalDayMarkColors.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(medal, fontSize = 22.sp)
        Spacer(Modifier.height(4.dp))
        Text(
            text = entry.displayName,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text("${entry.totalPoints} pts", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = tint)
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight.dp)
                .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                .background(tint.copy(alpha = 0.22f))
                .border(1.dp, tint.copy(alpha = 0.5f), RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.EmojiEvents, null, tint = tint, modifier = Modifier.size(22.dp))
        }
    }
}

private fun formatSuspendedUntilLocal(isoUtc: String?): String {
    if (isoUtc.isNullOrBlank()) return ""
    return runCatching {
        Instant.parse(isoUtc)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("MMM d, HH:mm"))
    }.getOrElse { isoUtc }
}
