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
    LIST("List View", "See your habits in a concise list"),
    AGENDA("Agenda View", "See only the habits you need to complete today")
}

enum class AppearanceMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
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
    MOST_WINS("Most Wins", "Most", "Highest amount or time logged today takes 1st place (+10 pts)."),
    LEAST_WINS("Least Wins", "Least", "Lowest amount or screen time (under cap) takes 1st place (+10 pts).")
}

enum class ChallengeResetCadence(val label: String) {
    NONE("Keep Totals"),
    WEEKLY("Weekly Reset + Trophies")
}
