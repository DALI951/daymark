<?php
declare(strict_types=1);

/**
 * Special Challenge Modes catalog.
 * Each month introduces a new Special Habit Mode that is added PERMANENTLY to the app,
 * starting with Social Media Detox (reads combined Android screen time for selected apps;
 * no manual check-in; winners under the combined cap are counted automatically at midnight).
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

    public static function allPermanentModes(): array
    {
        return [
            [
                'specialKey' => 'SOCIAL_MEDIA_DETOX',
                'specialMonth' => '2026-12',
                'monthLabel' => 'Added Dec 2026 · Permanent',
                'badge' => 'NEW SPECIAL MODE',
                'isPermanent' => true,
                'title' => 'Social Media Detox',
                'subtitle' => 'Combined Apps Limit · Auto-Counted at Midnight',
                'description' => 'Reads all selected apps combined (Instagram, TikTok & more) straight from your phone. Stay strictly under the combined daily limit — no manual check-in! Winners are counted automatically at midnight (00:00), and lowest time earns the most points.',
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
                'durationType' => 'ONGOING',
                'defaultDurationDays' => 30,
                'resetCadence' => 'WEEKLY',
                'rulesSummary' => [
                    'Reads real combined time across all selected apps directly from your phone',
                    'No manual check-in — your phone syncs automatically in the background',
                    'Today is live; results & winners are counted automatically at midnight (00:00)',
                    'Stay strictly under the combined limit to win — least time gets +10 pts',
                ],
                'nextMonthTeaser' => 'Every month adds a new permanent Special Mode to your library!',
            ],
        ];
    }

    public static function currentSpotlight(): array
    {
        $modes = self::allPermanentModes();
        return $modes[0];
    }
}
