<?php
declare(strict_types=1);

final class SyncController
{
    public static function push(): void
    {
        $user = AuthMiddleware::requireUser();
        $userId = (int)$user['id'];
        $in = Http::jsonInput();

        $categories = is_array($in['categories'] ?? null) ? $in['categories'] : [];
        $deletedCategoryUuids = is_array($in['deletedCategoryUuids'] ?? null) ? $in['deletedCategoryUuids'] : [];
        $habits = is_array($in['habits'] ?? null) ? $in['habits'] : [];
        $logs = is_array($in['logs'] ?? null) ? $in['logs'] : [];
        $deletedUuids = is_array($in['deletedHabitUuids'] ?? null) ? $in['deletedHabitUuids'] : [];

        $pdo = Db::pdo();
        SchemaUpgrader::ensure($pdo);
        $pdo->beginTransaction();

        $uuidToServerId = [];
        $catUuidToServerId = [];
        $syncedLogCount = 0;

        try {
            if (!empty($deletedCategoryUuids)) {
                $clearCatStmt = $pdo->prepare(
                    'UPDATE dm_habits SET category_client_uuid = NULL WHERE user_id = ? AND category_client_uuid = ?'
                );
                $delCatStmt = $pdo->prepare(
                    'DELETE FROM dm_categories WHERE user_id = ? AND client_uuid = ?'
                );
                foreach ($deletedCategoryUuids as $dcu) {
                    $cleanUuid = substr(trim((string)$dcu), 0, 64);
                    if ($cleanUuid !== '') {
                        $clearCatStmt->execute([$userId, $cleanUuid]);
                        $delCatStmt->execute([$userId, $cleanUuid]);
                    }
                }
            }

            if (!empty($categories)) {
                $upsertCat = $pdo->prepare(
                    'INSERT INTO dm_categories (
                        user_id, client_uuid, name, color_hex, icon_key, sort_order, updated_at_millis
                     ) VALUES (?, ?, ?, ?, ?, ?, ?)
                     ON DUPLICATE KEY UPDATE
                        name = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(name), name),
                        color_hex = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(color_hex), color_hex),
                        icon_key = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(icon_key), icon_key),
                        sort_order = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(sort_order), sort_order),
                        updated_at_millis = GREATEST(updated_at_millis, VALUES(updated_at_millis))'
                );
                $findCat = $pdo->prepare('SELECT id FROM dm_categories WHERE user_id = ? AND client_uuid = ? LIMIT 1');

                foreach ($categories as $cat) {
                    if (!is_array($cat)) {
                        continue;
                    }
                    $catUuid = substr(trim((string)($cat['clientUuid'] ?? '')), 0, 64);
                    $catName = mb_substr(trim((string)($cat['name'] ?? '')), 0, 80);
                    if ($catUuid === '' || $catName === '') {
                        continue;
                    }
                    $upsertCat->execute([
                        $userId,
                        $catUuid,
                        $catName,
                        (int)($cat['colorHex'] ?? 4294956544),
                        substr((string)($cat['iconKey'] ?? 'category'), 0, 64),
                        (int)($cat['sortOrder'] ?? 0),
                        (int)($cat['updatedAtMillis'] ?? round(microtime(true) * 1000)),
                    ]);
                    $findCat->execute([$userId, $catUuid]);
                    $cRow = $findCat->fetch();
                    if ($cRow) {
                        $catUuidToServerId[$catUuid] = (int)$cRow['id'];
                    }
                }
            }

            if (!empty($deletedUuids)) {
                $delStmt = $pdo->prepare('DELETE FROM dm_habits WHERE user_id = ? AND client_uuid = ?');
                foreach ($deletedUuids as $du) {
                    $cleanUuid = trim((string)$du);
                    if ($cleanUuid !== '') {
                        $delStmt->execute([$userId, substr($cleanUuid, 0, 64)]);
                    }
                }
            }

            $upsertHabitWithCat = $pdo->prepare(
                'INSERT INTO dm_habits (
                    user_id, client_uuid, category_client_uuid, title, description, color_hex, icon_key,
                    habit_type, frequency_type, frequency_days_csv, target_days_per_period,
                    period_unit, tracking_type, target_count, count_unit, checklist_items_json,
                    timer_target_minutes, time_of_day, is_archived, created_epoch_day, updated_at_millis
                 ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                 ON DUPLICATE KEY UPDATE
                    category_client_uuid = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(category_client_uuid), category_client_uuid),
                    title = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(title), title),
                    description = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(description), description),
                    color_hex = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(color_hex), color_hex),
                    icon_key = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(icon_key), icon_key),
                    habit_type = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(habit_type), habit_type),
                    frequency_type = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(frequency_type), frequency_type),
                    frequency_days_csv = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(frequency_days_csv), frequency_days_csv),
                    target_days_per_period = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(target_days_per_period), target_days_per_period),
                    period_unit = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(period_unit), period_unit),
                    tracking_type = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(tracking_type), tracking_type),
                    target_count = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(target_count), target_count),
                    count_unit = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(count_unit), count_unit),
                    checklist_items_json = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(checklist_items_json), checklist_items_json),
                    timer_target_minutes = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(timer_target_minutes), timer_target_minutes),
                    time_of_day = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(time_of_day), time_of_day),
                    is_archived = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(is_archived), is_archived),
                    updated_at_millis = GREATEST(updated_at_millis, VALUES(updated_at_millis))'
            );

            $upsertHabitNoCat = $pdo->prepare(
                'INSERT INTO dm_habits (
                    user_id, client_uuid, title, description, color_hex, icon_key,
                    habit_type, frequency_type, frequency_days_csv, target_days_per_period,
                    period_unit, tracking_type, target_count, count_unit, checklist_items_json,
                    timer_target_minutes, time_of_day, is_archived, created_epoch_day, updated_at_millis
                 ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                 ON DUPLICATE KEY UPDATE
                    title = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(title), title),
                    description = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(description), description),
                    color_hex = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(color_hex), color_hex),
                    icon_key = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(icon_key), icon_key),
                    habit_type = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(habit_type), habit_type),
                    frequency_type = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(frequency_type), frequency_type),
                    frequency_days_csv = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(frequency_days_csv), frequency_days_csv),
                    target_days_per_period = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(target_days_per_period), target_days_per_period),
                    period_unit = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(period_unit), period_unit),
                    tracking_type = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(tracking_type), tracking_type),
                    target_count = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(target_count), target_count),
                    count_unit = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(count_unit), count_unit),
                    checklist_items_json = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(checklist_items_json), checklist_items_json),
                    timer_target_minutes = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(timer_target_minutes), timer_target_minutes),
                    time_of_day = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(time_of_day), time_of_day),
                    is_archived = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(is_archived), is_archived),
                    updated_at_millis = GREATEST(updated_at_millis, VALUES(updated_at_millis))'
            );

            $findHabit = $pdo->prepare('SELECT id FROM dm_habits WHERE user_id = ? AND client_uuid = ? LIMIT 1');

            foreach ($habits as $h) {
                if (!is_array($h)) {
                    continue;
                }
                $uuid = trim((string)($h['clientUuid'] ?? ''));
                $title = trim((string)($h['title'] ?? ''));
                if ($uuid === '' || $title === '') {
                    continue;
                }
                $hasCatKey = array_key_exists('categoryClientUuid', $h);
                $catUuidVal = null;
                if ($hasCatKey) {
                    $rawCat = trim((string)($h['categoryClientUuid'] ?? ''));
                    $catUuidVal = $rawCat !== '' ? substr($rawCat, 0, 64) : null;
                }

                $common = [
                    mb_substr($title, 0, 160),
                    mb_substr((string)($h['description'] ?? ''), 0, 500),
                    (int)($h['colorHex'] ?? 4294956544),
                    substr((string)($h['iconKey'] ?? 'sun'), 0, 64),
                    substr((string)($h['type'] ?? 'BUILD'), 0, 24),
                    substr((string)($h['frequencyType'] ?? 'EVERYDAY'), 0, 32),
                    substr((string)($h['frequencyDaysCsv'] ?? ''), 0, 64),
                    max(1, (int)($h['targetDaysPerPeriod'] ?? 3)),
                    substr((string)($h['periodUnit'] ?? 'WEEK'), 0, 24),
                    substr((string)($h['trackingType'] ?? 'TICK'), 0, 24),
                    max(1, (int)($h['targetCount'] ?? 1)),
                    mb_substr((string)($h['countUnit'] ?? ''), 0, 40),
                    is_string($h['checklistItemsJson'] ?? null) ? $h['checklistItemsJson'] : '[]',
                    max(1, (int)($h['timerTargetMinutes'] ?? 15)),
                    substr((string)($h['timeOfDay'] ?? 'ANYTIME'), 0, 24),
                    !empty($h['isArchived']) ? 1 : 0,
                    (int)($h['createdDateEpochDay'] ?? 0),
                    (int)($h['updatedAtMillis'] ?? round(microtime(true) * 1000)),
                ];

                if ($hasCatKey) {
                    $upsertHabitWithCat->execute(array_merge([$userId, substr($uuid, 0, 64), $catUuidVal], $common));
                } else {
                    $upsertHabitNoCat->execute(array_merge([$userId, substr($uuid, 0, 64)], $common));
                }

                $findHabit->execute([$userId, substr($uuid, 0, 64)]);
                $row = $findHabit->fetch();
                if ($row) {
                    $uuidToServerId[$uuid] = (int)$row['id'];
                }
            }

            // Load any remaining user habits so logs can resolve by clientUuid
            $allHabitsStmt = $pdo->prepare('SELECT id, client_uuid FROM dm_habits WHERE user_id = ?');
            $allHabitsStmt->execute([$userId]);
            foreach ($allHabitsStmt->fetchAll() as $hr) {
                $uuidToServerId[(string)$hr['client_uuid']] = (int)$hr['id'];
            }

            // NOTE: Intentionally ignore any 'note' key — personal notes stay strictly local-only.
            $upsertLog = $pdo->prepare(
                'INSERT INTO dm_habit_logs (
                    habit_id, user_id, epoch_day, completed_count, is_completed,
                    completed_checklist_json, is_frozen, timer_seconds_spent, updated_at_millis
                 ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                 ON DUPLICATE KEY UPDATE
                    completed_count = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(completed_count), completed_count),
                    is_completed = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(is_completed), is_completed),
                    completed_checklist_json = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(completed_checklist_json), completed_checklist_json),
                    is_frozen = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(is_frozen), is_frozen),
                    timer_seconds_spent = IF(VALUES(updated_at_millis) >= updated_at_millis, VALUES(timer_seconds_spent), timer_seconds_spent),
                    updated_at_millis = GREATEST(updated_at_millis, VALUES(updated_at_millis))'
            );

            foreach ($logs as $l) {
                if (!is_array($l)) {
                    continue;
                }
                $habitUuid = trim((string)($l['habitClientUuid'] ?? ''));
                if ($habitUuid === '' || !isset($uuidToServerId[$habitUuid])) {
                    continue;
                }
                $habitId = $uuidToServerId[$habitUuid];
                $epochDay = (int)($l['epochDay'] ?? 0);
                if ($epochDay <= 0) {
                    continue;
                }
                $upsertLog->execute([
                    $habitId,
                    $userId,
                    $epochDay,
                    max(0, (int)($l['completedCount'] ?? 0)),
                    !empty($l['isCompleted']) ? 1 : 0,
                    is_string($l['completedChecklistJson'] ?? null) ? $l['completedChecklistJson'] : '[]',
                    !empty($l['isFrozen']) ? 1 : 0,
                    max(0, (int)($l['timerSecondsSpent'] ?? 0)),
                    (int)($l['updatedAtMillis'] ?? round(microtime(true) * 1000)),
                ]);
                $syncedLogCount++;
            }

            $pdo->commit();
        } catch (Throwable $e) {
            if ($pdo->inTransaction()) {
                $pdo->rollBack();
            }
            throw $e;
        }

        Http::respond([
            'serverTimeMillis' => (int)round(microtime(true) * 1000),
            'syncedHabitIds' => $uuidToServerId,
            'syncedCategoryIds' => $catUuidToServerId,
            'syncedLogCount' => $syncedLogCount,
        ]);
    }

    public static function pull(): void
    {
        $user = AuthMiddleware::requireUser();
        $userId = (int)$user['id'];
        $since = isset($_GET['since']) && is_numeric($_GET['since']) ? (int)$_GET['since'] : 0;

        $pdo = Db::pdo();
        SchemaUpgrader::ensure($pdo);

        $cStmt = $pdo->prepare(
            'SELECT id, client_uuid, name, color_hex, icon_key, sort_order, updated_at_millis
             FROM dm_categories
             WHERE user_id = ? AND updated_at_millis >= ?
             ORDER BY sort_order ASC, id ASC'
        );
        $cStmt->execute([$userId, $since]);
        $categories = [];
        foreach ($cStmt->fetchAll() as $r) {
            $categories[] = [
                'serverId' => (int)$r['id'],
                'clientUuid' => (string)$r['client_uuid'],
                'name' => (string)$r['name'],
                'colorHex' => (int)$r['color_hex'],
                'iconKey' => (string)$r['icon_key'],
                'sortOrder' => (int)$r['sort_order'],
                'updatedAtMillis' => (int)$r['updated_at_millis'],
            ];
        }

        $hStmt = $pdo->prepare(
            'SELECT id, client_uuid, category_client_uuid, title, description, color_hex, icon_key, habit_type,
                    frequency_type, frequency_days_csv, target_days_per_period, period_unit,
                    tracking_type, target_count, count_unit, checklist_items_json,
                    timer_target_minutes, time_of_day, is_archived, created_epoch_day, updated_at_millis
             FROM dm_habits
             WHERE user_id = ? AND updated_at_millis >= ?
             ORDER BY id ASC'
        );
        $hStmt->execute([$userId, $since]);
        $habits = [];
        foreach ($hStmt->fetchAll() as $r) {
            $rawCatUuid = $r['category_client_uuid'] !== null ? trim((string)$r['category_client_uuid']) : '';
            $habits[] = [
                'serverId' => (int)$r['id'],
                'clientUuid' => (string)$r['client_uuid'],
                'categoryClientUuid' => $rawCatUuid !== '' ? $rawCatUuid : null,
                'title' => (string)$r['title'],
                'description' => (string)$r['description'],
                'colorHex' => (int)$r['color_hex'],
                'iconKey' => (string)$r['icon_key'],
                'type' => (string)$r['habit_type'],
                'frequencyType' => (string)$r['frequency_type'],
                'frequencyDaysCsv' => (string)$r['frequency_days_csv'],
                'targetDaysPerPeriod' => (int)$r['target_days_per_period'],
                'periodUnit' => (string)$r['period_unit'],
                'trackingType' => (string)$r['tracking_type'],
                'targetCount' => (int)$r['target_count'],
                'countUnit' => (string)$r['count_unit'],
                'checklistItemsJson' => (string)$r['checklist_items_json'],
                'timerTargetMinutes' => (int)$r['timer_target_minutes'],
                'timeOfDay' => (string)$r['time_of_day'],
                'isArchived' => (int)$r['is_archived'] === 1,
                'createdDateEpochDay' => (int)$r['created_epoch_day'],
                'updatedAtMillis' => (int)$r['updated_at_millis'],
            ];
        }

        $lStmt = $pdo->prepare(
            'SELECT l.epoch_day, l.completed_count, l.is_completed, l.completed_checklist_json,
                    l.is_frozen, l.timer_seconds_spent, l.updated_at_millis, h.client_uuid
             FROM dm_habit_logs l
             JOIN dm_habits h ON h.id = l.habit_id
             WHERE l.user_id = ? AND l.updated_at_millis >= ?
             ORDER BY l.epoch_day ASC'
        );
        $lStmt->execute([$userId, $since]);
        $logs = [];
        foreach ($lStmt->fetchAll() as $r) {
            $logs[] = [
                'habitClientUuid' => (string)$r['client_uuid'],
                'epochDay' => (int)$r['epoch_day'],
                'completedCount' => (int)$r['completed_count'],
                'isCompleted' => (int)$r['is_completed'] === 1,
                'completedChecklistJson' => (string)$r['completed_checklist_json'],
                'isFrozen' => (int)$r['is_frozen'] === 1,
                'timerSecondsSpent' => (int)$r['timer_seconds_spent'],
                'updatedAtMillis' => (int)$r['updated_at_millis'],
            ];
        }

        Http::respond([
            'serverTimeMillis' => (int)round(microtime(true) * 1000),
            'categories' => $categories,
            'habits' => $habits,
            'logs' => $logs,
        ]);
    }
}
