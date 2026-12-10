# 1% Better

**Become 1% better every single day.** A premium Android personal-growth app: habits, streaks,
XP and levels, curated daily challenges, a private journal with mood tracking, analytics,
optional friends and groups, and a freemium subscription. Built with Kotlin, Jetpack Compose,
Material 3, Hilt, Room, DataStore, WorkManager and Firebase.

> **Initial release is non-AI.** Recommendations, challenges, messages and insights are curated
> content or deterministic rules. AI can be added later behind `RecommendationEngine` and
> `InsightEngine` (see `core/domain/.../logic`) without changing screens or storage.

## Project layout

```
one-percent-better/
├── app/                      Android app (Compose UI, ViewModels, data layer, DI)
│   └── src/main/kotlin/com/onepercent/app/
│       ├── data/             Room, DataStore, repositories, sync, notifications, billing, social, export
│       ├── ui/               navigation, components, screens (one folder per feature)
│       └── di/               Hilt modules
├── core/domain/              Pure Kotlin business rules + curated content (JVM-tested, KMP-ready for iOS)
├── core/designsystem/        Theme, tokens, Inter typography, reusable Compose components
├── firebase/                 Firestore & Storage rules, indexes, Cloud Functions (TypeScript)
└── docs/                     PLAN.md (architecture/screens/schema), SETUP.md, DEPLOYMENT.md
```

## Build and run

Requirements: Android Studio (2026.1+, bundled JDK), Android SDK 37.

```bash
./gradlew :app:assembleDebug
```

```bash
./gradlew :app:installDebug
```

From the command line, point `JAVA_HOME` at Android Studio's JDK first:
`export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"`.

The app runs **fully on-device without any configuration**: you get an on-device profile and
every tracking feature. Cloud accounts, sync, social, push and verified subscriptions switch on
when you add Firebase — see [docs/SETUP.md](docs/SETUP.md).

## Tests

```bash
./gradlew :core:domain:test :app:testDebugUnitTest
```

```bash
cd firebase/functions && npm install && npm test
```

| Suite | What it covers |
|---|---|
| `core/domain` (62 tests) | schedules, streaks (missed days, rest days, paused days, weekly habits), daily/weekly/monthly %, XP de-duplication, levels, achievements, challenge rotation, time-zone day boundaries, entitlement expiry, sync merge, recommendations, insights, **habit strength** (growth, gentle decay, rest/paused/shielded days, weekly habits, trend), **streak shields** (streaks, overall streak, percentages, allowance, backdating, overlap, replay, themed challenges) |
| `app` (35 tests, Robolectric) | idempotent completion (duplicate requests), undo, future/old dates rejected, perfect-day bonus, achievement unlock once, time-zone change, offline dirty-flag + interrupted sync safety, pause/resume, missed days keep history, Room unique index, reminder scheduling + quiet hours, entitlement storage, Compose UI (one-tap completion, accessibility), **Room migration v1→v2** (data kept, schema matches the export), **shields** (streak kept, no free XP, allowance + refunds, delete vs end early, sync flag, themed challenges), **widgets** (models, widget toggle through the XP ledger, midnight refresh) |
| `firebase/functions` (6 tests) | server streak rules (including shields), shield allowance, levels, helpers |

Firestore security rules are in `firebase/firestore.rules`; test them with the Firebase
emulator (`firebase emulators:start`) once you have a project.

## Widgets, habit strength and streak shields

- **Home-screen widgets** (Jetpack Glance, `app/.../widget/`). *Today*: today's habits with one-tap
  check-off, streak flames, overall streak and XP/level progress (resizable). *Single habit*: one big
  tap-to-complete button with the habit's streak; you pick the habit when you place it. A widget
  tap calls `HabitRepository.toggle`, the same path as the app's check button, so completions,
  the XP ledger and server re-derivation work exactly as in the app. Widgets redraw on every data
  change and just after local midnight, and follow the system light/dark theme.
- **Habit strength** (`HabitStrength.kt`): a 0–100% score in the spirit of Loop Habit Tracker, an
  exponentially weighted average of check-ins (13 perfect days ≈ 50%, one miss ≈ −5 points from
  the top). Not-due, paused, archived and shielded days don't move it; today can only raise it.
  Shown with a 60-day trend on each habit and as a bar in the habit list.
- **Streak shields** (`Shields.kt`): protect streaks during Pongal, Diwali, Christmas, Ramzan,
  Navaratri, exam weeks or any custom range (travel, illness). Missed days inside a shield don't
  break streaks, don't lower percentages or strength, and show as shielded in history and
  heatmaps. Shields never add XP. Allowance: **4 free shield-days a month, unused days roll over
  up to 14**, max 14 days per shield, no overlaps, start no earlier than yesterday and at most six
  months ahead; started shields can be ended early (unused days refunded) but not deleted. Optional
  themed daily challenges (e.g. "Draw a kolam at your doorstep" for Pongal, "Call an elder" for
  Diwali) use the normal challenge system. Festival dates move every year, so the app never
  hard-codes them: you pick the dates, the app suggests the name and a typical length (only
  Christmas, a fixed date, is pre-filled). Shields sync inside `users/{uid}.preferences.shields`
  and Cloud Functions re-check the same allowance before honouring them in server streaks.

## Key product rules

- Every number comes from real completion records. No sample or estimated progress.
- One completion per habit per day (unique key locally, deterministic document id remotely).
- XP is a ledger of uniquely-keyed awards, re-derived on the server; clients can't write XP,
  achievements or entitlements to Firestore.
- Days are the user's local calendar days; changing time zone never rewrites history.
- Missing a day never deletes anything. Today never breaks a streak. Rest days, paused days and
  shielded days are skipped. Copy encourages restarting.
- Journal entries are private and never part of any shared document.
- No ads anywhere in the app.

## Licences

Inter typeface: SIL Open Font License 1.1 (`docs/licenses/Inter-OFL.txt`). All articles,
challenges and motivational messages are original to this project.
