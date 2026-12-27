<?php
declare(strict_types=1);

require_once __DIR__ . '/../api/lib/ChallengeRules.php';

function assertSame($expected, $actual, string $msg = ''): void {
    if ($expected !== $actual) {
        fwrite(STDERR, "FAIL: {$msg} (expected " . var_export($expected, true) . ", got " . var_export($actual, true) . ")\n");
        exit(1);
    }
}

function assertThrows(callable $fn, string $msg = ''): void {
    try {
        $fn();
    } catch (InvalidArgumentException $e) {
        return;
    }
    fwrite(STDERR, "FAIL: expected InvalidArgumentException ({$msg})\n");
    exit(1);
}

// Window open checks
assertSame(true, ChallengeRules::isWindowOpen(null, null, 0), 'all day at 00:00');
assertSame(true, ChallengeRules::isWindowOpen(null, null, 1439), 'all day at 23:59');
assertSame(false, ChallengeRules::isWindowOpen(360, null, 359), 'from 06:00 rejects 05:59');
assertSame(true, ChallengeRules::isWindowOpen(360, null, 360), 'from 06:00 allows 06:00');
assertSame(true, ChallengeRules::isWindowOpen(360, null, 1439), 'from 06:00 allows 23:59');
assertSame(false, ChallengeRules::isWindowOpen(360, 1320, 359), '06:00-22:00 rejects 05:59');
assertSame(true, ChallengeRules::isWindowOpen(360, 1320, 360), '06:00-22:00 allows 06:00');
assertSame(true, ChallengeRules::isWindowOpen(360, 1320, 1320), '06:00-22:00 allows 22:00');
assertSame(false, ChallengeRules::isWindowOpen(360, 1320, 1321), '06:00-22:00 rejects 22:01');

// Validation
assertSame([null, null], ChallengeRules::validateWindow(null, null), 'null/null ok');
assertSame([360, null], ChallengeRules::validateWindow(360, null), 'open only ok');
assertSame([360, 1320], ChallengeRules::validateWindow(360, 1320), 'open+close ok');
assertThrows(fn() => ChallengeRules::validateWindow(null, 600), 'close without open');
assertThrows(fn() => ChallengeRules::validateWindow(600, 600), 'close == open');
assertThrows(fn() => ChallengeRules::validateWindow(600, 500), 'close < open');
assertThrows(fn() => ChallengeRules::validateWindow(-1, null), 'open < 0');
assertThrows(fn() => ChallengeRules::validateWindow(1440, null), 'open > 1439');
assertThrows(fn() => ChallengeRules::validateWindow(0, 1440), 'close > 1439');

// Labels & formatting
assertSame('06:00', ChallengeRules::formatMinute(360), 'format 06:00');
assertSame('22:05', ChallengeRules::formatMinute(1325), 'format 22:05');
assertSame('All day', ChallengeRules::windowLabel(null, null), 'label all day');
assertSame('From 06:00', ChallengeRules::windowLabel(360, null), 'label open only');
assertSame('06:00–22:00', ChallengeRules::windowLabel(360, 1320), 'label range');

// Suspension checks
$now = new DateTimeImmutable('2026-12-20 10:00:00', new DateTimeZone('UTC'));
assertSame(false, ChallengeRules::isSuspendedNow(null, $now), 'null not suspended');
assertSame(false, ChallengeRules::isSuspendedNow('2026-12-20 09:59:59', $now), 'past not suspended');
assertSame(false, ChallengeRules::isSuspendedNow('2026-12-20 10:00:00', $now), 'exact now not suspended');
assertSame(true, ChallengeRules::isSuspendedNow('2026-12-20 10:00:01', $now), 'future is suspended');
assertSame('2026-12-20T10:00:01Z', ChallengeRules::activeSuspendedIso('2026-12-20 10:00:01', $now), 'active ISO');
assertSame(null, ChallengeRules::activeSuspendedIso('2026-12-20 09:59:59', $now), 'expired returns null');

// Points for rank tiers
assertSame(10, ChallengeRules::pointsForRank(1), 'rank 1 = 10');
assertSame(7, ChallengeRules::pointsForRank(2), 'rank 2 = 7');
assertSame(5, ChallengeRules::pointsForRank(3), 'rank 3 = 5');
assertSame(2, ChallengeRules::pointsForRank(4), 'rank 4 = 2');
assertSame(2, ChallengeRules::pointsForRank(9), 'rank 9 = 2');

// SPEED mode never ties on metric_value
$speedRes = ChallengeRules::computeDailyRanksAndPoints([
    ['id' => 1, 'user_id' => 10, 'metric_value' => 1],
    ['id' => 2, 'user_id' => 20, 'metric_value' => 1],
    ['id' => 3, 'user_id' => 30, 'metric_value' => 1],
], 'SPEED');
assertSame([1, 2, 3], array_column($speedRes, 'rank'), 'SPEED ranks sequential');
assertSame([10, 7, 5], array_column($speedRes, 'points'), 'SPEED points 10/7/5');
assertSame([false, false, false], array_column($speedRes, 'is_tied'), 'SPEED not tied');

// MOST_WINS: 2 people tied at 100 with none above -> 7 pts each (NOT 10)
$twoTopTie = ChallengeRules::computeDailyRanksAndPoints([
    ['id' => 1, 'user_id' => 10, 'metric_value' => 100],
    ['id' => 2, 'user_id' => 20, 'metric_value' => 100],
], 'MOST_WINS');
assertSame([1, 1], array_column($twoTopTie, 'rank'), '2-way tie at top shares rank 1');
assertSame([7, 7], array_column($twoTopTie, 'points'), '2-way tie at top gets 7 pts each');
assertSame([true, true], array_column($twoTopTie, 'is_tied'), '2-way tie flagged');

// MOST_WINS: 2 tied at 100, 1 below at 80 -> 7, 7, 5
$twoTopPlusThird = ChallengeRules::computeDailyRanksAndPoints([
    ['id' => 1, 'user_id' => 10, 'metric_value' => 100],
    ['id' => 2, 'user_id' => 20, 'metric_value' => 100],
    ['id' => 3, 'user_id' => 30, 'metric_value' => 80],
], 'MOST_WINS');
assertSame([1, 1, 3], array_column($twoTopPlusThird, 'rank'), 'ranks 1, 1, 3');
assertSame([7, 7, 5], array_column($twoTopPlusThird, 'points'), 'points 7, 7, 5');
assertSame([true, true, false], array_column($twoTopPlusThird, 'is_tied'), 'only top 2 tied');

// MOST_WINS: 3 tied at 100 -> 5 pts each; 4 tied at 100 -> 2 pts each
$threeTopTie = ChallengeRules::computeDailyRanksAndPoints([
    ['id' => 1, 'user_id' => 10, 'metric_value' => 100],
    ['id' => 2, 'user_id' => 20, 'metric_value' => 100],
    ['id' => 3, 'user_id' => 30, 'metric_value' => 100],
], 'MOST_WINS');
assertSame([1, 1, 1], array_column($threeTopTie, 'rank'), '3-way tie rank 1');
assertSame([5, 5, 5], array_column($threeTopTie, 'points'), '3-way tie at top gets 5 pts each');

$fourTopTie = ChallengeRules::computeDailyRanksAndPoints([
    ['id' => 1, 'user_id' => 10, 'metric_value' => 100],
    ['id' => 2, 'user_id' => 20, 'metric_value' => 100],
    ['id' => 3, 'user_id' => 30, 'metric_value' => 100],
    ['id' => 4, 'user_id' => 40, 'metric_value' => 100],
], 'MOST_WINS');
assertSame([2, 2, 2, 2], array_column($fourTopTie, 'points'), '4-way tie at top gets 2 pts each');

// MOST_WINS: solo 1st (120), 2 tied at 2nd (100, 100), solo 4th (80) -> 10, 5, 5, 2
$secondPlaceTie = ChallengeRules::computeDailyRanksAndPoints([
    ['id' => 1, 'user_id' => 10, 'metric_value' => 120],
    ['id' => 2, 'user_id' => 20, 'metric_value' => 100],
    ['id' => 3, 'user_id' => 30, 'metric_value' => 100],
    ['id' => 4, 'user_id' => 40, 'metric_value' => 80],
], 'MOST_WINS');
assertSame([1, 2, 2, 4], array_column($secondPlaceTie, 'rank'), 'ranks 1, 2, 2, 4');
assertSame([10, 5, 5, 2], array_column($secondPlaceTie, 'points'), 'points 10, 5, 5, 2');

// MOST_WINS: solo 1st (120), solo 2nd (100), 2 tied at 3rd (80, 80) -> 10, 7, 2, 2
$thirdPlaceTie = ChallengeRules::computeDailyRanksAndPoints([
    ['id' => 1, 'user_id' => 10, 'metric_value' => 120],
    ['id' => 2, 'user_id' => 20, 'metric_value' => 100],
    ['id' => 3, 'user_id' => 30, 'metric_value' => 80],
    ['id' => 4, 'user_id' => 40, 'metric_value' => 80],
], 'MOST_WINS');
assertSame([1, 2, 3, 3], array_column($thirdPlaceTie, 'rank'), 'ranks 1, 2, 3, 3');
assertSame([10, 7, 2, 2], array_column($thirdPlaceTie, 'points'), 'points 10, 7, 2, 2');

// MOST_WINS: distinct values -> standard 10/7/5/2
$distinctMost = ChallengeRules::computeDailyRanksAndPoints([
    ['id' => 1, 'user_id' => 10, 'metric_value' => 150],
    ['id' => 2, 'user_id' => 20, 'metric_value' => 120],
    ['id' => 3, 'user_id' => 30, 'metric_value' => 100],
    ['id' => 4, 'user_id' => 40, 'metric_value' => 60],
], 'MOST_WINS');
assertSame([1, 2, 3, 4], array_column($distinctMost, 'rank'), 'distinct MOST_WINS ranks');
assertSame([10, 7, 5, 2], array_column($distinctMost, 'points'), 'distinct MOST_WINS points');

// LEAST_WINS: 2 tied at lowest (15, 15), 1 higher (30) -> 7, 7, 5
$leastTie = ChallengeRules::computeDailyRanksAndPoints([
    ['id' => 1, 'user_id' => 10, 'metric_value' => 15],
    ['id' => 2, 'user_id' => 20, 'metric_value' => 15],
    ['id' => 3, 'user_id' => 30, 'metric_value' => 30],
], 'LEAST_WINS');
assertSame([1, 1, 3], array_column($leastTie, 'rank'), 'LEAST_WINS ranks 1, 1, 3');
assertSame([7, 7, 5], array_column($leastTie, 'points'), 'LEAST_WINS points 7, 7, 5');

echo "ALL ChallengeRules UNIT TESTS PASSED\n";
