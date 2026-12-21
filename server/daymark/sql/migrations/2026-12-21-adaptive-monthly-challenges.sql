-- DayMark v1.6.0 Migration: Adaptive AI Challenges, Most/Least Scoring, Monthly Special Social Detox, Weekly Awards & Referral Points
-- Safe to run once on existing MySQL databases (fresh installs using schema.sql already include these).

ALTER TABLE dm_challenges
    ADD COLUMN scoring_mode VARCHAR(24) NOT NULL DEFAULT 'SPEED' AFTER duration_type,
    ADD COLUMN max_allowed_value INT NULL AFTER target_count,
    ADD COLUMN verification_source VARCHAR(32) NOT NULL DEFAULT 'MANUAL' AFTER scoring_mode,
    ADD COLUMN tracked_packages_json TEXT NULL AFTER verification_source,
    ADD COLUMN special_month VARCHAR(16) NULL AFTER tracked_packages_json,
    ADD COLUMN special_key VARCHAR(48) NULL AFTER special_month,
    ADD COLUMN ai_prompt VARCHAR(300) NOT NULL DEFAULT '' AFTER special_key,
    ADD COLUMN reset_cadence VARCHAR(16) NOT NULL DEFAULT 'NONE' AFTER duration_type;

ALTER TABLE dm_challenge_checkins
    ADD COLUMN metric_value INT NOT NULL DEFAULT 0 AFTER timer_seconds_spent,
    ADD COLUMN verified_source VARCHAR(32) NOT NULL DEFAULT 'MANUAL' AFTER metric_value,
    ADD COLUMN usage_breakdown_json TEXT NULL AFTER verified_source;

ALTER TABLE dm_users
    ADD COLUMN referral_points INT NOT NULL DEFAULT 0 AFTER notification_style,
    ADD COLUMN referred_by_user_id BIGINT UNSIGNED NULL AFTER referral_points;

CREATE TABLE IF NOT EXISTS dm_challenge_awards (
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
