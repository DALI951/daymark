# DayMark Social, Challenge Habits, Gendered Notifications & Admin Dashboard — Design Document

**Date:** 2026-12-14  
**Status:** Approved  
**Project Size:** Full Project (4 integrated subsystems: Backend API + MySQL, Push Notifications + Notification Personas, Android App Social/Sync Upgrade, Web Admin Dashboard)

---

## 1. Intent & The Why

DayMark is currently a 100% offline-first native Android habit tracker (Kotlin, Jetpack Compose, Room, DataStore, exact AlarmManager reminders). After showing DayMark to a friend, the user wanted to turn DayMark into a social accountability and friendly competition app so friends can track habits together, see each other's progress selectively, race each other in daily Challenge Habits for points, receive motivating notifications tailored to their style (warm & encouraging for women; competitive tough-love banter for men), and let the app owner monitor users and activity from a connected Admin Dashboard.

---

## 2. Goals, Non-Goals & Anti-Goals

### Goals
- **Required Account & Sync:** Every user signs in on launch (Email/Password or Google Sign-In) and syncs their habits and logs to the server while keeping the local Room database as a fast offline cache.
- **Friend System with Granular Per-Friend Privacy:** Users add friends via invite link/code or `@username` search and choose, per individual friend, exactly which habits that friend can see.
- **Competitive Challenge Habits & Leaderboards:** Anyone can create a 1v1 or group Challenge Habit (ongoing or fixed-duration) where earlier daily check-ins earn more points (1st = 10, 2nd = 7, 3rd = 5, 4th+ = 2), with a live in-app leaderboard and winner podium.
- **Two Notification Personas Across Every Habit:** Women's style (warm, kind, emoji-rich motivation) and Men's style (competitive tough-love banter, e.g., calling out when a friend finishes first) applied to **all** habit notifications — both local personal reminders / Streak Saver and real-time friend/challenge push notifications.
- **Connected Admin Dashboard:** A web dashboard hosted alongside the API, locked behind admin login, showing user/habit/challenge metrics, user directory, challenge leaderboards, broadcast push notifications, and account suspension/removal.

### Non-Goals
- Direct chat/messaging or photo/media feeds between friends.
- Public global discovery feeds or strangers viewing your profile without being accepted friends.
- iOS app or web habit tracker (web is strictly for the Admin Dashboard and invite-link landing redirect).
- Paid subscriptions or monetization.

### Anti-Goals (Must Never Happen)
- **Leaking private daily notes:** Daily habit notes (`HabitLogEntity.note`) are strictly private to the owner. They must **never** be shared with friends, toggleable for sharing, or visible in the Admin Dashboard.
- **Exposing database credentials in the APK or Git:** Android clients must never connect directly to MySQL; all secrets live strictly in server-side `.env` / config files excluded from Git.
- **Streak Freeze abuse in challenges:** Streak Freezes must be completely disabled on Challenge Habits.
- **Duplicate 1st-place race conditions:** Two friends checking in at the exact same second must never both receive 1st-place points; ranking must be resolved atomically on the server.

---

## 3. Constraints

- **Existing Android Stack:** Kotlin, Jetpack Compose, Material 3, Room (`DayMarkDatabase`), DataStore (`UserPreferences`), exact `AlarmManager` cascade (`HabitReminderScheduler`), Glance Widgets, `compileSdk 35`, `minSdk 26`.
- **Hosting Environment (`modali.powerpme.com/daymark/`):** Connectivity testing confirmed `powerpme.com` runs **Apache** with MySQL (`modalidb`) bound to `localhost` (port 3306 is closed externally). Everything for DayMark must live strictly inside the `/daymark/` subfolder (`modali.powerpme.com/daymark/api/`, `/daymark/admin/`, `/daymark/invite/`) without modifying the root of `modali.powerpme.com`. If HTTPS is not enabled on `modali.powerpme.com`, Android's `network_security_config.xml` will explicitly permit cleartext only for `modali.powerpme.com` (preferring HTTPS if available).
- **Android Push Delivery:** Android requires **Firebase Cloud Messaging (FCM)** for reliable background push notifications; PHP will dispatch FCM messages using the FCM HTTP v1 API with a Firebase service account JSON stored securely on the server.
- **Credentials & Security:** Database and server credentials must never be committed to Git, baked into the APK, or written into docs — they live strictly in server-side gitignored `.env` files.
- **Existing Local Data Migration:** When an existing DayMark user updates to this version and signs in for the first time, their existing local Room habits and logs must be preserved and uploaded to their new account (never wiped).

---

## 4. Approaches Considered

| Approach | Summary | Trade-offs |
|---|---|---|
| **Option 1: Supabase + FCM + React Admin** | Managed Postgres + Auth + Realtime + Edge Functions + FCM. | Free tier and strong SQL RLS, but requires a new external database instead of the user's existing `powerpme.com` MySQL database. |
| **Option 2: All-in-One Firebase** | Firebase Auth + Firestore + Cloud Functions + FCM + Hosting. | Single console, but Cloud Functions require a Blaze billing card and Firestore is awkward for per-friend relational visibility joins and admin queries. |
| **Option 3: External Node.js + User's MySQL** | Node.js API hosted on Render/Railway connecting remotely to `modalidb`. | Ruled out by connectivity test: `powerpme.com` blocks external connections to MySQL port 3306. |
| **Option 4 (Chosen): PHP REST API + MySQL (`modalidb`) + Static Web Admin Dashboard on `powerpme.com` + FCM** | PHP 8 REST API hosted on `powerpme.com` Apache connecting to `localhost` MySQL (`modalidb`), serving a static Web Admin Dashboard from the same server, plus FCM for Android push. | Zero extra hosting cost, works natively on the user's Apache/MySQL server, keeps all data in `modalidb`, and gives full SQL transaction control for atomic 1st/2nd/3rd challenge ranking. |

**Picked by user:** **Option 4 (PHP REST API + MySQL `modalidb` + Static Web Admin Dashboard on `powerpme.com` + FCM)**.

---

## 5. Product & Feature Design

### 5.1 Accounts & Required Sign-In
- **Sign-In Gate:** Launching DayMark without an active session opens the Auth flow (**Email + Password** or **Google Sign-In**).
- **One-Time Profile Setup:** Right after first sign-up, the user sets:
  - Display name
  - Unique `@username` (validated server-side)
  - Notification Style / Gender (`FEMALE` = Warm & Encouraging, `MALE` = Competitive Tough-Love; changeable later in Settings)
- **Offline Cache & Sync:** Room remains the local source of truth for instant UI rendering and widgets. Mutations sync to the PHP API in the background (with retry on reconnect), and pull updates when opening the app or social tabs. On first sign-in after updating from an offline version, existing local habits/logs upload automatically.
- **Auth Tokens & Recovery:** Server issues signed JWT access tokens + refresh tokens (stored securely on Android via EncryptedSharedPreferences / Keystore). Google Sign-In verifies the Google ID token on the PHP server. *(Our call for v1: Email/Password signup skips email verification; password resets for Email/Password users are handled from the Admin Dashboard, while Google Sign-In users recover through Google.)*

### 5.2 Friends & Per-Friend Privacy
- **Adding Friends:**
  - Every user has a unique **Friend Code** and shareable **Invite Link** (e.g., `https://<domain>/invite/<code_or_username>`).
  - Users can also **search by `@username`**.
  - Sending a request notifies the recipient via FCM; friendship becomes active on accept. Users can unfriend or remove pending requests anytime.
- **Per-Friend Visibility Controls:**
  - Opening any friend's profile (or privacy settings for that friend) shows a list of the user's personal habits with an individual ON/OFF toggle per habit, plus a quick **Share All / Hide All** button.
  - **Default for new habits:** Private by default (not visible to friends until toggled on).
  - **What a friend sees for shared habits:** Habit title, icon/color, current & best streak, completion calendar/heatmap, and completion rate/record.
  - **What is NEVER shared:** Daily notes (`note`) are strictly private — *(our call: kept strictly local-only on-device in Room, never uploaded to the server, still preserved in local JSON Backup & Restore)* so they can never be exposed to friends or the Admin Dashboard.
  - **Challenge habits:** Always visible to all participants of that challenge.

### 5.3 Challenge Habits & Live Leaderboard
- **Creation & Membership:**
  - Any user can create a Challenge Habit using **any DayMark habit type (`BUILD` or `QUIT`) and any tracking type (`TICK`, `COUNT` with target & unit, `TIMER` with target minutes, or `CHECKLIST` with items)**, plus title, icon, color, schedule/frequency, and reminder time, and invite 1 or more friends (1v1 or group).
  - **Duration:** Creator chooses either **Ongoing** (continuous rolling points) or **Fixed Duration** (e.g., 7, 14, 30, or custom days with a start/end date and a final Winner).
  - Invited friends receive a push notification and can Accept or Decline. Accepted challenges appear in the user's habit list (badged as a Challenge) and in the Challenges tab.
- **No Streak Freezes:** Streak Freeze is disabled on all Challenge Habits (UI hides/disables the freeze action and backend rejects freeze attempts on challenge habits).
- **Daily Speed-Ranked Points (Atomic Server Calculation — Online & Today-Only):**
  - *(Our call for fairness:)* Challenge check-ins require an active network connection and are **today-only** (retroactive past-day edits are blocked in both UI and API) so nobody can backdate or spoof offline timestamps to steal 1st place.
  - Each challenge day (keyed by `epoch_day` in the challenge's reference timezone, defaulting to the creator's timezone at creation), the server records completion in a single MySQL `InnoDB` transaction (`SELECT ... FOR UPDATE` on the challenge row) the moment the participant completes the habit for today (single tap for `TICK`, reaching `targetCount` for `COUNT`, completing `timerTargetMinutes` for `TIMER`, or checking all items for `CHECKLIST`).
  - Rank order for that day awards:
    - **1st:** `10 pts`
    - **2nd:** `7 pts`
    - **3rd:** `5 pts`
    - **4th and beyond:** `2 pts`
  - **Unchecking:** If a user unchecks a challenge habit for today, their check-in record for that day is removed, their points for that day are deducted, and remaining participants' ranks/points for that day are recalculated cleanly by check-in timestamp.
- **In-App Leaderboard:**
  - Each Challenge Habit has a dedicated **Leaderboard** screen showing:
    - Top 3 podium (1st / 2nd / 3rd with total points and crown/winner badge when a timed challenge ends).
    - Full ranked list of all participants (total points, current challenge streak, today's status & check-in time/order).
    - "Today's Race" feed showing who finished 1st, 2nd, 3rd today and who hasn't checked in yet.

### 5.4 Two Notification Personas (Women vs. Men)
- Stored on the user's profile (`notification_style`: `FEMALE` or `MALE`), chosen at signup and editable in Settings.
- **Applies to EVERY habit notification:**
  1. **Local Personal Habit Reminders (`HabitReminderWorker` / `ReminderCascadeEngine`) & Evening Streak Saver:**
     - `FEMALE`: Warm, kind, supportive, emoji-rich copy across pre-reminders, exact time, overdue nudges, and Streak Saver (e.g., *"Hey love ✨ don't forget [Habit] today — you've got this! 💪🌸"*, *"Little gentle nudge 💕 [Habit] is still waiting for you!"*).
     - `MALE`: Tough-love, high-energy competitive banter across pre-reminders, exact time, overdue nudges, and Streak Saver (e.g., *"Get up and do [Habit] already 🔥 stop making excuses!"*, *"Still sitting there? [Habit] isn't going to check itself off 💀 move!"*).
  2. **Real-Time Social & Challenge Push Notifications (FCM from PHP server):**
     - Triggered when a friend completes a shared Challenge Habit before you, takes 1st place, invites you to a challenge, or sends a friend request.
     - `FEMALE` example: *"[Friend] just checked off [Habit]! 🌟 Join her and grab your points today ✨💪"*
     - `MALE` example: *"Wake up bastard, [Friend] already did [Habit] before you 💀 get up and do it now!"*
- Notification copy is generated from curated template pools per persona so notifications feel fresh rather than repeating one identical string every time.

### 5.5 Connected Web Admin Dashboard
- Hosted on `powerpme.com` (e.g., `/admin/`) as a clean single-page web app talking to `/api/admin/*` endpoints, protected by admin-only login (separate `is_admin` flag + strong password hash in `.env` / DB).
- **Overview Metrics:** Total users, daily active users (DAU), weekly active users (WAU), total habits, check-ins today, active challenges, and recent signups chart.
- **Users Directory:** Search/filter by `@username`, email, or notification style; view join date, last active timestamp, habit count, friend count, active challenges. **Private daily notes are never displayed or queried.**
- **Challenges Monitor:** View all active and finished challenges, member lists, and live leaderboards.
- **Admin Actions:**
  - **Broadcast Push Notification:** Send a custom title + message via FCM to All users, Women only, Men only, or a specific user.
  - **Account Moderation:** Suspend (block login/API access) or delete an abusive account.

---

## 6. High-Level Technical Architecture

### 6.1 MySQL Schema (`modalidb` — InnoDB, `utf8mb4`)
Core tables (builder refines indexes & columns):
- `users`: `id`, `email`, `password_hash`, `google_sub`, `username` (unique), `display_name`, `friend_code` (unique), `notification_style` (`FEMALE`/`MALE`), `is_admin`, `is_suspended`, `last_active_at`, `created_at`
- `device_tokens`: `id`, `user_id`, `fcm_token`, `updated_at`
- `friendships`: `id`, `requester_id`, `addressee_id`, `status` (`PENDING`/`ACCEPTED`), `created_at`, `updated_at`
- `habits`: `id` (UUID/server ID), `user_id`, `local_id`, `title`, `color_hex`, `icon_key`, `type`, `frequency_type`, `frequency_days_csv`, `target_days_per_period`, `period_unit`, `tracking_type`, `target_count`, `count_unit`, `is_archived`, `created_epoch_day`, `updated_at`
- `habit_logs`: `habit_id`, `user_id`, `epoch_day`, `completed_count`, `is_completed`, `is_frozen`, `updated_at` *(Note: `note` is intentionally NOT synced to friend-readable tables, or kept strictly local-only in Room so it can never leak)*
- `habit_friend_visibility`: `habit_id`, `owner_id`, `friend_id`, `can_view` (boolean)
- `challenges`: `id`, `creator_id`, `title`, `icon_key`, `color_hex`, `habit_type` (`BUILD`/`QUIT`), `tracking_type` (`TICK`/`COUNT`/`TIMER`/`CHECKLIST`), `target_count`, `count_unit`, `timer_target_minutes`, `checklist_items_json`, `frequency_type`, `frequency_days_csv`, `target_days_per_period`, `period_unit`, `duration_type` (`ONGOING`/`FIXED`), `start_epoch_day`, `end_epoch_day` (nullable), `timezone`, `status` (`ACTIVE`/`COMPLETED`), `created_at`
- `challenge_members`: `challenge_id`, `user_id`, `status` (`INVITED`/`ACCEPTED`/`DECLINED`), `total_points`, `joined_at`
- `challenge_checkins`: `challenge_id`, `user_id`, `epoch_day`, `completed_count`, `completed_checklist_json`, `timer_seconds_spent`, `is_completed`, `rank_order`, `points_awarded`, `checked_in_at`

### 6.2 PHP 8 REST API (`backend/` in repo, deployed to `modali.powerpme.com/daymark/api/`)
- Clean front-controller (`index.php` + scoped `.htaccess` inside `/daymark/`) using PDO prepared statements everywhere.
- Endpoints grouped into: `/daymark/api/auth/*`, `/daymark/api/profile/*`, `/daymark/api/sync/*`, `/daymark/api/friends/*`, `/daymark/api/challenges/*`, `/daymark/api/admin/*`, plus `/daymark/invite/<code>` landing page.
- Admin password reset endpoint under `/daymark/api/admin/users/:id/reset-password`.
- FCM HTTP v1 sender in PHP (uses `openssl_sign` with service account private key to mint a short-lived Google OAuth2 bearer token + `curl` to FCM v1 endpoint — zero heavy dependencies required).
- Config loaded from `.env` (gitignored) with `.env.example` committed.

### 6.3 Android App Changes (`app/`)
- Add networking (`OkHttp` / `Retrofit` or `Ktor` + existing `kotlinx.serialization`) and `firebase-messaging` + Google Credential Manager / Google Sign-In.
- Add `serverId` / sync metadata to `HabitEntity` and `HabitLogEntity` (Room migration, preserving all existing data).
- Add Auth screens (Login / Register / Google Sign-In / Profile Setup), **Friends** tab/screen (Friend list, Add Friend via code/link/search, Friend Profile with shared habits & streaks, Per-Friend Privacy toggles), and **Challenges** tab/screen (Create Challenge, Invites, Challenge Detail + Live Leaderboard).
- Update `ReminderCascadeEngine.buildNotificationCopy(...)` and `postStreakSaverNotification(...)` to branch on the user's `notificationStyle` (`FEMALE` vs `MALE`).
- Add `DayMarkFirebaseMessagingService` to register FCM tokens and render incoming friend/challenge/admin notifications.

### 6.4 Web Admin Dashboard (`admin/` in repo, deployed to `modali.powerpme.com/daymark/admin/`)
- Modern dark-themed responsive web app (matching DayMark's sleek dark + accent aesthetic) built as static assets (HTML/CSS/JS) served directly by Apache under `/daymark/admin/` on `modali.powerpme.com`.

---

## 7. What's Left to the Builder

- Exact REST JSON request/response payload schemas and JWT expiry/refresh intervals.
- Exact Room migration version bump and conflict-resolution details (last-write-wins by `updatedAtMillis` is fine).
- Exact curated copy pools for `FEMALE` and `MALE` notification styles across all reminder offsets and social events.
- Exact UI layout polish for Friends, Per-Friend Privacy, Challenge Leaderboard, and Admin Dashboard (matching DayMark's existing Material 3 dark theme).
- Exact deployment guide (`README` / setup steps) for uploading `backend/` + `admin/` to `powerpme.com`, running the SQL schema script in phpMyAdmin, and adding `google-services.json` for FCM.
