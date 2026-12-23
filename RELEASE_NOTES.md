## Two-Way Categories Sync & Web Habit Detail View
- **Two-Way Categories Sync (Android ↔ Server ↔ Web)**:
  - Added `dm_categories` table and `dm_habits.category_client_uuid` column (auto-upgraded idempotently via `SchemaUpgrader.php` and documented in `sql/migrations/2026-12-23-categories-sync.sql`).
  - Upgraded Android Room database `v3 -> v4` (`MIGRATION_3_4`) to preserve all existing local categories (like **Sports**!) and assign stable sync UUIDs.
  - Updated `SyncManager`, `SyncController`, `ApiModels`, `AuthSessionStore`, `HabitRepository`, and `DayMarkViewModel` for full two-way create/edit/delete/assignment sync of categories.
  - Added Android-style category filter chips, Settings → **Categories** manager, and a Category selector inside New/Edit Habit on the web app.
- **Press-Habit Inline Checklist View (Web)**:
  - Clicking any habit card now opens a **Habit Detail** view showing schedule, category badge, description, cue/trigger, streak stats, and inline interactive checklist items (with live progress bar & Check All / Uncheck All), inline count controls, timer/tick toggle, private note, edit, and archive.
  - Fixed web app versioning to `1.7.6` (`daymark-pwa-v8`).
