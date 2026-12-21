<?php
declare(strict_types=1);

final class ProfileController
{
    public static function me(): void
    {
        $user = AuthMiddleware::requireUser();
        Http::respond(['user' => AuthMiddleware::formatUser($user)]);
    }

    public static function setup(): void
    {
        $user = AuthMiddleware::requireUser();
        $in = Http::jsonInput();

        $displayName = trim((string)($in['displayName'] ?? ''));
        $username = strtolower(trim((string)($in['username'] ?? '')));
        $username = ltrim($username, '@');
        $style = strtoupper(trim((string)($in['notificationStyle'] ?? '')));

        if ($displayName === '' || mb_strlen($displayName) > 60) {
            Http::error('INVALID_DISPLAY_NAME', 'Display name must be 1 to 60 characters.', 400);
        }
        if (!preg_match('/^[a-z0-9_]{3,24}$/', $username)) {
            Http::error('INVALID_USERNAME', 'Username must be 3-24 lowercase letters, numbers, or underscores.', 400);
        }
        if ($style !== 'FEMALE' && $style !== 'MALE') {
            Http::error('INVALID_STYLE', 'Notification style must be FEMALE or MALE.', 400);
        }

        $pdo = Db::pdo();
        $chk = $pdo->prepare('SELECT id FROM dm_users WHERE username = ? AND id != ? LIMIT 1');
        $chk->execute([$username, (int)$user['id']]);
        if ($chk->fetch()) {
            Http::error('USERNAME_TAKEN', 'That @username is already taken.', 409);
        }

        $upd = $pdo->prepare(
            'UPDATE dm_users SET display_name = ?, username = ?, notification_style = ?, profile_completed = 1 WHERE id = ?'
        );
        $upd->execute([$displayName, $username, $style, (int)$user['id']]);

        $stmt = $pdo->prepare(
            'SELECT id, email, username, display_name, friend_code, notification_style,
                    referral_points, referred_by_user_id,
                    profile_completed, is_admin, is_suspended, created_at, last_active_at
             FROM dm_users WHERE id = ? LIMIT 1'
        );
        $stmt->execute([(int)$user['id']]);
        Http::respond(['user' => AuthMiddleware::formatUser($stmt->fetch())]);
    }

    public static function updateMe(): void
    {
        $user = AuthMiddleware::requireUser();
        $in = Http::jsonInput();
        $pdo = Db::pdo();

        $displayName = array_key_exists('displayName', $in)
            ? trim((string)$in['displayName'])
            : (string)$user['display_name'];
        $style = array_key_exists('notificationStyle', $in)
            ? strtoupper(trim((string)$in['notificationStyle']))
            : (string)$user['notification_style'];

        if ($displayName === '' || mb_strlen($displayName) > 60) {
            Http::error('INVALID_DISPLAY_NAME', 'Display name must be 1 to 60 characters.', 400);
        }
        if ($style !== 'FEMALE' && $style !== 'MALE') {
            Http::error('INVALID_STYLE', 'Notification style must be FEMALE or MALE.', 400);
        }

        $pdo->prepare('UPDATE dm_users SET display_name = ?, notification_style = ? WHERE id = ?')
            ->execute([$displayName, $style, (int)$user['id']]);

        $stmt = $pdo->prepare(
            'SELECT id, email, username, display_name, friend_code, notification_style,
                    referral_points, referred_by_user_id,
                    profile_completed, is_admin, is_suspended, created_at, last_active_at
             FROM dm_users WHERE id = ? LIMIT 1'
        );
        $stmt->execute([(int)$user['id']]);
        Http::respond(['user' => AuthMiddleware::formatUser($stmt->fetch())]);
    }

    public static function awards(): void
    {
        $user = AuthMiddleware::requireUser();
        $uid = (int)$user['id'];
        $pdo = Db::pdo();

        $stmt = $pdo->prepare(
            'SELECT id, challenge_id, period_key, challenge_title, rank_position, points, created_at
             FROM dm_challenge_awards
             WHERE user_id = ?
             ORDER BY created_at DESC, id DESC
             LIMIT 50'
        );
        $stmt->execute([$uid]);
        $awards = array_map(static fn(array $r) => [
            'id' => (int)$r['id'],
            'challengeId' => (int)$r['challenge_id'],
            'periodKey' => (string)$r['period_key'],
            'challengeTitle' => (string)$r['challenge_title'],
            'rankPosition' => (int)$r['rank_position'],
            'points' => (int)$r['points'],
            'createdAt' => (string)$r['created_at'],
        ], $stmt->fetchAll());

        $refCountStmt = $pdo->prepare('SELECT COUNT(*) FROM dm_users WHERE referred_by_user_id = ?');
        $refCountStmt->execute([$uid]);
        $referredCount = (int)$refCountStmt->fetchColumn();

        Http::respond([
            'awards' => $awards,
            'referralPoints' => (int)($user['referral_points'] ?? 0),
            'referredCount' => $referredCount,
        ]);
    }

    public static function claimReferral(): void
    {
        $me = AuthMiddleware::requireUser();
        $meId = (int)$me['id'];
        if (!empty($me['referred_by_user_id'])) {
            Http::error('REFERRAL_ALREADY_CLAIMED', 'You have already redeemed a friend referral code.', 409);
        }

        $in = Http::jsonInput();
        $code = strtoupper(trim((string)($in['friendCode'] ?? '')));
        if ($code === '') {
            Http::error('INVALID_CODE', 'Enter a valid friend invite code.', 400);
        }

        $pdo = Db::pdo();
        $stmt = $pdo->prepare('SELECT id, display_name, username FROM dm_users WHERE friend_code = ? AND is_admin = 0 AND is_suspended = 0 LIMIT 1');
        $stmt->execute([$code]);
        $inviter = $stmt->fetch();
        if (!$inviter) {
            Http::error('USER_NOT_FOUND', 'No DayMark user found with that invite code.', 404);
        }
        $inviterId = (int)$inviter['id'];
        if ($inviterId === $meId) {
            Http::error('INVALID_REFERRAL', 'You cannot claim your own invite code.', 400);
        }

        $pdo->beginTransaction();
        try {
            $upd = $pdo->prepare('UPDATE dm_users SET referred_by_user_id = ?, referral_points = referral_points + 10 WHERE id = ? AND referred_by_user_id IS NULL');
            $upd->execute([$inviterId, $meId]);
            if ($upd->rowCount() === 0) {
                $pdo->rollBack();
                Http::error('REFERRAL_ALREADY_CLAIMED', 'You have already redeemed a friend referral code.', 409);
            }
            $pdo->prepare('UPDATE dm_users SET referral_points = referral_points + 25 WHERE id = ?')->execute([$inviterId]);
            $pdo->commit();
        } catch (Throwable $e) {
            if ($pdo->inTransaction()) {
                $pdo->rollBack();
            }
            throw $e;
        }

        $meFresh = $pdo->prepare(
            'SELECT id, email, username, display_name, friend_code, notification_style,
                    referral_points, referred_by_user_id,
                    profile_completed, is_admin, is_suspended, created_at, last_active_at
             FROM dm_users WHERE id = ? LIMIT 1'
        );
        $meFresh->execute([$meId]);

        Http::respond([
            'ok' => true,
            'inviterName' => (string)$inviter['display_name'],
            'inviterPointsAwarded' => 25,
            'yourBonusPoints' => 10,
            'user' => AuthMiddleware::formatUser($meFresh->fetch()),
        ]);
    }

    public static function registerDeviceToken(): void
    {
        $user = AuthMiddleware::requireUser();
        $in = Http::jsonInput();
        $token = trim((string)($in['fcmToken'] ?? ''));
        if ($token === '' || strlen($token) > 512) {
            Http::error('INVALID_TOKEN', 'Valid FCM token is required.', 400);
        }

        $pdo = Db::pdo();
        $stmt = $pdo->prepare(
            'INSERT INTO dm_device_tokens (user_id, fcm_token, platform, updated_at)
             VALUES (?, ?, ?, UTC_TIMESTAMP())
             ON DUPLICATE KEY UPDATE user_id = VALUES(user_id), updated_at = UTC_TIMESTAMP()'
        );
        $stmt->execute([(int)$user['id'], $token, 'android']);
        Http::respond(['ok' => true]);
    }

    public static function deleteMe(): void
    {
        $user = AuthMiddleware::requireUser();
        if ((int)$user['is_admin'] === 1) {
            Http::error('FORBIDDEN', 'Admin accounts cannot be self-deleted from the mobile app.', 403);
        }
        $pdo = Db::pdo();
        $pdo->prepare('DELETE FROM dm_users WHERE id = ?')->execute([(int)$user['id']]);
        Http::respond(['ok' => true]);
    }
}
