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
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daymark.app.data.model.HabitLogEntity
import com.daymark.app.data.model.TrackingType
import com.daymark.app.data.remote.ChallengeDetailResponse
import com.daymark.app.data.remote.ChallengeProgressRequest
import com.daymark.app.data.remote.FriendItemDto
import com.daymark.app.data.remote.LeaderboardEntryDto
import com.daymark.app.data.remote.UpdateChallengeRequest
import com.daymark.app.ui.theme.LocalDayMarkColors
import kotlinx.serialization.json.Json
import java.time.Instant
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
                    Text(
                        text = "${c.habitType} · ${c.trackingType} · ${c.durationType} · No Freezes",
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
                            text = if (isEnded) "Challenge Finished" else "Today's Check-In",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (myProg?.todayCompleted == true && myProg.todayRank != null) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "#${myProg.todayRank} (+${myProg.todayPoints} pts)",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                color = accent,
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

                        val trackType = TrackingType.entries.firstOrNull { it.name == challenge.trackingType } ?: TrackingType.TICK
                        when (trackType) {
                            TrackingType.TICK -> {
                                val done = myProg?.todayCompleted == true
                                Button(
                                    onClick = {
                                        if (done) onUncheckToday()
                                        else onSubmitProgress(ChallengeProgressRequest(epochDay = todayEpoch, completedCount = 1, isCompleted = true))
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

                            TrackingType.COUNT -> {
                                val cur = myProg?.todayCount ?: 0
                                val target = challenge.targetCount.coerceAtLeast(1)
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
                                                    isCompleted = next >= target
                                                )
                                            )
                                        },
                                        enabled = canCheckIn && cur > 0
                                    ) {
                                        Icon(Icons.Rounded.Remove, null, tint = if (canCheckIn && cur > 0) colors.textPrimary else colors.textMuted)
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("$cur / $target ${challenge.countUnit}", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)
                                        Text("Reach $target to lock your speed rank", fontSize = 11.sp, color = colors.textSecondary)
                                    }
                                    IconButton(
                                        onClick = {
                                            val next = cur + 1
                                            onSubmitProgress(
                                                ChallengeProgressRequest(
                                                    epochDay = todayEpoch,
                                                    completedCount = next,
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

                            TrackingType.TIMER -> {
                                val targetMins = challenge.timerTargetMinutes.coerceAtLeast(1)
                                val done = myProg?.todayCompleted == true
                                Button(
                                    onClick = {
                                        if (done) onUncheckToday()
                                        else onSubmitProgress(
                                            ChallengeProgressRequest(
                                                epochDay = todayEpoch,
                                                timerSecondsSpent = targetMins * 60,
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

                            TrackingType.CHECKLIST -> {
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

            // Today's Speed Race
            item {
                Text("Today's Speed Race", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = colors.textPrimary)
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
                        Text("Nobody has checked in yet today — be 1st for +10 pts!", color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            } else {
                items(detail.todayRace, key = { "race_${it.userId}" }) { entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surface)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when (entry.todayRank) {
                                1 -> "🥇"
                                2 -> "🥈"
                                3 -> "🥉"
                                else -> "#${entry.todayRank}"
                            },
                            fontSize = 18.sp,
                            modifier = Modifier.width(34.dp)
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
                                text = "@${entry.username.orEmpty()}",
                                fontSize = 11.sp,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text("+${entry.todayPoints} pts", fontWeight = FontWeight.ExtraBold, color = accent, maxLines = 1, softWrap = false)
                    }
                }
            }

            // Full Leaderboard
            item {
                Spacer(Modifier.height(4.dp))
                Text("Full Leaderboard", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = colors.textPrimary)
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
