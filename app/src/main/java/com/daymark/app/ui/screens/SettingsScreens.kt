package com.daymark.app.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Reorder
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daymark.app.BuildConfig
import com.daymark.app.data.model.AppearanceMode
import com.daymark.app.data.model.AutoLockTimeout
import com.daymark.app.data.model.CategoryEntity
import com.daymark.app.data.model.DashboardLayout
import com.daymark.app.data.model.HabitEntity
import com.daymark.app.data.prefs.UserSettings
import com.daymark.app.security.AppLockManager
import com.daymark.app.ui.DayMarkUiState
import com.daymark.app.ui.components.DayMarkLogoMark
import com.daymark.app.ui.theme.DayMarkPalette
import com.daymark.app.ui.theme.HabitIcons
import com.daymark.app.ui.theme.LocalDayMarkColors
import com.daymark.app.ui.theme.contrastContentColor
import com.daymark.app.update.UpdateCheckState
import com.daymark.app.widget.ListHabitWidgetReceiver
import com.daymark.app.widget.MonthHabitWidgetReceiver
import com.daymark.app.widget.StreakHabitWidgetReceiver
import com.daymark.app.widget.ToggleHabitWidgetReceiver

@Composable
fun SettingsScreen(
    uiState: DayMarkUiState,
    updateState: UpdateCheckState,
    onBack: () -> Unit,
    onOpenShareProgress: () -> Unit,
    onOpenThemeSheet: () -> Unit,
    onOpenLayoutSheet: () -> Unit,
    onOpenWidgetsSheet: () -> Unit,
    onOpenGeneral: () -> Unit,
    onOpenRearrange: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenAppLock: () -> Unit,
    onBackupJson: () -> Unit,
    onRestoreJson: () -> Unit,
    onExportCsv: () -> Unit,
    onExportPdf: () -> Unit,
    onCheckUpdates: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    BackHandler { onBack() }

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
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // App Identity Header matching reference Screenshot_20261201_213616 (Original DayMark brand!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DayMarkLogoMark(size = 58.dp, accentColor = colors.accent)
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(
                        text = "DayMark",
                        style = MaterialTheme.typography.headlineLarge,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "Version ${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            }

            // Group 1: Share Progress
            SettingsGroupCard {
                SettingsRow(Icons.Rounded.Share, "Share Progress", onClick = onOpenShareProgress)
            }

            // Group 2: Appearance & Widgets
            SettingsGroupCard {
                SettingsRow(Icons.Rounded.Palette, "Theme", onClick = onOpenThemeSheet)
                SettingsDivider()
                SettingsRow(Icons.Rounded.GridView, "Layout", subtitle = uiState.settings.dashboardLayout.title, onClick = onOpenLayoutSheet)
                SettingsDivider()
                SettingsRow(Icons.Rounded.Widgets, "Widgets", onClick = onOpenWidgetsSheet)
            }

            // Group 3: Organization & General
            SettingsGroupCard {
                SettingsRow(Icons.Rounded.Settings, "General", onClick = onOpenGeneral)
                SettingsDivider()
                SettingsRow(Icons.Rounded.Reorder, "Rearrange", onClick = onOpenRearrange)
                SettingsDivider()
                SettingsRow(Icons.Rounded.Category, "Categories", subtitle = "${uiState.categories.size}", onClick = onOpenCategories)
                SettingsDivider()
                SettingsRow(Icons.Rounded.Archive, "Archive", subtitle = "${uiState.archivedHabits.size}", onClick = onOpenArchive)
            }

            // Group 4: Privacy & Security
            SettingsGroupCard {
                SettingsRow(
                    icon = Icons.Rounded.Lock,
                    title = "App Lock & Security",
                    subtitle = if (uiState.settings.appLockEnabled) "Enabled" else "Off",
                    onClick = onOpenAppLock
                )
            }

            // Group 5: Backup & Export (All 100% Free & Offline — supports JSON & .isar)
            SettingsGroupCard {
                SettingsRow(Icons.Rounded.Upload, "Export Data (JSON)", onClick = onBackupJson)
                SettingsDivider()
                SettingsRow(Icons.Rounded.Download, "Import Data (.json / .isar)", onClick = onRestoreJson)
                SettingsDivider()
                SettingsRow(Icons.Rounded.TableChart, "Export CSV", onClick = onExportCsv)
                SettingsDivider()
                SettingsRow(Icons.Rounded.PictureAsPdf, "Export PDF Report", onClick = onExportPdf)
            }

            // Group 6: Updates
            SettingsGroupCard {
                val updateSubtitle = when (updateState) {
                    is UpdateCheckState.Checking -> "Checking..."
                    is UpdateCheckState.Downloading -> "Downloading ${updateState.progressPercent}%"
                    is UpdateCheckState.ReadyToInstall -> "v${updateState.version} ready"
                    is UpdateCheckState.UpToDate -> "Up to date"
                    else -> null
                }
                SettingsRow(
                    icon = Icons.Rounded.SystemUpdate,
                    title = "Check for Updates",
                    subtitle = updateSubtitle,
                    onClick = onCheckUpdates
                )
            }

            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun SettingsGroupCard(content: @Composable () -> Unit) {
    val colors = LocalDayMarkColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(21.dp))
        Spacer(Modifier.width(16.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
        if (!subtitle.isNullOrBlank()) {
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            Spacer(Modifier.width(6.dp))
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun SettingsDivider() {
    val colors = LocalDayMarkColors.current
    HorizontalDivider(
        color = colors.border.copy(alpha = 0.55f),
        modifier = Modifier.padding(horizontal = 18.dp)
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ThemeBottomSheet(
    settings: UserSettings,
    onSelectColor: (Long) -> Unit,
    onSelectAppearance: (AppearanceMode) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.surface) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            Text(
                text = "Theme",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(20.dp))
            Text("Color", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            Spacer(Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                DayMarkPalette.AccentSwatches.forEach { hex ->
                    val c = Color(hex)
                    val selected = hex == settings.accentColorHex
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(c)
                            .border(if (selected) 2.5.dp else 0.dp, Color.White, CircleShape)
                            .clickable { onSelectColor(hex) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = null,
                                tint = contrastContentColor(c),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(22.dp))
            Text("Appearance", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                val options = listOf(
                    Triple(AppearanceMode.SYSTEM, "System", Icons.Rounded.WbTwilight),
                    Triple(AppearanceMode.LIGHT, "Light", Icons.Rounded.LightMode),
                    Triple(AppearanceMode.DARK, "Dark", Icons.Rounded.DarkMode)
                )
                options.forEach { (mode, label, icon) ->
                    val sel = settings.appearanceMode == mode
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (sel) colors.accent.copy(alpha = 0.14f) else colors.surfaceElevated)
                            .border(
                                width = if (sel) 1.5.dp else 1.dp,
                                color = if (sel) colors.accent else colors.border,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { onSelectAppearance(mode) }
                            .padding(vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            icon,
                            contentDescription = label,
                            tint = if (sel) colors.accent else colors.textSecondary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            label,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (sel) colors.textPrimary else colors.textSecondary
                        )
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LayoutBottomSheet(
    currentLayout: DashboardLayout,
    onSelectLayout: (DashboardLayout) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.surface) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Options",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            val icons = mapOf(
                DashboardLayout.GRID to Icons.Rounded.GridView,
                DashboardLayout.LIST to Icons.Rounded.ViewStream,
                DashboardLayout.AGENDA to Icons.Rounded.ViewAgenda
            )
            DashboardLayout.entries.forEach { layout ->
                val active = layout == currentLayout
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (active) colors.accent.copy(alpha = 0.14f) else colors.surfaceElevated)
                        .border(
                            width = if (active) 1.5.dp else 1.dp,
                            color = if (active) colors.accent else colors.border,
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable {
                            onSelectLayout(layout)
                            onDismiss()
                        }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = icons[layout] ?: Icons.Rounded.GridView,
                        contentDescription = null,
                        tint = if (active) colors.accent else colors.textSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(layout.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text(layout.subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    }
                    if (active) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.accent)
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetsGalleryBottomSheet(
    onDismiss: () -> Unit,
    onStatusMessage: (String) -> Unit
) {
    val colors = LocalDayMarkColors.current
    val context = LocalContext.current
    val pagerState = rememberPagerState(pageCount = { 4 })

    data class WidgetSlide(
        val title: String,
        val subtitle: String,
        val receiverClass: Class<*>
    )

    val slides = remember {
        listOf(
            WidgetSlide("Toggle Widget", "Mark your habits right from your home screen", ToggleHabitWidgetReceiver::class.java),
            WidgetSlide("Month Widget", "See your month at a glance and evaluate your habits", MonthHabitWidgetReceiver::class.java),
            WidgetSlide("Streak Widget", "Stay motivated by keeping track of your streaks", StreakHabitWidgetReceiver::class.java),
            WidgetSlide("List Widget", "Mark your habits as done without opening the app", ListHabitWidgetReceiver::class.java)
        )
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Color(0xFF1F1F1F)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth()) { page ->
                val slide = slides[page]
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    WidgetPreviewCard(page = page, accentColor = colors.accent)
                    Spacer(Modifier.height(24.dp))
                    Text(slide.title, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        slide.subtitle,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(0xFFBDBDBD),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(slides.size) { i ->
                    Box(
                        modifier = Modifier
                            .size(if (pagerState.currentPage == i) 9.dp else 7.dp)
                            .clip(CircleShape)
                            .background(if (pagerState.currentPage == i) colors.accent else Color(0xFF666666))
                    )
                }
            }
            Spacer(Modifier.height(24.dp))

            Button(
                onClick = {
                    val slide = slides[pagerState.currentPage]
                    val mgr = AppWidgetManager.getInstance(context)
                    if (mgr.isRequestPinAppWidgetSupported) {
                        val provider = ComponentName(context, slide.receiverClass)
                        mgr.requestPinAppWidget(provider, null, null)
                        onStatusMessage("Widget pin requested")
                    } else {
                        onStatusMessage("Long-press your Home Screen -> Widgets -> DayMark")
                    }
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                ),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Add Widget to Home Screen", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun WidgetPreviewCard(page: Int, accentColor: Color) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF0E0E0E),
        modifier = Modifier
            .width(if (page == 0) 170.dp else 270.dp)
            .border(1.dp, Color(0xFF2B2B2B), RoundedCornerShape(18.dp))
    ) {
        when (page) {
            0 -> Column(modifier = Modifier.padding(14.dp)) {
                Text("Morning Run", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("5", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = Color(0xFF448AFF), modifier = Modifier.size(15.dp))
                        }
                        Text("DAYS", color = Color(0xFF888888), fontSize = 9.sp)
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF448AFF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
            1 -> Column(modifier = Modifier.padding(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Workout", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("12 🔥", color = accentColor, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Spacer(Modifier.height(10.dp))
                repeat(4) { r ->
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.padding(vertical = 2.dp)) {
                        repeat(7) { c ->
                            val filled = (r * 7 + c) % 3 != 0
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (filled) accentColor else accentColor.copy(alpha = 0.18f))
                            )
                        }
                    }
                }
            }
            2 -> Column(modifier = Modifier.padding(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Code Daily", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("21 🔥", color = Color(0xFFEF5350), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Spacer(Modifier.height(10.dp))
                repeat(5) { r ->
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(vertical = 1.5.dp)) {
                        repeat(15) { c ->
                            val filled = (r + c * 2) % 3 != 0
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (filled) Color(0xFFEF5350) else Color(0xFF2B1B1B))
                            )
                        }
                    }
                }
            }
            else -> Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Today", color = Color(0xFF888888), fontSize = 11.sp)
                listOf(
                    Triple("Morning Hydration", accentColor, true),
                    Triple("Workout & Push-ups", Color(0xFFEF5350), true),
                    Triple("Deep Focus Reading", Color(0xFF29B6F6), false)
                ).forEach { (title, c, done) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.width(3.dp).height(18.dp).background(c))
                        Spacer(Modifier.width(8.dp))
                        Text(title, color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(if (done) c else Color.Transparent)
                                .border(1.dp, c, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = null,
                                tint = if (done) contrastContentColor(c) else c,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GeneralSettingsScreen(
    settings: UserSettings,
    onBack: () -> Unit,
    onWeekStartChange: (Int) -> Unit,
    onShowNoteChange: (Boolean) -> Unit,
    onConfettiChange: (Boolean) -> Unit,
    onSoundChange: (Boolean) -> Unit
) {
    val colors = LocalDayMarkColors.current
    BackHandler { onBack() }

    val weekLabel = when (settings.weekStartDay) {
        7 -> "Sunday"
        6 -> "Saturday"
        else -> "Monday"
    }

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
            Text("General Settings", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
        }

        Column(modifier = Modifier.padding(horizontal = 18.dp)) {
            GeneralBadgeRow(
                icon = Icons.Rounded.Language,
                label = "Language",
                badgeText = settings.languageLabel,
                onClick = {}
            )
            HorizontalDivider(color = colors.border.copy(alpha = 0.45f))
            GeneralBadgeRow(
                icon = Icons.Rounded.GridView,
                label = "Week start day",
                badgeText = weekLabel,
                onClick = {
                    val next = when (settings.weekStartDay) {
                        1 -> 7
                        7 -> 6
                        else -> 1
                    }
                    onWeekStartChange(next)
                }
            )
            HorizontalDivider(color = colors.border.copy(alpha = 0.45f))
            GeneralSwitchRow(Icons.Rounded.EditNote, "Show Add Note Button", settings.showAddNoteButton, onShowNoteChange)
            HorizontalDivider(color = colors.border.copy(alpha = 0.45f))
            GeneralSwitchRow(Icons.Rounded.Celebration, "Confetti Animation", settings.confettiEnabled, onConfettiChange)
            HorizontalDivider(color = colors.border.copy(alpha = 0.45f))
            GeneralSwitchRow(Icons.AutoMirrored.Rounded.VolumeUp, "Achievement Sound", settings.soundEnabled, onSoundChange)
        }
    }
}

@Composable
private fun GeneralBadgeRow(
    icon: ImageVector,
    label: String,
    badgeText: String,
    onClick: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Text(label, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(colors.accent)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(badgeText, color = colors.onAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }
}

@Composable
private fun GeneralSwitchRow(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalDayMarkColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Text(label, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onAccent,
                checkedTrackColor = colors.accent
            )
        )
    }
}

@Composable
fun CategoriesScreen(
    categories: List<CategoryEntity>,
    onBack: () -> Unit,
    onSaveCategory: (CategoryEntity) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit
) {
    val colors = LocalDayMarkColors.current
    var showAddDialog by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newColor by remember { mutableLongStateOf(colors.accent.value.toLong()) }

    BackHandler {
        if (showAddDialog) showAddDialog = false else onBack()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.textPrimary)
                }
            }

            // Centered Category icon + title matching Screenshot_20261201_213715
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Rounded.Category, contentDescription = null, tint = colors.accent, modifier = Modifier.size(48.dp))
                Spacer(Modifier.height(8.dp))
                Text("Categories", style = MaterialTheme.typography.headlineLarge, color = colors.textPrimary)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                categories.forEach { cat ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(Color(cat.colorHex))
                            )
                            Spacer(Modifier.width(14.dp))
                            Text(cat.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onDeleteCategory(cat) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete Category", tint = colors.textSecondary)
                            }
                        }
                    }
                }
            }
        }

        // Bottom-right bright yellow pill CTA matching Screenshot_20261201_213715
        Button(
            onClick = {
                newName = ""
                newColor = DayMarkPalette.AccentSwatches.first()
                showAddDialog = true
            },
            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .height(50.dp)
        ) {
            Text("Add Category", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = colors.surface,
            title = { Text("New Category", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        placeholder = { Text("Category Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DayMarkPalette.AccentSwatches.take(7).forEach { hex ->
                            val c = Color(hex)
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(if (newColor == hex) 2.dp else 0.dp, Color.White, CircleShape)
                                    .clickable { newColor = hex }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = newName.trim()
                        if (clean.isNotEmpty()) {
                            onSaveCategory(CategoryEntity(name = clean, colorHex = newColor, sortOrder = categories.size))
                            showAddDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
fun RearrangeHabitsScreen(
    habits: List<HabitEntity>,
    onBack: () -> Unit,
    onMove: (Int, Int) -> Unit
) {
    val colors = LocalDayMarkColors.current
    BackHandler { onBack() }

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
            Text("Rearrange Habits", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            habits.forEachIndexed { idx, habit ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(habit.colorHex).copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(HabitIcons.resolve(habit.iconKey), contentDescription = null, tint = Color(habit.colorHex), modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(habit.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onMove(idx, idx - 1) }, enabled = idx > 0) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move Up", tint = if (idx > 0) colors.textPrimary else colors.textMuted)
                        }
                        IconButton(onClick = { onMove(idx, idx + 1) }, enabled = idx < habits.lastIndex) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move Down", tint = if (idx < habits.lastIndex) colors.textPrimary else colors.textMuted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ArchiveScreen(
    archivedHabits: List<HabitEntity>,
    onBack: () -> Unit,
    onRestore: (Long) -> Unit,
    onDelete: (Long) -> Unit
) {
    val colors = LocalDayMarkColors.current
    BackHandler { onBack() }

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
            Text("Archived Habits", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
        }

        if (archivedHabits.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No archived habits", style = MaterialTheme.typography.bodyLarge, color = colors.textSecondary)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                archivedHabits.forEach { habit ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(habit.colorHex).copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(HabitIcons.resolve(habit.iconKey), contentDescription = null, tint = Color(habit.colorHex), modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(habit.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onRestore(habit.id) }) {
                                Icon(Icons.Rounded.Unarchive, contentDescription = "Restore", tint = colors.accent)
                            }
                            IconButton(onClick = { onDelete(habit.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = colors.danger)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AppLockSettingsScreen(
    settings: UserSettings,
    onBack: () -> Unit,
    onToggleAppLock: (Boolean) -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onSavePin: (String) -> Unit,
    onClearPin: () -> Unit,
    onSelectAutoLock: (AutoLockTimeout) -> Unit
) {
    val colors = LocalDayMarkColors.current
    val context = LocalContext.current
    val biometricSupported = remember(context) { AppLockManager.canUseBiometrics(context) }
    var showPinDialog by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var pinConfirm by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    BackHandler {
        if (showPinDialog) showPinDialog = false else onBack()
    }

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
            Text("App Lock & Security", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SettingsGroupCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = colors.accent)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Enable App Lock", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text(
                            "Protect your habits with Face Unlock, Fingerprint, or PIN",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                    Switch(
                        checked = settings.appLockEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled && !biometricSupported && !settings.hasPin) {
                                showPinDialog = true
                            } else {
                                onToggleAppLock(enabled)
                            }
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = colors.onAccent, checkedTrackColor = colors.accent)
                    )
                }
            }

            SettingsGroupCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = colors.textSecondary)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Face Unlock & Fingerprint", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text(
                            if (biometricSupported) "Supports Face Unlock & Fingerprint (Strong + Weak)"
                            else "No biometric enrolled on this device — use 4-digit PIN",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                    Switch(
                        checked = settings.biometricEnabled && biometricSupported,
                        enabled = biometricSupported,
                        onCheckedChange = onToggleBiometric,
                        colors = SwitchDefaults.colors(checkedThumbColor = colors.onAccent, checkedTrackColor = colors.accent)
                    )
                }
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Rounded.Description,
                    title = if (settings.hasPin) "Change 4-Digit PIN" else "Set 4-Digit PIN Fallback",
                    subtitle = if (settings.hasPin) "Active" else "Optional",
                    onClick = {
                        pinInput = ""
                        pinConfirm = ""
                        pinError = null
                        showPinDialog = true
                    }
                )
                if (settings.hasPin && biometricSupported) {
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Rounded.Restore,
                        title = "Remove PIN (Biometric Standalone)",
                        onClick = onClearPin
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Auto-Lock When Leaving App", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(8.dp))
                    AutoLockTimeout.entries.forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectAutoLock(option) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.autoLockTimeout == option,
                                onClick = { onSelectAutoLock(option) },
                                colors = RadioButtonDefaults.colors(selectedColor = colors.accent)
                            )
                            Text(option.label, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                        }
                    }
                }
            }
        }
    }

    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            containerColor = colors.surface,
            title = { Text("Set 4-Digit PIN", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it.filter(Char::isDigit).take(4); pinError = null },
                        label = { Text("Enter 4-digit PIN") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = pinConfirm,
                        onValueChange = { pinConfirm = it.filter(Char::isDigit).take(4); pinError = null },
                        label = { Text("Confirm 4-digit PIN") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                    if (pinError != null) {
                        Text(pinError!!, color = colors.danger, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            pinInput.length != 4 -> pinError = "PIN must be exactly 4 digits"
                            pinInput != pinConfirm -> pinError = "PINs do not match"
                            else -> {
                                onSavePin(pinInput)
                                onToggleAppLock(true)
                                showPinDialog = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) {
                    Text("Save PIN", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}
