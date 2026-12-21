<?php
declare(strict_types=1);

/**
 * Monthly Special Habit Mode catalog.
 * Rotates a featured verified/themed special challenge every month, starting with
 * Social Media Detox (real Android Instagram & TikTok screen-time tracking, least time wins).
 */
final class MonthlySpecials
{
    public const SOCIAL_PACKAGES = [
        'com.instagram.android',
        'com.instagram.lite',
        'com.zhiliaoapp.musically',
        'com.ss.android.ugc.trill',
        'com.zhiliaoapp.musically.go',
    ];

    public static function currentSpotlight(): array
    {
        $nowUtc = new DateTimeImmutable('now', new DateTimeZone('UTC'));
        $monthKey = $nowUtc->format('Y-m');
        $monthLabel = $nowUtc->format('F Y');

        return [
            'specialKey' => 'SOCIAL_MEDIA_DETOX',
            'specialMonth' => $monthKey,
            'monthLabel' => $monthLabel,
            'badge' => 'MONTHLY SPECIAL',
            'title' => 'Social Media Detox',
            'subtitle' => 'Instagram & TikTok · Least Time Wins',
            'description' => 'Reads your real Instagram & TikTok screen time directly from your phone. Stay under the daily limit to check in — whoever spends the least time earns the most points!',
            'habitType' => 'QUIT',
            'trackingType' => 'APP_USAGE',
            'scoringMode' => 'LEAST_WINS',
            'verificationSource' => 'APP_USAGE',
            'defaultMaxAllowedMinutes' => 60,
            'limitPresetsMinutes' => [30, 45, 60, 90, 120],
            'trackedPackages' => self::SOCIAL_PACKAGES,
            'trackedAppNames' => ['Instagram', 'TikTok'],
            'iconKey' => 'phone',
            'colorHex' => 4294918273, // 0xFFFF4081
            'durationType' => 'FIXED',
            'defaultDurationDays' => 30,
            'resetCadence' => 'WEEKLY',
            'rulesSummary' => [
                'Verified directly from your Android phone usage data (Instagram & TikTok)',
                'Over the daily cap? Check-in is automatically blocked (0 pts)',
                'Least screen time in the group wins 1st place (+10 pts)',
                'Background sync re-checks usage so late-night scrolling counts too',
            ],
            'nextMonthTeaser' => 'Next month drops a new special challenge mode — stay tuned!',
        ];
    }
}
