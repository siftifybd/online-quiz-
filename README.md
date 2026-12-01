# ONLINE QUIZ (`com.onlinequiz`)

Native Android Quiz & Educational Pack Platform (Kotlin + Jetpack Compose + Material 3) paired with Firebase Cloud Functions (`asia-southeast1`), Cloud Firestore, and a Responsive React/Vite Web Admin Console (`admin-web/`).

## Core Architecture

- **Android App (`/app`):**
  - `applicationId`: `com.onlinequiz` (`namespace = "com.example"`).
  - Exact Reference Auth UI: Login (`LoginScreen.kt`), Registration (`RegisterScreen.kt`), Forgot Password, Lifecycle-aware Email Verification (`VerifyEmailScreen`), Onboarding, Google Sign-In (`CredentialManager`), Facebook Login (`AutoInitEnabled = false` safe startup), and Email/Password auth.
  - Student Workspace: Bilingual UI (English & বাংলা + Bengali numerals `০-৯`), 5 Themes (`Midnight Navy`, `Royal Indigo`, `Emerald Focus`, `Light Academic`, `Sunset Coral`), 5 `AccentPreset` choices, allowlisted Remote Home Layout Builder, Quiz Detail + QR Code Modal, Server-enforced Quiz Engine (`lock_on_first_select` and `editable_until_submit` policies, offline connectivity monitor), Results Analytics + Shareable Result Summary, Non-Cash Learning Points & Educational Benefits, Paid Educational Packs (`৳` BDT) unlocked via Admin Coupons / Grants / Learning Points, Activity, Notifications + FCM, Support Chat with Image/PDF Attachments (`PickVisualMedia` + `OpenDocument`).
- **Firebase Backend (`/functions`, `/firestore.rules`, `/firestore.indexes.json`):**
  - Named Firestore Database: `ai-studio-android-onlinequ-eef2f770-c77b-4b4f-a3ca-2813879b3374`
  - Authoritative quiz session creation, cryptographic question/option shuffling, answer key isolation (`questions` & `quiz_session_keys` server-only), grading, regrading, bulk CSV/JSON import, Gemini draft generation (`gemini_generation_jobs`), ImageBB upload proxy, coupon & non-cash Learning Points transactions, and versioned Home/Nav/Theme config publishers.
- **Responsive Web Admin Console (`/admin-web`):**
  - 34 bilingual (EN/BN) sidebar routes covering Core Users/Roles/Verification, Content/Subjects/Categories/Manual Builder/Gemini AI/Review Queue/Paid Packs (`৳`), Live Ops/Regrading/Learning Points & Pack Grants/Coupons/Banners, and Remote Layout/Nav/Theme/Diagnostics/Audit Logs.

## Compliance: Paid Educational Packs (`৳`) & Zero Gambling

- Quiz sheets support `free`, `paid_pack` (`priceBdt` formatted as `৳150` / `৳১৫০` and optional `learningPointsCost`), and `approved_access`.
- **No Cash Deposit, Withdrawal, P2P Transfer, or Quiz Wagering:** The platform strictly prohibits adding cash money, withdrawing cash, or wagering on quiz scores.
- External Taka payment gateways (**bKash, Nagad, SSLCommerz, Google Play Billing**) are surfaced honestly as **Not Configured / Approval Required** until merchant credentials and webhook verification are added on the server.

## Quick Commands

- **Cloud Functions Build & Test:** `npm --prefix functions run build && npm --prefix functions test`
- **Admin Console Build:** `npm --prefix admin-web install && npm --prefix admin-web run build`
- **Android Unit & Robolectric Tests:** `gradle :app:testDebugUnitTest`
- **Android Debug APK:** `gradle :app:assembleDebug`
- **Firestore Rules Emulator Test:** `npx firebase-tools emulators:exec --only firestore --project demo-no-project "FIRESTORE_EMULATOR_HOST=127.0.0.1:8085 node --test firestore.test.js"`

See `FIREBASE_SETUP.md`, `API_SETUP.md`, `SECURITY.md`, `TEST_PLAN.md`, and `IMPLEMENTATION_STATUS.md` for full setup and verification details.
