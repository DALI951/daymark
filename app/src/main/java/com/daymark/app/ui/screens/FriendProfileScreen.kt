package com.daymark.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daymark.app.data.remote.FriendProfileResponse
import com.daymark.app.data.remote.FriendSharedHabitDto
import com.daymark.app.data.remote.HabitPrivacyItemDto
import com.daymark.app.ui.components.DayMarkSwitch
import com.daymark.app.ui.theme.HabitIcons
import com.daymark.app.ui.theme.LocalDayMarkColors
import java.time.LocalDate
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FriendProfileScreen(
    friendUserId: Long,
    profile: FriendProfileResponse?,
    privacyItems: List<HabitPrivacyItemDto>,
    isLoading: Boolean,
    onLoad: () -> Unit,
    onToggleHabitVisibility: (habitId: Long, canView: Boolean) -> Unit,
    onSetAllVisibility: (shareAll: Boolean) -> Unit,
    onUnfriend: () -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    var showUnfriendDialog by remember { mutableStateOf(false) }

    LaunchedEffect(friendUserId) {
        onLoad()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Top bar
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
                    text = profile?.friend?.displayName ?: "Friend Profile",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                profile?.friend?.username?.let {
                    Text(
                        text = "@$it",
                        fontSize = 12.sp,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = { showUnfriendDialog = true }) {
                Icon(Icons.Rounded.PersonRemove, contentDescription = "Unfriend", tint = colors.danger)
            }
        }

        if (isLoading && profile == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = colors.accent)
            }
            return
        }

        PullToRefreshBox(
            isRefreshing = isLoading,
            onRefresh = onLoad,
            modifier = Modifier.fillMaxSize()
        ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val friendAwards = profile?.awards.orEmpty()
            if (friendAwards.isNotEmpty()) {
                item {
                    Text(
                        text = "Challenge Trophies (${friendAwards.size})",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.accent
                    )
                }
                items(friendAwards.take(6), key = { "faw_${it.id}" }) { aw ->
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
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(medal, fontSize = 18.sp)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(aw.challengeTitle, fontWeight = FontWeight.Bold, color = colors.textPrimary, fontSize = 14.sp)
                            Text("${aw.periodKey} · #${aw.rankPosition} · ${aw.points} pts", fontSize = 11.sp, color = colors.textSecondary)
                        }
                    }
                }
            }

            // Section 1: Friend's shared habits
            item {
                Text(
                    text = "Shared Habits (${profile?.sharedHabits?.size ?: 0})",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
            }

            val shared = profile?.sharedHabits.orEmpty()
            if (shared.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surface)
                            .padding(18.dp)
                    ) {
                        Text(
                            text = "${profile?.friend?.displayName ?: "This friend"} hasn't shared any personal habits with you yet.",
                            color = colors.textSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                items(shared, key = { "sh_${it.habitId}" }) { habit ->
                    FriendSharedHabitCard(habit = habit)
                }
            }

            // Section 2: Per-Friend Privacy Controls (What THIS friend can see from ME)
            item {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Security, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "What They Can See From You",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "New habits are private by default. Personal daily notes are NEVER shared.",
                    fontSize = 12.sp,
                    color = colors.textSecondary
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onSetAllVisibility(true) },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 42.dp)
                    ) {
                        Text("Share All", fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = { onSetAllVisibility(false) },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceElevated, contentColor = colors.textPrimary),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 42.dp)
                    ) {
                        Text("Hide All", fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, softWrap = false)
                    }
                }
            }

            if (privacyItems.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surface)
                            .padding(16.dp)
                    ) {
                        Text("Create a habit first to manage visibility.", color = colors.textSecondary, fontSize = 13.sp)
                    }
                }
            } else {
                items(privacyItems, key = { "priv_${it.habitId}" }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(item.colorHex).copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                HabitIcons.resolve(item.iconKey),
                                contentDescription = null,
                                tint = Color(item.colorHex),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = item.title,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        DayMarkSwitch(
                            checked = item.canView,
                            onCheckedChange = { onToggleHabitVisibility(item.habitId, it) }
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
        }
    }

    if (showUnfriendDialog) {
        AlertDialog(
            onDismissRequest = { showUnfriendDialog = false },
            containerColor = colors.surface,
            title = { Text("Remove Friend?", color = colors.textPrimary) },
            text = {
                Text(
                    "Removing this friend immediately revokes all shared habit visibility in both directions.",
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { showUnfriendDialog = false; onUnfriend() }) {
                    Text("Remove", color = colors.danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showUnfriendDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun FriendSharedHabitCard(habit: FriendSharedHabitDto) {
    val colors = LocalDayMarkColors.current
    val accent = Color(habit.colorHex)
    val freezeCyan = Color(0xFF4FC3F7)
    val todayEpoch = LocalDate.now().toEpochDay()
    val logMap = remember(habit.recentLogs) { habit.recentLogs.associateBy { it.epochDay } }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(accent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(HabitIcons.resolve(habit.iconKey), null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = habit.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Best: ${habit.bestStreak}d · Rate: ${(habit.completionRate * 100).roundToInt()}% · Total: ${habit.totalCompleted}",
                    fontSize = 11.sp,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Rounded.LocalFireDepartment, null, tint = accent, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(3.dp))
                Text("${habit.currentStreak}d", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = accent)
            }
        }

        Spacer(Modifier.height(10.dp))

        // 14-day recent completion heatmap strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            for (offset in 13 downTo 0) {
                val ed = todayEpoch - offset
                val log = logMap[ed]
                val cellColor = when {
                    log?.isCompleted == true -> accent
                    log?.isFrozen == true -> freezeCyan
                    else -> colors.surfaceElevated
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(cellColor)
                )
            }
        }
    }
}
