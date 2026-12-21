package com.daymark.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AccessAlarm
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.SoupKitchen
import androidx.compose.material.icons.rounded.Create
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Forest
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Healing
import androidx.compose.material.icons.rounded.Hiking
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.LocalLaundryService
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NoDrinks
import androidx.compose.material.icons.rounded.NoFood
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PhoneDisabled
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.Pool
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Shower
import androidx.compose.material.icons.rounded.SmokeFree
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.SportsBasketball
import androidx.compose.material.icons.rounded.SportsFootball
import androidx.compose.material.icons.rounded.SportsMartialArts
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.SportsTennis
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.TvOff
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.WaterDrop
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
        surface = Color(0xFF101010),
        surfaceElevated = Color(0xFF1B1B1B),
        border = Color(0xFF222222),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFF8E8E93),
        textMuted = Color(0xFF636366),
        accent = Color(0xFFFFD600),
        onAccent = Color(0xFF111111),
        danger = Color(0xFFEF5350)
    )
}

/**
 * Full 2-row color palette matching the exact swatches in the Add Habit & Theme screenshots
 * (Yellows -> Oranges -> Reds -> Pinks -> Purples -> Blues -> Cyans -> Teals -> Greens -> Browns -> Neutrals).
 */
object DayMarkPalette {
    val TopRowSwatches: List<Long> = listOf(
        0xFFFFD600L, 0xFFFFC107L, 0xFFFFE0B2L, 0xFFFFB74DL, 0xFFFF8F00L,
        0xFFE57358L, 0xFFEF6C57L, 0xFFC62828L, 0xFFE57373L, 0xFFF8BBD0L,
        0xFFD86C82L, 0xFFEC407AL, 0xFFF4B6C2L, 0xFFF8BBD0L, 0xFFE1BEE7L,
        0xFFBA68C8L, 0xFFC5CAE9L, 0xFF7986CBL, 0xFF3D5AFEL, 0xFF448AFFL,
        0xFF42A5F5L, 0xFFBBDEFBL, 0xFF26C6DAL, 0xFF4DD0E1L, 0xFFE0F7FAL,
        0xFF26A69AL, 0xFFC8E6C9L, 0xFF81C784L, 0xFF7CB342L, 0xFFFFFDE7L,
        0xFFFFF176L, 0xFF795548L, 0xFFA1887FL, 0xFFEEEEEE, 0xFFD7CCC8L,
        0xFF9E9E9EL, 0xFF616161L
    )

    val BottomRowSwatches: List<Long> = listOf(
        0xFFD4AC0DL, 0xFFE0B44CL, 0xFFD49B00L, 0xFFFF9800L, 0xFFFF6D00L,
        0xFFFF5722L, 0xFFFF5252L, 0xFFB71C1CL, 0xFFFF4060L, 0xFFE91E63L,
        0xFFE91E63L, 0xFFAD1457L, 0xFFF06292L, 0xFFAB47BCL, 0xFF8E24AAL,
        0xFF6A1B9AL, 0xFF5E35B1L, 0xFF3949ABL, 0xFF283593L, 0xFF1E88E5L,
        0xFF2196F3L, 0xFF64B5F6L, 0xFF2980B9L, 0xFF00ACC1L, 0xFF00838FL,
        0xFF009688L, 0xFF66BB6AL, 0xFF4CAF50L, 0xFF388E3CL, 0xFF8BC34AL,
        0xFFFDD835L, 0xFF4E342EL, 0xFF607D8BL, 0xFFE0E0E0L, 0xFFBDBDBDL,
        0xFF757575L, 0xFF424242L
    )

    val AccentSwatches: List<Long> = TopRowSwatches + BottomRowSwatches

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
    val category: String,
    val icon: ImageVector
)

object HabitIcons {
    val all: List<HabitIconOption> = listOf(
        // Daily & Home
        HabitIconOption("home", "Home", "Daily & Home", Icons.Rounded.Home),
        HabitIconOption("sun", "Morning", "Daily & Home", Icons.Rounded.WbSunny),
        HabitIconOption("alarm", "Wake Up", "Daily & Home", Icons.Rounded.AccessAlarm),
        HabitIconOption("sleep", "Sleep", "Daily & Home", Icons.Rounded.Bedtime),
        HabitIconOption("dark_mode", "Night", "Daily & Home", Icons.Rounded.DarkMode),
        HabitIconOption("shower", "Shower", "Daily & Home", Icons.Rounded.Shower),
        HabitIconOption("clean", "Clean", "Daily & Home", Icons.Rounded.CleaningServices),
        HabitIconOption("laundry", "Laundry", "Daily & Home", Icons.Rounded.LocalLaundryService),
        HabitIconOption("cook", "Cook", "Daily & Home", Icons.Rounded.SoupKitchen),
        HabitIconOption("grocery", "Groceries", "Daily & Home", Icons.Rounded.LocalGroceryStore),
        HabitIconOption("pets", "Pets", "Daily & Home", Icons.Rounded.Pets),
        HabitIconOption("hotel", "Rest", "Daily & Home", Icons.Rounded.Hotel),

        // Fitness & Sports
        HabitIconOption("dumbbell", "Workout", "Fitness & Sports", Icons.Rounded.FitnessCenter),
        HabitIconOption("run", "Run", "Fitness & Sports", Icons.AutoMirrored.Rounded.DirectionsRun),
        HabitIconOption("walk", "Walk", "Fitness & Sports", Icons.AutoMirrored.Rounded.DirectionsWalk),
        HabitIconOption("bike", "Cycling", "Fitness & Sports", Icons.AutoMirrored.Rounded.DirectionsBike),
        HabitIconOption("swim", "Swim", "Fitness & Sports", Icons.Rounded.Pool),
        HabitIconOption("hiking", "Hiking", "Fitness & Sports", Icons.Rounded.Hiking),
        HabitIconOption("basketball", "Basketball", "Fitness & Sports", Icons.Rounded.SportsBasketball),
        HabitIconOption("soccer", "Soccer", "Fitness & Sports", Icons.Rounded.SportsSoccer),
        HabitIconOption("tennis", "Tennis", "Fitness & Sports", Icons.Rounded.SportsTennis),
        HabitIconOption("football", "Football", "Fitness & Sports", Icons.Rounded.SportsFootball),
        HabitIconOption("martial", "Martial Arts", "Fitness & Sports", Icons.Rounded.SportsMartialArts),
        HabitIconOption("trophy", "Goal", "Fitness & Sports", Icons.Rounded.EmojiEvents),

        // Health & Nutrition
        HabitIconOption("water", "Water", "Health & Nutrition", Icons.Rounded.LocalDrink),
        HabitIconOption("drop", "Hydrate", "Health & Nutrition", Icons.Rounded.WaterDrop),
        HabitIconOption("heart", "Heart", "Health & Nutrition", Icons.Rounded.Favorite),
        HabitIconOption("pulse", "Cardio", "Health & Nutrition", Icons.Rounded.MonitorHeart),
        HabitIconOption("food", "Healthy Meal", "Health & Nutrition", Icons.Rounded.Restaurant),
        HabitIconOption("bakery", "Breakfast", "Health & Nutrition", Icons.Rounded.BakeryDining),
        HabitIconOption("pill", "Vitamins", "Health & Nutrition", Icons.Rounded.Medication),
        HabitIconOption("healing", "Recovery", "Health & Nutrition", Icons.Rounded.Healing),
        HabitIconOption("spa", "Skincare", "Health & Nutrition", Icons.Rounded.Spa),
        HabitIconOption("air", "Breathe", "Health & Nutrition", Icons.Rounded.Air),
        HabitIconOption("coffee", "Coffee", "Health & Nutrition", Icons.Rounded.Coffee),
        HabitIconOption("cafe", "Tea", "Health & Nutrition", Icons.Rounded.LocalCafe),

        // Mindfulness & Nature
        HabitIconOption("meditate", "Meditate", "Mindfulness", Icons.Rounded.SelfImprovement),
        HabitIconOption("brain", "Focus", "Mindfulness", Icons.Rounded.Psychology),
        HabitIconOption("mood", "Gratitude", "Mindfulness", Icons.Rounded.Mood),
        HabitIconOption("sparkle", "Mindful", "Mindfulness", Icons.Rounded.AutoAwesome),
        HabitIconOption("leaf", "Nature", "Mindfulness", Icons.Rounded.Eco),
        HabitIconOption("forest", "Outdoors", "Mindfulness", Icons.Rounded.Forest),
        HabitIconOption("flower", "Garden", "Mindfulness", Icons.Rounded.LocalFlorist),
        HabitIconOption("kindness", "Kindness", "Mindfulness", Icons.Rounded.VolunteerActivism),

        // Work & Study
        HabitIconOption("book", "Read", "Work & Study", Icons.Rounded.AutoStories),
        HabitIconOption("menu_book", "Reading", "Work & Study", Icons.AutoMirrored.Rounded.MenuBook),
        HabitIconOption("journal", "Journal", "Work & Study", Icons.Rounded.Book),
        HabitIconOption("code", "Code", "Work & Study", Icons.Rounded.Code),
        HabitIconOption("computer", "Deep Work", "Work & Study", Icons.Rounded.Computer),
        HabitIconOption("study", "Study", "Work & Study", Icons.Rounded.School),
        HabitIconOption("work", "Work", "Work & Study", Icons.Rounded.Work),
        HabitIconOption("write", "Write", "Work & Study", Icons.Rounded.Create),
        HabitIconOption("note", "Notes", "Work & Study", Icons.Rounded.EditNote),
        HabitIconOption("language", "Language", "Work & Study", Icons.Rounded.Translate),
        HabitIconOption("globe", "Explore", "Work & Study", Icons.Rounded.Language),
        HabitIconOption("timer", "Pomodoro", "Work & Study", Icons.Rounded.Timer),
        HabitIconOption("idea", "Learn", "Work & Study", Icons.Rounded.Lightbulb),
        HabitIconOption("math", "Practice", "Work & Study", Icons.Rounded.Calculate),

        // Finance & Lifestyle
        HabitIconOption("savings", "Save", "Finance & Lifestyle", Icons.Rounded.Savings),
        HabitIconOption("wallet", "Budget", "Finance & Lifestyle", Icons.Rounded.AccountBalanceWallet),
        HabitIconOption("money", "Invest", "Finance & Lifestyle", Icons.Rounded.MonetizationOn),
        HabitIconOption("music", "Music", "Finance & Lifestyle", Icons.Rounded.MusicNote),
        HabitIconOption("piano", "Instrument", "Finance & Lifestyle", Icons.Rounded.Piano),
        HabitIconOption("headphones", "Podcast", "Finance & Lifestyle", Icons.Rounded.Headphones),
        HabitIconOption("mic", "Speak", "Finance & Lifestyle", Icons.Rounded.Mic),
        HabitIconOption("art", "Draw", "Finance & Lifestyle", Icons.Rounded.Brush),
        HabitIconOption("palette", "Design", "Finance & Lifestyle", Icons.Rounded.Palette),
        HabitIconOption("camera", "Photo", "Finance & Lifestyle", Icons.Rounded.CameraAlt),
        HabitIconOption("friends", "Social", "Finance & Lifestyle", Icons.Rounded.Groups),
        HabitIconOption("call", "Call Family", "Finance & Lifestyle", Icons.Rounded.Call),
        HabitIconOption("travel", "Travel", "Finance & Lifestyle", Icons.Rounded.Flight),
        HabitIconOption("build", "Project", "Finance & Lifestyle", Icons.Rounded.Build),

        // Quit Habits & General
        HabitIconOption("smoke_free", "No Smoking", "Quit & General", Icons.Rounded.SmokeFree),
        HabitIconOption("no_drinks", "No Alcohol", "Quit & General", Icons.Rounded.NoDrinks),
        HabitIconOption("no_food", "No Junk Food", "Quit & General", Icons.Rounded.NoFood),
        HabitIconOption("fastfood", "Fast Food", "Quit & General", Icons.Rounded.Fastfood),
        HabitIconOption("no_phone", "Phone Detox", "Quit & General", Icons.Rounded.PhoneDisabled),
        HabitIconOption("tv_off", "No Screens", "Quit & General", Icons.Rounded.TvOff),
        HabitIconOption("star", "Star", "Quit & General", Icons.Rounded.Star),
        HabitIconOption("check", "Check", "Quit & General", Icons.Rounded.CheckCircle),
        HabitIconOption("calendar", "Schedule", "Quit & General", Icons.Rounded.CalendarMonth),
        HabitIconOption("category", "General", "Quit & General", Icons.Rounded.Category)
    )

    val categories: List<String> = all.map { it.category }.distinct()

    fun resolve(key: String): ImageVector = when (key) {
        "phone" -> Icons.Rounded.PhoneDisabled
        else -> all.firstOrNull { it.key == key }?.icon ?: Icons.Rounded.WbSunny
    }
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

/**
 * Mixes a habit accent color subtly over pure black for full-screen habit detail / note tinted backdrops.
 */
fun habitTintedDarkBg(habitColor: Color, alpha: Float = 0.17f): Color =
    Color(
        red = habitColor.red * alpha,
        green = habitColor.green * alpha,
        blue = habitColor.blue * alpha,
        alpha = 1f
    )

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
            surface = Color(0xFF101010),
            surfaceElevated = Color(0xFF1B1B1B),
            border = Color(0xFF222222),
            textPrimary = Color(0xFFFFFFFF),
            textSecondary = Color(0xFF8E8E93),
            textMuted = Color(0xFF636366),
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
