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

    public static function challengeInvite(string $style, string $inviterName, string $habitTitle): array
    {
        if (strtoupper($style) === 'FEMALE') {
            return [
                'title' => "✨ New Challenge Invite: {$habitTitle}",
                'body' => "{$inviterName} invited you to do {$habitTitle} together 🌸 Accept and let's crush it! 💪",
            ];
        }
        return [
            'title' => "🔥 {$inviterName} challenged you: {$habitTitle}",
            'body' => "Don't chicken out — {$inviterName} thinks they can beat you on {$habitTitle} 💀 Accept and prove them wrong!",
        ];
    }

    public static function challengeMemberJoined(string $style, string $memberName, string $habitTitle): array
    {
        if (strtoupper($style) === 'FEMALE') {
            return [
                'title' => "🌟 {$memberName} joined {$habitTitle}!",
                'body' => "{$memberName} accepted your challenge invite ✨ Let's cheer each other on and stay consistent! 💪🌸",
            ];
        }
        return [
            'title' => "🔥 {$memberName} entered {$habitTitle}!",
            'body' => "{$memberName} accepted the challenge 💀 Time to show them who owns 1st place!",
        ];
    }

    public static function challengeInviteDeclined(string $style, string $memberName, string $habitTitle): array
    {
        if (strtoupper($style) === 'FEMALE') {
            return [
                'title' => "Challenge Update · {$habitTitle}",
                'body' => "{$memberName} passed on {$habitTitle} for now 🌸 Keep shining with your squad!",
            ];
        }
        return [
            'title' => "😂 {$memberName} chickened out of {$habitTitle}",
            'body' => "{$memberName} declined your {$habitTitle} challenge — couldn't handle the heat 🔥",
        ];
    }

    public static function challengeUpdated(string $style, string $creatorName, string $habitTitle): array
    {
        if (strtoupper($style) === 'FEMALE') {
            return [
                'title' => "✨ Challenge Updated · {$habitTitle}",
                'body' => "{$creatorName} updated the details for {$habitTitle} 🌸 Tap to see what changed!",
            ];
        }
        return [
            'title' => "⚡ Challenge Updated · {$habitTitle}",
            'body' => "{$creatorName} updated {$habitTitle} — check the new rules so you don't slip 🔥",
        ];
    }

    public static function challengeDeleted(string $style, string $creatorName, string $habitTitle): array
    {
        if (strtoupper($style) === 'FEMALE') {
            return [
                'title' => "Challenge Ended · {$habitTitle}",
                'body' => "{$creatorName} closed the {$habitTitle} challenge ✨ Start a fresh one anytime! 🌸",
            ];
        }
        return [
            'title' => "Challenge Closed · {$habitTitle}",
            'body' => "{$creatorName} deleted the {$habitTitle} challenge. Start a new battle whenever you're ready 🔥",
        ];
    }

    public static function habitSharedWithYou(string $style, string $friendName, string $summaryLabel): array
    {
        if (strtoupper($style) === 'FEMALE') {
            return [
                'title' => "✨ {$friendName} shared habits with you!",
                'body' => "You can now cheer on {$friendName}'s progress on {$summaryLabel} 💕 Tap Friends to view!",
            ];
        }
        return [
            'title' => "👀 {$friendName} opened their habits to you",
            'body' => "{$friendName} shared {$summaryLabel} with you — go check their streak and see if they're slacking 🔥",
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
