# Setup: Firebase, sign-in, subscriptions

The app works with **no setup at all** (on-device profile, all tracking features). Each section
below switches on one cloud feature. Nothing secret goes into the repository: private values
live in `~/.gradle/gradle.properties` (outside the project) or in your Firebase project.

## 1. Firebase project (accounts, sync, social, push, verified Premium)

1. Create a project at https://console.firebase.google.com.
2. Add an Android app with package name `com.baniantreee.onepercentbetter`.
   Add a second one for debug builds: `com.baniantreee.onepercentbetter.debug`.
3. Add your SHA-1 and SHA-256 fingerprints (needed for Google Sign-In):
   ```bash
   keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android
   ```
   Repeat with your upload keystore, and later add the **App signing key** SHA from Play Console.
4. Download `google-services.json` into `app/`. It is git-ignored. The build detects it and turns
   on the Google Services and Crashlytics plugins automatically.
5. In the console, enable:
   - **Authentication** → Email/Password and Google.
   - **Firestore** (production mode). **Storage**. **Cloud Messaging**. **Crashlytics**. **Remote Config**. **Analytics**.
6. Set the project id in `firebase/.firebaserc`, then deploy rules, indexes and functions:
   ```bash
   npm install -g firebase-tools
   ```
   ```bash
   cd firebase && firebase login && firebase deploy --only firestore,storage,functions
   ```
   Functions need the Blaze (pay-as-you-go) plan. There are no AI calls, so costs stay at
   ordinary Firestore/Functions usage.

**Google Sign-In** needs nothing more: once Google is enabled, `google-services.json` contains the
web client id and the "Continue with Google" button appears.

### Test the rules locally

```bash
cd firebase && firebase emulators:start
```

Point a client at the emulator, or write rules tests with `@firebase/rules-unit-testing`. Things to
check: a user can't read another user's habits or journal; can't write `xp_events`,
`user_achievements`, `entitlements` or `public_profiles`; friends see only shared fields.

## 2. Google Play subscriptions

1. In Play Console → your app → **Monetize → Subscriptions**, create:
   - `premium_monthly` (one base plan, monthly, auto-renewing)
   - `premium_annual` (one base plan, yearly, auto-renewing)
2. Products only load for builds installed from Play (internal testing track is fine) and for
   accounts listed under **License testing**.
3. **Server verification** (recommended, needs Firebase):
   - In Google Cloud, give the Cloud Functions service account access in
     Play Console → **Users and permissions** (role: *View financial data, manage orders and subscriptions*).
   - Enable the **Google Play Android Developer API** in the Cloud project.
   - The package name is the function param `PLAY_PACKAGE_NAME` (default
     `com.baniantreee.onepercentbetter`); change it on first deploy if you changed the app id.
   - Real-time developer notifications: create a Pub/Sub topic `play-billing`, grant
     `google-play-developer-notifications@system.gserviceaccount.com` the Publisher role, and set
     it in Play Console → Monetization setup. The `playBillingNotifications` function handles
     renewals, cancellations and refunds.

Debug builds have **Settings → Developer → Simulate Premium** to test premium screens without a purchase.

## 3. Support and legal links

```properties
onepercent.supportEmail=support@yourdomain.com
onepercent.privacyPolicyUrl=https://yourdomain.com/privacy
onepercent.termsUrl=https://yourdomain.com/terms
```

These show in Register, Privacy, Help and the About dialog. Blank values hide the links.

## 4. Adding AI later

All recommendation and insight logic sits behind `RecommendationEngine` and `InsightEngine`
(`core/domain/.../logic`), bound in `app/.../di/AppModule.kt`. A future AI version would add a
Cloud Function that calls the model (keys stay server-side) and a new engine implementation that
calls it, falling back to the rule-based one offline. Screens and storage don't change.
