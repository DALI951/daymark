<?php
declare(strict_types=1);

final class AdminController
{
    public static function login(): void
    {
        $in = Http::jsonInput();
        $email = strtolower(trim((string)($in['email'] ?? '')));
        $password = (string)($in['password'] ?? '');

        $pdo = Db::pdo();
        $stmt = $pdo->prepare('SELECT * FROM dm_users WHERE email = ? LIMIT 1');
        $stmt->execute([$email]);
        $user = $stmt->fetch();

        // Auto-bootstrap initial admin from .env on first login if not yet in DB
        if (!$user) {
            $envEmail = strtolower(trim(Config::get('ADMIN_EMAIL', '')));
            $envHash = trim(Config::get('ADMIN_PASSWORD_HASH', ''));
            if ($envEmail !== '' && $envHash !== '' && $email === $envEmail && password_verify($password, $envHash)) {
                $code = AuthController::generateUniqueFriendCode($pdo);
                $pdo->prepare(
                    'INSERT INTO dm_users (email, password_hash, username, display_name, friend_code, notification_style, profile_completed, is_admin, last_active_at)
                     VALUES (?, ?, ?, ?, ?, ?, 1, 1, UTC_TIMESTAMP())'
                )->execute([$envEmail, $envHash, 'daymark_admin', 'DayMark Admin', $code, 'MALE']);
                $stmt->execute([$email]);
                $user = $stmt->fetch();
            }
        }

        if (!$user || (int)$user['is_admin'] !== 1 || empty($user['password_hash']) || !password_verify($password, (string)$user['password_hash'])) {
            Http::error('INVALID_ADMIN_CREDENTIALS', 'Invalid admin email or password.', 401);
        }
        if ((int)$user['is_suspended'] === 1) {
            Http::error('ACCOUNT_SUSPENDED', 'Admin account is suspended.', 403);
        }

        $pdo->prepare('UPDATE dm_users SET last_active_at = UTC_TIMESTAMP() WHERE id = ?')->execute([(int)$user['id']]);
        $token = Jwt::issueAccessToken((int)$user['id'], true);
        Http::respond([
            'accessToken' => $token,
            'admin' => AuthMiddleware::formatUser($user),
        ]);
    }

    public static function overview(): void
    {
        AuthMiddleware::requireUser(true);
        $pdo = Db::pdo();
        $todayEpoch = (int)floor(time() / 86400);

        $totalUsers = (int)$pdo->query('SELECT COUNT(*) FROM dm_users WHERE is_admin = 0')->fetchColumn();
        $dau = (int)$pdo->query('SELECT COUNT(*) FROM dm_users WHERE is_admin = 0 AND last_active_at >= (UTC_TIMESTAMP() - INTERVAL 1 DAY)')->fetchColumn();
        $wau = (int)$pdo->query('SELECT COUNT(*) FROM dm_users WHERE is_admin = 0 AND last_active_at >= (UTC_TIMESTAMP() - INTERVAL 7 DAY)')->fetchColumn();
        $totalHabits = (int)$pdo->query('SELECT COUNT(*) FROM dm_habits WHERE is_archived = 0')->fetchColumn();

        $chkStmt = $pdo->prepare('SELECT COUNT(*) FROM dm_habit_logs WHERE epoch_day = ? AND is_completed = 1');
        $chkStmt->execute([$todayEpoch]);
        $personalToday = (int)$chkStmt->fetchColumn();

        $cChkStmt = $pdo->prepare('SELECT COUNT(*) FROM dm_challenge_checkins WHERE epoch_day = ? AND is_completed = 1');
        $cChkStmt->execute([$todayEpoch]);
        $challengeToday = (int)$cChkStmt->fetchColumn();

        $activeChallenges = (int)$pdo->query('SELECT COUNT(*) FROM dm_challenges WHERE status = "ACTIVE"')->fetchColumn();
        $completedChallenges = (int)$pdo->query('SELECT COUNT(*) FROM dm_challenges WHERE status = "COMPLETED"')->fetchColumn();

        $femaleCount = (int)$pdo->query('SELECT COUNT(*) FROM dm_users WHERE is_admin = 0 AND notification_style = "FEMALE"')->fetchColumn();
        $maleCount = (int)$pdo->query('SELECT COUNT(*) FROM dm_users WHERE is_admin = 0 AND notification_style = "MALE"')->fetchColumn();

        $trendRows = $pdo->query(
            'SELECT DATE(created_at) AS d, COUNT(*) AS cnt
             FROM dm_users
             WHERE is_admin = 0 AND created_at >= (UTC_DATE() - INTERVAL 13 DAY)
             GROUP BY DATE(created_at)
             ORDER BY d ASC'
        )->fetchAll();
        $byDate = [];
        foreach ($trendRows as $tr) {
            $byDate[(string)$tr['d']] = (int)$tr['cnt'];
        }
        $signupsLast14Days = [];
        for ($i = 13; $i >= 0; $i--) {
            $day = gmdate('Y-m-d', time() - $i * 86400);
            $signupsLast14Days[] = [
                'date' => $day,
                'count' => $byDate[$day] ?? 0,
            ];
        }

        Http::respond([
            'totalUsers' => $totalUsers,
            'dau' => $dau,
            'wau' => $wau,
            'totalHabits' => $totalHabits,
            'checkinsToday' => $personalToday + $challengeToday,
            'activeChallenges' => $activeChallenges,
            'completedChallenges' => $completedChallenges,
            'genderBreakdown' => [
                'female' => $femaleCount,
                'male' => $maleCount,
            ],
            'signupsLast14Days' => $signupsLast14Days,
        ]);
    }

    public static function listUsers(): void
    {
        AuthMiddleware::requireUser(true);
        $pdo = Db::pdo();

        $q = trim((string)($_GET['q'] ?? ''));
        $style = strtoupper(trim((string)($_GET['style'] ?? '')));
        $page = max(1, (int)($_GET['page'] ?? 1));
        $limit = 50;
        $offset = ($page - 1) * $limit;

        $where = ['u.is_admin = 0'];
        $params = [];
        if ($q !== '') {
            $like = '%' . strtolower(ltrim($q, '@')) . '%';
            $where[] = '(LOWER(u.email) LIKE ? OR LOWER(COALESCE(u.username, "")) LIKE ? OR LOWER(u.display_name) LIKE ?)';
            $params[] = $like;
            $params[] = $like;
            $params[] = $like;
        }
        if ($style === 'FEMALE' || $style === 'MALE') {
            $where[] = 'u.notification_style = ?';
            $params[] = $style;
        }
        $whereSql = implode(' AND ', $where);

        $cntStmt = $pdo->prepare("SELECT COUNT(*) FROM dm_users u WHERE {$whereSql}");
        $cntStmt->execute($params);
        $total = (int)$cntStmt->fetchColumn();

        $sql = "SELECT u.id, u.email, u.username, u.display_name, u.friend_code, u.notification_style,
                       u.profile_completed, u.is_suspended, u.created_at, u.last_active_at,
                       (SELECT COUNT(*) FROM dm_habits h WHERE h.user_id = u.id AND h.is_archived = 0) AS habit_count,
                       (SELECT COUNT(*) FROM dm_friendships f WHERE (f.requester_id = u.id OR f.addressee_id = u.id) AND f.status = 'ACCEPTED') AS friend_count,
                       (SELECT COUNT(*) FROM dm_challenge_members cm WHERE cm.user_id = u.id AND cm.status = 'ACCEPTED') AS challenge_count
                FROM dm_users u
                WHERE {$whereSql}
                ORDER BY u.created_at DESC
                LIMIT {$limit} OFFSET {$offset}";
        $stmt = $pdo->prepare($sql);
        $stmt->execute($params);

        $users = array_map(static fn(array $r) => [
            'id' => (int)$r['id'],
            'email' => (string)$r['email'],
            'username' => $r['username'],
            'displayName' => (string)$r['display_name'],
            'friendCode' => (string)$r['friend_code'],
            'notificationStyle' => (string)$r['notification_style'],
            'profileCompleted' => (int)$r['profile_completed'] === 1,
            'isSuspended' => (int)$r['is_suspended'] === 1,
            'createdAt' => (string)$r['created_at'],
            'lastActiveAt' => (string)$r['last_active_at'],
            'habitCount' => (int)$r['habit_count'],
            'friendCount' => (int)$r['friend_count'],
            'challengeCount' => (int)$r['challenge_count'],
        ], $stmt->fetchAll());

        Http::respond([
            'users' => $users,
            'total' => $total,
            'page' => $page,
        ]);
    }

    public static function setSuspended(int $targetUserId): void
    {
        $admin = AuthMiddleware::requireUser(true);
        if ((int)$admin['id'] === $targetUserId) {
            Http::error('INVALID_ACTION', 'Cannot suspend your own admin account.', 400);
        }
        $in = Http::jsonInput();
        $suspended = !empty($in['suspended']) ? 1 : 0;

        $pdo = Db::pdo();
        $pdo->prepare('UPDATE dm_users SET is_suspended = ? WHERE id = ? AND is_admin = 0')->execute([$suspended, $targetUserId]);
        if ($suspended === 1) {
            $pdo->prepare('UPDATE dm_refresh_tokens SET revoked_at = UTC_TIMESTAMP() WHERE user_id = ?')->execute([$targetUserId]);
        }
        Http::respond(['ok' => true, 'isSuspended' => $suspended === 1]);
    }

    public static function resetPassword(int $targetUserId): void
    {
        AuthMiddleware::requireUser(true);
        $in = Http::jsonInput();
        $newPassword = (string)($in['newPassword'] ?? '');
        if (strlen($newPassword) < 6) {
            Http::error('WEAK_PASSWORD', 'New password must be at least 6 characters.', 400);
        }

        $pdo = Db::pdo();
        $hash = password_hash($newPassword, PASSWORD_BCRYPT);
        $stmt = $pdo->prepare('UPDATE dm_users SET password_hash = ? WHERE id = ? AND is_admin = 0');
        $stmt->execute([$hash, $targetUserId]);
        $pdo->prepare('UPDATE dm_refresh_tokens SET revoked_at = UTC_TIMESTAMP() WHERE user_id = ?')->execute([$targetUserId]);
        Http::respond(['ok' => true]);
    }

    public static function deleteUser(int $targetUserId): void
    {
        $admin = AuthMiddleware::requireUser(true);
        if ((int)$admin['id'] === $targetUserId) {
            Http::error('INVALID_ACTION', 'Cannot delete your own admin account.', 400);
        }
        $pdo = Db::pdo();
        $pdo->prepare('DELETE FROM dm_users WHERE id = ? AND is_admin = 0')->execute([$targetUserId]);
        Http::respond(['ok' => true]);
    }

    public static function listChallenges(): void
    {
        $admin = AuthMiddleware::requireUser(true);
        $pdo = Db::pdo();
        $rows = $pdo->query('SELECT id FROM dm_challenges ORDER BY created_at DESC LIMIT 100')->fetchAll(PDO::FETCH_COLUMN);
        $items = [];
        foreach ($rows as $cid) {
            $items[] = ChallengesController::buildChallengeDetail($pdo, (int)$cid, (int)$admin['id']);
        }
        Http::respond(['challenges' => $items]);
    }

    public static function listBroadcasts(): void
    {
        AuthMiddleware::requireUser(true);
        $rows = Db::pdo()->query(
            'SELECT id, target_type, target_user_id, title, body, sent_count, created_at
             FROM dm_admin_broadcasts
             ORDER BY created_at DESC
             LIMIT 30'
        )->fetchAll();
        $items = array_map(static fn(array $r) => [
            'id' => (int)$r['id'],
            'target' => (string)$r['target_type'],
            'targetUserId' => $r['target_user_id'] !== null ? (int)$r['target_user_id'] : null,
            'title' => (string)$r['title'],
            'body' => (string)$r['body'],
            'sentCount' => (int)$r['sent_count'],
            'createdAt' => (string)$r['created_at'],
        ], $rows);
        Http::respond(['broadcasts' => $items]);
    }

    public static function sendBroadcast(): void
    {
        $admin = AuthMiddleware::requireUser(true);
        $in = Http::jsonInput();

        $target = strtoupper(trim((string)($in['target'] ?? 'ALL')));
        if (!in_array($target, ['ALL', 'FEMALE', 'MALE', 'USER'], true)) {
            Http::error('INVALID_TARGET', 'Target must be ALL, FEMALE, MALE, or USER.', 400);
        }
        $title = trim((string)($in['title'] ?? ''));
        $body = trim((string)($in['body'] ?? ''));
        if ($title === '' || $body === '') {
            Http::error('INVALID_MESSAGE', 'Title and body are required.', 400);
        }

        $pdo = Db::pdo();
        $targetUserId = null;
        if ($target === 'USER') {
            $targetUserId = (int)($in['targetUserId'] ?? 0);
            if ($targetUserId <= 0) {
                Http::error('INVALID_USER', 'targetUserId is required when target is USER.', 400);
            }
            $chkU = $pdo->prepare('SELECT id FROM dm_users WHERE id = ? AND is_admin = 0 AND is_suspended = 0 LIMIT 1');
            $chkU->execute([$targetUserId]);
            if (!$chkU->fetch()) {
                Http::error('USER_NOT_FOUND', 'Active target user not found.', 404);
            }
            $userIds = [$targetUserId];
        } elseif ($target === 'FEMALE' || $target === 'MALE') {
            $s = $pdo->prepare('SELECT id FROM dm_users WHERE is_admin = 0 AND is_suspended = 0 AND notification_style = ?');
            $s->execute([$target]);
            $userIds = array_map('intval', $s->fetchAll(PDO::FETCH_COLUMN));
        } else {
            $userIds = array_map('intval', $pdo->query('SELECT id FROM dm_users WHERE is_admin = 0 AND is_suspended = 0')->fetchAll(PDO::FETCH_COLUMN));
        }

        $sentCount = FcmService::sendToUsers($userIds, $title, $body, ['type' => 'ADMIN_BROADCAST']);

        $ins = $pdo->prepare(
            'INSERT INTO dm_admin_broadcasts (admin_id, target_type, target_user_id, title, body, sent_count)
             VALUES (?, ?, ?, ?, ?, ?)'
        );
        $ins->execute([(int)$admin['id'], $target, $targetUserId, mb_substr($title, 0, 160), mb_substr($body, 0, 500), $sentCount]);

        Http::respond([
            'broadcastId' => (int)$pdo->lastInsertId(),
            'recipientCount' => count($userIds),
            'sentCount' => $sentCount,
        ], 201);
    }
}
