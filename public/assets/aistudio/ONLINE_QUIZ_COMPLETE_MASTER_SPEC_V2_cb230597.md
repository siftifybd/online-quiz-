# ONLINE QUIZ --- Google AI Studio Master Development Specification

**Android application ID / package:** `com.onlinequiz`\
**Project type:** Native Android application with Firebase backend and a
responsive web-based Admin Console\
**Document purpose:** Give this complete specification to Google AI
Studio as the source of truth for implementation.

> **Important product and safety requirement:** This is a professional
> learning, practice, and examination platform. Quizzes must not require
> users to stake, wager, or risk deposited money. Do not implement
> paid-entry contests where a user's payment is lost or multiplied
> according to their score. Do not promise guaranteed income. If a
> rewards module is enabled, it must be optional, skill-based,
> transparently funded by a sponsor/platform budget, legally reviewed,
> and disabled by default. `Add Money` may only support separately
> approved purchases/services and must never fund quiz stakes or unlock
> cash gambling. The app must be suitable for students, including
> minors.

------------------------------------------------------------------------

## 0. Non-negotiable implementation instructions

1.  Build a **real, working Android project**, not a UI mockup,
    screenshot, prototype, or non-functional demo.
2.  Preserve every requirement in this document. Do not silently omit
    features. If a feature needs a third-party account, API key, paid
    plan, legal approval, or manual configuration, implement its
    settings/status UI and clearly document the exact prerequisite.
3.  Before coding, inspect the repository and identify the current
    framework, build files, Firebase setup, and existing functionality.
    Do not overwrite working code without reason.
4.  Use **native Android Kotlin + Jetpack Compose** for the Android app.
    Package/application ID must be exactly `com.onlinequiz`. Use
    Material 3, Navigation Compose, lifecycle-aware state, ViewModel,
    coroutines, and a repository/data-source architecture.
5.  Provide a responsive Admin Web Console as a separate web application
    or module if the repository supports it. The Android app must not
    expose privileged admin features to ordinary users. Admin access
    must be enforced by Firebase Auth + server-verified custom
    claims/roles and Firestore Rules, never by hiding a button or
    checking a hard-coded email on the client.
6.  Use Firebase Authentication, Cloud Firestore, Cloud Functions (or a
    trusted backend), Firebase Cloud Messaging, and Firebase App Check
    where supported. Use Firebase Storage only for user-uploaded media
    where needed.
7.  Never place Gemini, ImageBB, payment provider secrets, Firebase
    service-account JSON, FCM service-account credentials, or other
    private keys in the APK, frontend source, Git repository, logs, or
    Firestore documents readable by clients. Store secrets in
    server-side Secret Manager / Cloud Functions configuration. Admin UI
    may accept a key and send it securely to a protected backend
    endpoint; show only masked key metadata afterwards.
8.  Do not claim that AI-generated code is complete until it has been
    built, installed, tested, and the acceptance checklist at the end
    has passed.
9.  Use current stable, mutually compatible Android Gradle Plugin,
    Gradle wrapper, Kotlin, JDK, Android SDK, and library versions at
    implementation time. Do not guess versions or use obsolete versions.
    Pin compatible versions in version catalogs/build files and include
    Gradle wrapper files. Target the currently required Play Store API
    level at release time; document the chosen versions.
10. Support source builds from Android Studio and, where feasible,
    Termux/command-line environments. Do not promise that every Android
    Gradle build will work on every phone. Include a GitHub Actions
    build workflow as a reproducible cloud-build alternative.
11. Add Bangla (`bn`) and English (`en`) localization for every
    user-facing string, validation message, notification, and Admin
    Console label. No hard-coded single-language strings in screens.
12. Build accessible, responsive, polished UI with loading, empty,
    error, offline, permission-denied, and retry states on every
    data-driven screen.
13. Use transactions, idempotency keys, server timestamps, audit logs,
    and strict validation for all sensitive mutations.
14. Do not fabricate API availability. Where a provider requires
    approval, merchant onboarding, billing, or a paid plan, show "Not
    configured / approval required" until verified.

------------------------------------------------------------------------

## 1. Product vision

Create **ONLINE QUIZ**, a modern bilingual online examination and quiz
platform for school, college, university, competitive-exam, and
general-knowledge practice.

Core capabilities: - Student/User app with Home, Subjects, Quiz
Marketplace/Catalogue, Quiz Session, Results, Answer Review, Activity,
Notifications, Wallet/Rewards (feature-flagged), Profile, Settings, and
Support Chat. - Admin console with complete user, subject, category,
question bank, quiz sheet, random quiz generation, timer, result,
notification, support, theme, navigation, API integration, audit, and
system management. - Admin-created question sheets and optional
Gemini-assisted draft generation. - Each user receives a distinct
server-generated randomized question set/session when they start an
available quiz. - The quiz timer is controlled by the quiz configuration
and enforced by server timestamps. - Answers are saved according to the
selected answer policy; the default exam policy is
**lock-on-first-selection**. Admin can choose a policy per exam before
publishing, but users must see it before starting. - Results clearly
classify Correct, Incorrect, and Skipped answers. - Push notifications,
in-app notices, and optional SMS provider integration. - Optional
rewards module is disabled by default and can be enabled only for
transparent, sponsor/platform-funded educational incentives. No paid
quiz entry, wager, stake, or loss-based payout.

## 2. Technology and architecture

### Android

-   Kotlin
-   Jetpack Compose + Material 3
-   Navigation Compose
-   MVVM / clean modular architecture
-   Kotlin Coroutines + Flow
-   Hilt or another maintained DI framework
-   Firebase Android SDK via Firebase BoM
-   DataStore for non-sensitive local preferences
-   Room only if offline caching is genuinely needed
-   Android `FLAG_SECURE` on exam screens where appropriate

### Backend

-   Firebase Authentication: email/password, Google sign-in, and
    Facebook sign-in if the current Firebase provider configuration and
    Facebook app setup are completed.
-   Cloud Firestore: users, roles, subjects, question banks, quiz
    sheets, sessions, answers, results, notifications, support tickets,
    settings, audit logs.
-   Cloud Functions / trusted backend: random question selection,
    session creation, timer validation, grading, result publication,
    reward eligibility, FCM dispatch, API-key testing, import
    processing.
-   Firebase Cloud Messaging (FCM): push notifications.
-   Firebase App Check: protect supported Firebase resources.
-   Firebase Storage: support attachments and approved question images.
-   Firebase Hosting (optional): Admin Console hosting.
-   Secret Manager: Gemini, ImageBB, SMS, and payment-provider secrets.

### Architecture flow

Android/Web client → Firebase Authentication → authorized Cloud
Functions/backend → Firestore/Storage/FCM/external providers.

Clients must never write authoritative quiz scores, correct answers,
wallet balances, role claims, or payment statuses directly.

------------------------------------------------------------------------

## 3. Visual identity, themes, and design system

### Brand direction

Premium academic technology / modern examination arena. The interface
should feel trustworthy, focused, calm, fast, and polished---not like a
gambling app.

### Theme system

Provide at least **4 selectable themes**: 1. Midnight Navy (default):
`#0B1220`, surfaces `#111C2E`, accent `#F5B942`. 2. Royal Indigo:
`#17153A`, surfaces `#242153`, accent `#8B8CF6`. 3. Emerald Focus:
`#092B26`, surfaces `#123C34`, accent `#42C99A`. 4. Light Academic:
background `#F5F7FB`, surfaces `#FFFFFF`, text `#172033`, accent
`#315CE8`.

Provide system default (follow Android light/dark setting) plus manual
Light/Dark selection. Theme selection must persist per user. Admin can
set the default theme and enable/disable available themes. Do not make
every color independently editable in ways that destroy contrast;
provide a controlled brand palette editor with accessible contrast
checks.

### Design tokens

-   Typography: readable Bangla and English fonts; use a
    bundled/open-licensed Bangla font such as Noto Sans Bengali where
    licensing permits.
-   Spacing: consistent 4/8/12/16/20/24 dp scale.
-   Rounded cards: 16--24 dp.
-   Buttons: clear hierarchy, 48 dp minimum touch target.
-   Use subtle elevation, gradients sparingly, clear status colors, and
    consistent iconography.
-   Add skeleton loaders, animated progress, page transitions, button
    feedback, and restrained Lottie/Compose animations.
-   Avoid excessive motion; respect Android Reduce Motion/accessibility
    preferences.
-   Provide a branded splash screen and a short, lightweight intro
    animation. Do not use a large unlicensed video or block app startup
    with a long animation.

### Motion

-   Splash: logo reveal, subtle geometric/question-mark motion, then
    route to onboarding or Home.
-   Home cards: subtle fade/slide.
-   Quiz: progress animation and smooth question transitions; no
    distracting effects during timed exams.
-   Results: animated score ring/bar and correct/incorrect counters.
-   Notification badge: subtle pulse.
-   All animations must be performant and optional/reduced when
    accessibility settings request it.

------------------------------------------------------------------------

## 4. Localization and language settings

Support Bangla and English throughout the app and Admin Console. - First
launch: choose Bangla or English; default may follow device language. -
Settings: Language → বাংলা / English. - Persist selection locally and in
user preferences. - Translate dates, numbers, validation, empty states,
accessibility descriptions, notification text, and emails. -
Admin-created content may have separate Bangla and English
title/description/question fields. If one language is missing, show the
available language and mark it clearly. - Do not machine-translate exam
questions at runtime without Admin review.

------------------------------------------------------------------------

## 5. Authentication, verification, and account security

### Screens

-   Splash
-   Welcome / onboarding
-   Sign in
-   Create account
-   Verify email
-   Forgot password
-   Reset password confirmation
-   Account blocked / suspended
-   Session expired

### Methods

-   Email + password
-   Google sign-in
-   Facebook sign-in only after Meta/Firebase configuration is
    completed.

### Email verification flow

1.  Register with email/password.
2.  Send Firebase verification email.
3.  Until verified, show a dedicated Verify Email screen; do not allow
    access to protected quiz/reward features.
4.  Include Resend Verification Email with cooldown and rate limiting.
5.  When the user returns to the app, refresh Firebase user state and
    re-check `emailVerified`; use lifecycle-aware polling/refresh with a
    reasonable interval. Do not rely on a fixed two-second promise.
6.  On verified status, refresh token/user profile and navigate to Home.
7.  Include "Open email app", "I have verified", and "Change email"
    actions.
8.  Forgot password sends Firebase password-reset email and shows a
    generic response to avoid account enumeration.
9.  Sign out must revoke local session and clear protected cached data.
10. Admin accounts require stronger protection (MFA where available),
    custom claims, audit logs, and least-privilege roles.

### Roles

-   `user`
-   `support_agent`
-   `quiz_editor`
-   `moderator`
-   `finance_viewer` (only if optional non-staking rewards/approved
    purchases are enabled)
-   `admin`
-   `super_admin`

Only trusted server/admin tooling may assign custom claims. Never let a
user update their own role.

------------------------------------------------------------------------

## 6. User app navigation and screen inventory

Use a bottom navigation bar with five primary destinations: 1. Home 2.
Explore 3. Results 4. Notifications 5. Profile

Wallet, Activity, Support, Settings, and Rewards (if enabled) are
accessible from Home shortcuts and Profile/More menu. Keep navigation
configurable by Admin only within safe predefined slots; Admin must not
be able to hide essential security, privacy, sign-out, or account
controls.

### 6.1 Home screen

Order: - Top app bar: logo, greeting, profile avatar, notification icon
with unread badge. - Optional admin-managed promotional image
slider/banner. If disabled, it must not reserve blank space. - Quick
action cards: Continue Learning, Explore Quizzes, My Results,
Activity. - Subject/category grid. - Featured quizzes. - Recently added
quizzes. - Upcoming scheduled exams. - Daily practice challenge (free,
non-staking). - Recent result summary. - Rewards shortcut only when
Admin feature flag is enabled and reward program is configured. -
Announcements / notices. - Footer/help shortcut.

Admin controls: - Slider enable/disable, ordering, image, title,
subtitle, deep link, schedule, audience, and visibility. - Home section
visibility/order. - Featured quiz selection. - Announcement content and
schedule. - Quick-action visibility within allowed options.

### 6.2 Explore / Subjects

Subject cards and categories: - বাংলা - English - গণিত / Mathematics -
পদার্থবিজ্ঞান / Physics - রসায়ন / Chemistry - জীববিজ্ঞান / Biology - ICT -
সাধারণ জ্ঞান / General Knowledge - বাংলাদেশ বিষয়াবলি - আন্তর্জাতিক
বিষয়াবলি - ইতিহাস - ভূগোল - ধর্ম ও নৈতিক শিক্ষা (only neutral curriculum
content and appropriate review) - Sports - Competitive Exam - Custom
Admin-created subjects

Each subject page: - Search - Filters: Free/Premium (premium means
approved content/service access only, never wager entry), difficulty,
duration, question count, newest, popularity. - Quiz cards with title,
description, level, question count, duration, availability, language,
attempt limit, and access type. - Quiz detail page with rules, timer,
answer-lock policy, marks, negative marking (if enabled), syllabus,
start date, end date, and accessibility information. - Show clearly
whether a quiz is available, scheduled, closed, or already attempted.

### 6.3 Quiz session / exam screen

-   Show exam title and instructions before Start.
-   Confirm timer, question count, marking scheme, attempt limit, and
    answer-lock policy.
-   Server creates unique session and randomized question list.
-   Show question number, progress, server-authoritative remaining time,
    question text/image, four options A/B/C/D, previous/next if
    permitted, question palette, and submit.
-   Admin may set answer policy:
    -   `lock_on_first_select` (default): first selected answer is saved
        and cannot be changed.
    -   `editable_until_submit`: user may change before final
        submission. The selected policy must be shown before the exam
        begins.
-   For lock-on-first-select, persist each first selection immediately
    via a trusted endpoint; subsequent changes are rejected server-side.
    Do not rely only on client UI disabling.
-   Unanswered questions are Skipped, not silently counted as Incorrect.
-   When timer expires, server rejects late answers and finalizes
    session. Client auto-submit is only a convenience; server expiry is
    authoritative.
-   If connection is lost, show reconnect state and preserve only valid
    server-accepted answers. Admin must define whether the exam pauses
    on network loss; default is no pause, with clear warning before
    starting.
-   Prevent duplicate submissions using idempotency keys.
-   Never send correct answers to the client before the attempt is
    finalized.

### 6.4 Result screen

Show: - Score and percentage - Correct count - Incorrect count - Skipped
count - Total marks - Time taken - Accuracy - Pass/fail if configured -
Rank only if a fair ranking rule is configured - Reward result only if
optional reward feature is enabled and eligible - Review Answers
button - Explanation button - Download/share result certificate (only if
Admin enables and certificate is verifiable) - Retake button only if
attempts remain - Back to subject / Home

### 6.5 Answer Review

For every question: - Question number and text - User selected answer -
Correct answer - Status: Correct / Incorrect / Skipped - Explanation -
Marks awarded/deducted - Report question button - Admin correction
notice if a question was later invalidated. Correct answers remain
hidden until result release time if Admin schedules delayed release.

### 6.6 Results dashboard

-   Overview cards: total attempts, average score, best score, completed
    exams.
-   Result history list with date, subject, score, status.
-   Filters by subject, date, score, and status.
-   Performance charts by subject and over time.
-   Weak-topic analysis only when enough reliable data exists.
-   Export/share result where allowed.
-   No public exposure of personal results without explicit consent.

### 6.7 Activity

-   Quiz started/completed
-   Results published
-   Certificates
-   Notifications read
-   Support ticket updates
-   Optional reward ledger events
-   Filter and search.

### 6.8 Notifications

-   In-app notification center with All, Exams, Results, Announcements,
    Account, Support categories.
-   Read/unread state, mark all read, delete/archive if allowed,
    notification preferences.
-   Push permission request at a contextual moment; explain why before
    Android permission prompt.
-   If permission denied, app still works and in-app notices remain
    available.
-   FCM token registration/refresh handled securely; tokens are per
    installation and can be removed on logout.
-   Admin can target all users, selected users, subjects, language, or
    user segment only with authorization and rate limits.
-   Schedule, preview, test send, send, cancel scheduled campaign,
    history, and delivery/open metrics only where supported.
-   Do not expose an editable "FCM server key" field. Use server-side
    service credentials/Cloud Functions.

### 6.9 Wallet and optional rewards

-   Wallet is hidden when feature flag is off.
-   If enabled, show a clear ledger: available eligible rewards, pending
    rewards, paid rewards, and history.
-   Rewards must be sponsor/platform-funded educational incentives,
    optional, transparent, and subject to legal review.
-   No paid quiz entry, stake, wagering, loss of deposited money, or
    score-multiplied deposit.
-   No "Add Money" balance can be used to enter a cash-prize contest.
-   Any approved purchase/payment is a separate commerce transaction,
    not an investment or earning deposit.
-   Withdrawal/payout is disabled until provider, legal, age, and
    compliance requirements are reviewed and approved. For minors, do
    not enable cash payout without legally appropriate adult/guardian
    and provider approval.
-   Never auto-credit a user balance based solely on client claims or a
    screenshot.
-   If real payments are later authorized, use a licensed/approved
    provider integration and server-side verified webhooks. Do not store
    card/MFS PINs or OTPs.

### 6.10 Profile

-   Avatar, display name, email, verified badge, phone (optional),
    preferred language.
-   Edit profile.
-   Account security and active sessions.
-   Linked Google/Facebook providers.
-   Quiz statistics.
-   Certificates.
-   Notification preferences.
-   Privacy controls and data export/delete request.
-   Help & Support.
-   Settings.
-   Terms, Privacy Policy, About.
-   Sign out.

### 6.11 Settings

-   Language: Bangla/English.
-   Theme: System, Light, Dark, and enabled Admin themes.
-   Notification preferences: push categories, in-app, optional SMS
    (only after consent).
-   Sound and haptics.
-   Reduce motion.
-   Text size/accessibility.
-   Privacy and security.
-   Linked accounts.
-   Change password / reset password.
-   Manage sessions.
-   Support Chat.
-   FAQ.
-   Terms and Privacy.
-   App version and diagnostics.
-   Delete account request.
-   Sign out.

### 6.12 Support chat

-   User-to-support conversation with ticket ID.
-   Text messages, image/file attachments with strict size/type
    validation.
-   Upload attachments to Firebase Storage with private access rules.
-   Read receipts, timestamps, typing indicator only if implemented
    reliably.
-   Ticket categories, priority, status: Open / In Progress / Waiting /
    Resolved.
-   Admin/support agent inbox, assignment, internal notes (never visible
    to user), canned replies, search, close/reopen.
-   Rate limiting, spam reporting, attachment malware scanning where
    feasible.
-   Do not promise SMS from this chat; messages are in-app unless an
    approved external notification provider is configured.

------------------------------------------------------------------------

## 7. Quiz engine and question bank

### 7.1 Admin question bank

Question fields: - `questionId` - subject/category - topic/subtopic -
language - question text - optional image URL/storage path - options
A/B/C/D (support more options only if explicitly designed) - correct
option (server-only field) - explanation - difficulty:
easy/medium/hard - marks - negative marks - source/reference -
createdBy - status: draft/review/approved/archived -
createdAt/updatedAt - tags - version

### 7.2 Manual question entry

Admin form: - Select subject/category/topic/language/difficulty. - Enter
question. - Enter A/B/C/D. - Select correct answer. - Add explanation. -
Add image optionally. - Preview. - Save Draft / Submit for Review /
Publish. - Validation for missing options, duplicate question, invalid
correct option, and empty explanation if required.

### 7.3 Bulk import

-   CSV/JSON template download.
-   Upload file.
-   Parse and validate.
-   Show row-by-row errors and preview.
-   Duplicate detection.
-   Admin confirmation before import.
-   Keep import job history and rollback capability where safe.
-   Gmail/Google Drive import is optional and must use a narrow,
    user-selected file/document scope. Do not request full Gmail mailbox
    access merely to import questions.

### 7.4 Gemini AI question assistant

-   Admin enters topic, subject, language, difficulty, question count,
    syllabus, and target age/grade.
-   Gemini generates **draft** MCQs with four options, answer key,
    explanation, and optional source suggestions.
-   Validate schema and remove malformed output.
-   Admin reviews/edits/approves before publishing.
-   AI-generated factual answers must be reviewed; never assume Gemini
    is always correct.
-   Keep prompt, model, generation timestamp, and reviewer audit record.
-   Avoid generating copyrighted exam papers verbatim. Generate original
    questions.
-   Rate-limit usage and show estimated usage/cost if available.

### 7.5 Random session generation

-   Admin creates a quiz sheet/configuration with question bank, count,
    difficulty distribution, duration, marks, negative marking,
    attempts, availability, answer policy, and result release policy.
-   Backend verifies enough eligible questions exist.
-   Use server-side cryptographically secure random selection without
    replacement.
-   Optionally shuffle option order and remap the correct option
    privately on the server.
-   Each session gets unique `sessionId`, `sheetCode`, and immutable
    question snapshot/version.
-   Store the answer key only in server-protected data, never in
    client-readable session documents.
-   Different users receive independent random sets. Avoid repeats
    within the same session.
-   If the bank has insufficient questions, fail gracefully and tell
    Admin exactly how many are missing.
-   Store a snapshot so edits to the bank do not change an active exam.

### 7.6 Timer and submission

-   Server stores `startedAt`, `expiresAt`, `durationSeconds`, and
    session status.
-   Client displays countdown derived from server time offset; server
    validates every answer and submission.
-   Admin timer changes apply to future sessions only.
-   Expired sessions are finalized by a scheduled/backend process or on
    the next trusted request; do not depend solely on a phone timer.
-   Auto-submit unanswered questions as Skipped.
-   One final result per session; use transaction/idempotency.
-   Handle app pause, process death, reconnect, and duplicate taps.

### 7.7 Answer policy

Default: `lock_on_first_select`. - When user selects A/B/C/D, backend
accepts the first answer for that question and locks it. - Subsequent
answer changes are rejected. - UI clearly displays "Answer saved and
locked". - Admin can choose `editable_until_submit` before publishing,
if needed for a practice mode. - Never silently change a user's answer.

### 7.8 Grading

-   Backend compares accepted answers with private answer key.
-   Correct, incorrect, and skipped are separate.
-   Apply marks and negative marking only if clearly disclosed before
    start.
-   If a question is invalidated, Admin must create an audited
    correction/regrade action; all affected results are recalculated
    consistently.
-   AI may provide explanations, but final grading must use the
    Admin-approved answer key, not a live AI guess.

### 7.9 QR code and sheet code

-   Generate a real QR code locally/server-side using a maintained QR
    library.
-   QR encodes only a non-secret URL/deep link or opaque `sheetCode`,
    not correct answers or personal data.
-   Include human-readable sheet code.
-   Scan opens the quiz details or authorized result lookup screen.
-   Result lookup requires authentication and ownership/authorization; a
    code alone must not reveal private results.
-   Prevent code guessing with random opaque IDs, rate limits, and
    access checks.

------------------------------------------------------------------------

## 8. Gemini integration and API settings

### Important transport correction

Do **not** claim Gemini works through a custom WebSocket unless the
selected official API explicitly supports that exact transport. Use the
supported Gemini API over HTTPS with streaming responses (for example,
server-to-server streaming/SSE where supported by the chosen SDK). The
app may display a live connection/status indicator, but "WebSocket
connected" must not be faked.

### Admin → Settings → Integrations → Gemini

Fields/actions: - API key input (masked). - "Get API Key" external link
to the official Google AI Studio API key page. - Save/Update/Remove. -
Test Connection. - Test Generation. - Connection status: Not Configured
/ Testing / Connected / Error / Disconnected. - Last test time, model
name, safe error message, usage counters if available. - Model selection
from server-supported models, not arbitrary invented model names. -
Usage limit, daily quota, admin-only access. - Prompt templates for
question generation. - Never show the full key after saving. - Store key
in Secret Manager/backend secret store, not Firestore or Android app. -
Only super_admin can manage the key. - A status light must reflect a
real backend test result, not merely whether text exists in a field. -
Provide "Get API Key" link to `https://aistudio.google.com/app/apikey`
(verify current official destination during implementation).

### Gemini backend

-   Callable/HTTP Cloud Function validates super_admin.
-   Read key from Secret Manager.
-   Call official Gemini API using supported SDK/REST.
-   Stream generated draft to Admin UI if supported.
-   Validate JSON schema and store as draft.
-   Apply quotas, abuse controls, timeout, retry with backoff, and audit
    logs.
-   Do not send Gemini API key to browser/mobile clients.

------------------------------------------------------------------------

## 9. Image integration and banner slider

### ImageBB (optional)

-   Admin settings: ImageBB API key (masked), Get API Key link, Test
    Upload, status, disconnect.
-   Official link should be verified during implementation; likely
    `https://api.imgbb.com/` / official ImageBB API documentation.
-   Upload images through a protected backend proxy if the key must
    remain secret.
-   Prefer Firebase Storage for private/user attachments; ImageBB only
    for public promotional images if its terms and privacy fit.
-   Validate file size, MIME type, dimensions, and content.
-   Store resulting URL and metadata; do not store secrets in Firestore.

### Home slider

Admin can: - Enable/disable. - Add/edit/delete slides. - Upload/select
image. - Set title/subtitle. - Set destination/deep link. - Set order. -
Schedule start/end. - Choose audience/language. - Preview. - If disabled
or no active slides, hide the entire slider container.

------------------------------------------------------------------------

## 10. Admin Console --- complete navigation and controls

Admin console should be a responsive desktop/tablet/mobile web dashboard
with collapsible sidebar, top bar, search, language/theme switcher,
notifications, profile, and breadcrumb.

### Main navigation

1.  Overview Dashboard
2.  User Management
3.  Roles & Admin Management
4.  Subjects & Categories
5.  Question Bank
6.  AI Question Generator
7.  Quiz Sheet Management
8.  Live Quiz Monitor
9.  Quiz Sessions
10. Results & Regrading
11. Leaderboard
12. Rewards (feature-flagged; disabled by default)
13. Coupon Management
14. Banner / Slider Management
15. Notification Center
16. Support Inbox
17. Reports & Analytics
18. Integrations / API Settings
19. Theme & UI Builder
20. Navigation Builder
21. App Configuration
22. Security Center
23. Audit Logs
24. Maintenance Mode
25. Legal / Content Pages

### 10.1 Overview dashboard

Cards/charts: - Total users, verified users, active users. - New
registrations. - Quiz sheets published. - Active quiz sessions. -
Completed attempts. - Average score. - Most popular subjects. - Question
bank counts by difficulty/language. - Pending support tickets. -
Notification campaign summary. - Optional reward budget/ledger only if
enabled. - Recent admin activity. All charts must use real
Firestore/backend aggregates, not hard-coded sample data.

### 10.2 User management

-   Search by UID/email/display name.
-   View profile and verification state.
-   View quiz history and support history.
-   Suspend/restore with reason and audit.
-   Delete/deactivate only through compliant workflow.
-   Do not expose passwords, tokens, or private credentials.
-   Admin cannot impersonate users without a separately audited,
    policy-approved support feature.

### 10.3 Admin and role management

-   Invite admin.
-   Assign least-privilege roles.
-   Enable/disable admin.
-   MFA status.
-   Role permission matrix.
-   Audit all role changes.
-   Only super_admin can assign super_admin.
-   Role claims updated by trusted backend/Admin SDK.

### 10.4 Subject/category management

-   Create/edit/archive category.
-   Bangla/English names and descriptions.
-   Icon, color token, order, visibility.
-   Parent/child categories.
-   Assign subjects and question tags.

### 10.5 Quiz sheet management

-   Create/edit/duplicate/draft/publish/archive.
-   Select question bank and distribution.
-   Count, duration in seconds, marks, negative marks, attempts.
-   Schedule and availability.
-   Answer policy.
-   Result release.
-   Free/access-controlled content configuration.
-   Preview randomized sample.
-   Validate bank sufficiency.
-   Publish confirmation and audit.

### 10.6 Live quiz monitor

-   Active sessions count.
-   Session status and expiry.
-   Accepted answer counts, without exposing private answer key.
-   Connectivity/heartbeat where implemented.
-   Force-close only with reason and audit.
-   Do not let Admin silently alter a running session's timer or
    answers.

### 10.7 Results management

-   Search/filter by user, sheet, date, status.
-   View answer breakdown.
-   Publish/unpublish results with audit.
-   Regrade after approved question correction.
-   Export CSV/PDF.
-   Protect personal data in exports.

### 10.8 Coupon management

-   Create coupon code.
-   Bangla/English description.
-   Discount/benefit type for approved non-wagering service purchases
    only.
-   Start/end dates, usage limit, per-user limit, eligible service,
    status.
-   Server-side validation and one-time redemption.
-   No coupon can create a paid quiz stake or cash-prize entry.

### 10.9 Notification management

-   Compose bilingual title/body.
-   Select audience.
-   Deep link to quiz/result/notice.
-   Schedule/send/test.
-   Preview.
-   Campaign history.
-   FCM is sent by trusted backend using Firebase Admin SDK credentials.
-   Admin must not paste an FCM legacy server key into the client.
-   Provide in-app notice publishing even if push permission is denied.

### 10.10 Support management

-   Inbox, assignment, status, priority, tags.
-   Reply, attachment preview/download with authorization.
-   Internal notes.
-   Canned replies.
-   Search and audit.

### 10.11 Theme & UI Builder

-   Enable/disable predefined themes.
-   Set default theme.
-   Configure controlled accent palette.
-   Home section ordering/visibility.
-   Slider controls.
-   Safe navigation menu configuration.
-   Preview changes before publish.
-   Version and rollback published configuration.
-   Do not allow Admin to hide privacy, security, account deletion, or
    sign-out actions.

### 10.12 Navigation Builder

-   Configure allowed menu item visibility, label, icon, and order.
-   Bangla/English labels.
-   Feature flags determine whether Rewards/Wallet is shown.
-   Never dynamically execute arbitrary code or arbitrary deep links
    from Admin content.

### 10.13 API / Integration settings

Cards: - Gemini AI - ImageBB - Firebase/FCM status (diagnostic only;
credentials managed server-side) - SMS provider (optional) - Email
delivery (Firebase Auth email templates / approved email provider) -
Analytics/crash reporting (optional) For every integration: - Get API
Key / official documentation link. - Masked credential input where
appropriate. - Save securely through backend. - Test Connection. - Test
Feature. - Connect/Disconnect. - Real status indicator and last-tested
timestamp. - Safe diagnostic output. - Never expose secrets in API
responses, logs, or client bundles.

------------------------------------------------------------------------

## 11. API and service prerequisites

### Required / core

-   Firebase project with Android app registered using `com.onlinequiz`.
-   `google-services.json` placed only in the Android app module and
    excluded from public repositories if repository policy requires; it
    is Firebase client configuration, not a service-account private key,
    but still protect project configuration and security rules.
-   Firebase Authentication providers enabled.
-   Firestore database and rules.
-   Cloud Functions deployment and billing plan appropriate to selected
    functions.
-   FCM configured through Firebase Admin SDK on backend.
-   App Check configured for production.

### Optional integrations

-   Gemini API: official Google AI Studio key; server-side only. Link:
    `https://aistudio.google.com/app/apikey`.
-   ImageBB: optional public image hosting; verify official API
    documentation and terms before use. Prefer Firebase Storage for
    private files.
-   SMS gateway: choose a legitimate provider available in the target
    country; account, sender ID approval, and per-SMS charges may apply.
    Do not invent credentials.
-   Facebook Login: Meta developer app, OAuth configuration, valid
    redirect/package configuration, and Firebase provider setup.
-   Google Login: OAuth client setup and SHA fingerprints as required.
-   Email templates: Firebase Authentication templates; custom
    domain/deliverability may require DNS setup.
-   Payment/payout integration: not required for core exam app. Do not
    enable until legally and commercially approved.

### "Get API Key" behavior

Every optional API card should have: - Official "Get API Key" button
opening the verified official provider page. - "Documentation" link. -
Masked key field. - Save / Test / Disconnect. - Live state based on
backend response. - Never show a fake WebSocket indicator. - For
server-side streaming, show `Connecting`, `Streaming`, `Connected`,
`Error`, `Disconnected` only when the actual HTTP stream/backend state
supports it.

------------------------------------------------------------------------

## 12. Email, push, and SMS templates

Provide Bangla and English templates for: - Verify email - Password
reset - Account security alert - New quiz announcement - Quiz reminder -
Result published - Support reply - Admin announcement - Optional reward
eligibility update

Use Firebase Auth for verification and password reset. Avoid exposing
whether an email exists in password-reset responses.

SMS is optional and must be consent-based, rate-limited, and used only
through a configured approved provider. Do not send marketing SMS
without required consent.

------------------------------------------------------------------------

## 13. Security, privacy, and compliance

-   Firestore Rules deny all by default; allow only required
    authenticated access.
-   Correct answers and answer keys are server-only.
-   Users can read/write only their own profile fields and authorized
    session responses.
-   Users cannot update roles, scores, balances, verification state, or
    payment status.
-   Admin authorization is verified server-side.
-   Use App Check where supported.
-   Use rate limiting for login, resend verification, quiz generation,
    answer submission, coupon redemption, support messages, and API
    tests.
-   Use secure random IDs and idempotency.
-   Validate all inputs server-side.
-   Keep audit logs for Admin actions.
-   Do not log API keys, passwords, OTPs, tokens, or sensitive personal
    data.
-   Use HTTPS/TLS.
-   Use least-privilege Storage Rules.
-   Provide privacy policy, terms, consent, data export/delete request.
-   Define data retention and account deletion behavior.
-   Do not collect unnecessary contacts, SMS inbox, call logs, or Gmail
    mailbox data.
-   `FLAG_SECURE` can discourage/disable normal Android screenshots and
    screen recording on protected screens, but cannot prevent
    photography by another device or guarantee protection on every
    device. Do not claim perfect anti-cheat.
-   Show permission explanations and request Android runtime permissions
    only when needed.
-   Make notification permission optional; app remains usable if denied.
-   Review age, education, privacy, financial, and local regulatory
    requirements before release.

------------------------------------------------------------------------

## 14. Firestore data model (minimum)

Suggested collections (adapt names consistently): - `users/{uid}` -
`user_preferences/{uid}` - `roles/{uid}` or custom claims (authoritative
roles must be server-managed) - `subjects/{subjectId}` -
`categories/{categoryId}` - `question_banks/{bankId}` -
`questions/{questionId}` (answer key protected from clients) -
`quiz_sheets/{sheetId}` - `quiz_sessions/{sessionId}` (client-safe
fields only) - `quiz_sessions/{sessionId}/responses/{questionId}` -
`quiz_results/{resultId}` - `notifications/{notificationId}` -
`user_notifications/{uid}/items/{notificationId}` -
`fcm_installations/{installationId}` (owner-scoped token record) -
`support_tickets/{ticketId}` -
`support_tickets/{ticketId}/messages/{messageId}` -
`banners/{bannerId}` - `coupons/{couponId}` -
`coupon_redemptions/{redemptionId}` - `app_config/{documentId}` -
`integration_status/{integrationId}` (no secret values) -
`admin_audit_logs/{logId}` - `question_import_jobs/{jobId}` -
`reward_programs/{programId}` and `reward_ledger/{entryId}` only if
approved feature flag is enabled.

Every record should include appropriate `createdAt`, `updatedAt`, owner
IDs, status, and version fields. Use server timestamps. Avoid storing
large arrays in a single document; use subcollections/pagination.

------------------------------------------------------------------------

## 15. Suggested Cloud Functions / backend endpoints

Implement typed request/response contracts and tests: -
`createUserProfile` - `setAdminRole` (super_admin only) -
`verifyUserAccess` - `createQuizSession` - `getQuizQuestions` (question
text/options only; no answer key) - `saveFirstAnswer` -
`updateEditableAnswer` (only for editable mode) - `submitQuiz` -
`finalizeExpiredQuiz` - `calculateAndStoreResult` - `publishResult` -
`requestQuestionRegrade` - `generateGeminiQuestionDraft` -
`validateAndImportQuestionFile` - `testGeminiConnection` -
`saveGeminiSecret` - `testImageBBConnection` - `sendPushCampaign` -
`publishInAppNotice` - `createSupportTicket` - `sendSupportMessage` -
`redeemCoupon` - `requestAccountDeletion` - `exportUserData`

For every function: - Validate Firebase ID token and role. - Validate
request schema and size. - Apply rate limits. - Use idempotency for
mutations. - Return safe error codes. - Never trust client-provided
score, answer key, timer, role, balance, or provider payment status.

------------------------------------------------------------------------

## 16. Android project structure

Use a maintainable structure similar to:

``` text
app/
  src/main/
    java/com/onlinequiz/
      OnlineQuizApp.kt
      MainActivity.kt
      core/
        navigation/
        theme/
        localization/
        security/
        common/
      data/
        model/
        repository/
        remote/
        local/
      domain/
        usecase/
      feature/
        auth/
        home/
        explore/
        subjects/
        quiz/
        results/
        answerreview/
        activity/
        notifications/
        wallet/
        profile/
        settings/
        support/
      di/
    res/
      values/
      values-bn/
      drawable/
      mipmap/
  google-services.json
functions/
  src/
  test/
admin-web/
  src/
firestore.rules
firestore.indexes.json
storage.rules
firebase.json
.github/workflows/android-build.yml
gradle/
  wrapper/
```

Adapt package folders while keeping the application ID exactly
`com.onlinequiz`.

------------------------------------------------------------------------

## 17. Build, release, and automation

-   Include Gradle wrapper (`gradlew`, `gradlew.bat`, wrapper
    JAR/properties).
-   Include `gradle/libs.versions.toml` or consistent dependency version
    management.
-   Use compatible JDK/AGP/Gradle/Kotlin versions verified together.
-   Include debug and release build types.
-   Configure release signing through environment secrets; never commit
    keystore/passwords.
-   Add GitHub Actions workflow:
    -   checkout
    -   setup verified JDK
    -   setup Android SDK
    -   configure Firebase client config securely
    -   run unit tests
    -   run lint
    -   build APK/AAB
    -   upload artifact
-   Document commands:
    -   `./gradlew test`
    -   `./gradlew lint`
    -   `./gradlew assembleDebug`
    -   `./gradlew assembleRelease`
    -   `./gradlew bundleRelease`
-   Include Termux notes and limitations. Android SDK/Gradle builds on a
    phone may fail due to memory, storage, unsupported host tools, or
    dependency availability; recommend GitHub Actions as a reliable
    build path.
-   Provide APK output path and build logs.
-   Do not state "APK ready" unless the artifact was actually built.

------------------------------------------------------------------------

## 18. Testing requirements

### Unit tests

-   Random question selection without replacement.
-   Difficulty distribution.
-   Option shuffle mapping.
-   Correct/incorrect/skipped grading.
-   Negative marking.
-   Timer expiry.
-   Answer lock-on-first-select.
-   Editable answer mode.
-   Duplicate submit idempotency.
-   Coupon validation.
-   Role permission checks.
-   Localization coverage.

### Integration tests

-   Register → verify email → login.
-   Google login.
-   Facebook login when configured.
-   Forgot/reset password.
-   User cannot access Admin.
-   Admin creates category and question bank.
-   Gemini draft → review → publish.
-   Random quiz session per user.
-   Timer expiry and auto-finalization.
-   Answer review.
-   FCM test send and in-app notice.
-   Support attachment authorization.
-   API key save/test without client exposure.

### Security tests

-   User cannot read answer keys.
-   User cannot write scores or roles.
-   User cannot extend timer.
-   User cannot submit after expiry.
-   User cannot submit twice for extra credit.
-   User cannot read another user's result.
-   Non-admin cannot access Admin endpoints.
-   Secrets never appear in APK/source/logs/Firestore client-readable
    docs.

------------------------------------------------------------------------

## 19. Delivery checklist / definition of done

Do not call the project complete until all applicable items pass:

-   [ ] Android package is `com.onlinequiz`.
-   [ ] App builds with included Gradle wrapper.
-   [ ] Bangla and English are complete.
-   [ ] Four themes plus system/light/dark preference work.
-   [ ] Splash and restrained animations work.
-   [ ] Email registration/login works.
-   [ ] Email verification gate and resend work.
-   [ ] Forgot/reset password works.
-   [ ] Google sign-in works after OAuth setup.
-   [ ] Facebook sign-in works after Meta setup, or is clearly marked
    not configured.
-   [ ] Role-based Admin authorization is server-enforced.
-   [ ] Home, Explore, subject pages, quiz details work.
-   [ ] Admin can create/edit/archive subjects and categories.
-   [ ] Admin can manually create MCQs.
-   [ ] Bulk import validates and previews.
-   [ ] Gemini generation creates drafts only and requires review.
-   [ ] Gemini key is stored server-side and test status is real.
-   [ ] Image integration is optional and secrets remain server-side.
-   [ ] Slider enable/disable and ordering work.
-   [ ] Each user receives a unique randomized session.
-   [ ] Timer is server-authoritative.
-   [ ] Answer lock policy works exactly as configured.
-   [ ] Correct/incorrect/skipped grading works.
-   [ ] Result and Answer Review work.
-   [ ] QR code and sheet code do not expose private results.
-   [ ] Notifications work in-app; push works when permission/provider
    is configured.
-   [ ] SMS is clearly optional and provider-dependent.
-   [ ] Support chat and protected attachments work.
-   [ ] Settings/profile/privacy/sign-out work.
-   [ ] Optional rewards remain disabled unless explicitly configured
    and compliant.
-   [ ] No paid quiz stake, wagering, or loss-based cash payout exists.
-   [ ] Firestore/Storage Rules and App Check are tested.
-   [ ] Unit, integration, lint, and security tests pass.
-   [ ] GitHub Actions produces an APK/AAB artifact.
-   [ ] Setup guide documents every required Firebase/API configuration.

------------------------------------------------------------------------

## 20. Required Google AI Studio execution workflow

Work in stages and keep the repository buildable after each stage. Do
not generate the entire app as one giant unverified code dump.

### Stage 1 --- Repository audit and implementation plan

Inspect files, identify existing code, confirm target framework, list
missing Firebase configuration, and produce a file-by-file plan. Do not
delete existing work.

### Stage 2 --- Foundation

Create Android project, package `com.onlinequiz`, Gradle wrapper/version
catalog, theme system, localization, navigation, and CI build workflow.
Build immediately.

### Stage 3 --- Firebase and authentication

Configure Firebase, email verification, Google login, optional Facebook
login, role security, and Firestore rules. Test before proceeding.

### Stage 4 --- User experience

Implement Home, Explore, Subjects, Quiz details, Results, Answer Review,
Activity, Notifications, Profile, Settings, and Support.

### Stage 5 --- Admin Console

Implement Admin login/authorization, dashboard, user management,
category management, question bank, quiz sheet builder, result
management, notifications, support, theme/navigation builder, API
settings, and audit logs.

### Stage 6 --- Quiz engine

Implement server-side random selection, immutable sessions, server
timer, answer policy, auto-submit, grading, result publication, QR/sheet
code, and tests.

### Stage 7 --- Integrations

Implement Gemini server-side integration, optional ImageBB, FCM,
optional SMS, and real connection tests. Never fake connection status.

### Stage 8 --- Hardening and delivery

Run tests, lint, security checks, build APK/AAB, fix errors, provide
exact build output paths, Firebase deployment instructions, API setup
links, and a final feature verification report.

### Final instruction to AI Studio

Treat this document as the full product specification. Do not remove or
downgrade requirements to make a quick demo. If a requirement cannot be
implemented because a credential, provider approval, billing plan, or
legal decision is missing, implement the complete UI/configuration
boundary, mark it "Not configured", explain the exact missing
prerequisite, and continue with all other working features. Never
fabricate successful integration. Keep a `IMPLEMENTATION_STATUS.md` file
listing each requirement as Not Started / In Progress / Implemented /
Tested / Blocked, with evidence and remaining actions. The final
response must include changed files, architecture, setup steps, test
results, build commands, and known limitations.

---

# ONLINE QUIZ — MASTER SPECIFICATION V2 EXPANSION
## Full UI/UX Blueprint, Navigation, Admin Control Matrix, Wallet/Points, API Center, Motion Design and Implementation Contract

**This V2 expansion is additive.** It does not cancel or replace the requirements in the original specification above. Read both parts as one mandatory document. Where a later section clarifies security or age-appropriate operation, follow the stricter rule.

## 21. Product scope and non-negotiable safety boundary

ONLINE QUIZ is a professional educational examination, practice and assessment platform. It is not a betting, wagering, investment, gambling or money-making application.

The following are prohibited in this implementation:
- Users must not pay money to stake on a quiz result.
- A user's deposited money must never be reduced, forfeited, multiplied or returned according to their score.
- Do not implement paid-entry contests, score-based cash winnings, loss-based payouts, cash betting pools or user-to-user money transfers.
- Do not provide Add Money, cash deposit, cash withdrawal or cash wallet functions for quiz participation.
- Do not describe quiz participation as earning guaranteed money.
- Do not use AI to decide monetary rewards or determine a user's cash entitlement.

The Wallet destination described below is a **Learning Points & Benefits wallet**, not a bank account or stored-value account. Points are non-cash, non-transferable, non-withdrawable, cannot be purchased, cannot be staked and cannot be converted to money. They may be used only for explicitly configured educational benefits such as unlocking a free practice pack, a badge, a certificate template or a learning resource. Keep the points feature disabled by default until configured by an authorized administrator.

If the product owner later wants to sell a fixed-price educational course or content pack, treat it as a separate ordinary commerce feature. It must not be connected to quiz scoring, chance, ranking, points staking or cash prizes. Do not implement payment processing in this teen-oriented build; document any future adult/legal/provider review as a separate prerequisite.

## 22. Complete user-app information architecture

### 22.1 Primary bottom navigation
1. **Home** — dashboard, banners, quick actions, featured content.
2. **Explore** — subjects, categories, quiz catalogue and search.
3. **My Results** — score history, analytics and answer review.
4. **Notifications** — push/in-app messages and announcements.
5. **Profile** — account, activity, points wallet, settings and support entry.

Use consistent icons, selected-state indicator, bilingual labels and unread badges. Preserve tab state where appropriate. Admin may configure labels/order/visibility only within safe predefined slots. Home, security, privacy, account deletion and sign-out must never be hidden. Disabled features must disappear without leaving blank space.

### 22.2 Secondary routes
All Subjects; Subject Details; Category Details; Quiz Catalogue; Quiz Details/Instructions; Quiz Session; Submission Confirmation; Result Details; Answer Review; Performance Analytics; Activity History; Learning Points Wallet; Points History; Coupons/Learning Benefits; QR Scanner; Sheet Code Lookup; Support Inbox; Support Conversation; Help Centre/FAQ; Profile Edit; Account Security; Language; Appearance/Themes; Notification Preferences; Privacy & Data; About; Terms & Privacy Policy; Logout Confirmation.

## 23. Detailed screen-by-screen UI/UX design

### 23.1 Splash and first-launch experience
Use a full-screen dark navy-to-indigo gradient, centered ONLINE QUIZ logo, animated open-book/question-mark motif, short logo reveal, subtle icon motion, app name and tagline. Target about 1.5–2.5 seconds, but never delay app startup artificially. Use native Compose or licensed lightweight Lottie assets, respect reduced-motion settings, and show a loader only during real initialization.

### 23.2 Home screen
Top-to-bottom layout:
1. Top bar: logo, greeting/name, profile avatar, notification bell with unread badge.
2. Optional admin-managed image slider.
3. Welcome/learning summary card with real completed-quiz/streak data.
4. Quick actions: Start a Quiz, Explore Subjects, My Results, Activity.
5. Subject shortcuts in a responsive grid.
6. Continue Learning.
7. Featured quizzes.
8. Newly published quizzes.
9. Upcoming examination schedule.
10. Daily free practice challenge.
11. Performance snapshot.
12. Admin announcements.
13. Optional Learning Benefits card only when enabled.
14. Help & Support shortcut.

Every card must have a real action. Add skeleton, empty, offline and retry states. Hide the slider completely if disabled, empty or outside schedule. Admin-configured section order must be validated against an allowlist.

### 23.3 Explore and subjects
Include বাংলা, English, গণিত/Mathematics, পদার্থবিজ্ঞান/Physics, রসায়ন/Chemistry, জীববিজ্ঞান/Biology, ICT, সাধারণ জ্ঞান/General Knowledge, Bangladesh Affairs, International Affairs, History, Geography, Literature, Science, Computer Science, Competitive Exam Preparation and Admin-created subjects.

Explore tools: search with suggestions/recent searches, category chips, filters for subject, category, language, difficulty, duration, question count and availability, and sorting by newest/popular/recommended.

Subject cards show icon, bilingual title, short description, available quiz count and progress. Subject detail pages show description, categories, quiz lists, topic progress, search and useful empty states.

### 23.4 Quiz cards and details
Quiz cards show title, subject/category, difficulty, MCQ count, duration, language, availability, attempt allowance and Start/View Details. Details show syllabus, objectives, marks, negative marking if enabled, schedule, attempt limit, answer policy, result release timing, network requirements and accessibility notes. Require acknowledgement of exam rules before start and clearly disclose answer locking.

### 23.5 Examination interface
Use a distraction-free layout: title, server-synchronized countdown, connection state, progress bar, question number, question card, options A–D, locked/selected state, question palette and submit action. No ads or distracting motion during exams.

Default answer policy is `lock_on_first_select`. Save the first selection through a trusted backend endpoint and reject later changes server-side. If `editable_until_submit` is enabled for a practice mode, disclose it before start. Unanswered questions are Skipped. Server timestamps enforce expiry; client auto-submit is only a convenience. On connection loss, preserve only server-accepted answers and show reconnect status. Prevent duplicate submission with idempotency keys. Never send answer keys before result release. `FLAG_SECURE` may discourage screenshots but cannot guarantee capture prevention.

### 23.6 Result detail
Show animated score ring, score/total/percentage, Correct/Incorrect/Skipped counters, time, accuracy, configured pass/fail, fair rank only if enabled, topic breakdown, publication time, Review Answers, Explanations, certificate/share if verifiable, Retake if allowed, Report Question and Home/Explore actions. Backend-approved answer keys control grading.

### 23.7 Results dashboard
Summary cards for attempts, completed quizzes, average and best score; filters by date/subject/category/status; searchable history; score trend; subject analytics; topic strengths; authorized export/share. Do not publicly expose minors' results by default.

### 23.8 Activity
Timeline includes registration/verification, safe login events, quiz started/submitted, result published, certificate, coupon redemption, non-cash points, support updates and profile/security changes. Add filters, search and pagination. Never expose tokens or private admin notes.

### 23.9 Notifications
Categories: All, Exams, Results, Announcements, Account, Support and optional Learning Benefits. Include read/unread, mark read/all read, deep links, archive where allowed, preferences, refresh and pagination. Explain notification value before requesting Android permission. If denied, in-app notifications remain functional. Settings shows OS permission state and opens Android notification settings. FCM uses Firebase Admin SDK on the backend; never expose an editable server key.

### 23.10 Learning Points Wallet (non-cash)
Design a premium rounded card with available points, “Learning Points — not cash” label, earned/redeemed summary, immutable activity list, educational benefits, coupon redemption and explanation.

Allowed: admin grants points for transparent educational campaigns; backend grants configured learning milestones; user redeems points for non-cash educational benefits; admin reverses an erroneous grant with an audit reason. All operations use backend transactions and an immutable ledger.

Not allowed: cash deposits, Add Money, withdrawals, transfers, purchased points, quiz staking, cash conversion, monetary rewards or score-linked financial settlement. A future fixed-price educational content checkout is a separate feature requiring appropriate adult/guardian, provider and legal review; it must not use this points wallet.

### 23.11 Coupons
User sees available coupons, details, expiry, eligibility, redeem action and history. Admin creates/disables codes, sets bilingual descriptions, validity, usage caps and eligible non-wagering educational benefits. Server validates redemption. Coupons cannot fund stakes or cash contests.

### 23.12 Profile
Profile header shows avatar, name, email, verification badge and account status. Features: edit profile/photo, optional phone, creation date, preferred language, Results, Activity, optional Points Wallet, Certificates, Coupons, Notification Preferences, Theme, Account Security, Change Password, Connected Providers, Privacy & Data, Export Data, Account Deletion, Help & Support, About, Terms, Privacy Policy and Logout. Re-authenticate sensitive changes. Never expose passwords.

### 23.13 Settings
Sections:
- Account: profile, email verification, password/security, connected providers.
- Appearance: themes, Light/Dark/System, approved accent palette, animation intensity/reduced motion, font size.
- Language: বাংলা / English.
- Notifications: OS permission, exam reminders, result alerts, announcements, support replies, quiet hours.
- Privacy: policy, terms, data export/deletion, consent.
- Support: live chat, ticket, FAQ, report problem.
- About: version, build, licenses, contact.
- Sign out.

All switches and settings must persist and work.

### 23.14 Support chat
Modern ticket inbox with Open/Waiting/Resolved/Closed states; user/support bubbles; timestamps; delivery/read status when supported; text and safe image/PDF/document attachments; upload progress/retry; subject/category/priority; ticket create/close/reopen; FAQ suggestions; push/in-app reply alerts. Internal admin notes are never visible to users. Validate MIME and size server-side, use scoped Storage Rules, and block executable attachments.

## 24. Theme system — five themes and semantic colors

Provide five predefined themes plus System mode:
1. Midnight Navy — default.
2. Royal Indigo.
3. Emerald Focus.
4. Light Academic.
5. Sunset Coral.

Semantic tokens: `background`, `surface`, `surfaceVariant`, `primary`, `onPrimary`, `secondary`, `onSecondary`, `accent`, `textPrimary`, `textSecondary`, `outline`, `success`, `warning`, `error`, `info`, `disabled`, `overlay`.

Suggested palette:

| Theme | Background | Surface | Primary | Secondary / Accent |
|---|---|---|---|---|
| Midnight Navy | `#0B1220` | `#111C2E` | `#F5B942` | `#6EA8FE` |
| Royal Indigo | `#11102B` | `#201D48` | `#8B8CF6` | `#5BC0EB` |
| Emerald Focus | `#092B26` | `#123C34` | `#42C99A` | `#A7E8BD` |
| Light Academic | `#F5F7FB` | `#FFFFFF` | `#315CE8` | `#13A89E` |
| Sunset Coral | `#211326` | `#33203A` | `#FF8A4C` | `#F45B83` |

Verify WCAG contrast. Do not rely on color alone to communicate status. Admin may enable themes, choose default and set controlled accessible accent tokens. User preference persists and syncs. Provide preview/reset. Never accept arbitrary CSS/JS or inaccessible color combinations.

## 25. Motion design
Use a consistent restrained motion system: logo reveal, short fade/slide screen transitions, subtle card entrance, button press/ripple, slider swipe, score ring, one-time chart animation, notification badge pulse, support upload progress and skeleton shimmer. Quiz answer selection must be immediate and calm. No flashing countdown. Respect reduced-motion and low-end devices. Avoid large autoplay videos and continuous per-item animation.

## 26. Admin Console — full navigation

Admin Console is a separate protected responsive web dashboard, not an ordinary user route inside the Android app.

Sidebar:
1. Overview
2. User Management
3. Admin & Roles
4. Email Verification Monitor
5. Subjects
6. Categories
7. Question Bank
8. Manual Question Builder
9. Gemini AI Question Generator
10. AI Review Queue
11. Quiz Sheet Management
12. Randomization Rules
13. Live Quiz Monitor
14. Quiz Sessions
15. Results Management
16. Answer Review & Regrading
17. Leaderboard Configuration
18. Learning Points / Benefits
19. Coupon Management
20. Home Slider / Banner
21. Home Layout Builder
22. Navigation Builder
23. Theme Manager
24. Notification Centre
25. Support Inbox / Live Chat
26. Reports & Analytics
27. API & Integrations
28. Firebase Diagnostics
29. Security Centre
30. Audit Logs
31. App Configuration
32. Legal / Help Content
33. Maintenance Mode
34. Admin Profile / Logout

### 26.1 Overview
Real metrics: total/verified/unverified/active users, registrations, subjects, approved questions, AI drafts awaiting review, published sheets, active sessions, completed attempts, results pending publication, average score, open tickets, notification campaigns and integration health. Charts for registration, subject attempts, score distribution, question language/difficulty and support workload. Display update time and loading/error states.

### 26.2 User management
Search by UID/email/name; filter verification/status/date/role; view profile, quiz history, result history and tickets; resend verification with cooldown; suspend/restore with reason; initiate deletion; export authorized reports. Never show passwords or raw tokens. No silent impersonation.

### 26.3 Admin roles
Roles: `super_admin`, `admin`, `quiz_editor`, `moderator`, `support_agent`, `analyst`. Build a permission matrix for user management, question management, publish, AI review, results, regrading, notifications, support, themes/navigation, integrations and audit logs. Only super_admin grants privileged roles. Use custom claims set by trusted backend and MFA where supported.

### 26.4 Verification monitor
Show verified/unverified counts, filters, status, last resend time and safe delivery errors where available. Resend via rate-limited backend action. Do not allow manual marking of email verified; Firebase Auth is authoritative.

### 26.5 Subjects/categories
Create/edit/archive; bilingual names/descriptions; allowlisted icon; palette token; parent category; order; visibility; featured state; question tags; preview.

### 26.6 Manual question builder
Fields: subject, category, topic, language, difficulty, question, optional image, options A–D, protected correct option, explanation, marks, optional negative marks, source note, status and version. Actions: add/edit/duplicate/preview/validate/approve/archive/import/export/report review. Validate exactly four options for standard MCQ and one correct option. Detect duplicates. Never publish unreviewed AI content.

### 26.7 Gemini generator
Inputs: subject, category, topic, syllabus, grade/age band, language, difficulty, count, type, explanation requirement and source guidance. Backend checks role/quota/secret, calls official Gemini API, streams only through supported transport, validates JSON, saves drafts and sends them to review. Admin edits and approves before publication. Record model, prompt version, request ID, timestamp and reviewer. Gemini is not guaranteed correct.

### 26.8 Quiz sheet builder
Fields: bilingual title, subject/category, instructions, bank, count, difficulty distribution, duration, marks, negative marks, attempts, schedule, result release, answer policy, shuffle rules, network-loss policy, status and optional future approved fixed-content access flag. Actions: create, draft, duplicate, preview, validate pool, schedule, publish, close, archive. Validate sufficient approved questions.

### 26.9 Random sessions
Backend uses cryptographically secure random selection without replacement. Each session gets opaque session ID/sheet code and immutable snapshot. Keep answer key server-only. Do not promise disjoint question sets when bank is too small; guarantee no repeats within a session and disclose pool size. Use idempotency and audit metadata.

### 26.10 Live monitor
Show session ID, opaque code, restricted user identifier, sheet, start/expiry, status, accepted answer count and safe heartbeat. Allow view summary and force-close only with reason/audit. No silent answer edits or timer changes.

### 26.11 Results/regrading
Search by sheet/session/user/date; view breakdown; publish/delay; regrade only after documented correction; record before/after score, reason, approver and timestamp; notify affected users; protected CSV/PDF export. No direct client score writes.

### 26.12 Learning Points admin
Feature flags `learning_points_enabled=false` and `educational_benefits_enabled=false` by default. Admin configures non-cash points/benefits, grants with reason, reverses errors with reason, views immutable ledger and abuse alerts. No cash, deposits, withdrawals, transfers, purchased points, wagering or cash prizes.

### 26.13 Coupons
Create code/campaign, bilingual description, eligible educational benefit, validity, total/per-user caps, audience, status, preview, analytics and audit.

### 26.14 Slider manager
Image, bilingual title/subtitle, safe internal destination, schedule, audience, language, order, enable/disable and alt text. Add/edit/preview/reorder/publish/disable/archive. Hide immediately after config refresh when disabled. Use Firebase Storage for private assets; ImageBB only for public assets after review.

### 26.15 Home layout builder
Toggle/reorder allowlisted sections, select featured subjects/quizzes, bilingual headings, phone preview, publish version and rollback. Never accept arbitrary executable code.

### 26.16 Navigation builder
Configure allowed labels, order, icon from allowlist and optional feature visibility. Never hide Home, privacy, security, legal, account deletion or logout.

### 26.17 Theme manager
Enable/disable five themes, choose default, approved accents, Light/Dark/System, preview, contrast validation, publish and rollback. No raw CSS/JS.

### 26.18 Notifications
Compose bilingual title/body, category, audience, safe deep link, preview, test-send, schedule, send, cancel and campaign history. Use backend Firebase Admin SDK for FCM. Publish in-app notices even if push permission is denied.

### 26.19 Support inbox
Assign agents, set priority/tags, reply, send allowed attachments, internal notes, status, search, canned replies and audit. Internal notes are private.

### 26.20 Reports/security/audit
Reports: growth, subject popularity, completion, score distribution, question quality, AI usage, support workload and points summary if enabled. Security: admin activity, role changes, App Check, rate limits, failed privileged actions and deletion/export requests. Audit fields: actor UID/role, action, target, timestamp, request ID, reason, safe before/after diff and outcome. Never log secrets.

## 27. API & Integrations Centre

Every card shows provider/purpose, Required/Optional, status, masked credential field if applicable, Get API Key, Documentation, Save/Update, Test Connection, Test Feature, Connect/Disconnect, last test and safe diagnostics. Status colors: grey Not Configured, amber Testing, green Connected after a real successful backend test, red Error, grey Disconnected. Never infer success from a non-empty field.

### 27.1 Gemini
Get API Key: `https://aistudio.google.com/app/apikey`. Verify current official documentation during implementation. Save through authenticated super_admin backend endpoint into Secret Manager. Show masked metadata only. Test connection and structured MCQ generation. Display real model ID and quota only if available. Apply limits and audit.

**Transport:** Do not invent or force WebSocket. Use official Gemini API HTTPS request/streaming support. If streaming is supported, stream to Admin UI using the supported server-to-client transport (such as SSE/authenticated streaming HTTP). If WebSocket is not officially supported by the chosen endpoint, do not label it WebSocket. UI states: Idle, Connecting, Generating, Streaming, Completed, Error, Cancelled. The quiz-taking app must not use live Gemini to grade answers; use approved answer keys.

### 27.2 ImageBB
Optional public promotional-image hosting only. Verify official API/key page and documentation at implementation time. Test a small upload. Keep key server-side. Prefer Firebase Storage for support attachments/private files. Validate MIME, size and dimensions. Fall back to Firebase Storage if configured.

### 27.3 Firebase diagnostics
Show Auth, Firestore, Functions, Storage, App Check and FCM health without exposing secrets. `google-services.json` is client configuration; Admin service-account credentials are private and must never be bundled in APK.

### 27.4 FCM
No legacy server-key field. Send via Cloud Functions/Cloud Run with Firebase Admin SDK. Admin may test-send to an authorized admin installation. Users may deny OS permission and still use in-app notices.

### 27.5 OAuth
Google requires OAuth setup, package and SHA fingerprints. Facebook requires Meta Developer app and Firebase provider setup. Show missing setup and exact instructions. Never claim enabled before a real test.

### 27.6 SMS/email
Firebase Auth handles verification/reset by default. Optional SMS requires a provider, approval, consent and may cost money. Do not invent a free API. Add rate limits. Verify official links before showing Get API Key.

### 27.7 Payment providers
Payment integration is not part of this build. Do not add automatic/manual deposits, wallet top-ups, withdrawals, quiz entry payments or score-linked settlement. A future fixed-price educational resource checkout is separate and requires adult/legal/provider review; it cannot connect to scores or Learning Points.

## 28. Authentication flows
Registration validates fields, creates Firebase Auth account, creates profile, assigns `user` only, sends verification email and routes to Verify Email. Show masked email, resend cooldown, Open Email App, I Have Verified, Change Email and Logout. On resume/manual refresh reload Firebase user and check `emailVerified`. Refresh token/profile after verification. Do not promise exactly two-second sync; use reasonable refresh/backoff and user-triggered check.

Login authenticates, reloads user, gates unverified accounts where required, handles suspended/disabled status, routes verified users to Home and restores valid sessions. Logout signs out and clears protected local data. Password reset uses Firebase and generic confirmation to prevent account enumeration. Google/Facebook use real OAuth and handle cancellation, disabled provider, network failure and safe account linking.

## 29. Firestore data model expansion
Use/normalize:
- `users/{uid}`
- `user_preferences/{uid}`
- `subjects/{subjectId}`
- `categories/{categoryId}`
- `question_banks/{bankId}`
- `questions/{questionId}` (answer key protected)
- `quiz_sheets/{sheetId}`
- `quiz_sessions/{sessionId}` (client-safe fields only)
- `quiz_sessions/{sessionId}/responses/{questionId}`
- `quiz_results/{resultId}`
- `notifications/{notificationId}`
- `user_notifications/{uid}/items/{notificationId}`
- `fcm_installations/{installationId}`
- `support_tickets/{ticketId}`
- `support_tickets/{ticketId}/messages/{messageId}`
- `banners/{bannerId}`
- `home_layouts/{versionId}`
- `navigation_configs/{versionId}`
- `theme_configs/{versionId}`
- `coupons/{couponId}`
- `coupon_redemptions/{redemptionId}`
- `learning_points_accounts/{uid}` (non-cash only)
- `learning_points_ledger/{entryId}` (immutable)
- `educational_benefits/{benefitId}`
- `integration_status/{integrationId}` (no secrets)
- `admin_audit_logs/{logId}`
- `question_import_jobs/{jobId}`
- `gemini_generation_jobs/{jobId}`
- `app_config/{documentId}`

Use server timestamps, schema versions, pagination and subcollections. Never expose answer keys.

## 30. Backend endpoints
Implement typed validated endpoints:
- Auth/profile: `createUserProfile`, `getMyProfile`, `updateMyProfile`, `requestAccountDeletion`, `exportUserData`, `setAdminRole`.
- Quiz: `createQuizSession`, `getQuizQuestions`, `saveFirstAnswer`, `updateEditableAnswer`, `submitQuiz`, `finalizeExpiredQuiz`, `calculateAndStoreResult`, `publishResult`, `requestQuestionRegrade`.
- Gemini: `testGeminiConnection`, `generateGeminiQuestionDraft`, optional `streamGeminiGeneration`, `cancelGeminiGeneration`, `approveQuestionDraft`, `saveGeminiSecret`, `removeGeminiSecret`.
- Media: `testImageBBConnection`, `uploadPublicBanner`, `uploadSupportAttachment`, `deleteAuthorizedMedia`.
- Notifications: `registerInstallation`, `removeInstallation`, `sendPushCampaign`, `publishInAppNotice`, `markNotificationRead`.
- Support: `createSupportTicket`, `sendSupportMessage`, `assignSupportTicket`, `updateSupportStatus`.
- Points: `getLearningPointsBalance`, `grantLearningPoints`, `redeemLearningBenefit`, `reverseLearningPointsEntry`.
- Configuration: `publishHomeLayout`, `publishNavigationConfig`, `publishThemeConfig`, `getPublicAppConfig`.

Every function verifies ID token/role/ownership, validates schema and size, rate-limits, uses idempotency for mutations, returns safe errors and never trusts client score, answer key, timer, role, points balance or payment status.

## 31. Security and threat tests
Deny-by-default Firestore/Storage Rules. Users only access permitted own profile/session/results. Users cannot set role, verification, points, scores or admin permissions. Answer keys remain server-only. Session responses accepted only through backend. Support attachments are participant-scoped. Integration secrets never returned. Public config contains safe UI values only. Admin writes require verified claims. App Check and emulator tests required.

Test attempts to: self-assign admin; read answer keys; submit after expiry; change locked answer; duplicate submit; forge score; read another user's result via guessed sheet code; read another user's attachment; call admin APIs as user; retrieve API secrets from logs/Firestore; create duplicate ledger entries by retry.

## 32. Build system and APK delivery
Package exactly `com.onlinequiz`. Commit Gradle Wrapper and use version catalog. Select mutually compatible stable AGP, Gradle, Kotlin, Compose, Firebase BoM and JDK versions by checking official compatibility at implementation time. Set current required compile/target SDK. Document minSdk. Include debug/release variants, secure GitHub Actions signing secrets, reviewed R8 rules and reproducible build where feasible.

GitHub Actions: push/PR/manual trigger; checkout; setup documented JDK and Android SDK; Gradle cache; wrapper validation; unit tests; lint; assembleDebug; assembleRelease only with signing secrets; upload actual APK/AAB artifacts and test summary. Never claim artifact exists unless verified.

Termux: provide best-effort phone instructions, detect limitations, document SDK/JDK/memory requirements and give GitHub Actions alternative. Do not promise every Gradle build works on every phone. Report actual artifact path only after successful build.

## 33. Suggested repository layout
```text
ONLINE-QUIZ/
  app/src/main/java/com/onlinequiz/
    OnlineQuizApp.kt
    MainActivity.kt
    core/{navigation,theme,localization,common,security}/
    data/{model,repository,remote,local}/
    domain/usecase/
    feature/{splash,onboarding,auth,home,explore,subjects,quiz,results,activity,notifications,wallet,coupons,profile,settings,support}/
    di/
  functions/src/{auth,quiz,gemini,media,notifications,support,points,admin,shared}/
  admin-console/src/{pages,components,features,services,localization}/
  firestore.rules
  storage.rules
  firestore.indexes.json
  firebase.json
  .github/workflows/android-build.yml
  gradle/libs.versions.toml
  gradlew
  README.md
  IMPLEMENTATION_STATUS.md
  SECURITY.md
  FIREBASE_SETUP.md
  API_SETUP.md
  TEST_PLAN.md
```
Adapt to existing project conventions; do not create duplicate competing app modules.

## 34. Acceptance checklist

Authentication: registration, email verification, resend cooldown, verified/unverified login gate, reset, Google/Facebook if configured, logout, session restore, role security.

UI: all screens responsive, five themes, complete Bangla/English, splash animation, reduced motion, loading/empty/error/offline states, accessible contrast/touch targets.

Quiz: subject/category browsing, manual questions, AI draft/review/approval, randomized session, four-option MCQ, server-enforced lock, editable mode if configured, server timer, auto-finalization, correct/incorrect/skipped, protected answer key, QR/code authorization, results and review.

Admin: real dashboard, user/roles, verification monitor, subject/category, question bank, quiz builder, live monitor, results, notifications, support, theme/navigation/home layout, API status, audit.

Other: in-app notifications, permission handling, support chat/attachments, profile/settings, non-cash points feature flag, coupons, ImageBB/Storage, Gemini server-side, secrets protected, no deposit/staking/cash-out.

Build/security: Firestore/Storage tests, App Check, rate limits, idempotency, audit, unit/integration tests, lint, debug APK, verified GitHub artifact, release signing docs and Termux limitations.

## 35. Mandatory Google AI Studio execution prompt

You are the lead Android engineer, Kotlin/Jetpack Compose specialist, Firebase architect, Admin Console developer, security engineer and QA lead for ONLINE QUIZ.

Read this entire Markdown document from beginning to end, including the original specification and this V2 expansion. Treat both parts as one mandatory source of truth.

Execution rules:
1. Inspect the entire supplied repository and all existing files.
2. Identify whether it is native Android, web or hybrid; do not assume.
3. Preserve working features; explain before replacing anything.
4. Produce a file-by-file plan and dependency compatibility report.
5. Implement in phases and keep the project buildable after each phase.
6. Build native Kotlin/Compose app with package `com.onlinequiz`.
7. Implement a separate protected Admin Console where supported.
8. Implement Firebase Auth, Firestore, Functions, Storage, FCM and App Check.
9. Implement every screen and real action; no decorative nonfunctional buttons.
10. Use official Gemini API transport; do not fake WebSocket; keep key server-side.
11. Use ImageBB only for appropriate public images; Firebase Storage for private attachments.
12. Implement randomization, timer, answer locking, grading and results on trusted backend.
13. Keep AI questions Draft until human approval.
14. Keep Learning Points non-cash and disabled by default. Do not implement deposits, withdrawals, wagers, paid quiz stakes or score-based cash payouts.
15. Never embed API keys, service-account JSON, FCM secrets or signing keys in APK/repository.
16. Never invent credentials, provider availability, tests or build results.
17. Missing configuration must show “Not configured” with exact setup steps.
18. Verify stable compatible Gradle/AGP/Kotlin/JDK/SDK versions at implementation time.
19. Include Gradle Wrapper, GitHub Actions and best-effort Termux instructions.
20. Maintain `IMPLEMENTATION_STATUS.md`.

Development phases:
- Phase 1: repository audit, existing feature inventory, architecture/dependency report, missing config list.
- Phase 2: Android foundation, themes, localization, navigation, splash and build workflow.
- Phase 3: Firebase, registration/login, verification/reset, OAuth, sessions, profiles, roles and rules.
- Phase 4: all user screens and interactions.
- Phase 5: complete Admin Console.
- Phase 6: quiz engine, randomization, sheet codes/QR, lock, timer, grading and tests.
- Phase 7: Gemini, ImageBB, Storage, FCM, OAuth and real health checks.
- Phase 8: QA, security tests, APK/AAB, GitHub Actions, Termux guide and final report.

Final response must list implemented features, changed files, architecture, Firebase setup, API links/prerequisites, admin bootstrap, security/test results, exact build commands, actual artifact path only if it exists, limitations and `IMPLEMENTATION_STATUS.md`.

Never say “100% complete” unless every acceptance item is implemented and verified. Do not stop at a mockup or code sample. Complete all possible work and isolate only steps requiring external credentials/provider approval/manual console configuration.

**Final product:** A polished bilingual animated secure ONLINE QUIZ platform with native Android user app, separate full Admin Console, Firebase backend, server-side Gemini question drafting, randomized exams, reliable results, notifications, support chat, configurable themes/navigation and reproducible APK build automation.
