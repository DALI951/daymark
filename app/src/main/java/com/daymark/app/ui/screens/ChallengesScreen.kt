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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.daymark.app.data.remote.ChallengeAwardDto
import com.daymark.app.data.remote.ChallengeSummaryDto
import com.daymark.app.data.remote.MonthlySpecialDto
import com.daymark.app.ui.theme.HabitIcons
import com.daymark.app.ui.theme.LocalDayMarkColors
import com.daymark.app.usage.SocialUsageTracker

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChallengesScreen(
    active: List<ChallengeSummaryDto>,
    completed: List<ChallengeSummaryDto>,
    invites: List<ChallengeSummaryDto>,
    monthlySpecial: MonthlySpecialDto?,
    specialModes: List<MonthlySpecialDto>,
    myAwards: List<ChallengeAwardDto>,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onCreateChallenge: () -> Unit,
    onLaunchMonthlySpecial: (MonthlySpecialDto) -> Unit,
    onJoinByCode: (String) -> Unit,
    onRespondInvite: (challengeId: Long, accept: Boolean) -> Unit,
    onOpenChallenge: (Long) -> Unit
) {
    val colors = LocalDayMarkColors.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showJoinDialog by remember { mutableStateOf(false) }
    var joinCodeInput by remember { mutableStateOf("") }
    var hasUsagePermission by remember { mutableStateOf(SocialUsageTracker.hasUsageAccessPermission(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasUsagePermission = SocialUsageTracker.hasUsageAccessPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val hasActiveUsageChallenge = remember(active) {
        active.any {
            it.trackingType.equals("APP_USAGE", ignoreCase = true) ||
                it.verificationSource.equals("APP_USAGE", ignoreCase = true)
        }
    }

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
                text = "Speed · Most Wins · Least Wins · AI Adaptive · Phone Verified",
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
                if (hasActiveUsageChallenge && !hasUsagePermission) {
                    item(key = "usage_permission_banner") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFFFF4081).copy(alpha = 0.14f))
                                .border(1.2.dp, Color(0xFFFF4081).copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                                .clickable { SocialUsageTracker.openUsageAccessSettings(context) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.PhoneAndroid, null, tint = Color(0xFFFF4081), modifier = Modifier.size(22.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Phone Usage Access Needed",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "Grant Usage Access so your Phone Usage challenges sync automatically.",
                                    fontSize = 11.sp,
                                    color = colors.textSecondary
                                )
                            }
                            Text(
                                text = "Grant",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                                color = Color(0xFFFF4081)
                            )
                        }
                    }
                }

                // Permanent Special Challenge Modes Library (new mode added each month & kept permanently)
                val permanentModes = specialModes.ifEmpty {
                    listOf(monthlySpecial ?: defaultLocalMonthlySpecial())
                }
                item(key = "special_modes_header") {
                    Text(
                        text = "Special Challenge Modes · Permanent Library",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.accent
                    )
                }
                items(permanentModes, key = { "special_${it.specialKey}" }) { special ->
                    MonthlySpecialSpotlightCard(
                        special = special,
                        onLaunch = { onLaunchMonthlySpecial(special) }
                    )
                }

                // My Earned Trophies Shelf (Weekly & Final Challenge Winners)
                if (myAwards.isNotEmpty()) {
                    item(key = "my_awards_shelf") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "My Trophies (${myAwards.size})",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.accent
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(myAwards.take(10), key = { "aw_${it.id}" }) { award ->
                                    val medal = when (award.rankPosition) {
                                        1 -> "🏆"
                                        2 -> "🥈"
                                        else -> "🥉"
                                    }
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(colors.surface)
                                            .border(1.dp, colors.accent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                            .clickable {
                                                val text = "$medal Won #${award.rankPosition} in \"${award.challengeTitle}\" (${award.periodKey}) with ${award.points} pts on DayMark! 🔥"
                                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, text)
                                                }
                                                context.startActivity(Intent.createChooser(sendIntent, "Share DayMark Trophy"))
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(medal, fontSize = 20.sp)
                                        Spacer(Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = award.challengeTitle,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${award.periodKey} · ${award.points} pts · Tap to share",
                                                fontSize = 10.sp,
                                                color = colors.textSecondary
                                            )
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Icon(Icons.Rounded.Share, null, tint = colors.accent, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }
                }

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
                                    text = "By ${inv.creatorName} · ${scoringShortLabel(inv.scoringMode)} · ${inv.durationType}",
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
                                "Start any custom habit with AI or try this month's Social Media Detox challenge with friends!",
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
                                Text("Create Any Challenge", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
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
private fun MonthlySpecialSpotlightCard(
    special: MonthlySpecialDto,
    onLaunch: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    val spotlightAccent = Color(special.colorHex)
    val gradient = Brush.linearGradient(
        colors = listOf(
            spotlightAccent.copy(alpha = 0.22f),
            Color(0xFF181224),
            colors.surface
        )
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(gradient)
            .border(1.5.dp, spotlightAccent.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(spotlightAccent.copy(alpha = 0.22f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = spotlightAccent, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "${special.badge}${if (special.monthLabel.isNotBlank()) " · ${special.monthLabel.uppercase()}" else ""}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp,
                    color = spotlightAccent
                )
            }
            Icon(
                imageVector = Icons.Rounded.VerifiedUser,
                contentDescription = "Phone Verified",
                tint = spotlightAccent,
                modifier = Modifier.size(18.dp)
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(spotlightAccent.copy(alpha = 0.24f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(HabitIcons.resolve(special.iconKey), null, tint = spotlightAccent, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = special.title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = special.subtitle,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = spotlightAccent
                )
            }
        }

        Text(
            text = special.description.ifBlank {
                "Tracks your real Instagram & TikTok time from your phone. Stay under the cap to check in — least hours wins the most points!"
            },
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = colors.textSecondary
        )

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            SpecialPill("📱 Auto Phone Data", spotlightAccent)
            SpecialPill("🌙 Counted at 00:00", colors.accent)
            SpecialPill("🏆 Under Cap Wins", Color(0xFF81C784))
        }

        Button(
            onClick = onLaunch,
            colors = ButtonDefaults.buttonColors(containerColor = spotlightAccent, contentColor = Color.White),
            shape = RoundedCornerShape(13.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
        ) {
            Text(
                text = "Start ${special.title} with Friends",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SpecialPill(label: String, tint: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(tint.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = tint, maxLines = 1, softWrap = false)
    }
}

private fun defaultLocalMonthlySpecial(): MonthlySpecialDto = MonthlySpecialDto(
    specialKey = "SOCIAL_MEDIA_DETOX",
    specialMonth = "2026-12",
    monthLabel = "Permanent Mode",
    badge = "NEW SPECIAL MODE",
    isPermanent = true,
    title = "Social Media Detox",
    subtitle = "Combined Apps Limit · Auto-Counted at Midnight",
    description = "Reads all selected apps combined (Instagram, TikTok & more) straight from your phone. Stay strictly under the daily limit — no manual check-in! Winners are counted automatically at midnight (00:00), and lowest time earns the most points.",
    habitType = "QUIT",
    trackingType = "APP_USAGE",
    scoringMode = "LEAST_WINS",
    verificationSource = "APP_USAGE",
    defaultMaxAllowedMinutes = 60,
    trackedPackages = SocialUsageTracker.DEFAULT_SOCIAL_PACKAGES,
    trackedAppNames = listOf("Instagram", "TikTok"),
    iconKey = "phone",
    colorHex = 0xFFFF4081L,
    durationType = "ONGOING",
    defaultDurationDays = 30,
    resetCadence = "WEEKLY"
)

private fun scoringShortLabel(mode: String): String = when (mode.uppercase()) {
    "MOST_WINS" -> "Most Wins"
    "LEAST_WINS" -> "Least Wins"
    else -> "Speed Race"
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = challenge.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!challenge.specialKey.isNullOrBlank()) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(accent.copy(alpha = 0.2f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("SPECIAL", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = accent)
                        }
                    }
                }
                val tags = buildList {
                    add("${challenge.memberCount} players")
                    add(scoringShortLabel(challenge.scoringMode))
                    if (challenge.trackingType.equals("APP_USAGE", ignoreCase = true)) {
                        add("📱 Verified")
                    }
                    if (challenge.resetCadence.equals("WEEKLY", ignoreCase = true)) {
                        add("Weekly Reset")
                    } else if (challenge.checkinOpenMinute != null) {
                        add(challenge.checkinWindowLabel)
                    }
                }
                Text(
                    text = tags.joinToString(" · "),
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
