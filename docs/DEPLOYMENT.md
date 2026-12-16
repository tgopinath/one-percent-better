# Releasing to Google Play

## 1. Before the first upload

- **Package name is permanent.** It's `com.baniantreee.onepercentbetter` in `app/build.gradle.kts`
  (`applicationId`). Change it now if you want something else.
- Bump `versionCode` (must increase every upload) and `versionName` in `app/build.gradle.kts`.
- Finish [SETUP.md](SETUP.md) for whichever cloud features you're shipping. Without
  `google-services.json` the release runs on-device only, which is a valid first release.

## 2. Upload keystore

Create it once and back it up somewhere safe (losing it means you can't update the app unless
Play App Signing resets it):

```bash
keytool -genkeypair -v -keystore ~/keys/onepercent-upload.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
```

Add to `~/.gradle/gradle.properties` (never inside the project):

```properties
onepercent.release.storeFile=/Users/you/keys/onepercent-upload.jks
onepercent.release.storePassword=…
onepercent.release.keyAlias=upload
onepercent.release.keyPassword=…
```

Without these, release builds come out unsigned (useful only for local checks).

## 3. Build

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
```

```bash
./gradlew :core:domain:test :app:testDebugUnitTest :app:bundleRelease :app:assembleRelease
```

Outputs:
- `app/build/outputs/bundle/release/app-release.aab` — upload this to Play.
- `app/build/outputs/apk/release/app-release.apk` — for sideloading/testing.

Release builds are minified and resource-shrunk with R8 (`app/proguard-rules.pro`).
Crashlytics maps upload automatically when Firebase is configured.

## 4. Play Console

1. Create the app, choose **Free** (subscriptions are in-app), accept Play App Signing.
2. **App content**: privacy policy URL, ads declaration (*no ads*), data safety form
   (see below), target audience (13+ suggested), content rating questionnaire.
3. **Store listing**: name "1% Better", short description, full description, 512×512 icon,
   1024×500 feature graphic, phone screenshots.
4. **Testing → Internal testing**: upload the AAB, add testers, and test purchases with
   license-testing accounts.
5. Promote to closed testing, then production. New personal developer accounts must run a
   closed test with 12+ testers for 14 days before production access.

### Data safety answers (as built)

| Data | Collected | Purpose | Shared |
|---|---|---|---|
| Name, email | Yes (cloud account only) | Account management | No |
| App activity (habits, completions) | Yes, synced to the user's own account | App functionality | No |
| Journal / mood | Yes, private to the user | App functionality | No |
| Photos, audio (journal photos and voice notes) | No: stored only on the device, never uploaded | App functionality | No |
| Purchase history | Yes | Subscription verification | No |
| Device or other IDs | Yes (Analytics, Crashlytics) | Analytics, crash reports | No |

Data is encrypted in transit. Users can export their data and delete their account in Settings.

## 5. After each release

- Watch Crashlytics and Play vitals (ANRs, crashes).
- Redeploy functions when `firebase/functions` changes:
  ```bash
  cd firebase && firebase deploy --only functions
  ```
- Keep `firebase/functions/src/rules.ts` in step with `core/domain` rule changes (XP values,
  levels, achievements), or server and app numbers will drift.
