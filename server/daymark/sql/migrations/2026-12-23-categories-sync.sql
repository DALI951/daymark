-- DayMark v1.7.6: Two-way synced Categories between Android and Web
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

ALTER TABLE dm_habits
    ADD COLUMN IF NOT EXISTS category_client_uuid VARCHAR(64) NULL AFTER client_uuid;
