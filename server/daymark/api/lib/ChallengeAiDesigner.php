<?php
declare(strict_types=1);

/**
 * AI-Adaptive Challenge Designer.
 * Translates any free-text habit description into a complete DayMark Challenge Blueprint
 * (habitType, trackingType, scoringMode, targets/limits, verificationSource, apps, window, icon, color).
 *
 * Uses Gemini API (when GEMINI_API_KEY is set in .env) with a fast, deterministic
 * smart rule-engine fallback so it works 100% out of the box even with no API key.
 */
final class ChallengeAiDesigner
{
    public static function design(string $rawPrompt): array
    {
        $prompt = trim($rawPrompt);
        if (mb_strlen($prompt) < 3) {
            Http::error('INVALID_PROMPT', 'Describe the habit or challenge you want to create.', 400);
        }
        $prompt = mb_substr($prompt, 0, 300);

        $apiKey = trim(Config::get('GEMINI_API_KEY', ''));
        if ($apiKey !== '' && function_exists('curl_init')) {
            $gemini = self::callGemini($apiKey, $prompt);
            if ($gemini !== null) {
                return [
                    'blueprint' => self::sanitizeBlueprint($gemini, $prompt),
                    'poweredBy' => 'gemini',
                    'reasoning' => (string)($gemini['reasoning'] ?? 'Adapted automatically to your habit rules.'),
                ];
            }
        }

        $fallback = self::smartFallback($prompt);
        return [
            'blueprint' => self::sanitizeBlueprint($fallback, $prompt),
            'poweredBy' => 'smart_engine',
            'reasoning' => (string)$fallback['reasoning'],
        ];
    }

    private static function callGemini(string $apiKey, string $prompt): ?array
    {
        $model = trim(Config::get('GEMINI_MODEL', 'gemini-2.5-flash'));
        $url = 'https://generativelanguage.googleapis.com/v1beta/models/' . rawurlencode($model) . ':generateContent?key=' . rawurlencode($apiKey);

        $system = <<<PROMPT
You convert ANY user habit or challenge idea (in any language) into a strict JSON object for the DayMark social habit challenge app.
Return ONLY valid JSON with these exact keys:
- title (string, concise 2-5 words)
- description (string, 1 clear sentence describing how to win)
- habitType ("BUILD" or "QUIT")
- trackingType ("TICK", "COUNT", "TIMER", "CHECKLIST", or "APP_USAGE")
- scoringMode ("SPEED", "MOST_WINS", or "LEAST_WINS")
  - Use "MOST_WINS" when doing MORE (higher count/minutes) should earn more points.
  - Use "LEAST_WINS" when doing LESS (lower count/minutes/screen-time/cigarettes/sugar) should earn more points.
  - Use "SPEED" when finishing earliest in the day wins.
- targetCount (int >= 1, for COUNT; use 1 when scoringMode is MOST_WINS since there is no target count)
- maxAllowedValue (int or null; for LEAST_WINS or APP_USAGE daily cap in minutes or count; null for MOST_WINS)
- countUnit (string, e.g. "pages", "push-ups", "steps", "cups", "min")
- timerTargetMinutes (int >= 1, for TIMER; use 1 when scoringMode is MOST_WINS since there is no target duration)
- checklistItems (array of 2-5 short strings if CHECKLIST, else [])
- verificationSource ("MANUAL" or "APP_USAGE" — use "APP_USAGE" whenever tracking phone/social media apps like Instagram, TikTok, YouTube, Snapchat, X, Facebook, Reddit)
- trackedPackages (array of Android package names when APP_USAGE: Instagram=["com.instagram.android","com.instagram.lite"], TikTok=["com.zhiliaoapp.musically","com.ss.android.ugc.trill","com.zhiliaoapp.musically.go"], YouTube=["com.google.android.youtube"], X/Twitter=["com.twitter.android"], Snapchat=["com.snapchat.android"], Facebook=["com.facebook.katana"], Reddit=["com.reddit.frontpage"])
- durationType ("ONGOING" or "FIXED")
- durationDays (int 1-365 if FIXED, else null)
- resetCadence ("NONE" or "WEEKLY")
- checkinOpenMinute (int 0-1439 or null)
- checkinCloseMinute (int 0-1439 or null)
- iconKey (one of: "trophy","dumbbell","run","book","water","sun","code","meditate","alarm","star","phone")
- colorHex (int ARGB unsigned 32-bit, e.g. 4294956544 for yellow, 4294918273 for pink, 4280923894 for blue, 4284925784 for green)
- reasoning (short 1-sentence explanation of why you picked this scoring & tracking setup)
PROMPT;

        $payload = [
            'contents' => [
                [
                    'role' => 'user',
                    'parts' => [
                        ['text' => $system . "\n\nUser habit idea: " . $prompt],
                    ],
                ],
            ],
            'generationConfig' => [
                'temperature' => 0.2,
                'responseMimeType' => 'application/json',
            ],
        ];

        $ch = curl_init($url);
        curl_setopt_array($ch, [
            CURLOPT_POST => true,
            CURLOPT_RETURNTRANSFER => true,
            CURLOPT_TIMEOUT => 12,
            CURLOPT_HTTPHEADER => ['Content-Type: application/json'],
            CURLOPT_POSTFIELDS => json_encode($payload),
        ]);
        $resp = curl_exec($ch);
        $code = (int)curl_getinfo($ch, CURLINFO_HTTP_CODE);
        curl_close($ch);

        if (!is_string($resp) || $code < 200 || $code >= 300) {
            return null;
        }
        $decoded = json_decode($resp, true);
        $text = $decoded['candidates'][0]['content']['parts'][0]['text'] ?? null;
        if (!is_string($text) || trim($text) === '') {
            return null;
        }
        $clean = preg_replace('/^```(?:json)?\s*|\s*```$/', '', trim($text));
        $parsed = json_decode((string)$clean, true);
        return is_array($parsed) ? $parsed : null;
    }

    private static function smartFallback(string $prompt): array
    {
        $lower = mb_strtolower($prompt, 'UTF-8');

        // Detect social media / phone screen time apps
        $trackedPackages = [];
        $matchedApps = [];
        $appMap = [
            'instagram' => ['Instagram', ['com.instagram.android', 'com.instagram.lite']],
            'insta' => ['Instagram', ['com.instagram.android', 'com.instagram.lite']],
            'tiktok' => ['TikTok', ['com.zhiliaoapp.musically', 'com.ss.android.ugc.trill', 'com.zhiliaoapp.musically.go']],
            'tik tok' => ['TikTok', ['com.zhiliaoapp.musically', 'com.ss.android.ugc.trill', 'com.zhiliaoapp.musically.go']],
            'youtube' => ['YouTube', ['com.google.android.youtube']],
            'snapchat' => ['Snapchat', ['com.snapchat.android']],
            'twitter' => ['X', ['com.twitter.android']],
            'facebook' => ['Facebook', ['com.facebook.katana']],
            'reddit' => ['Reddit', ['com.reddit.frontpage']],
        ];
        foreach ($appMap as $kw => [$name, $pkgs]) {
            if (str_contains($lower, $kw)) {
                $matchedApps[$name] = true;
                foreach ($pkgs as $p) {
                    $trackedPackages[$p] = true;
                }
            }
        }
        $isSocial = !empty($trackedPackages)
            || str_contains($lower, 'social media')
            || str_contains($lower, 'screen time')
            || str_contains($lower, 'doomscroll')
            || str_contains($lower, 'scrolling')
            || str_contains($lower, 'phone usage');

        if ($isSocial && empty($trackedPackages)) {
            foreach (MonthlySpecials::SOCIAL_PACKAGES as $p) {
                $trackedPackages[$p] = true;
            }
            $matchedApps = ['Instagram' => true, 'TikTok' => true];
        }

        // Extract numeric quantity & unit (hours, minutes, count)
        $extractedMinutes = null;
        if (preg_match('/(\d+(?:\.\d+)?)\s*(?:h|hr|hrs|hour|hours)\b/i', $lower, $hm)) {
            $extractedMinutes = max(5, (int)round((float)$hm[1] * 60));
        } elseif (preg_match('/(\d+)\s*(?:m|min|mins|minute|minutes)\b/i', $lower, $mm)) {
            $extractedMinutes = max(1, (int)$mm[1]);
        }

        $extractedCount = null;
        $extractedUnit = '';
        if (preg_match('/(\d+)\s*(pages?|push-?ups?|pull-?ups?|squats?|steps?|km|miles?|liters?|cups?|glasses?|cigarettes?|smokes?|snacks?|coffees?|drinks?|reps?|sets?|chapters?|lessons?|bomba)\b/i', $lower, $cm)) {
            $extractedCount = max(1, (int)$cm[1]);
            $extractedUnit = strtolower($cm[2]);
        } elseif (preg_match('/\b(\d+)\b/', $lower, $nm) && $extractedMinutes === null) {
            $candidate = (int)$nm[1];
            if ($candidate > 0 && $candidate <= 100000) {
                $extractedCount = $candidate;
            }
        }

        // Detect quit / less-wins vs build / more-wins
        $isQuit = $isSocial
            || (bool)preg_match('/\b(quit|stop|no |zero |avoid|limit|less|fewer|under|below|max|reduce|cut|detox|smoking|cigarettes?|sugar|soda|junk|gaming|caffeine|alcohol|porn|vape)\b/i', $lower);
        $wantsLeast = $isSocial
            || (bool)preg_match('/\b(least|lowest|less|fewer|minimum|min |under|limit|cap|reduce|quit)\b/i', $lower);
        $wantsMost = !$wantsLeast
            && (bool)preg_match('/\b(most|more|highest|max|maximum|beat|biggest|longest|push-?ups?|steps?|pages?|study|workout|run|km|reps?|volume|score)\b/i', $lower);

        $isWeekly = (bool)preg_match('/\b(week|weekly|every week)\b/i', $lower);
        $durationDays = null;
        if (preg_match('/(\d+)\s*(?:day|days)\b/i', $lower, $dm)) {
            $durationDays = max(1, min(365, (int)$dm[1]));
        } elseif (str_contains($lower, 'month') || str_contains($lower, '30')) {
            $durationDays = 30;
        }

        // Detect checklist style
        $isChecklist = (bool)preg_match('/\b(routine|morning routine|night routine|checklist|steps to|habits list)\b/i', $lower);

        // Pick icon & color
        $iconKey = 'trophy';
        $colorHex = 4294956544; // Yellow
        if ($isSocial) {
            $iconKey = 'phone';
            $colorHex = 4294918273; // Pink
        } elseif (preg_match('/(gym|workout|push|pull|squat|lift|muscle|bomba)/i', $lower)) {
            $iconKey = 'dumbbell';
            $colorHex = 4294934528; // Orange
        } elseif (preg_match('/(run|walk|step|jog|cardio|km|mile)/i', $lower)) {
            $iconKey = 'run';
            $colorHex = 4284925784; // Green
        } elseif (preg_match('/(read|book|page|study|quran|learn)/i', $lower)) {
            $iconKey = 'book';
            $colorHex = 4280923894; // Blue
        } elseif (preg_match('/(water|hydrat|drink)/i', $lower)) {
            $iconKey = 'water';
            $colorHex = 4280923894;
        } elseif (preg_match('/(meditat|pray|mindful|breathe|sleep)/i', $lower)) {
            $iconKey = 'meditate';
            $colorHex = 4289355263; // Purple
        } elseif (preg_match('/(code|program|dev|work|deep work)/i', $lower)) {
            $iconKey = 'code';
            $colorHex = 4280923894;
        } elseif (preg_match('/(wake|morning|fajr|5am|6am|early)/i', $lower)) {
            $iconKey = 'alarm';
            $colorHex = 4294956544;
        }

        // Clean title from prompt
        $title = ucfirst(trim(preg_replace('/\s+/', ' ', mb_substr($prompt, 0, 48))));

        if ($isSocial) {
            $cap = $extractedMinutes ?? 60;
            $appsLabel = implode(' & ', array_keys($matchedApps));
            return [
                'title' => $appsLabel !== '' ? ($appsLabel . ' Detox') : 'Social Media Detox',
                'description' => "Stay under {$cap} min/day on " . ($appsLabel ?: 'social media') . ". Verified from phone usage — least time wins!",
                'habitType' => 'QUIT',
                'trackingType' => 'APP_USAGE',
                'scoringMode' => 'LEAST_WINS',
                'targetCount' => 1,
                'maxAllowedValue' => $cap,
                'countUnit' => 'min',
                'timerTargetMinutes' => $cap,
                'checklistItems' => [],
                'verificationSource' => 'APP_USAGE',
                'trackedPackages' => array_keys($trackedPackages),
                'durationType' => $durationDays !== null ? 'FIXED' : 'FIXED',
                'durationDays' => $durationDays ?? 30,
                'resetCadence' => $isWeekly ? 'WEEKLY' : 'NONE',
                'checkinOpenMinute' => null,
                'checkinCloseMinute' => null,
                'iconKey' => 'phone',
                'colorHex' => 4294918273,
                'reasoning' => "Detected phone app tracking ({$appsLabel}) — set to Verified Phone Usage with a {$cap}m daily cap where least time wins.",
            ];
        }

        if ($isChecklist) {
            return [
                'title' => $title,
                'description' => 'Complete every step in the daily checklist to claim podium points.',
                'habitType' => 'BUILD',
                'trackingType' => 'CHECKLIST',
                'scoringMode' => 'SPEED',
                'targetCount' => 3,
                'maxAllowedValue' => null,
                'countUnit' => 'steps',
                'timerTargetMinutes' => 15,
                'checklistItems' => ['Start strong', 'Core task', 'Wrap up & review'],
                'verificationSource' => 'MANUAL',
                'trackedPackages' => [],
                'durationType' => $durationDays !== null ? 'FIXED' : 'ONGOING',
                'durationDays' => $durationDays,
                'resetCadence' => $isWeekly ? 'WEEKLY' : 'NONE',
                'checkinOpenMinute' => null,
                'checkinCloseMinute' => null,
                'iconKey' => $iconKey,
                'colorHex' => $colorHex,
                'reasoning' => 'Detected a multi-step routine — configured Checklist mode with Speed Race podium.',
            ];
        }

        if ($extractedMinutes !== null) {
            $scoring = $wantsLeast ? 'LEAST_WINS' : ($wantsMost ? 'MOST_WINS' : 'MOST_WINS');
            $cap = $wantsLeast ? $extractedMinutes : null;
            return [
                'title' => $title,
                'description' => $wantsLeast
                    ? "Keep daily time under {$extractedMinutes} min — lowest logged minutes wins 1st place!"
                    : "Log your daily minutes — highest total wins 1st place (ties share lower-tier points)!",
                'habitType' => $isQuit ? 'QUIT' : 'BUILD',
                'trackingType' => 'TIMER',
                'scoringMode' => $scoring,
                'targetCount' => $scoring === 'MOST_WINS' ? 1 : $extractedMinutes,
                'maxAllowedValue' => $cap,
                'countUnit' => 'min',
                'timerTargetMinutes' => $scoring === 'MOST_WINS' ? 1 : $extractedMinutes,
                'checklistItems' => [],
                'verificationSource' => 'MANUAL',
                'trackedPackages' => [],
                'durationType' => $durationDays !== null ? 'FIXED' : 'ONGOING',
                'durationDays' => $durationDays,
                'resetCadence' => $isWeekly ? 'WEEKLY' : 'NONE',
                'checkinOpenMinute' => null,
                'checkinCloseMinute' => null,
                'iconKey' => $iconKey,
                'colorHex' => $colorHex,
                'reasoning' => $wantsLeast
                    ? "Configured a {$extractedMinutes}m daily cap where whoever spends less wins the most points."
                    : "Configured a timed Most Wins challenge — no target needed, highest daily minutes takes 1st place.",
            ];
        }

        if ($extractedCount !== null || $wantsMost || $wantsLeast) {
            $scoring = $wantsLeast ? 'LEAST_WINS' : ($wantsMost ? 'MOST_WINS' : 'SPEED');
            $target = $scoring === 'MOST_WINS' ? 1 : ($extractedCount ?? ($wantsLeast ? 2 : 20));
            $unit = $extractedUnit !== '' ? $extractedUnit : ($wantsLeast ? 'times' : 'reps');
            return [
                'title' => $title,
                'description' => $scoring === 'LEAST_WINS'
                    ? "Stay at or under {$target} {$unit}/day — lowest count in the group wins 1st place!"
                    : ($scoring === 'MOST_WINS'
                        ? "Log your daily {$unit} — whoever logs the most wins 1st place (ties share lower-tier points)!"
                        : "Hit {$target} {$unit}/day — fastest to finish takes 1st place!"),
                'habitType' => $isQuit ? 'QUIT' : 'BUILD',
                'trackingType' => 'COUNT',
                'scoringMode' => $scoring,
                'targetCount' => $target,
                'maxAllowedValue' => $scoring === 'LEAST_WINS' ? $target : null,
                'countUnit' => $unit,
                'timerTargetMinutes' => 15,
                'checklistItems' => [],
                'verificationSource' => 'MANUAL',
                'trackedPackages' => [],
                'durationType' => $durationDays !== null ? 'FIXED' : 'ONGOING',
                'durationDays' => $durationDays,
                'resetCadence' => $isWeekly ? 'WEEKLY' : 'NONE',
                'checkinOpenMinute' => null,
                'checkinCloseMinute' => null,
                'iconKey' => $iconKey,
                'colorHex' => $colorHex,
                'reasoning' => $scoring === 'LEAST_WINS'
                    ? "Set to Quit / Least Wins with a max cap of {$target} {$unit} per day."
                    : ($scoring === 'MOST_WINS'
                        ? "Set to Count / Most Wins with no target count — highest daily {$unit} takes 1st place."
                        : "Set to Count / Speed Race targeting {$target} {$unit} per day."),
            ];
        }

        return [
            'title' => $title,
            'description' => $isQuit
                ? 'Stay clean every day and hold your streak with friends!'
                : 'Check in daily — first to finish claims +10 Speed Points!',
            'habitType' => $isQuit ? 'QUIT' : 'BUILD',
            'trackingType' => 'TICK',
            'scoringMode' => 'SPEED',
            'targetCount' => 1,
            'maxAllowedValue' => null,
            'countUnit' => '',
            'timerTargetMinutes' => 15,
            'checklistItems' => [],
            'verificationSource' => 'MANUAL',
            'trackedPackages' => [],
            'durationType' => $durationDays !== null ? 'FIXED' : 'ONGOING',
            'durationDays' => $durationDays,
            'resetCadence' => $isWeekly ? 'WEEKLY' : 'NONE',
            'checkinOpenMinute' => null,
            'checkinCloseMinute' => null,
            'iconKey' => $iconKey,
            'colorHex' => $colorHex,
            'reasoning' => 'Configured a clean daily check-in challenge ready for your group.',
        ];
    }

    private static function sanitizeBlueprint(array $raw, string $fallbackPrompt): array
    {
        $title = trim((string)($raw['title'] ?? ''));
        if ($title === '') {
            $title = ucfirst(mb_substr($fallbackPrompt, 0, 48));
        }
        $habitType = strtoupper(trim((string)($raw['habitType'] ?? 'BUILD')));
        if (!in_array($habitType, ['BUILD', 'QUIT'], true)) {
            $habitType = 'BUILD';
        }
        $trackingType = strtoupper(trim((string)($raw['trackingType'] ?? 'TICK')));
        if (!in_array($trackingType, ['TICK', 'COUNT', 'TIMER', 'CHECKLIST', 'APP_USAGE'], true)) {
            $trackingType = 'TICK';
        }
        $scoringMode = strtoupper(trim((string)($raw['scoringMode'] ?? 'SPEED')));
        if (!in_array($scoringMode, ['SPEED', 'MOST_WINS', 'LEAST_WINS'], true)) {
            $scoringMode = 'SPEED';
        }
        $verSource = strtoupper(trim((string)($raw['verificationSource'] ?? ($trackingType === 'APP_USAGE' ? 'APP_USAGE' : 'MANUAL'))));
        if (!in_array($verSource, ['MANUAL', 'APP_USAGE'], true)) {
            $verSource = 'MANUAL';
        }
        $durationType = strtoupper(trim((string)($raw['durationType'] ?? 'ONGOING')));
        if (!in_array($durationType, ['ONGOING', 'FIXED'], true)) {
            $durationType = 'ONGOING';
        }
        $resetCadence = strtoupper(trim((string)($raw['resetCadence'] ?? 'NONE')));
        if (!in_array($resetCadence, ['NONE', 'WEEKLY'], true)) {
            $resetCadence = 'NONE';
        }
        $allowedIcons = ['trophy', 'dumbbell', 'run', 'book', 'water', 'sun', 'code', 'meditate', 'alarm', 'star', 'phone'];
        $iconKey = strtolower(trim((string)($raw['iconKey'] ?? 'trophy')));
        if (!in_array($iconKey, $allowedIcons, true)) {
            $iconKey = $trackingType === 'APP_USAGE' ? 'phone' : 'trophy';
        }

        $maxAllowed = null;
        if (isset($raw['maxAllowedValue']) && is_numeric($raw['maxAllowedValue'])) {
            $v = (int)$raw['maxAllowedValue'];
            if ($v >= 0 && $v <= 100000) {
                $maxAllowed = $v;
            }
        }
        if ($trackingType === 'APP_USAGE' && $maxAllowed === null) {
            $maxAllowed = 60;
        }

        $trackedPackages = [];
        if (is_array($raw['trackedPackages'] ?? null)) {
            foreach ($raw['trackedPackages'] as $pkg) {
                if (is_string($pkg) && preg_match('/^[a-zA-Z0-9._]{3,80}$/', $pkg)) {
                    $trackedPackages[] = $pkg;
                }
            }
        }
        if ($trackingType === 'APP_USAGE' && empty($trackedPackages)) {
            $trackedPackages = MonthlySpecials::SOCIAL_PACKAGES;
        }

        $checklist = [];
        if (is_array($raw['checklistItems'] ?? null)) {
            foreach ($raw['checklistItems'] as $item) {
                if (is_string($item) && trim($item) !== '') {
                    $checklist[] = mb_substr(trim($item), 0, 80);
                }
            }
        }

        $openMin = (isset($raw['checkinOpenMinute']) && is_numeric($raw['checkinOpenMinute']))
            ? max(0, min(1439, (int)$raw['checkinOpenMinute'])) : null;
        $closeMin = (isset($raw['checkinCloseMinute']) && is_numeric($raw['checkinCloseMinute']))
            ? max(0, min(1439, (int)$raw['checkinCloseMinute'])) : null;
        if ($openMin === null || ($closeMin !== null && $closeMin <= $openMin)) {
            $closeMin = null;
        }

        return [
            'title' => mb_substr($title, 0, 120),
            'description' => mb_substr(trim((string)($raw['description'] ?? '')), 0, 400),
            'habitType' => $habitType,
            'trackingType' => $trackingType,
            'scoringMode' => $scoringMode,
            'targetCount' => $scoringMode === 'MOST_WINS' ? 1 : max(1, (int)($raw['targetCount'] ?? 1)),
            'maxAllowedValue' => $scoringMode === 'MOST_WINS' ? null : $maxAllowed,
            'countUnit' => mb_substr(trim((string)($raw['countUnit'] ?? '')), 0, 32),
            'timerTargetMinutes' => $scoringMode === 'MOST_WINS' ? 1 : max(1, min(600, (int)($raw['timerTargetMinutes'] ?? 15))),
            'checklistItems' => array_slice($checklist, 0, 8),
            'verificationSource' => $verSource,
            'trackedPackages' => array_values(array_unique($trackedPackages)),
            'durationType' => $durationType,
            'durationDays' => $durationType === 'FIXED' ? max(1, min(365, (int)($raw['durationDays'] ?? 30))) : null,
            'resetCadence' => $resetCadence,
            'checkinOpenMinute' => $openMin,
            'checkinCloseMinute' => $closeMin,
            'iconKey' => $iconKey,
            'colorHex' => is_numeric($raw['colorHex'] ?? null) ? (int)$raw['colorHex'] : 4294956544,
        ];
    }
}
