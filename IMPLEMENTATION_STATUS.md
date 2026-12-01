# ONLINE QUIZ — Implementation Status (V2 Master Spec)

**Application ID:** `com.onlinequiz`  
**Android Namespace:** `com.example` (kept intact per workspace build convention)  
**Firebase Project ID:** `golden-ripsaw-449503-c9`  
**Firebase Realtime Database URL:** `https://golden-ripsaw-449503-c9-default-rtdb.firebaseio.com`  
**Firestore Named Database ID:** `ai-studio-android-onlinequ-eef2f770-c77b-4b4f-a3ca-2813879b3374`  
**Cloud Functions Region:** `asia-southeast1`  
**Bootstrap Super Admin:** `mdaponww2025@gmail.com`  
**Last Updated:** 2026-12-01

---

## Stage Tracker (Master Spec V1 + V2)

| Stage | Scope | Status | Evidence / Notes |
| --- | --- | --- | --- |
| Stage A | V2 Firestore & Storage Security Rules, Indexes & Emulator Tests | Implemented, Tested & Deployed | `firestore.rules`, `storage.rules` (`profile_avatars/{uid}` added), `firebase-blueprint.json`, `firebase.indexes.json`, `firestore.test.js` (`7/7` emulator tests passed including active `coupons` signed-in read rule); updated `firestore.rules` deployed via `deploy_firebase` |
| Stage B | Cloud Functions Quiz Engine, Leaderboard, Rollback, Paid Educational Packs (`৳`), Non-Cash Learning Points & Config Publishers (`functions/`) | Implemented & Tested | `functions/src/quizEngine.ts`, `functions/src/index.ts`, `functions/test/quizEngine.test.js` (`11/11` tests passed); added `getLeaderboard` (privacy-safe masked rankings without UID/email PII), `rollbackPublishedConfig`, `removeIntegrationSecret`; aligned `ALLOWLISTED_HOME_SECTIONS` (`hero_slider`), fixed `approveQuestionDraft` & `resendUserVerification` |
| Stage C | Android Core, Localization Interface, 5 Themes + Accent Presets, DataStore Recent Searches, Repositories & ViewModel | Implemented & Tested | `AppStrings.kt` (refactored to `interface AppStrings` + `EnglishStrings`/`BanglaStrings` objects with 263 bilingual strings), `Color.kt`, `Theme.kt` (`SUNSET_CORAL`, `AccentPreset`), `PreferencesRepository.kt` (notification switches + quiet hours + accent + persisted `recentSearches`), `QuizModels.kt` (`BannerItem` schedule dates, `PublicCouponItem`, `LeaderboardEntry`), `QuizRepository.kt` (banner schedule filtering, `observeActiveCoupons`, `uploadProfileAvatar`), `FunctionsRepository.kt` (`getLeaderboard`), `AppViewModel.kt` |
| Stage D | Android UI & Navigation (Complete V2 Student App + Auth Reference Parity) | Implemented & Compiled | `AuthScreens.kt` (reference Login/Register/Forgot/VerifyEmail + Canvas open-book/glowing `?` SplashGate emblem), `HomeScreen.kt` (allowlisted sections + Leaderboard shortcut card), `ExploreAndDetailScreens.kt` (CameraX/Gallery `Scan QR` button, persisted Recent Searches chips with Clear, subject sheet counts, Paid Pack `৳` unlock card), `QrScannerScreen.kt` (CameraX `PreviewView` + `ImageAnalysis` + ZXing `MultiFormatReader`, flash toggle, `RequestPermission`, zero-permission `PickVisualMedia` gallery QR fallback), `LeaderboardScreen.kt` (quiz filter chips, podium top-3, `(You)` badge), `QuizSessionScreen.kt` (offline banner), `ResultsAndReviewScreens.kt` (subject analytics, share & `Print / Save PDF` via `PrintManager` + isolated `WebView`), `WalletScreen.kt` (Available Access Coupons list with 1-tap `Apply` + Learning Points + Educational Benefits), `ActivityAndNotificationsScreens.kt`, `ProfileAndSettingsScreens.kt` (`PickVisualMedia` avatar upload badge + Leaderboard menu row + 5 themes/accents), `SupportScreens.kt` (Photo/Document Picker attachments), `OnlineQuizNavHost.kt` |
| Stage E | Responsive Web Admin Console — All 34 V2 Routes (`admin-web/`) | Implemented & Built | `OverviewAndUsers.tsx` (inline SVG charts for Sheets by Subject, Question Difficulty, Verified vs Unverified Users), `ContentAndQuizSections.tsx`, `OperationsAndCommsSections.tsx` (ImageBB `uploadPublicBannerImage`, banner `startAt`/`endAt` scheduling + Delete, Regrade dropdown fix, `Print / Save PDF`), `SystemAndIntegrationsSections.tsx` (`Disconnect / Clear Key` via `removeIntegrationSecret`, mobile wireframe preview + `Rollback` buttons via `rollbackPublishedConfig` for Home Layout / Theme / Navigation), `npm --prefix admin-web run build` (`tsc` + Vite bundle) passed |
| Stage F | Unit & Robolectric Tests, CI Workflow & Documentation | Implemented & Verified | `OnlineQuizRobolectricTest.kt` + `AuthValidatorAndViewModelTest.kt` (`21/21` Robolectric/unit tests passed via `gradle :app:testDebugUnitTest`), `compile_applet` debug APK compilation succeeded, `.github/workflows/android-build.yml`, `README.md`, `SECURITY.md`, `FIREBASE_SETUP.md`, `API_SETUP.md`, `TEST_PLAN.md`, `README_SETUP.md` |

---

## Compliance & External Setup Checklist

- **Paid Educational Packs (`৳` BDT) & Zero Gambling Policy:**
  - Quiz sheets can be `free`, `paid_pack` (`priceBdt` in `৳`, optional `learningPointsCost`), or `approved_access`.
  - Unlocks happen cleanly via Admin-issued Coupons, Non-Cash Learning Points Educational Benefits, or Admin Pack Grants (`pack_unlocks`).
  - Cash Deposit, Add Money, Cash Withdrawal, peer transfers, and paid quiz wagering are **strictly absent**.
  - External payment gateways (**bKash, Nagad, SSLCommerz, Google Play Billing**) honestly display **Not Configured / Approval Required** until merchant credentials and server webhook/receipt verification are configured.
- **External Steps Requiring User Action:**
  1. Enable Firebase Blaze plan on `golden-ripsaw-449503-c9` and set `GEMINI_API_KEY` + `IMAGEBB_API_KEY` in Firebase Secret Manager, then deploy `functions` and `hosting` (`admin-web`).
  2. Enable **Email/Password**, **Google**, and **Facebook** providers in Firebase Authentication and add release SHA-1/SHA-256 fingerprints (`com.onlinequiz`).
  3. Supply real Meta **App ID**, **Protocol Scheme**, and **Client Token** in `app/src/main/res/values/strings.xml` before shipping Facebook Login.
  4. Register release SHA-256 in **Firebase Console → App Check (Play Integrity)**.
  5. Configure GitHub Actions signing secrets (`UPLOAD_KEYSTORE_BASE64`, `UPLOAD_STORE_PASSWORD`, `UPLOAD_KEY_PASSWORD`) if building signed Release AABs via CI.
