-- DayMark Migration: Lightweight APK download & ?ref= referral source tracking
-- Stores zero personal data (no IPs, no user IDs).

SET NAMES utf8mb4;
SET time_zone = '+00:00';

CREATE TABLE IF NOT EXISTS dm_download_events (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    source_ref VARCHAR(64) NOT NULL DEFAULT 'direct',
    app_version VARCHAR(32) NOT NULL DEFAULT '',
    platform VARCHAR(32) NOT NULL DEFAULT 'other',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_dl_created (created_at),
    KEY idx_dl_source_created (source_ref, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
