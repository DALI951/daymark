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

echo "ALL ChallengeRules UNIT TESTS PASSED\n";
