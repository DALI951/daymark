<?php
declare(strict_types=1);

final class FriendsController
{
    public static function listAll(): void
    {
        $me = AuthMiddleware::requireUser();
        $meId = (int)$me['id'];
        $pdo = Db::pdo();

        // Accepted friends
        $fStmt = $pdo->prepare(
            'SELECT f.id AS friendship_id, u.id, u.username, u.display_name, u.friend_code, u.notification_style, u.last_active_at,
                    (SELECT COUNT(*) FROM dm_habit_friend_visibility v
                     JOIN dm_habits h ON h.id = v.habit_id
                     WHERE v.owner_id = ? AND v.friend_id = u.id AND v.can_view = 1 AND h.is_archived = 0) AS shared_by_me_count,
                    (SELECT COUNT(*) FROM dm_habit_friend_visibility v
                     JOIN dm_habits h ON h.id = v.habit_id
                     WHERE v.owner_id = u.id AND v.friend_id = ? AND v.can_view = 1 AND h.is_archived = 0) AS shared_with_me_count
             FROM dm_friendships f
             JOIN dm_users u ON u.id = IF(f.requester_id = ?, f.addressee_id, f.requester_id)
             WHERE (f.requester_id = ? OR f.addressee_id = ?) AND f.status = "ACCEPTED" AND u.is_suspended = 0
             ORDER BY u.display_name ASC'
        );
        $fStmt->execute([$meId, $meId, $meId, $meId, $meId]);
        $friends = array_map(static fn(array $r) => [
            'friendshipId' => (int)$r['friendship_id'],
            'userId' => (int)$r['id'],
            'username' => $r['username'],
            'displayName' => (string)$r['display_name'],
            'friendCode' => (string)$r['friend_code'],
            'notificationStyle' => (string)$r['notification_style'],
            'lastActiveAt' => (string)$r['last_active_at'],
            'sharedByMeCount' => (int)$r['shared_by_me_count'],
            'sharedWithMeCount' => (int)$r['shared_with_me_count'],
        ], $fStmt->fetchAll());

        // Incoming pending requests
        $inStmt = $pdo->prepare(
            'SELECT f.id AS request_id, f.created_at, u.id, u.username, u.display_name, u.friend_code
             FROM dm_friendships f
             JOIN dm_users u ON u.id = f.requester_id
             WHERE f.addressee_id = ? AND f.status = "PENDING" AND u.is_suspended = 0
             ORDER BY f.created_at DESC'
        );
        $inStmt->execute([$meId]);
        $incoming = array_map(static fn(array $r) => [
            'requestId' => (int)$r['request_id'],
            'userId' => (int)$r['id'],
            'username' => $r['username'],
            'displayName' => (string)$r['display_name'],
            'friendCode' => (string)$r['friend_code'],
            'createdAt' => (string)$r['created_at'],
        ], $inStmt->fetchAll());

        // Outgoing pending requests
        $outStmt = $pdo->prepare(
            'SELECT f.id AS request_id, f.created_at, u.id, u.username, u.display_name, u.friend_code
             FROM dm_friendships f
             JOIN dm_users u ON u.id = f.addressee_id
             WHERE f.requester_id = ? AND f.status = "PENDING" AND u.is_suspended = 0
             ORDER BY f.created_at DESC'
        );
        $outStmt->execute([$meId]);
        $outgoing = array_map(static fn(array $r) => [
            'requestId' => (int)$r['request_id'],
            'userId' => (int)$r['id'],
            'username' => $r['username'],
            'displayName' => (string)$r['display_name'],
            'friendCode' => (string)$r['friend_code'],
            'createdAt' => (string)$r['created_at'],
        ], $outStmt->fetchAll());

        Http::respond([
            'friends' => $friends,
            'incomingRequests' => $incoming,
            'outgoingRequests' => $outgoing,
        ]);
    }

    public static function search(): void
    {
        $me = AuthMiddleware::requireUser();
        $meId = (int)$me['id'];
        $q = ltrim(trim((string)($_GET['q'] ?? '')), '@');
        if (strlen($q) < 2) {
            Http::respond(['users' => []]);
        }

        $pdo = Db::pdo();
        $like = '%' . strtolower($q) . '%';
        $codeExact = strtoupper($q);
        $stmt = $pdo->prepare(
            'SELECT id, username, display_name, friend_code
             FROM dm_users
             WHERE id != ? AND is_admin = 0 AND is_suspended = 0 AND profile_completed = 1
               AND (LOWER(username) LIKE ? OR LOWER(display_name) LIKE ? OR friend_code = ?)
             LIMIT 20'
        );
        $stmt->execute([$meId, $like, $like, $codeExact]);
        $users = array_map(static fn(array $r) => [
            'userId' => (int)$r['id'],
            'username' => $r['username'],
            'displayName' => (string)$r['display_name'],
            'friendCode' => (string)$r['friend_code'],
        ], $stmt->fetchAll());

        Http::respond(['users' => $users]);
    }

    public static function sendRequest(): void
    {
        $me = AuthMiddleware::requireUser();
        $meId = (int)$me['id'];
        $in = Http::jsonInput();
        $pdo = Db::pdo();

        $target = null;
        if (!empty($in['targetUserId'])) {
            $s = $pdo->prepare('SELECT * FROM dm_users WHERE id = ? AND is_admin = 0 AND is_suspended = 0 LIMIT 1');
            $s->execute([(int)$in['targetUserId']]);
            $target = $s->fetch();
        } elseif (!empty($in['username'])) {
            $u = ltrim(strtolower(trim((string)$in['username'])), '@');
            $s = $pdo->prepare('SELECT * FROM dm_users WHERE username = ? AND is_admin = 0 AND is_suspended = 0 LIMIT 1');
            $s->execute([$u]);
            $target = $s->fetch();
        } elseif (!empty($in['friendCode'])) {
            $c = strtoupper(trim((string)$in['friendCode']));
            $s = $pdo->prepare('SELECT * FROM dm_users WHERE friend_code = ? AND is_admin = 0 AND is_suspended = 0 LIMIT 1');
            $s->execute([$c]);
            $target = $s->fetch();
        }

        if (!$target) {
            Http::error('USER_NOT_FOUND', 'No user found with that username or friend code.', 404);
        }
        $targetId = (int)$target['id'];
        if ($targetId === $meId) {
            Http::error('INVALID_REQUEST', 'You cannot add yourself as a friend.', 400);
        }

        // Check existing friendship in either direction
        $chk = $pdo->prepare(
            'SELECT * FROM dm_friendships
             WHERE (requester_id = ? AND addressee_id = ?) OR (requester_id = ? AND addressee_id = ?)
             LIMIT 1'
        );
        $chk->execute([$meId, $targetId, $targetId, $meId]);
        $existing = $chk->fetch();

        if ($existing) {
            if ($existing['status'] === 'ACCEPTED') {
                Http::error('ALREADY_FRIENDS', 'You are already friends.', 409);
            }
            // If target already sent us a request, accept it automatically
            if ((int)$existing['requester_id'] === $targetId && (int)$existing['addressee_id'] === $meId) {
                $pdo->prepare('UPDATE dm_friendships SET status = "ACCEPTED" WHERE id = ?')->execute([(int)$existing['id']]);
                self::notifyFriendAccepted($target, (string)$me['display_name']);
                Http::respond([
                    'friendship' => [
                        'id' => (int)$existing['id'],
                        'status' => 'ACCEPTED',
                        'friendUserId' => $targetId,
                    ],
                ]);
            }
            Http::error('REQUEST_PENDING', 'Friend request already sent.', 409);
        }

        $usedFriendCode = !empty($in['friendCode']);
        if ($usedFriendCode && empty($me['referred_by_user_id']) && $targetId !== $meId) {
            // Auto-reward inviter (+25 pts) & newcomer (+10 pts) once when connecting via invite code
            try {
                $refUpd = $pdo->prepare('UPDATE dm_users SET referred_by_user_id = ?, referral_points = referral_points + 10 WHERE id = ? AND referred_by_user_id IS NULL');
                $refUpd->execute([$targetId, $meId]);
                if ($refUpd->rowCount() > 0) {
                    $pdo->prepare('UPDATE dm_users SET referral_points = referral_points + 25 WHERE id = ?')->execute([$targetId]);
                }
            } catch (Throwable $e) {
                // Non-fatal
            }
        }

        $ins = $pdo->prepare('INSERT INTO dm_friendships (requester_id, addressee_id, status) VALUES (?, ?, "PENDING")');
        $ins->execute([$meId, $targetId]);
        $fid = (int)$pdo->lastInsertId();

        if (class_exists('NotificationTemplates') && class_exists('FcmService')) {
            $myName = $me['display_name'] !== '' ? (string)$me['display_name'] : ('@' . (string)$me['username']);
            $copy = NotificationTemplates::friendRequest((string)$target['notification_style'], $myName);
            FcmService::sendToUser($targetId, $copy['title'], $copy['body'], [
                'type' => 'FRIEND_REQUEST',
                'requestId' => (string)$fid,
            ]);
        }

        Http::respond([
            'friendship' => [
                'id' => $fid,
                'status' => 'PENDING',
                'friendUserId' => $targetId,
            ],
        ], 201);
    }

    public static function acceptRequest(int $requestId): void
    {
        $me = AuthMiddleware::requireUser();
        $meId = (int)$me['id'];
        $pdo = Db::pdo();

        $stmt = $pdo->prepare('SELECT * FROM dm_friendships WHERE id = ? AND addressee_id = ? AND status = "PENDING" LIMIT 1');
        $stmt->execute([$requestId, $meId]);
        $req = $stmt->fetch();
        if (!$req) {
            Http::error('NOT_FOUND', 'Friend request not found.', 404);
        }

        $pdo->prepare('UPDATE dm_friendships SET status = "ACCEPTED" WHERE id = ?')->execute([$requestId]);

        $rUser = $pdo->prepare('SELECT id, notification_style, display_name FROM dm_users WHERE id = ? LIMIT 1');
        $rUser->execute([(int)$req['requester_id']]);
        $requester = $rUser->fetch();
        if ($requester) {
            $myName = $me['display_name'] !== '' ? (string)$me['display_name'] : ('@' . (string)$me['username']);
            self::notifyFriendAccepted($requester, $myName);
        }

        Http::respond([
            'friendship' => [
                'id' => $requestId,
                'status' => 'ACCEPTED',
                'friendUserId' => (int)$req['requester_id'],
            ],
        ]);
    }

    public static function declineRequest(int $requestId): void
    {
        $me = AuthMiddleware::requireUser();
        $meId = (int)$me['id'];
        $pdo = Db::pdo();

        $del = $pdo->prepare('DELETE FROM dm_friendships WHERE id = ? AND status = "PENDING" AND (addressee_id = ? OR requester_id = ?)');
        $del->execute([$requestId, $meId, $meId]);
        Http::respond(['ok' => true]);
    }

    public static function unfriend(int $friendUserId): void
    {
        $me = AuthMiddleware::requireUser();
        $meId = (int)$me['id'];
        $pdo = Db::pdo();

        $pdo->beginTransaction();
        try {
            $pdo->prepare(
                'DELETE FROM dm_friendships
                 WHERE (requester_id = ? AND addressee_id = ?) OR (requester_id = ? AND addressee_id = ?)'
            )->execute([$meId, $friendUserId, $friendUserId, $meId]);

            // Immediately revoke all per-friend habit visibility in both directions
            $pdo->prepare(
                'DELETE FROM dm_habit_friend_visibility
                 WHERE (owner_id = ? AND friend_id = ?) OR (owner_id = ? AND friend_id = ?)'
            )->execute([$meId, $friendUserId, $friendUserId, $meId]);

            $pdo->commit();
        } catch (Throwable $e) {
            if ($pdo->inTransaction()) {
                $pdo->rollBack();
            }
            throw $e;
        }

        Http::respond(['ok' => true]);
    }

    public static function getPrivacy(int $friendUserId): void
    {
        $me = AuthMiddleware::requireUser();
        $meId = (int)$me['id'];
        $pdo = Db::pdo();
        self::assertFriends($pdo, $meId, $friendUserId);

        Http::respond(['habits' => self::fetchPrivacyRows($pdo, $meId, $friendUserId)]);
    }

    public static function updatePrivacy(int $friendUserId): void
    {
        $me = AuthMiddleware::requireUser();
        $meId = (int)$me['id'];
        $in = Http::jsonInput();
        $pdo = Db::pdo();
        self::assertFriends($pdo, $meId, $friendUserId);

        $notifyLabel = null;
        if (array_key_exists('setAll', $in)) {
            $canView = !empty($in['setAll']) ? 1 : 0;
            $hStmt = $pdo->prepare('SELECT id FROM dm_habits WHERE user_id = ? AND is_archived = 0');
            $hStmt->execute([$meId]);
            $allIds = $hStmt->fetchAll(PDO::FETCH_COLUMN);
            $upsert = $pdo->prepare(
                'INSERT INTO dm_habit_friend_visibility (habit_id, owner_id, friend_id, can_view)
                 VALUES (?, ?, ?, ?)
                 ON DUPLICATE KEY UPDATE can_view = VALUES(can_view)'
            );
            foreach ($allIds as $hid) {
                $upsert->execute([(int)$hid, $meId, $friendUserId, $canView]);
            }
            if ($canView === 1 && count($allIds) > 0) {
                $notifyLabel = count($allIds) === 1 ? 'a habit' : (count($allIds) . ' habits');
            }
        } elseif (!empty($in['habitId'])) {
            $habitId = (int)$in['habitId'];
            $canView = !empty($in['canView']) ? 1 : 0;
            $own = $pdo->prepare('SELECT id, title FROM dm_habits WHERE id = ? AND user_id = ? LIMIT 1');
            $own->execute([$habitId, $meId]);
            $habitRow = $own->fetch();
            if (!$habitRow) {
                Http::error('NOT_FOUND', 'Habit not found.', 404);
            }
            $pdo->prepare(
                'INSERT INTO dm_habit_friend_visibility (habit_id, owner_id, friend_id, can_view)
                 VALUES (?, ?, ?, ?)
                 ON DUPLICATE KEY UPDATE can_view = VALUES(can_view)'
            )->execute([$habitId, $meId, $friendUserId, $canView]);
            if ($canView === 1) {
                $notifyLabel = '"' . (string)$habitRow['title'] . '"';
            }
        } else {
            Http::error('INVALID_INPUT', 'Provide habitId + canView, or setAll.', 400);
        }

        if ($notifyLabel !== null && class_exists('NotificationTemplates') && class_exists('FcmService')) {
            $fu = $pdo->prepare('SELECT id, notification_style FROM dm_users WHERE id = ? AND is_suspended = 0 LIMIT 1');
            $fu->execute([$friendUserId]);
            $friendUser = $fu->fetch();
            if ($friendUser) {
                $myName = $me['display_name'] !== '' ? (string)$me['display_name'] : ('@' . (string)$me['username']);
                $copy = NotificationTemplates::habitSharedWithYou((string)$friendUser['notification_style'], $myName, $notifyLabel);
                FcmService::sendToUser($friendUserId, $copy['title'], $copy['body'], [
                    'type' => 'HABIT_SHARED',
                    'friendUserId' => (string)$meId,
                ]);
            }
        }

        Http::respond(['habits' => self::fetchPrivacyRows($pdo, $meId, $friendUserId)]);
    }

    public static function viewProfile(int $friendUserId): void
    {
        $me = AuthMiddleware::requireUser();
        $meId = (int)$me['id'];
        $pdo = Db::pdo();
        self::assertFriends($pdo, $meId, $friendUserId);

        $uStmt = $pdo->prepare(
            'SELECT id, username, display_name, friend_code, notification_style, referral_points, last_active_at
             FROM dm_users WHERE id = ? AND is_suspended = 0 LIMIT 1'
        );
        $uStmt->execute([$friendUserId]);
        $friend = $uStmt->fetch();
        if (!$friend) {
            Http::error('NOT_FOUND', 'Friend not found.', 404);
        }

        // Only habits explicitly shared by this friend with current user
        $hStmt = $pdo->prepare(
            'SELECT h.id, h.title, h.icon_key, h.color_hex, h.habit_type, h.tracking_type,
                    h.target_count, h.count_unit, h.frequency_type, h.created_epoch_day
             FROM dm_habits h
             JOIN dm_habit_friend_visibility v ON v.habit_id = h.id
             WHERE v.owner_id = ? AND v.friend_id = ? AND v.can_view = 1 AND h.is_archived = 0
             ORDER BY h.id ASC'
        );
        $hStmt->execute([$friendUserId, $meId]);
        $sharedHabitRows = $hStmt->fetchAll();

        $todayEpoch = (int)floor(time() / 86400);
        $minEpoch = $todayEpoch - 90;

        $sharedHabits = [];
        $logStmt = $pdo->prepare(
            'SELECT epoch_day, is_completed, is_frozen, completed_count
             FROM dm_habit_logs
             WHERE habit_id = ?
             ORDER BY epoch_day ASC'
        );

        foreach ($sharedHabitRows as $h) {
            $logStmt->execute([(int)$h['id']]);
            $allLogs = $logStmt->fetchAll();

            $completedDays = [];
            $frozenDays = [];
            $recentLogs = [];
            foreach ($allLogs as $l) {
                $ed = (int)$l['epoch_day'];
                $done = (int)$l['is_completed'] === 1;
                $frozen = (int)$l['is_frozen'] === 1 && !$done;
                if ($done) {
                    $completedDays[$ed] = true;
                } elseif ($frozen) {
                    $frozenDays[$ed] = true;
                }
                if ($ed >= $minEpoch) {
                    // Strictly NO note field
                    $recentLogs[] = [
                        'epochDay' => $ed,
                        'isCompleted' => $done,
                        'isFrozen' => $frozen,
                        'completedCount' => (int)$l['completed_count'],
                    ];
                }
            }

            $stats = self::computeBasicStats($completedDays, $frozenDays, $todayEpoch, (int)$h['created_epoch_day']);
            $sharedHabits[] = [
                'habitId' => (int)$h['id'],
                'title' => (string)$h['title'],
                'iconKey' => (string)$h['icon_key'],
                'colorHex' => (int)$h['color_hex'],
                'type' => (string)$h['habit_type'],
                'trackingType' => (string)$h['tracking_type'],
                'targetCount' => (int)$h['target_count'],
                'countUnit' => (string)$h['count_unit'],
                'frequencyType' => (string)$h['frequency_type'],
                'currentStreak' => $stats['currentStreak'],
                'bestStreak' => $stats['bestStreak'],
                'totalCompleted' => $stats['totalCompleted'],
                'completionRate' => $stats['completionRate'],
                'completedToday' => isset($completedDays[$todayEpoch]),
                'recentLogs' => $recentLogs,
            ];
        }

        $awardsStmt = $pdo->prepare(
            'SELECT id, challenge_id, period_key, challenge_title, rank_position, points, created_at
             FROM dm_challenge_awards
             WHERE user_id = ?
             ORDER BY created_at DESC, id DESC
             LIMIT 25'
        );
        $awardsStmt->execute([$friendUserId]);
        $awards = array_map(static fn(array $r) => [
            'id' => (int)$r['id'],
            'challengeId' => (int)$r['challenge_id'],
            'periodKey' => (string)$r['period_key'],
            'challengeTitle' => (string)$r['challenge_title'],
            'rankPosition' => (int)$r['rank_position'],
            'points' => (int)$r['points'],
            'createdAt' => (string)$r['created_at'],
        ], $awardsStmt->fetchAll());

        Http::respond([
            'friend' => [
                'userId' => (int)$friend['id'],
                'username' => $friend['username'],
                'displayName' => (string)$friend['display_name'],
                'friendCode' => (string)$friend['friend_code'],
                'referralPoints' => (int)($friend['referral_points'] ?? 0),
                'lastActiveAt' => (string)$friend['last_active_at'],
            ],
            'sharedHabits' => $sharedHabits,
            'awards' => $awards,
        ]);
    }

    private static function assertFriends(PDO $pdo, int $userA, int $userB): void
    {
        $chk = $pdo->prepare(
            'SELECT id FROM dm_friendships
             WHERE status = "ACCEPTED"
               AND ((requester_id = ? AND addressee_id = ?) OR (requester_id = ? AND addressee_id = ?))
             LIMIT 1'
        );
        $chk->execute([$userA, $userB, $userB, $userA]);
        if (!$chk->fetch()) {
            Http::error('NOT_FRIENDS', 'You must be friends to perform this action.', 403);
        }
    }

    private static function fetchPrivacyRows(PDO $pdo, int $ownerId, int $friendId): array
    {
        $stmt = $pdo->prepare(
            'SELECT h.id, h.title, h.icon_key, h.color_hex, COALESCE(v.can_view, 0) AS can_view
             FROM dm_habits h
             LEFT JOIN dm_habit_friend_visibility v
               ON v.habit_id = h.id AND v.owner_id = ? AND v.friend_id = ?
             WHERE h.user_id = ? AND h.is_archived = 0
             ORDER BY h.id ASC'
        );
        $stmt->execute([$ownerId, $friendId, $ownerId]);
        return array_map(static fn(array $r) => [
            'habitId' => (int)$r['id'],
            'title' => (string)$r['title'],
            'iconKey' => (string)$r['icon_key'],
            'colorHex' => (int)$r['color_hex'],
            'canView' => (int)$r['can_view'] === 1,
        ], $stmt->fetchAll());
    }

    private static function computeBasicStats(array $completedDays, array $frozenDays, int $todayEpoch, int $createdEpoch): array
    {
        $totalCompleted = count($completedDays);
        // Current streak walking backward from today (or yesterday if not done today yet)
        $cursor = isset($completedDays[$todayEpoch]) || isset($frozenDays[$todayEpoch]) ? $todayEpoch : $todayEpoch - 1;
        $currentStreak = 0;
        while (isset($completedDays[$cursor]) || isset($frozenDays[$cursor])) {
            if (isset($completedDays[$cursor])) {
                $currentStreak++;
            }
            $cursor--;
        }

        // Best streak
        $allKeys = array_unique(array_merge(array_keys($completedDays), array_keys($frozenDays)));
        sort($allKeys);
        $bestStreak = $currentStreak;
        $run = 0;
        $prev = null;
        foreach ($allKeys as $d) {
            if ($prev !== null && $d > $prev + 1) {
                $run = 0;
            }
            if (isset($completedDays[$d])) {
                $run++;
                if ($run > $bestStreak) {
                    $bestStreak = $run;
                }
            }
            $prev = $d;
        }

        $startDay = $createdEpoch > 0 ? min($createdEpoch, $todayEpoch) : $todayEpoch;
        $elapsed = max(1, ($todayEpoch - $startDay) + 1);
        $rate = min(1.0, round($totalCompleted / $elapsed, 3));

        return [
            'currentStreak' => $currentStreak,
            'bestStreak' => $bestStreak,
            'totalCompleted' => $totalCompleted,
            'completionRate' => $rate,
        ];
    }

    private static function notifyFriendAccepted(array $recipient, string $accepterName): void
    {
        if (class_exists('NotificationTemplates') && class_exists('FcmService')) {
            $copy = NotificationTemplates::friendAccepted((string)$recipient['notification_style'], $accepterName);
            FcmService::sendToUser((int)$recipient['id'], $copy['title'], $copy['body'], [
                'type' => 'FRIEND_ACCEPTED',
            ]);
        }
    }
}
