<?php
declare(strict_types=1);

final class Config
{
    private static ?array $vars = null;

    public static function load(?string $envPath = null): void
    {
        if (self::$vars !== null) {
            return;
        }
        self::$vars = [];
        $path = $envPath ?? dirname(__DIR__, 2) . '/.env';
        if (!is_file($path)) {
            return;
        }
        $lines = file($path, FILE_IGNORE_NEW_LINES | FILE_SKIP_EMPTY_LINES);
        if (!is_array($lines)) {
            return;
        }
        foreach ($lines as $line) {
            $trimmed = trim($line);
            if ($trimmed === '' || strpos($trimmed, '#') === 0) {
                continue;
            }
            $pos = strpos($trimmed, '=');
            if ($pos === false) {
                continue;
            }
            $key = trim(substr($trimmed, 0, $pos));
            $val = trim(substr($trimmed, $pos + 1));
            if (strlen($val) >= 2 && (($val[0] === '"' && substr($val, -1) === '"') || ($val[0] === "'" && substr($val, -1) === "'"))) {
                $val = substr($val, 1, -1);
            }
            self::$vars[$key] = $val;
        }
    }

    public static function get(string $key, string $default = ''): string
    {
        self::load();
        if (isset(self::$vars[$key])) {
            return self::$vars[$key];
        }
        $envVal = getenv($key);
        return $envVal !== false ? (string)$envVal : $default;
    }

    public static function getInt(string $key, int $default): int
    {
        $raw = self::get($key, '');
        return is_numeric($raw) ? (int)$raw : $default;
    }
}
