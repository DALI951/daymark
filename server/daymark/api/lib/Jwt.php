<?php
declare(strict_types=1);

final class Jwt
{
    public static function base64UrlEncode(string $data): string
    {
        return rtrim(strtr(base64_encode($data), '+/', '-_'), '=');
    }

    public static function base64UrlDecode(string $data): string
    {
        $pad = strlen($data) % 4;
        if ($pad > 0) {
            $data .= str_repeat('=', 4 - $pad);
        }
        $res = base64_decode(strtr($data, '-_', '+/'), true);
        return $res === false ? '' : $res;
    }

    public static function issueAccessToken(int $userId, bool $isAdmin): string
    {
        $secret = Config::get('JWT_SECRET', '');
        if ($secret === '') {
            throw new RuntimeException('JWT_SECRET is not configured');
        }
        $now = time();
        $ttl = Config::getInt('JWT_ACCESS_TTL_SECONDS', 3600);
        $header = self::base64UrlEncode(json_encode(['alg' => 'HS256', 'typ' => 'JWT']));
        $payload = self::base64UrlEncode(json_encode([
            'sub' => $userId,
            'adm' => $isAdmin ? 1 : 0,
            'iat' => $now,
            'exp' => $now + $ttl,
        ]));
        $sig = self::base64UrlEncode(hash_hmac('sha256', "{$header}.{$payload}", $secret, true));
        return "{$header}.{$payload}.{$sig}";
    }

    public static function verifyAccessToken(string $token): ?array
    {
        $secret = Config::get('JWT_SECRET', '');
        if ($secret === '') {
            return null;
        }
        $parts = explode('.', $token);
        if (count($parts) !== 3) {
            return null;
        }
        [$header, $payload, $sig] = $parts;
        $expected = self::base64UrlEncode(hash_hmac('sha256', "{$header}.{$payload}", $secret, true));
        if (!hash_equals($expected, $sig)) {
            return null;
        }
        $data = json_decode(self::base64UrlDecode($payload), true);
        if (!is_array($data)) {
            return null;
        }
        if (!isset($data['sub'], $data['exp']) || (int)$data['exp'] < time()) {
            return null;
        }
        return $data;
    }

    public static function verifyGoogleIdToken(string $idToken): ?array
    {
        if (trim($idToken) === '' || !function_exists('curl_init')) {
            return null;
        }
        $url = 'https://oauth2.googleapis.com/tokeninfo?id_token=' . rawurlencode($idToken);
        $ch = curl_init($url);
        curl_setopt_array($ch, [
            CURLOPT_RETURNTRANSFER => true,
            CURLOPT_TIMEOUT => 8,
            CURLOPT_SSL_VERIFYPEER => true,
        ]);
        $body = curl_exec($ch);
        $code = (int)curl_getinfo($ch, CURLINFO_HTTP_CODE);
        curl_close($ch);
        if ($code !== 200 || !is_string($body)) {
            return null;
        }
        $claims = json_decode($body, true);
        if (!is_array($claims) || empty($claims['sub']) || empty($claims['email'])) {
            return null;
        }
        if (($claims['email_verified'] ?? '') !== 'true' && ($claims['email_verified'] ?? false) !== true) {
            return null;
        }
        $expectedAud = trim(Config::get('GOOGLE_WEB_CLIENT_ID', ''));
        if ($expectedAud === '' || ($claims['aud'] ?? '') !== $expectedAud) {
            return null;
        }
        return [
            'sub' => (string)$claims['sub'],
            'email' => strtolower(trim((string)$claims['email'])),
            'name' => trim((string)($claims['name'] ?? '')),
        ];
    }
}
