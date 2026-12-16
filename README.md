# 1% Better

**Become 1% better every single day.** A premium Android personal-growth app: habits, streaks,
XP and levels, an avatar with gear and a companion that grows with your streaks, curated daily
challenges, habit timers, a private journal with mood tracking, photos and voice notes, guided
coaching with read-aloud lessons, habit strength, home-screen widgets, analytics, optional
friends and groups, and a freemium subscription. Built with Kotlin, Jetpack Compose,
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
| `core/domain` (82 tests) | schedules, streaks (missed days, rest days, paused days, weekly habits), daily/weekly/monthly %, XP de-duplication, levels, achievements, challenge rotation, time-zone day boundaries, entitlement expiry, sync merge, recommendations, insights, **habit strength** (growth, gentle decay, rest/paused/shielded days, weekly habits, trend), **streak shields** (streaks, overall streak, percentages, allowance, backdating, overlap, replay, themed challenges), **habit timer** (wall-clock countdown/stopwatch, pause, storage round trip, minutes from the habit name), **journal media** (photo sample size and 1600 px fit, limits), **avatar** (gear unlocks per level, loadouts, companion stages and mood), **coaching** (one lesson a day, progress storage) |
| `app` (54 tests, Robolectric) | idempotent completion (duplicate requests), undo, future/old dates rejected, perfect-day bonus, achievement unlock once, time-zone change, offline dirty-flag + interrupted sync safety, pause/resume, missed days keep history, Room unique index, reminder scheduling + quiet hours, entitlement storage, Compose UI (one-tap completion, accessibility), **Room migration v1→v2** (data kept, schema matches the export), **shields** (streak kept, no free XP, allowance + refunds, delete vs end early, sync flag, themed challenges), **widgets** (models, widget toggle through the XP ledger, midnight refresh), **Room migration v2→v3**, **timer** (auto-complete once with XP and note, pause, stopwatch, stop, keeps your note, past midnight), **journal media** (real JPEG compression to 1600 px, attach/remove, entry delete removes files, never in the sync payload, missing files, path safety), **UI** (avatar/companion art for every level, gear and stage — rendered to `app/build/ui-shots/`, timer card, voice-note player) |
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

## Timers, journal photos and voice, avatar and coaching

- **Habit timer** (`HabitTimer.kt`, `data/timer/`, `ui/screens/timer/`). Give a habit a timer length
  when you create it ("Read 20 min" suggests 20 automatically) or pick one on the spot; or use a
  stopwatch. Start it from the habit's page. A countdown checks the habit off when it reaches zero,
  even if the app is closed (a WorkManager job finishes it and posts a notification); a stopwatch
  checks in when you tap *Check in*. The check-in notes the time ("Timed: 20 min") unless you
  already wrote a note. Time is wall-clock based, so it's right after backgrounding or a screen-off;
  the screen stays on while it runs, and Home shows a card for a running timer. One timer at a time.
- **Photos and voice notes in the journal** (`data/media/`). Add photos from the picker or camera
  (downscaled to 1600 px JPEG, quality 80) and voice notes (AAC, 64 kbps, up to 3 minutes; the
  microphone permission is asked for only when you tap *Voice*). Up to 6 photos and 5 voice notes
  per entry. **They're stored on the device only**: journal text syncs to your own Firestore
  documents, which can't hold binary files safely, and Storage rules only allow profile photos, so
  media stays in app-private storage, is never uploaded and is excluded from Android backup.
  Deleting an entry, signing out or uninstalling removes it.
- **Avatar, gear and companion** (`AvatarRules.kt`, `ui/screens/avatar/`). An original character
  drawn in code. Its outfit changes with your level, 11 pieces of gear unlock with XP (sweatband at
  50 XP up to the *Crown of small steps* at Master, 7,500 XP) and you can wear one per slot or let
  it dress automatically. Your companion, Puff, hatches from an egg after a 3-day streak and grows
  through Chick, Fledgling, Flyer and Elder at 3, 7, 21 and 60 days. It grows with your *best*
  streak so it never shrinks; its mood (happy, content, sleepy) follows today. Rename it and pick
  its colour; skin tone is selectable. All art is original (shapes on a Canvas, no image files).
- **Guided coaching** (`content/Coaching.kt`, `ui/screens/coach/`). Two original courses:
  *Start small* (7 days: shrink it, anchor it, make it obvious, celebrate, never miss twice, track
  gently, grow by 1%) and *Bounce back* (5 days, for restarting after a slip). One lesson opens per
  day and each ends with one small step. *Listen* reads the lesson aloud with the phone's
  text-to-speech voice (slow / normal / fast) and highlights the paragraph being read. Open it
  from the Discover tab.

What's stored where: the timer length syncs with the habit; journal media, avatar choices and
coaching progress stay on the device. No backend changes are needed (no new collections, rules or
functions).

## Key product rules

- Every number comes from real completion records. No sample or estimated progress.
- One completion per habit per day (unique key locally, deterministic document id remotely).
- XP is a ledger of uniquely-keyed awards, re-derived on the server; clients can't write XP,
  achievements or entitlements to Firestore.
- Days are the user's local calendar days; changing time zone never rewrites history.
- Missing a day never deletes anything. Today never breaks a streak. Rest days, paused days and
  shielded days are skipped. Copy encourages restarting.
- Journal entries are private and never part of any shared document. Journal photos and voice notes never leave the device.
- No ads anywhere in the app.

## Licences

Inter typeface: SIL Open Font License 1.1 (`docs/licenses/Inter-OFL.txt`). All articles,
challenges, coaching lessons, motivational messages and avatar/companion art are original to this project.
