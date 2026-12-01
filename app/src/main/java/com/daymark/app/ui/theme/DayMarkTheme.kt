package com.daymark.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NoDrinks
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PhoneDisabled
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.SmokeFree
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.daymark.app.data.model.AppearanceMode

@Immutable
data class DayMarkColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val onAccent: Color,
    val danger: Color
)

val LocalDayMarkColors = staticCompositionLocalOf {
    DayMarkColors(
        isDark = true,
        background = Color(0xFF000000),
        surface = Color(0xFF121212),
        surfaceElevated = Color(0xFF1D1D1D),
        border = Color(0xFF262626),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFF9E9E9E),
        textMuted = Color(0xFF6B6B6B),
        accent = Color(0xFFFFD600),
        onAccent = Color(0xFF111111),
        danger = Color(0xFFEF5350)
    )
}

object DayMarkPalette {
    val AccentSwatches: List<Long> = listOf(
        // Row 1 — warm yellows, peaches, corals, reds, pinks
        0xFFFFD600L, 0xFFFFCA28L, 0xFFFFE0B2L, 0xFFFFB74DL, 0xFFFF8F00L,
        0xFFE57358L, 0xFFEF6C57L, 0xFFC62828L, 0xFFE57373L, 0xFFF8BBD0L,
        // Row 2 — golds, deep oranges, blues, greens, purples
        0xFFD4AC0DL, 0xFFE0B44CL, 0xFF29B6F6L, 0xFF448AFFL, 0xFF26C6DAL,
        0xFF26A69AL, 0xFF4CAF50L, 0xFF9CCC65L, 0xFFAB47BCL, 0xFF7E57C2L
    )

    val ShareFrameColors: List<Long> = listOf(
        0xFFFFD600L,
        0xFF29A9FFL,
        0xFF4CAF50L,
        0xFFF04E89L,
        0xFF9E9E9EL,
        0xFFFFFFFFL,
        0xFF1A1A1AL
    )
}

data class HabitIconOption(
    val key: String,
    val label: String,
    val icon: ImageVector
)

object HabitIcons {
    val all: List<HabitIconOption> = listOf(
        HabitIconOption("sun", "Morning", Icons.Rounded.WbSunny),
        HabitIconOption("home", "Home", Icons.Rounded.Home),
        HabitIconOption("dumbbell", "Workout", Icons.Rounded.FitnessCenter),
        HabitIconOption("run", "Run", Icons.AutoMirrored.Rounded.DirectionsRun),
        HabitIconOption("bike", "Cycling", Icons.AutoMirrored.Rounded.DirectionsBike),
        HabitIconOption("water", "Hydrate", Icons.Rounded.LocalDrink),
        HabitIconOption("book", "Read", Icons.Rounded.AutoStories),
        HabitIconOption("code", "Code", Icons.Rounded.Code),
        HabitIconOption("meditate", "Meditate", Icons.Rounded.SelfImprovement),
        HabitIconOption("sleep", "Sleep", Icons.Rounded.Bedtime),
        HabitIconOption("heart", "Health", Icons.Rounded.Favorite),
        HabitIconOption("brain", "Focus", Icons.Rounded.Psychology),
        HabitIconOption("food", "Nutrition", Icons.Rounded.Restaurant),
        HabitIconOption("spa", "Skincare", Icons.Rounded.Spa),
        HabitIconOption("study", "Study", Icons.Rounded.School),
        HabitIconOption("work", "Work", Icons.Rounded.Work),
        HabitIconOption("savings", "Finance", Icons.Rounded.Savings),
        HabitIconOption("music", "Music", Icons.Rounded.MusicNote),
        HabitIconOption("art", "Create", Icons.Rounded.Brush),
        HabitIconOption("leaf", "Nature", Icons.Rounded.Eco),
        HabitIconOption("star", "Goal", Icons.Rounded.Star),
        HabitIconOption("coffee", "Coffee", Icons.Rounded.Coffee),
        HabitIconOption("pill", "Meds", Icons.Rounded.Medication),
        HabitIconOption("pets", "Pets", Icons.Rounded.Pets),
        HabitIconOption("smoke_free", "No Smoking", Icons.Rounded.SmokeFree),
        HabitIconOption("no_drinks", "No Alcohol", Icons.Rounded.NoDrinks),
        HabitIconOption("no_phone", "Detox", Icons.Rounded.PhoneDisabled),
        HabitIconOption("category", "General", Icons.Rounded.Category)
    )

    fun resolve(key: String): ImageVector =
        all.firstOrNull { it.key == key }?.icon ?: Icons.Rounded.WbSunny
}

private val DayMarkTypography = Typography(
    headlineLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 19.sp, lineHeight = 24.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 21.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp)
)

fun contrastContentColor(bg: Color): Color =
    if (bg.luminance() > 0.45f) Color(0xFF111111) else Color(0xFFFFFFFF)

@Composable
fun DayMarkTheme(
    appearanceMode: AppearanceMode = AppearanceMode.DARK,
    accentColorHex: Long = 0xFFFFD600L,
    content: @Composable () -> Unit
) {
    val darkTheme = when (appearanceMode) {
        AppearanceMode.DARK -> true
        AppearanceMode.LIGHT -> false
        AppearanceMode.SYSTEM -> isSystemInDarkTheme()
    }

    val accent = Color(accentColorHex)
    val onAccent = contrastContentColor(accent)

    val dmColors = if (darkTheme) {
        DayMarkColors(
            isDark = true,
            background = Color(0xFF000000),
            surface = Color(0xFF121212),
            surfaceElevated = Color(0xFF1E1E1E),
            border = Color(0xFF262626),
            textPrimary = Color(0xFFFFFFFF),
            textSecondary = Color(0xFF9E9E9E),
            textMuted = Color(0xFF6B6B6B),
            accent = accent,
            onAccent = onAccent,
            danger = Color(0xFFEF5350)
        )
    } else {
        DayMarkColors(
            isDark = false,
            background = Color(0xFFF5F5F7),
            surface = Color(0xFFFFFFFF),
            surfaceElevated = Color(0xFFEDEDEF),
            border = Color(0xFFE0E0E4),
            textPrimary = Color(0xFF121212),
            textSecondary = Color(0xFF616161),
            textMuted = Color(0xFF8E8E93),
            accent = accent,
            onAccent = onAccent,
            danger = Color(0xFFD32F2F)
        )
    }

    val materialScheme = if (darkTheme) {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            background = dmColors.background,
            onBackground = dmColors.textPrimary,
            surface = dmColors.surface,
            onSurface = dmColors.textPrimary,
            surfaceVariant = dmColors.surfaceElevated,
            onSurfaceVariant = dmColors.textSecondary,
            outline = dmColors.border,
            error = dmColors.danger
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            background = dmColors.background,
            onBackground = dmColors.textPrimary,
            surface = dmColors.surface,
            onSurface = dmColors.textPrimary,
            surfaceVariant = dmColors.surfaceElevated,
            onSurfaceVariant = dmColors.textSecondary,
            outline = dmColors.border,
            error = dmColors.danger
        )
    }

    CompositionLocalProvider(LocalDayMarkColors provides dmColors) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = DayMarkTypography,
            content = content
        )
    }
}
