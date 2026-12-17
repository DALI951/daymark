<?php
declare(strict_types=1);

final class TelemetryController
{
    public static function ping(): void
    {
        $user = AuthMiddleware::requireUser();
        $body = Http::jsonBody();

        $appVersion = substr(trim((string)($body['appVersion'] ?? '')), 0, 32);
        $osVersion = substr(trim((string)($body['osVersion'] ?? '')), 0, 32);
        $deviceBrand = substr(trim((string)($body['deviceBrand'] ?? '')), 0, 64);
        $deviceModel = substr(trim((string)($body['deviceModel'] ?? '')), 0, 96);
        $layoutMode = strtoupper(substr(trim((string)($body['layoutMode'] ?? 'GRID')), 0, 24));
        if (!in_array($layoutMode, ['GRID', 'LIST', 'AGENDA'], true)) {
            $layoutMode = 'GRID';
        }

        $pdo = Db::pdo();
        $stmt = $pdo->prepare(
            'INSERT INTO dm_telemetry_daily (
                user_id, day_date, app_version, os_version, device_brand, device_model,
                layout_mode, habit_count, build_count, quit_count,
                tick_count, count_type_count, timer_count, checklist_count,
                everyday_count, weekly_count, monthly_count, xdays_count,
                reminders_enabled_count, app_lock_enabled, widgets_count,
                freezes_used_total, focus_sessions_total, notif_permission_granted
            ) VALUES (
                ?, UTC_DATE(), ?, ?, ?, ?,
                ?, ?, ?, ?,
                ?, ?, ?, ?,
                ?, ?, ?, ?,
                ?, ?, ?,
                ?, ?, ?
            ) ON DUPLICATE KEY UPDATE
                app_version = VALUES(app_version),
                os_version = VALUES(os_version),
                device_brand = VALUES(device_brand),
                device_model = VALUES(device_model),
                layout_mode = VALUES(layout_mode),
                habit_count = VALUES(habit_count),
                build_count = VALUES(build_count),
                quit_count = VALUES(quit_count),
                tick_count = VALUES(tick_count),
                count_type_count = VALUES(count_type_count),
                timer_count = VALUES(timer_count),
                checklist_count = VALUES(checklist_count),
                everyday_count = VALUES(everyday_count),
                weekly_count = VALUES(weekly_count),
                monthly_count = VALUES(monthly_count),
                xdays_count = VALUES(xdays_count),
                reminders_enabled_count = VALUES(reminders_enabled_count),
                app_lock_enabled = VALUES(app_lock_enabled),
                widgets_count = VALUES(widgets_count),
                freezes_used_total = VALUES(freezes_used_total),
                focus_sessions_total = VALUES(focus_sessions_total),
                notif_permission_granted = VALUES(notif_permission_granted)'
        );
        $stmt->execute([
            (int)$user['id'],
            $appVersion,
            $osVersion,
            $deviceBrand,
            $deviceModel,
            $layoutMode,
            max(0, (int)($body['habitCount'] ?? 0)),
            max(0, (int)($body['buildCount'] ?? 0)),
            max(0, (int)($body['quitCount'] ?? 0)),
            max(0, (int)($body['tickCount'] ?? 0)),
            max(0, (int)($body['countTypeCount'] ?? 0)),
            max(0, (int)($body['timerCount'] ?? 0)),
            max(0, (int)($body['checklistCount'] ?? 0)),
            max(0, (int)($body['everydayCount'] ?? 0)),
            max(0, (int)($body['weeklyCount'] ?? 0)),
            max(0, (int)($body['monthlyCount'] ?? 0)),
            max(0, (int)($body['xdaysCount'] ?? 0)),
            max(0, (int)($body['remindersEnabledCount'] ?? 0)),
            !empty($body['appLockEnabled']) ? 1 : 0,
            max(0, (int)($body['widgetsCount'] ?? 0)),
            max(0, (int)($body['freezesUsedTotal'] ?? 0)),
            max(0, (int)($body['focusSessionsTotal'] ?? 0)),
            !empty($body['notifPermissionGranted']) ? 1 : 0,
        ]);

        Http::respond(['ok' => true]);
    }

    public static function crash(): void
    {
        $user = AuthMiddleware::requireUser();
        $body = Http::jsonBody();

        $appVersion = substr(trim((string)($body['appVersion'] ?? '')), 0, 32);
        $osVersion = substr(trim((string)($body['osVersion'] ?? '')), 0, 32);
        $deviceModel = substr(trim((string)($body['deviceModel'] ?? '')), 0, 96);
        $exType = substr(trim((string)($body['exceptionType'] ?? 'Exception')), 0, 160);
        $msg = substr(trim((string)($body['message'] ?? '')), 0, 500);
        $trace = substr(trim((string)($body['stackTrace'] ?? '')), 0, 8000);

        $pdo = Db::pdo();
        $stmt = $pdo->prepare(
            'INSERT INTO dm_crash_reports (user_id, app_version, os_version, device_model, exception_type, message, stack_trace)
             VALUES (?, ?, ?, ?, ?, ?, ?)'
        );
        $stmt->execute([
            (int)$user['id'],
            $appVersion,
            $osVersion,
            $deviceModel,
            $exType,
            $msg,
            $trace,
        ]);

        Http::respond(['ok' => true]);
    }

    public static function adminAnalytics(): void
    {
        AuthMiddleware::requireAdmin();
        $pdo = Db::pdo();

        $dau = (int)$pdo->query("SELECT COUNT(DISTINCT user_id) FROM dm_telemetry_daily WHERE day_date = UTC_DATE()")->fetchColumn();
        $wau = (int)$pdo->query("SELECT COUNT(DISTINCT user_id) FROM dm_telemetry_daily WHERE day_date >= DATE_SUB(UTC_DATE(), INTERVAL 7 DAY)")->fetchColumn();
        $mau = (int)$pdo->query("SELECT COUNT(DISTINCT user_id) FROM dm_telemetry_daily WHERE day_date >= DATE_SUB(UTC_DATE(), INTERVAL 30 DAY)")->fetchColumn();
        $crashes7d = (int)$pdo->query("SELECT COUNT(*) FROM dm_crash_reports WHERE created_at >= DATE_SUB(UTC_TIMESTAMP(), INTERVAL 7 DAY)")->fetchColumn();

        // Latest snapshot per user (last 30d) for accurate feature adoption & version distribution
        $latestSub = "SELECT t.* FROM dm_telemetry_daily t
            INNER JOIN (
                SELECT user_id, MAX(day_date) AS max_day
                FROM dm_telemetry_daily
                WHERE day_date >= DATE_SUB(UTC_DATE(), INTERVAL 30 DAY)
                GROUP BY user_id
            ) m ON m.user_id = t.user_id AND m.max_day = t.day_date";

        $versions = [];
        foreach ($pdo->query("SELECT app_version, COUNT(*) AS cnt FROM ($latestSub) x GROUP BY app_version ORDER BY cnt DESC")->fetchAll() as $r) {
            $versions[] = ['version' => (string)($r['app_version'] ?: 'Unknown'), 'count' => (int)$r['cnt']];
        }

        $layouts = [];
        foreach ($pdo->query("SELECT layout_mode, COUNT(*) AS cnt FROM ($latestSub) x GROUP BY layout_mode ORDER BY cnt DESC")->fetchAll() as $r) {
            $layouts[] = ['layout' => (string)$r['layout_mode'], 'count' => (int)$r['cnt']];
        }

        $brands = [];
        foreach ($pdo->query("SELECT device_brand, COUNT(*) AS cnt FROM ($latestSub) x GROUP BY device_brand ORDER BY cnt DESC LIMIT 8")->fetchAll() as $r) {
            $brands[] = ['brand' => (string)($r['device_brand'] ?: 'Other'), 'count' => (int)$r['cnt']];
        }

        $agg = $pdo->query(
            "SELECT
                COUNT(*) AS users_tracked,
                COALESCE(AVG(habit_count), 0) AS avg_habits,
                COALESCE(SUM(build_count), 0) AS build_sum,
                COALESCE(SUM(quit_count), 0) AS quit_sum,
                COALESCE(SUM(tick_count), 0) AS tick_sum,
                COALESCE(SUM(count_type_count), 0) AS count_sum,
                COALESCE(SUM(timer_count), 0) AS timer_sum,
                COALESCE(SUM(checklist_count), 0) AS checklist_sum,
                COALESCE(SUM(everyday_count), 0) AS everyday_sum,
                COALESCE(SUM(weekly_count), 0) AS weekly_sum,
                COALESCE(SUM(monthly_count), 0) AS monthly_sum,
                COALESCE(SUM(xdays_count), 0) AS xdays_sum,
                COALESCE(SUM(CASE WHEN reminders_enabled_count > 0 THEN 1 ELSE 0 END), 0) AS users_with_reminders,
                COALESCE(SUM(app_lock_enabled), 0) AS users_with_lock,
                COALESCE(SUM(CASE WHEN widgets_count > 0 THEN 1 ELSE 0 END), 0) AS users_with_widgets,
                COALESCE(SUM(notif_permission_granted), 0) AS users_with_notif_perm,
                COALESCE(SUM(freezes_used_total), 0) AS freezes_sum,
                COALESCE(SUM(focus_sessions_total), 0) AS focus_sum
             FROM ($latestSub) x"
        )->fetch() ?: [];

        $crashes = [];
        $crashStmt = $pdo->query(
            "SELECT c.id, c.app_version, c.os_version, c.device_model, c.exception_type, c.message, c.stack_trace, c.created_at,
                    u.email, u.username
             FROM dm_crash_reports c
             LEFT JOIN dm_users u ON u.id = c.user_id
             ORDER BY c.id DESC
             LIMIT 25"
        );
        foreach ($crashStmt->fetchAll() as $c) {
            $crashes[] = [
                'id' => (int)$c['id'],
                'appVersion' => (string)$c['app_version'],
                'osVersion' => (string)$c['os_version'],
                'deviceModel' => (string)$c['device_model'],
                'exceptionType' => (string)$c['exception_type'],
                'message' => (string)$c['message'],
                'stackTrace' => (string)$c['stack_trace'],
                'userEmail' => (string)($c['email'] ?? ''),
                'username' => (string)($c['username'] ?? ''),
                'createdAt' => (string)$c['created_at'],
            ];
        }

        Http::respond([
            'dau' => $dau,
            'wau' => $wau,
            'mau' => $mau,
            'crashes7d' => $crashes7d,
            'usersTracked' => (int)($agg['users_tracked'] ?? 0),
            'avgHabitsPerUser' => round((float)($agg['avg_habits'] ?? 0), 1),
            'versions' => $versions,
            'layouts' => $layouts,
            'brands' => $brands,
            'habitTypes' => [
                'build' => (int)($agg['build_sum'] ?? 0),
                'quit' => (int)($agg['quit_sum'] ?? 0),
            ],
            'trackingModes' => [
                'tick' => (int)($agg['tick_sum'] ?? 0),
                'count' => (int)($agg['count_sum'] ?? 0),
                'timer' => (int)($agg['timer_sum'] ?? 0),
                'checklist' => (int)($agg['checklist_sum'] ?? 0),
            ],
            'schedules' => [
                'everyday' => (int)($agg['everyday_sum'] ?? 0),
                'weekly' => (int)($agg['weekly_sum'] ?? 0),
                'monthly' => (int)($agg['monthly_sum'] ?? 0),
                'xdays' => (int)($agg['xdays_sum'] ?? 0),
            ],
            'powerFeatures' => [
                'usersWithReminders' => (int)($agg['users_with_reminders'] ?? 0),
                'usersWithAppLock' => (int)($agg['users_with_lock'] ?? 0),
                'usersWithWidgets' => (int)($agg['users_with_widgets'] ?? 0),
                'usersWithNotifPerm' => (int)($agg['users_with_notif_perm'] ?? 0),
                'freezesUsedTotal' => (int)($agg['freezes_sum'] ?? 0),
                'focusSessionsTotal' => (int)($agg['focus_sum'] ?? 0),
            ],
            'recentCrashes' => $crashes,
        ]);
    }
}
