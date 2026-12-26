# DayMark Design System (`DESIGN.md`)

> Single source of truth for **DayMark Android (Jetpack Compose)** and **DayMark Web PWA (`server/daymark/app/`)**.

---

## 1. Aesthetic Point of View: *Precision Tactile Instrument*

DayMark feels like a flagship physical timepiece crossed with a calm modern studio instrument — never a cluttered productivity spreadsheet or generic purple-gradient AI template.

- **Signature Motif:** Luminous completion rings, 365-day kinetic heatmaps, subtle top-edge specular card lighting, and immediate spring-physics feedback (`<100ms` optimistic response).
- **Color Discipline:** 85% atmospheric neutral canvas & surfaces; 15% intentional habit color & signature gold accent (`#FFD600`) reserved strictly for progress, active selection, streaks, and primary CTAs.

---

## 2. Curated Studio Atmospheres (6 Themes — Android & Web Parity)

| Theme ID | Label | Canvas (`L0`) | Surface (`L1`) | Elevated (`L2`) | Hairline Border | Text Primary | Text Secondary |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `OBSIDIAN` | **Obsidian Gold** *(Default OLED)* | `#050507` | `#111216` | `#1B1D24` | `#252832` | `#F7F7FA` | `#9498A6` |
| `SWISS_PAPER` | **Swiss Paper** *(Warm Light)* | `#F6F4EF` | `#FFFFFF` | `#ECE9E1` | `#DDD9CE` | `#141413` | `#5F5D57` |
| `MIDNIGHT` | **Midnight Slate** | `#070B14` | `#101726` | `#1A2438` | `#26334D` | `#F4F7FF` | `#8FA0BD` |
| `FOREST` | **Forest Sanctuary** | `#06100C` | `#0E1C16` | `#172B22` | `#233E32` | `#F1FAF5` | `#89A89A` |
| `AMBER_NOIR` | **Warm Espresso** | `#0C0907` | `#17120E` | `#241C16` | `#342820` | `#FAF5F0` | `#A69688` |
| `MONOCHROME` | **Monochrome Pro** | `#000000` | `#0F0F0F` | `#1B1B1B` | `#282828` | `#FFFFFF` | `#8E8E93` |

*(Plus `SYSTEM` auto-switching between Obsidian Gold and Swiss Paper.)*

### Semantic Status Tokens
- **Accent Default:** `#FFD600` (user-customizable from 74 curated swatches + custom picker)
- **Freeze / Ice Shield:** `#4FC3F7`
- **Micro-Win / Compassionate Partial:** `#C0C8D8` (luminous silver-platinum ring)
- **Success / Completed:** Habit's own color (or `#4ADE80` for neutral global metrics)
- **Danger / Destructive:** `#F87171` (dark) / `#DC2626` (light)

---

## 3. Typography & Tabular Precision

- **Android:** Clean geometric sans hierarchy with negative display tracking (`-0.025em` to `-0.03em`) and mandatory `fontFeatureSettings = "tnum"` on every dynamic metric (`MetricNumberText`, streaks, scores, timers, dates).
- **Web PWA:** `"Plus Jakarta Sans", -apple-system, BlinkMacSystemFont, "SF Pro Display", "Segoe UI", sans-serif` + `"JetBrains Mono", ui-monospace, monospace` for tabular counters & shortcuts (`font-variant-numeric: tabular-nums`).

| Role | Size | Weight | Tracking | Line Height |
| :--- | :--- | :--- | :--- | :--- |
| Hero Metric | `36–44sp` | ExtraBold (800) | `-0.035em` | `1.05` |
| Screen Title | `26–28sp` | ExtraBold (800) | `-0.028em` | `1.18` |
| Card Title | `16–17sp` | Bold (700) | `-0.012em` | `1.25` |
| UI Body | `14–15sp` | Medium (500) | `0` | `1.4` |
| Metadata / Subtitle | `12–13sp` | Medium (500) | `0.005em` | `1.35` |
| Kicker / Badge | `10–11sp` | ExtraBold (800) | `+0.08em` | `1.2` |

---

## 4. Concentric Geometry & Elevation

- **Spacing Grid:** `4 / 8 / 12 / 16 / 20 / 24 dp/px`
- **Card Radius:** `22dp` outer card → `14dp` padding → `12dp` inner chips/wells; `24–28dp` floating dock & sheets.
- **Specular Border Rule:** Dark cards use a subtle vertical gradient border (`white @ 10%` top → `white @ 2.5%` bottom). When a habit is completed today, tint the card with a gentle radial/top-start aura (`habitColor @ 12%`) and border (`habitColor @ 36%`).

---

## 5. Motion Physics & Haptic Grammar

| Interaction | Motion Spec | Haptic |
| :--- | :--- | :--- |
| Card / Button Press | `scale 0.965f`, spring (`damping 0.72`, `stiffness Medium`) | None on down |
| Habit Check-In / Swipe Complete | `0.86 → 1.14 → 1.0` pulse + rolling odometer streak + localized sparkle | `LongPress` confirm |
| Tab / Filter / Date Selection | Sliding spring pill indicator (`damping 0.82`, `stiffness Medium`) | `TextHandleMove` tick |
| Micro-Win Log | Silver-ring sweep + gentle pulse | `TextHandleMove` tick |
| Screen Transition | Directional slide + subtle scale/fade (`220ms FastOutSlowIn`) | None |

---

## 6. Core Component Signatures

1. **Floating Glass Pill Dock (Android):** Hovering rounded capsule with animated sliding active pill, crisp labels, and expandable `+` speed-dial (New Habit, Templates, Start Routine, Focus Timer, Mood Check-in).
2. **Tactile Swipeable Habit Card:** Swipe right = quick complete (or +1 count); swipe left = quick Micro-Win / Focus / Note; tap check button = spring pulse + completion aura; tap any square on the 365-day heatmap = interactive date popover with 1-tap toggle!
3. **24-Hour Visual Day Timeline:** 4th Dashboard Layout plotting Morning / Afternoon / Evening habits chronologically with cue-stacking chains and live "Now" marker.
4. **Mastery & Identity Vault:** Sculpted polygonal badges (**Bronze 7d · Silver 21d · Gold 66d · Diamond 100d · Obsidian 365d**) paired with *"I am becoming..."* identity cards and a 6-axis Category Radar Chart.
5. **Foreground Focus Studio:** Persistent live notification + Pause/Resume/Stop + completion alert + offline synthesized ambient soundscapes (Rain, Brown Noise, Deep Drift, Warm Breeze).
6. **Web Command Center (`Ctrl+K`):** Instant fuzzy command palette, 6 synced studio themes, floating desktop Pomodoro bar, and tactile card depth.
