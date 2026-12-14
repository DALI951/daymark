<?php
declare(strict_types=1);

final class NotificationTemplates
{
    public static function friendCompletedChallenge(
        string $style,
        string $friendName,
        string $habitTitle,
        int $rankOrder
    ): array {
        $isFemale = strtoupper($style) === 'FEMALE';
        $rankLabel = self::ordinal($rankOrder);

        if ($isFemale) {
            $pool = [
                [
                    "✨ {$habitTitle} — Your turn to shine!",
                    "{$friendName} just finished {$habitTitle} ({$rankLabel} today) 🌟 Don't forget yours — you've got this! 💪🌸",
                ],
                [
                    "💕 Friendly nudge for {$habitTitle}",
                    "{$friendName} already checked off {$habitTitle} today ✨ Jump in, grab your points, and keep glowing! 🦋",
                ],
                [
                    "🌸 {$friendName} is cheering you on!",
                    "{$friendName} took {$rankLabel} place on {$habitTitle} today 💫 Take a moment for yourself and check it off! ✨",
                ],
            ];
        } else {
            $pool = [
                [
                    "💀 {$friendName} beat you to {$habitTitle}!",
                    "Get up bastard, {$friendName} already did {$habitTitle} ({$rankLabel}) before you! Stop slacking and get it done now 🔥",
                ],
                [
                    "🔥 Wake up! {$habitTitle} is slipping",
                    "{$friendName} just took {$rankLabel} place on {$habitTitle} while you're still doing nothing 💀 Get up and move!",
                ],
                [
                    "⚡ Are you really letting {$friendName} win?",
                    "{$friendName} crushed {$habitTitle} before you bastard 😤 Get off your phone and claim your points right now!",
                ],
            ];
        }

        $pick = $pool[random_int(0, count($pool) - 1)];
        return ['title' => $pick[0], 'body' => $pick[1]];
    }

    public static function challengeInvite(string $style, string $creatorName, string $habitTitle): array
    {
        if (strtoupper($style) === 'FEMALE') {
            return [
                'title' => "✨ New Challenge Invite: {$habitTitle}",
                'body' => "{$creatorName} invited you to do {$habitTitle} together 🌸 Accept and let's crush it! 💪",
            ];
        }
        return [
            'title' => "🔥 {$creatorName} challenged you: {$habitTitle}",
            'body' => "Don't chicken out — {$creatorName} thinks they can beat you on {$habitTitle} 💀 Accept and prove them wrong!",
        ];
    }

    public static function friendRequest(string $style, string $requesterName): array
    {
        if (strtoupper($style) === 'FEMALE') {
            return [
                'title' => "💕 New Friend Request",
                'body' => "{$requesterName} wants to connect with you on DayMark ✨ Tap to respond!",
            ];
        }
        return [
            'title' => "👊 {$requesterName} wants to squad up",
            'body' => "{$requesterName} sent you a friend request on DayMark. Accept it and see who's actually disciplined 🔥",
        ];
    }

    public static function friendAccepted(string $style, string $accepterName): array
    {
        if (strtoupper($style) === 'FEMALE') {
            return [
                'title' => "🌸 You're friends with {$accepterName}!",
                'body' => "{$accepterName} accepted your friend request ✨ Choose which habits to share anytime!",
            ];
        }
        return [
            'title' => "🔥 {$accepterName} joined your crew!",
            'body' => "{$accepterName} accepted your request. Time to start a challenge and see who wins 💪",
        ];
    }

    private static function ordinal(int $n): string
    {
        if ($n === 1) { return '1st'; }
        if ($n === 2) { return '2nd'; }
        if ($n === 3) { return '3rd'; }
        return "{$n}th";
    }
}
