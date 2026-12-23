<?php
declare(strict_types=1);

/**
 * Idempotent schema ensure for DayMark v1.6.0 columns/tables so newly deployed PHP
 * works immediately even before a manual mysql migration run.
 */
final class SchemaUpgrader
{
    private static bool $checked = false;

    public static function ensure(PDO $pdo): void
    {
        if (self::$checked) {
            return;
        }
        self::$checked = true;

        try {
            $hasScoring = (bool)$pdo->query(
                "SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
                 WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'dm_challenges' AND COLUMN_NAME = 'scoring_mode'
                 LIMIT 1"
            )->fetchColumn();

            if (!$hasScoring) {
                self::safeExec($pdo, "ALTER TABLE dm_challenges ADD COLUMN scoring_mode VARCHAR(24) NOT NULL DEFAULT 'SPEED'");
                self::safeExec($pdo, "ALTER TABLE dm_challenges ADD COLUMN max_allowed_value INT NULL");
                self::safeExec($pdo, "ALTER TABLE dm_challenges ADD COLUMN verification_source VARCHAR(32) NOT NULL DEFAULT 'MANUAL'");
                self::safeExec($pdo, "ALTER TABLE dm_challenges ADD COLUMN tracked_packages_json TEXT NULL");
                self::safeExec($pdo, "ALTER TABLE dm_challenges ADD COLUMN special_month VARCHAR(16) NULL");
                self::safeExec($pdo, "ALTER TABLE dm_challenges ADD COLUMN special_key VARCHAR(48) NULL");
                self::safeExec($pdo, "ALTER TABLE dm_challenges ADD COLUMN ai_prompt VARCHAR(300) NOT NULL DEFAULT ''");
                self::safeExec($pdo, "ALTER TABLE dm_challenges ADD COLUMN reset_cadence VARCHAR(16) NOT NULL DEFAULT 'NONE'");
            }

            $hasMetric = (bool)$pdo->query(
                "SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
                 WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'dm_challenge_checkins' AND COLUMN_NAME = 'metric_value'
                 LIMIT 1"
            )->fetchColumn();

            if (!$hasMetric) {
                self::safeExec($pdo, "ALTER TABLE dm_challenge_checkins ADD COLUMN metric_value INT NOT NULL DEFAULT 0");
                self::safeExec($pdo, "ALTER TABLE dm_challenge_checkins ADD COLUMN verified_source VARCHAR(32) NOT NULL DEFAULT 'MANUAL'");
                self::safeExec($pdo, "ALTER TABLE dm_challenge_checkins ADD COLUMN usage_breakdown_json TEXT NULL");
            }

            $hasRef = (bool)$pdo->query(
                "SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
                 WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'dm_users' AND COLUMN_NAME = 'referral_points'
                 LIMIT 1"
            )->fetchColumn();

            if (!$hasRef) {
                self::safeExec($pdo, "ALTER TABLE dm_users ADD COLUMN referral_points INT NOT NULL DEFAULT 0");
                self::safeExec($pdo, "ALTER TABLE dm_users ADD COLUMN referred_by_user_id BIGINT UNSIGNED NULL");
            }

            self::safeExec(
                $pdo,
                "CREATE TABLE IF NOT EXISTS dm_challenge_awards (
                    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
                    challenge_id BIGINT UNSIGNED NOT NULL,
                    user_id BIGINT UNSIGNED NOT NULL,
                    period_key VARCHAR(24) NOT NULL,
                    challenge_title VARCHAR(160) NOT NULL,
                    rank_position TINYINT NOT NULL DEFAULT 1,
                    points INT NOT NULL DEFAULT 0,
                    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    UNIQUE KEY uq_challenge_award (challenge_id, user_id, period_key),
                    KEY idx_awards_user (user_id, created_at),
                    CONSTRAINT fk_dm_award_challenge FOREIGN KEY (challenge_id) REFERENCES dm_challenges(id) ON DELETE CASCADE,
                    CONSTRAINT fk_dm_award_user FOREIGN KEY (user_id) REFERENCES dm_users(id) ON DELETE CASCADE
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci"
            );

            self::safeExec(
                $pdo,
                "CREATE TABLE IF NOT EXISTS dm_categories (
                    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
                    user_id BIGINT UNSIGNED NOT NULL,
                    client_uuid VARCHAR(64) NOT NULL,
                    name VARCHAR(80) NOT NULL,
                    color_hex BIGINT NOT NULL DEFAULT 4294956544,
                    icon_key VARCHAR(64) NOT NULL DEFAULT 'category',
                    sort_order INT NOT NULL DEFAULT 0,
                    updated_at_millis BIGINT NOT NULL DEFAULT 0,
                    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    UNIQUE KEY uq_category_user_uuid (user_id, client_uuid),
                    KEY idx_categories_user (user_id, sort_order),
                    CONSTRAINT fk_dm_category_user FOREIGN KEY (user_id) REFERENCES dm_users(id) ON DELETE CASCADE
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci"
            );

            $hasHabitCat = (bool)$pdo->query(
                "SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
                 WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'dm_habits' AND COLUMN_NAME = 'category_client_uuid'
                 LIMIT 1"
            )->fetchColumn();

            if (!$hasHabitCat) {
                self::safeExec($pdo, "ALTER TABLE dm_habits ADD COLUMN category_client_uuid VARCHAR(64) NULL AFTER client_uuid");
            }
        } catch (Throwable $e) {
            error_log('[DayMark SchemaUpgrader] ' . $e->getMessage());
        }
    }

    private static function safeExec(PDO $pdo, string $sql): void
    {
        try {
            $pdo->exec($sql);
        } catch (Throwable $e) {
            // Column or table may already exist concurrently; ignore safely.
        }
    }
}
