<?php
declare(strict_types=1);

final class FcmService
{
    public static function sendToUser(int $userId, string $title, string $body, array $data = []): int
    {
        return self::sendToUsers([$userId], $title, $body, $data);
    }

    public static function sendToUsers(array $userIds, string $title, string $body, array $data = []): int
    {
        $cleanIds = array_values(array_unique(array_filter(array_map('intval', $userIds), static fn($id) => $id > 0)));
        if (empty($cleanIds)) {
            return 0;
        }

        $sa = self::loadServiceAccount();
        if ($sa === null) {
            return 0;
        }
        $accessToken = self::getAccessToken($sa);
        if ($accessToken === null) {
            return 0;
        }

        $pdo = Db::pdo();
        $placeholders = implode(',', array_fill(0, count($cleanIds), '?'));
        $stmt = $pdo->prepare("SELECT fcm_token FROM dm_device_tokens WHERE user_id IN ({$placeholders})");
        $stmt->execute($cleanIds);
        $tokens = $stmt->fetchAll(PDO::FETCH_COLUMN);
        if (empty($tokens)) {
            return 0;
        }

        $projectId = (string)$sa['project_id'];
        $endpoint = "https://fcm.googleapis.com/v1/projects/{$projectId}/messages:send";
        $stringData = [];
        foreach ($data as $k => $v) {
            $stringData[(string)$k] = (string)$v;
        }

        $sent = 0;
        foreach ($tokens as $token) {
            $payload = [
                'message' => [
                    'token' => (string)$token,
                    'notification' => [
                        'title' => $title,
                        'body' => $body,
                    ],
                    'android' => [
                        'priority' => 'HIGH',
                        'notification' => [
                            'channel_id' => 'daymark_social_v1',
                            'sound' => 'default',
                        ],
                    ],
                    'data' => $stringData,
                ],
            ];
            $ch = curl_init($endpoint);
            curl_setopt_array($ch, [
                CURLOPT_POST => true,
                CURLOPT_RETURNTRANSFER => true,
                CURLOPT_CONNECTTIMEOUT => 3,
                CURLOPT_TIMEOUT => 4,
                CURLOPT_HTTPHEADER => [
                    'Authorization: Bearer ' . $accessToken,
                    'Content-Type: application/json; charset=UTF-8',
                ],
                CURLOPT_POSTFIELDS => json_encode($payload, JSON_UNESCAPED_UNICODE),
            ]);
            $resp = curl_exec($ch);
            $code = (int)curl_getinfo($ch, CURLINFO_HTTP_CODE);
            curl_close($ch);

            if ($code >= 200 && $code < 300) {
                $sent++;
            } elseif ($code === 404 || (is_string($resp) && strpos($resp, 'UNREGISTERED') !== false)) {
                // Prune dead FCM tokens automatically
                $pdo->prepare('DELETE FROM dm_device_tokens WHERE fcm_token = ?')->execute([(string)$token]);
            }
        }
        return $sent;
    }

    private static function loadServiceAccount(): ?array
    {
        $path = trim(Config::get('FCM_SERVICE_ACCOUNT_PATH', ''));
        if ($path === '') {
            return null;
        }
        if ($path[0] !== '/' && !preg_match('/^[A-Za-z]:\\\\/', $path)) {
            $path = dirname(__DIR__, 2) . '/' . ltrim($path, '/');
        }
        if (!is_file($path)) {
            return null;
        }
        $json = json_decode((string)file_get_contents($path), true);
        if (!is_array($json) || empty($json['client_email']) || empty($json['private_key']) || empty($json['project_id'])) {
            return null;
        }
        return $json;
    }

    private static function getAccessToken(array $sa): ?string
    {
        if (!function_exists('openssl_sign') || !function_exists('curl_init')) {
            return null;
        }
        $cacheFile = sys_get_temp_dir() . '/daymark_fcm_oauth_' . md5((string)$sa['client_email']) . '.json';
        if (is_file($cacheFile)) {
            $cached = json_decode((string)file_get_contents($cacheFile), true);
            if (is_array($cached) && !empty($cached['access_token']) && (int)($cached['expires_at'] ?? 0) > time() + 60) {
                return (string)$cached['access_token'];
            }
        }

        $now = time();
        $header = Jwt::base64UrlEncode(json_encode(['alg' => 'RS256', 'typ' => 'JWT']));
        $claims = Jwt::base64UrlEncode(json_encode([
            'iss' => (string)$sa['client_email'],
            'scope' => 'https://www.googleapis.com/auth/firebase.messaging',
            'aud' => 'https://oauth2.googleapis.com/token',
            'iat' => $now,
            'exp' => $now + 3600,
        ]));
        $signingInput = "{$header}.{$claims}";
        $signature = '';
        $ok = openssl_sign($signingInput, $signature, (string)$sa['private_key'], OPENSSL_ALGO_SHA256);
        if (!$ok) {
            return null;
        }
        $assertion = $signingInput . '.' . Jwt::base64UrlEncode($signature);

        $ch = curl_init('https://oauth2.googleapis.com/token');
        curl_setopt_array($ch, [
            CURLOPT_POST => true,
            CURLOPT_RETURNTRANSFER => true,
            CURLOPT_TIMEOUT => 8,
            CURLOPT_POSTFIELDS => http_build_query([
                'grant_type' => 'urn:ietf:params:oauth:grant-type:jwt-bearer',
                'assertion' => $assertion,
            ]),
        ]);
        $resp = curl_exec($ch);
        $code = (int)curl_getinfo($ch, CURLINFO_HTTP_CODE);
        curl_close($ch);
        if ($code !== 200 || !is_string($resp)) {
            return null;
        }
        $parsed = json_decode($resp, true);
        if (!is_array($parsed) || empty($parsed['access_token'])) {
            return null;
        }
        @file_put_contents($cacheFile, json_encode([
            'access_token' => $parsed['access_token'],
            'expires_at' => $now + (int)($parsed['expires_in'] ?? 3500),
        ]));
        return (string)$parsed['access_token'];
    }
}
