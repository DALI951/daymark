# Challenge Editing, Check-in Windows, Admin Moderation & Feedback Fix — Design

Date: 2026-12-20 · Size: small-to-medium change (server + admin dashboard + Android)

## Intent
Keep challenges fair. Today anyone can check in at 00:01 while friends sleep, cheaters can't be
stopped, a creator can't fix a typo or adjust a challenge, and the admin can only *look* at
leaderboards. Feedback submission is broken (HTTP 500).

## Goals
1. **Creator-only editing** of a challenge from the app.
2. **Check-in window**: a challenge accepts check-ins only between an opening time and an optional closing time (challenge timezone).
3. **Admin dashboard moderation**: per challenge, check/uncheck any member on any of the last 14 days, reset a member's progress, and suspend a member **in that challenge** until a chosen date/time.
4. **Feedback (and telemetry/analytics) works** again.

## Non-goals / anti-goals
- No global (all-challenges) suspension — the existing account suspend stays as is.
- Creators do **not** get suspend/moderation powers in the app (admin-only, dashboard).
- Editing must never corrupt existing check-ins/points → tracking type, targets, checklist items stay locked after creation.

## Approaches considered
- **Suspension scope:** (a) per challenge ✅ chosen by user — punishes only where cheating happened; (b) global — too blunt.
- **Window shape:** start-only vs start + optional end ✅ — end is optional so "from 06:00 onwards" and "06:00–22:00" both work.
- **Edit UI in app:** reuse full Create screen vs dedicated edit sheet ✅ — a sheet with only the editable fields avoids showing locked fields.

## Design

### Data (migration, applied to live DB with ALTERs; schema.sql updated too)
- `dm_challenges.checkin_open_minute SMALLINT NULL`, `checkin_close_minute SMALLINT NULL` — minutes after midnight in the challenge timezone. NULL/NULL = open all day (all existing challenges).
- `dm_challenge_members.suspended_until DATETIME NULL` (UTC), `suspension_reason VARCHAR(200) NOT NULL DEFAULT ''`.

### Server (PHP)
- **Fix:** add `Http::jsonBody()` (alias of `jsonInput`) and `AuthMiddleware::requireAdmin()` (= `requireUser(true)`). Root cause of feedback/telemetry/analytics 500s.
- `PATCH /challenges/{id}` — creator only (403 otherwise), challenge must be ACTIVE. Editable: title, description, iconKey, colorHex, checkinOpenMinute, checkinCloseMinute, endEpochDay (FIXED only, must be ≥ today). Members get a push "challenge updated".
- `POST /challenges` accepts the window fields too.
- **Check-in rules** in `upsertProgress`: reject with `CHECKIN_SUSPENDED` (403, includes until-date in message) if suspended_until > now; reject with `CHECKIN_WINDOW_CLOSED` (400, "Check-ins open at 06:00") if outside window. Uncheck stays allowed inside the window only for non-suspended members.
- Detail payload adds: `checkinOpenMinute`, `checkinCloseMinute`, `isCheckinOpenNow`, and per leaderboard entry `suspendedUntil`, `suspensionReason`.
- **Admin endpoints:**
  - `GET /admin/challenges/{id}/grid?days=14` → members × days with completed state.
  - `POST /admin/challenges/{id}/checkins` `{userId, epochDay, completed}` → set/clear one cell (admin check ranks last for that day), recompute ranks/points for that day.
  - `POST /admin/challenges/{id}/members/{userId}/reset` → delete all their check-ins, recompute every affected day.
  - `POST /admin/challenges/{id}/members/{userId}/suspend` `{until: ISO datetime | null, reason}` → set or lift.

### Admin dashboard
Each challenge card gets a **Manage** button opening a panel: member rows × last 14 day columns of toggle cells, per-member **Reset** and **Suspend…** (date-time picker + reason; shows "Suspended until …" with **Lift**). Shows the check-in window.

### Android
- DTOs + API + ViewModel for update and new fields.
- Create screen: "Check-in window" section (All day / custom opens-at + optional closes-at via time picker).
- Detail screen: creator sees an **Edit** icon → edit sheet (title, description, icon/colour, window, end date for FIXED). Everyone sees the window ("Check-ins open 06:00–22:00"); the check-in button is disabled with a clear reason when closed or when the viewer is suspended ("You're suspended from this challenge until …").

## Left to the builder
Exact visual styling (match existing components), push copy wording, migration file naming.
