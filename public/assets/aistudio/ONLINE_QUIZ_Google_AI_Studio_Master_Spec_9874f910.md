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
management, wallet management, payment setting, notifications, support, theme/navigation builder, API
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
