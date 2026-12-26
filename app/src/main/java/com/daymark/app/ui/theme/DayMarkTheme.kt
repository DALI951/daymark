package com.daymark.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daymark.app.data.model.AppearanceMode
import com.daymark.app.data.model.ThemeAtmosphere
import com.daymark.app.ui.components.LocalReducedMotion

@Immutable
data class DayMarkColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceOverlay: Color = surfaceElevated,
    val border: Color,
    val specularTop: Color = if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.05f),
    val specularBottom: Color = if (isDark) Color.White.copy(alpha = 0.02f) else Color.Black.copy(alpha = 0.08f),
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val onAccent: Color,
    val danger: Color,
    val success: Color = if (isDark) Color(0xFF4ADE80) else Color(0xFF16A34A),
    val freeze: Color = Color(0xFF4FC3F7),
    val microWin: Color = if (isDark) Color(0xFFC8D3E6) else Color(0xFF52627A),
    val atmosphere: ThemeAtmosphere = ThemeAtmosphere.OBSIDIAN
)

val LocalDayMarkColors = staticCompositionLocalOf {
    DayMarkColors(
        isDark = true,
        background = Color(0xFF050507),
        surface = Color(0xFF111216),
        surfaceElevated = Color(0xFF1B1D24),
        surfaceOverlay = Color(0xFF181A22),
        border = Color(0xFF252832),
        textPrimary = Color(0xFFF7F7FA),
        textSecondary = Color(0xFF9498A6),
        textMuted = Color(0xFF646773),
        accent = Color(0xFFFFD600),
        onAccent = Color(0xFF111111),
        danger = Color(0xFFF87171)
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
    displaySmall = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 34.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.9).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineLarge = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.7).sp
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.45).sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.25).sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.15).sp
    ),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 21.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.8.sp
    )
)

/**
 * Studio atmospheric card modifier following DESIGN.md:
 * - Layered surface background with optional ambient aura when a habit is completed/active
 * - Subtle vertical specular top-edge hairline border (overhead light simulation)
 */
fun Modifier.studioCardSurface(
    cornerRadius: Dp = 20.dp,
    highlightColor: Color? = null,
    isActiveGlow: Boolean = false
): Modifier = composed {
    val colors = LocalDayMarkColors.current
    val shape: Shape = RoundedCornerShape(cornerRadius)
    val bgBrush = if (isActiveGlow && highlightColor != null) {
        val auraAlpha = if (colors.isDark) 0.13f else 0.10f
        Brush.linearGradient(
            colors = listOf(
                highlightColor.copy(alpha = auraAlpha),
                colors.surface,
                colors.surface
            )
        )
    } else {
        Brush.verticalGradient(listOf(colors.surface, colors.surface))
    }
    val borderBrush = if (isActiveGlow && highlightColor != null) {
        Brush.verticalGradient(
            colors = listOf(
                highlightColor.copy(alpha = if (colors.isDark) 0.44f else 0.36f),
                highlightColor.copy(alpha = 0.12f)
            )
        )
    } else {
        Brush.verticalGradient(listOf(colors.specularTop, colors.specularBottom))
    }
    this
        .clip(shape)
        .background(bgBrush, shape)
        .border(width = 1.dp, brush = borderBrush, shape = shape)
}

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

fun resolveDayMarkColors(
    atmosphere: ThemeAtmosphere,
    systemDark: Boolean,
    accent: Color
): DayMarkColors {
    val onAccent = contrastContentColor(accent)
    val effective = if (atmosphere.isSystemAuto) {
        if (systemDark) ThemeAtmosphere.OBSIDIAN else ThemeAtmosphere.SWISS_PAPER
    } else {
        atmosphere
    }
    return when (effective) {
        ThemeAtmosphere.SWISS_PAPER -> DayMarkColors(
            isDark = false,
            background = Color(0xFFF6F4EF),
            surface = Color(0xFFFFFFFF),
            surfaceElevated = Color(0xFFECE9E1),
            surfaceOverlay = Color(0xF5FFFFFF),
            border = Color(0xFFDDD9CE),
            specularTop = Color.Black.copy(alpha = 0.04f),
            specularBottom = Color.Black.copy(alpha = 0.09f),
            textPrimary = Color(0xFF141413),
            textSecondary = Color(0xFF5F5D57),
            textMuted = Color(0xFF8C8980),
            accent = accent,
            onAccent = onAccent,
            danger = Color(0xFFDC2626),
            atmosphere = effective
        )
        ThemeAtmosphere.MIDNIGHT -> DayMarkColors(
            isDark = true,
            background = Color(0xFF070B14),
            surface = Color(0xFF101726),
            surfaceElevated = Color(0xFF1A2438),
            surfaceOverlay = Color(0xEB131C2E),
            border = Color(0xFF26334D),
            specularTop = Color(0xFFB8D4FF).copy(alpha = 0.13f),
            specularBottom = Color(0xFF5A7AB8).copy(alpha = 0.04f),
            textPrimary = Color(0xFFF4F7FF),
            textSecondary = Color(0xFF8FA0BD),
            textMuted = Color(0xFF5E7091),
            accent = accent,
            onAccent = onAccent,
            danger = Color(0xFFF87171),
            atmosphere = effective
        )
        ThemeAtmosphere.FOREST -> DayMarkColors(
            isDark = true,
            background = Color(0xFF06100C),
            surface = Color(0xFF0E1C16),
            surfaceElevated = Color(0xFF172B22),
            surfaceOverlay = Color(0xEB11221B),
            border = Color(0xFF233E32),
            specularTop = Color(0xFFA7F3D0).copy(alpha = 0.12f),
            specularBottom = Color(0xFF34D399).copy(alpha = 0.03f),
            textPrimary = Color(0xFFF1FAF5),
            textSecondary = Color(0xFF89A89A),
            textMuted = Color(0xFF5A7A6B),
            accent = accent,
            onAccent = onAccent,
            danger = Color(0xFFF87171),
            atmosphere = effective
        )
        ThemeAtmosphere.AMBER_NOIR -> DayMarkColors(
            isDark = true,
            background = Color(0xFF0C0907),
            surface = Color(0xFF17120E),
            surfaceElevated = Color(0xFF241C16),
            surfaceOverlay = Color(0xEB1D1611),
            border = Color(0xFF342820),
            specularTop = Color(0xFFFDE68A).copy(alpha = 0.12f),
            specularBottom = Color(0xFFD97706).copy(alpha = 0.03f),
            textPrimary = Color(0xFFFAF5F0),
            textSecondary = Color(0xFFA69688),
            textMuted = Color(0xFF736559),
            accent = accent,
            onAccent = onAccent,
            danger = Color(0xFFF87171),
            atmosphere = effective
        )
        ThemeAtmosphere.MONOCHROME -> DayMarkColors(
            isDark = true,
            background = Color(0xFF000000),
            surface = Color(0xFF0F0F0F),
            surfaceElevated = Color(0xFF1B1B1B),
            surfaceOverlay = Color(0xEB141414),
            border = Color(0xFF262626),
            specularTop = Color.White.copy(alpha = 0.09f),
            specularBottom = Color.White.copy(alpha = 0.02f),
            textPrimary = Color(0xFFFFFFFF),
            textSecondary = Color(0xFF8E8E93),
            textMuted = Color(0xFF636366),
            accent = accent,
            onAccent = onAccent,
            danger = Color(0xFFEF5350),
            atmosphere = effective
        )
        else -> DayMarkColors(
            isDark = true,
            background = Color(0xFF050507),
            surface = Color(0xFF111216),
            surfaceElevated = Color(0xFF1B1D24),
            surfaceOverlay = Color(0xEB161820),
            border = Color(0xFF252832),
            specularTop = Color.White.copy(alpha = 0.10f),
            specularBottom = Color.White.copy(alpha = 0.025f),
            textPrimary = Color(0xFFF7F7FA),
            textSecondary = Color(0xFF9498A6),
            textMuted = Color(0xFF646773),
            accent = accent,
            onAccent = onAccent,
            danger = Color(0xFFF87171),
            atmosphere = ThemeAtmosphere.OBSIDIAN
        )
    }
}

@Composable
fun DayMarkTheme(
    appearanceMode: AppearanceMode = AppearanceMode.DARK,
    themeAtmosphere: ThemeAtmosphere? = null,
    accentColorHex: Long = 0xFFFFD600L,
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    val resolvedAtmosphere = themeAtmosphere ?: when (appearanceMode) {
        AppearanceMode.DARK -> ThemeAtmosphere.OBSIDIAN
        AppearanceMode.LIGHT -> ThemeAtmosphere.SWISS_PAPER
        AppearanceMode.SYSTEM -> ThemeAtmosphere.SYSTEM
    }
    val systemDark = isSystemInDarkTheme()
    val accent = Color(accentColorHex)
    val dmColors = resolveDayMarkColors(resolvedAtmosphere, systemDark, accent)

    val materialScheme = if (dmColors.isDark) {
        darkColorScheme(
            primary = dmColors.accent,
            onPrimary = dmColors.onAccent,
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
            primary = dmColors.accent,
            onPrimary = dmColors.onAccent,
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

    CompositionLocalProvider(
        LocalDayMarkColors provides dmColors,
        LocalReducedMotion provides reducedMotion
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = DayMarkTypography,
            content = content
        )
    }
}
