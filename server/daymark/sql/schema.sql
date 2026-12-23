-- DayMark Social, Challenges & Admin Schema (InnoDB, utf8mb4)
-- NOTE: Daily personal habit notes are intentionally NOT stored on the server.

SET NAMES utf8mb4;
SET time_zone = '+00:00';

CREATE TABLE IF NOT EXISTS dm_users (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(190) NOT NULL,
    password_hash VARCHAR(255) NULL,
    google_sub VARCHAR(190) NULL,
    username VARCHAR(32) NULL,
    display_name VARCHAR(80) NOT NULL DEFAULT '',
    friend_code VARCHAR(16) NOT NULL,
    notification_style ENUM('FEMALE', 'MALE') NOT NULL DEFAULT 'MALE',
    referral_points INT NOT NULL DEFAULT 0,
    referred_by_user_id BIGINT UNSIGNED NULL,
    profile_completed TINYINT(1) NOT NULL DEFAULT 0,
    is_admin TINYINT(1) NOT NULL DEFAULT 0,
    is_suspended TINYINT(1) NOT NULL DEFAULT 0,
    last_active_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uq_users_email (email),
    UNIQUE KEY uq_users_google_sub (google_sub),
    UNIQUE KEY uq_users_username (username),
    UNIQUE KEY uq_users_friend_code (friend_code),
    KEY idx_users_last_active (last_active_at),
    KEY idx_users_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS dm_refresh_tokens (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNSIGNED NOT NULL,
    token_hash CHAR(64) NOT NULL,
    expires_at DATETIME NOT NULL,
    revoked_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_refresh_token_hash (token_hash),
    KEY idx_refresh_user (user_id),
    CONSTRAINT fk_dm_refresh_user FOREIGN KEY (user_id) REFERENCES dm_users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS dm_device_tokens (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNSIGNED NOT NULL,
    fcm_token VARCHAR(512) NOT NULL,
    platform VARCHAR(20) NOT NULL DEFAULT 'android',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uq_device_token (fcm_token(255)),
    KEY idx_device_user (user_id),
    CONSTRAINT fk_dm_device_user FOREIGN KEY (user_id) REFERENCES dm_users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS dm_friendships (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    requester_id BIGINT UNSIGNED NOT NULL,
    addressee_id BIGINT UNSIGNED NOT NULL,
    status ENUM('PENDING', 'ACCEPTED') NOT NULL DEFAULT 'PENDING',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uq_friendship_pair (requester_id, addressee_id),
    KEY idx_friendship_addressee (addressee_id, status),
    KEY idx_friendship_requester (requester_id, status),
    CONSTRAINT fk_dm_friend_req FOREIGN KEY (requester_id) REFERENCES dm_users(id) ON DELETE CASCADE,
    CONSTRAINT fk_dm_friend_addr FOREIGN KEY (addressee_id) REFERENCES dm_users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS dm_categories (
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS dm_habits (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNSIGNED NOT NULL,
    client_uuid VARCHAR(64) NOT NULL,
    category_client_uuid VARCHAR(64) NULL,
    title VARCHAR(160) NOT NULL,
    description VARCHAR(500) NOT NULL DEFAULT '',
    color_hex BIGINT NOT NULL DEFAULT 4294956544,
    icon_key VARCHAR(64) NOT NULL DEFAULT 'sun',
    habit_type VARCHAR(24) NOT NULL DEFAULT 'BUILD',
    frequency_type VARCHAR(32) NOT NULL DEFAULT 'EVERYDAY',
    frequency_days_csv VARCHAR(64) NOT NULL DEFAULT '',
    target_days_per_period INT NOT NULL DEFAULT 3,
    period_unit VARCHAR(24) NOT NULL DEFAULT 'WEEK',
    tracking_type VARCHAR(24) NOT NULL DEFAULT 'TICK',
    target_count INT NOT NULL DEFAULT 1,
    count_unit VARCHAR(40) NOT NULL DEFAULT '',
    checklist_items_json TEXT NOT NULL,
    timer_target_minutes INT NOT NULL DEFAULT 15,
    time_of_day VARCHAR(24) NOT NULL DEFAULT 'ANYTIME',
    is_archived TINYINT(1) NOT NULL DEFAULT 0,
    created_epoch_day BIGINT NOT NULL DEFAULT 0,
    updated_at_millis BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_habit_user_uuid (user_id, client_uuid),
    KEY idx_habits_user (user_id, is_archived),
    CONSTRAINT fk_dm_habit_user FOREIGN KEY (user_id) REFERENCES dm_users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Intentionally NO note column: personal daily notes stay strictly on-device.
CREATE TABLE IF NOT EXISTS dm_habit_logs (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    habit_id BIGINT UNSIGNED NOT NULL,
    user_id BIGINT UNSIGNED NOT NULL,
    epoch_day BIGINT NOT NULL,
    completed_count INT NOT NULL DEFAULT 0,
    is_completed TINYINT(1) NOT NULL DEFAULT 0,
    completed_checklist_json TEXT NOT NULL,
    is_frozen TINYINT(1) NOT NULL DEFAULT 0,
    timer_seconds_spent INT NOT NULL DEFAULT 0,
    updated_at_millis BIGINT NOT NULL DEFAULT 0,
    UNIQUE KEY uq_habit_log_day (habit_id, epoch_day),
    KEY idx_habit_logs_user_day (user_id, epoch_day),
    CONSTRAINT fk_dm_log_habit FOREIGN KEY (habit_id) REFERENCES dm_habits(id) ON DELETE CASCADE,
    CONSTRAINT fk_dm_log_user FOREIGN KEY (user_id) REFERENCES dm_users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS dm_habit_friend_visibility (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    habit_id BIGINT UNSIGNED NOT NULL,
    owner_id BIGINT UNSIGNED NOT NULL,
    friend_id BIGINT UNSIGNED NOT NULL,
    can_view TINYINT(1) NOT NULL DEFAULT 0,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uq_habit_friend_vis (habit_id, friend_id),
    KEY idx_vis_owner_friend (owner_id, friend_id, can_view),
    CONSTRAINT fk_dm_vis_habit FOREIGN KEY (habit_id) REFERENCES dm_habits(id) ON DELETE CASCADE,
    CONSTRAINT fk_dm_vis_owner FOREIGN KEY (owner_id) REFERENCES dm_users(id) ON DELETE CASCADE,
    CONSTRAINT fk_dm_vis_friend FOREIGN KEY (friend_id) REFERENCES dm_users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS dm_challenges (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    creator_id BIGINT UNSIGNED NOT NULL,
    title VARCHAR(160) NOT NULL,
    description VARCHAR(500) NOT NULL DEFAULT '',
    icon_key VARCHAR(64) NOT NULL DEFAULT 'trophy',
    color_hex BIGINT NOT NULL DEFAULT 4294956544,
    habit_type VARCHAR(24) NOT NULL DEFAULT 'BUILD',
    tracking_type VARCHAR(24) NOT NULL DEFAULT 'TICK',
    target_count INT NOT NULL DEFAULT 1,
    max_allowed_value INT NULL,
    count_unit VARCHAR(40) NOT NULL DEFAULT '',
    timer_target_minutes INT NOT NULL DEFAULT 15,
    checklist_items_json TEXT NOT NULL,
    frequency_type VARCHAR(32) NOT NULL DEFAULT 'EVERYDAY',
    frequency_days_csv VARCHAR(64) NOT NULL DEFAULT '',
    target_days_per_period INT NOT NULL DEFAULT 3,
    period_unit VARCHAR(24) NOT NULL DEFAULT 'WEEK',
    duration_type ENUM('ONGOING', 'FIXED') NOT NULL DEFAULT 'ONGOING',
    reset_cadence VARCHAR(16) NOT NULL DEFAULT 'NONE',
    scoring_mode VARCHAR(24) NOT NULL DEFAULT 'SPEED',
    verification_source VARCHAR(32) NOT NULL DEFAULT 'MANUAL',
    tracked_packages_json TEXT NULL,
    special_month VARCHAR(16) NULL,
    special_key VARCHAR(48) NULL,
    ai_prompt VARCHAR(300) NOT NULL DEFAULT '',
    start_epoch_day BIGINT NOT NULL,
    end_epoch_day BIGINT NULL,
    timezone VARCHAR(64) NOT NULL DEFAULT 'UTC',
    checkin_open_minute SMALLINT NULL,
    checkin_close_minute SMALLINT NULL,
    status ENUM('ACTIVE', 'COMPLETED') NOT NULL DEFAULT 'ACTIVE',
    invite_code VARCHAR(16) NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_challenges_invite_code (invite_code),
    KEY idx_challenges_status (status),
    CONSTRAINT fk_dm_challenge_creator FOREIGN KEY (creator_id) REFERENCES dm_users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS dm_challenge_members (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    challenge_id BIGINT UNSIGNED NOT NULL,
    user_id BIGINT UNSIGNED NOT NULL,
    status ENUM('INVITED', 'ACCEPTED', 'DECLINED') NOT NULL DEFAULT 'INVITED',
    total_points INT NOT NULL DEFAULT 0,
    suspended_until DATETIME NULL,
    suspension_reason VARCHAR(200) NOT NULL DEFAULT '',
    joined_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_challenge_member (challenge_id, user_id),
    KEY idx_member_user_status (user_id, status),
    CONSTRAINT fk_dm_cm_challenge FOREIGN KEY (challenge_id) REFERENCES dm_challenges(id) ON DELETE CASCADE,
    CONSTRAINT fk_dm_cm_user FOREIGN KEY (user_id) REFERENCES dm_users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS dm_challenge_checkins (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    challenge_id BIGINT UNSIGNED NOT NULL,
    user_id BIGINT UNSIGNED NOT NULL,
    epoch_day BIGINT NOT NULL,
    completed_count INT NOT NULL DEFAULT 0,
    completed_checklist_json TEXT NOT NULL,
    timer_seconds_spent INT NOT NULL DEFAULT 0,
    metric_value INT NOT NULL DEFAULT 0,
    verified_source VARCHAR(32) NOT NULL DEFAULT 'MANUAL',
    usage_breakdown_json TEXT NULL,
    is_completed TINYINT(1) NOT NULL DEFAULT 0,
    rank_order INT NULL,
    points_awarded INT NOT NULL DEFAULT 0,
    checked_in_at DATETIME(6) NULL,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uq_challenge_checkin (challenge_id, user_id, epoch_day),
    KEY idx_checkin_challenge_day (challenge_id, epoch_day, is_completed, checked_in_at),
    CONSTRAINT fk_dm_cc_challenge FOREIGN KEY (challenge_id) REFERENCES dm_challenges(id) ON DELETE CASCADE,
    CONSTRAINT fk_dm_cc_user FOREIGN KEY (user_id) REFERENCES dm_users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS dm_admin_broadcasts (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    admin_id BIGINT UNSIGNED NOT NULL,
    target_type ENUM('ALL', 'FEMALE', 'MALE', 'USER') NOT NULL DEFAULT 'ALL',
    target_user_id BIGINT UNSIGNED NULL,
    title VARCHAR(160) NOT NULL,
    body VARCHAR(500) NOT NULL,
    sent_count INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_broadcast_created (created_at),
    CONSTRAINT fk_dm_broadcast_admin FOREIGN KEY (admin_id) REFERENCES dm_users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS dm_telemetry_daily (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNSIGNED NOT NULL,
    day_date DATE NOT NULL,
    app_version VARCHAR(32) NOT NULL DEFAULT '',
    os_version VARCHAR(32) NOT NULL DEFAULT '',
    device_brand VARCHAR(64) NOT NULL DEFAULT '',
    device_model VARCHAR(96) NOT NULL DEFAULT '',
    layout_mode VARCHAR(24) NOT NULL DEFAULT 'GRID',
    habit_count INT NOT NULL DEFAULT 0,
    build_count INT NOT NULL DEFAULT 0,
    quit_count INT NOT NULL DEFAULT 0,
    tick_count INT NOT NULL DEFAULT 0,
    count_type_count INT NOT NULL DEFAULT 0,
    timer_count INT NOT NULL DEFAULT 0,
    checklist_count INT NOT NULL DEFAULT 0,
    everyday_count INT NOT NULL DEFAULT 0,
    weekly_count INT NOT NULL DEFAULT 0,
    monthly_count INT NOT NULL DEFAULT 0,
    xdays_count INT NOT NULL DEFAULT 0,
    reminders_enabled_count INT NOT NULL DEFAULT 0,
    app_lock_enabled TINYINT(1) NOT NULL DEFAULT 0,
    widgets_count INT NOT NULL DEFAULT 0,
    freezes_used_total INT NOT NULL DEFAULT 0,
    focus_sessions_total INT NOT NULL DEFAULT 0,
    notif_permission_granted TINYINT(1) NOT NULL DEFAULT 0,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uq_telemetry_user_day (user_id, day_date),
    KEY idx_telemetry_day (day_date),
    KEY idx_telemetry_version (app_version),
    CONSTRAINT fk_dm_telemetry_user FOREIGN KEY (user_id) REFERENCES dm_users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS dm_crash_reports (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNSIGNED NULL,
    app_version VARCHAR(32) NOT NULL DEFAULT '',
    os_version VARCHAR(32) NOT NULL DEFAULT '',
    device_model VARCHAR(96) NOT NULL DEFAULT '',
    exception_type VARCHAR(160) NOT NULL DEFAULT '',
    message VARCHAR(500) NOT NULL DEFAULT '',
    stack_trace TEXT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_crash_created (created_at),
    CONSTRAINT fk_dm_crash_user FOREIGN KEY (user_id) REFERENCES dm_users(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS dm_feedback (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNSIGNED NOT NULL,
    category ENUM('IDEA', 'BUG', 'GENERAL') NOT NULL DEFAULT 'IDEA',
    message TEXT NOT NULL,
    metadata_json TEXT NOT NULL,
    show_username_publicly TINYINT(1) NOT NULL DEFAULT 0,
    status ENUM('NEW', 'UNDER_REVIEW', 'PLANNED', 'IN_PROGRESS', 'SHIPPED') NOT NULL DEFAULT 'NEW',
    is_public_roadmap TINYINT(1) NOT NULL DEFAULT 0,
    public_title VARCHAR(180) NOT NULL DEFAULT '',
    admin_note VARCHAR(500) NOT NULL DEFAULT '',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_feedback_status (status),
    KEY idx_feedback_public (is_public_roadmap, status),
    CONSTRAINT fk_dm_feedback_user FOREIGN KEY (user_id) REFERENCES dm_users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS dm_feedback_votes (
    feedback_id BIGINT UNSIGNED NOT NULL,
    user_id BIGINT UNSIGNED NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (feedback_id, user_id),
    CONSTRAINT fk_dm_fv_feedback FOREIGN KEY (feedback_id) REFERENCES dm_feedback(id) ON DELETE CASCADE,
    CONSTRAINT fk_dm_fv_user FOREIGN KEY (user_id) REFERENCES dm_users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS dm_download_events (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    source_ref VARCHAR(64) NOT NULL DEFAULT 'direct',
    app_version VARCHAR(32) NOT NULL DEFAULT '',
    platform VARCHAR(32) NOT NULL DEFAULT 'other',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_dl_created (created_at),
    KEY idx_dl_source_created (source_ref, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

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
