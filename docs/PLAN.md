# 1% Better — Architecture, Screens, Schema, Milestones

> Initial release is **non-AI**. Every recommendation, challenge, message and insight is
> curated content or deterministic rules. AI can be added later behind the
> `RecommendationEngine` / `InsightEngine` interfaces without touching screens or storage.

## 1. Architecture

```
┌──────────────────────────── :app (Android) ────────────────────────────┐
│ ui/        Compose screens + ViewModels (MVVM, one folder per feature) │
│ navigation Type-safe Navigation Compose graph, custom bottom bar       │
│ data/      Room (source of truth) · DataStore · Firebase · Billing ·   │
│            WorkManager (reminders, sync)                               │
│ di/        Hilt modules                                                │
└───────────────┬───────────────────────────────┬────────────────────────┘
                │                               │
   ┌────────────▼───────────┐       ┌───────────▼────────────┐
   │ :core:domain (pure JVM)│       │ :core:designsystem     │
   │ models · rules · use   │       │ theme, tokens, type,   │
   │ cases · curated content│       │ reusable components    │
   └────────────────────────┘       └────────────────────────┘
```

* **Offline-first.** Room is the single source of truth. Every write lands in Room first with
  `dirty = true`; `SyncWorker` pushes dirty rows to Firestore and pulls remote changes when the
  network is back. Conflicts resolve last-write-wins on `updatedAt`; deletes are soft
  (`deleted = true`) so they sync too.
* **No duplicate completions.** One row per `(habitId, date)` — a unique index locally and a
  deterministic Firestore document id `{uid}_{habitId}_{yyyy-MM-dd}` remotely. Re-sending the
  same request is idempotent.
* **XP is a ledger.** Each award is an `xp_events` row with a unique key
  (e.g. `habit:{habitId}:{date}`). Total XP = sum of the ledger, so it can always be re-derived
  and re-checked by Cloud Functions; clients cannot write XP, achievements or entitlements in
  Firestore.
* **Dates are local.** A "day" is the user's local calendar date (`LocalDate` in the device
  zone), stored as `yyyy-MM-dd` together with the zone id at completion time. Changing time zone
  never rewrites history.
* **Pure domain module.** All business logic (schedules, streaks, percentages, XP, levels,
  achievements, challenge rotation) is plain Kotlin with no Android imports — unit-tested on the
  JVM and portable to Kotlin Multiplatform for a future iOS app.
* **Firebase is optional at build time.** Without `google-services.json` the app runs fully
  on-device (local account, all tracking features). Dropping the file in `app/` turns on Auth,
  Firestore sync, social, FCM, Analytics, Crashlytics, Remote Config and server-verified
  subscriptions. Nothing secret lives in the APK.

## 2. Screen structure

| Area | Screens |
|---|---|
| Entry | Splash · Welcome · Register · Login · Forgot password |
| Onboarding | Goals (personalization) · Lifestyle questions · Daily commitment · First habits |
| **Home** tab | Dashboard (score ring, motivation, today's habits, 1% challenge, week chart, quick actions) · Notification center |
| **Habits** tab | Habit list (active / paused / archived) · Create · Edit · Details · History · Timer / stopwatch |
| Challenges | Today's challenge · Challenge details · Challenge history |
| Journal | Journal list (search + calendar) · Write entry (with photos + voice notes) · Entry details · Mood tracker |
| **Discover** tab | Discover feed (sections, bookmarks) · Article details · Guided coaching (courses, lesson with read-aloud) |
| **Progress** tab | Dashboard (day/week/month/year) · Weekly analytics · Monthly analytics (heatmap) · Achievements · Growth insights (rule-based weekly report, replaces AI coach) |
| Social | Friends · Friend profile · Groups · Leaderboard |
| **Profile** tab | Profile · Avatar & companion · Edit profile · Settings (theme, notifications, privacy, export, delete) · Plans · Payment confirmation · Help & support |

Every screen renders four states through the shared `UiState` pattern: loading, empty, error
(with retry), content/success.

## 3. Database schema

### Local (Room)
| Table | Key fields |
|---|---|
| `users` | uid (PK), name, email, photoUri, createdAt, timezone, isPremium, dirty |
| `habits` | id (PK), userId, title, description, category, icon, color, frequencyType, frequencyDays, frequencyDates, timesPerWeek, startDate, reminderTime, difficulty, status, notes, createdAt, updatedAt, deleted, dirty |
| `habit_completions` | id (PK = habitId_date), habitId, userId, date, completedAt, zoneId, xpEarned, notes, updatedAt, deleted, dirty — **unique(habitId, date)** |
| `xp_events` | key (PK), userId, type, amount, date, createdAt, dirty |
| `user_challenges` | id (PK = date_challengeId), challengeId, date, status (completed/skipped), completedAt, dirty |
| `journal_entries` | id (PK), userId, date, mood, accomplished, learned, improve, gratitude, notes, createdAt, updatedAt, deleted, dirty |
| `user_achievements` | achievementId (PK), unlockedAt, seen, dirty |
| `bookmarks` | articleId (PK), createdAt |
| `notifications` | id (PK), title, message, type, createdAt, read |
| `streak_shields` (v2) | id (PK), name, reason, festival, startDate, endDate, createdOn, themedChallenges, createdAt, updatedAt, deleted, dirty |
| `habits.timerMinutes` (v3) | nullable INTEGER: default countdown length for the habit timer |
| `journal_media` (v3) | id (PK), date, kind (PHOTO/VOICE), fileName, durationMs, createdAt — **local only, never synced** |

**Schema versions and migrations.** Room schemas are exported to `app/schemas/`. v1 → v2 adds
`streak_shields` (`MIGRATION_1_2` in `data/local/Migrations.kt`); nothing existing changes.
`MigrationTest` builds a v1 database from `1.json`, upgrades it and checks the data survives and
the result matches `2.json`. v2 → v3 (`MIGRATION_2_3`) adds the nullable `habits.timerMinutes`
column and the local-only `journal_media` table; `MigrationTest` upgrades a `2.json` database
and checks it against `3.json`. The app never uses destructive migration.

### Habit timer, journal media, avatar, coaching (v3)

* **Timer** (`HabitTimer.kt` + `data/timer/`): one session at a time in DataStore, measured from
  wall-clock time so it survives backgrounding. A countdown checks the habit off at zero, on screen
  or from `TimerWorker` (WorkManager, about on time); completion goes through `HabitRepository.setDone`.
  `timerMinutes` syncs inside the habit document (the habits rule doesn't restrict keys).
* **Journal photos and voice**: files in `filesDir/journal_media` (photos ≤1600 px JPEG q80; voice
  AAC/m4a 64 kbps, ≤3 min), rows in `journal_media`. Never uploaded: Firestore documents can't hold
  blobs safely and Storage rules allow only avatars. Not in the backup rules, so a restored backup
  shows entries without their media (the UI hides rows whose file is missing).
* **Avatar & companion** (`AvatarRules.kt`, `ui/screens/avatar/AvatarArt.kt`): Canvas-drawn original
  art. Level sets the outfit, XP unlocks 11 pieces of gear, the companion grows with the best streak
  and its mood follows today. Choices live in DataStore on the device.
* **Coaching** (`content/Coaching.kt`, `CoachingProgress.kt`): "Start small" (7 days) and "Bounce
  back" (5 days); one lesson opens per day; read aloud with Android `TextToSpeech`. Progress is in
  DataStore on the device; no XP is awarded (the server re-derives XP and has no lesson records).

### Streak shields

* **Rule** (`core/domain/.../logic/Shields.kt`, mirrored in `firebase/functions/src/rules.ts`):
  every calendar month adds 4 shield-days to a bank that holds at most 14; each shielded day costs
  one day from the month it falls in (future months use their own grants); a shield is 1–14 days,
  never overlaps another, starts no earlier than the day before it was created and at most 180
  days ahead. Shields are replayed in creation order and any that would overspend is ignored, so
  hand-edited data can't stretch the allowance.
* **Effect**: a missed due day inside a shield is skipped (like a rest or paused day) by per-habit
  streaks, the overall 1% streak, percentages and habit strength. Done days still count. Nothing
  else changes: perfect days still need every due habit, and XP still needs real check-ins.
* **Why free and capped, not earned**: earning shields from streaks would reward the people who
  need them least, and a bank cap stops stockpiling. Four a month covers a long weekend or a
  short festival every month; saving for three to four months covers Navaratri or an exam
  fortnight. Ramzan is longer than one shield, so the app suggests covering the days that matter
  most and pausing individual habits for longer breaks.
* **Festival dates**: not hard-coded (most follow lunar or solar calendars). The user picks the
  range; the app suggests the name, a typical length and, only for Christmas, the fixed date. No
  2027 date table is shipped because none of the dates were verified against a published source.
* **Sync**: shields live in `users/{uid}.preferences.shields` (owner-writable today, so no rules
  change). Cloud Functions re-check the allowance before counting them in server streaks.

### Home-screen widgets

Glance widgets in `app/.../widget/`: *Today* (habits with check-off, streak flames, XP/level) and
*Single habit* (tap-to-complete + streak, configured with `HabitWidgetConfigActivity`). Both read
the same `GrowthSnapshot` as the screens and complete habits through `HabitRepository.toggle`.
`WidgetUpdater` redraws them when Room tables change (debounced) and books a WorkManager job for
one minute past local midnight; time-zone and clock changes reschedule it.

### Remote (Firestore) — collections from the brief
`users`, `habits`, `habit_completions`, `daily_progress`, `challenges`, `user_challenges`,
`journal_entries`, `achievements`, `user_achievements`, `xp_events`, `friendships`, `groups`,
`notifications`, `public_profiles` (opt-in sharing only), `entitlements` (server-written).
Rules: owner-only for private data; `public_profiles` readable by signed-in users only for the
fields the owner chose to share; `user_achievements`, `xp_events.verified`, `daily_progress`
and `entitlements` are written only by Cloud Functions. See `firebase/firestore.rules`.

## 4. Milestones

| Phase | Scope | Status |
|---|---|---|
| 1 Setup | Gradle, modules, design system, navigation, Firebase wiring | this build |
| 2 Core | Local + Firebase auth, onboarding, dashboard, habit CRUD, completion | this build |
| 3 Growth | Streaks, XP ledger, levels, curated challenges, achievements | this build |
| 4 Tracking | Journal, mood, analytics, heatmaps, insights | this build |
| 5 Advanced | Notifications (WorkManager), sync, social (Firestore) | this build |
| 6 Business | Play Billing, referral links, share cards | this build |
| 7 QA | Unit + Robolectric UI tests, rules, release config | this build |

Things that need **your** accounts before they work end-to-end are listed in
`docs/SETUP.md` (Firebase project, Google Sign-In client id, Play Console products,
upload keystore).
