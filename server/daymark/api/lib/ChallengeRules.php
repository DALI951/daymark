<?php
declare(strict_types=1);

final class ChallengeRules
{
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
