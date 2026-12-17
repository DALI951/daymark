package com.daymark.app.reminders

import com.daymark.app.data.model.NotificationStyle
import kotlin.math.abs

/**
 * Generates Women (warm, encouraging, emoji-rich) vs Men (competitive tough-love banter)
 * copy for EVERY personal habit reminder and evening Streak Saver alert.
 */
object GenderedNotificationCopy {

    fun buildHabitReminder(
        style: NotificationStyle,
        habitTitle: String,
        timeStr: String,
        cueSuffix: String,
        offsetMinutes: Int,
        seed: Long = System.currentTimeMillis()
    ): Pair<String, String> {
        val idx = Math.floorMod(seed, Int.MAX_VALUE.toLong()).toInt()
        return when (style) {
            NotificationStyle.FEMALE -> buildFemaleHabitReminder(habitTitle, timeStr, cueSuffix, offsetMinutes, idx)
            NotificationStyle.MALE -> buildMaleHabitReminder(habitTitle, timeStr, cueSuffix, offsetMinutes, idx)
        }
    }

    fun buildStreakSaver(
        style: NotificationStyle,
        dueTodayTitles: List<String>,
        atRiskTitles: List<String>,
        seed: Long = System.currentTimeMillis()
    ): Pair<String, String> {
        val idx = Math.floorMod(seed, Int.MAX_VALUE.toLong()).toInt()
        val preview = (if (atRiskTitles.isNotEmpty()) atRiskTitles else dueTodayTitles)
            .take(3)
            .joinToString(", ")

        return when (style) {
            NotificationStyle.FEMALE -> {
                if (atRiskTitles.isNotEmpty()) {
                    val options = listOf(
                        "✨ Protect your glow & streak!" to "Don't forget $preview tonight 🌸 Check them off or use a Streak Freeze before midnight 💕",
                        "💫 Your streak is counting on you!" to "Sweet reminder ✨ $preview still need love today — you've got this! 💪🌸"
                    )
                    options[idx % options.size]
                } else {
                    val count = dueTodayTitles.size
                    "🌙 $count habit${if (count == 1) "" else "s"} left today ✨" to
                        "Gentle reminder 💕 Don't forget $preview before bed — you're doing amazing! 🌟"
                }
            }

            NotificationStyle.MALE -> {
                if (atRiskTitles.isNotEmpty()) {
                    val options = listOf(
                        "🔥 Don't choke your streak!" to "Get up and finish $preview before midnight 💀 Your friends aren't quitting — neither are you!",
                        "⚡ Streak on the line!" to "Still haven't checked off $preview? Stop slacking and lock it in right now 💪"
                    )
                    options[idx % options.size]
                } else {
                    val count = dueTodayTitles.size
                    "💀 $count habit${if (count == 1) "" else "s"} still undone" to
                        "Get off your phone and knock out $preview before the day ends 🔥 No excuses!"
                }
            }
        }
    }

    private fun buildFemaleHabitReminder(
        habitTitle: String,
        timeStr: String,
        cueSuffix: String,
        offsetMinutes: Int,
        idx: Int
    ): Pair<String, String> {
        return when {
            offsetMinutes <= -60 -> {
                "✨ In 1 hour · $habitTitle" to
                    "Gentle heads-up 🌸 $habitTitle is coming up at $timeStr$cueSuffix — you're going to crush it! 💪"
            }
            offsetMinutes in -59..-40 -> {
                "🌸 45 min left · $habitTitle" to
                    "Coming up at $timeStr$cueSuffix ✨ Take a deep breath and get ready to shine! 💕"
            }
            offsetMinutes in -39..-25 -> {
                "💫 30 min left · $habitTitle" to
                    "Half an hour until $habitTitle at $timeStr$cueSuffix 🌟 You've got this!"
            }
            offsetMinutes in -24..-10 -> {
                "💕 Almost time! 15 min · $habitTitle" to
                    "Starting soon at $timeStr$cueSuffix ✨ Little steps build big magic! 🦋"
            }
            offsetMinutes in -9..-1 -> {
                "🌟 Starting in ${-offsetMinutes} min! · $habitTitle" to
                    "Right around the corner at $timeStr$cueSuffix — let's do this! 💪✨"
            }
            offsetMinutes == 0 -> {
                val bodies = listOf(
                    "Don't forget $habitTitle ✨ It's $timeStr$cueSuffix — tap ✓ Mark Done when you finish! 🌸💪",
                    "It's your time to shine 🌟 Start $habitTitle ($timeStr$cueSuffix) and keep your streak glowing 💕"
                )
                "✨ Time for $habitTitle NOW!" to bodies[idx % bodies.size]
            }
            else -> {
                val overdue = ReminderCascadeEngine.formatDurationShort(offsetMinutes)
                val bodies = listOf(
                    "Gentle nudge 💕 Don't forget $habitTitle (scheduled $timeStr) — it's never too late to check it off! ✨🌸",
                    "Still waiting for you 🌟 Take a moment for $habitTitle and keep your beautiful streak alive! 💪"
                )
                "💕 Overdue ($overdue) · $habitTitle" to bodies[idx % bodies.size]
            }
        }
    }

    private fun buildMaleHabitReminder(
        habitTitle: String,
        timeStr: String,
        cueSuffix: String,
        offsetMinutes: Int,
        idx: Int
    ): Pair<String, String> {
        return when {
            offsetMinutes <= -60 -> {
                "🔥 In 1 hour · $habitTitle" to
                    "Lock in — $habitTitle starts at $timeStr$cueSuffix. No excuses today 💪"
            }
            offsetMinutes in -59..-40 -> {
                "⚡ 45 min left · $habitTitle" to
                    "$habitTitle hits at $timeStr$cueSuffix. Stay sharp and don't slip 🔥"
            }
            offsetMinutes in -39..-25 -> {
                "🔥 30 min left · $habitTitle" to
                    "30 minutes until $habitTitle ($timeStr$cueSuffix) — get ready to dominate!"
            }
            offsetMinutes in -24..-10 -> {
                "⚡ Almost time! 15 min · $habitTitle" to
                    "$habitTitle kicks off at $timeStr$cueSuffix. Put the phone down and get set 💀"
            }
            offsetMinutes in -9..-1 -> {
                "🔥 Starting in ${-offsetMinutes} min! · $habitTitle" to
                    "Clock's ticking ($timeStr$cueSuffix) — time to prove you're not lazy 💪"
            }
            offsetMinutes == 0 -> {
                val bodies = listOf(
                    "Get up and do $habitTitle right now 🔥 ($timeStr$cueSuffix) — no slacking, tap ✓ Mark Done when finished!",
                    "Zero excuses 💀 It's $timeStr$cueSuffix — crush $habitTitle before your friends outwork you! ⚡"
                )
                "🔥 Time for $habitTitle NOW!" to bodies[idx % bodies.size]
            }
            else -> {
                val overdue = ReminderCascadeEngine.formatDurationShort(offsetMinutes)
                val bodies = listOf(
                    "Wake up bastard, $habitTitle is still unchecked since $timeStr 💀 Get up and do it already!",
                    "Still procrastinating on $habitTitle? 😤 Stop making excuses and knock it out right now 🔥"
                )
                "💀 Overdue ($overdue) · $habitTitle" to bodies[idx % bodies.size]
            }
        }
    }
}
