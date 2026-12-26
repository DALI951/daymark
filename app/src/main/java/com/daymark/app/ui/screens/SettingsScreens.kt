package com.daymark.app.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.daymark.app.reminders.HabitReminderScheduler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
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
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.AccessAlarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Reorder
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewStream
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daymark.app.BuildConfig
import com.daymark.app.data.model.AppearanceMode
import com.daymark.app.data.model.AutoLockTimeout
import com.daymark.app.data.model.CategoryEntity
import com.daymark.app.data.model.DashboardLayout
import com.daymark.app.data.model.HabitEntity
import com.daymark.app.data.model.NotificationStyle
import com.daymark.app.data.model.ThemeAtmosphere
import com.daymark.app.data.prefs.UserSettings
import com.daymark.app.data.remote.UserDto
import com.daymark.app.security.AppLockManager
import com.daymark.app.ui.DayMarkUiState
import com.daymark.app.ui.components.CategoriesGeometricIcon
import com.daymark.app.ui.components.DayMarkLogoMark
import com.daymark.app.ui.components.DayMarkSwitch
import com.daymark.app.ui.theme.DayMarkPalette
import com.daymark.app.ui.theme.HabitIcons
import com.daymark.app.ui.theme.LocalDayMarkColors
import com.daymark.app.ui.theme.contrastContentColor
import com.daymark.app.update.UpdateCheckState
import com.daymark.app.widget.ListHabitWidgetReceiver
import com.daymark.app.widget.MonthHabitWidgetReceiver
import com.daymark.app.widget.StreakHabitWidgetReceiver
import com.daymark.app.widget.ToggleHabitWidgetReceiver

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: DayMarkUiState,
    currentUser: UserDto?,
    updateState: UpdateCheckState,
    onBack: () -> Unit,
    onChangeNotificationStyle: (NotificationStyle) -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    onOpenShareProgress: () -> Unit,
    onOpenWrapped: () -> Unit = {},
    onOpenMasteryVault: () -> Unit = {},
    onOpenGuideHub: () -> Unit = {},
    onOpenFeedbackRoadmap: () -> Unit = {},
    onOpenThemeSheet: () -> Unit,
    onOpenLayoutSheet: () -> Unit,
    onOpenWidgetsSheet: () -> Unit,
    onOpenGeneral: () -> Unit,
    onOpenRearrange: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenAppLock: () -> Unit,
    onSaveJsonBackup: () -> Unit,
    onShareJsonBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onShareCsv: () -> Unit,
    onSharePdf: () -> Unit,
    onCheckUpdates: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    val context = LocalContext.current
    var showExportSheet by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }

    BackHandler {
        if (showExportSheet) showExportSheet = false else onBack()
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
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Centered App Identity Header matching Screenshot_20261201_213616
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DayMarkLogoMark(size = 62.dp, accentColor = colors.accent)
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(
                        text = "DayMark",
                        fontSize = 30.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "Version ${BuildConfig.VERSION_NAME}",
                        fontSize = 13.sp,
                        color = colors.textSecondary
                    )
                }
            }

            // Group 0: Account & Notification Persona (Women vs Men)
            if (currentUser != null) {
                SettingsGroupCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "${currentUser.displayName} (@${currentUser.username.orEmpty()})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "${currentUser.email} · Friend Code: ${currentUser.friendCode}",
                            fontSize = 12.sp,
                            color = colors.textSecondary
                        )
                        Text(
                            text = "Gender",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textSecondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf(
                                NotificationStyle.FEMALE to "Woman",
                                NotificationStyle.MALE to "Man"
                            ).forEach { (style, label) ->
                                val active = uiState.settings.notificationStyle == style
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) colors.accent else colors.surfaceElevated)
                                        .clickable { onChangeNotificationStyle(style) }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = if (active) colors.onAccent else colors.textPrimary
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            TextButton(onClick = onSyncNow, modifier = Modifier.weight(1f)) {
                                Text("Sync Now", color = colors.accent, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            }
                            TextButton(onClick = onSignOut, modifier = Modifier.weight(1f)) {
                                Text("Sign Out", color = colors.danger, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }

            // Group 1: Share, Wrapped, Guide & Feedback
            SettingsGroupCard {
                SettingsRow(Icons.Rounded.Share, "Share Progress", onClick = onOpenShareProgress)
                SettingsDivider()
                SettingsRow(Icons.Rounded.AutoAwesome, "Weekly & Monthly Wrapped", onClick = onOpenWrapped)
                SettingsDivider()
                SettingsRow(Icons.Rounded.EmojiEvents, "Mastery & Identity Vault", onClick = onOpenMasteryVault)
                SettingsDivider()
                SettingsRow(Icons.Rounded.HelpOutline, "How to Use DayMark", onClick = onOpenGuideHub)
                SettingsDivider()
                SettingsRow(Icons.Rounded.Feedback, "Feedback & Roadmap", onClick = onOpenFeedbackRoadmap)
            }

            // Group 2: Theme, Layout, Widgets
            SettingsGroupCard {
                SettingsRow(Icons.Rounded.Palette, "Theme", onClick = onOpenThemeSheet)
                SettingsDivider()
                SettingsRow(Icons.Rounded.GridView, "Layout", onClick = onOpenLayoutSheet)
                SettingsDivider()
                SettingsRow(Icons.Rounded.Widgets, "Widgets", onClick = onOpenWidgetsSheet)
            }

            // Group 3: General, Rearrange, Categories, Archive
            SettingsGroupCard {
                SettingsRow(Icons.Rounded.Settings, "General", onClick = onOpenGeneral)
                SettingsDivider()
                SettingsRow(Icons.Rounded.Reorder, "Rearrange", onClick = onOpenRearrange)
                SettingsDivider()
                SettingsRow(Icons.Rounded.Category, "Categories", onClick = onOpenCategories)
                SettingsDivider()
                SettingsRow(Icons.Rounded.Archive, "Archive", onClick = onOpenArchive)
            }

            // Group 4: Privacy, Backup & Import (Zero paywalls!)
            SettingsGroupCard {
                SettingsRow(
                    icon = Icons.Rounded.Lock,
                    title = "App Lock",
                    subtitle = if (uiState.settings.appLockEnabled) "On" else null,
                    onClick = onOpenAppLock
                )
                SettingsDivider()
                SettingsRow(Icons.Rounded.Upload, "Export Data", onClick = { showExportSheet = true })
                SettingsDivider()
                SettingsRow(Icons.Rounded.Download, "Import Data", onClick = onRestoreBackup)
            }

            // Group 5: Updates
            SettingsGroupCard {
                val updateSubtitle = when (updateState) {
                    is UpdateCheckState.Checking -> "Checking..."
                    is UpdateCheckState.Downloading -> "${updateState.progressPercent}%"
                    is UpdateCheckState.ReadyToInstall -> "v${updateState.version}"
                    is UpdateCheckState.UpToDate -> "Latest"
                    else -> null
                }
                SettingsRow(
                    icon = Icons.Rounded.SystemUpdate,
                    title = "Check for Updates",
                    subtitle = updateSubtitle,
                    onClick = onCheckUpdates
                )
            }

            // Group 6: Website, Legal, Privacy & Account Deletion
            SettingsGroupCard {
                SettingsRow(
                    icon = Icons.Rounded.Language,
                    title = "DayMark Website & Download",
                    subtitle = "modali.powerpme.com",
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://modali.powerpme.com/daymark/"))
                            )
                        }
                    }
                )
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Rounded.Description,
                    title = "Privacy Policy",
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://modali.powerpme.com/daymark/legal/privacy.html"))
                            )
                        }
                    }
                )
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Rounded.Description,
                    title = "Terms of Service",
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://modali.powerpme.com/daymark/legal/terms.html"))
                            )
                        }
                    }
                )
                if (currentUser != null) {
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Rounded.Delete,
                        title = "Delete My Account",
                        subtitle = "Permanent",
                        onClick = { showDeleteAccountDialog = true }
                    )
                }
            }

            Spacer(Modifier.height(28.dp))
        }
    }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            containerColor = colors.surface,
            title = { Text("Delete Account Permanently?", color = colors.textPrimary) },
            text = {
                Text(
                    "This permanently deletes your DayMark account, synced habits, friends, and challenge records from our servers. This cannot be undone.",
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { showDeleteAccountDialog = false; onDeleteAccount() }) {
                    Text("Delete Forever", color = colors.danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    if (showExportSheet) {
        ModalBottomSheet(
            onDismissRequest = { showExportSheet = false },
            containerColor = if (colors.isDark) Color.Black else colors.surface
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Export Data",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                ExportOptionCard(
                    icon = Icons.Rounded.Upload,
                    title = "Save JSON Backup to Device",
                    subtitle = "Choose a folder to save a local DayMark .json backup",
                    onClick = { showExportSheet = false; onSaveJsonBackup() }
                )
                ExportOptionCard(
                    icon = Icons.Rounded.Share,
                    title = "Share JSON Backup",
                    subtitle = "Send your backup directly via Drive, Telegram, Files, etc.",
                    onClick = { showExportSheet = false; onShareJsonBackup() }
                )
                ExportOptionCard(
                    icon = Icons.Rounded.TableChart,
                    title = "Export CSV Spreadsheet",
                    subtitle = "Generate and share/save all habit logs as .csv",
                    onClick = { showExportSheet = false; onShareCsv() }
                )
                ExportOptionCard(
                    icon = Icons.Rounded.PictureAsPdf,
                    title = "Export PDF Report",
                    subtitle = "Generate and share/save printable progress & streak PDF",
                    onClick = { showExportSheet = false; onSharePdf() }
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun ExportOptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
        }
    }
}

@Composable
private fun SettingsGroupCard(content: @Composable () -> Unit) {
    val colors = LocalDayMarkColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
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
        Icon(icon, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(16.dp))
        Text(
            text = title,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.width(8.dp))
            Text(subtitle, fontSize = 13.sp, color = colors.textSecondary, maxLines = 1, softWrap = false)
            Spacer(Modifier.width(6.dp))
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun SettingsDivider() {
    val colors = LocalDayMarkColors.current
    HorizontalDivider(
        color = if (colors.isDark) Color(0xFF1C1C1C) else colors.border,
        modifier = Modifier.padding(horizontal = 18.dp)
    )
}

/**
 * Exact Theme bottom sheet matching Screenshot_20261201_213637:
 * Pure black sheet, 2-row horizontally scrollable circular swatches with white ring + check,
 * and 3 tall System/Light/Dark appearance cards.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeBottomSheet(
    settings: UserSettings,
    onSelectColor: (Long) -> Unit,
    onSelectAppearance: (AppearanceMode) -> Unit,
    onSelectAtmosphere: (ThemeAtmosphere) -> Unit = {},
    onDismiss: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    val topRow = DayMarkPalette.TopRowSwatches
    val bottomRow = DayMarkPalette.BottomRowSwatches

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surface
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp)
        ) {
            Text(
                text = "Studio Theme",
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(18.dp))
            Text(
                text = "Accent Color",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textSecondary,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(topRow, bottomRow).forEach { rowSwatches ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        rowSwatches.forEach { hex ->
                            val c = Color(hex)
                            val selected = hex == settings.accentColorHex
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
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
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(22.dp))
            Text(
                text = "Atmosphere (6 Curated Presets)",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textSecondary,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ThemeAtmosphere.entries.chunked(2).forEach { pair ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        pair.forEach { preset ->
                            val sel = settings.themeAtmosphere == preset
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (sel) colors.accent.copy(alpha = 0.14f) else colors.surfaceElevated)
                                    .border(
                                        width = if (sel) 1.8.dp else 1.dp,
                                        color = if (sel) colors.accent else colors.border,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable {
                                        onSelectAtmosphere(preset)
                                        if (preset.isSystemAuto) onSelectAppearance(AppearanceMode.SYSTEM)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(preset.previewBgHex))
                                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.BottomEnd
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(4.dp)
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(Color(preset.previewSurfaceHex))
                                            .border(1.dp, colors.accent, CircleShape)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = preset.label,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = preset.subtitle,
                                        fontSize = 10.5.sp,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

/**
 * Exact Layout ("Options") bottom sheet matching Screenshot_20261201_213640.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LayoutBottomSheet(
    currentLayout: DashboardLayout,
    showGridMonthLabels: Boolean,
    gridYearMode: Boolean,
    onSelectLayout: (DashboardLayout) -> Unit,
    onToggleGridMonthLabels: (Boolean) -> Unit,
    onToggleGridYearMode: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (colors.isDark) Color.Black else colors.surface
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Options",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            val icons = mapOf(
                DashboardLayout.GRID to Icons.Rounded.GridView,
                DashboardLayout.LIST to Icons.Rounded.ViewStream,
                DashboardLayout.AGENDA to Icons.Rounded.ViewAgenda,
                DashboardLayout.TIMELINE to Icons.Rounded.Schedule
            )
            DashboardLayout.entries.forEach { layout ->
                val active = layout == currentLayout
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surface)
                        .border(
                            width = if (active) 1.5.dp else 0.dp,
                            color = if (active) colors.accent else Color.Transparent,
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable {
                            onSelectLayout(layout)
                            if (layout != DashboardLayout.GRID) onDismiss()
                        }
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = icons[layout] ?: Icons.Rounded.GridView,
                        contentDescription = null,
                        tint = if (active) colors.accent else colors.textMuted,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(18.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(layout.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                        Spacer(Modifier.height(2.dp))
                        Text(layout.subtitle, fontSize = 13.sp, color = colors.textSecondary)
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = "Grid Display",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textSecondary,
                modifier = Modifier.padding(start = 4.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surface)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Show Month Labels", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                    Text("Show Jan–Dec above each 4-week block", fontSize = 12.sp, color = colors.textSecondary)
                }
                Spacer(Modifier.width(12.dp))
                DayMarkSwitch(checked = showGridMonthLabels, onCheckedChange = onToggleGridMonthLabels)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surface)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Year-by-Year View", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                    Text("Start fresh each January (with top-right year switcher). Off = continuous 56-week scroll.", fontSize = 12.sp, color = colors.textSecondary)
                }
                Spacer(Modifier.width(12.dp))
                DayMarkSwitch(checked = gridYearMode, onCheckedChange = onToggleGridYearMode)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/**
 * Exact 4-slide Widgets Gallery matching Screenshots 213643, 213646, 213648, 213651
 * with working "Add to Home Screen" pinning instead of a paywall!
 */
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF232323),
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF333333), Color(0xFF1A1A1A))
                    )
                )
                .padding(horizontal = 24.dp, vertical = 34.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth()) { page ->
                val slide = slides[page]
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier.height(195.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        WidgetPreviewCard(page = page, accentColor = colors.accent)
                    }
                    Spacer(Modifier.height(24.dp))
                    Text(slide.title, fontSize = 24.sp, fontWeight = FontWeight.Normal, color = Color.White)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        slide.subtitle,
                        fontSize = 14.sp,
                        color = Color(0xFFBDBDBD),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(Modifier.height(26.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(slides.size) { i ->
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (pagerState.currentPage == i) Color.White else Color(0xFF6B6B6B))
                    )
                }
            }
            Spacer(Modifier.height(34.dp))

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
                Text("Add to Home Screen", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun WidgetPreviewCard(page: Int, accentColor: Color) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF0E0E0E),
        modifier = Modifier.width(
            when (page) {
                0 -> 136.dp
                1 -> 190.dp
                2 -> 286.dp
                else -> 244.dp
            }
        )
    ) {
        when (page) {
            // Toggle Widget (Screenshot 213643)
            0 -> Column(modifier = Modifier.padding(14.dp)) {
                Text("Do Skincare", color = Color.White, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                Spacer(Modifier.height(22.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("1", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = Color(0xFF448AFF), modifier = Modifier.size(14.dp))
                        }
                        Text("DAY", color = Color(0xFF888888), fontSize = 8.sp)
                    }
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF448AFF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                    }
                }
            }
            // Month Widget (Screenshot 213646)
            1 -> Column(modifier = Modifier.padding(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(accentColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("December", color = Color(0xFF8E8E93), fontSize = 9.sp)
                        Text("Go To Gym", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("1", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = accentColor, modifier = Modifier.size(11.dp))
                        }
                        Text("DAY", color = Color(0xFF888888), fontSize = 7.sp)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                        Text(d, color = Color(0xFF7A7A7A), fontSize = 8.sp)
                    }
                }
                Spacer(Modifier.height(5.dp))
                repeat(4) { r ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        repeat(7) { c ->
                            val idx = r * 7 + c
                            val filled = idx in setOf(1, 2, 3, 6, 7, 9, 10, 11, 12, 14, 17, 18, 19, 21)
                            val future = idx > 21
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(
                                        when {
                                            filled -> accentColor
                                            future -> Color.Transparent
                                            else -> accentColor.copy(alpha = 0.22f)
                                        }
                                    )
                                    .then(
                                        if (future) Modifier.border(0.7.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(3.dp))
                                        else Modifier
                                    )
                            )
                        }
                    }
                }
            }
            // Streak Widget (Screenshot 213648)
            2 -> Column(modifier = Modifier.padding(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFF4D67)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Code Daily", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text("Last 4 months", color = Color(0xFF8E8E93), fontSize = 9.sp)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("2", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = Color(0xFFFF4D67), modifier = Modifier.size(11.dp))
                        }
                        Text("DAYS", color = Color(0xFF888888), fontSize = 7.sp)
                    }
                }
                Spacer(Modifier.height(10.dp))
                val days = listOf("S", "M", "T", "W", "T", "F", "S")
                days.forEachIndexed { r, lbl ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 1.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(lbl, color = Color(0xFF7A7A7A), fontSize = 7.sp, modifier = Modifier.width(10.dp))
                        Spacer(Modifier.width(4.dp))
                        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceBetween) {
                            repeat(18) { c ->
                                val filled = (r * 3 + c * 5) % 4 == 0 || (c >= 15 && r != 1)
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(if (filled) Color(0xFFFF4D67) else Color(0xFF2C181C))
                                )
                            }
                        }
                    }
                }
            }
            // List Widget (Screenshot 213651)
            else -> Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Today", color = Color(0xFF8E8E93), fontSize = 10.sp)
                    Icon(Icons.Rounded.Settings, contentDescription = null, tint = Color(0xFF8E8E93), modifier = Modifier.size(12.dp))
                }
                Spacer(Modifier.height(8.dp))
                val sampleRows = listOf(
                    Triple("Wake Up Early", accentColor, true),
                    Triple("Quit Smoking", Color(0xFFFF5252), true),
                    Triple("Daily Skincare", Color(0xFF26A69A), true),
                    Triple("Code Daily", Color(0xFF9E9E9E), false),
                    Triple("Dance Practice", Color(0xFFE91E63), false)
                )
                sampleRows.forEachIndexed { idx, (title, c, done) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.width(2.5.dp).height(16.dp).background(c))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = title,
                            color = if (done) Color(0xFF9E9E9E) else Color.White,
                            fontSize = 11.sp,
                            textDecoration = if (done && idx > 0) TextDecoration.LineThrough else TextDecoration.None,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(if (done) c else Color.Transparent)
                                .border(1.dp, c, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = null,
                                tint = if (done) contrastContentColor(c) else c,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                    if (idx < sampleRows.lastIndex) {
                        HorizontalDivider(color = Color(0xFF1F1F1F))
                    }
                }
            }
        }
    }
}

/**
 * Exact General Settings screen matching Screenshot_20261201_213706.
 */
@Composable
fun GeneralSettingsScreen(
    settings: UserSettings,
    onBack: () -> Unit,
    onWeekStartChange: (Int) -> Unit,
    onShowNoteChange: (Boolean) -> Unit,
    onConfettiChange: (Boolean) -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onReducedMotionChange: (Boolean) -> Unit = {},
    onStreakSaverChange: (Boolean) -> Unit,
    onStreakSaverTimeChange: (Int, Int) -> Unit,
    onRequestNotificationPermission: (openSettingsIfBlocked: Boolean, onGranted: (() -> Unit)?) -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var notifAllowed by remember { mutableStateOf(HabitReminderScheduler.hasNotificationPermission(context)) }
    var exactAllowed by remember { mutableStateOf(HabitReminderScheduler.canScheduleExactAlarms(context)) }
    var batteryUnrestricted by remember { mutableStateOf(HabitReminderScheduler.isIgnoringBatteryOptimizations(context)) }

    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notifAllowed = HabitReminderScheduler.hasNotificationPermission(context)
                exactAllowed = HabitReminderScheduler.canScheduleExactAlarms(context)
                batteryUnrestricted = HabitReminderScheduler.isIgnoringBatteryOptimizations(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler { onBack() }

    val weekLabel = when (settings.weekStartDay) {
        7 -> "Sunday"
        6 -> "Saturday"
        else -> "Monday"
    }
    val saverTimeLabel = String.format(java.util.Locale.US, "%02d:%02d", settings.streakSaverHour, settings.streakSaverMinute)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.textPrimary)
            }
            Spacer(Modifier.width(4.dp))
            Text("General Settings", fontSize = 22.sp, fontWeight = FontWeight.Normal, color = colors.textPrimary)
        }

        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            GeneralBadgeRow(
                icon = Icons.Rounded.Language,
                label = "Language",
                badgeText = settings.languageLabel,
                onClick = {}
            )
            HorizontalDivider(color = Color(0xFF141414))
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
            HorizontalDivider(color = Color(0xFF141414))
            GeneralSwitchRow(Icons.Rounded.EditNote, "Show Add Note Button", settings.showAddNoteButton, onShowNoteChange)
            HorizontalDivider(color = Color(0xFF141414))
            GeneralSwitchRow(Icons.Rounded.Celebration, "Confetti Animation", settings.confettiEnabled, onConfettiChange)
            HorizontalDivider(color = Color(0xFF141414))
            GeneralSwitchRow(Icons.AutoMirrored.Rounded.VolumeUp, "Achievement Sound", settings.soundEnabled, onSoundChange)
            HorizontalDivider(color = Color(0xFF141414))
            GeneralSwitchRow(Icons.Rounded.Vibration, "Haptic Feedback", settings.hapticsEnabled, onHapticsChange)
            HorizontalDivider(color = Color(0xFF141414))
            GeneralSwitchRow(Icons.Rounded.SlowMotionVideo, "Reduced Motion", settings.reducedMotion, onReducedMotionChange)
            HorizontalDivider(color = Color(0xFF141414))
            GeneralSwitchRow(Icons.Rounded.NotificationsActive, "Streak Saver Alert", settings.streakSaverEnabled, onStreakSaverChange)
            if (settings.streakSaverEnabled) {
                HorizontalDivider(color = Color(0xFF141414))
                GeneralBadgeRow(
                    icon = Icons.Rounded.LocalFireDepartment,
                    label = "Streak Saver Time",
                    badgeText = saverTimeLabel,
                    onClick = {
                        val nextHour = when (settings.streakSaverHour) {
                            19 -> 20
                            20 -> 21
                            21 -> 22
                            22 -> 23
                            else -> 19
                        }
                        onStreakSaverTimeChange(nextHour, 0)
                    }
                )
            }

            Spacer(Modifier.height(22.dp))
            Text(
                text = "Notifications & Reliability",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textSecondary
            )
            Spacer(Modifier.height(6.dp))
            GeneralBadgeRow(
                icon = Icons.Rounded.NotificationsActive,
                label = "Notifications Permission",
                badgeText = if (notifAllowed) "Allowed" else "Enable",
                onClick = {
                    onRequestNotificationPermission(true) {
                        notifAllowed = HabitReminderScheduler.hasNotificationPermission(context)
                    }
                }
            )
            HorizontalDivider(color = Color(0xFF141414))
            GeneralBadgeRow(
                icon = Icons.Rounded.AccessAlarm,
                label = "Exact Time Alarms",
                badgeText = if (exactAllowed) "Active" else "Allow",
                onClick = onOpenExactAlarmSettings
            )
            HorizontalDivider(color = Color(0xFF141414))
            GeneralBadgeRow(
                icon = Icons.Rounded.BatteryChargingFull,
                label = "Background Battery",
                badgeText = if (batteryUnrestricted) "Unrestricted" else "Set Free",
                onClick = onOpenBatterySettings
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = {
                    onRequestNotificationPermission(true) {
                        val sent = HabitReminderScheduler.sendTestNotification(context)
                        notifAllowed = HabitReminderScheduler.hasNotificationPermission(context)
                        Toast.makeText(
                            context,
                            if (sent) "Test notification sent! Check your status bar." else "Please enable notifications for DayMark.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Send Test Notification Now", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(28.dp))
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
            .padding(vertical = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(21.dp))
        Spacer(Modifier.width(18.dp))
        Text(label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary, modifier = Modifier.weight(1f))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(colors.accent)
                .padding(horizontal = 10.dp, vertical = 5.dp)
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
            .padding(vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(21.dp))
        Spacer(Modifier.width(18.dp))
        Text(label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary, modifier = Modifier.weight(1f))
        DayMarkSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            activeColor = colors.accent
        )
    }
}

/**
 * Exact Categories screen matching Screenshot_20261201_213715.
 */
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
    var newColor by remember { mutableLongStateOf(DayMarkPalette.AccentSwatches.first()) }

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

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp, bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CategoriesGeometricIcon(tint = colors.accent, size = 56.dp)
                Spacer(Modifier.height(10.dp))
                Text("Categories", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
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
                                .background(Color(habit.colorHex)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                HabitIcons.resolve(habit.iconKey),
                                contentDescription = null,
                                tint = contrastContentColor(Color(habit.colorHex)),
                                modifier = Modifier.size(18.dp)
                            )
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
                                    .background(Color(habit.colorHex)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    HabitIcons.resolve(habit.iconKey),
                                    contentDescription = null,
                                    tint = contrastContentColor(Color(habit.colorHex)),
                                    modifier = Modifier.size(18.dp)
                                )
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
            Text("App Lock", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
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
                        .padding(horizontal = 16.dp, vertical = 14.dp),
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
                    DayMarkSwitch(
                        checked = settings.appLockEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled && !biometricSupported && !settings.hasPin) {
                                showPinDialog = true
                            } else {
                                onToggleAppLock(enabled)
                            }
                        }
                    )
                }
            }

            SettingsGroupCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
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
                    DayMarkSwitch(
                        checked = settings.biometricEnabled && biometricSupported,
                        onCheckedChange = { if (biometricSupported) onToggleBiometric(it) }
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
                shape = RoundedCornerShape(16.dp),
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
