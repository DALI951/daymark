<?php
declare(strict_types=1);

final class AuthController
{
    public static function register(): void
    {
        $in = Http::jsonInput();
        $email = strtolower(trim((string)($in['email'] ?? '')));
        $password = (string)($in['password'] ?? '');

        if (!filter_var($email, FILTER_VALIDATE_EMAIL)) {
            Http::error('INVALID_EMAIL', 'Please enter a valid email address.', 400);
        }
        if (strlen($password) < 6) {
            Http::error('WEAK_PASSWORD', 'Password must be at least 6 characters.', 400);
        }

        $pdo = Db::pdo();
        $exists = $pdo->prepare('SELECT id FROM dm_users WHERE email = ? LIMIT 1');
        $exists->execute([$email]);
        if ($exists->fetch()) {
            Http::error('EMAIL_TAKEN', 'An account with this email already exists.', 409);
        }

        $friendCode = self::generateUniqueFriendCode($pdo);
        $hash = password_hash($password, PASSWORD_BCRYPT);
        $ins = $pdo->prepare(
            'INSERT INTO dm_users (email, password_hash, friend_code, notification_style, profile_completed, last_active_at)
             VALUES (?, ?, ?, ?, 0, UTC_TIMESTAMP())'
        );
        $ins->execute([$email, $hash, $friendCode, 'MALE']);
        $userId = (int)$pdo->lastInsertId();

        self::respondWithSession($pdo, $userId, 201);
    }

    public static function login(): void
    {
        $in = Http::jsonInput();
        $email = strtolower(trim((string)($in['email'] ?? '')));
        $password = (string)($in['password'] ?? '');

        $pdo = Db::pdo();
        $stmt = $pdo->prepare('SELECT * FROM dm_users WHERE email = ? LIMIT 1');
        $stmt->execute([$email]);
        $user = $stmt->fetch();
        if (!$user || empty($user['password_hash']) || !password_verify($password, (string)$user['password_hash'])) {
            Http::error('INVALID_CREDENTIALS', 'Invalid email or password.', 401);
        }
        if ((int)$user['is_suspended'] === 1) {
            Http::error('ACCOUNT_SUSPENDED', 'Your account has been suspended.', 403);
        }

        $pdo->prepare('UPDATE dm_users SET last_active_at = UTC_TIMESTAMP() WHERE id = ?')->execute([(int)$user['id']]);
        self::respondWithSession($pdo, (int)$user['id'], 200);
    }

    public static function google(): void
    {
        $in = Http::jsonInput();
        $idToken = trim((string)($in['idToken'] ?? ''));
        $google = Jwt::verifyGoogleIdToken($idToken);
        if ($google === null) {
            Http::error('INVALID_GOOGLE_TOKEN', 'Could not verify Google Sign-In token.', 401);
        }

        $pdo = Db::pdo();
        $stmt = $pdo->prepare('SELECT * FROM dm_users WHERE google_sub = ? OR (email = ? AND is_admin = 0) LIMIT 1');
        $stmt->execute([$google['sub'], $google['email']]);
        $user = $stmt->fetch();

        if ($user) {
            if ((int)$user['is_suspended'] === 1) {
                Http::error('ACCOUNT_SUSPENDED', 'Your account has been suspended.', 403);
            }
            if (empty($user['google_sub'])) {
                // Google verified ownership of this email: clear any unverified pre-registered password and revoke its tokens
                $pdo->prepare('UPDATE dm_users SET google_sub = ?, password_hash = NULL, last_active_at = UTC_TIMESTAMP() WHERE id = ?')
                    ->execute([$google['sub'], (int)$user['id']]);
                $pdo->prepare('UPDATE dm_refresh_tokens SET revoked_at = UTC_TIMESTAMP() WHERE user_id = ?')
                    ->execute([(int)$user['id']]);
            } else {
                $pdo->prepare('UPDATE dm_users SET last_active_at = UTC_TIMESTAMP() WHERE id = ?')
                    ->execute([(int)$user['id']]);
            }
            self::respondWithSession($pdo, (int)$user['id'], 200);
        }

        $friendCode = self::generateUniqueFriendCode($pdo);
        $ins = $pdo->prepare(
            'INSERT INTO dm_users (email, google_sub, display_name, friend_code, notification_style, profile_completed, last_active_at)
             VALUES (?, ?, ?, ?, ?, 0, UTC_TIMESTAMP())'
        );
        $ins->execute([$google['email'], $google['sub'], $google['name'], $friendCode, 'MALE']);
        $userId = (int)$pdo->lastInsertId();

        self::respondWithSession($pdo, $userId, 201);
    }

    public static function refresh(): void
    {
        $in = Http::jsonInput();
        $raw = trim((string)($in['refreshToken'] ?? ''));
        if ($raw === '') {
            Http::error('INVALID_REFRESH_TOKEN', 'Missing refresh token.', 401);
        }
        $hash = hash('sha256', $raw);
        $pdo = Db::pdo();
        $stmt = $pdo->prepare(
            'SELECT rt.id AS rt_id, rt.user_id, u.is_admin, u.is_suspended
             FROM dm_refresh_tokens rt
             JOIN dm_users u ON u.id = rt.user_id
             WHERE rt.token_hash = ? AND rt.revoked_at IS NULL AND rt.expires_at > UTC_TIMESTAMP()
             LIMIT 1'
        );
        $stmt->execute([$hash]);
        $row = $stmt->fetch();
        if (!$row) {
            Http::error('INVALID_REFRESH_TOKEN', 'Refresh token expired or invalid.', 401);
        }
        if ((int)$row['is_suspended'] === 1) {
            Http::error('ACCOUNT_SUSPENDED', 'Your account has been suspended.', 403);
        }

        // Rotate refresh token
        $pdo->prepare('UPDATE dm_refresh_tokens SET revoked_at = UTC_TIMESTAMP() WHERE id = ?')->execute([(int)$row['rt_id']]);
        $userId = (int)$row['user_id'];
        $newRefresh = self::issueRefreshToken($pdo, $userId);
        $newAccess = Jwt::issueAccessToken($userId, (int)$row['is_admin'] === 1);

        Http::respond([
            'accessToken' => $newAccess,
            'refreshToken' => $newRefresh,
        ]);
    }

    public static function logout(): void
    {
        $in = Http::jsonInput();
        $raw = trim((string)($in['refreshToken'] ?? ''));
        if ($raw !== '') {
            $hash = hash('sha256', $raw);
            Db::pdo()->prepare('UPDATE dm_refresh_tokens SET revoked_at = UTC_TIMESTAMP() WHERE token_hash = ?')->execute([$hash]);
        }
        Http::respond(['ok' => true]);
    }

    private static function respondWithSession(PDO $pdo, int $userId, int $status): void
    {
        SchemaUpgrader::ensure($pdo);
        $stmt = $pdo->prepare(
            'SELECT id, email, username, display_name, friend_code, notification_style,
                    referral_points, referred_by_user_id,
                    profile_completed, is_admin, is_suspended, created_at, last_active_at
             FROM dm_users WHERE id = ? LIMIT 1'
        );
        $stmt->execute([$userId]);
        $user = $stmt->fetch();
        $access = Jwt::issueAccessToken($userId, (int)$user['is_admin'] === 1);
        $refresh = self::issueRefreshToken($pdo, $userId);

        Http::respond([
            'accessToken' => $access,
            'refreshToken' => $refresh,
            'user' => AuthMiddleware::formatUser($user),
        ], $status);
    }

    private static function issueRefreshToken(PDO $pdo, int $userId): string
    {
        $raw = bin2hex(random_bytes(32));
        $hash = hash('sha256', $raw);
        $ttl = Config::getInt('JWT_REFRESH_TTL_SECONDS', 2592000);
        $expires = gmdate('Y-m-d H:i:s', time() + $ttl);
        $pdo->prepare('INSERT INTO dm_refresh_tokens (user_id, token_hash, expires_at) VALUES (?, ?, ?)')
            ->execute([$userId, $hash, $expires]);
        return $raw;
    }

    public static function generateUniqueFriendCode(PDO $pdo): string
    {
        $alphabet = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
        for ($attempt = 0; $attempt < 15; $attempt++) {
            $code = '';
            for ($i = 0; $i < 8; $i++) {
                $code .= $alphabet[random_int(0, strlen($alphabet) - 1)];
            }
            $chk = $pdo->prepare('SELECT id FROM dm_users WHERE friend_code = ? LIMIT 1');
            $chk->execute([$code]);
            if (!$chk->fetch()) {
                return $code;
            }
        }
        return strtoupper(bin2hex(random_bytes(5)));
    }
}
