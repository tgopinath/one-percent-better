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
| `core/domain` (30 tests) | schedules, streaks (missed days, rest days, paused days, weekly habits), daily/weekly/monthly %, XP de-duplication, levels, achievements, challenge rotation, time-zone day boundaries, entitlement expiry, sync merge, recommendations, insights |
| `app` (22 tests, Robolectric) | idempotent completion (duplicate requests), undo, future/old dates rejected, perfect-day bonus, achievement unlock once, time-zone change, offline dirty-flag + interrupted sync safety, pause/resume, missed days keep history, Room unique index, reminder scheduling + quiet hours, entitlement storage, Compose UI (one-tap completion, accessibility) |
| `firebase/functions` (3 tests) | server streak rules, levels, helpers |

Firestore security rules are in `firebase/firestore.rules`; test them with the Firebase
emulator (`firebase emulators:start`) once you have a project.

## Key product rules

- Every number comes from real completion records. No sample or estimated progress.
- One completion per habit per day (unique key locally, deterministic document id remotely).
- XP is a ledger of uniquely-keyed awards, re-derived on the server; clients can't write XP,
  achievements or entitlements to Firestore.
- Days are the user's local calendar days; changing time zone never rewrites history.
- Missing a day never deletes anything. Today never breaks a streak. Rest days and paused days
  are skipped. Copy encourages restarting.
- Journal entries are private and never part of any shared document.
- No ads anywhere in the app.

## Licences

Inter typeface: SIL Open Font License 1.1 (`docs/licenses/Inter-OFL.txt`). All articles,
challenges and motivational messages are original to this project.
