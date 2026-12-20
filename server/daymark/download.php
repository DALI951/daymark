<?php
declare(strict_types=1);

/**
 * Direct APK Downloader & Live Release Metadata Endpoint for DayMark.
 * - GET /daymark/download.php?info=1 -> Live JSON release metadata synced with GitHub Releases
 *                                       (uses ETag / If-None-Match so 304 checks don't count against rate limits)
 * - GET /daymark/download.php        -> Streams the latest DayMark-*.apk directly from GitHub
 *                                       so users download straight from modali.powerpme.com
 *                                       without ever being sent to GitHub!
 */

const GITHUB_RELEASE_API = 'https://api.github.com/repos/DALI951/daymark/releases/latest';
const CACHE_TTL_SECONDS = 15;

function fetchLatestReleaseMeta(bool $forceRefresh = false): ?array
{
    $cacheFile = sys_get_temp_dir() . '/daymark_latest_release_cache.json';
    $cached = null;
    if (is_file($cacheFile)) {
        $decoded = json_decode((string)@file_get_contents($cacheFile), true);
        if (is_array($decoded) && !empty($decoded['downloadUrl'])) {
            $cached = $decoded;
            if (!$forceRefresh && (time() - (int)($cached['fetchedAt'] ?? 0)) < CACHE_TTL_SECONDS) {
                return $cached;
            }
        }
    }

    $headers = [
        'User-Agent: DayMark-Website/1.0',
        'Accept: application/vnd.github+json',
    ];
    if (!$forceRefresh && !empty($cached['etag'])) {
        $headers[] = 'If-None-Match: ' . $cached['etag'];
    }

    $responseHeaders = [];
    $ch = curl_init(GITHUB_RELEASE_API);
    curl_setopt_array($ch, [
        CURLOPT_RETURNTRANSFER => true,
        CURLOPT_FOLLOWLOCATION => true,
        CURLOPT_TIMEOUT => 12,
        CURLOPT_HTTPHEADER => $headers,
        CURLOPT_HEADERFUNCTION => static function ($ch, string $headerLine) use (&$responseHeaders): int {
            $parts = explode(':', $headerLine, 2);
            if (count($parts) === 2) {
                $responseHeaders[strtolower(trim($parts[0]))] = trim($parts[1]);
            }
            return strlen($headerLine);
        },
    ]);
    $raw = curl_exec($ch);
    $code = (int)curl_getinfo($ch, CURLINFO_HTTP_CODE);
    curl_close($ch);

    // 304 Not Modified: release unchanged (does not count against GitHub rate limit)
    if ($code === 304 && $cached !== null) {
        $cached['fetchedAt'] = time();
        @file_put_contents($cacheFile, json_encode($cached));
        return $cached;
    }

    if ($code !== 200 || !is_string($raw)) {
        // Fallback to last known live release if GitHub is briefly unreachable
        return $cached;
    }

    $rel = json_decode($raw, true);
    if (!is_array($rel)) {
        return $cached;
    }

    $apkAsset = null;
    foreach ($rel['assets'] ?? [] as $asset) {
        if (is_array($asset) && str_ends_with(strtolower((string)($asset['name'] ?? '')), '.apk')) {
            $apkAsset = $asset;
            break;
        }
    }
    if (!$apkAsset) {
        return $cached;
    }

    $sizeBytes = (int)($apkAsset['size'] ?? 0);
    $sizeMb = $sizeBytes > 0 ? number_format($sizeBytes / (1024 * 1024), 1) . ' MB' : 'Android APK';

    $notes = [];
    foreach (preg_split('/\R/', (string)($rel['body'] ?? '')) ?: [] as $line) {
        $clean = trim($line);
        if (str_starts_with($clean, '- ') || str_starts_with($clean, '* ')) {
            $notes[] = trim(substr($clean, 2));
        }
    }

    $tag = (string)($rel['tag_name'] ?? '');
    $meta = [
        'tag' => $tag,
        'version' => ltrim($tag, 'v'),
        'fileName' => (string)($apkAsset['name'] ?? 'DayMark.apk'),
        'sizeBytes' => $sizeBytes,
        'sizeLabel' => $sizeMb,
        'downloadUrl' => (string)($apkAsset['browser_download_url'] ?? ''),
        'publishedAt' => (string)($rel['published_at'] ?? ''),
        'notes' => $notes,
        'etag' => $responseHeaders['etag'] ?? '',
        'fetchedAt' => time(),
    ];

    @file_put_contents($cacheFile, json_encode($meta));
    return $meta;
}

$forceRefresh = isset($_GET['refresh']) && $_GET['refresh'] === '1';
$meta = fetchLatestReleaseMeta($forceRefresh);

if (isset($_GET['info'])) {
    header('Content-Type: application/json; charset=utf-8');
    header('Access-Control-Allow-Origin: *');
    header('Cache-Control: no-store, no-cache, must-revalidate');
    header('Pragma: no-cache');
    if (!$meta) {
        http_response_code(503);
        echo json_encode(['error' => 'Release metadata unavailable']);
        exit;
    }
    echo json_encode([
        'tag' => $meta['tag'],
        'version' => $meta['version'],
        'fileName' => $meta['fileName'],
        'sizeBytes' => $meta['sizeBytes'],
        'sizeLabel' => $meta['sizeLabel'],
        'publishedAt' => $meta['publishedAt'],
        'notes' => $meta['notes'],
    ], JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);
    exit;
}

if (!$meta || empty($meta['downloadUrl'])) {
    http_response_code(503);
    header('Content-Type: text/plain; charset=utf-8');
    echo 'DayMark APK is temporarily unavailable. Please try again in a moment.';
    exit;
}

// Log privacy-friendly ?ref= download event (never blocks APK delivery)
(static function (string $version): void {
    try {
        require_once __DIR__ . '/api/lib/Config.php';
        require_once __DIR__ . '/api/lib/Db.php';
        $rawRef = (string)($_GET['ref'] ?? $_GET['utm_source'] ?? 'direct');
        $cleanRef = strtolower(preg_replace('/[^a-zA-Z0-9_-]/', '', trim($rawRef)) ?: '');
        if ($cleanRef === '') {
            $cleanRef = 'direct';
        }
        $cleanRef = substr($cleanRef, 0, 64);

        $ua = strtolower((string)($_SERVER['HTTP_USER_AGENT'] ?? ''));
        $platform = match (true) {
            str_contains($ua, 'android') => 'android',
            str_contains($ua, 'iphone') || str_contains($ua, 'ipad') => 'ios',
            str_contains($ua, 'windows') || str_contains($ua, 'macintosh') || str_contains($ua, 'linux') => 'desktop',
            default => 'other',
        };

        $stmt = Db::pdo()->prepare(
            'INSERT INTO dm_download_events (source_ref, app_version, platform) VALUES (?, ?, ?)'
        );
        $stmt->execute([$cleanRef, substr($version, 0, 32), $platform]);
    } catch (Throwable $e) {
        // Ignore logging failures so downloads never fail
    }
})((string)($meta['tag'] ?? $meta['version'] ?? ''));

// Stream APK directly to the browser without sending the user to GitHub!
@set_time_limit(0);
while (ob_get_level() > 0) {
    ob_end_clean();
}

$safeFileName = preg_replace('/[^A-Za-z0-9._-]/', '_', $meta['fileName']);
header('Content-Type: application/vnd.android.package-archive');
header('Content-Disposition: attachment; filename="' . $safeFileName . '"');
header('X-Content-Type-Options: nosniff');
header('Cache-Control: no-store');
if ($meta['sizeBytes'] > 0) {
    header('Content-Length: ' . $meta['sizeBytes']);
}

$ch = curl_init($meta['downloadUrl']);
curl_setopt_array($ch, [
    CURLOPT_FOLLOWLOCATION => true,
    CURLOPT_MAXREDIRS => 6,
    CURLOPT_TIMEOUT => 0,
    CURLOPT_CONNECTTIMEOUT => 15,
    CURLOPT_HTTPHEADER => ['User-Agent: DayMark-Website/1.0'],
    CURLOPT_WRITEFUNCTION => static function ($ch, string $chunk): int {
        echo $chunk;
        flush();
        return strlen($chunk);
    },
]);
curl_exec($ch);
curl_close($ch);
exit;
