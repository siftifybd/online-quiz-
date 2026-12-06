# ONLINE QUIZ — Full Project Audit & Upgrade Master Plan
**Audit source:** `online-quiz.zip` supplied in this conversation  
**Audit date:** 2026-12-03  
**Purpose:** Evidence-based source-code review and implementation plan for Google AI Studio  
**Application:** ONLINE QUIZ (`com.onlinequiz`)

---

## 1. Executive Summary

The uploaded ZIP contains a substantial, multi-part project rather than a blank starter template:

1. **Android application:** Kotlin, Jetpack Compose, Material 3.
2. **Backend:** Firebase Cloud Functions (TypeScript), Firestore, Realtime Database, Firebase Storage.
3. **Admin Console:** React + Vite + TypeScript web application.
4. **Security and deployment assets:** Firestore rules, Storage rules, Realtime Database rules, indexes, Firebase configuration, tests, setup documents.

The project already contains many of the major systems that would normally be proposed as new features: authentication, quiz sessions, server-side grading, results/review, Gemini question generation, support, notifications, learning points, leaderboard, banners/sliders, theme and layout configuration, admin roles, audit logs, diagnostics and more.

**Therefore, do not rebuild the app or add duplicate modules.** The highest-value next step is to improve incomplete management workflows, verify production behavior, strengthen observability and tests, and fix the gaps identified below.

### Overall assessment

| Area | Source-code evidence | Audit assessment |
|---|---|---|
| Android app | Many feature packages and Compose screens | Substantial implementation present |
| Admin web | 34 navigation entries in source | Broad admin coverage present |
| Firebase backend | Large Functions codebase and rules | Extensive backend logic present |
| Quiz engine | Session, answer, submit, grading and result functions | Core server-side workflow present |
| Login image slider | Existing AuthHeroSlider and `placement == auth` query | Partially implemented; settings/management gaps |
| Home image slider | Existing HomeHeroSlider and home banner query | Implemented in source; management can improve |
| Testing | Android and Functions tests included | Tests exist; current execution not independently verified |
| Build reproducibility | No `gradlew` script or wrapper JAR in ZIP | Build handoff needs improvement |
| Production readiness | External setup and deployment steps remain | Must complete live Firebase and end-to-end checks |

This is a static source review. It does not prove that Firebase services are deployed, credentials are configured, production rules are active, or every screen works on a physical phone.

---

## 2. What Is Already in the Project

### 2.1 Android application

The Android source uses:
- Kotlin
- Jetpack Compose
- Material 3
- Firebase Authentication
- Cloud Firestore
- Realtime Database
- Firebase Cloud Functions
- Firebase Storage
- Firebase Cloud Messaging
- Coil image loading
- Android Navigation Compose

Feature directories found:
- `auth`
- `home`
- `explore`
- `quiz`
- `results`
- `activity`
- `profile`
- `support`
- `wallet`
- `admin`
- `main`

The app includes Bengali and English localization resources. The project documentation describes five themes and multiple accent presets.

### 2.2 Authentication

Source files include:
- `LoginScreen.kt`
- `RegisterScreen.kt`
- `ForgotPasswordScreen.kt`
- `AuthViewModel.kt`
- `AuthValidator.kt`
- `AuthComponents.kt`
- `AuthIllustrations.kt`

The project documentation and source indicate Email/Password and Google authentication, email verification and password reset. Facebook helper/configuration is present, but its app ID/client-token placeholders still require real Meta configuration. Do not treat Facebook login as production-ready until configured and tested.

### 2.3 Quiz and results

The project contains:
- Subject and category browsing
- Question bank and quiz sheets
- Quiz detail screens
- Server-created quiz sessions
- Question/option randomization
- First-answer and editable-answer policy functions
- Server-side submit and grading
- Expired-session finalization
- Results and answer review
- Regrading/report workflows
- QR code generation
- Leaderboard functions

Important backend functions are present in `functions/src/index.ts`, including session creation, answer saving, quiz submission, expiry finalization, result publication, regrading and leaderboard retrieval.

### 2.4 Gemini AI question generation

Source includes:
- Gemini draft-generation function
- Gemini connection test
- AI generation job records
- Admin AI review queue
- Draft approval and cancellation functions

The existing workflow should be retained and improved with validation, clear failure states, duplicate detection and question-quality review. AI-generated questions should remain drafts until an authorized human approves them.

### 2.5 Admin Console

The Admin Console is a React/Vite application. The navigation source contains 34 routes, covering:

**Core**
- Overview
- Users
- Admin roles
- Email verification monitor

**Content and assessment**
- Subjects
- Categories
- Question bank
- Manual question builder
- Gemini AI generator
- AI review queue
- Quiz sheets and packs
- Randomization rules

**Operations**
- Live quiz monitor
- Quiz sessions
- Results
- Regrading
- Leaderboard
- Learning points and packs
- Wallet/finance menu
- Coupons
- Sliders

**System and communications**
- Home layout builder
- Navigation builder
- Theme manager
- Notifications
- Support inbox
- Analytics
- API integrations
- Firebase diagnostics
- Security center
- Audit logs
- App configuration
- Legal/help content
- Maintenance mode
- Admin profile/logout

This is already a broad Admin Console. The priority is to make each module's actions complete, consistent, secure and testable—not to add another dashboard that duplicates it.

---

## 3. Important Finding: Login Page Image Slider Already Exists

This is a key finding from the uploaded source.

### Existing implementation evidence

1. `app/src/main/java/com/example/feature/auth/AuthComponents.kt` contains `AuthHeroSlider(...)`.
2. `LoginScreen.kt` calls `AuthHeroSlider`.
3. `RegisterScreen.kt` also calls `AuthHeroSlider`.
4. The slider receives a `List<BannerItem>`.
5. `QuizRepository.kt` has `observeAuthBanners()` querying the `banners` collection for:
   - `active == true`
   - `placement == "auth"`
6. The Admin Android panel has a slider management section with Home and Auth placement choices.
7. The Web Admin has a `BannersSection` with Home and Login/Register placement choices.
8. Firestore rules include a banner rule allowing public reads of active auth banners.

### What already works in source

- Auth banner records are separated from Home banners by the `placement` field.
- Login and Register screens both use the auth banner stream.
- Auth banner query filters active banners and checks start/end schedule in client code.
- Auth slider displays at most three remote slides.
- Auto-play currently uses a fixed 4.2-second delay.
- If no remote slides are available, the component displays local fallback illustrations.
- Admin can create a banner, choose Home/Auth placement, provide English/Bengali titles, provide an image URL or upload through the ImageBB callable, set schedule, toggle active status and delete.
- Web Admin and Android Admin both contain banner controls.

### Login slider gaps that should be addressed

| Gap | Current source behavior | Recommended improvement |
|---|---|---|
| No independent settings document | Fixed behavior in Compose | Add independent `login_slider_settings` or equivalent config |
| Fixed auto-play delay | 4.2 seconds hard-coded | Admin-configurable interval |
| No auto-play toggle | Auto-play runs unless reduced-motion | Add Admin ON/OFF |
| No transition selector | Pager animation is fixed | Add supported Fade/Slide selection |
| No Login/Register visibility controls | Same auth list is passed to both screens | Add `showOnLogin` and `showOnRegister` |
| No edit action in Web Admin | Add, toggle, delete are present | Add full edit workflow |
| No reorder workflow in Web Admin | Order is assigned from list length | Add validated ordering/reorder |
| Limited banner count | Auth query and UI cap at 3 | Make cap configurable or document fixed cap |
| No complete preview workflow | Basic list and image preview only | Add Login/Register mobile preview |
| No draft/publish separation | Banner is published when created | Add draft and publish states if needed |
| Limited upload validation | Upload proxy accepts base64 input without an evident strict size/MIME guard in the inspected function | Enforce file size, MIME, dimensions and payload limits |
| Admin refresh is manual | Web Console loads collections through `getDocs` and refresh action | Add realtime listener or reliable refresh/invalidation |
| Settings are not synchronized | No slider settings listener found in the inspected flow | Subscribe to independent settings and update live |

**Recommendation:** Extend the existing `banners` collection and `BannerItem` model carefully, or introduce a versioned settings document while keeping the existing banner records compatible. Do not replace the working auth banner query with a new collection without a migration plan.

### Suggested Login slider data design

Keep banner content and slider behavior separate:

`banners/{bannerId}`
- `placement: "auth"`
- `titleEn`, `titleBn`
- `subtitleEn`, `subtitleBn`
- `imageUrl`
- `active`
- `order`
- `startAt`, `endAt`
- `createdAt`, `updatedAt`

`app_config/login_slider_settings`
- `enabled`
- `showOnLogin`
- `showOnRegister`
- `autoPlay`
- `intervalSeconds`
- `transition`
- `swipeEnabled`
- `showIndicators`
- `infiniteLoop`
- `updatedAt`
- `updatedBy`

This is a proposed additive design, not a claim that the settings document already exists.

---

## 4. Highest-Priority Gaps and Improvements

Priorities:
- **P0:** Required before production release or before trusting the feature.
- **P1:** High-value improvement for reliability and user experience.
- **P2:** Useful enhancement after core stability.
- **P3:** Optional future feature.

### P0 — Reliability, security and release readiness

#### A. Reproducible build pipeline
The ZIP contains `gradle/wrapper/gradle-wrapper.properties`, but the inspected archive does not contain a root `gradlew` script or `gradle-wrapper.jar`.

Actions:
- Restore a complete Gradle Wrapper from the correct project Gradle version.
- Ensure GitHub Actions can build from a clean checkout.
- Pin JDK, Gradle, Android SDK and Node versions.
- Run Android unit tests, lint, debug APK build, Functions build/tests and Admin web build in CI.
- Upload build artifacts and retain test reports.
- Never commit signing passwords or private keystores.

#### B. Firebase deployment verification
The project includes Firestore, Storage and Realtime Database rules, indexes and Cloud Functions. Source presence does not prove deployment.

Actions:
- Compare deployed rules with repository rules.
- Deploy only after emulator tests pass.
- Confirm the named Firestore database is the one used by Android and Admin Web.
- Verify Functions region and app configuration.
- Check all required secrets through Firebase Secret Manager.
- Verify App Check behavior in debug and release.
- Confirm production OAuth providers and SHA fingerprints.

#### C. Security regression suite
Add automated tests for:
- User cannot grant self admin role.
- User cannot change their own role/status.
- Quiz answer keys are not readable by clients.
- User cannot submit answers to another user's session.
- User cannot submit after expiry.
- Admin-only operations reject normal users.
- Auth banners are publicly readable only when active and correctly placed.
- Home banners are not accidentally exposed through auth-only rules.
- Storage upload is limited to allowed MIME types and size.
- API secrets are never returned to clients.
- Audit logs cannot be modified by ordinary users.

#### D. Admin Web data loading
`App.tsx` uses a `safeFetch` helper with `getDocs` and a limit of 200. Errors are caught and converted to empty arrays.

This can make a permission or network failure look like an empty dataset.

Improve it:
- Preserve and display the actual loading/error state.
- Distinguish “no records” from “failed to load”.
- Add pagination rather than silently capping lists at 200.
- Add retry buttons.
- Add query-specific loading indicators.
- Use realtime listeners for critical live modules where useful.
- Avoid loading every collection at once if the Admin Console becomes large.

#### E. Role and permissions consistency
Review the role checks in:
- Admin Web authentication gate
- Firestore rules
- Cloud Functions role enforcement
- Android Admin routing

Use the same canonical role definitions and least-privilege permissions everywhere. Do not rely on a frontend email comparison as the only admin authorization mechanism.

### P1 — User learning experience

#### 1. Daily learning challenge
- One daily practice set per subject or selected topic.
- Daily completion status.
- Streak counter based on completed learning activity.
- No cash staking or cash prizes.
- Admin can schedule and publish the challenge.

#### 2. Wrong-answer notebook
- Save questions answered incorrectly.
- Filter by subject, chapter and difficulty.
- Retry incorrect questions.
- Show explanation after retry.
- Track whether the learner has mastered the question.

#### 3. Detailed answer explanations
- Correct answer
- Short explanation
- Step-by-step solution for math/science where appropriate
- Optional image/diagram
- Source/reference field for admin review
- Admin can edit explanation before publishing

#### 4. Learning analytics
- Total quizzes attempted
- Accuracy by subject
- Chapter-wise strengths and weaknesses
- Weekly/monthly progress chart
- Time spent practicing
- Improvement trend
- Avoid ranking learners only by speed

#### 5. Bookmark and saved questions
- Save a question.
- Organize by subject or custom folder.
- Practice saved questions.
- Remove bookmarks.
- Sync across devices.

#### 6. Study goals
- User chooses a daily or weekly practice goal.
- Progress bar and reminder settings.
- Optional notification reminders.
- Respect notification permission and quiet settings.

#### 7. Quiz review filters
- Review all answers
- Incorrect only
- Unanswered only
- Bookmarked questions
- Show explanation and reference
- Export/share a clean learning summary

### P1 — Admin Console improvements

#### 1. Question quality workflow
- Draft → Review → Approved → Published → Archived.
- Duplicate question detection.
- Missing answer/explanation validation.
- Difficulty and curriculum tags.
- Question source and reviewer record.
- Bulk import preview before commit.
- Rollback or archive rather than destructive deletion.

#### 2. Quiz scheduling and versioning
- Draft/published/archived states.
- Start/end time.
- Time zone handling.
- Quiz version snapshots.
- Prevent edits to an active quiz version.
- Clone quiz sheet.
- Preview as a student.

#### 3. Live quiz monitoring
- Active session count.
- Expired sessions awaiting finalization.
- Submission error rate.
- Server processing queue.
- Filter by quiz, date and status.
- Avoid exposing answer keys in monitor screens.

#### 4. User management audit
- Search and pagination.
- Account status history.
- Admin action reason required for ban/unban.
- Separate destructive delete workflow with confirmation.
- Export access controlled and logged.
- Avoid displaying unnecessary personal data.

#### 5. Notification campaign safety
- Draft and preview.
- Audience segment selection.
- Schedule and expiry.
- Test send to admin devices.
- Delivery/open metrics where available.
- Rate limits and duplicate-send protection.
- User opt-out preferences.

#### 6. Slider management completion
- Login/Register and Home settings separated.
- Edit, duplicate, delete, reorder.
- Draft/Publish.
- Preview at common phone sizes.
- Image validation and upload progress.
- Schedule validation.
- Live update status.
- Preserve old `banners` data.

#### 7. Support inbox improvement
- Ticket assignment.
- Priority and status.
- Unread count.
- Response-time tracking.
- Attachment validation.
- Internal notes separated from user-visible replies.
- Close/reopen history.

### P2 — Engagement and accessibility

- Achievement badges for learning milestones.
- Non-cash, non-transferable Learning Points.
- Optional certificates for completed learning paths.
- Accessible font scaling.
- Screen-reader labels and keyboard navigation in Admin Web.
- Reduced-motion preference.
- Dark/light theme contrast checks.
- Offline-friendly saved practice content where technically appropriate.
- Data export and account deletion request tracking.
- Help center and FAQ searchable by topic.

### P3 — Future features

- Curriculum-aligned learning paths.
- Teacher/classroom groups with consent and role controls.
- Practice plan recommendations based on quiz history.
- Question discussion or moderated explanation feedback.
- Multi-language question content.
- Admin-configurable exam templates.
- Scheduled report exports.
- Controlled A/B tests for non-critical UI improvements.

---

## 5. Existing Feature Map — Do Not Rebuild These

| Feature | Existing source location | Recommended action |
|---|---|---|
| Login/Register | `feature/auth/` | Polish and complete provider setup |
| Auth hero slider | `AuthComponents.kt` | Extend settings and admin controls |
| Home slider | `HomeComponents.kt` | Keep independent from auth |
| Home dashboard | `feature/home/` | Improve loading/error/empty states |
| Explore/subjects | `feature/explore/` | Add filters and learning progress |
| Quiz session | `feature/quiz/` + `functions/src/` | Add adversarial tests and monitoring |
| Results/review | `feature/results/` | Add wrong-answer notebook and explanations |
| Activity/notifications | `feature/activity/` + FCM service | Add preferences and campaign metrics |
| Profile/settings | `feature/profile/` | Improve privacy/export/deletion flows |
| Support | `feature/support/` | Improve ticket assignment and status |
| Learning points | `feature/wallet/` and backend points functions | Keep non-cash and non-transferable |
| Admin users/roles | `admin-web/src/components/OverviewAndUsers.tsx` | Improve audit and pagination |
| Question builder | `ContentAndQuizSections.tsx` | Add validation and review lifecycle |
| Gemini generator | `functions/src/index.ts` and Admin UI | Improve quality control and retry |
| Banners | `banners` collection and `BannersSection` | Complete management/settings |
| Themes/layout | `SystemAndIntegrationsSections.tsx` | Add preview, validation and rollback |
| Diagnostics/audit | Admin system sections | Improve actionable health checks |

---

## 6. Important Technical Findings

### 6.1 Android package configuration
- Application ID is `com.onlinequiz`.
- Android namespace is `com.example`.
- Firebase Android client configuration contains package `com.onlinequiz`.

This difference can be valid in Android, but it must remain intentional. Do not blindly rename the namespace or package during upgrades. Confirm manifest activity references, generated `R` imports and OAuth configuration before changing it.

### 6.2 Firebase client config
The ZIP includes Firebase client configuration files. Firebase client configuration is not equivalent to a service-account private key, but the project must still use strict Security Rules, App Check and API restrictions where supported.

Never upload:
- Firebase Admin service-account JSON
- Private signing keystore
- API secret values
- GitHub access tokens
- Database passwords

If any true private credential was accidentally included in a public repository, rotate it.

### 6.3 Image upload proxy
The Functions source includes an ImageBB upload callable. The inspected implementation checks authentication and role and requires the server-side key. However, the upload path should also enforce strict maximum payload size, allowed image MIME types, image dimensions and rate limits before forwarding data to the provider.

### 6.4 Banner query and settings
The Android auth banner stream currently filters active `placement == "auth"` documents, checks schedule and sorts by order in client code. The component uses a fixed auto-play interval and a three-slide cap.

Add a dedicated settings document without breaking the current `BannerItem` schema. Ensure schedule expiry is refreshed even if the app remains open across a start/end boundary.

### 6.5 Admin Web refresh behavior
The Admin Web currently loads collections through `getDocs` with a limit and a shared refresh callback. Add pagination and visible error states. Realtime subscriptions should be added only for the modules that need them; do not subscribe to every large collection indefinitely.

### 6.6 Build reproducibility
The uploaded ZIP contains wrapper properties but not the wrapper launcher script/JAR. A clean environment may not be able to run the documented Gradle commands unless Gradle is installed separately.

Add a complete Gradle Wrapper and CI verification. The audit environment did not have a `gradle` executable, so Android compilation could not be independently run here.

### 6.7 Test verification limits
The ZIP includes Android tests and Cloud Functions tests. The documentation records earlier passing runs. In this audit environment:
- The Functions dependency installation did not finish within the available execution window, so a fresh Functions build/test result could not be independently produced.
- Android Gradle could not be run because Gradle and a complete wrapper were unavailable.
- Admin Web production build was not independently verified.

Therefore, treat previous test claims in project documentation as historical project records, not as a new verification performed by this audit.

The source currently contains 34 Android `@Test` annotations in the scanned test files, while project documentation reports 32 passing tests. Reconcile the count and ensure CI output is the source of truth.

---

## 7. Recommended Implementation Roadmap

Do not ask Google AI Studio to change every subsystem in one uncontrolled pass.

### Phase 0 — Baseline and safety
1. Create a backup branch.
2. Record the current commit.
3. Run existing builds/tests and save logs.
4. Verify Firebase project/database IDs without printing secrets.
5. Confirm deployed rules and Functions.
6. Create a feature inventory and mark current behavior.

**Acceptance:** baseline report exists; no source files changed yet.

### Phase 1 — Production stability
1. Restore complete Gradle Wrapper.
2. Pin tool versions.
3. Fix Admin Web swallowed errors.
4. Add pagination.
5. Add CI for Android, Functions and Admin Web.
6. Add Firestore/Storage emulator security tests.

**Acceptance:** clean checkout builds and test reports are reproducible.

### Phase 2 — Login/Register slider completion
1. Preserve the existing `banners` collection and `BannerItem`.
2. Add independent login slider settings.
3. Add Admin edit, reorder, preview and publish.
4. Add Login/Register visibility controls.
5. Add auto-play, interval and transition settings.
6. Add image validation and upload limits.
7. Subscribe to settings and banner changes.
8. Keep Home slider data/settings independent.

**Acceptance:** admin changes are reflected in Login/Register without reinstall; Home slider is unaffected.

### Phase 3 — Learning experience
1. Wrong-answer notebook.
2. Detailed explanations.
3. Bookmarks.
4. Daily challenge and study goals.
5. Learning analytics.
6. Accessibility and reduced motion.

**Acceptance:** all features persist correctly, have empty/error/loading states and pass tests.

### Phase 4 — Admin content operations
1. Question review lifecycle.
2. Duplicate detection.
3. Quiz scheduling/versioning.
4. Live session health.
5. Support assignment and unread states.
6. Notification campaign preview/scheduling.
7. Audit history and safe rollback.

**Acceptance:** each admin action has authorization, validation, audit trail and tests.

### Phase 5 — Final QA and release
1. Run unit, integration and emulator tests.
2. Run Android lint and build.
3. Run Admin TypeScript and production build.
4. Run Functions build/tests.
5. Test fresh install, update install and offline/slow network behavior.
6. Test Bengali and English.
7. Test low-end Android screen sizes.
8. Verify production rules, App Check and OAuth.
9. Produce release notes and deployment checklist.

**Acceptance:** no known P0 issue remains; all P1 features are either implemented or explicitly deferred.

---

## 8. Google AI Studio — Master Implementation Prompt

Copy the prompt below into Google AI Studio with the existing project loaded and this audit document attached.

---

# MASTER PROMPT: ONLINE QUIZ AUDIT-DRIVEN UPGRADE

You are a senior Android, Kotlin, Jetpack Compose, Firebase, TypeScript, React and software-security engineering agent.

You are working on my existing ONLINE QUIZ project. The project already contains a native Android application, Firebase Cloud Functions, Firestore/Realtime Database/Storage rules, and a React/Vite Admin Console.

The attached audit document is based on the actual project source. Treat it as the implementation specification, but always inspect the current source code before editing because the repository may have changed since the audit.

## NON-NEGOTIABLE RULES

1. Do not rebuild the project from scratch.
2. Do not remove working features.
3. Do not duplicate existing modules.
4. Do not replace the current database schema without a backward-compatible migration plan.
5. Do not change the Android application ID.
6. Do not change package/namespace conventions without proving that the change is required.
7. Do not put API secrets or service-account credentials in Android or browser code.
8. Do not trust frontend-only role checks.
9. Do not expose quiz answer keys to clients before authorized result release.
10. Do not use mock buttons or fake success messages.
11. Do not claim a feature is complete until its real backend operation, error handling and tests exist.
12. Preserve Bengali and English localization.
13. Preserve existing navigation, login, registration and authentication providers.
14. Keep Home Slider and Login/Register Slider data and settings independent.
15. Do not enable cash deposits, cash withdrawals, peer-to-peer transfers, quiz wagers, score-based cash prizes or loss-based cash deductions. Keep any such pathways disabled and out of scope. Learning Points must remain non-cash, non-transferable and non-withdrawable.
16. Do not expose personal identifiers, credentials or private configuration in logs or generated documentation.

## STEP 1 — RE-INSPECT THE REPOSITORY

Before editing:
- Inspect Android source and Gradle files.
- Inspect Admin Web routes and components.
- Inspect Cloud Functions exports and role checks.
- Inspect Firestore, Storage and Realtime Database rules.
- Inspect existing banner model and query.
- Inspect tests and CI workflow.
- Compare actual code with the audit report.
- Identify changes already completed since the report.
- Produce a short implementation checklist with exact file paths.

Do not stop after writing a plan. Continue to implementation after the inspection.

## STEP 2 — FIX BUILD AND TEST REPRODUCIBILITY

- Restore a complete Gradle Wrapper using the version appropriate to this project.
- Pin compatible JDK, Gradle, Android SDK, Node and npm versions.
- Ensure a clean checkout can run Android tests/build.
- Ensure Functions build and tests run.
- Ensure Admin Web type-check and production build run.
- Add or repair GitHub Actions CI for all three components.
- Save test reports and build artifacts.
- Never commit signing credentials.

## STEP 3 — COMPLETE LOGIN/REGISTER SLIDER

The project already has:
- `AuthHeroSlider`
- `BannerItem`
- Auth banner query using the `banners` collection and `placement == "auth"`
- Login and Register screen integration
- Admin banner creation and active toggle

Extend this existing implementation. Do not create a duplicate slider system.

Implement:
- Dedicated Login Slider settings document.
- Enable/disable.
- Show on Login.
- Show on Register.
- Auto-play on/off.
- Configurable interval.
- Fade/Slide transition.
- Swipe on/off.
- Indicator dots on/off.
- Infinite loop on/off.
- Admin edit, duplicate, delete, reorder.
- Draft and publish states.
- Admin preview for Login and Register.
- Image upload validation and progress.
- Strict size and MIME validation.
- Schedule validation.
- Firestore realtime settings and banner synchronization.
- Fallback illustration.
- Loading, empty, offline and image-error states.
- Reduced-motion support.

Maintain the existing `banners` schema where possible. If a settings document is needed, create it additively and use safe defaults when it is absent.

Login slider must only affect Login/Register. Home slider must remain independent.

## STEP 4 — ADMIN WEB RELIABILITY

Improve:
- Visible loading and error states.
- Distinguish empty datasets from failed queries.
- Pagination for large collections.
- Retry actions.
- Safe form validation.
- Confirmation for destructive actions.
- Audit log for privileged changes.
- Realtime subscriptions only where needed.
- Role consistency across frontend, Functions and Firestore rules.

Do not silently convert every failed query to an empty array.

## STEP 5 — LEARNING FEATURES

Implement in priority order:
1. Wrong-answer notebook.
2. Detailed answer explanations.
3. Bookmark and saved questions.
4. Daily learning challenge.
5. Study goals and streaks.
6. Learning analytics.
7. Accessibility and reduced-motion improvements.

Use existing data models and backend patterns where appropriate. Do not duplicate results, activity or notification systems.

## STEP 6 — ADMIN CONTENT WORKFLOW

Improve:
- Question draft/review/approval/publish/archive lifecycle.
- Duplicate question detection.
- Question validation.
- Quiz schedule and versioning.
- Live session health monitoring.
- Support ticket assignment and status.
- Notification preview and scheduling.
- Admin audit history and safe rollback.

All privileged operations must be checked on the server.

## STEP 7 — SECURITY AND TESTING

Add tests for:
- Admin authorization.
- User privilege escalation attempts.
- Quiz session ownership.
- Answer key isolation.
- Expired session behavior.
- Banner visibility and placement.
- Slider settings permissions.
- Image upload size/type limits.
- Storage access.
- API secret isolation.
- Admin audit integrity.

Run:
- Android unit/Robolectric tests.
- Android lint.
- Android debug build.
- Functions TypeScript build.
- Functions unit tests.
- Admin Web TypeScript check and production build.
- Firestore and Storage emulator rules tests where configured.

Fix failures rather than hiding or skipping them.

## STEP 8 — REPORT ACTUAL RESULTS

At the end provide:
- Files changed.
- Features already present and preserved.
- New features implemented.
- Database/rules changes.
- Functions added/changed.
- Tests actually run and exact results.
- Build results.
- Manual Firebase Console/deployment steps.
- Known limitations.
- Features intentionally not implemented.

Never fabricate a passing build, deployed function or successful Firebase operation.

## FINAL GOAL

Upgrade the existing ONLINE QUIZ project into a reliable, secure, bilingual educational quiz platform while preserving its existing architecture and working features. Complete the Login/Register slider management first, then proceed through the prioritized roadmap in controlled phases.

---

## 9. Final Acceptance Checklist

Before calling the upgrade complete, verify:

### Login/Register Slider
- [ ] Admin can add an image.
- [ ] Admin can edit title, subtitle and image.
- [ ] Admin can enable/disable a banner.
- [ ] Admin can reorder banners.
- [ ] Admin can schedule banner visibility.
- [ ] Admin can preview before publishing.
- [ ] Login visibility is independently configurable.
- [ ] Register visibility is independently configurable.
- [ ] Auto-play interval is configurable.
- [ ] Swipe and indicators work.
- [ ] Bengali and English render correctly.
- [ ] Realtime update works.
- [ ] Home slider remains unaffected.
- [ ] Fallback works with no active banners.
- [ ] Unauthorized user cannot modify banners.

### Project reliability
- [ ] Clean checkout builds Android.
- [ ] Clean checkout builds Functions.
- [ ] Clean checkout builds Admin Web.
- [ ] Security rules tests pass.
- [ ] Existing auth still works.
- [ ] Quiz submit and grading still work.
- [ ] Results and review still work.
- [ ] Notifications and support still work.
- [ ] No secrets are committed.
- [ ] Regression tests pass.

---

## 10. Audit Conclusion

The uploaded project already has a strong feature foundation. The most important immediate findings are:

1. **Do not recreate the Login Slider:** it already exists and is connected to the auth banner data stream. Complete its Admin controls and settings.
2. **Improve build reproducibility:** restore the missing Gradle Wrapper launcher/JAR and verify clean CI.
3. **Improve Admin Web error handling and pagination:** failed reads must not appear as empty data.
4. **Strengthen image upload validation:** validate payload size, MIME type, dimensions and rate limits on the backend.
5. **Add learning features rather than duplicate finance features:** wrong-answer notebook, explanations, bookmarks, daily challenge and analytics provide more educational value.
6. **Verify all deployed Firebase configuration:** source code alone cannot prove production configuration.

This plan is intentionally additive and staged to reduce the risk of breaking existing functionality.
