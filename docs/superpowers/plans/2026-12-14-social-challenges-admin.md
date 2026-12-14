# DayMark Social, Challenge Habits, Gendered Notifications & Admin Dashboard — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Transform DayMark from an offline-only Android habit tracker into a full social habit & competition platform with required login (Google + Email/Password), friends with per-friend habit privacy, multi-type Challenge Habits with atomic speed-ranked points & leaderboards, Women/Men notification personas across every habit, and a connected Web Admin Dashboard hosted at `http://modali.powerpme.com/daymark/`.

**Architecture:** A zero-dependency PHP 8 REST API + static Web Admin Dashboard hosted strictly inside `/daymark/` on `modali.powerpme.com` (Apache + local MySQL `modalidb`), paired with FCM HTTP v1 push notifications. The DayMark Android app retains Room as a fast local cache (migrated cleanly from v2 to v3, preserving existing local habits and keeping daily notes strictly on-device), adds OkHttp + `kotlinx.serialization` networking, Google Credential Manager + Email/Password auth, Friends & Challenges Compose screens, and gendered local + push notification copy.

**Tech Stack:** PHP 8 (PDO MySQL, OpenSSL JWT & FCM v1 OAuth2, cURL), MySQL (`modalidb`, InnoDB `utf8mb4`), Vanilla HTML/CSS/ES6 Admin SPA, Kotlin, Jetpack Compose (Material 3), Room 2.6.1, DataStore, OkHttp 4, `kotlinx.serialization`, AndroidX Credentials (Google ID), Firebase Cloud Messaging, JUnit 4, Python 3 (automated live API E2E test suite).

**Spec:** [2026-12-14-social-challenges-admin-design.md](file:///c:/Users/dali/Projects/daymark/docs/superpowers/specs/2026-12-14-social-challenges-admin-design.md)

## Global Constraints

- **Hosting Path Isolation:** Everything on the server lives strictly under `modali.powerpme.com/daymark/` (`/daymark/api/`, `/daymark/admin/`, `/daymark/invite/`); root of `modali.powerpme.com` is untouched.
- **Zero Secrets in Git / APK / Docs:** Database passwords, FTP/SFTP passwords, JWT secrets, admin password hashes, and Firebase service account JSON must stay in gitignored server-side `.env` / `secrets/` files; commit only `.env.example`.
- **Zero-Leak Private Daily Notes:** `HabitLogEntity.note` stays strictly on-device in Room — never sent in `/api/sync`, never stored in MySQL, never returned to friends, never shown in the Admin Dashboard.
- **Required Sign-In & Existing Data Preservation:** Unauthenticated launch routes to Auth (`Google` + `Email/Password`); first sign-in after updating from offline DayMark uploads existing local Room habits/logs (excluding notes) without data loss.
- **Challenge Rules:** Supports all habit types (`BUILD`/`QUIT`) and all tracking types (`TICK`/`COUNT`/`TIMER`/`CHECKLIST`), ongoing or fixed duration, **no Streak Freezes**, online + today-only check-ins (no past-day backdating), atomic server-side InnoDB speed ranking: **1st = 10 pts, 2nd = 7 pts, 3rd = 5 pts, 4th+ = 2 pts**.
- **Gendered Notifications Everywhere:** `FEMALE` (warm, encouraging, emoji-rich) and `MALE` (competitive tough-love banter) apply to **every** habit notification — local scheduled cascade reminders, Streak Saver, and FCM friend/challenge alerts.
- **Android Platform Floor:** `compileSdk = 35`, `minSdk = 26`, Kotlin 2.0.21, JVM 17.

## Review Focus

1. **Duplicate/Concurrent 1st-Place Check-In:** Two challenge members checking in on the same `epoch_day` simultaneously must receive distinct ranks (`1` → 10 pts, `2` → 7 pts) via InnoDB `SELECT ... FOR UPDATE`, never duplicate rank 1 (pinned in Task 3 & Task 5 E2E test).
2. **Unchecking a Challenge Habit Mid-Day:** When the 1st-place user unchecks today's challenge habit, their row is removed, their points drop by 10, and the former 2nd-place user cleanly promotes to rank 1 (10 pts) with `challenge_members.total_points` kept exact (pinned in Task 3 & Task 5 E2E test).
3. **Private Notes Stripped Even If Sent:** Even if a rogue/buggy client sends a `note` field in `/api/sync` or requests a friend's logs or admin user details, MySQL has no `note` column and responses never include any note field (pinned in Task 2 & Task 5 E2E test).
4. **Per-Friend Privacy Default & Isolation:** Newly synced habits default to hidden (`can_view = 0`); toggling visibility ON for Friend A must never expose that habit to Friend B, and unfriending immediately revokes access (pinned in Task 2 & Task 5 E2E test).
5. **Suspended User Token Rejection:** Once an admin suspends a user, their existing still-unexpired JWT access token must immediately fail with `403 ACCOUNT_SUSPENDED` on every protected endpoint (pinned in Task 1 & Task 4 & Task 5 E2E test).

---

## File Structure Map

### Server (`server/daymark/` → deployed to `modali.powerpme.com/daymark/`)
- `server/daymark/.htaccess` — Scoped Apache rewrite rules routing `/daymark/api/*` → `api/index.php`, `/daymark/invite/*` → `invite/index.php`, `/daymark/admin/*` → static admin SPA.
- `server/daymark/.env.example` — Template for DB, JWT, Google OAuth client ID, Admin credentials, and FCM service account path.
- `server/daymark/sql/schema.sql` — Full InnoDB `utf8mb4` schema for `modalidb`.
- `server/daymark/api/index.php` — Front controller & router.
- `server/daymark/api/lib/Config.php` — `.env` loader.
- `server/daymark/api/lib/Db.php` — Singleton PDO MySQL connection with transactions.
- `server/daymark/api/lib/Http.php` — JSON body parsing, response helpers, CORS, error formatting.
- `server/daymark/api/lib/Jwt.php` — HS256 JWT sign/verify + Google ID token verification via Google tokeninfo/JWKS.
- `server/daymark/api/lib/AuthMiddleware.php` — Validates Bearer JWT, checks `is_suspended` on every request, updates `last_active_at`.
- `server/daymark/api/lib/NotificationTemplates.php` — Curated `FEMALE` & `MALE` copy pools for friend/challenge events.
- `server/daymark/api/lib/FcmService.php` — Zero-dependency FCM HTTP v1 sender (RS256 service-account JWT → OAuth2 access token → FCM send).
- `server/daymark/api/controllers/AuthController.php` — Register, Login, Google Sign-In, Refresh, Logout, Device Token registration.
- `server/daymark/api/controllers/ProfileController.php` — Complete profile setup (`display_name`, `username`, `notification_style`), get/update profile.
- `server/daymark/api/controllers/SyncController.php` — Push/pull personal habits & logs (strictly excluding `note`).
- `server/daymark/api/controllers/FriendsController.php` — Invite lookup, username search, friend requests (send/accept/decline/unfriend), per-friend visibility toggles + Share All/Hide All, view friend's visible habits & streaks.
- `server/daymark/api/controllers/ChallengesController.php` — Create (all habit/tracking types, ongoing/fixed), invite/accept/decline, atomic today-only check-in & uncheck with speed points (10/7/5/2), no freeze, live leaderboard + daily race feed + winner status.
- `server/daymark/api/controllers/AdminController.php` — Admin login, overview stats & signup trends, user directory, challenge leaderboards, broadcast FCM push (All/FEMALE/MALE/user), password reset, suspend/unsuspend/delete user.
- `server/daymark/invite/index.php` — Clean branded mobile web landing page for `/daymark/invite/<code>` that deep-links into DayMark Android app or shows the friend code to copy.
- `server/daymark/admin/index.html`, `styles.css`, `app.js` — Responsive dark-themed Web Admin Dashboard SPA.
- `server/daymark/tests/api_e2e_test.py` — Automated Python E2E verification suite covering all endpoints and every Review Focus failure mode.

### Android App (`app/`)
- `gradle/libs.versions.toml` & `app/build.gradle.kts` — Add OkHttp, AndroidX Credentials + Google ID, Firebase Messaging (optional plugin activation when `google-services.json` is present), BuildConfig `API_BASE_URL`.
- `app/src/main/res/xml/network_security_config.xml` & `app/src/main/AndroidManifest.xml` — Allow `modali.powerpme.com`, register `DayMarkFirebaseMessagingService` and deep-link intent filter for `/daymark/invite/*`.
- `app/src/main/java/com/daymark/app/data/model/HabitEnums.kt` — Add `NotificationStyle` (`FEMALE`, `MALE`), `ChallengeDurationType` (`ONGOING`, `FIXED`).
- `app/src/main/java/com/daymark/app/data/model/HabitEntities.kt` & `DayMarkDatabase.kt` & `DayMarkDao.kt` — Room v2 → v3 migration adding `serverId`, `updatedAtMillis` on `HabitEntity` (preserving all existing local data and keeping `note` local-only).
- `app/src/main/java/com/daymark/app/data/prefs/UserPreferences.kt` — Add `notificationStyle` to `UserSettings`.
- `app/src/main/java/com/daymark/app/data/remote/AuthSessionStore.kt` — Stores access/refresh JWTs & cached user profile (`userId`, `email`, `username`, `displayName`, `friendCode`, `notificationStyle`, `profileCompleted`).
- `app/src/main/java/com/daymark/app/data/remote/ApiModels.kt` & `DayMarkApiClient.kt` — Typed `kotlinx.serialization` DTOs and OkHttp client for all `/daymark/api/*` routes with automatic token refresh & 403 suspended handling.
- `app/src/main/java/com/daymark/app/domain/SyncManager.kt` — Bidirectional personal habit/log sync (uploading existing local habits on first sign-in; never sending `note`).
- `app/src/main/java/com/daymark/app/reminders/GenderedNotificationCopy.kt` & `HabitReminderWorker.kt` & `DayMarkFirebaseMessagingService.kt` — Women/Men copy pools applied to every personal reminder, Streak Saver, and incoming FCM push notification.
- `app/src/main/java/com/daymark/app/ui/screens/AuthScreen.kt` & `ProfileSetupScreen.kt` — Required login (Google + Email/Password) & one-time profile setup.
- `app/src/main/java/com/daymark/app/ui/screens/FriendsScreen.kt` & `FriendProfileScreen.kt` — Friends list, requests, invite link/code share, `@username` search, per-friend habit privacy toggles (Share All/Hide All), friend habit streaks & calendar view.
- `app/src/main/java/com/daymark/app/ui/screens/ChallengesScreen.kt`, `CreateChallengeScreen.kt`, `ChallengeDetailScreen.kt` — Challenge list/invites, full multi-type creator (`BUILD`/`QUIT`, `TICK`/`COUNT`/`TIMER`/`CHECKLIST`, ongoing/fixed), today-only check-in controls (no freeze), live Top-3 podium & full leaderboard + today's race feed.
- `app/src/main/java/com/daymark/app/ui/DayMarkViewModel.kt`, `DayMarkApp.kt`, `SettingsScreens.kt` — Auth gate, 4-tab navigation (Habits / Timeline / Friends / Challenges), Settings account & notification style switcher, deep link invite handling.
- `app/src/test/java/com/daymark/app/SocialAndNotificationsUnitTest.kt` — Unit tests for gendered notification copy (Women & Men across all offsets & Streak Saver), challenge points rules, and note stripping in sync DTOs.

---

### Task 1: MySQL Schema, Core PHP Runtime, Auth & Profile API (`server/daymark/`)

**Files:**
- Modify: `.gitignore`
- Create: `server/daymark/.htaccess`
- Create: `server/daymark/.env.example`
- Create: `server/daymark/sql/schema.sql`
- Create: `server/daymark/api/index.php`
- Create: `server/daymark/api/lib/Config.php`
- Create: `server/daymark/api/lib/Db.php`
- Create: `server/daymark/api/lib/Http.php`
- Create: `server/daymark/api/lib/Jwt.php`
- Create: `server/daymark/api/lib/AuthMiddleware.php`
- Create: `server/daymark/api/controllers/AuthController.php`
- Create: `server/daymark/api/controllers/ProfileController.php`
- Create: `server/daymark/invite/index.php`

**Interfaces:**
- Produces:
  - MySQL tables in `modalidb`: `users`, `refresh_tokens`, `device_tokens`, `friendships`, `habits`, `habit_logs`, `habit_friend_visibility`, `challenges`, `challenge_members`, `challenge_checkins`, `admin_broadcasts`
  - `Db::pdo(): PDO`
  - `Http::jsonInput(): array`, `Http::respond(array $data, int $status = 200): never`, `Http::error(string $code, string $message, int $status): never`
  - `Jwt::issueAccessToken(int $userId, bool $isAdmin): string`, `Jwt::verifyAccessToken(string $token): ?array`, `Jwt::verifyGoogleIdToken(string $idToken): ?array`
  - `AuthMiddleware::requireUser(bool $requireAdmin = false): array` (loads user row, rejects with `403 ACCOUNT_SUSPENDED` if `is_suspended = 1`, updates `last_active_at`)
  - Routes:
    - `GET /api/health`
    - `POST /api/auth/register` `{email, password}` → `{accessToken, refreshToken, user}`
    - `POST /api/auth/login` `{email, password}` → `{accessToken, refreshToken, user}`
    - `POST /api/auth/google` `{idToken}` → `{accessToken, refreshToken, user}`
    - `POST /api/auth/refresh` `{refreshToken}` → `{accessToken, refreshToken}`
    - `POST /api/auth/logout` `{refreshToken}`
    - `POST /api/profile/setup` `{displayName, username, notificationStyle}` → `{user}`
    - `GET /api/profile/me` → `{user}`
    - `PATCH /api/profile/me` `{displayName?, notificationStyle?}` → `{user}`
    - `POST /api/profile/device-token` `{fcmToken}` → `{ok: true}`
    - `GET /invite/{code}` → HTML deep-link landing page

- [ ] **Step 1: Update `.gitignore` to strictly ignore secrets**
  Add `server/daymark/.env`, `server/daymark/secrets/`, `app/google-services.json`, and `*.key` to `.gitignore`.

- [ ] **Step 2: Write `server/daymark/sql/schema.sql` and `.env.example` and `.htaccess`**
  - `schema.sql`: InnoDB `utf8mb4_unicode_ci` tables using `CREATE TABLE IF NOT EXISTS`. Ensure `habit_logs` has **no `note` column**. Add unique constraints: `users.email`, `users.username`, `users.friend_code`, `friendships(requester_id, addressee_id)`, `habits(user_id, client_uuid)`, `habit_logs(habit_id, epoch_day)`, `habit_friend_visibility(habit_id, friend_id)`, `challenge_members(challenge_id, user_id)`, `challenge_checkins(challenge_id, user_id, epoch_day)`.
  - `.htaccess`: Rewrite `/daymark/api/(.*)$` → `api/index.php` (passing `Authorization` header via `RewriteRule .* - [E=HTTP_AUTHORIZATION:%{HTTP:Authorization}]`), `/daymark/invite/([A-Za-z0-9_-]+)$` → `invite/index.php?code=$1`, and block direct HTTP access to `.env`, `sql/`, `secrets/`, and `api/lib/`.

- [ ] **Step 3: Implement core PHP runtime (`Config.php`, `Db.php`, `Http.php`, `Jwt.php`, `AuthMiddleware.php`, `api/index.php`)**
  - `Jwt::verifyGoogleIdToken`: Calls `https://oauth2.googleapis.com/tokeninfo?id_token=...` over HTTPS via cURL, verifies `aud` matches configured `GOOGLE_WEB_CLIENT_ID` (if set) and `email_verified === 'true'`, returns `['sub', 'email', 'name']`.
  - `AuthMiddleware::requireUser`: Always fetches user row from DB; if `is_suspended == 1`, immediately returns `403` with `{"error":{"code":"ACCOUNT_SUSPENDED","message":"Your account has been suspended."}}`.

- [ ] **Step 4: Implement `AuthController.php`, `ProfileController.php`, and `invite/index.php`**
  - Generate unique 8-character uppercase alphanumeric `friend_code` on user creation.
  - Validate `username` (`^[a-z0-9_]{3,24}$`, case-insensitive unique) and `notificationStyle` (`FEMALE` or `MALE`).
  - Hash passwords with `password_hash($password, PASSWORD_BCRYPT)` and refresh tokens with `hash('sha256', $raw)`.

- [ ] **Step 5: Commit**
  ```bash
  git add .gitignore server/daymark/
  git commit -m "feat(backend): add MySQL schema, PHP core runtime, auth and profile API"
  ```

---

### Task 2: Backend Personal Habit Sync, Friends & Per-Friend Privacy API (`server/daymark/api/`)

**Files:**
- Create: `server/daymark/api/controllers/SyncController.php`
- Create: `server/daymark/api/controllers/FriendsController.php`
- Modify: `server/daymark/api/index.php`

**Interfaces:**
- Consumes: `Db::pdo()`, `Http`, `AuthMiddleware::requireUser()`, `FcmService` (optional hook wired cleanly in Task 3)
- Produces:
  - `POST /api/sync/push` `{habits: [...], logs: [...]}` → `{serverTimeMillis, syncedHabitIds, syncedLogCount}` (explicitly ignores/drops any `note` key)
  - `GET /api/sync/pull?since={millis}` → `{serverTimeMillis, habits: [...], logs: [...]}` (never contains `note`)
  - `GET /api/friends` → `{friends: [...], incomingRequests: [...], outgoingRequests: [...]}`
  - `GET /api/friends/search?q={usernameOrCode}` → `{users: [...]}`
  - `POST /api/friends/request` `{targetUserId? | username? | friendCode?}` → `{friendship}`
  - `POST /api/friends/requests/{id}/accept` → `{friendship}`
  - `POST /api/friends/requests/{id}/decline` → `{ok: true}`
  - `DELETE /api/friends/{friendUserId}` → `{ok: true}` (also deletes all `habit_friend_visibility` rows between the two users)
  - `GET /api/friends/{friendUserId}/privacy` → `{habits: [{habitId, title, iconKey, colorHex, canView}]}`
  - `PUT /api/friends/{friendUserId}/privacy` `{habitId?, canView?, setAll?: boolean}` → `{habits: [...]}`
  - `GET /api/friends/{friendUserId}/profile` → `{friend, sharedHabits: [{habit, currentStreak, bestStreak, completionRate, recentLogs: [{epochDay, isCompleted, isFrozen, completedCount}]}]}`

- [ ] **Step 1: Implement `SyncController.php`**
  - Upsert habits keyed by `(user_id, client_uuid)` using last-write-wins on `updated_at_millis`; new habits have zero rows in `habit_friend_visibility`, so they are **private by default**.
  - Upsert logs keyed by `(habit_id, epoch_day)` — explicitly ignore any `note` field even if sent by a client.

- [ ] **Step 2: Implement `FriendsController.php`**
  - Support friend requests by `targetUserId`, `@username`, or `friendCode`. Prevent self-friending and duplicate requests.
  - Per-friend privacy endpoint returns all non-archived habits owned by the current user joined with `habit_friend_visibility` (`COALESCE(can_view, 0)`). Supports toggling one habit OR `setAll: true/false` (Share All / Hide All).
  - `GET /api/friends/{friendUserId}/profile` verifies an `ACCEPTED` friendship exists (else `403`), returns ONLY habits where `can_view = 1`, computes `currentStreak`, `bestStreak`, `completionRate`, and last 90 days of `recentLogs` without any `note` field.

- [ ] **Step 3: Wire routes in `server/daymark/api/index.php` and commit**
  ```bash
  git add server/daymark/api/
  git commit -m "feat(backend): add habit sync, friends, and per-friend privacy endpoints"
  ```

---

### Task 3: Backend Challenge Habits (All Tracking Types), Atomic Speed Points, Leaderboard & Gendered FCM Push

**Files:**
- Create: `server/daymark/api/lib/NotificationTemplates.php`
- Create: `server/daymark/api/lib/FcmService.php`
- Create: `server/daymark/api/controllers/ChallengesController.php`
- Modify: `server/daymark/api/controllers/FriendsController.php` (send FCM push on friend request & accept)
- Modify: `server/daymark/api/index.php`

**Interfaces:**
- Consumes: `Db::pdo()`, `Http`, `AuthMiddleware::requireUser()`
- Produces:
  - `NotificationTemplates::friendCompletedChallenge(string $style, string $friendName, string $habitTitle, int $rankOrder): array{title: string, body: string}`
  - `NotificationTemplates::challengeInvite(string $style, string $creatorName, string $habitTitle): array{title: string, body: string}`
  - `NotificationTemplates::friendRequest(string $style, string $requesterName): array{title: string, body: string}`
  - `FcmService::sendToUser(int $userId, string $title, string $body, array $data = []): int`
  - `FcmService::sendToUsers(array $userIds, string $title, string $body, array $data = []): int`
  - Routes:
    - `GET /api/challenges` → `{active: [...], completed: [...], invites: [...]}`
    - `POST /api/challenges` `{title, iconKey, colorHex, habitType, trackingType, targetCount?, countUnit?, timerTargetMinutes?, checklistItemsJson?, frequencyType, frequencyDaysCsv?, targetDaysPerPeriod?, periodUnit?, durationType, durationDays?, timezone, inviteFriendIds: [...]}` → `{challenge}`
    - `POST /api/challenges/{id}/respond` `{action: "ACCEPT" | "DECLINE"}` → `{challenge}`
    - `GET /api/challenges/{id}` → `{challenge, leaderboard: [{userId, username, displayName, totalPoints, currentStreak, todayCompleted, todayRank, todayPoints, todayCheckedInAt, todayProgress}], todayRace: [...]}`
    - `POST /api/challenges/{id}/progress` `{epochDay, completedCount?, completedChecklistJson?, timerSecondsSpent?, isCompleted, isFrozen?}` → `{checkin, leaderboard}`
    - `DELETE /api/challenges/{id}/progress/today` → `{leaderboard}`

- [ ] **Step 1: Implement `NotificationTemplates.php`**
  - Curated copy pools for both `FEMALE` (warm, encouraging, emoji-rich, e.g. *"✨ {friend} just checked off {habit}! Your turn to shine 💪🌸"*) and `MALE` (competitive tough-love banter, e.g. *"Wake up bastard, {friend} already did {habit} before you 💀 get up and do it now!"*).
  - Random/deterministic pool selection so alerts feel lively.

- [ ] **Step 2: Implement `FcmService.php`**
  - Zero-dependency FCM HTTP v1 client: reads `FCM_SERVICE_ACCOUNT_PATH` from `.env`, signs RS256 Google OAuth2 JWT using `openssl_sign`, exchanges for bearer token (cached in temp file for 50 min), and sends notifications via cURL to `https://fcm.googleapis.com/v1/projects/{project_id}/messages:send`.
  - If `FCM_SERVICE_ACCOUNT_PATH` is not configured yet, logs cleanly and returns `0` without crashing API requests.

- [ ] **Step 3: Implement `ChallengesController.php`**
  - Support all `habitType` (`BUILD`/`QUIT`) and `trackingType` (`TICK`/`COUNT`/`TIMER`/`CHECKLIST`) fields.
  - Reject any request with `isFrozen = true` with `400 FREEZE_NOT_ALLOWED`.
  - Compute `serverTodayEpochDay` using `new DateTimeImmutable('now', new DateTimeZone($challenge['timezone']))`; reject any `epochDay !== $serverTodayEpochDay` with `400 TODAY_ONLY`.
  - Auto-transition `FIXED` challenges where `serverTodayEpochDay > end_epoch_day` to `status = 'COMPLETED'` and mark highest `total_points` member(s) as winner(s); reject new check-ins on `COMPLETED` challenges (`400 CHALLENGE_ENDED`).
  - **Atomic Speed Points Transaction:** Inside `BEGIN ... COMMIT`, run `SELECT id FROM challenges WHERE id = ? FOR UPDATE`, upsert partial progress or completion, assign ranks by `checked_in_at ASC, id ASC` for completed rows on `serverTodayEpochDay` using `rank 1 => 10, rank 2 => 7, rank 3 => 5, rank >= 4 => 2`, update `challenge_checkins.rank_order` & `points_awarded`, and recompute each member's `challenge_members.total_points = SUM(points_awarded)`.
  - On newly completed check-in, dispatch gendered FCM notifications (`NotificationTemplates::friendCompletedChallenge`) to all other `ACCEPTED` challenge members who have NOT completed today yet!

- [ ] **Step 4: Wire routes & friend notification hooks, then commit**
  ```bash
  git add server/daymark/api/
  git commit -m "feat(backend): add multi-type challenges, atomic speed points, leaderboards, and gendered FCM push"
  ```

---

### Task 4: Backend Admin API & Connected Web Admin Dashboard (`server/daymark/admin/`)

**Files:**
- Create: `server/daymark/api/controllers/AdminController.php`
- Modify: `server/daymark/api/index.php`
- Create: `server/daymark/admin/index.html`
- Create: `server/daymark/admin/styles.css`
- Create: `server/daymark/admin/app.js`

**Interfaces:**
- Consumes: `Db::pdo()`, `Jwt`, `AuthMiddleware::requireUser(true)`, `FcmService`
- Produces:
  - `POST /api/admin/login` `{email, password}` → `{accessToken, admin}` (authenticates against `is_admin = 1` user or auto-bootstraps admin user from `.env` `ADMIN_EMAIL`/`ADMIN_PASSWORD_HASH` on first login)
  - `GET /api/admin/overview` → `{totalUsers, dau, wau, totalHabits, checkinsToday, activeChallenges, completedChallenges, genderBreakdown: {female, male}, signupsLast14Days: [{date, count}]}`
  - `GET /api/admin/users?q=&style=&page=` → `{users: [{id, email, username, displayName, notificationStyle, isSuspended, createdAt, lastActiveAt, habitCount, friendCount, challengeCount}], total}` (strictly zero `note` fields)
  - `POST /api/admin/users/{id}/suspend` `{suspended: true|false}` → `{ok: true}`
  - `POST /api/admin/users/{id}/reset-password` `{newPassword}` → `{ok: true}`
  - `DELETE /api/admin/users/{id}` → `{ok: true}`
  - `GET /api/admin/challenges` → `{challenges: [{..., leaderboard: [...]}]}`
  - `POST /api/admin/broadcast` `{target: "ALL"|"FEMALE"|"MALE"|"USER", targetUserId?, title, body}` → `{sentCount, broadcastId}`

- [ ] **Step 1: Implement `AdminController.php` and register `/api/admin/*` routes**
  - Enforce `AuthMiddleware::requireUser(true)` on every admin route except `/api/admin/login`.
  - Ensure no query ever selects or exposes any private notes.

- [ ] **Step 2: Build the Web Admin Dashboard (`server/daymark/admin/`)**
  - Dark obsidian + DayMark gold (`#FFD600`) sleek UI matching DayMark's brand.
  - Views: Login screen → Sidebar navigation with:
    1. **Overview**: KPI cards (Total Users, DAU, WAU, Total Habits, Check-ins Today, Active Challenges), Women/Men split bar, 14-day signups chart (clean SVG bar chart).
    2. **Users**: Live search + style filter, table with stats, quick buttons for **Suspend/Unsuspend**, **Reset Password**, and **Delete** (with confirmation modal).
    3. **Challenges**: Active & Completed challenges cards with expandable live leaderboards and podium badges.
    4. **Broadcast Push**: Compose notification targeting All / Women / Men / specific user + recent broadcast history log.

- [ ] **Step 3: Commit**
  ```bash
  git add server/daymark/api/ server/daymark/admin/
  git commit -m "feat(admin): add admin API endpoints and connected web admin dashboard"
  ```

---

### Task 5: Deploy Backend & Admin Dashboard to `modali.powerpme.com/daymark/` & Run Automated Live E2E Tests

**Files:**
- Create: `server/daymark/tests/api_e2e_test.py`
- Create: `server/daymark/DEPLOY.md`

**Interfaces:**
- Consumes: All endpoints from Tasks 1–4 deployed live to `http://modali.powerpme.com/daymark/`
- Produces: Live verified production API & Admin Dashboard on `http://modali.powerpme.com/daymark/api/` and `http://modali.powerpme.com/daymark/admin/`, plus reusable `api_e2e_test.py`

- [ ] **Step 1: Write `server/daymark/tests/api_e2e_test.py`**
  Test cases asserting:
  1. `test_health_ok` (`GET /api/health` returns `200` + `db: "ok"`)
  2. `test_auth_register_login_profile_setup` (register 3 test users, complete profiles with `FEMALE`/`MALE`, verify unique `@username` rejection)
  3. `test_sync_strips_notes_and_defaults_private` (push habit + log containing `"note": "TOP_SECRET"`; pull back & verify `"TOP_SECRET"` is absent)
  4. `test_friends_and_per_friend_privacy_isolation` (User A friends User B and User C; enables Habit 1 for B only; verify B sees Habit 1 without notes, C does NOT see Habit 1; unfriend B and verify B immediately gets `403`)
  5. `test_challenge_all_types_speed_points_and_uncheck` (User A creates `COUNT` challenge + `TICK` challenge, invites B & C; B & C accept; verify freeze returns `400 FREEZE_NOT_ALLOWED`; verify yesterday returns `400 TODAY_ONLY`; A finishes 1st → 10 pts, B finishes 2nd → 7 pts, C finishes 3rd → 5 pts; A unchecks → B promotes to 1st (10 pts), C promotes to 2nd (7 pts), A has 0 pts)
  6. `test_concurrent_challenge_checkins_no_duplicate_rank_1` (fire simultaneous check-in requests for 2 users using `concurrent.futures.ThreadPoolExecutor`; assert ranks are `{1, 2}` and points are `{10, 7}`)
  7. `test_admin_dashboard_and_suspended_token_rejection` (admin login, fetch overview & users, verify zero `"TOP_SECRET"` note leakage, suspend User C, assert User C's existing JWT immediately gets `403 ACCOUNT_SUSPENDED`, reset User B password & verify login, clean up test users at end)

- [ ] **Step 2: Deploy `server/daymark/` to `/daymark/` on `modali.powerpme.com` and apply `schema.sql` to `modalidb`**
  - Upload files strictly inside `/daymark/` via FTP/SFTP (leaving root of `modali.powerpme.com` untouched).
  - Create server-side `/daymark/.env` directly on the server (never committed to git) with `modalidb` credentials, strong random `JWT_SECRET`, and initial admin credentials.
  - Run a one-time server bootstrap (or phpMyAdmin/PHP migration runner that self-deletes or requires admin secret) to execute `schema.sql` on `modalidb`.

- [ ] **Step 3: Run live E2E test suite against `http://modali.powerpme.com/daymark/api`**
  Run: `python server/daymark/tests/api_e2e_test.py --base-url http://modali.powerpme.com/daymark/api`
  Expected: All 7 test suites PASS with exit code `0`, and test users cleaned up afterward.

- [ ] **Step 4: Write `server/daymark/DEPLOY.md` (documenting FCM `service-account.json` & Google Sign-In client ID setup) and commit**
  ```bash
  git add server/daymark/tests/api_e2e_test.py server/daymark/DEPLOY.md
  git commit -m "test(backend): add live E2E API test suite and deployment guide"
  ```

---

### Task 6: Android Data Layer, Room v2→v3 Migration, Auth Session & Sync Engine

**Files:**
- Modify: `gradle/libs.versions.toml`
- Modify: `app/build.gradle.kts`
- Create: `app/src/main/res/xml/network_security_config.xml`
- Modify: `app/src/main/AndroidManifest.xml`
- Modify: `app/src/main/java/com/daymark/app/data/model/HabitEnums.kt`
- Modify: `app/src/main/java/com/daymark/app/data/model/HabitEntities.kt`
- Modify: `app/src/main/java/com/daymark/app/data/db/DayMarkDatabase.kt`
- Modify: `app/src/main/java/com/daymark/app/data/db/DayMarkDao.kt`
- Modify: `app/src/main/java/com/daymark/app/data/prefs/UserPreferences.kt`
- Create: `app/src/main/java/com/daymark/app/data/remote/AuthSessionStore.kt`
- Create: `app/src/main/java/com/daymark/app/data/remote/ApiModels.kt`
- Create: `app/src/main/java/com/daymark/app/data/remote/DayMarkApiClient.kt`
- Create: `app/src/main/java/com/daymark/app/domain/SyncManager.kt`
- Create: `app/src/test/java/com/daymark/app/SocialAndNotificationsUnitTest.kt`

**Interfaces:**
- Consumes: Live API from Tasks 1–4 (`BuildConfig.API_BASE_URL = "http://modali.powerpme.com/daymark/api"`)
- Produces:
  - `enum class NotificationStyle { FEMALE, MALE }`
  - `HabitEntity` columns: `clientUuid: String`, `updatedAtMillis: Long` (via `MIGRATION_2_3`)
  - `AuthSessionStore` with `sessionFlow: Flow<AuthSession?>`, `saveSession(...)`, `updateUser(...)`, `clearSession()`
  - `DayMarkApiClient` methods for Auth, Profile, Sync, Friends, Privacy, and Challenges
  - `SyncManager.syncNow(context): Result<Unit>` (pushes local habits & logs without `note`, pulls remote habits & logs, preserves existing local notes)

- [ ] **Step 1: Write unit test in `SocialAndNotificationsUnitTest.kt` asserting `SyncLogPayload` never serializes any `note` field**
  Run: `./gradlew testDebugUnitTest --tests "com.daymark.app.SocialAndNotificationsUnitTest"`
  Expected: FAIL (`SyncLogPayload` not found).

- [ ] **Step 2: Add dependencies (`okhttp`, `credentials`, `credentials-play-services-auth`, `googleid`, `firebase-messaging`), `network_security_config.xml`, and `BuildConfig.API_BASE_URL`**
  Apply `com.google.gms.google-services` conditionally in `app/build.gradle.kts` (`if (file("google-services.json").exists()) apply(plugin = ...)`) so Gradle builds cleanly both before and after `google-services.json` is added!

- [ ] **Step 3: Add `NotificationStyle`, Room `MIGRATION_2_3`, `UserPreferences.notificationStyle`, `AuthSessionStore`, `ApiModels`, `DayMarkApiClient`, and `SyncManager`**
  - `MIGRATION_2_3` adds `clientUuid TEXT NOT NULL DEFAULT ''` and `updatedAtMillis INTEGER NOT NULL DEFAULT 0` to `habits`, backfilling non-empty deterministic UUIDs for existing rows so offline users keep all existing habits & notes.
  - `SyncManager` merges remote logs into Room by preserving any existing local `HabitLogEntity.note`.

- [ ] **Step 4: Run unit tests & debug compile**
  Run: `./gradlew testDebugUnitTest`
  Expected: PASS.

- [ ] **Step 5: Commit**
  ```bash
  git add gradle/ app/
  git commit -m "feat(android): add Room v3 migration, auth session store, API client, and note-safe sync manager"
  ```

---

### Task 7: Android Gendered Notification Engine (Personal Reminders + Streak Saver + FCM)

**Files:**
- Create: `app/src/main/java/com/daymark/app/reminders/GenderedNotificationCopy.kt`
- Modify: `app/src/main/java/com/daymark/app/reminders/HabitReminderWorker.kt`
- Create: `app/src/main/java/com/daymark/app/reminders/DayMarkFirebaseMessagingService.kt`
- Modify: `app/src/main/AndroidManifest.xml`
- Modify: `app/src/test/java/com/daymark/app/SocialAndNotificationsUnitTest.kt`

**Interfaces:**
- Consumes: `NotificationStyle`, `UserPreferences`, `AuthSessionStore`, `DayMarkApiClient`
- Produces:
  - `GenderedNotificationCopy.buildHabitReminder(style: NotificationStyle, habitTitle: String, timeStr: String, cueSuffix: String, offsetMinutes: Int, seed: Long): Pair<String, String>`
  - `GenderedNotificationCopy.buildStreakSaver(style: NotificationStyle, dueTodayTitles: List<String>, atRiskTitles: List<String>, seed: Long): Pair<String, String>`
  - `DayMarkFirebaseMessagingService` handling `onNewToken` (uploads to `/api/profile/device-token`) and `onMessageReceived` (posts high-priority social/challenge/admin notifications on dedicated channel `daymark_social_v1`).

- [ ] **Step 1: Write failing unit tests in `SocialAndNotificationsUnitTest.kt`**
  Assert:
  - `FEMALE` reminder copy at `-60`, `0`, `+15`, and Streak Saver contains encouraging tone & emojis and never contains `"bastard"`.
  - `MALE` reminder copy at `-60`, `0`, `+15`, and Streak Saver uses tough-love competitive tone distinct from `FEMALE`.
  - Both include `habitTitle`.

- [ ] **Step 2: Run unit tests to confirm failure**
  Run: `./gradlew testDebugUnitTest --tests "com.daymark.app.SocialAndNotificationsUnitTest"`
  Expected: FAIL.

- [ ] **Step 3: Implement `GenderedNotificationCopy.kt`, update `HabitReminderWorker.kt`, and add `DayMarkFirebaseMessagingService.kt`**
  - Update `ReminderCascadeEngine.buildNotificationCopy(habit, offsetMinutes, style)` and `HabitReminderScheduler.postHabitNotification` / `postStreakSaverNotification` to read `settings.notificationStyle` from `UserPreferences`.
  - Register `DayMarkFirebaseMessagingService` in `AndroidManifest.xml`.

- [ ] **Step 4: Run unit tests**
  Run: `./gradlew testDebugUnitTest`
  Expected: PASS (both `DayMarkCoreUnitTest` and `SocialAndNotificationsUnitTest`).

- [ ] **Step 5: Commit**
  ```bash
  git add app/
  git commit -m "feat(android): apply Women/Men notification personas to all reminders and add FCM service"
  ```

---

### Task 8: Android Required Auth Gate, Google + Email/Password Login & Profile Setup UI

**Files:**
- Create: `app/src/main/java/com/daymark/app/ui/screens/AuthScreen.kt`
- Create: `app/src/main/java/com/daymark/app/ui/screens/ProfileSetupScreen.kt`
- Modify: `app/src/main/java/com/daymark/app/ui/DayMarkViewModel.kt`
- Modify: `app/src/main/java/com/daymark/app/ui/DayMarkApp.kt`
- Modify: `app/src/main/java/com/daymark/app/ui/screens/SettingsScreens.kt`

**Interfaces:**
- Consumes: `AuthSessionStore`, `DayMarkApiClient`, `SyncManager`, `UserPreferences`
- Produces:
  - `AuthUiState` in `DayMarkViewModel` (`Loading`, `Unauthenticated`, `NeedsProfileSetup`, `Authenticated(user)`, `Suspended`)
  - ViewModel actions: `loginWithEmail`, `registerWithEmail`, `loginWithGoogleIdToken`, `completeProfileSetup`, `updateNotificationStyle`, `logout`

- [ ] **Step 1: Build `AuthScreen.kt` and `ProfileSetupScreen.kt`**
  - `AuthScreen`: Sleek DayMark dark UI with Login / Create Account toggle, Email + Password inputs, **Continue with Google** button (using AndroidX Credential Manager `GetGoogleIdOption`), inline validation, and clear error banner.
  - `ProfileSetupScreen`: Display Name, `@username` input (live format validation), visual **Women (Warm & Encouraging ✨)** vs **Men (Tough-Love Banter 🔥)** persona picker cards with live notification previews.

- [ ] **Step 2: Wire auth gate into `DayMarkViewModel.kt`, `DayMarkApp.kt`, and `SettingsScreens.kt`**
  - Unauthenticated users cannot enter the main app until signed in; after login/profile setup, trigger `SyncManager.syncNow()` (uploading existing local habits cleanly) and register FCM token.
  - Add Account & Notification Style section inside `SettingsScreens.kt` (view `@username`, copy Friend Code, switch Women/Men notification style synced to server + DataStore, Sign Out).

- [ ] **Step 3: Verify build & tests**
  Run: `./gradlew testDebugUnitTest compileDebugKotlin`
  Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Commit**
  ```bash
  git add app/
  git commit -m "feat(android): add required Google/Email auth gate, profile setup, and account settings"
  ```

---

### Task 9: Android Friends, Per-Friend Privacy & Invite Deep-Link UI

**Files:**
- Create: `app/src/main/java/com/daymark/app/ui/screens/FriendsScreen.kt`
- Create: `app/src/main/java/com/daymark/app/ui/screens/FriendProfileScreen.kt`
- Modify: `app/src/main/java/com/daymark/app/MainActivity.kt`
- Modify: `app/src/main/java/com/daymark/app/ui/DayMarkViewModel.kt`
- Modify: `app/src/main/java/com/daymark/app/ui/DayMarkApp.kt`

**Interfaces:**
- Consumes: `DayMarkApiClient` friends & privacy endpoints
- Produces:
  - Bottom nav tab **Friends** in `DayMarkApp`
  - Routes: `ScreenRoute.FriendProfile(friendUserId: Int)`
  - Deep-link intent handling for `http://modali.powerpme.com/daymark/invite/{code}` opening the Add Friend confirmation dialog automatically.

- [ ] **Step 1: Build `FriendsScreen.kt`**
  - Shareable Invite Card showing user's Friend Code + 1-tap Share Invite Link (`http://modali.powerpme.com/daymark/invite/<code>`).
  - Search bar (`@username` or Friend Code) with Add Friend button.
  - Incoming Requests section (Accept / Decline) and Accepted Friends list (with quick Privacy shield icon and tap to view profile).

- [ ] **Step 2: Build `FriendProfileScreen.kt` (Shared Habits + Per-Friend Privacy Sheet)**
  - Displays the friend's shared habits with streak counters, completion rate, and recent completion heatmap/calendar (**never any daily notes**).
  - Per-Friend Privacy modal/section listing your own habits with individual switches + **Share All / Hide All** buttons, plus Unfriend option.

- [ ] **Step 3: Wire Friends state/actions, bottom nav, and invite deep-link in `MainActivity.kt`, `DayMarkViewModel.kt`, `DayMarkApp.kt`**
  Run: `./gradlew testDebugUnitTest compileDebugKotlin`
  Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Commit**
  ```bash
  git add app/
  git commit -m "feat(android): add Friends screen, per-friend habit privacy controls, and invite links"
  ```

---

### Task 10: Android Challenge Habits (All Tracking Types) & Live Leaderboard UI + Final Verification

**Files:**
- Create: `app/src/main/java/com/daymark/app/ui/screens/ChallengesScreen.kt`
- Create: `app/src/main/java/com/daymark/app/ui/screens/CreateChallengeScreen.kt`
- Create: `app/src/main/java/com/daymark/app/ui/screens/ChallengeDetailScreen.kt`
- Modify: `app/src/main/java/com/daymark/app/ui/DayMarkViewModel.kt`
- Modify: `app/src/main/java/com/daymark/app/ui/DayMarkApp.kt`

**Interfaces:**
- Consumes: `DayMarkApiClient` challenge endpoints, existing DayMark icon/color pickers & `HabitEnums`
- Produces:
  - Bottom nav tab **Challenges** in `DayMarkApp`
  - Routes: `ScreenRoute.CreateChallenge`, `ScreenRoute.ChallengeDetail(challengeId: Int)`

- [ ] **Step 1: Build `ChallengesScreen.kt` and `CreateChallengeScreen.kt`**
  - `ChallengesScreen`: Pending Challenge Invites (Accept/Decline), Active Challenges (showing current rank, points, today's completion button, "No Freezes" badge), Completed Challenges (showing Winner crown).
  - `CreateChallengeScreen`: Title, icon, color, `BUILD`/`QUIT` selector, **all 4 tracking types** (`TICK`, `COUNT` + target/unit, `TIMER` + target minutes, `CHECKLIST` + items), schedule frequency, **Ongoing vs Fixed Duration** (7 / 14 / 30 / custom days), and multi-select Friend invite list.

- [ ] **Step 2: Build `ChallengeDetailScreen.kt` (Live Leaderboard + Today's Check-In)**
  - Top-3 animated podium (Gold 1st / Silver 2nd / Bronze 3rd with Winner crown if completed).
  - Interactive **Today's Check-In Card** matching the challenge's tracking type (`TICK` toggle, `COUNT` +/- stepper, `TIMER` countdown/complete button, `CHECKLIST` checkboxes) — **online only, today only, no Streak Freeze button**.
  - **Today's Race** list showing exact check-in order & points earned today (`1st +10`, `2nd +7`, `3rd +5`, `4th+ +2`) plus who hasn't finished yet.
  - Full Ranked Leaderboard table (rank, name, total points, challenge streak) with pull-to-refresh.

- [ ] **Step 3: Wire into `DayMarkViewModel.kt` and `DayMarkApp.kt` and run full verification**
  Run:
  ```bash
  ./gradlew testDebugUnitTest assembleDebug
  ```
  Expected: All unit tests PASS and `app/build/outputs/apk/debug/app-debug.apk` builds cleanly with exit code `0`.

- [ ] **Step 4: Commit**
  ```bash
  git add app/
  git commit -m "feat(android): add multi-type Challenge Habits, today-only check-in, and live leaderboard UI"
  ```
