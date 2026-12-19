# Challenge Editing, Check-in Windows, Admin Moderation & Feedback Fix — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Creator-only challenge editing, per-challenge check-in time windows, admin per-challenge moderation (check/uncheck/reset/suspend), and working feedback.

**Architecture:** PHP API gains a pure helper class (`ChallengeRules`) for window/suspension logic, a creator `PATCH`, and admin moderation endpoints; the vanilla-JS admin dashboard gets a Manage panel; the Kotlin/Compose app gets new DTO fields, a window picker on create, and an edit sheet + gated check-in on detail.

**Tech Stack:** PHP 8 + PDO/MySQL, vanilla JS admin, Kotlin + Jetpack Compose + kotlinx.serialization, Python e2e (`server/daymark/tests/api_e2e_test.py`, runs against the deployed API).

**Spec:** `docs/superpowers/specs/2026-12-20-challenge-edit-window-moderation-design.md`

## Global Constraints
- Window = minutes after midnight in the challenge timezone, `0..1439`; `checkinOpenMinute = null` means open all day; `checkinCloseMinute = null` means open until midnight. Close must be > open.
- `suspended_until` stored UTC `DATETIME`; suspended iff `suspended_until > UTC_TIMESTAMP()`.
- Error codes: `CHECKIN_WINDOW_CLOSED` (400), `CHECKIN_SUSPENDED` (403), `NOT_CREATOR` (403).
- Locked after creation: trackingType, targetCount, timerTargetMinutes, checklistItemsJson, habitType, durationType.
- Live DB requires `sql/migrations/2026-12-20-challenge-window-suspension.sql`.

## Review Focus
- Window with only an open time (e.g. 06:00, no close) must accept 23:59 and reject 05:59.
- Suspension in the past (expired) must not block; lifting (`until: null`) must unblock immediately.
- Admin unchecking a past day must re-rank remaining check-ins of that day and fix totals.
- Editing a FIXED challenge's end date to before today must be rejected; ONGOING ignores endEpochDay.
- Old app versions (no new fields) must still decode responses — all new DTO fields have defaults.

---

### Task 1: Feedback/telemetry fix + schema migration
**Files:** Modify `server/daymark/api/lib/Http.php`, `server/daymark/api/lib/AuthMiddleware.php`, `server/daymark/sql/schema.sql`; Create `server/daymark/sql/migrations/2026-12-20-challenge-window-suspension.sql`.
- [ ] Add `Http::jsonBody(): array` (delegates to `jsonInput`) and `AuthMiddleware::requireAdmin(): array` (= `requireUser(true)`).
- [ ] Migration: `ALTER TABLE dm_challenges ADD COLUMN checkin_open_minute SMALLINT NULL, ADD COLUMN checkin_close_minute SMALLINT NULL;` and `ALTER TABLE dm_challenge_members ADD COLUMN suspended_until DATETIME NULL, ADD COLUMN suspension_reason VARCHAR(200) NOT NULL DEFAULT '';`. Mirror in schema.sql.
- [ ] Commit `fix: feedback/telemetry 500s; add challenge window & suspension columns`.

### Task 2: `ChallengeRules` pure helpers (+ Python mirror test of logic is not possible without PHP — verify with `php -l` if PHP available)
**Files:** Create `server/daymark/api/lib/ChallengeRules.php`; Modify `api/index.php` (require).
**Produces:**
- `ChallengeRules::nowMinuteInTz(string $tz): int`
- `ChallengeRules::isWindowOpen(?int $open, ?int $close, int $nowMinute): bool`
- `ChallengeRules::normalizeWindow(mixed $open, mixed $close): array{0:?int,1:?int}` — throws via `Http::error('INVALID_WINDOW', …)` when close ≤ open or out of range.
- `ChallengeRules::formatMinute(int $m): string` → `"06:00"`.
- `ChallengeRules::windowLabel(?int $open, ?int $close): string` → `"All day"`, `"From 06:00"`, `"06:00–22:00"`.
- [ ] Implement; commit.

### Task 3: Challenge API — create/edit/enforce/expose
**Files:** Modify `api/controllers/ChallengesController.php`, `api/index.php`, `api/lib/NotificationTemplates.php`.
- [ ] `create()` reads `checkinOpenMinute`/`checkinCloseMinute` via `normalizeWindow`.
- [ ] `update(int $id)` on `PATCH /challenges/{id}`: creator only (`NOT_CREATOR`), ACTIVE only; partial update of title, description, iconKey, colorHex, window (both keys sent together), endEpochDay (FIXED, ≥ today). Push `CHALLENGE_UPDATED` to other accepted members. Responds with detail.
- [ ] `upsertProgress` and `uncheckToday`: after membership check, reject suspended (`CHECKIN_SUSPENDED`, message “You're suspended from this challenge until {Y-m-d H:i} UTC.”), and reject outside window (`CHECKIN_WINDOW_CLOSED`, “Check-ins are open {label} ({tz}).”).
- [ ] `buildChallengeDetail` adds `checkinOpenMinute`, `checkinCloseMinute`, `isCheckinOpenNow`, `checkinWindowLabel`; members add `suspendedUntil` (ISO UTC or null), `suspensionReason`. Summary adds `checkinWindowLabel`.
- [ ] Make `recalculateDayRanksAndTotals` public (admin reuse). Commit.

### Task 4: Admin moderation API
**Files:** Modify `api/controllers/AdminController.php`, `api/index.php`.
- [ ] `GET /admin/challenges/{id}/grid?days=14` → `{challenge:{id,title,timezone,todayEpochDay,windowLabel}, days:[epochDay…asc], members:[{userId,displayName,username,status,totalPoints,suspendedUntil,suspensionReason,cells:{epochDay:bool}}]}` (ACCEPTED members; days clamped 1..60, never before start_epoch_day).
- [ ] `POST /admin/challenges/{id}/checkins {userId, epochDay, completed}` — member must be ACCEPTED; completed ⇒ upsert is_completed=1, checked_in_at=now (ranks last); otherwise delete row. Recompute that day in a transaction locking the challenge row.
- [ ] `POST /admin/challenges/{id}/members/{uid}/reset` — delete all their check-ins, recompute each affected day.
- [ ] `POST /admin/challenges/{id}/members/{uid}/suspend {until|null, reason}` — `until` parsed as ISO datetime → UTC; must be future; null lifts.
- [ ] Commit.

### Task 5: Admin dashboard Manage panel
**Files:** Modify `admin/index.html`, `admin/app.js`, `admin/styles.css`.
- [ ] Challenge cards show window label + **Manage** button → modal with grid (sticky name column, 14 day cells, today highlighted), click cell toggles via API then reloads grid; per-row **Reset** (confirm) and **Suspend…** (datetime-local + reason) / **Lift**. Suspended rows show red pill “Suspended until …”.
- [ ] Commit.

### Task 6: Android data layer
**Files:** Modify `data/remote/ApiModels.kt`, `data/remote/DayMarkApiClient.kt`, `ui/DayMarkViewModel.kt`; Test `app/src/test/java/com/daymark/app/SocialAndNotificationsUnitTest.kt`.
**Produces:** `ChallengeMetaDto.checkinOpenMinute: Int?`, `checkinCloseMinute: Int?`, `isCheckinOpenNow: Boolean = true`, `checkinWindowLabel: String = "All day"`; `LeaderboardEntryDto.suspendedUntil: String?`, `suspensionReason: String = ""`; `ChallengeSummaryDto.checkinWindowLabel`; `CreateChallengeRequest.checkinOpenMinute/checkinCloseMinute: Int? = null`; `UpdateChallengeRequest(title, description, iconKey, colorHex, checkinOpenMinute, checkinCloseMinute, endEpochDay)` with `encodeDefaults`-safe nullable fields; `api.updateChallenge(id, req): ChallengeDetailResponse` (PATCH); `viewModel.updateChallenge(id, req, onDone: () -> Unit)`; `ChallengeWindowFormat.label(open: Int?, close: Int?): String` in `ApiModels.kt`.
- [ ] Failing tests: decoding detail JSON without new fields gives defaults; with fields parses them; `ChallengeWindowFormat.label(360, null) == "From 06:00"`, `label(360, 1320) == "06:00–22:00"`, `label(null, null) == "All day"`.
- [ ] Implement, `gradlew :app:testDebugUnitTest` passes, commit.

### Task 7: Android UI
**Files:** Modify `ui/screens/CreateChallengeScreen.kt`, `ui/screens/ChallengeDetailScreen.kt`, `ui/DayMarkApp.kt`; Create `ui/screens/ChallengeWindowPicker.kt` (shared window section using Material3 `TimePicker` dialog), `ui/screens/EditChallengeSheet.kt`.
- [ ] Create screen: window section (All day / Custom: Opens at, optional Closes at) → request fields.
- [ ] Detail: window chip; creator-only Edit icon → `EditChallengeSheet` (title, description, colour, window, end date stepper for FIXED); check-in controls disabled with reason text when `!isCheckinOpenNow` or my `suspendedUntil != null`.
- [ ] `gradlew :app:compileDebugKotlin` passes; commit.

### Task 8: E2E coverage + release notes
**Files:** Modify `server/daymark/tests/api_e2e_test.py`, `RELEASE_NOTES.md`.
- [ ] Add section: feedback submit 201 + admin list contains it; non-creator PATCH → 403 `NOT_CREATOR`; creator PATCH title ok; window excluding now → progress 400 `CHECKIN_WINDOW_CLOSED`; admin suspend → 403 `CHECKIN_SUSPENDED`, lift → ok; admin check/uncheck past day re-ranks; reset zeroes totals.
- [ ] Commit.
