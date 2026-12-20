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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
    onJoinByCode: (String) -> Unit,
    onRespondInvite: (challengeId: Long, accept: Boolean) -> Unit,
    onOpenChallenge: (Long) -> Unit
) {
    val colors = LocalDayMarkColors.current
    var showJoinDialog by remember { mutableStateOf(false) }
    var joinCodeInput by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        onRefresh()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Challenges",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                OutlinedButton(
                    onClick = { joinCodeInput = ""; showJoinDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier.heightIn(min = 40.dp)
                ) {
                    Icon(Icons.Rounded.Link, null, tint = colors.accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Join", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = colors.textPrimary, maxLines = 1, softWrap = false)
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = onCreateChallenge,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.heightIn(min = 40.dp)
                ) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "New",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            Text(
                text = "1st: 10 pts · 2nd: 7 · 3rd: 5 · 4th+: 2 · No Freezes",
                fontSize = 11.sp,
                color = colors.accent,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2
            )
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
                            Text(
                                text = inv.title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "By ${inv.creatorName} · ${inv.trackingType} · ${inv.durationType}",
                                fontSize = 12.sp,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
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
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = onCreateChallenge,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                            modifier = Modifier.heightIn(min = 44.dp)
                        ) {
                            Text("Create Challenge", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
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

    if (showJoinDialog) {
        AlertDialog(
            onDismissRequest = { showJoinDialog = false },
            containerColor = colors.surface,
            title = { Text("Join Challenge by Code", fontWeight = FontWeight.ExtraBold, color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Paste an 8-character challenge code or invite link from a friend.",
                        fontSize = 13.sp,
                        color = colors.textSecondary
                    )
                    OutlinedTextField(
                        value = joinCodeInput,
                        onValueChange = { joinCodeInput = it },
                        placeholder = { Text("e.g. A7K9P2QX") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accent,
                            unfocusedBorderColor = colors.border,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = joinCodeInput.trim().length >= 4 && !isLoading,
                    onClick = {
                        val code = joinCodeInput.trim()
                        showJoinDialog = false
                        onJoinByCode(code)
                    }
                ) {
                    Text("Join", color = colors.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showJoinDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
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
                Text(
                    text = challenge.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val windowSuffix = if (challenge.checkinOpenMinute != null) " · ${challenge.checkinWindowLabel}" else ""
                Text(
                    text = "${challenge.memberCount} players · ${challenge.trackingType} · ${challenge.durationType}$windowSuffix",
                    fontSize = 12.sp,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (challenge.todayCompleted) {
                Spacer(Modifier.width(8.dp))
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
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "#${challenge.myRank} · ${challenge.myPoints} pts",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
                color = colors.accent,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
