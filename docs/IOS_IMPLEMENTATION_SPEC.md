# BrainTrack iOS Implementation Roadmap & SwiftUI Specification

This document specifies how to build the companion iOS application sharing BrainTrack's platform-independent data contracts (`PlatformContracts.kt`), brain evolution logic (`BrainEvolutionEngine.kt`), and Firebase Firestore schema (`firebase-blueprint.json`).

---

## 1. Apple Screen Time Entitlements & Frameworks

Unlike Android's `UsageStatsManager`, iOS requires Apple's Screen Time APIs. Android APIs do **not** run on iOS.

### Required Frameworks
1. **FamilyControls** (`AuthorizationCenter.shared.requestAuthorization(for: .individual)`)
   - Required to prompt the user for Screen Time tracking permission and let them select apps via `FamilyActivityPicker` (Instagram, YouTube, Facebook, Snapchat).
   - iOS hides raw third-party bundle identifiers behind opaque `ApplicationToken` values for user privacy.
2. **DeviceActivity** (`DeviceActivityCenter`, `DeviceActivityMonitorExtension`, `DeviceActivityReportExtension`)
   - Schedules daily intervals (`DeviceActivitySchedule`) and threshold events (`DeviceActivityEvent`) for selected app tokens.
   - A `DeviceActivityReportExtension` renders usage charts inside an isolated sandboxed extension process.
3. **ManagedSettings** (`ManagedSettingsStore`)
   - Implements optional, user-authorized, reversible shield restrictions (`store.shield.applications = selection.applicationTokens`) when a user enables Focus Mode or hits a daily limit.

### App Store & Entitlement Constraints
- **Special Entitlement**: The `com.apple.developer.family-controls` entitlement must be requested from Apple Developer Portal for **Distribution** before TestFlight/App Store submission (Development testing works with Xcode capability enabled).
- **No Unapproved Workarounds**: Never attempt to inspect private screen content, background-poll third-party apps, or scrape Safari/app views.

---

## 2. Shared Data Contract Mapping (Kotlin -> Swift)

| Kotlin Contract (`PlatformContracts.kt`) | Swift `Codable` Model | Storage |
|---|---|---|
| `UserProfileContract` | `UserProfileRecord: Codable` | SwiftData / UserDefaults + Firestore `/users/{uid}` |
| `TrackingSessionContract` | `TrackingSessionRecord: Codable` | App Group shared SwiftData container |
| `DailyGoalContract` | `DailyGoalRecord: Codable` | SwiftData + Firestore |
| `BrainProgressionContract` | `BrainProgressionRecord: Codable` | SwiftData |
| `DailyStatisticsContract` | `DailyStatisticsRecord: Codable` | SwiftData + Firestore `/users/{uid}/daily_stats/{dateKey}` |
| `FriendContract` | `FriendRecord: Codable` | Firestore `/friend_requests` & `/social_profiles` |
| `AchievementContract` | `AchievementRecord: Codable` | SwiftData + Firestore |
| `PremiumEntitlementContract` | `PremiumEntitlementRecord: Codable` | StoreKit 2 `Transaction.currentEntitlements` |

---

## 3. SwiftUI Architecture Blueprint

- **UI Framework**: SwiftUI (`TabView` with 5 tabs: Home, Tracker, Statistics, Friends, Settings) matching BrainTrack's deep obsidian navy `#060913`, electric blue `#38BDF8`, and violet `#8B5CF6` palette.
- **Brain Mascot**: Port `BrainEvolutionEngine` logic directly into a pure Swift `BrainEvolutionEngine` struct and animate the 5 brain stages using SwiftUI `Canvas` + `TimelineView`.
- **Billing**: Implement `BillingGateway` using **StoreKit 2** (`Product.products(for:)`, `product.purchase()`, `Transaction.updates`).
- **Cloud Sync & Social**: Use `FirebaseAuth` (GoogleSignIn-iOS) + `FirebaseFirestore` pointing to the exact same Firestore database ID and security rules (`firestore.rules`).
