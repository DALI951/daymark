<?php
declare(strict_types=1);

final class ChallengesController
{
    public static function pointsForRank(int $rank): int
    {
        return ChallengeRules::pointsForRank($rank);
    }

    public static function listAll(): void
    {
        $me = AuthMiddleware::requireUser();
        $meId = (int)$me['id'];
        $pdo = Db::pdo();

        $stmt = $pdo->prepare(
            'SELECT c.*, cm.status AS my_status, cm.total_points AS my_points,
                    u.display_name AS creator_name, u.username AS creator_username
             FROM dm_challenge_members cm
             JOIN dm_challenges c ON c.id = cm.challenge_id
             JOIN dm_users u ON u.id = c.creator_id
             WHERE cm.user_id = ? AND cm.status != "DECLINED"
             ORDER BY c.created_at DESC'
        );
        $stmt->execute([$meId]);
        $rows = $stmt->fetchAll();

        $active = [];
        $completed = [];
        $invites = [];

        foreach ($rows as $c) {
            $c = self::syncChallengeLifecycle($pdo, $c);
            $summary = self::formatChallengeSummary($pdo, $c, $meId);
            if ($c['my_status'] === 'INVITED') {
                if ($c['status'] === 'ACTIVE') {
                    $invites[] = $summary;
                }
            } elseif ($c['status'] === 'COMPLETED') {
                $completed[] = $summary;
            } else {
                $active[] = $summary;
            }
        }

        Http::respond([
            'active' => $active,
            'completed' => $completed,
            'invites' => $invites,
            'monthlySpecial' => MonthlySpecials::currentSpotlight(),
            'specialModes' => MonthlySpecials::allPermanentModes(),
        ]);
    }

    public static function monthlySpecial(): void
    {
        AuthMiddleware::requireUser();
        Http::respond([
            'special' => MonthlySpecials::currentSpotlight(),
            'specialModes' => MonthlySpecials::allPermanentModes(),
        ]);
    }

    public static function aiDesign(): void
    {
        AuthMiddleware::requireUser();
        $in = Http::jsonInput();
        $prompt = trim((string)($in['prompt'] ?? ''));
        Http::respond(ChallengeAiDesigner::design($prompt));
    }

    public static function create(): void
    {
        $me = AuthMiddleware::requireUser();
        $meId = (int)$me['id'];
        $in = Http::jsonInput();

        $title = trim((string)($in['title'] ?? ''));
        if ($title === '' || mb_strlen($title) > 160) {
            Http::error('INVALID_TITLE', 'Challenge title is required (max 160 chars).', 400);
        }

        $habitType = strtoupper(trim((string)($in['habitType'] ?? 'BUILD')));
        if (!in_array($habitType, ['BUILD', 'QUIT'], true)) {
            $habitType = 'BUILD';
        }
        $trackingType = strtoupper(trim((string)($in['trackingType'] ?? 'TICK')));
        if (!in_array($trackingType, ['TICK', 'COUNT', 'TIMER', 'CHECKLIST', 'APP_USAGE'], true)) {
            $trackingType = 'TICK';
        }
        $durationType = strtoupper(trim((string)($in['durationType'] ?? 'ONGOING')));
        if (!in_array($durationType, ['ONGOING', 'FIXED'], true)) {
            $durationType = 'ONGOING';
        }
        $scoringMode = strtoupper(trim((string)($in['scoringMode'] ?? 'SPEED')));
        if (!in_array($scoringMode, ['SPEED', 'MOST_WINS', 'LEAST_WINS'], true)) {
            $scoringMode = 'SPEED';
        }
        $resetCadence = strtoupper(trim((string)($in['resetCadence'] ?? 'NONE')));
        if (!in_array($resetCadence, ['NONE', 'WEEKLY'], true)) {
            $resetCadence = 'NONE';
        }
        $verificationSource = strtoupper(trim((string)($in['verificationSource'] ?? ($trackingType === 'APP_USAGE' ? 'APP_USAGE' : 'MANUAL'))));
        if (!in_array($verificationSource, ['MANUAL', 'APP_USAGE'], true)) {
            $verificationSource = 'MANUAL';
        }
        if ($trackingType === 'APP_USAGE') {
            $verificationSource = 'APP_USAGE';
            $scoringMode = 'LEAST_WINS';
            $habitType = 'QUIT';
        }

        $maxAllowedValue = null;
        if (isset($in['maxAllowedValue']) && $in['maxAllowedValue'] !== '' && is_numeric($in['maxAllowedValue'])) {
            $v = (int)$in['maxAllowedValue'];
            if ($v >= 0 && $v <= 100000) {
                $maxAllowedValue = $v;
            }
        }
        if ($trackingType === 'APP_USAGE' && $maxAllowedValue === null) {
            $maxAllowedValue = 60;
        }
        if ($scoringMode === 'MOST_WINS') {
            $maxAllowedValue = null;
        }

        $trackedPackages = [];
        if (is_array($in['trackedPackages'] ?? null)) {
            foreach ($in['trackedPackages'] as $pkg) {
                if (is_string($pkg) && preg_match('/^[a-zA-Z0-9._]{3,80}$/', $pkg)) {
                    $trackedPackages[] = $pkg;
                }
            }
        } elseif (is_string($in['trackedPackagesJson'] ?? null)) {
            $dec = json_decode($in['trackedPackagesJson'], true);
            if (is_array($dec)) {
                foreach ($dec as $pkg) {
                    if (is_string($pkg) && preg_match('/^[a-zA-Z0-9._]{3,80}$/', $pkg)) {
                        $trackedPackages[] = $pkg;
                    }
                }
            }
        }
        if ($trackingType === 'APP_USAGE' && empty($trackedPackages)) {
            $trackedPackages = MonthlySpecials::SOCIAL_PACKAGES;
        }
        $trackedPackagesJson = json_encode(array_values(array_unique($trackedPackages))) ?: '[]';

        $specialMonth = isset($in['specialMonth']) && is_string($in['specialMonth']) && trim($in['specialMonth']) !== ''
            ? substr(trim($in['specialMonth']), 0, 16) : null;
        $specialKey = isset($in['specialKey']) && is_string($in['specialKey']) && trim($in['specialKey']) !== ''
            ? substr(strtoupper(trim($in['specialKey'])), 0, 48) : null;
        $aiPrompt = mb_substr(trim((string)($in['aiPrompt'] ?? '')), 0, 300);
        $tzName = trim((string)($in['timezone'] ?? 'UTC'));
        try {
            new DateTimeZone($tzName);
        } catch (Throwable $e) {
            $tzName = 'UTC';
        }

        $todayEpoch = self::todayEpochDayInTz($tzName);
        $endEpoch = null;
        if ($durationType === 'FIXED') {
            $durationDays = max(1, min(365, (int)($in['durationDays'] ?? 7)));
            $endEpoch = $todayEpoch + $durationDays - 1;
        }

        [$openMin, $closeMin] = ChallengeRules::normalizeWindow(
            $in['checkinOpenMinute'] ?? null,
            $in['checkinCloseMinute'] ?? null
        );

        $inviteIds = is_array($in['inviteFriendIds'] ?? null)
            ? array_values(array_unique(array_filter(array_map('intval', $in['inviteFriendIds']), static fn($id) => $id > 0 && $id !== $meId)))
            : [];

        $pdo = Db::pdo();
        $inviteCode = self::generateUniqueInviteCode($pdo);
        $pdo->beginTransaction();
        try {
            $ins = $pdo->prepare(
                'INSERT INTO dm_challenges (
                    creator_id, title, description, icon_key, color_hex, habit_type,
                    tracking_type, target_count, max_allowed_value, count_unit, timer_target_minutes, checklist_items_json,
                    frequency_type, frequency_days_csv, target_days_per_period, period_unit,
                    duration_type, reset_cadence, scoring_mode, verification_source, tracked_packages_json,
                    special_month, special_key, ai_prompt,
                    start_epoch_day, end_epoch_day, timezone,
                    checkin_open_minute, checkin_close_minute, status, invite_code
                 ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, "ACTIVE", ?)'
            );
            $ins->execute([
                $meId,
                mb_substr($title, 0, 160),
                mb_substr((string)($in['description'] ?? ''), 0, 500),
                substr((string)($in['iconKey'] ?? 'trophy'), 0, 64),
                (int)($in['colorHex'] ?? 4294956544),
                $habitType,
                $trackingType,
                $scoringMode === 'MOST_WINS' ? 1 : max(1, (int)($in['targetCount'] ?? 1)),
                $maxAllowedValue,
                mb_substr((string)($in['countUnit'] ?? ($trackingType === 'APP_USAGE' ? 'min' : '')), 0, 40),
                $scoringMode === 'MOST_WINS' ? 1 : max(1, (int)($in['timerTargetMinutes'] ?? 15)),
                is_string($in['checklistItemsJson'] ?? null) ? $in['checklistItemsJson'] : '[]',
                substr((string)($in['frequencyType'] ?? 'EVERYDAY'), 0, 32),
                substr((string)($in['frequencyDaysCsv'] ?? ''), 0, 64),
                max(1, (int)($in['targetDaysPerPeriod'] ?? 3)),
                substr((string)($in['periodUnit'] ?? 'WEEK'), 0, 24),
                $durationType,
                $resetCadence,
                $scoringMode,
                $verificationSource,
                $trackedPackagesJson,
                $specialMonth,
                $specialKey,
                $aiPrompt,
                $todayEpoch,
                $endEpoch,
                $tzName,
                $openMin,
                $closeMin,
                $inviteCode,
            ]);
            $challengeId = (int)$pdo->lastInsertId();

            // Creator is auto-accepted
            $pdo->prepare('INSERT INTO dm_challenge_members (challenge_id, user_id, status, total_points) VALUES (?, ?, "ACCEPTED", 0)')
                ->execute([$challengeId, $meId]);

            // Invite accepted friends
            $invitedUsers = [];
            if (!empty($inviteIds)) {
                $addMember = $pdo->prepare('INSERT IGNORE INTO dm_challenge_members (challenge_id, user_id, status, total_points) VALUES (?, ?, "INVITED", 0)');
                $chkFriend = $pdo->prepare(
                    'SELECT u.id, u.notification_style
                     FROM dm_friendships f
                     JOIN dm_users u ON u.id = ?
                     WHERE f.status = "ACCEPTED" AND u.is_suspended = 0
                       AND ((f.requester_id = ? AND f.addressee_id = ?) OR (f.requester_id = ? AND f.addressee_id = ?))
                     LIMIT 1'
                );
                foreach ($inviteIds as $fid) {
                    $chkFriend->execute([$fid, $meId, $fid, $fid, $meId]);
                    $fu = $chkFriend->fetch();
                    if ($fu) {
                        $addMember->execute([$challengeId, $fid]);
                        $invitedUsers[] = $fu;
                    }
                }
            }

            $pdo->commit();
        } catch (Throwable $e) {
            if ($pdo->inTransaction()) {
                $pdo->rollBack();
            }
            throw $e;
        }

        // Send gendered FCM invites
        $myName = $me['display_name'] !== '' ? (string)$me['display_name'] : ('@' . (string)$me['username']);
        foreach ($invitedUsers as $iu) {
            $copy = NotificationTemplates::challengeInvite((string)$iu['notification_style'], $myName, $title);
            FcmService::sendToUser((int)$iu['id'], $copy['title'], $copy['body'], [
                'type' => 'CHALLENGE_INVITE',
                'challengeId' => (string)$challengeId,
            ]);
        }

        Http::respond(self::buildChallengeDetail($pdo, $challengeId, $meId), 201);
    }

    public static function respond(int $challengeId): void
    {
        $me = AuthMiddleware::requireUser();
        $meId = (int)$me['id'];
        $in = Http::jsonInput();
        $action = strtoupper(trim((string)($in['action'] ?? '')));
        if ($action !== 'ACCEPT' && $action !== 'DECLINE') {
            Http::error('INVALID_ACTION', 'Action must be ACCEPT or DECLINE.', 400);
        }

        $pdo = Db::pdo();
        $chk = $pdo->prepare(
            'SELECT cm.status AS member_status, c.title, c.creator_id, c.status AS challenge_status, c.duration_type, c.end_epoch_day, c.timezone
             FROM dm_challenge_members cm
             JOIN dm_challenges c ON c.id = cm.challenge_id
             WHERE cm.challenge_id = ? AND cm.user_id = ? LIMIT 1'
        );
        $chk->execute([$challengeId, $meId]);
        $row = $chk->fetch();
        if (!$row || $row['member_status'] !== 'INVITED') {
            Http::error('NOT_FOUND', 'Pending challenge invite not found.', 404);
        }
        $synced = self::syncChallengeLifecycle($pdo, [
            'id' => $challengeId,
            'status' => $row['challenge_status'],
            'duration_type' => $row['duration_type'],
            'end_epoch_day' => $row['end_epoch_day'],
            'timezone' => $row['timezone'],
        ]);
        if ($synced['status'] === 'COMPLETED') {
            Http::error('CHALLENGE_ENDED', 'This challenge has already finished.', 400);
        }

        $newStatus = $action === 'ACCEPT' ? 'ACCEPTED' : 'DECLINED';
        $pdo->prepare('UPDATE dm_challenge_members SET status = ? WHERE challenge_id = ? AND user_id = ?')
            ->execute([$newStatus, $challengeId, $meId]);

        // Notify creator (and accepted members on ACCEPT) via gendered FCM push!
        $myName = $me['display_name'] !== '' ? (string)$me['display_name'] : ('@' . (string)$me['username']);
        $title = (string)$row['title'];
        if ($newStatus === 'ACCEPTED') {
            $mStmt = $pdo->prepare(
                'SELECT u.id, u.notification_style FROM dm_challenge_members cm
                 JOIN dm_users u ON u.id = cm.user_id
                 WHERE cm.challenge_id = ? AND cm.status = "ACCEPTED" AND cm.user_id != ? AND u.is_suspended = 0'
            );
            $mStmt->execute([$challengeId, $meId]);
            foreach ($mStmt->fetchAll() as $target) {
                $copy = NotificationTemplates::challengeMemberJoined((string)$target['notification_style'], $myName, $title);
                FcmService::sendToUser((int)$target['id'], $copy['title'], $copy['body'], [
                    'type' => 'CHALLENGE_JOINED',
                    'challengeId' => (string)$challengeId,
                ]);
            }
            Http::respond(self::buildChallengeDetail($pdo, $challengeId, $meId));
        } else {
            $cUser = $pdo->prepare('SELECT id, notification_style FROM dm_users WHERE id = ? AND is_suspended = 0 LIMIT 1');
            $cUser->execute([(int)$row['creator_id']]);
            if ($creator = $cUser->fetch()) {
                $copy = NotificationTemplates::challengeInviteDeclined((string)$creator['notification_style'], $myName, $title);
                FcmService::sendToUser((int)$creator['id'], $copy['title'], $copy['body'], [
                    'type' => 'CHALLENGE_DECLINED',
                    'challengeId' => (string)$challengeId,
                ]);
            }
            Http::respond(['ok' => true, 'status' => 'DECLINED']);
        }
    }

    public static function inviteFriends(int $challengeId): void
    {
        $me = AuthMiddleware::requireUser();
        $meId = (int)$me['id'];
        $in = Http::jsonInput();
        $pdo = Db::pdo();

        // Any ACCEPTED member of an active challenge can invite their accepted friends!
        self::assertChallengeMember($pdo, $challengeId, $meId, true);

        $cStmt = $pdo->prepare('SELECT * FROM dm_challenges WHERE id = ? LIMIT 1');
        $cStmt->execute([$challengeId]);
        $c = $cStmt->fetch();
        if (!$c) {
            Http::error('NOT_FOUND', 'Challenge not found.', 404);
        }
        $c = self::syncChallengeLifecycle($pdo, $c);
        if ($c['status'] === 'COMPLETED') {
            Http::error('CHALLENGE_ENDED', 'Cannot invite friends to a finished challenge.', 400);
        }

        $friendIds = is_array($in['friendIds'] ?? null)
            ? array_values(array_unique(array_filter(array_map('intval', $in['friendIds']), static fn($id) => $id > 0 && $id !== $meId)))
            : [];
        if (empty($friendIds)) {
            Http::error('INVALID_INPUT', 'Select at least one friend to invite.', 400);
        }

        $chkFriend = $pdo->prepare(
            'SELECT u.id, u.notification_style
             FROM dm_friendships f
             JOIN dm_users u ON u.id = ?
             WHERE f.status = "ACCEPTED" AND u.is_admin = 0 AND u.is_suspended = 0
               AND ((f.requester_id = ? AND f.addressee_id = ?) OR (f.requester_id = ? AND f.addressee_id = ?))
             LIMIT 1'
        );
        $chkMember = $pdo->prepare('SELECT status FROM dm_challenge_members WHERE challenge_id = ? AND user_id = ? LIMIT 1');
        $addMember = $pdo->prepare(
            'INSERT INTO dm_challenge_members (challenge_id, user_id, status, total_points)
             VALUES (?, ?, "INVITED", 0)
             ON DUPLICATE KEY UPDATE status = IF(status = "DECLINED", "INVITED", status)'
        );

        $invitedUsers = [];
        foreach ($friendIds as $fid) {
            $chkFriend->execute([$fid, $meId, $fid, $fid, $meId]);
            $fu = $chkFriend->fetch();
            if (!$fu) {
                continue;
            }
            $chkMember->execute([$challengeId, $fid]);
            $existing = $chkMember->fetch();
            if ($existing && $existing['status'] !== 'DECLINED') {
                continue; // Already invited or accepted
            }
            $addMember->execute([$challengeId, $fid]);
            $invitedUsers[] = $fu;
        }

        $myName = $me['display_name'] !== '' ? (string)$me['display_name'] : ('@' . (string)$me['username']);
        $title = (string)$c['title'];
        foreach ($invitedUsers as $iu) {
            $copy = NotificationTemplates::challengeInvite((string)$iu['notification_style'], $myName, $title);
            FcmService::sendToUser((int)$iu['id'], $copy['title'], $copy['body'], [
                'type' => 'CHALLENGE_INVITE',
                'challengeId' => (string)$challengeId,
            ]);
        }

        Http::respond([
            'invitedCount' => count($invitedUsers),
            'detail' => self::buildChallengeDetail($pdo, $challengeId, $meId),
        ]);
    }

    public static function deleteOrLeave(int $challengeId): void
    {
        $me = AuthMiddleware::requireUser();
        $meId = (int)$me['id'];
        $pdo = Db::pdo();

        $cStmt = $pdo->prepare('SELECT id, creator_id, title FROM dm_challenges WHERE id = ? LIMIT 1');
        $cStmt->execute([$challengeId]);
        $c = $cStmt->fetch();
        if (!$c) {
            Http::error('NOT_FOUND', 'Challenge not found.', 404);
        }

        $isCreator = (int)$c['creator_id'] === $meId;
        if ($isCreator) {
            // Collect other members before deletion so we can notify them
            $mStmt = $pdo->prepare(
                'SELECT u.id, u.notification_style FROM dm_challenge_members cm
                 JOIN dm_users u ON u.id = cm.user_id
                 WHERE cm.challenge_id = ? AND cm.user_id != ? AND cm.status != "DECLINED" AND u.is_suspended = 0'
            );
            $mStmt->execute([$challengeId, $meId]);
            $others = $mStmt->fetchAll();

            $pdo->prepare('DELETE FROM dm_challenges WHERE id = ?')->execute([$challengeId]);

            $myName = $me['display_name'] !== '' ? (string)$me['display_name'] : ('@' . (string)$me['username']);
            foreach ($others as $t) {
                $copy = NotificationTemplates::challengeDeleted((string)$t['notification_style'], $myName, (string)$c['title']);
                FcmService::sendToUser((int)$t['id'], $copy['title'], $copy['body'], [
                    'type' => 'CHALLENGE_DELETED',
                ]);
            }
            Http::respond(['ok' => true, 'action' => 'DELETED']);
        } else {
            self::assertChallengeMember($pdo, $challengeId, $meId, false);
            $pdo->beginTransaction();
            try {
                $pdo->prepare('DELETE FROM dm_challenge_checkins WHERE challenge_id = ? AND user_id = ?')->execute([$challengeId, $meId]);
                $pdo->prepare('DELETE FROM dm_challenge_members WHERE challenge_id = ? AND user_id = ?')->execute([$challengeId, $meId]);
                $pdo->commit();
            } catch (Throwable $e) {
                if ($pdo->inTransaction()) {
                    $pdo->rollBack();
                }
                throw $e;
            }
            Http::respond(['ok' => true, 'action' => 'LEFT']);
        }
    }

    public static function detail(int $challengeId): void
    {
        $me = AuthMiddleware::requireUser();
        $meId = (int)$me['id'];
        $pdo = Db::pdo();
        self::assertChallengeMember($pdo, $challengeId, $meId, false);
        Http::respond(self::buildChallengeDetail($pdo, $challengeId, $meId));
    }

    public static function previewByInviteCode(string $rawCode): void
    {
        $code = strtoupper(preg_replace('/[^A-Za-z0-9_-]/', '', trim($rawCode)) ?: '');
        if ($code === '') {
            Http::error('NOT_FOUND', 'Challenge invite not found.', 404);
        }
        $pdo = Db::pdo();
        $stmt = $pdo->prepare(
            'SELECT c.*, u.display_name AS creator_name, u.username AS creator_username,
                    (SELECT COUNT(*) FROM dm_challenge_members cm WHERE cm.challenge_id = c.id AND cm.status = "ACCEPTED") AS member_count
             FROM dm_challenges c
             JOIN dm_users u ON u.id = c.creator_id
             WHERE c.invite_code = ? LIMIT 1'
        );
        $stmt->execute([$code]);
        $c = $stmt->fetch();
        if (!$c) {
            Http::error('NOT_FOUND', 'Challenge invite not found.', 404);
        }
        $c = self::syncChallengeLifecycle($pdo, $c);
        $openMin = $c['checkin_open_minute'] !== null ? (int)$c['checkin_open_minute'] : null;
        $closeMin = $c['checkin_close_minute'] !== null ? (int)$c['checkin_close_minute'] : null;

        Http::respond([
            'id' => (int)$c['id'],
            'inviteCode' => (string)$c['invite_code'],
            'title' => (string)$c['title'],
            'description' => (string)$c['description'],
            'trackingType' => (string)$c['tracking_type'],
            'durationType' => (string)$c['duration_type'],
            'checkinWindowLabel' => ChallengeRules::windowLabel($openMin, $closeMin),
            'timezone' => (string)$c['timezone'],
            'status' => (string)$c['status'],
            'creatorName' => (string)$c['creator_name'],
            'memberCount' => (int)$c['member_count'],
        ]);
    }

    public static function joinByInviteCode(string $rawCode): void
    {
        $me = AuthMiddleware::requireUser();
        $meId = (int)$me['id'];
        $code = strtoupper(preg_replace('/[^A-Za-z0-9_-]/', '', trim($rawCode)) ?: '');
        if ($code === '') {
            Http::error('NOT_FOUND', 'Challenge invite code not found.', 404);
        }

        $pdo = Db::pdo();
        $stmt = $pdo->prepare('SELECT * FROM dm_challenges WHERE invite_code = ? LIMIT 1');
        $stmt->execute([$code]);
        $c = $stmt->fetch();
        if (!$c) {
            Http::error('NOT_FOUND', 'Challenge invite code not found.', 404);
        }
        $c = self::syncChallengeLifecycle($pdo, $c);
        $challengeId = (int)$c['id'];
        if ($c['status'] === 'COMPLETED') {
            Http::error('CHALLENGE_ENDED', 'This challenge has already finished.', 400);
        }

        $chk = $pdo->prepare('SELECT status FROM dm_challenge_members WHERE challenge_id = ? AND user_id = ? LIMIT 1');
        $chk->execute([$challengeId, $meId]);
        $existing = $chk->fetch();
        $newlyJoined = false;

        if (!$existing) {
            $pdo->prepare('INSERT INTO dm_challenge_members (challenge_id, user_id, status, total_points) VALUES (?, ?, "ACCEPTED", 0)')
                ->execute([$challengeId, $meId]);
            $newlyJoined = true;
        } elseif ($existing['status'] !== 'ACCEPTED') {
            $pdo->prepare('UPDATE dm_challenge_members SET status = "ACCEPTED" WHERE challenge_id = ? AND user_id = ?')
                ->execute([$challengeId, $meId]);
            $newlyJoined = true;
        }

        if ($newlyJoined) {
            $myName = $me['display_name'] !== '' ? (string)$me['display_name'] : ('@' . (string)$me['username']);
            $title = (string)$c['title'];
            $mStmt = $pdo->prepare(
                'SELECT u.id, u.notification_style FROM dm_challenge_members cm
                 JOIN dm_users u ON u.id = cm.user_id
                 WHERE cm.challenge_id = ? AND cm.status = "ACCEPTED" AND cm.user_id != ? AND u.is_suspended = 0'
            );
            $mStmt->execute([$challengeId, $meId]);
            foreach ($mStmt->fetchAll() as $target) {
                $copy = NotificationTemplates::challengeMemberJoined((string)$target['notification_style'], $myName, $title);
                FcmService::sendToUser((int)$target['id'], $copy['title'], $copy['body'], [
                    'type' => 'CHALLENGE_JOINED',
                    'challengeId' => (string)$challengeId,
                ]);
            }
        }

        Http::respond(self::buildChallengeDetail($pdo, $challengeId, $meId));
    }

    public static function update(int $challengeId): void
    {
        $me = AuthMiddleware::requireUser();
        $meId = (int)$me['id'];
        $in = Http::jsonInput();
        $pdo = Db::pdo();

        $cStmt = $pdo->prepare('SELECT * FROM dm_challenges WHERE id = ? LIMIT 1');
        $cStmt->execute([$challengeId]);
        $c = $cStmt->fetch();
        if (!$c) {
            Http::error('NOT_FOUND', 'Challenge not found.', 404);
        }
        if ((int)$c['creator_id'] !== $meId) {
            Http::error('NOT_CREATOR', 'Only the challenge creator can edit this challenge.', 403);
        }

        $c = self::syncChallengeLifecycle($pdo, $c);
        if ($c['status'] === 'COMPLETED') {
            Http::error('CHALLENGE_ENDED', 'Cannot edit a completed challenge.', 400);
        }

        $updates = [];
        // Challenge title (name) is intentionally locked after creation; everything else can be edited!
        $newTitle = (string)$c['title'];
        $previousTracking = strtoupper((string)$c['tracking_type']);
        $currentTracking = $previousTracking;
        $currentScoring = strtoupper((string)($c['scoring_mode'] ?? 'SPEED'));
        $currentDuration = strtoupper((string)$c['duration_type']);

        if (array_key_exists('description', $in)) {
            $updates['description'] = mb_substr((string)$in['description'], 0, 500);
        }
        if (array_key_exists('iconKey', $in)) {
            $icon = trim((string)$in['iconKey']);
            if ($icon !== '') {
                $updates['icon_key'] = substr($icon, 0, 64);
            }
        }
        if (array_key_exists('colorHex', $in) && is_numeric($in['colorHex'])) {
            $updates['color_hex'] = (int)$in['colorHex'];
        }
        if (array_key_exists('habitType', $in)) {
            $ht = strtoupper(trim((string)$in['habitType']));
            if (in_array($ht, ['BUILD', 'QUIT'], true)) {
                $updates['habit_type'] = $ht;
            }
        }
        if (array_key_exists('trackingType', $in)) {
            $tt = strtoupper(trim((string)$in['trackingType']));
            if (in_array($tt, ['TICK', 'COUNT', 'TIMER', 'CHECKLIST', 'APP_USAGE'], true)) {
                $currentTracking = $tt;
                $updates['tracking_type'] = $tt;
                $updates['verification_source'] = ($tt === 'APP_USAGE') ? 'APP_USAGE' : 'MANUAL';
                if ($tt === 'APP_USAGE') {
                    $currentScoring = 'LEAST_WINS';
                    $updates['habit_type'] = 'QUIT';
                    $updates['scoring_mode'] = 'LEAST_WINS';
                    $updates['checkin_open_minute'] = null;
                    $updates['checkin_close_minute'] = null;
                    if (!isset($c['max_allowed_value']) || $c['max_allowed_value'] === null) {
                        $updates['max_allowed_value'] = 60;
                    }
                    if (trim((string)($c['count_unit'] ?? '')) === '') {
                        $updates['count_unit'] = 'min';
                    }
                }
            }
        }
        if (array_key_exists('scoringMode', $in) && $currentTracking !== 'APP_USAGE') {
            $sm = strtoupper(trim((string)$in['scoringMode']));
            if (in_array($sm, ['SPEED', 'MOST_WINS', 'LEAST_WINS'], true)) {
                $currentScoring = $sm;
                $updates['scoring_mode'] = $sm;
            }
        }
        if (array_key_exists('targetCount', $in) && is_numeric($in['targetCount'])) {
            $updates['target_count'] = max(1, (int)$in['targetCount']);
        }
        if (array_key_exists('maxAllowedValue', $in)) {
            $rawMax = $in['maxAllowedValue'];
            if ($rawMax === null || $rawMax === '') {
                $updates['max_allowed_value'] = ($currentTracking === 'APP_USAGE') ? 60 : null;
            } elseif (is_numeric($rawMax)) {
                $updates['max_allowed_value'] = max(0, min(100000, (int)$rawMax));
            }
        }
        if (array_key_exists('countUnit', $in)) {
            $unit = mb_substr(trim((string)$in['countUnit']), 0, 40);
            $updates['count_unit'] = ($unit === '' && $currentTracking === 'APP_USAGE') ? 'min' : $unit;
        }
        if (array_key_exists('timerTargetMinutes', $in) && is_numeric($in['timerTargetMinutes'])) {
            $updates['timer_target_minutes'] = max(1, min(1440, (int)$in['timerTargetMinutes']));
        }
        if ($currentScoring === 'MOST_WINS') {
            $updates['target_count'] = 1;
            $updates['timer_target_minutes'] = 1;
            $updates['max_allowed_value'] = null;
        }
        if (array_key_exists('checklistItemsJson', $in) && is_string($in['checklistItemsJson'])) {
            $updates['checklist_items_json'] = $in['checklistItemsJson'];
        }
        if (array_key_exists('trackedPackages', $in) && is_array($in['trackedPackages'])) {
            $pkgs = [];
            foreach ($in['trackedPackages'] as $pkg) {
                if (is_string($pkg) && preg_match('/^[a-zA-Z0-9._]{3,80}$/', $pkg)) {
                    $pkgs[] = $pkg;
                }
            }
            if ($currentTracking === 'APP_USAGE' && empty($pkgs)) {
                $pkgs = MonthlySpecials::SOCIAL_PACKAGES;
            }
            $updates['tracked_packages_json'] = json_encode(array_values(array_unique($pkgs))) ?: '[]';
        } elseif ($currentTracking === 'APP_USAGE' && trim((string)($c['tracked_packages_json'] ?? '')) === '') {
            $updates['tracked_packages_json'] = json_encode(MonthlySpecials::SOCIAL_PACKAGES) ?: '[]';
        }
        if (array_key_exists('frequencyType', $in)) {
            $ft = substr(trim((string)$in['frequencyType']), 0, 32);
            if ($ft !== '') {
                $updates['frequency_type'] = $ft;
            }
        }
        if (array_key_exists('frequencyDaysCsv', $in)) {
            $updates['frequency_days_csv'] = substr(trim((string)$in['frequencyDaysCsv']), 0, 64);
        }
        if (array_key_exists('resetCadence', $in)) {
            $rc = strtoupper(trim((string)$in['resetCadence']));
            if (in_array($rc, ['NONE', 'WEEKLY'], true)) {
                $updates['reset_cadence'] = $rc;
            }
        }
        if (array_key_exists('durationType', $in)) {
            $dt = strtoupper(trim((string)$in['durationType']));
            if (in_array($dt, ['ONGOING', 'FIXED'], true)) {
                $currentDuration = $dt;
                $updates['duration_type'] = $dt;
                if ($dt === 'ONGOING') {
                    $updates['end_epoch_day'] = null;
                }
            }
        }

        $hasOpen = array_key_exists('checkinOpenMinute', $in);
        $hasClose = array_key_exists('checkinCloseMinute', $in);
        if (($hasOpen || $hasClose) && $currentTracking !== 'APP_USAGE') {
            $openVal = $hasOpen ? $in['checkinOpenMinute'] : $c['checkin_open_minute'];
            $closeVal = $hasClose
                ? $in['checkinCloseMinute']
                : (($hasOpen && ($openVal === null || $openVal === '')) ? null : $c['checkin_close_minute']);
            [$normOpen, $normClose] = ChallengeRules::normalizeWindow($openVal, $closeVal);
            $updates['checkin_open_minute'] = $normOpen;
            $updates['checkin_close_minute'] = $normClose;
        }

        if ($currentDuration === 'FIXED' && array_key_exists('endEpochDay', $in) && $in['endEpochDay'] !== null) {
            $todayEpoch = self::todayEpochDayInTz((string)$c['timezone']);
            if (!is_numeric($in['endEpochDay'])) {
                Http::error('INVALID_END_DATE', 'End date must be a valid epoch day.', 400);
            }
            $newEnd = (int)$in['endEpochDay'];
            if ($newEnd < $todayEpoch || $newEnd > $todayEpoch + 3650) {
                Http::error('INVALID_END_DATE', 'End date cannot be earlier than today.', 400);
            }
            $updates['end_epoch_day'] = $newEnd;
        } elseif ($currentDuration === 'FIXED' && array_key_exists('durationDays', $in) && is_numeric($in['durationDays'])) {
            $todayEpoch = self::todayEpochDayInTz((string)$c['timezone']);
            $days = max(1, min(365, (int)$in['durationDays']));
            $updates['end_epoch_day'] = $todayEpoch + $days - 1;
        }

        $trackingChanged = ($currentTracking !== $previousTracking);

        if (!empty($updates)) {
            $fields = [];
            $params = [];
            foreach ($updates as $col => $val) {
                $fields[] = "{$col} = ?";
                $params[] = $val;
            }
            $params[] = $challengeId;
            $todayEpoch = self::todayEpochDayInTz((string)$c['timezone']);

            $pdo->beginTransaction();
            try {
                $pdo->prepare('UPDATE dm_challenges SET ' . implode(', ', $fields) . ' WHERE id = ?')->execute($params);
                if ($trackingChanged) {
                    // Reset today's check-ins for all members whenever the tracking mode changes
                    $pdo->prepare('DELETE FROM dm_challenge_checkins WHERE challenge_id = ? AND epoch_day = ?')
                        ->execute([$challengeId, $todayEpoch]);
                }
                if ($trackingChanged || $currentTracking !== 'APP_USAGE') {
                    self::recalculateDayRanksAndTotals($pdo, $challengeId, $todayEpoch);
                }
                $pdo->commit();
            } catch (Throwable $e) {
                if ($pdo->inTransaction()) {
                    $pdo->rollBack();
                }
                throw $e;
            }

            $mStmt = $pdo->prepare(
                'SELECT u.id, u.notification_style
                 FROM dm_challenge_members cm
                 JOIN dm_users u ON u.id = cm.user_id
                 WHERE cm.challenge_id = ? AND cm.status = "ACCEPTED" AND cm.user_id != ? AND u.is_suspended = 0'
            );
            $mStmt->execute([$challengeId, $meId]);
            $myName = $me['display_name'] !== '' ? (string)$me['display_name'] : ('@' . (string)$me['username']);
            foreach ($mStmt->fetchAll() as $t) {
                $copy = NotificationTemplates::challengeUpdated((string)$t['notification_style'], $myName, $newTitle);
                FcmService::sendToUser((int)$t['id'], $copy['title'], $copy['body'], [
                    'type' => 'CHALLENGE_UPDATED',
                    'challengeId' => (string)$challengeId,
                ]);
            }
        }

        Http::respond(self::buildChallengeDetail($pdo, $challengeId, $meId));
    }

    public static function upsertProgress(int $challengeId): void
    {
        $me = AuthMiddleware::requireUser();
        $meId = (int)$me['id'];
        $in = Http::jsonInput();

        // No Streak Freezes in challenges!
        if (!empty($in['isFrozen'])) {
            Http::error('FREEZE_NOT_ALLOWED', 'Streak Freezes are disabled in Challenge Habits.', 400);
        }

        $pdo = Db::pdo();
        self::assertChallengeMember($pdo, $challengeId, $meId, true);
        self::assertNotSuspendedFromChallenge($pdo, $challengeId, $meId);

        $newlyCompleted = false;
        $awardedRank = 0;
        $challengeTitle = '';
        $serverTodayEpoch = 0;

        $pdo->beginTransaction();
        try {
            // Lock challenge row to serialize concurrent check-ins cleanly (zero duplicate 1st place!)
            $cStmt = $pdo->prepare('SELECT * FROM dm_challenges WHERE id = ? FOR UPDATE');
            $cStmt->execute([$challengeId]);
            $challenge = $cStmt->fetch();
            if (!$challenge) {
                $pdo->rollBack();
                Http::error('NOT_FOUND', 'Challenge not found.', 404);
            }

            $challenge = self::syncChallengeLifecycle($pdo, $challenge);
            if ($challenge['status'] === 'COMPLETED') {
                $pdo->rollBack();
                Http::error('CHALLENGE_ENDED', 'This challenge has already finished.', 400);
            }

            $challengeTitle = (string)$challenge['title'];
            $serverTodayEpoch = self::todayEpochDayInTz((string)$challenge['timezone']);
            $requestedEpoch = isset($in['epochDay']) ? (int)$in['epochDay'] : $serverTodayEpoch;
            $trackingType = strtoupper((string)$challenge['tracking_type']);

            // APP_USAGE challenges allow syncing today (live preview) OR yesterday (exact midnight finalization)
            $isYesterdayAppUsageSync = ($trackingType === 'APP_USAGE' && $requestedEpoch === $serverTodayEpoch - 1);
            if ($requestedEpoch !== $serverTodayEpoch && !$isYesterdayAppUsageSync) {
                $pdo->rollBack();
                Http::error('TODAY_ONLY', 'Challenge check-ins are allowed for today only.', 400);
            }

            // Skip check-in window block for background APP_USAGE phone syncs
            if ($trackingType !== 'APP_USAGE') {
                $openMin = $challenge['checkin_open_minute'] !== null ? (int)$challenge['checkin_open_minute'] : null;
                $closeMin = $challenge['checkin_close_minute'] !== null ? (int)$challenge['checkin_close_minute'] : null;
                $tzName = (string)$challenge['timezone'];
                if (!ChallengeRules::isWindowOpen($openMin, $closeMin, ChallengeRules::nowMinuteInTz($tzName))) {
                    $pdo->rollBack();
                    $label = ChallengeRules::windowLabel($openMin, $closeMin);
                    Http::error('CHECKIN_WINDOW_CLOSED', "Check-ins are open {$label} ({$tzName}).", 400);
                }
            }

            $completedCount = max(0, (int)($in['completedCount'] ?? 0));
            $completedChecklistJson = is_string($in['completedChecklistJson'] ?? null) ? $in['completedChecklistJson'] : '[]';
            $timerSeconds = max(0, (int)($in['timerSecondsSpent'] ?? 0));
            $isAutoSync = !empty($in['isAutoSync']);
            $verifiedSource = strtoupper(trim((string)($in['verifiedSource'] ?? 'MANUAL')));
            if (!in_array($verifiedSource, ['MANUAL', 'ANDROID_USAGE_STATS'], true)) {
                $verifiedSource = 'MANUAL';
            }
            $usageBreakdownJson = null;
            if (is_string($in['usageBreakdownJson'] ?? null) && trim($in['usageBreakdownJson']) !== '') {
                $usageBreakdownJson = substr(trim($in['usageBreakdownJson']), 0, 1000);
            }

            $scoringMode = strtoupper((string)($challenge['scoring_mode'] ?? 'SPEED'));
            $maxAllowed = ($challenge['max_allowed_value'] !== null) ? (int)$challenge['max_allowed_value'] : null;

            // Compute metricValue cleanly for ranking (MOST_WINS / LEAST_WINS) and limit checks
            if (isset($in['metricValue']) && is_numeric($in['metricValue'])) {
                $metricValue = max(0, (int)$in['metricValue']);
            } elseif ($trackingType === 'COUNT') {
                $metricValue = $completedCount;
            } elseif ($trackingType === 'TIMER') {
                $metricValue = (int)floor($timerSeconds / 60);
            } else {
                $metricValue = $completedCount;
            }

            // Dedicated APP_USAGE flow: strictly phone-verified, NO manual check-in, counted at midnight next day!
            if ($trackingType === 'APP_USAGE') {
                if ($verifiedSource !== 'ANDROID_USAGE_STATS') {
                    $pdo->rollBack();
                    Http::error('PHONE_VERIFICATION_REQUIRED', 'Phone Usage mode reads real screen time automatically — manual check-ins are disabled.', 400);
                }

                $exStmt = $pdo->prepare(
                    'SELECT id FROM dm_challenge_checkins WHERE challenge_id = ? AND user_id = ? AND epoch_day = ? LIMIT 1'
                );
                $exStmt->execute([$challengeId, $meId, $requestedEpoch]);
                $exRow = $exStmt->fetch();

                $nowMicro = (new DateTimeImmutable('now', new DateTimeZone('UTC')))->format('Y-m-d H:i:s.u');
                if ($exRow) {
                    $pdo->prepare(
                        'UPDATE dm_challenge_checkins
                         SET completed_count = ?, metric_value = ?, verified_source = ?, usage_breakdown_json = ?,
                             checked_in_at = COALESCE(checked_in_at, ?)
                         WHERE id = ?'
                    )->execute([$metricValue, $metricValue, 'ANDROID_USAGE_STATS', $usageBreakdownJson, $nowMicro, (int)$exRow['id']]);
                } else {
                    $pdo->prepare(
                        'INSERT INTO dm_challenge_checkins (
                            challenge_id, user_id, epoch_day, completed_count, completed_checklist_json,
                            timer_seconds_spent, metric_value, verified_source, usage_breakdown_json,
                            is_completed, rank_order, points_awarded, checked_in_at
                         ) VALUES (?, ?, ?, ?, "[]", 0, ?, "ANDROID_USAGE_STATS", ?, 0, NULL, 0, ?)'
                    )->execute([$challengeId, $meId, $requestedEpoch, $metricValue, $metricValue, $usageBreakdownJson, $nowMicro]);
                }

                if ($isYesterdayAppUsageSync) {
                    // Midnight passed: finalize yesterday's winners strictly under the combined limit!
                    self::finalizeAppUsageDay($pdo, $challenge, $requestedEpoch);
                } else {
                    // Today is live only: keep is_completed=0 and 0 points until midnight (00:00 next day)
                    $pdo->prepare(
                        'UPDATE dm_challenge_checkins
                         SET is_completed = 0, rank_order = NULL, points_awarded = 0
                         WHERE challenge_id = ? AND user_id = ? AND epoch_day = ?'
                    )->execute([$challengeId, $meId, $requestedEpoch]);
                }
                $pdo->commit();
                Http::respond(self::buildChallengeDetail($pdo, $challengeId, $meId));
            }

            $existingStmt = $pdo->prepare(
                'SELECT id, is_completed, checked_in_at FROM dm_challenge_checkins
                 WHERE challenge_id = ? AND user_id = ? AND epoch_day = ? LIMIT 1'
            );
            $existingStmt->execute([$challengeId, $meId, $serverTodayEpoch]);
            $existing = $existingStmt->fetch();
            $wasCompleted = $existing && (int)$existing['is_completed'] === 1;

            // Hard daily limit enforcement for APP_USAGE or LEAST_WINS with max_allowed_value
            $limitExceeded = $maxAllowed !== null
                && ($trackingType === 'APP_USAGE' || $scoringMode === 'LEAST_WINS')
                && $metricValue > $maxAllowed;

            if ($limitExceeded) {
                // Record the observed value and REVOKE any earlier check-in for today!
                if ($existing) {
                    $pdo->prepare(
                        'UPDATE dm_challenge_checkins
                         SET completed_count = ?, completed_checklist_json = ?, timer_seconds_spent = ?,
                             metric_value = ?, verified_source = ?, usage_breakdown_json = ?,
                             is_completed = 0, rank_order = NULL, points_awarded = 0, checked_in_at = NULL
                         WHERE id = ?'
                    )->execute([
                        $completedCount, $completedChecklistJson, $timerSeconds,
                        $metricValue, $verifiedSource, $usageBreakdownJson,
                        (int)$existing['id'],
                    ]);
                } else {
                    $pdo->prepare(
                        'INSERT INTO dm_challenge_checkins (
                            challenge_id, user_id, epoch_day, completed_count, completed_checklist_json,
                            timer_seconds_spent, metric_value, verified_source, usage_breakdown_json,
                            is_completed, rank_order, points_awarded, checked_in_at
                         ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 0, NULL, 0, NULL)'
                    )->execute([
                        $challengeId, $meId, $serverTodayEpoch, $completedCount, $completedChecklistJson,
                        $timerSeconds, $metricValue, $verifiedSource, $usageBreakdownJson,
                    ]);
                }
                self::recalculateDayRanksAndTotals($pdo, $challengeId, $serverTodayEpoch);
                $pdo->commit();

                if ($isAutoSync) {
                    Http::respond(self::buildChallengeDetail($pdo, $challengeId, $meId));
                }
                $unitLabel = trim((string)($challenge['count_unit'] ?? ''));
                if ($unitLabel === '' && ($trackingType === 'APP_USAGE' || $trackingType === 'TIMER')) {
                    $unitLabel = 'min';
                }
                $suffix = $unitLabel !== '' ? (' ' . $unitLabel) : '';
                Http::error(
                    'LIMIT_EXCEEDED',
                    "Daily limit exceeded ({$metricValue}{$suffix} / {$maxAllowed}{$suffix} max). Check-in blocked for today.",
                    400
                );
            }

            // Determine completion strictly server-side from actual progress
            if ($trackingType === 'APP_USAGE') {
                // Background sync preserves completion status if already checked in; manual check-in completes when under cap
                $isCompleted = $isAutoSync ? $wasCompleted : !empty($in['isCompleted']);
            } elseif ($trackingType === 'COUNT') {
                if ($scoringMode === 'LEAST_WINS') {
                    $isCompleted = !empty($in['isCompleted']);
                } elseif ($scoringMode === 'MOST_WINS') {
                    $completedCount = max($completedCount, $metricValue);
                    $metricValue = $completedCount;
                    $isCompleted = $metricValue > 0;
                } else {
                    $isCompleted = $completedCount >= max(1, (int)$challenge['target_count']);
                }
            } elseif ($trackingType === 'TIMER') {
                if ($scoringMode === 'LEAST_WINS') {
                    $isCompleted = !empty($in['isCompleted']);
                } elseif ($scoringMode === 'MOST_WINS') {
                    $isCompleted = $metricValue > 0;
                } else {
                    $isCompleted = $timerSeconds >= max(1, (int)$challenge['timer_target_minutes']) * 60;
                }
            } elseif ($trackingType === 'CHECKLIST') {
                $items = json_decode((string)$challenge['checklist_items_json'], true);
                $checked = json_decode($completedChecklistJson, true);
                $itemCount = is_array($items) ? count($items) : 0;
                $validChecked = [];
                if ($itemCount > 0 && is_array($checked)) {
                    foreach ($checked as $idx) {
                        if (is_int($idx) && $idx >= 0 && $idx < $itemCount) {
                            $validChecked[$idx] = true;
                        }
                    }
                }
                $completedChecklistJson = json_encode(array_keys($validChecked));
                $completedCount = count($validChecked);
                $metricValue = $completedCount;
                $isCompleted = $itemCount > 0 && $completedCount >= $itemCount;
            } else {
                $isCompleted = !empty($in['isCompleted']);
            }

            if ($isCompleted) {
                $nowMicro = (new DateTimeImmutable('now', new DateTimeZone('UTC')))->format('Y-m-d H:i:s.u');
                if ($existing) {
                    $checkedAt = $wasCompleted && !empty($existing['checked_in_at'])
                        ? (string)$existing['checked_in_at']
                        : $nowMicro;
                    $pdo->prepare(
                        'UPDATE dm_challenge_checkins
                         SET completed_count = ?, completed_checklist_json = ?, timer_seconds_spent = ?,
                             metric_value = ?, verified_source = ?, usage_breakdown_json = ?,
                             is_completed = 1, checked_in_at = ?
                         WHERE id = ?'
                    )->execute([
                        $completedCount, $completedChecklistJson, $timerSeconds,
                        $metricValue, $verifiedSource, $usageBreakdownJson,
                        $checkedAt, (int)$existing['id'],
                    ]);
                } else {
                    $pdo->prepare(
                        'INSERT INTO dm_challenge_checkins (
                            challenge_id, user_id, epoch_day, completed_count, completed_checklist_json,
                            timer_seconds_spent, metric_value, verified_source, usage_breakdown_json,
                            is_completed, checked_in_at
                         ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 1, ?)'
                    )->execute([
                        $challengeId, $meId, $serverTodayEpoch, $completedCount, $completedChecklistJson,
                        $timerSeconds, $metricValue, $verifiedSource, $usageBreakdownJson, $nowMicro,
                    ]);
                }
                if (!$wasCompleted) {
                    $newlyCompleted = true;
                }
            } else {
                // Partial progress (not completed yet) or unchecking
                if ($existing) {
                    $pdo->prepare(
                        'UPDATE dm_challenge_checkins
                         SET completed_count = ?, completed_checklist_json = ?, timer_seconds_spent = ?,
                             metric_value = ?, verified_source = ?, usage_breakdown_json = ?,
                             is_completed = 0, rank_order = NULL, points_awarded = 0, checked_in_at = NULL
                         WHERE id = ?'
                    )->execute([
                        $completedCount, $completedChecklistJson, $timerSeconds,
                        $metricValue, $verifiedSource, $usageBreakdownJson,
                        (int)$existing['id'],
                    ]);
                } else {
                    $pdo->prepare(
                        'INSERT INTO dm_challenge_checkins (
                            challenge_id, user_id, epoch_day, completed_count, completed_checklist_json,
                            timer_seconds_spent, metric_value, verified_source, usage_breakdown_json,
                            is_completed, rank_order, points_awarded, checked_in_at
                         ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 0, NULL, 0, NULL)'
                    )->execute([
                        $challengeId, $meId, $serverTodayEpoch, $completedCount, $completedChecklistJson,
                        $timerSeconds, $metricValue, $verifiedSource, $usageBreakdownJson,
                    ]);
                }
            }

            $ranksMap = self::recalculateDayRanksAndTotals($pdo, $challengeId, $serverTodayEpoch);
            $awardedRank = (int)($ranksMap[$meId] ?? 0);

            $pdo->commit();
        } catch (Throwable $e) {
            if ($pdo->inTransaction()) {
                $pdo->rollBack();
            }
            throw $e;
        }

        // Notify unfinished friends with their Women/Men persona copy!
        if ($newlyCompleted && $awardedRank > 0) {
            self::notifyUnfinishedMembers($pdo, $challengeId, $meId, $me, $challengeTitle, $serverTodayEpoch, $awardedRank);
        }

        Http::respond(self::buildChallengeDetail($pdo, $challengeId, $meId));
    }

    public static function uncheckToday(int $challengeId): void
    {
        $me = AuthMiddleware::requireUser();
        $meId = (int)$me['id'];
        $pdo = Db::pdo();
        self::assertChallengeMember($pdo, $challengeId, $meId, true);
        self::assertNotSuspendedFromChallenge($pdo, $challengeId, $meId);

        $pdo->beginTransaction();
        try {
            $cStmt = $pdo->prepare('SELECT * FROM dm_challenges WHERE id = ? FOR UPDATE');
            $cStmt->execute([$challengeId]);
            $challenge = $cStmt->fetch();
            if (!$challenge) {
                $pdo->rollBack();
                Http::error('NOT_FOUND', 'Challenge not found.', 404);
            }
            $challenge = self::syncChallengeLifecycle($pdo, $challenge);
            if ($challenge['status'] === 'COMPLETED') {
                $pdo->rollBack();
                Http::error('CHALLENGE_ENDED', 'This challenge has already finished.', 400);
            }
            if (strtoupper((string)$challenge['tracking_type']) === 'APP_USAGE') {
                $pdo->rollBack();
                Http::error('AUTO_TRACKED_ONLY', 'Phone Usage challenges are tracked automatically — manual check-in changes are disabled.', 400);
            }
            $openMin = $challenge['checkin_open_minute'] !== null ? (int)$challenge['checkin_open_minute'] : null;
            $closeMin = $challenge['checkin_close_minute'] !== null ? (int)$challenge['checkin_close_minute'] : null;
            $tzName = (string)$challenge['timezone'];
            if (!ChallengeRules::isWindowOpen($openMin, $closeMin, ChallengeRules::nowMinuteInTz($tzName))) {
                $pdo->rollBack();
                $label = ChallengeRules::windowLabel($openMin, $closeMin);
                Http::error('CHECKIN_WINDOW_CLOSED', "Check-ins are open {$label} ({$tzName}).", 400);
            }
            $todayEpoch = self::todayEpochDayInTz((string)$challenge['timezone']);
            $pdo->prepare('DELETE FROM dm_challenge_checkins WHERE challenge_id = ? AND user_id = ? AND epoch_day = ?')
                ->execute([$challengeId, $meId, $todayEpoch]);

            self::recalculateDayRanksAndTotals($pdo, $challengeId, $todayEpoch);
            $pdo->commit();
        } catch (Throwable $e) {
            if ($pdo->inTransaction()) {
                $pdo->rollBack();
            }
            throw $e;
        }

        Http::respond(self::buildChallengeDetail($pdo, $challengeId, $meId));
    }

    /**
     * Allows the challenge creator to remove a member's unverified/false submission for today
     * and immediately recalculate ranks & points.
     */
    public static function creatorRemoveSubmission(int $challengeId, int $targetUserId): void
    {
        $me = AuthMiddleware::requireUser();
        $meId = (int)$me['id'];
        $pdo = Db::pdo();

        $pdo->beginTransaction();
        try {
            $cStmt = $pdo->prepare('SELECT * FROM dm_challenges WHERE id = ? FOR UPDATE');
            $cStmt->execute([$challengeId]);
            $challenge = $cStmt->fetch();
            if (!$challenge) {
                $pdo->rollBack();
                Http::error('NOT_FOUND', 'Challenge not found.', 404);
            }
            if ((int)$challenge['creator_id'] !== $meId) {
                $pdo->rollBack();
                Http::error('NOT_CREATOR', 'Only the challenge creator can remove a member submission.', 403);
            }
            $challenge = self::syncChallengeLifecycle($pdo, $challenge);
            if ($challenge['status'] === 'COMPLETED') {
                $pdo->rollBack();
                Http::error('CHALLENGE_ENDED', 'This challenge has already finished.', 400);
            }
            if (strtoupper((string)$challenge['tracking_type']) === 'APP_USAGE') {
                $pdo->rollBack();
                Http::error('AUTO_TRACKED_ONLY', 'Phone Usage challenges are tracked automatically — manual check-in changes are disabled.', 400);
            }

            $todayEpoch = self::todayEpochDayInTz((string)$challenge['timezone']);
            $pdo->prepare('DELETE FROM dm_challenge_checkins WHERE challenge_id = ? AND user_id = ? AND epoch_day = ?')
                ->execute([$challengeId, $targetUserId, $todayEpoch]);

            self::recalculateDayRanksAndTotals($pdo, $challengeId, $todayEpoch);
            $pdo->commit();
        } catch (Throwable $e) {
            if ($pdo->inTransaction()) {
                $pdo->rollBack();
            }
            throw $e;
        }

        // Notify the member that their submission was removed
        if ($targetUserId !== $meId && class_exists('FcmService')) {
            $myName = $me['display_name'] !== '' ? (string)$me['display_name'] : ('@' . (string)$me['username']);
            $title = (string)($challenge['title'] ?? 'Challenge');
            FcmService::sendToUser(
                $targetUserId,
                "Submission removed · {$title}",
                "{$myName} removed your check-in for today because it wasn't verified.",
                [
                    'type' => 'CHALLENGE_SUBMISSION_REMOVED',
                    'challengeId' => (string)$challengeId,
                ]
            );
        }

        Http::respond(self::buildChallengeDetail($pdo, $challengeId, $meId));
    }

    public static function recalculateDayRanksAndTotals(PDO $pdo, int $challengeId, int $epochDay): array
    {
        $metaStmt = $pdo->prepare('SELECT scoring_mode, reset_cadence, timezone FROM dm_challenges WHERE id = ? LIMIT 1');
        $metaStmt->execute([$challengeId]);
        $meta = $metaStmt->fetch() ?: [];
        $scoringMode = strtoupper((string)($meta['scoring_mode'] ?? 'SPEED'));
        $resetCadence = strtoupper((string)($meta['reset_cadence'] ?? 'NONE'));
        $tzName = (string)($meta['timezone'] ?? 'UTC');

        $orderSql = 'checked_in_at ASC, id ASC';
        if ($scoringMode === 'MOST_WINS') {
            $orderSql = 'metric_value DESC, checked_in_at ASC, id ASC';
        } elseif ($scoringMode === 'LEAST_WINS') {
            $orderSql = 'metric_value ASC, checked_in_at ASC, id ASC';
        }

        $rowsStmt = $pdo->prepare(
            "SELECT id, user_id, metric_value
             FROM dm_challenge_checkins
             WHERE challenge_id = ? AND epoch_day = ? AND is_completed = 1
             ORDER BY {$orderSql}"
        );
        $rowsStmt->execute([$challengeId, $epochDay]);
        $completedRows = $rowsStmt->fetchAll();

        $ranked = ChallengeRules::computeDailyRanksAndPoints($completedRows, $scoringMode);
        $updCheckin = $pdo->prepare('UPDATE dm_challenge_checkins SET rank_order = ?, points_awarded = ? WHERE id = ?');
        $ranksByUser = [];
        foreach ($ranked as $r) {
            $updCheckin->execute([$r['rank'], $r['points'], $r['id']]);
            $ranksByUser[$r['user_id']] = $r['rank'];
        }

        // Keep every member's cached total_points exact (weekly season window if WEEKLY cadence)
        if ($resetCadence === 'WEEKLY') {
            $weekStart = self::currentWeekStartEpochInTz($tzName);
            $pdo->prepare(
                'UPDATE dm_challenge_members cm
                 SET total_points = COALESCE((
                     SELECT SUM(cc.points_awarded)
                     FROM dm_challenge_checkins cc
                     WHERE cc.challenge_id = cm.challenge_id AND cc.user_id = cm.user_id
                       AND cc.is_completed = 1 AND cc.epoch_day >= ?
                 ), 0)
                 WHERE cm.challenge_id = ?'
            )->execute([$weekStart, $challengeId]);
        } else {
            $pdo->prepare(
                'UPDATE dm_challenge_members cm
                 SET total_points = COALESCE((
                     SELECT SUM(cc.points_awarded)
                     FROM dm_challenge_checkins cc
                     WHERE cc.challenge_id = cm.challenge_id AND cc.user_id = cm.user_id AND cc.is_completed = 1
                 ), 0)
                 WHERE cm.challenge_id = ?'
            )->execute([$challengeId]);
        }

        return $ranksByUser;
    }

    private static function notifyUnfinishedMembers(
        PDO $pdo,
        int $challengeId,
        int $actorId,
        array $actorUser,
        string $challengeTitle,
        int $todayEpoch,
        int $rankOrder
    ): void {
        $stmt = $pdo->prepare(
            'SELECT u.id, u.notification_style
             FROM dm_challenge_members cm
             JOIN dm_users u ON u.id = cm.user_id
             LEFT JOIN dm_challenge_checkins cc
               ON cc.challenge_id = cm.challenge_id AND cc.user_id = cm.user_id AND cc.epoch_day = ? AND cc.is_completed = 1
             WHERE cm.challenge_id = ? AND cm.status = "ACCEPTED" AND cm.user_id != ? AND u.is_suspended = 0 AND cc.id IS NULL'
        );
        $stmt->execute([$todayEpoch, $challengeId, $actorId]);
        $actorName = $actorUser['display_name'] !== '' ? (string)$actorUser['display_name'] : ('@' . (string)$actorUser['username']);
        foreach ($stmt->fetchAll() as $target) {
            $copy = NotificationTemplates::friendCompletedChallenge(
                (string)$target['notification_style'],
                $actorName,
                $challengeTitle,
                $rankOrder
            );
            FcmService::sendToUser((int)$target['id'], $copy['title'], $copy['body'], [
                'type' => 'CHALLENGE_FRIEND_DONE',
                'challengeId' => (string)$challengeId,
            ]);
        }
    }

    public static function buildChallengeDetail(PDO $pdo, int $challengeId, int $viewerUserId): array
    {
        $cStmt = $pdo->prepare(
            'SELECT c.*, u.display_name AS creator_name, u.username AS creator_username
             FROM dm_challenges c
             JOIN dm_users u ON u.id = c.creator_id
             WHERE c.id = ? LIMIT 1'
        );
        $cStmt->execute([$challengeId]);
        $c = $cStmt->fetch();
        if (!$c) {
            Http::error('NOT_FOUND', 'Challenge not found.', 404);
        }
        $c = self::syncChallengeLifecycle($pdo, $c);
        $todayEpoch = self::todayEpochDayInTz((string)$c['timezone']);

        $mStmt = $pdo->prepare(
            'SELECT cm.user_id, cm.status, cm.total_points, cm.suspended_until, cm.suspension_reason,
                    u.username, u.display_name,
                    cc.is_completed AS today_completed, cc.rank_order AS today_rank,
                    cc.points_awarded AS today_points, cc.checked_in_at AS today_checked_in_at,
                    cc.completed_count AS today_count, cc.completed_checklist_json AS today_checklist_json,
                    cc.timer_seconds_spent AS today_timer_seconds,
                    cc.metric_value AS today_metric_value, cc.verified_source AS today_verified_source,
                    cc.usage_breakdown_json AS today_usage_breakdown_json
             FROM dm_challenge_members cm
             JOIN dm_users u ON u.id = cm.user_id
             LEFT JOIN dm_challenge_checkins cc
               ON cc.challenge_id = cm.challenge_id AND cc.user_id = cm.user_id AND cc.epoch_day = ?
             WHERE cm.challenge_id = ? AND cm.status = "ACCEPTED"
             ORDER BY cm.total_points DESC, COALESCE(cc.rank_order, 9999) ASC, cm.joined_at ASC'
        );
        $mStmt->execute([$todayEpoch, $challengeId]);
        $members = $mStmt->fetchAll();

        $topPoints = !empty($members) ? (int)$members[0]['total_points'] : 0;
        $leaderboard = [];
        $todayRace = [];
        $winnerUserIds = [];
        $pos = 1;

        $streakStmt = $pdo->prepare(
            'SELECT epoch_day FROM dm_challenge_checkins
             WHERE challenge_id = ? AND user_id = ? AND is_completed = 1
             ORDER BY epoch_day DESC'
        );

        $isAppUsage = strtoupper((string)($c['tracking_type'] ?? '')) === 'APP_USAGE';
        $maxAllowedCap = isset($c['max_allowed_value']) && $c['max_allowed_value'] !== null ? (int)$c['max_allowed_value'] : 60;

        foreach ($members as $m) {
            $uid = (int)$m['user_id'];
            $pts = (int)$m['total_points'];
            $isWinner = $c['status'] === 'COMPLETED' && $topPoints > 0 && $pts === $topPoints;
            if ($isWinner) {
                $winnerUserIds[] = $uid;
            }

            $streakStmt->execute([$challengeId, $uid]);
            $doneDays = array_map('intval', $streakStmt->fetchAll(PDO::FETCH_COLUMN));
            $doneSet = array_flip($doneDays);
            $cursor = isset($doneSet[$todayEpoch]) ? $todayEpoch : $todayEpoch - 1;
            $streak = 0;
            while (isset($doneSet[$cursor])) {
                $streak++;
                $cursor--;
            }

            $suspIso = ChallengeRules::activeSuspendedIso($m['suspended_until'] ?? null);
            $hasSyncedToday = $m['today_checked_in_at'] !== null;
            $entry = [
                'position' => $pos++,
                'userId' => $uid,
                'username' => $m['username'],
                'displayName' => (string)$m['display_name'],
                'totalPoints' => $pts,
                'currentStreak' => $streak,
                'isWinner' => $isWinner,
                'todayCompleted' => (int)($m['today_completed'] ?? 0) === 1,
                'todaySynced' => $hasSyncedToday,
                'todayRank' => $m['today_rank'] !== null ? (int)$m['today_rank'] : null,
                'todayPoints' => (int)($m['today_points'] ?? 0),
                'todayCheckedInAt' => $m['today_checked_in_at'],
                'todayCount' => (int)($m['today_count'] ?? 0),
                'todayChecklistJson' => $m['today_checklist_json'] ?? '[]',
                'todayTimerSeconds' => (int)($m['today_timer_seconds'] ?? 0),
                'todayMetricValue' => (int)($m['today_metric_value'] ?? 0),
                'todayVerifiedSource' => (string)($m['today_verified_source'] ?? 'MANUAL'),
                'todayUsageBreakdownJson' => $m['today_usage_breakdown_json'],
                'suspendedUntil' => $suspIso,
                'suspensionReason' => $suspIso !== null ? (string)($m['suspension_reason'] ?? '') : '',
            ];
            $leaderboard[] = $entry;
            if ($isAppUsage) {
                if ($hasSyncedToday) {
                    $todayRace[] = $entry;
                }
            } elseif ($entry['todayCompleted']) {
                $todayRace[] = $entry;
            }
        }

        if ($isAppUsage) {
            // Sort live today standings: members strictly under combined cap first (least time wins), then over-cap
            usort($todayRace, static function (array $a, array $b) use ($maxAllowedCap): int {
                $aUnder = self::isUnderAppUsageLimit((int)$a['todayMetricValue'], $maxAllowedCap) ? 0 : 1;
                $bUnder = self::isUnderAppUsageLimit((int)$b['todayMetricValue'], $maxAllowedCap) ? 0 : 1;
                if ($aUnder !== $bUnder) {
                    return $aUnder <=> $bUnder;
                }
                $cmp = ((int)$a['todayMetricValue']) <=> ((int)$b['todayMetricValue']);
                if ($cmp !== 0) {
                    return $cmp;
                }
                return ((int)$a['userId']) <=> ((int)$b['userId']);
            });
            $underIndices = [];
            foreach ($todayRace as $idx => $tr) {
                if (self::isUnderAppUsageLimit((int)$tr['todayMetricValue'], $maxAllowedCap)) {
                    $underIndices[] = $idx;
                } else {
                    $todayRace[$idx]['todayRank'] = null;
                    $todayRace[$idx]['todayTied'] = false;
                }
            }
            $uCount = count($underIndices);
            $u = 0;
            while ($u < $uCount) {
                $startRank = $u + 1;
                $val = (int)$todayRace[$underIndices[$u]]['todayMetricValue'];
                $v = $u + 1;
                while ($v < $uCount && (int)$todayRace[$underIndices[$v]]['todayMetricValue'] === $val) {
                    $v++;
                }
                $tied = ($v - $u) > 1;
                for ($k = $u; $k < $v; $k++) {
                    $todayRace[$underIndices[$k]]['todayRank'] = $startRank;
                    $todayRace[$underIndices[$k]]['todayTied'] = $tied;
                }
                $u = $v;
            }
        } else {
            usort($todayRace, static function (array $a, array $b): int {
                $ra = $a['todayRank'] ?? 9999;
                $rb = $b['todayRank'] ?? 9999;
                if ($ra !== $rb) {
                    return $ra <=> $rb;
                }
                $ta = (string)($a['todayCheckedInAt'] ?? '');
                $tb = (string)($b['todayCheckedInAt'] ?? '');
                if ($ta !== $tb) {
                    return $ta <=> $tb;
                }
                return ((int)$a['userId']) <=> ((int)$b['userId']);
            });
            $rankCounts = [];
            foreach ($todayRace as $tr) {
                if ($tr['todayRank'] !== null) {
                    $rk = (int)$tr['todayRank'];
                    $rankCounts[$rk] = ($rankCounts[$rk] ?? 0) + 1;
                }
            }
            foreach ($todayRace as &$tr) {
                $rk = $tr['todayRank'];
                $tr['todayTied'] = $rk !== null && (($rankCounts[(int)$rk] ?? 0) > 1);
            }
            unset($tr);
        }

        // Propagate todayTied onto leaderboard entries as well
        $tiedByUser = [];
        foreach ($todayRace as $tr) {
            $tiedByUser[(int)$tr['userId']] = !empty($tr['todayTied']);
        }
        foreach ($leaderboard as &$lbRow) {
            $lbRow['todayTied'] = $tiedByUser[(int)$lbRow['userId']] ?? false;
        }
        unset($lbRow);

        // Latest finalized midnight results (for APP_USAGE challenges: most recent past day < today)
        $latestFinalizedEpochDay = null;
        $latestFinalizedResults = [];
        if ($isAppUsage) {
            $lastDayStmt = $pdo->prepare(
                'SELECT MAX(epoch_day) FROM dm_challenge_checkins
                 WHERE challenge_id = ? AND epoch_day < ? AND verified_source = "ANDROID_USAGE_STATS"'
            );
            $lastDayStmt->execute([$challengeId, $todayEpoch]);
            $lastDayVal = $lastDayStmt->fetchColumn();
            if ($lastDayVal !== false && $lastDayVal !== null) {
                $latestFinalizedEpochDay = (int)$lastDayVal;
                $finStmt = $pdo->prepare(
                    'SELECT cc.user_id, cc.metric_value, cc.is_completed, cc.rank_order, cc.points_awarded,
                            cc.usage_breakdown_json, u.display_name, u.username
                     FROM dm_challenge_checkins cc
                     JOIN dm_users u ON u.id = cc.user_id
                     WHERE cc.challenge_id = ? AND cc.epoch_day = ?
                     ORDER BY cc.is_completed DESC, COALESCE(cc.rank_order, 9999) ASC, cc.metric_value ASC'
                );
                $finStmt->execute([$challengeId, $latestFinalizedEpochDay]);
                foreach ($finStmt->fetchAll() as $fr) {
                    $latestFinalizedResults[] = [
                        'userId' => (int)$fr['user_id'],
                        'displayName' => (string)$fr['display_name'],
                        'username' => $fr['username'],
                        'metricValue' => (int)$fr['metric_value'],
                        'isWinner' => (int)$fr['is_completed'] === 1,
                        'rank' => $fr['rank_order'] !== null ? (int)$fr['rank_order'] : null,
                        'pointsAwarded' => (int)$fr['points_awarded'],
                        'usageBreakdownJson' => $fr['usage_breakdown_json'],
                    ];
                }
            }
        }

        $myMember = null;
        foreach ($leaderboard as $row) {
            if ($row['userId'] === $viewerUserId) {
                $myMember = $row;
                break;
            }
        }

        $openMin = $c['checkin_open_minute'] !== null ? (int)$c['checkin_open_minute'] : null;
        $closeMin = $c['checkin_close_minute'] !== null ? (int)$c['checkin_close_minute'] : null;
        $tzName = (string)$c['timezone'];
        $inviteCode = self::ensureChallengeInviteCode($pdo, $c);
        $baseUrl = rtrim(Config::get('PUBLIC_BASE_URL', 'https://modali.powerpme.com/daymark'), '/');

        $trackedPkgs = json_decode((string)($c['tracked_packages_json'] ?? '[]'), true);
        if (!is_array($trackedPkgs)) {
            $trackedPkgs = [];
        }

        $awardsStmt = $pdo->prepare(
            'SELECT a.id, a.challenge_id, a.user_id, a.period_key, a.challenge_title, a.rank_position, a.points, a.created_at,
                    u.display_name, u.username
             FROM dm_challenge_awards a
             JOIN dm_users u ON u.id = a.user_id
             WHERE a.challenge_id = ?
             ORDER BY a.created_at DESC, a.rank_position ASC
             LIMIT 12'
        );
        $awardsStmt->execute([$challengeId]);
        $recentAwards = array_map(static fn(array $r) => [
            'id' => (int)$r['id'],
            'challengeId' => (int)$r['challenge_id'],
            'userId' => (int)$r['user_id'],
            'displayName' => (string)$r['display_name'],
            'username' => $r['username'],
            'periodKey' => (string)$r['period_key'],
            'challengeTitle' => (string)$r['challenge_title'],
            'rankPosition' => (int)$r['rank_position'],
            'points' => (int)$r['points'],
            'createdAt' => (string)$r['created_at'],
        ], $awardsStmt->fetchAll());

        return [
            'challenge' => [
                'id' => (int)$c['id'],
                'creatorId' => (int)$c['creator_id'],
                'creatorName' => (string)$c['creator_name'],
                'title' => (string)$c['title'],
                'description' => (string)$c['description'],
                'iconKey' => (string)$c['icon_key'],
                'colorHex' => (int)$c['color_hex'],
                'habitType' => (string)$c['habit_type'],
                'trackingType' => (string)$c['tracking_type'],
                'targetCount' => (int)$c['target_count'],
                'maxAllowedValue' => isset($c['max_allowed_value']) && $c['max_allowed_value'] !== null ? (int)$c['max_allowed_value'] : null,
                'countUnit' => (string)$c['count_unit'],
                'timerTargetMinutes' => (int)$c['timer_target_minutes'],
                'checklistItemsJson' => (string)$c['checklist_items_json'],
                'frequencyType' => (string)$c['frequency_type'],
                'frequencyDaysCsv' => (string)$c['frequency_days_csv'],
                'targetDaysPerPeriod' => (int)$c['target_days_per_period'],
                'periodUnit' => (string)$c['period_unit'],
                'durationType' => (string)$c['duration_type'],
                'resetCadence' => (string)($c['reset_cadence'] ?? 'NONE'),
                'scoringMode' => (string)($c['scoring_mode'] ?? 'SPEED'),
                'verificationSource' => (string)($c['verification_source'] ?? 'MANUAL'),
                'trackedPackages' => $trackedPkgs,
                'specialMonth' => $c['special_month'] ?? null,
                'specialKey' => $c['special_key'] ?? null,
                'startEpochDay' => (int)$c['start_epoch_day'],
                'endEpochDay' => $c['end_epoch_day'] !== null ? (int)$c['end_epoch_day'] : null,
                'timezone' => $tzName,
                'checkinOpenMinute' => $openMin,
                'checkinCloseMinute' => $closeMin,
                'isCheckinOpenNow' => ChallengeRules::isWindowOpen($openMin, $closeMin, ChallengeRules::nowMinuteInTz($tzName)),
                'checkinWindowLabel' => ChallengeRules::windowLabel($openMin, $closeMin),
                'serverTodayEpochDay' => $todayEpoch,
                'status' => (string)$c['status'],
                'inviteCode' => $inviteCode,
                'inviteUrl' => $baseUrl . '/c/' . rawurlencode($inviteCode),
                'allowFreeze' => false,
                'winnerUserIds' => $winnerUserIds,
            ],
            'myProgress' => $myMember,
            'leaderboard' => $leaderboard,
            'todayRace' => $todayRace,
            'recentAwards' => $recentAwards,
            'latestFinalizedEpochDay' => $latestFinalizedEpochDay,
            'latestFinalizedResults' => $latestFinalizedResults,
        ];
    }

    private static function formatChallengeSummary(PDO $pdo, array $c, int $meId): array
    {
        $cid = (int)$c['id'];
        $todayEpoch = self::todayEpochDayInTz((string)$c['timezone']);
        $cntStmt = $pdo->prepare('SELECT COUNT(*) FROM dm_challenge_members WHERE challenge_id = ? AND status = "ACCEPTED"');
        $cntStmt->execute([$cid]);
        $memberCount = (int)$cntStmt->fetchColumn();

        $myChk = $pdo->prepare(
            'SELECT is_completed, rank_order, points_awarded FROM dm_challenge_checkins
             WHERE challenge_id = ? AND user_id = ? AND epoch_day = ? LIMIT 1'
        );
        $myChk->execute([$cid, $meId, $todayEpoch]);
        $todayRow = $myChk->fetch();

        $rankStmt = $pdo->prepare(
            'SELECT user_id, display_name, total_points FROM dm_challenge_members cm
             JOIN dm_users u ON u.id = cm.user_id
             WHERE cm.challenge_id = ? AND cm.status = "ACCEPTED"
             ORDER BY cm.total_points DESC, cm.joined_at ASC'
        );
        $rankStmt->execute([$cid]);
        $ranked = $rankStmt->fetchAll();
        $myRank = 0;
        $leaderName = '';
        $leaderPoints = 0;
        foreach ($ranked as $idx => $r) {
            if ($idx === 0) {
                $leaderName = (string)$r['display_name'];
                $leaderPoints = (int)$r['total_points'];
            }
            if ((int)$r['user_id'] === $meId) {
                $myRank = $idx + 1;
            }
        }

        $openMin = $c['checkin_open_minute'] !== null ? (int)$c['checkin_open_minute'] : null;
        $closeMin = $c['checkin_close_minute'] !== null ? (int)$c['checkin_close_minute'] : null;
        $tzName = (string)$c['timezone'];
        $inviteCode = self::ensureChallengeInviteCode($pdo, $c);
        $baseUrl = rtrim(Config::get('PUBLIC_BASE_URL', 'https://modali.powerpme.com/daymark'), '/');

        return [
            'id' => $cid,
            'title' => (string)$c['title'],
            'iconKey' => (string)$c['icon_key'],
            'colorHex' => (int)$c['color_hex'],
            'habitType' => (string)$c['habit_type'],
            'trackingType' => (string)$c['tracking_type'],
            'targetCount' => (int)$c['target_count'],
            'maxAllowedValue' => isset($c['max_allowed_value']) && $c['max_allowed_value'] !== null ? (int)$c['max_allowed_value'] : null,
            'countUnit' => (string)$c['count_unit'],
            'timerTargetMinutes' => (int)$c['timer_target_minutes'],
            'durationType' => (string)$c['duration_type'],
            'resetCadence' => (string)($c['reset_cadence'] ?? 'NONE'),
            'scoringMode' => (string)($c['scoring_mode'] ?? 'SPEED'),
            'verificationSource' => (string)($c['verification_source'] ?? 'MANUAL'),
            'specialKey' => $c['special_key'] ?? null,
            'specialMonth' => $c['special_month'] ?? null,
            'startEpochDay' => (int)$c['start_epoch_day'],
            'endEpochDay' => $c['end_epoch_day'] !== null ? (int)$c['end_epoch_day'] : null,
            'serverTodayEpochDay' => $todayEpoch,
            'checkinOpenMinute' => $openMin,
            'checkinCloseMinute' => $closeMin,
            'checkinWindowLabel' => ChallengeRules::windowLabel($openMin, $closeMin),
            'isCheckinOpenNow' => ChallengeRules::isWindowOpen($openMin, $closeMin, ChallengeRules::nowMinuteInTz($tzName)),
            'status' => (string)$c['status'],
            'inviteCode' => $inviteCode,
            'inviteUrl' => $baseUrl . '/c/' . rawurlencode($inviteCode),
            'creatorName' => (string)$c['creator_name'],
            'memberCount' => $memberCount,
            'myPoints' => (int)$c['my_points'],
            'myRank' => $myRank,
            'todayCompleted' => $todayRow && (int)$todayRow['is_completed'] === 1,
            'todayRank' => $todayRow && $todayRow['rank_order'] !== null ? (int)$todayRow['rank_order'] : null,
            'leaderName' => $leaderName,
            'leaderPoints' => $leaderPoints,
            'allowFreeze' => false,
        ];
    }

    public static function isUnderAppUsageLimit(int $usedMinutes, ?int $maxAllowed): bool
    {
        if ($maxAllowed === null) {
            return true;
        }
        if ($maxAllowed <= 0) {
            return $usedMinutes === 0;
        }
        return $usedMinutes < $maxAllowed;
    }

    public static function finalizeAppUsageDay(PDO $pdo, array $challenge, int $epochDay): void
    {
        $cid = (int)$challenge['id'];
        $maxAllowed = isset($challenge['max_allowed_value']) && $challenge['max_allowed_value'] !== null
            ? (int)$challenge['max_allowed_value']
            : 60;

        $rowsStmt = $pdo->prepare(
            'SELECT id, user_id, metric_value
             FROM dm_challenge_checkins
             WHERE challenge_id = ? AND epoch_day = ? AND verified_source = "ANDROID_USAGE_STATS"
             ORDER BY metric_value ASC, checked_in_at ASC, id ASC'
        );
        $rowsStmt->execute([$cid, $epochDay]);
        $rows = $rowsStmt->fetchAll();

        $upd = $pdo->prepare(
            'UPDATE dm_challenge_checkins
             SET is_completed = ?, rank_order = ?, points_awarded = ?
             WHERE id = ?'
        );
        $eligibleRows = [];
        foreach ($rows as $r) {
            $used = (int)$r['metric_value'];
            if (self::isUnderAppUsageLimit($used, $maxAllowed)) {
                $eligibleRows[] = $r;
            } else {
                $upd->execute([0, null, 0, (int)$r['id']]);
            }
        }
        $rankedEligible = ChallengeRules::computeDailyRanksAndPoints($eligibleRows, 'LEAST_WINS');
        foreach ($rankedEligible as $r) {
            $upd->execute([1, $r['rank'], $r['points'], $r['id']]);
        }

        // Recalculate member totals (respecting WEEKLY reset cadence if enabled)
        $resetCadence = strtoupper((string)($challenge['reset_cadence'] ?? 'NONE'));
        $tzName = (string)($challenge['timezone'] ?? 'UTC');
        if ($resetCadence === 'WEEKLY') {
            $weekStart = self::currentWeekStartEpochInTz($tzName);
            $pdo->prepare(
                'UPDATE dm_challenge_members cm
                 SET total_points = COALESCE((
                     SELECT SUM(cc.points_awarded)
                     FROM dm_challenge_checkins cc
                     WHERE cc.challenge_id = cm.challenge_id AND cc.user_id = cm.user_id
                       AND cc.is_completed = 1 AND cc.epoch_day >= ?
                 ), 0)
                 WHERE cm.challenge_id = ?'
            )->execute([$weekStart, $cid]);
        } else {
            $pdo->prepare(
                'UPDATE dm_challenge_members cm
                 SET total_points = COALESCE((
                     SELECT SUM(cc.points_awarded)
                     FROM dm_challenge_checkins cc
                     WHERE cc.challenge_id = cm.challenge_id AND cc.user_id = cm.user_id AND cc.is_completed = 1
                 ), 0)
                 WHERE cm.challenge_id = ?'
            )->execute([$cid]);
        }
    }

    public static function syncChallengeLifecycle(PDO $pdo, array $c): array
    {
        $cid = (int)$c['id'];
        $tz = (string)($c['timezone'] ?? 'UTC');
        $resetCadence = strtoupper((string)($c['reset_cadence'] ?? 'NONE'));
        $trackingType = strtoupper((string)($c['tracking_type'] ?? ''));

        // Midnight auto-finalization for APP_USAGE challenges: finalize any past day (< today) automatically!
        if ($trackingType === 'APP_USAGE') {
            $todayEpoch = self::todayEpochDayInTz($tz);
            $pendingStmt = $pdo->prepare(
                'SELECT DISTINCT epoch_day FROM dm_challenge_checkins
                 WHERE challenge_id = ? AND epoch_day < ? AND verified_source = "ANDROID_USAGE_STATS"
                   AND is_completed = 0 AND rank_order IS NULL
                 ORDER BY epoch_day ASC
                 LIMIT 14'
            );
            $pendingStmt->execute([$cid, $todayEpoch]);
            foreach ($pendingStmt->fetchAll(PDO::FETCH_COLUMN) as $pastDay) {
                self::finalizeAppUsageDay($pdo, $c, (int)$pastDay);
            }
        }

        // Weekly Season Rollover: snapshot previous week's top 3 awards and reset current week's total_points cleanly
        if ($resetCadence === 'WEEKLY' && $c['status'] === 'ACTIVE') {
            $weekStart = self::currentWeekStartEpochInTz($tz);
            $prevWeekStart = $weekStart - 7;
            $prevWeekEnd = $weekStart - 1;
            $prevPeriodKey = self::isoWeekKeyForEpoch($prevWeekStart);

            $chkAw = $pdo->prepare('SELECT 1 FROM dm_challenge_awards WHERE challenge_id = ? AND period_key = ? LIMIT 1');
            $chkAw->execute([$cid, $prevPeriodKey]);
            if (!$chkAw->fetch()) {
                $prevWinners = $pdo->prepare(
                    'SELECT cc.user_id, SUM(cc.points_awarded) AS pts
                     FROM dm_challenge_checkins cc
                     WHERE cc.challenge_id = ? AND cc.is_completed = 1 AND cc.epoch_day BETWEEN ? AND ?
                     GROUP BY cc.user_id
                     HAVING pts > 0
                     ORDER BY pts DESC
                     LIMIT 3'
                );
                $prevWinners->execute([$cid, $prevWeekStart, $prevWeekEnd]);
                $rows = $prevWinners->fetchAll();
                if (!empty($rows)) {
                    $title = (string)($c['title'] ?? 'Weekly Challenge');
                    $insAw = $pdo->prepare(
                        'INSERT IGNORE INTO dm_challenge_awards (challenge_id, user_id, period_key, challenge_title, rank_position, points)
                         VALUES (?, ?, ?, ?, ?, ?)'
                    );
                    $pos = 1;
                    foreach ($rows as $wr) {
                        $insAw->execute([$cid, (int)$wr['user_id'], $prevPeriodKey, mb_substr($title, 0, 160), $pos++, (int)$wr['pts']]);
                    }
                }
            }
            // Keep weekly totals strictly scoped to the current ISO week
            $pdo->prepare(
                'UPDATE dm_challenge_members cm
                 SET total_points = COALESCE((
                     SELECT SUM(cc.points_awarded)
                     FROM dm_challenge_checkins cc
                     WHERE cc.challenge_id = cm.challenge_id AND cc.user_id = cm.user_id
                       AND cc.is_completed = 1 AND cc.epoch_day >= ?
                 ), 0)
                 WHERE cm.challenge_id = ?'
            )->execute([$weekStart, $cid]);
        }

        if ($c['status'] === 'ACTIVE' && $c['duration_type'] === 'FIXED' && $c['end_epoch_day'] !== null) {
            $todayEpoch = self::todayEpochDayInTz($tz);
            if ($todayEpoch > (int)$c['end_epoch_day']) {
                $pdo->prepare('UPDATE dm_challenges SET status = "COMPLETED" WHERE id = ?')->execute([$cid]);
                $c['status'] = 'COMPLETED';

                // Snapshot final podium awards
                $topStmt = $pdo->prepare(
                    'SELECT user_id, total_points FROM dm_challenge_members
                     WHERE challenge_id = ? AND status = "ACCEPTED" AND total_points > 0
                     ORDER BY total_points DESC, joined_at ASC LIMIT 3'
                );
                $topStmt->execute([$cid]);
                $insAw = $pdo->prepare(
                    'INSERT IGNORE INTO dm_challenge_awards (challenge_id, user_id, period_key, challenge_title, rank_position, points)
                     VALUES (?, ?, "FINAL", ?, ?, ?)'
                );
                $pos = 1;
                foreach ($topStmt->fetchAll() as $wr) {
                    $insAw->execute([$cid, (int)$wr['user_id'], mb_substr((string)($c['title'] ?? 'Challenge'), 0, 160), $pos++, (int)$wr['total_points']]);
                }
            }
        }
        return $c;
    }

    public static function currentWeekStartEpochInTz(string $tzName): int
    {
        try {
            $tz = new DateTimeZone($tzName);
        } catch (Throwable $e) {
            $tz = new DateTimeZone('UTC');
        }
        $now = new DateTimeImmutable('now', $tz);
        $dow = (int)$now->format('N'); // 1=Mon..7=Sun
        $monday = $now->modify('-' . ($dow - 1) . ' days');
        $dateOnly = new DateTimeImmutable($monday->format('Y-m-d') . ' 00:00:00', new DateTimeZone('UTC'));
        return (int)floor($dateOnly->getTimestamp() / 86400);
    }

    private static function isoWeekKeyForEpoch(int $epochDay): string
    {
        $dt = new DateTimeImmutable('@' . ($epochDay * 86400), new DateTimeZone('UTC'));
        return $dt->format('o-\WW');
    }

    public static function todayEpochDayInTz(string $tzName): int
    {
        try {
            $tz = new DateTimeZone($tzName);
        } catch (Throwable $e) {
            $tz = new DateTimeZone('UTC');
        }
        $now = new DateTimeImmutable('now', $tz);
        $dateOnly = new DateTimeImmutable($now->format('Y-m-d') . ' 00:00:00', new DateTimeZone('UTC'));
        return (int)floor($dateOnly->getTimestamp() / 86400);
    }

    private static function generateUniqueInviteCode(PDO $pdo): string
    {
        $alphabet = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
        $chk = $pdo->prepare('SELECT 1 FROM dm_challenges WHERE invite_code = ? LIMIT 1');
        for ($attempt = 0; $attempt < 12; $attempt++) {
            $code = '';
            for ($i = 0; $i < 8; $i++) {
                $code .= $alphabet[random_int(0, strlen($alphabet) - 1)];
            }
            $chk->execute([$code]);
            if (!$chk->fetch()) {
                return $code;
            }
        }
        return strtoupper(bin2hex(random_bytes(4)));
    }

    private static function ensureChallengeInviteCode(PDO $pdo, array $c): string
    {
        $existing = trim((string)($c['invite_code'] ?? ''));
        if ($existing !== '') {
            return $existing;
        }
        $code = self::generateUniqueInviteCode($pdo);
        $pdo->prepare('UPDATE dm_challenges SET invite_code = ? WHERE id = ? AND (invite_code IS NULL OR invite_code = "")')
            ->execute([$code, (int)$c['id']]);
        return $code;
    }

    private static function assertNotSuspendedFromChallenge(PDO $pdo, int $challengeId, int $userId): void
    {
        $stmt = $pdo->prepare(
            'SELECT suspended_until, suspension_reason FROM dm_challenge_members WHERE challenge_id = ? AND user_id = ? LIMIT 1'
        );
        $stmt->execute([$challengeId, $userId]);
        $row = $stmt->fetch();
        if ($row && ChallengeRules::isSuspendedNow($row['suspended_until'] ?? null)) {
            $until = (new DateTimeImmutable((string)$row['suspended_until'], new DateTimeZone('UTC')))->format('Y-m-d H:i');
            $reason = trim((string)($row['suspension_reason'] ?? ''));
            $msg = "You're suspended from this challenge until {$until} UTC.";
            if ($reason !== '') {
                $msg .= " Reason: {$reason}";
            }
            Http::error('CHECKIN_SUSPENDED', $msg, 403);
        }
    }

    private static function assertChallengeMember(PDO $pdo, int $challengeId, int $userId, bool $requireAccepted): void
    {
        $stmt = $pdo->prepare('SELECT status FROM dm_challenge_members WHERE challenge_id = ? AND user_id = ? LIMIT 1');
        $stmt->execute([$challengeId, $userId]);
        $row = $stmt->fetch();
        if (!$row || $row['status'] === 'DECLINED') {
            Http::error('FORBIDDEN', 'You are not a member of this challenge.', 403);
        }
        if ($requireAccepted && $row['status'] !== 'ACCEPTED') {
            Http::error('INVITE_NOT_ACCEPTED', 'Accept the challenge invite before checking in.', 403);
        }
    }
}
