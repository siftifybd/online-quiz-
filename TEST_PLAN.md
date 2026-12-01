# TEST PLAN & VERIFICATION MATRIX — ONLINE QUIZ

## Automated Suites (Latest Verified Runs)

| Layer | Command | Scope Covered | Latest Result |
| --- | --- | --- | --- |
| Cloud Functions Unit Tests | `npm --prefix functions run build && npm --prefix functions test` | `quizEngine.ts`: answer policy validation, option shuffle inverse index remapping, authoritative grading, negative marking, `formatBdtCurrency`, `validateLearningPointsMutation`, `sanitizeHomeSectionOrder` (`hero_slider`), privacy-safe `buildLeaderboardRankings` | Passed (`11/11`) |
| Firestore Rules Emulator Tests | `npx firebase-tools emulators:exec --only firestore --project demo-no-project "FIRESTORE_EMULATOR_HOST=127.0.0.1:8085 node --test firestore.test.js"` | Student read denial on `questions`/`quiz_session_keys`/`admin_audit_logs`/`learning_points_ledger`/`pack_unlocks` client writes; `users/{uid}` role lock & PII isolation; `paid_pack` (`priceBdt`), `sunset_coral` theme, and active-only `coupons` signed-in reads | Passed (`7/7`) |
| Android Unit & Robolectric Tests | `gradle :app:testDebugUnitTest` | `AuthValidatorAndViewModelTest` (validation rules, duplicate-submit guard, localized errors, Login/Register/Forgot/VerifyEmail Compose UI); `OnlineQuizRobolectricTest` (`formatNumberForLanguage`, `formatBdtPrice` EN/BN, `Sunset Coral` & `AccentPreset`, `LocalSettings` + `recentSearches`, `extractSheetCodeFromQr`, QR bitmap generation, FCM/Facebook safe startup, Firebase init) | Passed (`21/21`) |
| Web Admin Console Typecheck & Bundle | `npm --prefix admin-web run build` | `tsc` strict check + Vite production bundle across all 34 V2 routes, SVG overview charts, banner ImageBB upload/scheduling, config rollback, and integration disconnect | Passed |
| Android APK Compilation | `compile_applet` | Full Kotlin/Compose compilation (CameraX, ZXing, PrintManager PDF certificate, `AppStrings` interface), resource merging, and packaging | Passed |

## Manual End-to-End Verification Checklist (After Console Setup)

1. Register with Email/Password → verify Email Verification gate → check verified status → access Home.
2. Sign in via Google (`CredentialManager`) and Facebook (once Meta IDs are configured).
3. Switch between English & বাংলা and all 5 themes (`Sunset Coral` included) + Accent Presets in Settings; upload a profile photo via `PickVisualMedia`.
4. From Admin Console: create Category, Subject, Question Bank, Manual/AI Questions, Paid Pack (`৳150`), Coupon, Banner (ImageBB upload + schedule), and Educational Benefit; inspect SVG analytics charts; publish & rollback Home Layout and Navigation Config.
5. On Android: scan a Quiz QR code via camera or gallery image (`QrScannerScreen`), view Recent Searches and Leaderboard rankings, view Available Coupons in Wallet and apply 1-tap to unlock a Paid Pack, start timed quiz, toggle airplane mode to inspect offline banner, submit quiz, review answers, share or Print/Save PDF certificate, and open Support ticket with attachment.
