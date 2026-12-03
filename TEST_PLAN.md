# TEST PLAN & VERIFICATION MATRIX — ONLINE QUIZ (v2.0)

## Automated Suites (Latest Verified Runs)

| Layer | Command | Scope Covered | Latest Result |
| --- | --- | --- | --- |
| Cloud Functions Build & Unit Tests | `npm --prefix functions run build && npm --prefix functions test` | `quizEngine.ts`: answer policy validation, grading, negative marking, `formatBdtCurrency`, `validateLearningPointsMutation`, `sanitizeHomeSectionOrder`, `buildLeaderboardRankings`, `hashWithdrawPin` + `verifyWithdrawPin`, `normalizeProviderKey`, `BOOTSTRAP_SUPER_ADMIN_UID` (`LLRnT87ftxSbKIFCp5iVUuFCwSr1`) + `resolveAdminRoleFromRtdbValue` | Passed (`14/14`) |
| Android Unit & Robolectric Tests | `gradle :app:testDebugUnitTest --no-daemon` | `AuthValidatorAndViewModelTest`, `OnlineQuizRobolectricTest`, and `WalletAndFeatureRobolectricTest` (Wallet 3-step Deposit/Withdraw, `LoginScreen` & `RegisterScreen` `AuthHeroSlider` 3-slide cap, locked `HomeScreen` header + `HomeHeroSlider`, `QuizDetailScreen` Wallet unlock, v2.0 `AdminPanelScreen` Drawer/Overview/Users Ban & UID Grant/Subjects & Quizzes/Support & Notices/App Settings/Gemini AI Auto-Solver, `ProfileScreen` v2.0 badge & Password Reset) | Passed (`32/32`) |
| Android APK Compilation | `compile_applet` | Full Kotlin/Compose compilation of v2.0 (`versionName = "2.0"`, `versionCode = 2`) | Passed |

## Manual End-to-End Verification Checklist (After CLI Deploy)

1. Run `firebase deploy --only functions,database,firestore --project golden-ripsaw-449503-c9` and verify secrets (`GEMINI_API_KEY`, `IMAGEBB_API_KEY`).
2. Sign in with the Admin account (`UID: LLRnT87ftxSbKIFCp5iVUuFCwSr1` or an account with RTDB `admins/{uid}: true`) and confirm automatic routing directly to **Admin Portal v2.0 Overview Dashboard**, with the left Navigation Drawer, Quick Management strip, and `User Mode` switch working cleanly.
3. Sign in with a normal student account and confirm automatic routing to the **User Portal Home** (with locked top section through the Leaderboard card, independent scrolling from Subjects downward, and no Admin access).
4. Test Admin Portal → Users & Roles (Ban/Unban, Delete User, Grant/Revoke Admin by Email or UID), Subjects & Quizzes, Gemini AI Studio, Support Ticket Replies & Global Notices, and App Settings (`maintenanceMode`, `sliderEnabled`, `leaderboardEnabled`, `walletEnabled`).
5. Test Profile v2.0 (`v2.0` badge, Password Reset Email button, Export Data share dialog, and About version `2.0`).

