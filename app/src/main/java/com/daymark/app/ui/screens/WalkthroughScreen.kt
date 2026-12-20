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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daymark.app.ui.components.bouncyClick
import com.daymark.app.ui.components.stagedReveal
import com.daymark.app.ui.theme.LocalDayMarkColors
import kotlinx.coroutines.launch

@Composable
fun WalkthroughScreen(
    onAllowNotifications: () -> Unit,
    onCreateFirstHabit: () -> Unit,
    onBrowseTemplates: () -> Unit,
    onFinish: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    val pagerState = rememberPagerState(pageCount = { 5 })
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Welcome to DayMark",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = colors.accent
            )
            TextButton(onClick = onFinish) {
                Text("Skip", color = colors.textSecondary, fontWeight = FontWeight.SemiBold)
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f)
        ) { page ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                WalkthroughVisualPreview(page = page, accent = colors.accent)
                Spacer(Modifier.height(28.dp))
                val (title, desc) = when (page) {
                    0 -> "Track Your Way" to "Switch between Grid heatmaps, List matrix, or Agenda view — with Tick, Count, Focus Timer, and Checklist habits."
                    1 -> "Smart Scheduling" to "Weekly, Monthly, and X-days/period habits automatically appear only on the days they are due, keeping Today clutter-free."
                    2 -> "Friends & Speed Challenges" to "Share only the habits you choose with each friend, and race in daily Challenge Habits for 1st-place points and the live podium."
                    3 -> "Never Lose Momentum" to "Built-in Focus Timer, earnable Streak Freeze shields, escalating exact reminders, Daily Routines, and 4 native Home Screen widgets."
                    else -> "Private, Fast & Yours" to "Personal daily notes never leave your phone. Protect with Biometric App Lock, export JSON/CSV/PDF backups anytime, zero paywalls."
                }
                Text(
                    text = title,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.stagedReveal(0)
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = desc,
                    fontSize = 14.sp,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp,
                    modifier = Modifier.padding(horizontal = 8.dp).stagedReveal(1)
                )

                if (page == 4) {
                    Spacer(Modifier.height(22.dp))
                    OutlinedButton(
                        onClick = onAllowNotifications,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Allow Notifications", color = colors.textPrimary, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onBrowseTemplates,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, null, tint = colors.accent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Templates", color = colors.textPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                        Button(
                            onClick = onCreateFirstHabit,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text("First Habit", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Page indicator dots
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(5) { idx ->
                val active = pagerState.currentPage == idx
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .height(8.dp)
                        .width(if (active) 24.dp else 8.dp)
                        .clip(CircleShape)
                        .background(if (active) colors.accent else colors.border)
                )
            }
        }

        // Thumb-zone Fitts's Law CTA
        if (pagerState.currentPage < 4) {
            Button(
                onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } },
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
            ) {
                Text("Next", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            }
        } else {
            Button(
                onClick = onFinish,
                colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceElevated, contentColor = colors.textPrimary),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
            ) {
                Text("Enter DayMark", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun WalkthroughVisualPreview(page: Int, accent: Color) {
    val colors = LocalDayMarkColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(colors.surface)
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        when (page) {
            0 -> Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Morning Workout", fontWeight = FontWeight.Bold, color = colors.textPrimary)
                    Box(Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(accent), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Check, null, tint = colors.onAccent, modifier = Modifier.size(16.dp))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(1, 1, 0, 1, 1, 1, 1, 1, 0, 1, 1, 1).forEach { on ->
                        Box(Modifier.weight(1f).height(16.dp).clip(RoundedCornerShape(4.dp)).background(if (on == 1) accent else colors.surfaceElevated))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Tick", "Count", "Timer", "Checklist").forEach { tag ->
                        Box(Modifier.clip(RoundedCornerShape(8.dp)).background(colors.surfaceElevated).padding(horizontal = 8.dp, vertical = 4.dp)) {
                            Text(tag, fontSize = 11.sp, color = accent, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            1 -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.CalendarMonth, null, tint = accent, modifier = Modifier.size(44.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("M" to true, "T" to false, "W" to true, "T" to false, "F" to true, "S" to false, "S" to false).forEach { (d, active) ->
                        Box(
                            Modifier.size(34.dp).clip(CircleShape).background(if (active) accent else colors.surfaceElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(d, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = if (active) colors.onAccent else colors.textSecondary)
                        }
                    }
                }
                Text("Off-days stay hidden until due", fontSize = 12.sp, color = colors.textSecondary)
            }
            2 -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.EmojiEvents, null, tint = accent, modifier = Modifier.size(44.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                    Box(Modifier.width(64.dp).height(44.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFFC0C0C0).copy(alpha = 0.25f)), contentAlignment = Alignment.Center) {
                        Text("🥈 7pt", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                    }
                    Box(Modifier.width(72.dp).height(64.dp).clip(RoundedCornerShape(10.dp)).background(accent.copy(alpha = 0.28f)).border(1.dp, accent, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                        Text("👑 10pt", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = accent)
                    }
                    Box(Modifier.width(64.dp).height(36.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFFCD7F32).copy(alpha = 0.25f)), contentAlignment = Alignment.Center) {
                        Text("🥉 5pt", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                    }
                }
            }
            3 -> Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                listOf(
                    Triple(Icons.Rounded.Timer, "Focus", accent),
                    Triple(Icons.Rounded.AcUnit, "Freeze", Color(0xFF4FC3F7)),
                    Triple(Icons.Rounded.NotificationsActive, "Alerts", Color(0xFFF472B6))
                ).forEach { (ic, lbl, tint) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(54.dp).clip(RoundedCornerShape(16.dp)).background(tint.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                            Icon(ic, null, tint = tint, modifier = Modifier.size(28.dp))
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(lbl, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                    }
                }
            }
            else -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(60.dp).clip(CircleShape).background(accent.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Lock, null, tint = accent, modifier = Modifier.size(30.dp))
                }
                Text("100% On-Device Notes", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = colors.textPrimary)
                Text("No Ads · No Paywalls · Instant Export", fontSize = 12.sp, color = colors.textSecondary)
                Text("Have an idea? Tap 💡 anytime to vote on our Public Roadmap!", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = accent)
            }
        }
    }
}
