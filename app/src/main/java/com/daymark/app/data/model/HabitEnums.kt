package com.daymark.app.data.model

enum class HabitType(val label: String, val helperText: String) {
    BUILD("Build A Habit", "Do it regularly. Tap to mark it done."),
    QUIT("Quit A Habit", "Stay free from it. Log clean days.")
}

enum class FrequencyType(val label: String) {
    EVERYDAY("Everyday"),
    SPECIFIC_DAYS_OF_WEEK("Specific Days of Week"),
    SPECIFIC_DAYS_OF_MONTH("Specific Days of Month"),
    SOME_DAYS_PER_PERIOD("Some Days Per Period")
}

enum class PeriodUnit(val label: String) {
    WEEK("Week"),
    MONTH("Month")
}

enum class TrackingType(val label: String, val helperText: String) {
    TICK("Tick", "Tap once to mark the day done."),
    COUNT("Count", "Track a daily count toward your goal."),
    TIMER("Timer", "Run a focus timer toward your daily duration."),
    CHECKLIST("Checklist", "Complete sub-tasks each day.")
}

enum class TimeOfDay(val label: String) {
    ANYTIME("Anytime"),
    MORNING("Morning"),
    AFTERNOON("Afternoon"),
    EVENING("Evening")
}

enum class HomeFilterMode {
    SCHEDULED,
    DUE,
    ALL
}

enum class DashboardLayout(val title: String, val subtitle: String) {
    GRID("Grid View", "See your habits in a streak-based grid"),
    LIST("List View", "See your habits in a concise matrix"),
    AGENDA("Agenda View", "See only the habits you need to complete today"),
    TIMELINE("24h Timeline", "Chronological day rail with habit stacking cues")
}

enum class AppearanceMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class ThemeAtmosphere(
    val label: String,
    val subtitle: String,
    val previewBgHex: Long,
    val previewSurfaceHex: Long,
    val isDark: Boolean,
    val isSystemAuto: Boolean = false
) {
    OBSIDIAN("Obsidian Gold", "Luminous OLED dark studio", 0xFF050507L, 0xFF111216L, true),
    SWISS_PAPER("Swiss Paper", "Warm tactile editorial light", 0xFFF6F4EFL, 0xFFFFFFFFL, false),
    MIDNIGHT("Midnight Slate", "Deep sapphire night canvas", 0xFF070B14L, 0xFF101726L, true),
    FOREST("Forest Sanctuary", "Calm emerald charcoal", 0xFF06100CL, 0xFF0E1C16L, true),
    AMBER_NOIR("Warm Espresso", "Cozy amber-tinted dark", 0xFF0C0907L, 0xFF17120EL, true),
    MONOCHROME("Monochrome Pro", "Pure pitch-black minimal", 0xFF000000L, 0xFF0F0F0FL, true),
    SYSTEM("System Auto", "Follows device light/dark", 0xFF1A1B20L, 0xFFEAE8E1L, true, isSystemAuto = true)
}

enum class MasteryTier(
    val label: String,
    val minStreakDays: Int,
    val primaryHex: Long,
    val secondaryHex: Long,
    val sides: Int
) {
    STARTER("Spark", 1, 0xFF78909CL, 0xFF455A64L, 6),
    BRONZE("Bronze", 7, 0xFFCD7F32L, 0xFF8C4A19L, 8),
    SILVER("Silver", 21, 0xFFD8E1ECL, 0xFF8B99ABL, 9),
    GOLD("Gold", 66, 0xFFFFD600L, 0xFFB8860BL, 10),
    DIAMOND("Diamond", 100, 0xFF64E8FFL, 0xFF0088CCL, 12),
    OBSIDIAN("Obsidian", 365, 0xFFE0B0FFL, 0xFF5B21B6L, 14);

    companion object {
        fun forBestStreak(days: Int): MasteryTier? =
            entries.lastOrNull { days >= it.minStreakDays }

        fun nextTier(days: Int): MasteryTier? =
            entries.firstOrNull { days < it.minStreakDays }
    }
}

enum class FocusSoundscape(val label: String, val subtitle: String) {
    OFF("Silent", "Pure quiet focus"),
    RAIN("Soft Rain", "Gentle filtered rainfall"),
    BROWN_NOISE("Brown Noise", "Deep calming rumble"),
    WARM_BREEZE("Warm Breeze", "Slow breathing wind"),
    FOCUS_HUM("40Hz Focus", "Subtle gamma pulse")
}

enum class AutoLockTimeout(val label: String, val delayMs: Long) {
    OFF("Never", -1L),
    IMMEDIATE("Immediately", 0L),
    THIRTY_SECONDS("After 30 seconds", 30_000L),
    ONE_MINUTE("After 1 minute", 60_000L),
    FIVE_MINUTES("After 5 minutes", 300_000L)
}

enum class NotificationStyle(val label: String, val subtitle: String) {
    FEMALE("Women (Warm & Encouraging)", "Kind reminders with motivating emojis ✨🌸"),
    MALE("Men (Tough-Love Banter)", "Competitive call-outs when friends beat you 🔥💀")
}

enum class ChallengeDurationType(val label: String) {
    ONGOING("Ongoing"),
    FIXED("Fixed Duration")
}

enum class ChallengeTrackingMode(val label: String, val helperText: String) {
    TICK("Tick", "Tap once when done for the day."),
    COUNT("Count", "Log a daily number (reps, pages, cups...)."),
    TIMER("Timer", "Track daily minutes spent."),
    CHECKLIST("Checklist", "Complete sub-tasks each day."),
    APP_USAGE("Phone Usage", "Verified screen time from Android phone data.")
}

enum class ChallengeScoringMode(val label: String, val shortLabel: String, val helperText: String) {
    SPEED("Fastest Wins", "Speed", "1st to check in gets +10 pts, 2nd +7, 3rd +5, 4th+ +2."),
    MOST_WINS("Most Wins", "Most", "Highest total logged today wins (+10 pts). No target needed — ties step down a tier (e.g., 2 tied for 1st = +7 pts each)."),
    LEAST_WINS("Least Wins", "Least", "Lowest amount or screen time (under cap) wins (+10 pts). Ties step down a tier (e.g., 2 tied for 1st = +7 pts each).")
}

enum class ChallengeResetCadence(val label: String) {
    NONE("Keep Totals"),
    WEEKLY("Weekly Reset + Trophies")
}
