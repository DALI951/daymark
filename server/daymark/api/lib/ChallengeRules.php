<?php
declare(strict_types=1);

final class ChallengeRules
{
    public static function pointsForRank(int $rank): int
    {
        if ($rank === 1) { return 10; }
        if ($rank === 2) { return 7; }
        if ($rank === 3) { return 5; }
        return 2;
    }

    /**
     * Computes daily ranks and points from already-sorted completed rows.
     *
     * For SPEED mode, check-ins are strictly ordered by completion time with unique ranks (1, 2, 3, ...).
     * For MOST_WINS and LEAST_WINS, rows with identical metric_value are tied:
     * - They share the top rank of their tie group (standard competition rank, e.g., #1, #1, #3).
     * - They earn the point tier of the bottom slot of their tie group (modified competition rank):
     *   e.g. 2 tied at 1st (slots 1..2) -> 7 pts each instead of 10;
     *        3 tied at 1st (slots 1..3) -> 5 pts each;
     *        2 tied at 2nd (slots 2..3) -> 5 pts each;
     *        2 tied at 3rd (slots 3..4) -> 2 pts each.
     *
     * @param array<int, array<string, mixed>> $sortedRows
     * @return array<int, array{id: int, user_id: int, rank: int, points: int, is_tied: bool}>
     */
    public static function computeDailyRanksAndPoints(array $sortedRows, string $scoringMode): array
    {
        $mode = strtoupper(trim($scoringMode));
        $tieByMetric = ($mode === 'MOST_WINS' || $mode === 'LEAST_WINS');
        $count = count($sortedRows);
        $results = [];

        if (!$tieByMetric) {
            for ($i = 0; $i < $count; $i++) {
                $row = $sortedRows[$i];
                $rank = $i + 1;
                $results[] = [
                    'id' => (int)($row['id'] ?? 0),
                    'user_id' => (int)($row['user_id'] ?? 0),
                    'rank' => $rank,
                    'points' => self::pointsForRank($rank),
                    'is_tied' => false,
                ];
            }
            return $results;
        }

        $i = 0;
        while ($i < $count) {
            $metric = (int)($sortedRows[$i]['metric_value'] ?? 0);
            $j = $i + 1;
            while ($j < $count && (int)($sortedRows[$j]['metric_value'] ?? 0) === $metric) {
                $j++;
            }
            $startRank = $i + 1;
            $endRank = $j; // 1-based bottom position of the tie group
            $isTied = ($j - $i) > 1;
            $points = self::pointsForRank($endRank);

            for ($k = $i; $k < $j; $k++) {
                $row = $sortedRows[$k];
                $results[] = [
                    'id' => (int)($row['id'] ?? 0),
                    'user_id' => (int)($row['user_id'] ?? 0),
                    'rank' => $startRank,
                    'points' => $points,
                    'is_tied' => $isTied,
                ];
            }
            $i = $j;
        }

        return $results;
    }

    public static function nowMinuteInTz(string $tzName): int
    {
        try {
            $tz = new DateTimeZone($tzName);
        } catch (Throwable $e) {
            $tz = new DateTimeZone('UTC');
        }
        $now = new DateTimeImmutable('now', $tz);
        return ((int)$now->format('G')) * 60 + (int)$now->format('i');
    }

    public static function isWindowOpen(?int $open, ?int $close, int $nowMinute): bool
    {
        if ($open === null) {
            return true;
        }
        if ($nowMinute < $open) {
            return false;
        }
        if ($close !== null && $nowMinute > $close) {
            return false;
        }
        return true;
    }

    /**
     * Pure validator returning [?int $open, ?int $close] or throwing InvalidArgumentException.
     *
     * @return array{0: ?int, 1: ?int}
     */
    public static function validateWindow(mixed $openRaw, mixed $closeRaw): array
    {
        $open = ($openRaw === null || $openRaw === '') ? null : (is_numeric($openRaw) ? (int)$openRaw : -1);
        $close = ($closeRaw === null || $closeRaw === '') ? null : (is_numeric($closeRaw) ? (int)$closeRaw : -1);

        if ($open === null && $close !== null) {
            throw new InvalidArgumentException('Opening time is required when a closing time is set.');
        }
        if ($open !== null && ($open < 0 || $open > 1439)) {
            throw new InvalidArgumentException('Opening time must be between 00:00 and 23:59.');
        }
        if ($close !== null && ($close < 0 || $close > 1439)) {
            throw new InvalidArgumentException('Closing time must be between 00:00 and 23:59.');
        }
        if ($open !== null && $close !== null && $close <= $open) {
            throw new InvalidArgumentException('Closing time must be after opening time.');
        }

        return [$open, $close];
    }

    /**
     * HTTP-friendly wrapper calling Http::error('INVALID_WINDOW', ..., 400) on invalid input.
     *
     * @return array{0: ?int, 1: ?int}
     */
    public static function normalizeWindow(mixed $openRaw, mixed $closeRaw): array
    {
        try {
            return self::validateWindow($openRaw, $closeRaw);
        } catch (InvalidArgumentException $e) {
            Http::error('INVALID_WINDOW', $e->getMessage(), 400);
            return [null, null]; // unreachable
        }
    }

    public static function formatMinute(int $minute): string
    {
        $clamped = max(0, min(1439, $minute));
        return sprintf('%02d:%02d', intdiv($clamped, 60), $clamped % 60);
    }

    public static function windowLabel(?int $open, ?int $close): string
    {
        if ($open === null) {
            return 'All day';
        }
        if ($close === null) {
            return 'From ' . self::formatMinute($open);
        }
        return self::formatMinute($open) . '–' . self::formatMinute($close);
    }

    public static function isSuspendedNow(?string $suspendedUntilUtc, ?DateTimeImmutable $nowUtc = null): bool
    {
        if ($suspendedUntilUtc === null || trim($suspendedUntilUtc) === '') {
            return false;
        }
        try {
            $until = new DateTimeImmutable($suspendedUntilUtc, new DateTimeZone('UTC'));
        } catch (Throwable $e) {
            return false;
        }
        $now = $nowUtc ?? new DateTimeImmutable('now', new DateTimeZone('UTC'));
        return $until > $now;
    }

    public static function activeSuspendedIso(?string $suspendedUntilUtc, ?DateTimeImmutable $nowUtc = null): ?string
    {
        if (!self::isSuspendedNow($suspendedUntilUtc, $nowUtc)) {
            return null;
        }
        $until = new DateTimeImmutable((string)$suspendedUntilUtc, new DateTimeZone('UTC'));
        return $until->format('Y-m-d\TH:i:s\Z');
    }
}
