#!/usr/bin/env python3
"""
Generates 22 high-intent SEO landing pages under server/daymark/guides/,
a Guides Hub (guides/index.html), and an updated sitemap.xml.
Each page links to /daymark/download?ref=seo_<slug> for Admin Dashboard tracking.
"""

import html
import os

BASE_URL = "https://modali.powerpme.com/daymark"
OUT_DIR = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "guides"))
SITEMAP_PATH = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "sitemap.xml"))
LASTMOD = "2026-12-20"

PAGES = [
    ("free-habit-tracker-with-friends", "Free Habit Tracker App With Friends (Android)", "Track daily habits and compete with friends in live speed-ranked challenges. 100% free, zero ads, and private on-device notes.",
     "Build habits together — without paying a subscription.",
     "Most habit trackers lock friend features behind a $10/month paywall. DayMark gives you unlimited friends, per-friend privacy controls, and daily speed-ranked Challenge Habits completely free.",
     ["Direct Challenge Invite links (/daymark/c/code) for WhatsApp & Discord groups", "Daily Speed Points: 1st = +10 pts, 2nd = +7, 3rd = +5, 4th+ = +2", "Per-friend privacy: choose habit-by-habit who sees what", "100% free & ad-free native Android app"]),
    ("habit-tracker-no-ads-no-subscription", "Free Habit Tracker With No Ads & No Subscription", "Looking for a clean Android habit tracker with zero ads and zero paywalls? DayMark is 100% free forever with heatmaps, widgets, and challenges.",
     "Zero ads. Zero paywalls. Every feature unlocked.",
     "Tired of downloading a 'free' habit tracker only to hit a paywall after 3 habits? DayMark unlocks unlimited habits, full-year heatmaps, 4 home screen widgets, focus timer, and social challenges for $0.",
     ["Unlimited Build & Quit habits with 4 tracking modes (Tick, Count, Timer, Checklist)", "No banner ads, no interstitial popups, no subscriptions", "Full-year 56-week scrollable heatmap grids included free", "Instant JSON/CSV/PDF backup export anytime"]),
    ("habit-tracker-with-leaderboard", "Android Habit Tracker With Live Friend Leaderboards", "Turn daily consistency into a friendly game. DayMark features daily speed-ranked leaderboards, top-3 podiums, and instant push nudges.",
     "A live podium that actually gets you off the couch.",
     "Knowing your friend just took 1st place on today's leaderboard beats any generic reminder. DayMark ranks check-ins by completion time each day with no streak freezes in challenges.",
     ["Live Top-3 Podium & Today's Speed Race order", "Instant push notifications when a friend beats you to check-in", "Scheduled check-in hours so nobody checks in at midnight", "Shareable Challenge Invite links for 1v1 or group battles"]),
    ("free-habitica-alternative", "Free Habitica Alternative for Android (Clean & Fast)", "Want social accountability without RPG clutter or paywalls? DayMark is a sleek, fast, ad-free Habitica alternative with real friend leaderboards.",
     "All the social accountability. None of the clutter.",
     "If you love competing with friends but want a modern, dark-mode native Android design instead of pixel RPG menus, DayMark keeps your day crisp and focused.",
     ["Fast native Jetpack Compose Android UI (zero lag)", "Real daily friend leaderboards & speed points instead of complex RPG stats", "4 Home Screen widgets + built-in Focus Timer", "100% free, zero ads, and private on-device notes"]),
    ("free-habitnow-alternative", "Free HabitNow Alternative With Friend Challenges", "DayMark brings full-year heatmaps, routines, timers, and widgets — plus live friend challenges that solo trackers don't have, all for $0.",
     "Everything you love about solo trackers, plus real friends.",
     "DayMark gives you Tick, Count, Timer, and Checklist habits, Morning/Evening routines, and full-year grids — then adds live speed-ranked friend challenges completely free.",
     ["Full-year sideways-scrollable heatmap grid with month labels", "Daily Routines runner & Pomodoro Focus Timer", "Live 1v1 and group friend challenges with leaderboards", "Zero premium tier — every widget and theme is free"]),
    ("free-streaks-alternative-android", "Best Free Streaks Alternative for Android", "Missing iOS Streaks on Android? DayMark delivers bold, minimalist habit tracking, full-year grids, and streak-saving reminders free on Android.",
     "Sleek, bold habit tracking built natively for Android.",
     "DayMark combines minimalist dark-and-gold aesthetics with powerful Android-native features like exact AlarmManager reminders, 4 home screen widgets, and friend challenges.",
     ["Customizable accent colors, dark/light themes & 3 dashboard layouts", "Streak Freezes for personal habits (disabled in challenges for fairness)", "Weekly & Monthly Wrapped Review shareable PNG cards", "100% free with built-in signed auto-updates"]),
    ("free-loop-habit-tracker-with-friends", "Like Loop Habit Tracker, But With Friend Challenges", "Love Loop's clean, ad-free philosophy but wish you could track with friends? DayMark stays 100% free and private while adding optional friend challenges.",
     "Privacy-first simplicity meets optional friend accountability.",
     "Every personal habit in DayMark starts private by default and daily notes never leave your phone — yet whenever you want extra fire, you can launch a challenge with friends in seconds.",
     ["Personal daily notes stay 100% on-device — never uploaded", "Per-friend visibility toggles for complete control", "Zero ads, zero tracking SDKs, instant local JSON backup", "Optional 1v1 & group challenges with live leaderboards"]),
    ("30-day-gym-challenge-with-friends", "30-Day Gym Challenge App With Friends (Free)", "Start a 30-day gym or workout challenge with your friends on Android. Track streaks, race for 1st place daily, and crown a winner at day 30.",
     "Stop skipping gym days — put your squad on a 30-day podium.",
     "Create a fixed 30-day workout challenge in DayMark, drop the invite link in your gym group chat, and watch who claims 1st place every day.",
     ["Fixed 7, 14, 30-day or custom-length challenges with automatic Winner crown", "Set check-in hours (e.g. from 06:00) so nobody cheats at midnight", "Instant banter push alerts when your friend finishes before you", "Track sets/reps with Count mode or workouts with Tick/Timer mode"]),
    ("30-day-reading-challenge-app", "30-Day Reading Habit Challenge App for Android", "Track pages read every day, run a 30-day reading challenge with friends, and visualize your full-year reading heatmap on Android.",
     "Read 20 pages a day — and actually finish your books.",
     "Use DayMark's Count mode (e.g. 20 pages/day) or Focus Timer mode (30 min/day) to build a rock-solid reading habit alone or in a book-club challenge.",
     ["Count mode tracks exact pages with server-verified challenge targets", "Built-in Focus Timer keeps your phone quiet while you read", "Full-year reading heatmap fills up square-by-square", "Share clean Weekly & Monthly Progress PNG cards"]),
    ("drink-water-challenge-with-friends", "Daily Water Tracker & Hydration Challenge App", "Count your 8 glasses of water daily and challenge friends to stay hydrated. Free Android habit tracker with escalating reminders.",
     "Hit 8 glasses a day without forgetting.",
     "DayMark's Count mode makes logging every glass effortless, while smart reminders and friend challenges turn hydration into an automatic daily win.",
     ["One-tap +1 glass counter right on the Home screen & widget", "Escalating reminders so you don't forget all afternoon", "Compete with friends on a daily 8-glass challenge leaderboard", "100% free and ad-free"]),
    ("wake-up-early-challenge-app", "Wake Up Early Challenge App With Anti-Cheat Hours", "Run a 6 AM wake-up challenge with friends. DayMark lets you set exact check-in windows so nobody can check in at 12:01 AM before going to sleep.",
     "The wake-up challenge nobody can cheat at midnight.",
     "Most challenge apps let night owls tap 'Done' at 12:01 AM. DayMark lets creators lock check-ins to custom hours (like 05:30–08:00) so every check-in is legit.",
     ["Custom check-in windows (e.g. 05:30–08:00) enforced server-side", "1st person awake claims +10 Speed Points on the daily podium", "Instant push notifications wake up late friends", "Creator can adjust hours or extend the challenge anytime"]),
    ("no-scrolling-challenge-app", "Quit Doomscrolling & Phone Addiction Challenge App", "Break late-night phone scrolling with Quit Habits and friend challenges. Track clean days and hold each other accountable on Android.",
     "Take back your evenings from endless scrolling.",
     "DayMark supports dedicated Quit Habits alongside Build Habits, so you can track clean streaks, log triggers privately on-device, and challenge friends to stay off social feeds.",
     ["Dedicated Quit Habit mode with clean-day streak tracking", "Private trigger notes stay strictly on your phone", "Challenge friends to a 14-day or 30-day No-Scrolling race", "Biometric / PIN app lock included free"]),
    ("study-habit-tracker-for-students", "Free Study Habit Tracker & Focus Timer for Students", "Track study hours, run Pomodoro sessions, and compete with classmates in exam-prep challenges — 100% free for students on Android.",
     "Stay consistent through exam season with your study crew.",
     "Combine DayMark's built-in Focus Timer, Checklist habits (syllabus chapters), and classmate challenges to keep study momentum high every single day.",
     ["Built-in Focus Timer logs study minutes automatically", "Checklist mode breaks big study blocks into daily steps", "Create a study group challenge with one shareable link", "$0 forever — built for students with zero ads"]),
    ("accountability-partner-app-free", "Free Accountability Partner App for Android", "Pair up with an accountability partner, share only the specific habits you choose, and nudge each other daily — 100% free.",
     "Real accountability without oversharing your whole life.",
     "DayMark's per-friend privacy lets you share your Gym and Study habits with your accountability partner while keeping personal habits and daily notes completely private.",
     ["Per-friend habit visibility toggles (every habit starts private)", "1v1 speed-ranked Challenge Habits with live points", "Instant push alerts when your partner checks in first", "Zero ads and zero subscription fees"]),
    ("habit-tracker-with-private-notes", "Privacy-First Habit Tracker (On-Device Daily Notes)", "Your daily reflections belong to you. DayMark keeps personal habit notes strictly on your phone — never uploaded to any server.",
     "Cloud sync for streaks. Strictly local storage for your notes.",
     "Even when you sign in to sync habits or compete with friends, DayMark physically strips personal daily notes from cloud sync so your thoughts never leave your device.",
     ["Daily habit notes are stored 100% locally on your Android phone", "Biometric fingerprint & PIN App Lock included free", "One-tap local JSON backup & CSV/PDF export", "Zero ad SDKs or third-party data brokers"]),
    ("quit-bad-habits-tracker-android", "Free App to Quit Bad Habits & Track Clean Streaks", "Track clean days, break bad habits, and visualize your progress across a full year on Android — completely free and ad-free.",
     "See your clean streak grow square by square.",
     "DayMark's Quit Habit mode tracks clean days, lets you log private relapse triggers locally, and displays a full-year heatmap so one slip never erases how far you've come.",
     ["Dedicated Quit mode alongside Build habits", "Full-year 56-week heatmap shows long-term progress clearly", "Private on-device notes + PIN/Biometric lock", "Completely free — no paywall to track multiple habits"]),
    ("habit-tracker-with-home-screen-widgets", "Android Habit Tracker With 4 Free Home Screen Widgets", "Check off habits right from your Android home screen with 4 native widgets: Quick Toggle, Habit List, Streak Counter, and Month Grid.",
     "Check off your day without even opening the app.",
     "Most apps put home screen widgets behind a paid plan. DayMark includes 4 customizable Android widgets completely free out of the box.",
     ["4 native widgets: Single-Habit Toggle, Today's List, Streak Badge & Month Grid", "Per-habit widget picker right from your home screen", "Matches your dark/light theme and custom accent color", "Instant sync with the app and daily reminders"]),
    ("github-style-habit-heatmap-android", "Full-Year GitHub-Style Habit Heatmap App for Android", "Visualize your entire year in a sideways-scrollable 56-week contribution grid with month labels and year switching on Android.",
     "Your entire year of consistency in one satisfying grid.",
     "DayMark's Grid View shows 7-square week columns filling left-to-right across the whole year, with optional Jan–Dec month labels, a top-right year switcher, and a continuous 56-week option.",
     ["Sideways-scrollable full-year (Jan–Dec) or continuous 56-week grid", "Toggleable month labels above each 4-week block", "Top-right year switcher to revisit past years without losing streaks", "Export cinema-style Progress & Wrapped PNG cards"]),
    ("anti-cheat-habit-challenge-app", "Fair Habit Challenges With Scheduled Check-In Windows", "Run fair habit challenges where nobody can check in at 12:01 AM while others sleep. DayMark enforces custom check-in hours server-side.",
     "Fair challenges — no midnight check-ins, no streak freezes.",
     "Creators can set an opening time (e.g. 06:00) and optional closing time in the challenge timezone, and Streak Freezes are disabled in challenges so every point is earned honestly.",
     ["Server-enforced check-in hours (e.g. From 06:00 or 06:00–22:00)", "Server-verified targets for Count, Timer & Checklist challenges", "No Streak Freezes allowed in Challenge Habits", "Creator can edit title, hours & end date anytime"]),
    ("daily-routine-tracker-android-free", "Free Morning & Evening Routine Runner App for Android", "Group your habits into Morning, Afternoon, and Evening routines and run through them step-by-step with DayMark's built-in Routine Runner.",
     "Turn scattered habits into smooth daily routines.",
     "Assign habits to Morning, Afternoon, or Evening and tap Play to step through your routine smoothly — complete with built-in focus timers and satisfying check-offs.",
     ["Guided step-by-step Routine Runner for Morning, Afternoon & Evening", "Supports Tick, Count, Timer & Checklist habits in one flow", "Smart escalating reminders keep routines on schedule", "100% free & ad-free native Android app"]),
    ("couple-habit-tracker-app", "Free Habit Tracker & Friendly Challenges for Couples", "Build healthier routines together as a couple. Share selected habits, race on a 2-person podium, and get warm or playful push alerts.",
     "Grow together with a little friendly competition.",
     "DayMark lets couples pick their own notification tone (Warm & encouraging or Playful banter), share chosen habits, and run 1v1 challenges like morning walks or reading together.",
     ["Choice of Warm or Playful notification styles per person", "1v1 Challenge Habits with daily speed points & winner crown", "Share only the habits you want — personal notes stay local", "Completely free for both partners"]),
    ("habit-tracker-with-focus-timer", "Habit Tracker With Built-In Pomodoro Focus Timer (Free)", "Track deep work, study, or meditation habits with an integrated Focus Timer that automatically marks your habit complete when time is up.",
     "Focus first. Auto-complete your habit when the timer finishes.",
     "No need to juggle a separate Pomodoro app and habit tracker. DayMark's Timer tracking mode runs your focus session and logs your progress automatically.",
     ["Built-in Focus Timer tied directly to your habits & challenges", "Tracks total focus sessions in your Weekly & Monthly Wrapped review", "Works cleanly with Morning/Evening Routine Runner", "100% free with zero ads"]),
]

os.makedirs(OUT_DIR, exist_ok=True)


def render_page(idx, item):
    slug, title, desc, h1, intro, bullets = item
    related = [PAGES[(idx + 1) % len(PAGES)], PAGES[(idx + 2) % len(PAGES)], PAGES[(idx + 3) % len(PAGES)]]
    canonical = f"{BASE_URL}/guides/{slug}.html"
    dl_url = f"/daymark/download?ref=seo_{slug}"
    bullets_html = "\n".join(f"          <li>{html.escape(b)}</li>" for b in bullets)
    related_html = "\n".join(
        f'          <a class="rel-card" href="./{r[0]}.html"><strong>{html.escape(r[1])}</strong><span>Read guide &rarr;</span></a>'
        for r in related
    )
    e_title = html.escape(title)
    e_desc = html.escape(desc)
    e_h1 = html.escape(h1)
    e_intro = html.escape(intro)
    return f"""<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>{e_title} | DayMark</title>
  <meta name="description" content="{e_desc}" />
  <link rel="canonical" href="{canonical}" />
  <link rel="icon" type="image/svg+xml" href="../favicon.svg" />
  <meta name="theme-color" content="#ffd600" />
  <meta property="og:type" content="article" />
  <meta property="og:site_name" content="DayMark" />
  <meta property="og:title" content="{e_title}" />
  <meta property="og:description" content="{e_desc}" />
  <meta property="og:url" content="{canonical}" />
  <meta property="og:image" content="{BASE_URL}/og-image.png" />
  <meta name="twitter:card" content="summary_large_image" />
  <meta name="twitter:title" content="{e_title}" />
  <meta name="twitter:description" content="{e_desc}" />
  <meta name="twitter:image" content="{BASE_URL}/og-image.png" />
  <script type="application/ld+json">
  {{
    "@context": "https://schema.org",
    "@type": "SoftwareApplication",
    "name": "DayMark",
    "operatingSystem": "ANDROID",
    "applicationCategory": "HealthApplication",
    "url": "{BASE_URL}/",
    "downloadUrl": "{BASE_URL}/download?ref=seo_{slug}",
    "offers": {{ "@type": "Offer", "price": "0", "priceCurrency": "USD" }}
  }}
  </script>
  <style>
    body {{ margin:0; font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif; background:#07080c; color:#f4f5f8; line-height:1.6; }}
    .wrap {{ max-width:860px; margin:0 auto; padding:28px 20px 64px; }}
    .nav {{ display:flex; justify-content:space-between; align-items:center; padding-bottom:24px; border-bottom:1px solid #1e2230; margin-bottom:36px; }}
    .brand {{ color:#ffd600; font-weight:800; font-size:18px; text-decoration:none; letter-spacing:0.02em; }}
    .nav-dl {{ background:#ffd600; color:#07080c; font-weight:800; padding:9px 16px; border-radius:999px; text-decoration:none; font-size:13px; }}
    .pill {{ display:inline-block; background:rgba(255,214,0,0.14); color:#ffd600; border:1px solid rgba(255,214,0,0.35); padding:5px 12px; border-radius:999px; font-size:11px; font-weight:800; letter-spacing:0.08em; text-transform:uppercase; }}
    h1 {{ font-size:clamp(28px,5vw,44px); line-height:1.15; margin:16px 0 14px; }}
    .lead {{ font-size:17px; color:#adb5c9; margin:0 0 28px; }}
    .cta-box {{ background:linear-gradient(145deg,rgba(255,214,0,0.14),#121520 60%); border:1px solid rgba(255,214,0,0.35); border-radius:22px; padding:26px; margin:24px 0 34px; }}
    .btn-big {{ display:inline-block; background:#ffd600; color:#07080c; font-weight:800; padding:14px 24px; border-radius:14px; text-decoration:none; font-size:15px; }}
    .btn-sec {{ display:inline-block; margin-left:10px; background:#1b1f2e; color:#f4f5f8; border:1px solid #2e344b; font-weight:700; padding:14px 20px; border-radius:14px; text-decoration:none; font-size:14px; }}
    h2 {{ font-size:22px; margin:30px 0 12px; }}
    ul.feat {{ padding-left:20px; color:#d5dbe9; }}
    ul.feat li {{ margin:10px 0; }}
    .faq {{ background:#11141e; border:1px solid #222638; border-radius:16px; padding:18px 20px; margin:12px 0; }}
    .faq strong {{ display:block; margin-bottom:6px; color:#fff; }}
    .faq p {{ margin:0; color:#a6afc4; font-size:14px; }}
    .rel-grid {{ display:grid; grid-template-columns:repeat(auto-fit,minmax(220px,1fr)); gap:12px; margin-top:14px; }}
    .rel-card {{ display:block; background:#11141e; border:1px solid #222638; border-radius:14px; padding:16px; text-decoration:none; color:#f4f5f8; }}
    .rel-card:hover {{ border-color:#ffd600; }}
    .rel-card strong {{ display:block; font-size:14px; margin-bottom:6px; }}
    .rel-card span {{ color:#ffd600; font-size:12px; font-weight:700; }}
    footer {{ margin-top:48px; padding-top:20px; border-top:1px solid #1e2230; color:#868fa6; font-size:13px; display:flex; justify-content:space-between; flex-wrap:wrap; gap:12px; }}
    footer a {{ color:#ffd600; text-decoration:none; }}
  </style>
</head>
<body>
  <div class="wrap">
    <header class="nav">
      <a class="brand" href="../?ref=seo_{slug}">DayMark</a>
      <a class="nav-dl" href="{dl_url}">Download Free APK</a>
    </header>
    <main>
      <span class="pill">DayMark for Android · 100% Free &amp; Ad-Free</span>
      <h1>{e_h1}</h1>
      <p class="lead">{e_intro}</p>

      <div class="cta-box">
        <a class="btn-big" href="{dl_url}">⬇ Download DayMark Free (Android APK)</a>
        <a class="btn-sec" href="../?ref=seo_{slug}">Explore All Features</a>
        <p style="margin:14px 0 0;font-size:12px;color:#9aa3b8;">Signed official APK · Built-in auto-updater · Zero ads · Zero subscriptions</p>
      </div>

      <h2>Why DayMark Works for This</h2>
      <ul class="feat">
{bullets_html}
      </ul>

      <h2>Quick FAQ</h2>
      <div class="faq">
        <strong>Is DayMark really 100% free with no ads?</strong>
        <p>Yes — unlimited habits, 4 home screen widgets, full-year heatmaps, Focus Timer, and friend challenges are completely free with zero ads.</p>
      </div>
      <div class="faq">
        <strong>Are my personal habit notes private?</strong>
        <p>Yes. Daily personal notes stay strictly on your phone's local storage and are never uploaded to our servers. New habits start private by default.</p>
      </div>
      <div class="faq">
        <strong>How do friend challenges stay fair?</strong>
        <p>Streak Freezes are disabled in challenges, and creators can set custom check-in hours (like 06:00–22:00) so nobody checks in at midnight while friends sleep.</p>
      </div>

      <h2>More DayMark Guides</h2>
      <div class="rel-grid">
{related_html}
      </div>
    </main>
    <footer>
      <span>DayMark — Native Android Habit Tracker &amp; Social Challenges</span>
      <span><a href="./">All Guides</a> · <a href="../?ref=seo_{slug}">Home</a> · <a href="../legal/privacy.html">Privacy</a></span>
    </footer>
  </div>
</body>
</html>
"""


def main():
    for idx, item in enumerate(PAGES):
        path = os.path.join(OUT_DIR, f"{item[0]}.html")
        with open(path, "w", encoding="utf-8") as f:
            f.write(render_page(idx, item))

    # Guides Hub index.html
    cards = "\n".join(
        f'      <a class="card" href="./{p[0]}.html"><h3>{html.escape(p[1])}</h3><p>{html.escape(p[2])}</p><span>Read &rarr;</span></a>'
        for p in PAGES
    )
    hub = f"""<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>DayMark Guides — Free Habit Tracking &amp; Friend Challenges</title>
  <meta name="description" content="Explore 22 guides on building habits, running fair friend challenges, and using DayMark — the 100% free, ad-free Android habit tracker." />
  <link rel="canonical" href="{BASE_URL}/guides/" />
  <link rel="icon" type="image/svg+xml" href="../favicon.svg" />
  <meta property="og:title" content="DayMark Guides — Free Habit Tracking &amp; Friend Challenges" />
  <meta property="og:image" content="{BASE_URL}/og-image.png" />
  <style>
    body {{ margin:0; font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif; background:#07080c; color:#f4f5f8; }}
    .wrap {{ max-width:1040px; margin:0 auto; padding:28px 20px 64px; }}
    .nav {{ display:flex; justify-content:space-between; align-items:center; padding-bottom:20px; border-bottom:1px solid #1e2230; margin-bottom:32px; }}
    .brand {{ color:#ffd600; font-weight:800; font-size:18px; text-decoration:none; }}
    .nav-dl {{ background:#ffd600; color:#07080c; font-weight:800; padding:9px 16px; border-radius:999px; text-decoration:none; font-size:13px; }}
    h1 {{ font-size:36px; margin:0 0 10px; }}
    .sub {{ color:#9aa3b8; margin:0 0 28px; }}
    .grid {{ display:grid; grid-template-columns:repeat(auto-fill,minmax(290px,1fr)); gap:14px; }}
    .card {{ display:block; background:#11141e; border:1px solid #222638; border-radius:16px; padding:20px; text-decoration:none; color:#f4f5f8; }}
    .card:hover {{ border-color:#ffd600; }}
    .card h3 {{ margin:0 0 8px; font-size:16px; }}
    .card p {{ margin:0 0 12px; font-size:13px; color:#9aa3b8; line-height:1.5; }}
    .card span {{ color:#ffd600; font-size:12px; font-weight:800; }}
  </style>
</head>
<body>
  <div class="wrap">
    <header class="nav">
      <a class="brand" href="../?ref=seo_hub">DayMark</a>
      <a class="nav-dl" href="/daymark/download?ref=seo_hub">Download Free APK</a>
    </header>
    <h1>DayMark Guides &amp; Alternatives</h1>
    <p class="sub">Everything you can build with DayMark — the 100% free, ad-free Android habit tracker with live friend challenges.</p>
    <div class="grid">
{cards}
    </div>
  </div>
</body>
</html>
"""
    with open(os.path.join(OUT_DIR, "index.html"), "w", encoding="utf-8") as f:
        f.write(hub)

    # Regenerate sitemap.xml
    urls = [
        (f"{BASE_URL}/", "weekly", "1.0"),
        (f"{BASE_URL}/guides/", "weekly", "0.9"),
    ] + [(f"{BASE_URL}/guides/{p[0]}.html", "monthly", "0.8") for p in PAGES] + [
        (f"{BASE_URL}/legal/privacy.html", "monthly", "0.3"),
        (f"{BASE_URL}/legal/terms.html", "monthly", "0.3"),
    ]
    entries = "\n".join(
        f"  <url>\n    <loc>{u}</loc>\n    <lastmod>{LASTMOD}</lastmod>\n    <changefreq>{cf}</changefreq>\n    <priority>{pr}</priority>\n  </url>"
        for u, cf, pr in urls
    )
    sitemap = f'<?xml version="1.0" encoding="UTF-8"?>\n<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">\n{entries}\n</urlset>\n'
    with open(SITEMAP_PATH, "w", encoding="utf-8") as f:
        f.write(sitemap)

    print(f"Generated {len(PAGES)} SEO pages + guides/index.html + sitemap.xml ({len(urls)} total URLs)")


if __name__ == "__main__":
    main()
