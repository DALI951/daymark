<?php
declare(strict_types=1);

final class AuthMiddleware
{
    public static function requireUser(bool $requireAdmin = false): array
    {
        $token = Http::bearerToken();
        if ($token === null) {
            Http::error('UNAUTHORIZED', 'Missing bearer token.', 401);
        }
        $claims = Jwt::verifyAccessToken($token);
        if ($claims === null) {
            Http::error('UNAUTHORIZED', 'Invalid or expired access token.', 401);
        }
        $userId = (int)$claims['sub'];
        $pdo = Db::pdo();
        SchemaUpgrader::ensure($pdo);
        $stmt = $pdo->prepare(
            'SELECT id, email, username, display_name, friend_code, notification_style,
                    referral_points, referred_by_user_id,
                    profile_completed, is_admin, is_suspended, created_at, last_active_at
             FROM dm_users WHERE id = ? LIMIT 1'
        );
        $stmt->execute([$userId]);
        $user = $stmt->fetch();
        if (!$user) {
            Http::error('UNAUTHORIZED', 'User not found.', 401);
        }
        if ((int)$user['is_suspended'] === 1) {
            Http::error('ACCOUNT_SUSPENDED', 'Your account has been suspended.', 403);
        }
        if ($requireAdmin && (int)$user['is_admin'] !== 1) {
            Http::error('FORBIDDEN', 'Admin access required.', 403);
        }
        // Keep last_active_at fresh (throttled cleanly to at most once per minute)
        $lastTs = strtotime((string)$user['last_active_at']) ?: 0;
        if (time() - $lastTs >= 60) {
            $upd = $pdo->prepare('UPDATE dm_users SET last_active_at = UTC_TIMESTAMP() WHERE id = ?');
            $upd->execute([$userId]);
        }
        return $user;
    }

    public static function requireAdmin(): array
    {
        return self::requireUser(true);
    }

    public static function formatUser(array $row): array
    {
        $baseUrl = rtrim(Config::get('PUBLIC_BASE_URL', 'https://modali.powerpme.com/daymark'), '/');
        return [
            'id' => (int)$row['id'],
            'email' => (string)$row['email'],
            'username' => $row['username'] !== null ? (string)$row['username'] : null,
            'displayName' => (string)$row['display_name'],
            'friendCode' => (string)$row['friend_code'],
            'inviteUrl' => $baseUrl . '/invite/' . rawurlencode((string)$row['friend_code']),
            'notificationStyle' => (string)$row['notification_style'],
            'referralPoints' => (int)($row['referral_points'] ?? 0),
            'hasClaimedReferral' => !empty($row['referred_by_user_id']),
            'profileCompleted' => (int)$row['profile_completed'] === 1,
            'isAdmin' => (int)$row['is_admin'] === 1,
            'isSuspended' => (int)$row['is_suspended'] === 1,
            'createdAt' => (string)$row['created_at'],
            'lastActiveAt' => (string)$row['last_active_at'],
        ];
    }
}
