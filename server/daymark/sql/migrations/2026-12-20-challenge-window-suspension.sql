-- DayMark Migration: Challenge check-in time windows & per-challenge member suspension
-- Safe to run once on an existing DayMark database.

SET NAMES utf8mb4;
SET time_zone = '+00:00';

ALTER TABLE dm_challenges
    ADD COLUMN checkin_open_minute SMALLINT NULL AFTER timezone,
    ADD COLUMN checkin_close_minute SMALLINT NULL AFTER checkin_open_minute;

ALTER TABLE dm_challenge_members
    ADD COLUMN suspended_until DATETIME NULL AFTER total_points,
    ADD COLUMN suspension_reason VARCHAR(200) NOT NULL DEFAULT '' AFTER suspended_until;
