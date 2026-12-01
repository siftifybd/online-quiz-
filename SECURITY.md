# SECURITY & COMPLIANCE POSTURE — ONLINE QUIZ

1. **Zero-Trust Answer Key Isolation:**
   - Correct option indexes and explanations remain in server-owned `questions` and `quiz_session_keys` collections.
   - `firestore.rules` explicitly denies student reads on `questions`, `quiz_session_keys`, `integration_status`, and `admin_audit_logs`.
   - Students receive option-shuffled questions via `createQuizSession` and graded breakdowns only after submission/publication via `quiz_results`.

2. **Server-Side Secrets Only (Zero Hardcoded Client Keys):**
   - `GEMINI_API_KEY` and `IMAGEBB_API_KEY` must only be configured via Firebase Secret Manager (`firebase functions:secrets:set ...`).
   - Neither `app/` nor `admin-web/` embeds or reads raw AI/ImageBB keys.

3. **Authentication, RBAC & Account Integrity:**
   - Bootstrap Super Admin is `mdaponww2025@gmail.com` with verified email required.
   - `users/{uid}` client creation pins `role == "user"` and forbids modifying `role`, `status`, `accountStatus`, `uid`, `userId`, or `createdAt`.
   - Admin/staff actions verify active role documents in `roles/{uid}` inside both `firestore.rules` and Cloud Functions (`requireRole`), writing immutable entries to `admin_audit_logs`.

4. **Strict Non-Wagering & Financial Policy:**
   - Zero real-money Cash Deposit, Add Money, Cash Withdrawal, P2P wallet transfers, or quiz betting/staking.
   - Paid Educational Packs (`৳` BDT) represent fixed-price study content access, unlocked via Admin-issued Coupons (`redeemCoupon`), Admin Grants (`grantPackAccess`), or Non-Cash Learning Points Benefits (`redeemLearningBenefit`).
   - External payment gateways (bKash, Nagad, SSLCommerz, Google Play Billing) are never simulated and show an explicit "Not Configured / Approval Required" notice until server-verified merchant onboarding completes.

5. **Android Play Policy & SDK Startup Safety:**
   - Media/document selection in Support Chat uses Android Photo Picker (`PickVisualMedia`) and Storage Access Framework (`OpenDocument`) — zero `READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, or `READ_MEDIA_VIDEO` permissions.
   - `OnlineQuizMessagingService.ensureAutoInitDisabledOnStartup` disables FCM auto-init until user login + `POST_NOTIFICATIONS` eligibility (`TOO_MANY_REGISTRATIONS` prevention).
   - `FacebookInitProvider` is removed from `AndroidManifest.xml` with `com.facebook.sdk.AutoInitEnabled = false` and initialized on-demand only when Meta App ID & Client Token are configured (`FacebookAuthHelper.kt`).
   - Firebase App Check uses `DebugAppCheckProviderFactory` in debug builds and `PlayIntegrityAppCheckProviderFactory` in release builds.
