package com.daymark.app.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daymark.app.data.remote.ChallengeSummaryDto
import com.daymark.app.ui.theme.HabitIcons
import com.daymark.app.ui.theme.LocalDayMarkColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChallengesScreen(
    active: List<ChallengeSummaryDto>,
    completed: List<ChallengeSummaryDto>,
    invites: List<ChallengeSummaryDto>,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onCreateChallenge: () -> Unit,
    onRespondInvite: (challengeId: Long, accept: Boolean) -> Unit,
    onOpenChallenge: (Long) -> Unit
) {
    val colors = LocalDayMarkColors.current

    LaunchedEffect(Unit) {
        onRefresh()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Challenges", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)
                Text(
                    "1st: 10 pts · 2nd: 7 · 3rd: 5 · 4th+: 2 · No Freezes",
                    fontSize = 11.sp,
                    color = colors.accent,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onRefresh) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = colors.accent)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = colors.textPrimary)
                    }
                }
                Button(
                    onClick = onCreateChallenge,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        PullToRefreshBox(
            isRefreshing = isLoading,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (invites.isNotEmpty()) {
                item {
                    Text("Challenge Invites (${invites.size})", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.accent)
                }
                items(invites, key = { "inv_${it.id}" }) { inv ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(inv.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = colors.textPrimary)
                            Text(
                                "By ${inv.creatorName} · ${inv.trackingType} · ${inv.durationType}",
                                fontSize = 12.sp,
                                color = colors.textSecondary
                            )
                        }
                        IconButton(onClick = { onRespondInvite(inv.id, true) }) {
                            Icon(Icons.Rounded.Check, contentDescription = "Accept", tint = colors.accent)
                        }
                        IconButton(onClick = { onRespondInvite(inv.id, false) }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Decline", tint = colors.danger)
                        }
                    }
                }
            }

            item {
                Text("Active Challenges (${active.size})", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.textSecondary)
            }

            if (active.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.surface)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Rounded.EmojiEvents, null, tint = colors.accent, modifier = Modifier.size(40.dp))
                        Spacer(Modifier.height(10.dp))
                        Text("No Active Challenges Yet", fontWeight = FontWeight.Bold, color = colors.textPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Start a Challenge Habit with friends and race for 1st place points every day!",
                            fontSize = 13.sp,
                            color = colors.textSecondary
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = onCreateChallenge,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Create Challenge", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                items(active, key = { "act_${it.id}" }) { c ->
                    ChallengeSummaryCard(challenge = c, onClick = { onOpenChallenge(c.id) })
                }
            }

            if (completed.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(6.dp))
                    Text("Completed Challenges (${completed.size})", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.textMuted)
                }
                items(completed, key = { "done_${it.id}" }) { c ->
                    ChallengeSummaryCard(challenge = c, onClick = { onOpenChallenge(c.id) })
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
        }
    }
}

@Composable
private fun ChallengeSummaryCard(
    challenge: ChallengeSummaryDto,
    onClick: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    val accent = Color(challenge.colorHex)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surface)
            .border(1.dp, if (challenge.todayCompleted) accent.copy(alpha = 0.55f) else colors.border, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(HabitIcons.resolve(challenge.iconKey), null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(challenge.title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = colors.textPrimary)
                Text(
                    "${challenge.memberCount} players · ${challenge.trackingType} · ${challenge.durationType}",
                    fontSize = 12.sp,
                    color = colors.textSecondary
                )
            }
            if (challenge.todayCompleted) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = "Done Today", tint = accent, modifier = Modifier.size(24.dp))
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surfaceElevated)
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (challenge.status == "COMPLETED") {
                    if (challenge.leaderPoints > 0) "👑 Winner: ${challenge.leaderName} (${challenge.leaderPoints} pts)"
                    else "Challenge ended · No check-ins"
                } else {
                    "Leader: ${challenge.leaderName} (${challenge.leaderPoints} pts)"
                },
                fontSize = 12.sp,
                color = colors.textSecondary
            )
            Text(
                text = "#${challenge.myRank} · ${challenge.myPoints} pts",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
                color = colors.accent
            )
        }
    }
}
