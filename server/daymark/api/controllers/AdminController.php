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

    public static function downloads(): void
    {
        AuthMiddleware::requireAdmin();
        $pdo = Db::pdo();

        try {
            $total = (int)$pdo->query('SELECT COUNT(*) FROM dm_download_events')->fetchColumn();
            $last7d = (int)$pdo->query('SELECT COUNT(*) FROM dm_download_events WHERE created_at >= (UTC_TIMESTAMP() - INTERVAL 7 DAY)')->fetchColumn();
            $last30d = (int)$pdo->query('SELECT COUNT(*) FROM dm_download_events WHERE created_at >= (UTC_TIMESTAMP() - INTERVAL 30 DAY)')->fetchColumn();

            $top7d = array_map(
                static fn(array $r) => ['source' => (string)$r['source_ref'], 'count' => (int)$r['cnt']],
                $pdo->query(
                    'SELECT source_ref, COUNT(*) AS cnt FROM dm_download_events
                     WHERE created_at >= (UTC_TIMESTAMP() - INTERVAL 7 DAY)
                     GROUP BY source_ref ORDER BY cnt DESC LIMIT 12'
                )->fetchAll()
            );
            $top30d = array_map(
                static fn(array $r) => ['source' => (string)$r['source_ref'], 'count' => (int)$r['cnt']],
                $pdo->query(
                    'SELECT source_ref, COUNT(*) AS cnt FROM dm_download_events
                     WHERE created_at >= (UTC_TIMESTAMP() - INTERVAL 30 DAY)
                     GROUP BY source_ref ORDER BY cnt DESC LIMIT 12'
                )->fetchAll()
            );
            $platforms30d = array_map(
                static fn(array $r) => ['platform' => (string)$r['platform'], 'count' => (int)$r['cnt']],
                $pdo->query(
                    'SELECT platform, COUNT(*) AS cnt FROM dm_download_events
                     WHERE created_at >= (UTC_TIMESTAMP() - INTERVAL 30 DAY)
                     GROUP BY platform ORDER BY cnt DESC'
                )->fetchAll()
            );

            $trendRows = $pdo->query(
                'SELECT DATE(created_at) AS d, COUNT(*) AS cnt FROM dm_download_events
                 WHERE created_at >= (UTC_DATE() - INTERVAL 13 DAY)
                 GROUP BY DATE(created_at) ORDER BY d ASC'
            )->fetchAll();
            $byDate = [];
            foreach ($trendRows as $tr) {
                $byDate[(string)$tr['d']] = (int)$tr['cnt'];
            }
            $daily = [];
            for ($i = 13; $i >= 0; $i--) {
                $day = gmdate('Y-m-d', time() - $i * 86400);
                $daily[] = ['date' => $day, 'count' => $byDate[$day] ?? 0];
            }

            Http::respond([
                'totalDownloads' => $total,
                'downloads7d' => $last7d,
                'downloads30d' => $last30d,
                'topSources7d' => $top7d,
                'topSources30d' => $top30d,
                'platforms30d' => $platforms30d,
                'dailyLast14Days' => $daily,
            ]);
        } catch (Throwable $e) {
            Http::respond([
                'totalDownloads' => 0,
                'downloads7d' => 0,
                'downloads30d' => 0,
                'topSources7d' => [],
                'topSources30d' => [],
                'platforms30d' => [],
                'dailyLast14Days' => [],
            ]);
        }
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

    public static function challengeGrid(int $challengeId): void
    {
        AuthMiddleware::requireAdmin();
        $daysParam = max(1, min(60, (int)($_GET['days'] ?? 14)));
        $pdo = Db::pdo();
        Http::respond(self::buildChallengeGrid($pdo, $challengeId, $daysParam));
    }

    public static function setChallengeCheckin(int $challengeId): void
    {
        AuthMiddleware::requireAdmin();
        $in = Http::jsonInput();
        $userId = (int)($in['userId'] ?? 0);
        if ($userId <= 0 || !isset($in['epochDay']) || !is_numeric($in['epochDay'])) {
            Http::error('INVALID_INPUT', 'userId and epochDay are required.', 400);
        }
        $epochDay = (int)$in['epochDay'];
        $completed = !empty($in['completed']);
        $daysParam = max(1, min(60, (int)($in['days'] ?? 14)));

        $pdo = Db::pdo();
        $pdo->beginTransaction();
        try {
            $cStmt = $pdo->prepare('SELECT * FROM dm_challenges WHERE id = ? FOR UPDATE');
            $cStmt->execute([$challengeId]);
            $c = $cStmt->fetch();
            if (!$c) {
                $pdo->rollBack();
                Http::error('NOT_FOUND', 'Challenge not found.', 404);
            }
            $c = ChallengesController::syncChallengeLifecycle($pdo, $c);

            $mStmt = $pdo->prepare('SELECT id FROM dm_challenge_members WHERE challenge_id = ? AND user_id = ? AND status = "ACCEPTED" LIMIT 1');
            $mStmt->execute([$challengeId, $userId]);
            if (!$mStmt->fetch()) {
                $pdo->rollBack();
                Http::error('MEMBER_NOT_FOUND', 'Accepted member not found in this challenge.', 404);
            }

            $todayEpoch = ChallengesController::todayEpochDayInTz((string)$c['timezone']);
            $startEpoch = (int)$c['start_epoch_day'];
            $maxDay = ($c['end_epoch_day'] !== null) ? min($todayEpoch, (int)$c['end_epoch_day']) : $todayEpoch;
            if ($epochDay < $startEpoch || $epochDay > $maxDay) {
                $pdo->rollBack();
                Http::error('INVALID_DAY', 'Selected day is outside this challenge range.', 400);
            }

            if ($completed) {
                $tracking = (string)$c['tracking_type'];
                $compCount = 1;
                $timerSec = 0;
                $checklistJson = '[]';
                if ($tracking === 'COUNT') {
                    $compCount = max(1, (int)$c['target_count']);
                } elseif ($tracking === 'TIMER') {
                    $timerSec = max(1, (int)$c['timer_target_minutes']) * 60;
                } elseif ($tracking === 'CHECKLIST') {
                    $items = json_decode((string)$c['checklist_items_json'], true);
                    $n = is_array($items) ? count($items) : 0;
                    $checklistJson = json_encode($n > 0 ? range(0, $n - 1) : []);
                    $compCount = $n;
                }

                $exStmt = $pdo->prepare(
                    'SELECT id, is_completed, checked_in_at FROM dm_challenge_checkins
                     WHERE challenge_id = ? AND user_id = ? AND epoch_day = ? LIMIT 1'
                );
                $exStmt->execute([$challengeId, $userId, $epochDay]);
                $existing = $exStmt->fetch();

                // Admin check-ins rank last for that day unless the member was already completed
                $nowUtc = new DateTimeImmutable('now', new DateTimeZone('UTC'));
                $maxAtStmt = $pdo->prepare(
                    'SELECT MAX(checked_in_at) FROM dm_challenge_checkins
                     WHERE challenge_id = ? AND epoch_day = ? AND is_completed = 1'
                );
                $maxAtStmt->execute([$challengeId, $epochDay]);
                $maxAt = $maxAtStmt->fetchColumn();
                $checkedAt = $nowUtc->format('Y-m-d H:i:s.u');
                if (is_string($maxAt) && $maxAt !== '' && $maxAt >= $checkedAt) {
                    $maxDt = new DateTimeImmutable($maxAt, new DateTimeZone('UTC'));
                    $checkedAt = $maxDt->modify('+1 millisecond')->format('Y-m-d H:i:s.u');
                }

                if ($existing) {
                    $keepAt = ((int)$existing['is_completed'] === 1 && !empty($existing['checked_in_at']))
                        ? (string)$existing['checked_in_at']
                        : $checkedAt;
                    $pdo->prepare(
                        'UPDATE dm_challenge_checkins
                         SET completed_count = ?, completed_checklist_json = ?, timer_seconds_spent = ?,
                             is_completed = 1, checked_in_at = ?
                         WHERE id = ?'
                    )->execute([$compCount, $checklistJson, $timerSec, $keepAt, (int)$existing['id']]);
                } else {
                    $pdo->prepare(
                        'INSERT INTO dm_challenge_checkins (
                            challenge_id, user_id, epoch_day, completed_count, completed_checklist_json,
                            timer_seconds_spent, is_completed, checked_in_at
                         ) VALUES (?, ?, ?, ?, ?, ?, 1, ?)'
                    )->execute([$challengeId, $userId, $epochDay, $compCount, $checklistJson, $timerSec, $checkedAt]);
                }
            } else {
                $pdo->prepare('DELETE FROM dm_challenge_checkins WHERE challenge_id = ? AND user_id = ? AND epoch_day = ?')
                    ->execute([$challengeId, $userId, $epochDay]);
            }

            ChallengesController::recalculateDayRanksAndTotals($pdo, $challengeId, $epochDay);
            $pdo->commit();
        } catch (Throwable $e) {
            if ($pdo->inTransaction()) {
                $pdo->rollBack();
            }
            throw $e;
        }

        Http::respond(['ok' => true, 'grid' => self::buildChallengeGrid($pdo, $challengeId, $daysParam)]);
    }

    public static function resetChallengeMember(int $challengeId, int $userId): void
    {
        AuthMiddleware::requireAdmin();
        $pdo = Db::pdo();
        $pdo->beginTransaction();
        try {
            $cStmt = $pdo->prepare('SELECT id FROM dm_challenges WHERE id = ? FOR UPDATE');
            $cStmt->execute([$challengeId]);
            if (!$cStmt->fetch()) {
                $pdo->rollBack();
                Http::error('NOT_FOUND', 'Challenge not found.', 404);
            }
            $mStmt = $pdo->prepare('SELECT id FROM dm_challenge_members WHERE challenge_id = ? AND user_id = ? AND status = "ACCEPTED" LIMIT 1');
            $mStmt->execute([$challengeId, $userId]);
            if (!$mStmt->fetch()) {
                $pdo->rollBack();
                Http::error('MEMBER_NOT_FOUND', 'Accepted member not found in this challenge.', 404);
            }

            $daysStmt = $pdo->prepare('SELECT DISTINCT epoch_day FROM dm_challenge_checkins WHERE challenge_id = ? AND user_id = ?');
            $daysStmt->execute([$challengeId, $userId]);
            $affectedDays = array_map('intval', $daysStmt->fetchAll(PDO::FETCH_COLUMN));

            $pdo->prepare('DELETE FROM dm_challenge_checkins WHERE challenge_id = ? AND user_id = ?')
                ->execute([$challengeId, $userId]);

            foreach ($affectedDays as $day) {
                ChallengesController::recalculateDayRanksAndTotals($pdo, $challengeId, $day);
            }
            if (empty($affectedDays)) {
                $pdo->prepare('UPDATE dm_challenge_members SET total_points = 0 WHERE challenge_id = ? AND user_id = ?')
                    ->execute([$challengeId, $userId]);
            }

            $pdo->commit();
        } catch (Throwable $e) {
            if ($pdo->inTransaction()) {
                $pdo->rollBack();
            }
            throw $e;
        }

        Http::respond(['ok' => true, 'clearedDays' => count($affectedDays)]);
    }

    public static function suspendChallengeMember(int $challengeId, int $userId): void
    {
        AuthMiddleware::requireAdmin();
        $in = Http::jsonInput();
        $pdo = Db::pdo();

        $mStmt = $pdo->prepare('SELECT id FROM dm_challenge_members WHERE challenge_id = ? AND user_id = ? AND status = "ACCEPTED" LIMIT 1');
        $mStmt->execute([$challengeId, $userId]);
        if (!$mStmt->fetch()) {
            Http::error('MEMBER_NOT_FOUND', 'Accepted member not found in this challenge.', 404);
        }

        $untilRaw = $in['until'] ?? null;
        if ($untilRaw === null || (is_string($untilRaw) && trim($untilRaw) === '')) {
            $pdo->prepare('UPDATE dm_challenge_members SET suspended_until = NULL, suspension_reason = "" WHERE challenge_id = ? AND user_id = ?')
                ->execute([$challengeId, $userId]);
            Http::respond(['ok' => true, 'suspendedUntil' => null, 'suspensionReason' => '']);
        }
        if (!is_string($untilRaw)) {
            Http::error('INVALID_DATE', 'Invalid suspension end date/time.', 400);
        }

        try {
            $untilUtc = (new DateTimeImmutable($untilRaw, new DateTimeZone('UTC')))->setTimezone(new DateTimeZone('UTC'));
        } catch (Throwable $e) {
            Http::error('INVALID_DATE', 'Invalid suspension end date/time.', 400);
            return;
        }

        $nowUtc = new DateTimeImmutable('now', new DateTimeZone('UTC'));
        if ($untilUtc <= $nowUtc) {
            Http::error('INVALID_DATE', 'Suspension end date/time must be in the future.', 400);
        }

        $reason = mb_substr(trim((string)($in['reason'] ?? '')), 0, 200);
        $pdo->prepare('UPDATE dm_challenge_members SET suspended_until = ?, suspension_reason = ? WHERE challenge_id = ? AND user_id = ?')
            ->execute([$untilUtc->format('Y-m-d H:i:s'), $reason, $challengeId, $userId]);

        Http::respond([
            'ok' => true,
            'suspendedUntil' => $untilUtc->format('Y-m-d\TH:i:s\Z'),
            'suspensionReason' => $reason,
        ]);
    }

    private static function buildChallengeGrid(PDO $pdo, int $challengeId, int $daysParam): array
    {
        $cStmt = $pdo->prepare('SELECT * FROM dm_challenges WHERE id = ? LIMIT 1');
        $cStmt->execute([$challengeId]);
        $c = $cStmt->fetch();
        if (!$c) {
            Http::error('NOT_FOUND', 'Challenge not found.', 404);
        }
        $c = ChallengesController::syncChallengeLifecycle($pdo, $c);
        $tz = (string)$c['timezone'];
        $todayEpoch = ChallengesController::todayEpochDayInTz($tz);
        $startEpoch = (int)$c['start_epoch_day'];
        $endDay = ($c['end_epoch_day'] !== null) ? min($todayEpoch, (int)$c['end_epoch_day']) : $todayEpoch;
        if ($endDay < $startEpoch) {
            $endDay = $startEpoch;
        }
        $firstDay = max($startEpoch, $endDay - $daysParam + 1);
        $days = range($firstDay, $endDay);

        $dateLabels = [];
        foreach ($days as $d) {
            $dateLabels[(string)$d] = gmdate('M j', $d * 86400);
        }

        $mStmt = $pdo->prepare(
            'SELECT cm.user_id, cm.status, cm.total_points, cm.suspended_until, cm.suspension_reason,
                    u.username, u.display_name
             FROM dm_challenge_members cm
             JOIN dm_users u ON u.id = cm.user_id
             WHERE cm.challenge_id = ? AND cm.status = "ACCEPTED"
             ORDER BY cm.total_points DESC, cm.joined_at ASC'
        );
        $mStmt->execute([$challengeId]);
        $members = $mStmt->fetchAll();

        $chkStmt = $pdo->prepare(
            'SELECT user_id, epoch_day FROM dm_challenge_checkins
             WHERE challenge_id = ? AND epoch_day BETWEEN ? AND ? AND is_completed = 1'
        );
        $chkStmt->execute([$challengeId, $firstDay, $endDay]);
        $doneMap = [];
        foreach ($chkStmt->fetchAll() as $r) {
            $doneMap[(int)$r['user_id']][(int)$r['epoch_day']] = true;
        }

        $membersOut = [];
        foreach ($members as $m) {
            $uid = (int)$m['user_id'];
            $cells = [];
            foreach ($days as $d) {
                $cells[(string)$d] = !empty($doneMap[$uid][$d]);
            }
            $suspIso = ChallengeRules::activeSuspendedIso($m['suspended_until'] ?? null);
            $membersOut[] = [
                'userId' => $uid,
                'username' => $m['username'],
                'displayName' => (string)$m['display_name'],
                'status' => (string)$m['status'],
                'totalPoints' => (int)$m['total_points'],
                'suspendedUntil' => $suspIso,
                'suspensionReason' => $suspIso !== null ? (string)($m['suspension_reason'] ?? '') : '',
                'cells' => $cells,
            ];
        }

        $openMin = $c['checkin_open_minute'] !== null ? (int)$c['checkin_open_minute'] : null;
        $closeMin = $c['checkin_close_minute'] !== null ? (int)$c['checkin_close_minute'] : null;

        return [
            'challenge' => [
                'id' => (int)$c['id'],
                'title' => (string)$c['title'],
                'timezone' => $tz,
                'todayEpochDay' => $todayEpoch,
                'startEpochDay' => $startEpoch,
                'endEpochDay' => $c['end_epoch_day'] !== null ? (int)$c['end_epoch_day'] : null,
                'status' => (string)$c['status'],
                'checkinOpenMinute' => $openMin,
                'checkinCloseMinute' => $closeMin,
                'windowLabel' => ChallengeRules::windowLabel($openMin, $closeMin),
            ],
            'days' => $days,
            'dateLabels' => $dateLabels,
            'members' => $membersOut,
        ];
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
