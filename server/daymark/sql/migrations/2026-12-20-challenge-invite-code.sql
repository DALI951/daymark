-- DayMark Migration: Shareable viral invite codes for challenges (/daymark/c/<code>)

SET NAMES utf8mb4;
SET time_zone = '+00:00';

ALTER TABLE dm_challenges
    ADD COLUMN invite_code VARCHAR(16) NULL AFTER status,
    ADD UNIQUE KEY uq_challenges_invite_code (invite_code);

UPDATE dm_challenges
SET invite_code = UPPER(SUBSTR(MD5(CONCAT(id, '-', created_at, '-', RAND())), 1, 8))
WHERE invite_code IS NULL OR invite_code = '';
