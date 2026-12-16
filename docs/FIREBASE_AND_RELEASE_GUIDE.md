# BrainTrack Firebase Setup, Release Build & Store Delivery Guide

## 1. Firebase Configuration & Security Rules
- **Project & Database**: Configured via `app/google-services.json` and `app/src/main/res/values/firebase_applet_config.xml` (`firestore_database_id`).
- **Authentication**: Google Sign-In via Jetpack Credential Manager (`GetSignInWithGoogleOption`). SHA-1 and SHA-256 signing fingerprints are registered for `com.braintrack.app`.
- **Security Rules**: Defined in `/firestore.rules` and verified against `/firebase-blueprint.json` with `/firestore.test.js`.
  - Users can only read/write their own `/users/{userId}` and `/users/{userId}/daily_stats/{dateKey}` documents.
  - `/social_profiles/{userId}` contains zero PII and is listed only when `sharingEnabled == true`.
  - `/friend_requests/{requestId}` and `/weekly_challenges/{challengeId}` restrict access strictly to `participantUids` / `memberUids`.

## 2. Release Build Configuration Checklist
1. **Signing Keystore**: Set environment variables `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` for the `release` signing config in `app/build.gradle.kts`, and register your release upload key SHA-1/SHA-256 in Firebase Console.
2. **Minify / ProGuard**: Enable `isMinifyEnabled = true` in `app/build.gradle.kts` when ready for production release (`@Keep` annotations are already applied to Firestore DTOs).
3. **Privacy Policy**: Replace the in-app pre-release privacy policy placeholder in `SettingsScreen.kt` with your hosted HTTPS privacy policy URL before Play Store submission.

## 3. Generating Release APK & Google Play AAB

### Debug APK (Local Testing)
```bash
./gradlew :app:assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk
```

### Release APK
```bash
./gradlew :app:assembleRelease
# Output: app/build/outputs/apk/release/app-release.apk
```

### Google Play App Bundle (AAB)
```bash
./gradlew :app:bundleRelease
# Output: app/build/outputs/bundle/release/app-release.aab
```

## 4. Google Play Policy Compliance Notes
- **PACKAGE_USAGE_STATS**: Requires clear in-app disclosure (provided in Onboarding & Tracker screens) and Play Console declaration for Digital Wellbeing / Usage Monitoring.
- **No AccessibilityService**: BrainTrack strictly avoids `AccessibilityService` and never reads third-party messages or screen content.
- **Monetization**: `BillingGateway` and `AdPlacementGateway` remain inactive until Play Billing SKUs and AdMob consent/IDs are configured.
