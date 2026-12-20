# DayMark Backend & Admin Dashboard Deployment Guide

Everything for DayMark lives strictly under `https://modali.powerpme.com/daymark/` without touching the root of `modali.powerpme.com`.

## Endpoints
- **REST API:** `https://modali.powerpme.com/daymark/api/`
- **Admin Dashboard:** `https://modali.powerpme.com/daymark/admin/`
- **Friend Invite Pages:** `https://modali.powerpme.com/daymark/invite/<FRIEND_CODE>`

## Optional Setup for Google Sign-In & Push Notifications (FCM)
Email/Password auth, Friends, Per-Friend Privacy, Challenges, Leaderboards, and the Admin Dashboard work immediately out of the box.

To enable **1-Tap Google Sign-In** and **Real-Time Android Push Notifications (FCM)**:
1. Create a free Firebase project at [console.firebase.google.com](https://console.firebase.google.com) and register Android app `com.daymark.app`.
2. Download `google-services.json` and place it at `app/google-services.json` (gitignored), then rebuild the APK.
3. In Firebase Console → **Authentication → Sign-in method**, enable **Google** and copy the **Web Client ID** into:
   - Server `/daymark/.env`: `GOOGLE_WEB_CLIENT_ID=<your-web-client-id>`
   - Android `app/build.gradle.kts` (`GOOGLE_WEB_CLIENT_ID` BuildConfig or `local.properties`).
4. In Firebase Console → **Project Settings → Service Accounts**, click **Generate new private key** and upload that JSON file to `/daymark/secrets/firebase-service-account.json` on the server, then set in `/daymark/.env`:
   - `FCM_SERVICE_ACCOUNT_PATH=secrets/firebase-service-account.json`

## Database Migrations
For existing databases, run each migration file under `sql/migrations/` once (fresh installs using `sql/schema.sql` already include all columns):
```bash
mysql -u <DB_USER> -p <DB_NAME> < sql/migrations/2026-12-20-challenge-window-suspension.sql
```

## Security Note
Never commit `.env`, `secrets/`, or `google-services.json` to Git (all are listed in `.gitignore`).
