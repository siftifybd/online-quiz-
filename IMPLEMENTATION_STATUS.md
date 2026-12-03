# ONLINE QUIZ — Implementation Status (Version 2.0 Master Upgrade)

**Application ID:** `com.onlinequiz` (Version `2.0` / `versionCode = 2`)  
**Android Namespace:** `com.example` (kept intact per workspace build convention)  
**Firebase Project ID:** `golden-ripsaw-449503-c9`  
**Firebase Realtime Database URL:** `https://golden-ripsaw-449503-c9-default-rtdb.firebaseio.com`  
**Firestore Named Database ID:** `ai-studio-android-onlinequ-eef2f770-c77b-4b4f-a3ca-2813879b3374`  
**Cloud Functions Region:** `asia-southeast1`  
**Bootstrap Super Admin UID & Email:** `LLRnT87ftxSbKIFCp5iVUuFCwSr1` / `mdaponww2025@gmail.com`  
**Last Updated:** 2026-12-03

---

## Stage Tracker

| Stage | Scope | Status | Evidence / Notes |
| --- | --- | --- | --- |
| Stage A | Firestore & RTDB Security Rules (`firestore.rules`, `database.rules.json`) | Implemented | Added `LLRnT87ftxSbKIFCp5iVUuFCwSr1`, custom claims (`admin`, `role`), and RTDB `/admins/{uid}: true` boolean support alongside structured admin objects in `database.rules.json` and `firestore.rules` |
| Stage B | Cloud Functions v2.0 Admin & Claims Engine (`functions/`) | Implemented & Tested | `functions/src/quizEngine.ts` + `functions/src/index.ts`: added `syncMyAdminClaims`, `addAdminByUid`, `adminListUsers`, `adminSetUserStatus`, `adminDeleteUser`, `adminUpdatePublicSettings`; `npm --prefix functions run build && npm --prefix functions test` passed (`14/14`) |
| Stage C | Android Data Layer, Localization & ViewModel | Implemented & Tested | `QuizModels.kt` (`AdminManagedUser`), `RealtimeDatabaseManager.kt` (RTDB boolean + object `/admins/{uid}` + `BOOTSTRAP_SUPER_ADMIN_UID`), `FunctionsRepository.kt`, `QuizRepository.kt`, `AppStrings.kt` (EN/BN v2.0 labels), `AppViewModel.kt` (auto claim sync, user management, subjects/quizzes, support reply, notices, public config, export summary) |
| Stage D | Android UI & Navigation (v2.0 Upgrade) | Implemented & Verified | Auto-routing admins directly to the Admin Overview Dashboard (`selectedTab = -1`) on login in `OnlineQuizNavHost.kt` (with User Mode toggle + Maintenance gate); locked upper Home header through the Leaderboard card in `HomeScreen.kt` + compact `HomeHeroSlider` in `HomeComponents.kt` with independent vertical scrolling from Subjects downward; `ProfileScreen` v2.0 badge, direct Password Reset Email row, and Shareable Data Export dialog; `AdminPanelScreen.kt` + `AdminUsersAndContentTabs.kt` (`ModalNavigationDrawer`, Overview Quick Management strip & pending approvals queue, Users Ban/Delete & UID/Email grant, Subjects & Quizzes, Support & Notices, App Settings) |
| Stage E | Unit & Robolectric Tests & Android Compilation | Implemented & Verified | `gradle :app:testDebugUnitTest --no-daemon` passed (`32/32` tests, including v2.0 Robolectric tests in `WalletAndFeatureRobolectricTest.kt` for UID check, Admin Drawer/Overview/Users/Subjects/Support/Settings, and Profile v2.0) and `compile_applet` succeeded |

---

## External Steps Requiring User Action

1. **Deploy Updated Cloud Functions, RTDB Rules, and Firestore Rules (`golden-ripsaw-449503-c9`):**
   - Run Firebase CLI from project root:
     ```bash
     firebase deploy --only functions,database,firestore --project golden-ripsaw-449503-c9
     ```
2. **Verify Admin Entry in Realtime Database (Optional Cross-Check):**
   - In **Firebase Console → Realtime Database**, `admins/LLRnT87ftxSbKIFCp5iVUuFCwSr1: true` works alongside the built-in bootstrap check and custom claims sync (`syncMyAdminClaims`).
3. **Configure Server Secrets (`GEMINI_API_KEY`, `IMAGEBB_API_KEY`):**
   - Set them inside the in-app **Admin Portal → Backup & Keys** tab or via Firebase Secret Manager:
     ```bash
     firebase functions:secrets:set GEMINI_API_KEY --project golden-ripsaw-449503-c9
     firebase functions:secrets:set IMAGEBB_API_KEY --project golden-ripsaw-449503-c9
     ```
4. **OAuth Providers (GitHub / Google / Facebook):**
   - Ensure Email/Password, Google (`com.onlinequiz` SHA-1/SHA-256), and optional GitHub/Meta OAuth credentials are configured in **Firebase Console → Authentication → Sign-in method**.

