# DayMark — $0 Automated Marketing & Growth Roadmap (0 → 1,000 Users)

**Goal:** Reach **1,000 active users** with **$0 ad spend** (no paid ads, no $25 Play Store fee required yet).  
**Core Formula:** `~250 users` from free organic channels (Shorts/Reels, SEO, Reddit, free APK stores) × `3 friends each` via viral Challenge Invite links = **1,000 users**.  
**Approach:** We execute **Steps 1 → 10 one at a time**, verifying and shipping each step before moving to the next.

> **Legend:** `[ ]` Pending · `[~]` In Progress · `[x]` Done

---

## Option 1 — Fix Leaks, Viral Loop & Tracking (100% Automated by Code)

### [x] Step 1 — Fix the Repeating Walkthrough / Tutorial Bug
- **Why:** Users who already finished onboarding occasionally see the tutorial again on cold start because `DayMarkUiState` emits default `hasCompletedWalkthrough = false` before DataStore finishes loading. Fixing Day 1 UX friction prevents early uninstalls.
- **What we'll do:**
  - Add `isSettingsLoaded: Boolean = false` to `DayMarkUiState` (`DayMarkViewModel.kt`), set to `true` only once `prefs.settingsFlow` emits.
  - Gate the Walkthrough `LaunchedEffect` in `DayMarkApp.kt` on `uiState.isSettingsLoaded`.
  - Add a unit test if applicable, rebuild, and verify.
- **Done when:** Returning users never see the Walkthrough on startup, even on slow cold starts.

### [x] Step 2 — Add Install & Referral Tracking (`?ref=`) to Website & Admin
- **Why:** You can't scale what you can't measure. We need to know which video, Reddit post, SEO page, or friend invite actually drives APK downloads.
- **What we'll do:**
  - Create a lightweight `dm_download_events` table in `modalidb` (logs timestamp, `?ref=` source tag, optional user-agent family — zero personal data).
  - Update `server/daymark/download.php` to record every APK download with its `?ref=` tag (passed through from landing pages and invite links).
  - Add a **Downloads & Sources** card to the Admin Dashboard (`server/daymark/admin/`) showing total downloads and top sources (last 7d / 30d).
- **Done when:** Clicking `download.php?ref=test` logs cleanly and shows up inside the Admin Dashboard.

### [x] Step 3 — Build Viral Challenge Invite Links (`/daymark/c/<code>`)
- **Why:** Challenge apps grow through group chats. Right now invite links only add a friend; a direct **Challenge Invite link** turns every active user into a recruiter for 3–5 friends.
- **What we'll do:**
  - Add `invite_code` column to `dm_challenges` and generate a unique short code per challenge.
  - Add API endpoints to preview a public challenge invite card (`GET /challenges/invite/{code}`) and join after install/login (`POST /challenges/invite/{code}/join`).
  - Create `server/daymark/challenge/index.php` + `.htaccess` rewrite for `/daymark/c/<code>` with **rich Open Graph / WhatsApp / Discord preview tags** (*"X challenged you to 14-Day Wake Up Before 7 — beat them on the podium"*) and a tracked download button (`?ref=challenge_invite`).
  - Handle the deep link inside Android (`MainActivity.kt` / `DayMarkViewModel.kt`) so new users land straight on the challenge invite after signing up.
  - Add a **"Share Invite Link"** button on `ChallengeDetailScreen.kt`.
- **Done when:** Sharing a challenge link in WhatsApp/Discord shows a sharp preview card, opens/downloads DayMark, and joins the friend automatically.

### [x] Step 4 — Watermark Share Cards, Milestone Prompts & Visible Roadmap/Feedback
- **Why:** Every Instagram Story or group-chat screenshot of a streak, podium, or Wrapped review becomes a free ad. Making Feedback & Roadmap impossible to miss turns early users into co-builders who stay loyal and tell friends.
- **What we'll do:**
  - Update `ShareProgressScreen.kt` and `WrappedReviewScreen.kt` to include a clean, subtle DayMark badge + short URL (`modali.powerpme.com/daymark`) on exported PNGs.
  - Add a subtle, non-annoying **"Challenge a friend"** / **"Share your win"** prompt when a user hits a 3-day, 7-day, or 30-day streak.
  - **Surface Feedback & Public Roadmap clearly across the app:**
    - Add a compact, dismissible **"Vote on what we build next"** banner/chip on the Home / Challenges screen (auto-hides after user taps or dismisses; reappears only when a new roadmap item is published).
    - Add a quick **lightbulb / Feedback & Roadmap** icon button in the top header (or top of Settings with a badge showing new/unvoted roadmap items).
    - Add a brief "Help shape DayMark" callout in the Walkthrough's final step pointing straight to the Roadmap.
    - Add a **Roadmap & Ideas** link on the main website (`modali.powerpme.com/daymark/`) so web visitors see the app is actively built with the community.
  - Release `DayMark v1.4.1` (or `v1.5.0`) via GitHub Actions with Steps 1–4 included.
- **Done when:** Exported share/wrapped PNGs carry the clean DayMark watermark, Roadmap & Feedback is discoverable within 1 tap from the main UI (without spamming users), and the new APK is live on `download.php`.

---

## Option 2 — Free App Stores, Open Graph & Programmatic SEO

### [x] Step 5 — Upgrade Main Website Conversion & Social Previews
- **Why:** Visitors coming from TikTok, Reddit, or friend chats decide in 3 seconds whether to trust and download an APK.
- **What we'll do:**
  - Add full Open Graph + Twitter Card tags, structured JSON-LD (`SoftwareApplication`), `favicon`, and crisp preview image (`og-image.png`) to `server/daymark/index.html`.
  - Add a clear trust & install section (free forever, zero ads, private on-device notes, live version/size badge from `download.php?info=1`, and a simple 3-step "Install on Android" visual guide to reduce unknown-app drop-off).
  - Add `robots.txt` and `sitemap.xml`.
  - Deploy live to `modali.powerpme.com/daymark/`.
- **Done when:** Sharing `https://modali.powerpme.com/daymark/` on WhatsApp/Discord/X renders a clean rich card and `?ref=` tags propagate into every download button.

### [x] Step 6 — Build & Deploy 20+ Programmatic SEO Landing Pages
- **Why:** Capture people already searching Google for free habit trackers, friend accountability apps, and alternatives to paid subscriptions — free traffic that compounds every month.
- **What we'll do:**
  - Generate a clean, fast static HTML template matching DayMark's dark/gold design (`server/daymark/guides/` or `/features/`) targeting high-intent keywords:
    - Free habit tracker app with friends (no ads)
    - Habit tracker with leaderboard for Android
    - Free alternative to Habitica / HabitNow / Streaks / Loop
    - 30-day gym / reading / water / study / no-scrolling challenge with friends
    - Anti-cheat habit challenge tracker (scheduled check-in windows)
    - Habit tracker with private encrypted/on-device notes
  - Each page links to `download.php?ref=seo_<slug>` so the Admin Dashboard shows which keywords bring real downloads.
  - Regenerate `sitemap.xml` with all pages and submit to **Google Search Console** (free).
- **Done when:** All 20+ pages return `200 OK`, are listed in `sitemap.xml`, and track downloads by slug.

### [x] Step 7 — Free Android Store Submissions (No $25 Play Store Fee)
- **Why:** Downloading from a recognized free Android directory removes the "random website APK" fear and unlocks organic in-store search traffic for **$0**.
- **What we'll do:**
  - Prepare a complete store listing kit in `docs/store-listing/` (short/long descriptions, keywords, icon, feature banner, phone screenshots, changelog).
  - Generate required promotional graphics (banner + feature images).
  - Prepare submission instructions & checklists for:
    - **Uptodown** (free)
    - **APKPure** (free)
    - **Aptoide** (free)
    - **IzzyOnDroid / F-Droid** (free, open/transparent submission path)
- **Done when:** All listing assets/copy are ready in `docs/store-listing/` and submitted to the free stores.

---

## Option 3 — Automated Content Factory & Scaling to 1,000 Users

### [x] Step 8 — Set Up the Automated Content Factory (`/automation`)
- **Why:** Short-form video (TikTok, Instagram Reels, YouTube Shorts) is the fastest $0 channel to hit 500–1,000 users. One video at 50k views × 1–2% install rate = 500–1,000 installs.
- **What we'll do:**
  - Create `docs/marketing-content/` with a structured **21-day starter bank**:
    - 21 punchy 15–25s **Reels / TikTok / Shorts scripts** with exact hook, visuals, caption, and hashtags built around DayMark's viral angles:
      1. *"My friend kept cheating at 12:01 AM, so I locked check-ins until 6 AM."*
      2. *"Men vs. Women notification mode in my free habit app."*
      3. *"$0, zero ads, friend podium vs. $10/month habit apps."*
    - Generated carousel / post images where useful.
  - Set up a **weekly recurring automation** (using `/automation`) that delivers fresh scripts, hooks, and community post drafts based on your latest `?ref=` download winners.
- **Done when:** The 21-day starter pack exists and the recurring weekly content generator is active.

### [x] Step 9 — Community Seeding & Launch Kit (First 200–400 Users)
- **Why:** Real founder stories in focused communities bring high-retention early adopters and real screenshots for social proof.
- **What we'll do:**
  - Draft tailored, non-spammy launch posts + FAQ replies for:
    - `r/androidapps`, `r/getdisciplined`, `r/productivity`, `r/SideProject`, `r/selfimprovement`
    - Accountability / gym / study Discord servers
    - **Product Hunt** (free launch day)
  - Create unique tracked links (`?ref=reddit_androidapps`, `?ref=ph`, `?ref=discord_gym`, etc.) for every post.
  - Seed **5–10 real friend groups** into a 7-day challenge first so leaderboards feel alive and you have real clips to record.
- **Done when:** Launch drafts are ready in `docs/marketing-content/launch-kit.md` and the first posts/friend groups are live.

### [~] Step 10 — Public Community Challenges & Weekly Optimization Loop
- **Why:** Turn the flywheel to cross **1,000 users** by repeating what actually works.
- **What we'll do:**
  - Launch 2–3 recurring **public community challenges** (e.g., *"30-Day No Late Scrolling"*, *"14-Day 8 Glasses Water"*, *"21-Day Morning Walk"*) each with its own shareable `/daymark/c/<code>` link.
  - Review the Admin Dashboard's **Downloads & Sources (`?ref=`)** and **Telemetry (DAU/WAU/MAU)** weekly.
  - Double down on the top 2 video hooks, top 3 SEO keywords, and top community channel until we pass **1,000 users**.
- **Done when:** Dashboard shows **1,000+ registered users** and steady organic weekly growth.

---

## Tracking Table

| Metric | Start (Dec 2026) | Milestone 1 | Milestone 2 | Target |
| :--- | :---: | :---: | :---: | :---: |
| Registered Users | — | 100 | 400 | **1,000** |
| APK Downloads (tracked via `?ref=`) | — | 250 | 1,000 | **2,500+** |
| Active Friend Challenges | — | 15 | 60 | **150+** |
| SEO Pages Indexed | 1 | 10 | 20+ | **25+** |
| Free Stores Listed | 0 (GitHub only) | 2 | 4 | **4+** |
