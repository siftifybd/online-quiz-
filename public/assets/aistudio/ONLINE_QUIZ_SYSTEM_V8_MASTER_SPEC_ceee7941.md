# ONLINE QUIZ SYSTEM --- VERSION 8

## Complete Product, UI/UX, Firebase Architecture & Implementation Specification

**Application name:** Online Quiz System\
**Android application ID / package:** `com.onlinequiz`\
**Version:** 8.0\
**Platform:** Native Android\
**Language:** Kotlin\
**UI:** Jetpack Compose + Material 3\
**Primary backend:** Firebase only\
**Theme:** Orange + Pink\
**Future platform:** Website using the same documented domain model and
backend contracts

------------------------------------------------------------------------

# 1. NON-NEGOTIABLE PROJECT RULES

1.  Build a real, working Android application, not a UI prototype.
2.  Preserve a clear separation between presentation, domain, data, and
    Firebase layers.
3.  Firebase is the only backend/database platform for this project. Do
    not add Supabase.
4.  Use Cloud Firestore as the primary structured database.
5.  Use Firebase Authentication for identity and Firebase Realtime
    Database only for suitable realtime features such as presence/live
    status when needed.
6.  Use Firebase Storage only if the selected Firebase plan and current
    project configuration support it. Do not silently assume free
    Storage availability.
7.  Use Firebase Cloud Messaging for push notifications where
    configured.
8.  Do not put service-account credentials, Admin SDK credentials,
    private signing keys, or privileged secrets in the APK.
9.  Do not expose Gemini API keys in client-side source code or
    downloadable app resources. AI generation must use a trusted
    server-side component. If the project is restricted to Firebase
    Spark/no server functions, explain the limitation and provide a
    secure deployment-ready interface rather than pretending client-side
    key storage is secure.
10. Do not claim a feature is complete unless it is implemented,
    connected, tested, and its failure states are handled.
11. No fake users, fake payments, fake quiz results, fake analytics,
    placeholder success states, or hardcoded production data.
12. Every visible button must perform its documented action. Remove
    inert controls.
13. All loading, empty, offline, permission-denied, validation, success,
    and error states must be designed.
14. Do not overwrite or delete existing project files blindly. Audit
    first and preserve working functionality.
15. Do not commit `google-services.json`, API keys, signing credentials,
    or secrets to a public repository. The user may provide Firebase
    configuration separately; integrate it locally and document secure
    setup.
16. Build and test the app before declaring it release-ready.
17. Website readiness means shared data contracts, documented
    collections, reusable business rules, and stable APIs---not
    pretending an Android UI automatically becomes a website.
18. Do not implement real payment processing in Version 8 initial
    delivery. Build the complete UI, state model, configuration model,
    and disabled/Coming Soon flows only.
19. The app must be usable without AI chat. There is no end-user AI
    chatbot. AI works in the background under Admin-defined rules to
    generate quiz content.
20. Admin and User roles may exist in the same APK, but authorization
    must be enforced by trusted Firebase security controls, not merely
    by hiding buttons.

# 2. PRODUCT GOALS

Create a polished, production-oriented online quiz and examination
platform with: - Separate User and Admin experiences in one Android
application. - Email/password, Google, and GitHub sign-in options where
Firebase provider configuration supports them. - Login, registration,
password reset, email verification, and account-state handling. - User
home dashboard with two independently controlled image-slider
placements: Login and Home. - Category browsing, quiz-sheet catalog,
purchase-ready UI, exam sessions, per-question timers, immutable
first-confirmed answers, automatic submission, results, performance
history, and leaderboard. - Admin-controlled categories, quiz sheets,
manual question creation, AI question generation, branding, banners,
contact details, exam rules, and app configuration. - Per-user
personalized quiz-sheet generation after a valid unlock/purchase
entitlement is confirmed. - Admin search by sheet number, user ID, quiz
ID, and attempt ID. - PDF/export-ready report layouts. - Payment UI for
Manual and Automatic modes, but no live payment transactions until later
activation and secure gateway integration. - Accessibility,
localization, security, performance, observability, and maintainable
architecture.

# 3. BRAND AND DESIGN SYSTEM

## 3.1 Brand identity

-   Name: Online Quiz System.
-   Primary gradient: Orange `#FF873D` to Pink `#F45191`.
-   Light background: `#FFF8F8`.
-   Surface: `#FFFFFF`.
-   Main text: `#241B22`.
-   Secondary text: `#786A73`.
-   Dark background: `#17131A`.
-   Success: `#20B981`.
-   Warning: `#F59E0B`.
-   Error: `#EF4444`.
-   Use color contrast suitable for readable text.
-   Use consistent spacing, corner radius, typography, icon sizes,
    elevations, and component states.
-   Avoid excessive gradients; reserve the brand gradient for primary
    actions, highlights, banners, and selected navigation.

## 3.2 UI quality requirements

-   Responsive layouts for small and large Android phones and tablets.
-   Edge-to-edge layout with correct system-bar insets.
-   Smooth scrolling and stable list keys.
-   Skeleton loading for remote content.
-   Shimmer only where it does not harm performance/accessibility.
-   Empty-state illustrations and helpful next actions.
-   Error states with retry actions.
-   Pull-to-refresh on appropriate lists.
-   Search and filters on long lists.
-   Consistent confirmation dialogs for destructive actions.
-   Snackbar/toast feedback for completed actions.
-   Dark and light theme architecture; initial default may be light.
-   Respect font scaling and accessibility settings.
-   Minimum touch target around 48dp.
-   Do not rely on color alone to communicate status.

# 4. APPLICATION NAVIGATION

## 4.1 Authentication navigation

1.  Splash / startup.
2.  App configuration and maintenance check.
3.  Authentication choice.
4.  Login.
5.  Registration.
6.  Forgot password.
7.  Email verification notice.
8.  Account blocked/suspended/disabled state.
9.  Role resolution.
10. User Home or Admin Dashboard.

## 4.2 User bottom navigation

Use five main destinations: 1. Home 2. Explore 3. My Quizzes 4.
Leaderboard 5. Profile

Keep secondary destinations in the side drawer or contextual menus. Do
not overload the bottom bar.

## 4.3 User side drawer

A hamburger/menu button opens a slide-out drawer with: - Profile summary
and avatar. - User ID and account status. - Home. - All Categories. -
All Quiz Sheets. - My Purchases / Unlocked Sheets. - My Attempts. -
Results and Reports. - Wallet (design-only until payment activation). -
Transactions (design-only until payment activation). - Rewards. -
Leaderboard. - Notifications. - Saved Questions. - Help and Support. -
About the App. - Privacy Policy. - Terms and Conditions. - Contact. -
Language. - Theme. - Logout.

Drawer items must navigate to real destinations. The drawer must close
after navigation and support back gesture/back button.

## 4.4 Admin navigation

Admin role sees a separate Admin Dashboard, not the User Home. Use a
scrollable dashboard grid with clear module cards and a persistent
navigation/drawer pattern. Dashboard cards must remain reachable by
scrolling. Admin modules: - Overview. - AI Control Center. - Quiz
Generator. - Question Bank. - Categories. - Quiz Sheets. - Exam
Configuration. - User Management. - Roles and Permissions. - Attempts
and Results. - Leaderboards. - Banner and Slider Manager. - Branding and
App Information. - Notifications. - Payment Configuration (disabled
implementation). - Reports and Exports. - Audit Logs. - Feature Flags. -
App Configuration. - Support Inbox. - Data Health / Diagnostics.

# 5. AUTHENTICATION AND ROLE SECURITY

## 5.1 Providers

Implement: - Email/password registration and login. - Google Sign-In
using Firebase-supported Android integration. - GitHub OAuth through
Firebase Authentication provider configuration and a secure OAuth
redirect flow. - Forgot password. - Email verification. - Sign out. -
Session persistence. - Account deletion request flow, subject to policy
and required data-retention rules.

## 5.2 Role handling

-   Roles: `user`, `admin`, optionally `support` and `content_manager`
    for future least-privilege access.
-   New public registrations must default to `user`.
-   Never allow a user to self-assign `admin`.
-   Admin role must be assigned through a trusted administrative process
    and protected custom claims or equivalent trusted authorization.
-   An email address alone is not proof of admin role.
-   If an admin account attempts to enter the User experience, block it
    with a clear message and direct it to the Admin Dashboard/authorized
    admin route.
-   If a normal user attempts to access admin routes, deny access.
-   Enforce access in Firestore Security Rules and trusted backend
    checks, not only in UI.
-   Admin email allowlist may be used as an additional control, never as
    the only authorization layer.
-   Log sensitive admin actions.

# 6. LOGIN, REGISTRATION AND PASSWORD RESET UI

## 6.1 Login screen

-   Brand logo and Online Quiz System title.
-   Login image carousel near the top.
-   Carousel supports admin-configured images, order, active state,
    click action, and optional schedule.
-   Email field.
-   Password field with show/hide.
-   Remember-session behavior consistent with Firebase Auth.
-   Forgot Password link.
-   Sign In button.
-   Continue with Google.
-   Continue with GitHub.
-   Registration link.
-   Terms/privacy acknowledgement.
-   Loading and provider error states.
-   Offline state and retry.
-   Do not show an admin login shortcut in the User authentication flow
    unless the current signed-in account has an authorized admin role.

## 6.2 Registration screen

-   Name.
-   Email.
-   Password.
-   Confirm password.
-   Optional phone field if enabled by Admin.
-   Terms and privacy acceptance.
-   Google/GitHub sign-up path.
-   Validation and duplicate-account handling.
-   Email verification guidance.

## 6.3 Forgot password

-   Email input.
-   Send reset email.
-   Success confirmation.
-   Invalid email / unknown account / network error handling without
    leaking unnecessary account existence details.

# 7. USER HOME SCREEN

## 7.1 Header

-   Avatar.
-   Greeting and display name.
-   Unique user ID (copy action).
-   Notification icon with unread count.
-   Wallet balance card only as a non-transactional design placeholder
    until payments are activated.
-   Menu button.

## 7.2 Home image slider

-   Separate from Login slider.
-   Admin-managed.
-   Supports gallery selection through Android Photo Picker.
-   Upload to configured image host/storage only after secure upload
    architecture is configured.
-   Image preview, crop/fit option, alt text, title, subtitle, ordering,
    active/inactive, schedule, and click destination.
-   Do not request broad gallery access if Android Photo Picker can
    satisfy the use case.
-   Failed upload must show an error and retain user selection for
    retry.
-   Only published and active banners appear to users.

## 7.3 Home sections

-   Welcome / profile header.
-   Home image slider.
-   Quick actions.
-   Performance summary.
-   Featured quiz sheets.
-   New quiz sheets.
-   Categories.
-   Daily challenge.
-   Upcoming quizzes.
-   Recently played.
-   Continue unfinished attempt (only if exam policy permits resuming).
-   Leaderboard preview.
-   Rewards / achievements.
-   Announcements.
-   Recent activity.
-   Help/support shortcut.

## 7.4 Quick action cards

Recommended quick actions: - All Quizzes. - Categories. - My Quiz
Sheets. - My Results. - Leaderboard. - Daily Challenge. - Saved
Questions. - Notifications. - Wallet (disabled until enabled). - Help &
Support.

## 7.5 Performance cards

Show real values only: - Attempts completed. - Total correct answers. -
Accuracy percentage. - Best score. - Current streak. - Category
progress. - Rank, only when a valid ranking exists. Never show
fabricated statistics.

# 8. EXPLORE AND CATEGORY EXPERIENCE

-   Category grid/list.
-   Category image and icon.
-   Category name and description.
-   Quiz count.
-   Search categories.
-   Filter by subject, difficulty, newest, popularity, and availability.
-   Category details page.
-   Featured sheets in category.
-   Empty category state.
-   Admin-controlled visibility and order.
-   Support nested categories if required.
-   Avoid loading all questions just to display category cards.

# 9. QUIZ SHEET CATALOG

Every sheet card/detail must support: - Unique sheet number. - Stable
sheet ID. - Title. - Category. - Description. - Cover image. -
Difficulty. - Question count. - Total marks. - Per-question marks or
marking scheme. - Negative marking rule, if enabled. - Overall
duration. - Per-question duration configuration. - Start/end
availability. - Attempt limit. - Eligibility rules. - Price display
field for future use. - Free/paid/locked/unlocked state. - User
entitlement status. - Generation mode: common or personalized. -
Publication status. - Created/published timestamps. - Admin
owner/creator reference. - Branding snapshot for generated report. -
Preview rules. - Purchase/unlock button state. - Retry/error state for
generation.

Do not reveal correct answers before the attempt is finalized unless
Admin explicitly enables a practice/review mode.

# 10. QUIZ GENERATION AND AI CONTROL

## 10.1 Admin-only AI

-   No AI chatbot or AI prompt interface for ordinary users.
-   AI runs only under Admin-defined configuration and trusted
    generation workflow.
-   Admin can select category, topic, language, difficulty, number of
    questions, options count, marks, explanation requirement, and
    generation instructions.
-   AI output must be structured JSON and validated before publication.
-   Validate that every MCQ has exactly the configured number of
    options, one valid correct answer, a non-empty question, and
    permitted marks/time values.
-   Detect likely duplicates against the question bank.
-   Flag ambiguous or unsupported questions for Admin review.
-   Admin can approve, reject, edit, regenerate, or archive generated
    questions.
-   Store model/provider, prompt version, generation timestamp, and
    validation status as audit metadata.
-   Do not publish unvalidated AI output.
-   Provide manual question creation and CSV/JSON import where feasible.
-   AI key must never be embedded in the Android app.
-   Use a trusted backend for Gemini requests. If no trusted backend is
    available in the chosen Firebase plan, explain the deployment
    requirement and do not ship an exposed key.

## 10.2 Per-user personalized sheets

-   A valid entitlement/unlock event triggers generation or allocation.
-   Generate one stable attempt-specific question set for that user and
    sheet.
-   Use a deterministic request/idempotency key to prevent duplicate
    generation on retries.
-   Reopening the same attempt must load the same assigned questions,
    not regenerate.
-   A new allowed attempt may get a new set only if Admin policy
    permits.
-   Keep difficulty and marks comparable across users for fair ranking.
-   Never let a client change the correct answer or question assignment.
-   Store generated question snapshots so later edits to the question
    bank do not alter an active attempt.
-   If generation fails, do not charge or consume entitlement twice;
    show retry/pending state and reconcile safely.
-   Admin can search generation records by user, sheet, request ID, and
    generated sheet number.

# 11. EXAM ENGINE

## 11.1 Exam start

-   Confirm entitlement.
-   Confirm sheet availability.
-   Confirm attempt limit.
-   Create an attempt record.
-   Load assigned question snapshot.
-   Start trusted timestamp-based timer.
-   Show instructions and marking scheme.
-   Confirm start before entering the timed exam.

## 11.2 Question display

-   One question at a time by default.
-   Question number and progress.
-   Question text.
-   Options labeled ক, খ, গ, ঘ for Bangla mode and A, B, C, D for
    English mode.
-   Per-question timer if configured.
-   Overall timer.
-   Next/previous behavior controlled by Admin policy.
-   Question palette if navigation is enabled.
-   Answered/unanswered/locked visual states.
-   Accessible font and contrast.
-   No correct-answer hints during live exam.

## 11.3 Per-question and total timers

-   Admin can set an overall exam duration.
-   Admin can set a time limit per question (e.g., 5 seconds, 10
    seconds, 30 seconds, 1 minute).
-   Admin can choose whether per-question timer advances automatically.
-   The effective deadline must be validated against trusted server
    time.
-   When the first applicable deadline expires, auto-advance or
    auto-submit according to configured exam policy.
-   Timer must not rely solely on the device clock.
-   App backgrounding, process death, or device restart must not reset
    the trusted deadline.
-   Clearly explain timer policy before starting.

## 11.4 First-confirmed-answer lock

-   User selects an option and confirms.
-   The first confirmed answer is immutable for that question.
-   Repeated requests must not overwrite the original answer.
-   Enforce immutability through trusted transaction/backend logic and
    Firestore rules.
-   UI must display locked state.
-   Preserve answer after app restart.
-   Unanswered questions remain unanswered.
-   Record answer timestamp and question ID.
-   Do not accept answers after deadline.

## 11.5 Auto-submit

-   Auto-submit when overall deadline expires.
-   Handle network loss with a safe local pending queue only if the exam
    policy supports it.
-   Reconcile pending answer events using server timestamps and
    idempotency.
-   Do not allow local clock manipulation to extend the exam.
-   Show submission status and retry when appropriate.
-   Never silently discard a confirmed answer.

## 11.6 Screen protection

-   Use Android `FLAG_SECURE` on protected exam screens.
-   Explain that this blocks many standard
    screenshots/recordings/casting paths but cannot prevent every
    capture method or an external camera.
-   Do not promise perfect prevention.
-   Add dynamic watermark where appropriate: user ID fragment, attempt
    ID fragment, and timestamp, avoiding unnecessary personal data
    exposure.
-   Detect known screen-capture/recording signals where supported, but
    do not treat detection as a universal guarantee.
-   Return to protected exam UI safely after app switching.

# 12. RESULTS, REVIEW AND REPORTS

-   Correct, incorrect, unanswered counts.
-   Total marks.
-   Earned marks.
-   Accuracy.
-   Pass/fail based on Admin threshold.
-   Time used.
-   Sheet number.
-   Attempt number.
-   User identity.
-   Result status.
-   Ranking status only after ranking calculation is complete.
-   Result detail page.
-   Review mode according to Admin policy.
-   Explanation visibility according to Admin policy.
-   Download/share report only if allowed.
-   PDF report template with brand logo, app name, sheet number,
    owner/contact details, candidate details, score, date, and
    verification code.
-   Report generation must not expose correct answers where policy
    prohibits it.
-   Admin can search and export results.
-   Store report generation audit record.

# 13. LEADERBOARD AND COMPETITION

-   Global leaderboard.
-   Weekly leaderboard.
-   Monthly leaderboard.
-   Category leaderboard.
-   Sheet-specific leaderboard.
-   Score ranking.
-   Tie-break rule configurable by Admin (e.g. elapsed time).
-   Anti-cheat review status.
-   Hide private user data; show only permitted display name/avatar.
-   Pagination.
-   Cache safe leaderboard summaries.
-   Recalculate rankings from authoritative results, not
    client-submitted scores.
-   Admin can suspend a result from ranking pending review with an audit
    reason.

# 14. WALLET AND PAYMENT --- DESIGN ONLY IN VERSION 8 INITIAL RELEASE

## 14.1 Payment modes

Provide two Admin-controlled toggles: - Manual Payment: ON/OFF. -
Automatic Payment: ON/OFF.

Behavior: - Manual ON and Automatic OFF: show Manual Payment UI only. -
Manual OFF and Automatic ON: show Automatic Payment UI only, but only
after a real gateway is configured and verified. - Both ON: show both
options. - Both OFF: disable payment actions and show "Payments
currently unavailable". - Initial release: both modes OFF; show "Coming
Soon" and do not process real transactions.

## 14.2 Manual payment UI

Prepare: - Payment method list. - Admin instructions. - Payment
recipient details. - Amount entry. - Transaction ID field. - Optional
receipt image upload. - Pending/approved/rejected status. - Admin review
screen. - History. Do not mark as paid until a trusted
verification/approval workflow is completed.

## 14.3 Automatic payment UI

Prepare: - Gateway selection. - Gateway status. - Merchant configuration
screen. - Payment initiation state. - Waiting for verification state. -
Success/failure/cancelled state. - Transaction history. Do not implement
fake gateway success. Real automatic payment requires a supported
gateway and trusted server-side signature/callback verification.
Firestore records alone do not prove that money was received.

## 14.4 Wallet safety

-   No client-side balance editing.
-   Use an append-only transaction ledger.
-   Derive balance from verified ledger entries or a trusted atomic
    balance update plus ledger.
-   Prevent duplicate credits with idempotency keys.
-   Admin adjustments require permission, reason, and audit log.
-   In initial release, wallet screens may be preview/design-only and
    all money movement disabled.

# 15. ADMIN DASHBOARD AND CONTROL CENTER

## 15.1 Dashboard overview

Cards: - Total users. - Active users. - New registrations. - Total
categories. - Published sheets. - AI generations. - Attempts today. -
Completed exams. - Average score. - Pending content review. - Payment
configuration status (not revenue unless real payment integration
exists). - Recent admin activity.

## 15.2 Admin module grid

Create responsive, scrollable card grid: - User Management. - Role
Management. - Category Manager. - Question Bank. - AI Quiz Generator. -
AI Configuration. - Sheet Manager. - Exam Configuration. - Attempt
Manager. - Result Manager. - Leaderboard Manager. - Login Slider
Manager. - Home Slider Manager. - Branding & App Identity. - Owner
Information. - Contact Information. - Announcement Manager. -
Notification Manager. - Payment Design Settings. - Reports & PDF
Export. - Audit Logs. - Feature Flags. - Maintenance Settings. - App
Version Settings. - Data Diagnostics.

## 15.3 Admin branding configuration

Admin can configure: - App display name. - Brand name. - Logo. -
Favicon-like app/report mark. - Owner name. - Organization name. -
Address. - Contact phone. - Contact email. - Website URL. - Support
URL. - Terms URL. - Privacy URL. - Report footer. - Report header. -
Brand colors within allowed theme constraints. - Default language. These
values must be versioned/snapshotted into generated reports so
historical reports remain consistent.

## 15.4 Sheet number search

-   Search exact sheet number.
-   Search user ID.
-   Search attempt ID.
-   Search category.
-   Search status/date range.
-   Open sheet details.
-   View generated question snapshot according to admin permissions.
-   View attempts and results.
-   Export permitted report.
-   Paginate large results.
-   Log exports and sensitive views.

# 16. IMAGE SLIDER AND IMAGE UPLOAD

## 16.1 Two independent sliders

1.  Login screen slider.
2.  User Home screen slider.

Each has independent: - Image list. - Ordering. - Active/inactive. -
Title/subtitle. - Click action. - Schedule. - Destination route or
external URL subject to validation. - Accessibility description. -
Preview.

## 16.2 Gallery selection

-   Use Android Photo Picker where possible.
-   Request only necessary media permissions.
-   Allow image preview and cancellation.
-   Validate file type and size.
-   Compress/resize images before upload where appropriate.
-   Show upload progress.
-   Retry failed upload.
-   Store the resulting image URL and metadata in Firestore.
-   Update slider content through realtime listener or safe cache
    refresh.
-   Admin must explicitly publish an uploaded image before it appears to
    all users unless auto-publish is enabled by trusted policy.

## 16.3 ImageBB integration

-   Provide Admin configuration UI for ImageBB API key, but never expose
    the key to ordinary users or place it in the APK as a production
    secret.
-   Prefer a trusted backend proxy for upload requests.
-   If the project has no trusted backend, clearly mark secure ImageBB
    upload as requiring backend deployment; do not falsely label direct
    client-side API-key storage secure.
-   Keep image provider abstraction so Firebase Storage can be used
    instead.
-   Store provider, URL, thumbnail URL if available, dimensions, file
    size, MIME type, uploader UID, and upload time.
-   Handle broken/expired URLs gracefully.
-   Do not hotlink untrusted URLs without validation.

# 17. FIREBASE DATA MODEL

Use stable, documented collection names. Suggested Firestore
collections:

-   `users/{uid}`
-   `userPrivate/{uid}` (restricted)
-   `roles/{uid}` or trusted custom claims
-   `appConfig/public`
-   `appConfig/branding`
-   `appConfig/payment`
-   `featureFlags/{flagId}`
-   `banners/{bannerId}`
-   `categories/{categoryId}`
-   `questionBank/{questionId}`
-   `quizSheets/{sheetId}`
-   `quizGenerationJobs/{jobId}`
-   `userEntitlements/{entitlementId}`
-   `quizAssignments/{assignmentId}`
-   `examAttempts/{attemptId}`
-   `examAttempts/{attemptId}/answers/{questionId}`
-   `results/{resultId}`
-   `leaderboards/{boardId}/entries/{uid}`
-   `notifications/{notificationId}`
-   `userNotifications/{uid}/items/{notificationId}`
-   `wallets/{uid}` (disabled until payment implementation; strict
    access)
-   `walletLedger/{entryId}` (trusted writes only)
-   `paymentRequests/{requestId}` (design-only initially)
-   `withdrawalRequests/{requestId}` (design-only initially)
-   `supportTickets/{ticketId}`
-   `adminAuditLogs/{logId}`
-   `reportJobs/{reportId}`

For every collection document define: - Field names and types. -
Required/optional fields. - Owner/role access. - Create/update/delete
policy. - Index requirements. - Retention policy. - Pagination
strategy. - Offline/cache behavior. - Data migration strategy.

Do not store large binary images in Firestore. Store files in an
approved storage/image provider and keep metadata/URLs in Firestore.

## 17.1 Realtime Database

Use only where it adds value: - Presence/online status. - Live
admin/user status if required. - Lightweight ephemeral state. Do not
duplicate authoritative wallet, purchase, result, or answer records in
Realtime Database.

# 18. SECURITY RULES AND TRUST BOUNDARIES

-   Deny by default.
-   Users may read/update only permitted fields of their own profile.
-   Users cannot assign roles or edit privileged account fields.
-   Users cannot write correct answers, scores, result totals, wallet
    balances, payment verification, or admin configuration.
-   Users can create only allowed attempt/answer requests under strict
    validation.
-   First-answer immutability must be enforced with trusted
    transaction/backend logic and rules where possible.
-   Admin actions require verified admin claims/roles.
-   Sensitive admin changes must be audited.
-   Use Firebase App Check where supported.
-   Validate all input on client and trusted server.
-   Rate-limit AI generation, registration-sensitive actions, and
    expensive operations at trusted backend.
-   Never trust a client-provided price, score, timer, role, or payment
    status.
-   Provide abuse reporting and account suspension controls.
-   Do not log passwords, tokens, API keys, or unnecessary personal
    data.

# 19. PERFORMANCE AND RELIABILITY

-   Use pagination for every growing list.
-   Use Firestore queries with appropriate indexes.
-   Avoid unbounded listeners.
-   Use realtime listeners only on screens that need live updates.
-   Remove listeners when screens leave composition/lifecycle.
-   Cache public categories and published sheet metadata.
-   Avoid loading full question banks on Home.
-   LazyColumn/LazyGrid for long lists.
-   Compress image assets.
-   Use Coil or an appropriate image loader with memory/disk cache.
-   Debounce search.
-   Use structured concurrency and lifecycle-aware collection.
-   Handle offline mode and stale data clearly.
-   Use retry with backoff for transient network failures.
-   Make generation requests idempotent.
-   Use Crashlytics/performance monitoring only if configured and
    privacy-reviewed.
-   Provide loading-time measurements and identify slow queries.
-   Do not claim "instant" behavior when network/backend latency is
    involved.

# 20. ACCESSIBILITY, LOCALIZATION AND CONTENT

-   Bangla and English UI.
-   Bangla numerals optional; keep IDs machine-stable.
-   MCQ labels: ক, খ, গ, ঘ in Bangla; A, B, C, D in English.
-   Localized dates and number formatting.
-   TalkBack labels.
-   Content descriptions for images/icons.
-   Dynamic text scaling.
-   Adequate contrast.
-   Keyboard navigation where applicable.
-   RTL-ready layout architecture even if not initially used.
-   Admin-created content must support language metadata.
-   Do not assume AI-generated factual answers are always correct;
    require validation/review policies.

# 21. FUTURE WEBSITE READINESS

-   Keep domain models independent of Android UI.
-   Document Firestore schema and security assumptions.
-   Define stable route names and feature permissions.
-   Keep business rules in reusable domain/use-case layer where
    possible.
-   Document trusted backend contracts.
-   Avoid Android-only data formats as the canonical backend
    representation.
-   Use consistent IDs and timestamps.
-   Document pagination and filtering contracts.
-   Define web-compatible image URLs and responsive image metadata.
-   Keep design tokens in a shared specification.
-   Prepare API/versioning documentation.
-   Do not build a second database for the future website.
-   Future website must use the same Firebase project and security
    model, subject to proper web security review.

# 22. TESTING AND ACCEPTANCE CRITERIA

A feature is complete only when: 1. Its screen exists. 2. Its controls
work. 3. Its data loads from the correct Firebase source. 4.
Create/update/delete behavior follows permissions. 5. Loading, empty,
error, offline, and success states work. 6. Unauthorized access is
denied. 7. It survives app restart where expected. 8. It has automated
tests for critical business logic. 9. It has manual QA notes. 10. It
does not regress existing features.

Required test suites: - Authentication provider tests. - Role-routing
tests. - Firestore rules emulator tests. - Category CRUD tests. -
Question validation tests. - AI generation response validation tests. -
Generation idempotency tests. - Quiz assignment tests. - Timer/deadline
tests. - First-answer immutability tests. - Auto-submit tests. - Result
calculation tests. - Leaderboard/tie-break tests. - Image upload/publish
tests. - Payment disabled-state tests. - Accessibility checks. -
Performance and pagination tests. - Build and install tests.

# 23. IMPLEMENTATION PHASES

## Phase 0 --- Audit

-   Inspect the entire existing repository.
-   Identify current package/application ID, modules, dependencies,
    Firebase configuration, screens, and working features.
-   Report risks and preserve existing functionality.
-   Do not start destructive refactoring before audit.

## Phase 1 --- Architecture and foundation

-   Set application ID to `com.onlinequiz` only after checking project
    compatibility.
-   Establish Kotlin/Compose architecture.
-   Add navigation, theme, design tokens, dependency injection,
    repositories, and state handling.
-   Integrate the supplied Firebase configuration safely.

## Phase 2 --- Authentication and role security

-   Email, Google, GitHub, registration, reset, verification.
-   Secure role resolution and routing.
-   Test admin blocking from User experience.

## Phase 3 --- User UI

-   Login slider, registration, forgot password.
-   Home slider and dashboard.
-   Drawer, bottom navigation, categories, catalog, profile,
    notifications.

## Phase 4 --- Admin UI

-   Admin dashboard grid.
-   Branding, banners, category, question bank, sheet manager.
-   Admin configuration and audit views.

## Phase 5 --- Quiz engine

-   Manual quiz creation.
-   Exam configuration.
-   Personalized assignments.
-   Timers, answer lock, auto-submit, result and leaderboard.

## Phase 6 --- AI integration

-   Trusted backend contract.
-   Admin AI settings.
-   Generation jobs, validation, duplicate detection, review, retry.
-   Never expose API keys in APK.

## Phase 7 --- Payment design only

-   Manual and automatic payment screens.
-   Admin toggles and disabled states.
-   No real money movement or fake success.

## Phase 8 --- Image management

-   Photo Picker.
-   Secure upload provider abstraction.
-   ImageBB backend-proxy readiness.
-   Login/Home slider publishing.

## Phase 9 --- Quality and release

-   Security rules.
-   Emulator tests.
-   Unit/instrumentation tests.
-   Build APK/AAB.
-   Verify install, startup, navigation, Firebase data flow, and
    crash-free critical paths.
-   Produce release checklist and known limitations.

# 24. REQUIRED DELIVERABLES

Google AI Studio must provide: 1. Full source code, not just snippets.
2. Updated Gradle files and dependency versions. 3. AndroidManifest and
required permissions. 4. Firebase integration instructions. 5. Firestore
schema documentation. 6. Firestore Security Rules. 7. Realtime Database
rules if used. 8. Required Firebase indexes. 9. Backend function/API
contract and deployment instructions for trusted AI operations. 10.
Sample development-only data clearly separated from production. 11. Unit
and integration tests. 12. Build instructions. 13. Feature completion
matrix. 14. Known limitations. 15. Release-readiness report. 16.
Website-readiness documentation. 17. No claims of completion for
unimplemented features.

------------------------------------------------------------------------

# 25. FEATURE INVENTORY --- 1,000+ GRANULAR REQUIREMENT CHECKPOINTS

The following inventory is an implementation/QA checklist. Each
checkpoint must be mapped to a screen, component, data contract,
permission, test, or explicit "not applicable" reason. Do not create
meaningless duplicate UI merely to inflate feature count.

## 25.1 Authentication --- 20 checkpoints

-   [ ] V8-0001: Implement and test login form validation.
-   [ ] V8-0002: Implement and test registration validation.
-   [ ] V8-0003: Implement and test password visibility toggle.
-   [ ] V8-0004: Implement and test forgot-password request.
-   [ ] V8-0005: Implement and test email verification state.
-   [ ] V8-0006: Implement and test Google provider launch.
-   [ ] V8-0007: Implement and test GitHub OAuth launch.
-   [ ] V8-0008: Implement and test provider cancellation handling.
-   [ ] V8-0009: Implement and test provider error mapping.
-   [ ] V8-0010: Implement and test duplicate-account handling.
-   [ ] V8-0011: Implement and test session persistence.
-   [ ] V8-0012: Implement and test sign-out confirmation.
-   [ ] V8-0013: Implement and test blocked-account screen.
-   [ ] V8-0014: Implement and test suspended-account screen.
-   [ ] V8-0015: Implement and test maintenance gate.
-   [ ] V8-0016: Implement and test privacy acceptance.
-   [ ] V8-0017: Implement and test terms acceptance.
-   [ ] V8-0018: Implement and test auth loading state.
-   [ ] V8-0019: Implement and test offline auth state.
-   [ ] V8-0020: Implement and test auth audit event.

## 25.2 User Profile --- 20 checkpoints

-   [ ] V8-0021: Implement and test profile view.
-   [ ] V8-0022: Implement and test profile edit.
-   [ ] V8-0023: Implement and test avatar preview.
-   [ ] V8-0024: Implement and test avatar upload state.
-   [ ] V8-0025: Implement and test display-name validation.
-   [ ] V8-0026: Implement and test unique user ID display.
-   [ ] V8-0027: Implement and test copy user ID.
-   [ ] V8-0028: Implement and test email display.
-   [ ] V8-0029: Implement and test verified-email badge.
-   [ ] V8-0030: Implement and test account creation date.
-   [ ] V8-0031: Implement and test account status display.
-   [ ] V8-0032: Implement and test language preference.
-   [ ] V8-0033: Implement and test theme preference.
-   [ ] V8-0034: Implement and test notification preference.
-   [ ] V8-0035: Implement and test privacy controls.
-   [ ] V8-0036: Implement and test account deletion request.
-   [ ] V8-0037: Implement and test profile save feedback.
-   [ ] V8-0038: Implement and test profile error recovery.
-   [ ] V8-0039: Implement and test profile cache refresh.
-   [ ] V8-0040: Implement and test profile access rules.

## 25.3 Home Dashboard --- 20 checkpoints

-   [ ] V8-0041: Implement and test home header.
-   [ ] V8-0042: Implement and test greeting.
-   [ ] V8-0043: Implement and test avatar shortcut.
-   [ ] V8-0044: Implement and test notification badge.
-   [ ] V8-0045: Implement and test menu button.
-   [ ] V8-0046: Implement and test wallet preview placeholder.
-   [ ] V8-0047: Implement and test quiz count card.
-   [ ] V8-0048: Implement and test score card.
-   [ ] V8-0049: Implement and test accuracy card.
-   [ ] V8-0050: Implement and test streak card.
-   [ ] V8-0051: Implement and test featured section.
-   [ ] V8-0052: Implement and test new sheets section.
-   [ ] V8-0053: Implement and test category preview.
-   [ ] V8-0054: Implement and test daily challenge card.
-   [ ] V8-0055: Implement and test upcoming quiz card.
-   [ ] V8-0056: Implement and test recent activity.
-   [ ] V8-0057: Implement and test continue attempt card.
-   [ ] V8-0058: Implement and test leaderboard preview.
-   [ ] V8-0059: Implement and test support shortcut.
-   [ ] V8-0060: Implement and test pull-to-refresh.

## 25.4 Login Slider --- 20 checkpoints

-   [ ] V8-0061: Implement and test slider data loading.
-   [ ] V8-0062: Implement and test image preview.
-   [ ] V8-0063: Implement and test automatic rotation.
-   [ ] V8-0064: Implement and test manual swipe.
-   [ ] V8-0065: Implement and test indicator dots.
-   [ ] V8-0066: Implement and test active banner filtering.
-   [ ] V8-0067: Implement and test banner ordering.
-   [ ] V8-0068: Implement and test schedule validation.
-   [ ] V8-0069: Implement and test click destination validation.
-   [ ] V8-0070: Implement and test external link warning.
-   [ ] V8-0071: Implement and test offline cached image.
-   [ ] V8-0072: Implement and test broken image fallback.
-   [ ] V8-0073: Implement and test accessibility description.
-   [ ] V8-0074: Implement and test title rendering.
-   [ ] V8-0075: Implement and test subtitle rendering.
-   [ ] V8-0076: Implement and test loading placeholder.
-   [ ] V8-0077: Implement and test empty slider state.
-   [ ] V8-0078: Implement and test admin publish state.
-   [ ] V8-0079: Implement and test admin unpublish state.
-   [ ] V8-0080: Implement and test slider analytics event.

## 25.5 Home Slider --- 20 checkpoints

-   [ ] V8-0081: Implement and test independent home banner data.
-   [ ] V8-0082: Implement and test home banner ordering.
-   [ ] V8-0083: Implement and test home banner activation.
-   [ ] V8-0084: Implement and test home banner schedule.
-   [ ] V8-0085: Implement and test home banner title.
-   [ ] V8-0086: Implement and test home banner subtitle.
-   [ ] V8-0087: Implement and test home banner click action.
-   [ ] V8-0088: Implement and test home banner preview.
-   [ ] V8-0089: Implement and test home banner cache.
-   [ ] V8-0090: Implement and test home banner refresh.
-   [ ] V8-0091: Implement and test home banner fallback.
-   [ ] V8-0092: Implement and test image aspect handling.
-   [ ] V8-0093: Implement and test image crop handling.
-   [ ] V8-0094: Implement and test accessibility text.
-   [ ] V8-0095: Implement and test empty state.
-   [ ] V8-0096: Implement and test upload progress.
-   [ ] V8-0097: Implement and test upload retry.
-   [ ] V8-0098: Implement and test publish confirmation.
-   [ ] V8-0099: Implement and test unpublish confirmation.
-   [ ] V8-0100: Implement and test banner audit log.

## 25.6 Navigation --- 20 checkpoints

-   [ ] V8-0101: Implement and test five-item bottom navigation.
-   [ ] V8-0102: Implement and test selected destination state.
-   [ ] V8-0103: Implement and test navigation back stack.
-   [ ] V8-0104: Implement and test drawer open action.
-   [ ] V8-0105: Implement and test drawer close action.
-   [ ] V8-0106: Implement and test drawer swipe behavior.
-   [ ] V8-0107: Implement and test drawer profile header.
-   [ ] V8-0108: Implement and test drawer item permissions.
-   [ ] V8-0109: Implement and test drawer navigation.
-   [ ] V8-0110: Implement and test deep-link routing.
-   [ ] V8-0111: Implement and test back-button behavior.
-   [ ] V8-0112: Implement and test back-gesture behavior.
-   [ ] V8-0113: Implement and test state restoration.
-   [ ] V8-0114: Implement and test tab state retention.
-   [ ] V8-0115: Implement and test admin route separation.
-   [ ] V8-0116: Implement and test user route separation.
-   [ ] V8-0117: Implement and test unknown-route fallback.
-   [ ] V8-0118: Implement and test navigation analytics.
-   [ ] V8-0119: Implement and test large-screen adaptation.
-   [ ] V8-0120: Implement and test navigation accessibility.

## 25.7 Categories --- 20 checkpoints

-   [ ] V8-0121: Implement and test category list.
-   [ ] V8-0122: Implement and test category grid.
-   [ ] V8-0123: Implement and test category detail.
-   [ ] V8-0124: Implement and test category icon.
-   [ ] V8-0125: Implement and test category cover image.
-   [ ] V8-0126: Implement and test category description.
-   [ ] V8-0127: Implement and test category question count.
-   [ ] V8-0128: Implement and test category sheet count.
-   [ ] V8-0129: Implement and test category search.
-   [ ] V8-0130: Implement and test category filter.
-   [ ] V8-0131: Implement and test category sorting.
-   [ ] V8-0132: Implement and test category active state.
-   [ ] V8-0133: Implement and test category hidden state.
-   [ ] V8-0134: Implement and test category order.
-   [ ] V8-0135: Implement and test nested category support.
-   [ ] V8-0136: Implement and test empty category state.
-   [ ] V8-0137: Implement and test category loading state.
-   [ ] V8-0138: Implement and test category error state.
-   [ ] V8-0139: Implement and test category cache.
-   [ ] V8-0140: Implement and test category access rules.

## 25.8 Quiz Catalog --- 20 checkpoints

-   [ ] V8-0141: Implement and test sheet list.
-   [ ] V8-0142: Implement and test sheet detail.
-   [ ] V8-0143: Implement and test sheet number.
-   [ ] V8-0144: Implement and test sheet title.
-   [ ] V8-0145: Implement and test sheet category.
-   [ ] V8-0146: Implement and test sheet difficulty.
-   [ ] V8-0147: Implement and test question count.
-   [ ] V8-0148: Implement and test total marks.
-   [ ] V8-0149: Implement and test duration display.
-   [ ] V8-0150: Implement and test per-question timer summary.
-   [ ] V8-0151: Implement and test availability status.
-   [ ] V8-0152: Implement and test attempt limit display.
-   [ ] V8-0153: Implement and test free/paid label.
-   [ ] V8-0154: Implement and test locked/unlocked state.
-   [ ] V8-0155: Implement and test entitlement lookup.
-   [ ] V8-0156: Implement and test sheet search.
-   [ ] V8-0157: Implement and test sheet filter.
-   [ ] V8-0158: Implement and test sheet sorting.
-   [ ] V8-0159: Implement and test sheet pagination.
-   [ ] V8-0160: Implement and test sheet error state.

## 25.9 Question Bank --- 20 checkpoints

-   [ ] V8-0161: Implement and test manual question create.
-   [ ] V8-0162: Implement and test question edit.
-   [ ] V8-0163: Implement and test question archive.
-   [ ] V8-0164: Implement and test question restore.
-   [ ] V8-0165: Implement and test question delete permission.
-   [ ] V8-0166: Implement and test question text validation.
-   [ ] V8-0167: Implement and test option count validation.
-   [ ] V8-0168: Implement and test option label localization.
-   [ ] V8-0169: Implement and test correct option validation.
-   [ ] V8-0170: Implement and test explanation field.
-   [ ] V8-0171: Implement and test difficulty field.
-   [ ] V8-0172: Implement and test topic field.
-   [ ] V8-0173: Implement and test marks field.
-   [ ] V8-0174: Implement and test time field.
-   [ ] V8-0175: Implement and test language field.
-   [ ] V8-0176: Implement and test duplicate candidate flag.
-   [ ] V8-0177: Implement and test question preview.
-   [ ] V8-0178: Implement and test bulk import validation.
-   [ ] V8-0179: Implement and test question audit history.
-   [ ] V8-0180: Implement and test question access rules.

## 25.10 AI Control Center --- 20 checkpoints

-   [ ] V8-0181: Implement and test AI enabled toggle.
-   [ ] V8-0182: Implement and test model configuration.
-   [ ] V8-0183: Implement and test prompt template.
-   [ ] V8-0184: Implement and test category selection.
-   [ ] V8-0185: Implement and test topic selection.
-   [ ] V8-0186: Implement and test language selection.
-   [ ] V8-0187: Implement and test difficulty selection.
-   [ ] V8-0188: Implement and test question count setting.
-   [ ] V8-0189: Implement and test option count setting.
-   [ ] V8-0190: Implement and test marks configuration.
-   [ ] V8-0191: Implement and test explanation requirement.
-   [ ] V8-0192: Implement and test generation request.
-   [ ] V8-0193: Implement and test generation job status.
-   [ ] V8-0194: Implement and test generation retry.
-   [ ] V8-0195: Implement and test generation cancellation.
-   [ ] V8-0196: Implement and test response schema validation.
-   [ ] V8-0197: Implement and test duplicate detection.
-   [ ] V8-0198: Implement and test review queue.
-   [ ] V8-0199: Implement and test approve/reject action.
-   [ ] V8-0200: Implement and test AI audit metadata.

## 25.11 Quiz Generation --- 20 checkpoints

-   [ ] V8-0201: Implement and test generation entitlement check.
-   [ ] V8-0202: Implement and test generation idempotency key.
-   [ ] V8-0203: Implement and test user assignment ID.
-   [ ] V8-0204: Implement and test sheet snapshot.
-   [ ] V8-0205: Implement and test question randomization.
-   [ ] V8-0206: Implement and test difficulty balancing.
-   [ ] V8-0207: Implement and test topic balancing.
-   [ ] V8-0208: Implement and test duplicate exclusion.
-   [ ] V8-0209: Implement and test generation pending state.
-   [ ] V8-0210: Implement and test generation success state.
-   [ ] V8-0211: Implement and test generation failure state.
-   [ ] V8-0212: Implement and test retry safety.
-   [ ] V8-0213: Implement and test no double charge.
-   [ ] V8-0214: Implement and test same attempt reuse.
-   [ ] V8-0215: Implement and test new attempt policy.
-   [ ] V8-0216: Implement and test generated sheet number.
-   [ ] V8-0217: Implement and test generated timestamp.
-   [ ] V8-0218: Implement and test generator version.
-   [ ] V8-0219: Implement and test admin search.
-   [ ] V8-0220: Implement and test generation history.

## 25.12 Exam Instructions --- 20 checkpoints

-   [ ] V8-0221: Implement and test instruction page.
-   [ ] V8-0222: Implement and test exam duration display.
-   [ ] V8-0223: Implement and test question count display.
-   [ ] V8-0224: Implement and test marking scheme.
-   [ ] V8-0225: Implement and test negative marking disclosure.
-   [ ] V8-0226: Implement and test navigation policy.
-   [ ] V8-0227: Implement and test answer lock disclosure.
-   [ ] V8-0228: Implement and test screen protection notice.
-   [ ] V8-0229: Implement and test network requirement notice.
-   [ ] V8-0230: Implement and test start confirmation.
-   [ ] V8-0231: Implement and test eligibility check.
-   [ ] V8-0232: Implement and test attempt limit check.
-   [ ] V8-0233: Implement and test availability check.
-   [ ] V8-0234: Implement and test instruction localization.
-   [ ] V8-0235: Implement and test instruction version.
-   [ ] V8-0236: Implement and test instruction scroll state.
-   [ ] V8-0237: Implement and test start button state.
-   [ ] V8-0238: Implement and test start error recovery.
-   [ ] V8-0239: Implement and test server time sync.
-   [ ] V8-0240: Implement and test attempt creation.

## 25.13 Exam Question UI --- 20 checkpoints

-   [ ] V8-0241: Implement and test one-question layout.
-   [ ] V8-0242: Implement and test question number.
-   [ ] V8-0243: Implement and test question text.
-   [ ] V8-0244: Implement and test option cards.
-   [ ] V8-0245: Implement and test Bangla option labels.
-   [ ] V8-0246: Implement and test English option labels.
-   [ ] V8-0247: Implement and test selected state.
-   [ ] V8-0248: Implement and test locked state.
-   [ ] V8-0249: Implement and test answered state.
-   [ ] V8-0250: Implement and test unanswered state.
-   [ ] V8-0251: Implement and test question progress.
-   [ ] V8-0252: Implement and test next action.
-   [ ] V8-0253: Implement and test previous action.
-   [ ] V8-0254: Implement and test question palette.
-   [ ] V8-0255: Implement and test timer display.
-   [ ] V8-0256: Implement and test overall timer.
-   [ ] V8-0257: Implement and test per-question timer.
-   [ ] V8-0258: Implement and test accessibility semantics.
-   [ ] V8-0259: Implement and test long-question scrolling.
-   [ ] V8-0260: Implement and test small-screen layout.

## 25.14 Exam Answer Handling --- 20 checkpoints

-   [ ] V8-0261: Implement and test answer selection.
-   [ ] V8-0262: Implement and test answer confirmation.
-   [ ] V8-0263: Implement and test first-answer persistence.
-   [ ] V8-0264: Implement and test answer immutability.
-   [ ] V8-0265: Implement and test duplicate request rejection.
-   [ ] V8-0266: Implement and test answer timestamp.
-   [ ] V8-0267: Implement and test question ID binding.
-   [ ] V8-0268: Implement and test attempt ID binding.
-   [ ] V8-0269: Implement and test deadline validation.
-   [ ] V8-0270: Implement and test late answer rejection.
-   [ ] V8-0271: Implement and test unanswered handling.
-   [ ] V8-0272: Implement and test app restart recovery.
-   [ ] V8-0273: Implement and test network retry queue.
-   [ ] V8-0274: Implement and test server reconciliation.
-   [ ] V8-0275: Implement and test answer state refresh.
-   [ ] V8-0276: Implement and test answer audit record.
-   [ ] V8-0277: Implement and test correct-answer secrecy.
-   [ ] V8-0278: Implement and test option tamper validation.
-   [ ] V8-0279: Implement and test transaction consistency.
-   [ ] V8-0280: Implement and test answer test coverage.

## 25.15 Exam Timer --- 20 checkpoints

-   [ ] V8-0281: Implement and test overall timer setup.
-   [ ] V8-0282: Implement and test per-question timer setup.
-   [ ] V8-0283: Implement and test five-second option.
-   [ ] V8-0284: Implement and test ten-second option.
-   [ ] V8-0285: Implement and test thirty-second option.
-   [ ] V8-0286: Implement and test one-minute option.
-   [ ] V8-0287: Implement and test timer start timestamp.
-   [ ] V8-0288: Implement and test trusted deadline.
-   [ ] V8-0289: Implement and test device clock independence.
-   [ ] V8-0290: Implement and test background handling.
-   [ ] V8-0291: Implement and test process-death recovery.
-   [ ] V8-0292: Implement and test timer display refresh.
-   [ ] V8-0293: Implement and test auto advance policy.
-   [ ] V8-0294: Implement and test auto submit policy.
-   [ ] V8-0295: Implement and test timer expiry event.
-   [ ] V8-0296: Implement and test deadline conflict handling.
-   [ ] V8-0297: Implement and test time sync failure state.
-   [ ] V8-0298: Implement and test timer audit data.
-   [ ] V8-0299: Implement and test timer test coverage.
-   [ ] V8-0300: Implement and test timer accessibility.

## 25.16 Exam Security --- 20 checkpoints

-   [ ] V8-0301: Implement and test FLAG_SECURE activation.
-   [ ] V8-0302: Implement and test secure screen scope.
-   [ ] V8-0303: Implement and test secure flag cleanup.
-   [ ] V8-0304: Implement and test screen-capture limitation notice.
-   [ ] V8-0305: Implement and test recording limitation notice.
-   [ ] V8-0306: Implement and test casting limitation notice.
-   [ ] V8-0307: Implement and test dynamic watermark.
-   [ ] V8-0308: Implement and test watermark user fragment.
-   [ ] V8-0309: Implement and test watermark attempt fragment.
-   [ ] V8-0310: Implement and test watermark timestamp.
-   [ ] V8-0311: Implement and test sensitive-data minimization.
-   [ ] V8-0312: Implement and test app-switch behavior.
-   [ ] V8-0313: Implement and test screenshot QA.
-   [ ] V8-0314: Implement and test recording QA.
-   [ ] V8-0315: Implement and test external-camera limitation.
-   [ ] V8-0316: Implement and test secure navigation.
-   [ ] V8-0317: Implement and test unauthorized attempt block.
-   [ ] V8-0318: Implement and test tamper signal logging.
-   [ ] V8-0319: Implement and test security event review.
-   [ ] V8-0320: Implement and test security documentation.

## 25.17 Auto Submit --- 20 checkpoints

-   [ ] V8-0321: Implement and test deadline trigger.
-   [ ] V8-0322: Implement and test manual submit confirmation.
-   [ ] V8-0323: Implement and test automatic submit event.
-   [ ] V8-0324: Implement and test idempotent submit.
-   [ ] V8-0325: Implement and test pending network submit.
-   [ ] V8-0326: Implement and test submit retry.
-   [ ] V8-0327: Implement and test server accepted status.
-   [ ] V8-0328: Implement and test submit rejected status.
-   [ ] V8-0329: Implement and test unanswered finalization.
-   [ ] V8-0330: Implement and test attempt closure.
-   [ ] V8-0331: Implement and test result calculation trigger.
-   [ ] V8-0332: Implement and test duplicate submit prevention.
-   [ ] V8-0333: Implement and test submit timestamp.
-   [ ] V8-0334: Implement and test late submission rejection.
-   [ ] V8-0335: Implement and test app restart reconciliation.
-   [ ] V8-0336: Implement and test submission receipt.
-   [ ] V8-0337: Implement and test submission error UI.
-   [ ] V8-0338: Implement and test submission audit.
-   [ ] V8-0339: Implement and test submit test.
-   [ ] V8-0340: Implement and test result consistency.

## 25.18 Results --- 20 checkpoints

-   [ ] V8-0341: Implement and test result summary.
-   [ ] V8-0342: Implement and test correct count.
-   [ ] V8-0343: Implement and test wrong count.
-   [ ] V8-0344: Implement and test unanswered count.
-   [ ] V8-0345: Implement and test total marks.
-   [ ] V8-0346: Implement and test earned marks.
-   [ ] V8-0347: Implement and test percentage.
-   [ ] V8-0348: Implement and test pass threshold.
-   [ ] V8-0349: Implement and test pass status.
-   [ ] V8-0350: Implement and test fail status.
-   [ ] V8-0351: Implement and test time used.
-   [ ] V8-0352: Implement and test sheet number.
-   [ ] V8-0353: Implement and test attempt number.
-   [ ] V8-0354: Implement and test result timestamp.
-   [ ] V8-0355: Implement and test result detail.
-   [ ] V8-0356: Implement and test review permission.
-   [ ] V8-0357: Implement and test explanation permission.
-   [ ] V8-0358: Implement and test result PDF layout.
-   [ ] V8-0359: Implement and test result verification code.
-   [ ] V8-0360: Implement and test result access control.

## 25.19 Leaderboard --- 20 checkpoints

-   [ ] V8-0361: Implement and test global ranking.
-   [ ] V8-0362: Implement and test weekly ranking.
-   [ ] V8-0363: Implement and test monthly ranking.
-   [ ] V8-0364: Implement and test category ranking.
-   [ ] V8-0365: Implement and test sheet ranking.
-   [ ] V8-0366: Implement and test score sorting.
-   [ ] V8-0367: Implement and test tie-break configuration.
-   [ ] V8-0368: Implement and test elapsed-time tie-break.
-   [ ] V8-0369: Implement and test rank pending state.
-   [ ] V8-0370: Implement and test anti-cheat hold.
-   [ ] V8-0371: Implement and test public display name.
-   [ ] V8-0372: Implement and test avatar privacy.
-   [ ] V8-0373: Implement and test pagination.
-   [ ] V8-0374: Implement and test current-user rank.
-   [ ] V8-0375: Implement and test empty leaderboard.
-   [ ] V8-0376: Implement and test leaderboard refresh.
-   [ ] V8-0377: Implement and test ranking recalculation.
-   [ ] V8-0378: Implement and test ranking audit.
-   [ ] V8-0379: Implement and test ranking access rules.
-   [ ] V8-0380: Implement and test leaderboard tests.

## 25.20 Rewards --- 20 checkpoints

-   [ ] V8-0381: Implement and test achievement list.
-   [ ] V8-0382: Implement and test achievement detail.
-   [ ] V8-0383: Implement and test badge artwork.
-   [ ] V8-0384: Implement and test badge unlock condition.
-   [ ] V8-0385: Implement and test streak counter.
-   [ ] V8-0386: Implement and test streak reset rule.
-   [ ] V8-0387: Implement and test daily challenge eligibility.
-   [ ] V8-0388: Implement and test challenge completion.
-   [ ] V8-0389: Implement and test reward history.
-   [ ] V8-0390: Implement and test reward status.
-   [ ] V8-0391: Implement and test reward notification.
-   [ ] V8-0392: Implement and test reward anti-abuse.
-   [ ] V8-0393: Implement and test reward policy disclosure.
-   [ ] V8-0394: Implement and test reward expiry.
-   [ ] V8-0395: Implement and test reward audit.
-   [ ] V8-0396: Implement and test reward privacy.
-   [ ] V8-0397: Implement and test reward loading.
-   [ ] V8-0398: Implement and test reward empty state.
-   [ ] V8-0399: Implement and test reward access rules.
-   [ ] V8-0400: Implement and test reward tests.

## 25.21 Wallet Design --- 20 checkpoints

-   [ ] V8-0401: Implement and test wallet overview.
-   [ ] V8-0402: Implement and test available balance placeholder.
-   [ ] V8-0403: Implement and test deposit entry screen.
-   [ ] V8-0404: Implement and test withdrawal entry screen.
-   [ ] V8-0405: Implement and test transaction list design.
-   [ ] V8-0406: Implement and test transaction detail design.
-   [ ] V8-0407: Implement and test pending status design.
-   [ ] V8-0408: Implement and test approved status design.
-   [ ] V8-0409: Implement and test rejected status design.
-   [ ] V8-0410: Implement and test disabled state.
-   [ ] V8-0411: Implement and test coming-soon message.
-   [ ] V8-0412: Implement and test no fake balance.
-   [ ] V8-0413: Implement and test no client balance write.
-   [ ] V8-0414: Implement and test ledger schema.
-   [ ] V8-0415: Implement and test idempotency field.
-   [ ] V8-0416: Implement and test admin adjustment design.
-   [ ] V8-0417: Implement and test wallet privacy.
-   [ ] V8-0418: Implement and test wallet error state.
-   [ ] V8-0419: Implement and test wallet empty state.
-   [ ] V8-0420: Implement and test wallet acceptance tests.

## 25.22 Manual Payment Design --- 20 checkpoints

-   [ ] V8-0421: Implement and test manual payment toggle.
-   [ ] V8-0422: Implement and test payment method list.
-   [ ] V8-0423: Implement and test bKash configuration field.
-   [ ] V8-0424: Implement and test Nagad configuration field.
-   [ ] V8-0425: Implement and test Rocket configuration field.
-   [ ] V8-0426: Implement and test recipient number display.
-   [ ] V8-0427: Implement and test payment instructions.
-   [ ] V8-0428: Implement and test amount entry UI.
-   [ ] V8-0429: Implement and test transaction ID field.
-   [ ] V8-0430: Implement and test receipt picker.
-   [ ] V8-0431: Implement and test submission preview.
-   [ ] V8-0432: Implement and test pending status.
-   [ ] V8-0433: Implement and test approval status.
-   [ ] V8-0434: Implement and test rejection status.
-   [ ] V8-0435: Implement and test admin review queue.
-   [ ] V8-0436: Implement and test admin rejection reason.
-   [ ] V8-0437: Implement and test payment history.
-   [ ] V8-0438: Implement and test disabled default state.
-   [ ] V8-0439: Implement and test no real transaction.
-   [ ] V8-0440: Implement and test payment design tests.

## 25.23 Automatic Payment Design --- 20 checkpoints

-   [ ] V8-0441: Implement and test automatic payment toggle.
-   [ ] V8-0442: Implement and test gateway selector.
-   [ ] V8-0443: Implement and test gateway status.
-   [ ] V8-0444: Implement and test merchant ID field.
-   [ ] V8-0445: Implement and test secret placeholder.
-   [ ] V8-0446: Implement and test credential status.
-   [ ] V8-0447: Implement and test payment initiation UI.
-   [ ] V8-0448: Implement and test redirect waiting state.
-   [ ] V8-0449: Implement and test callback status display.
-   [ ] V8-0450: Implement and test verified status.
-   [ ] V8-0451: Implement and test failed status.
-   [ ] V8-0452: Implement and test cancelled status.
-   [ ] V8-0453: Implement and test transaction history.
-   [ ] V8-0454: Implement and test gateway configuration audit.
-   [ ] V8-0455: Implement and test trusted verification requirement.
-   [ ] V8-0456: Implement and test no fake success.
-   [ ] V8-0457: Implement and test disabled default state.
-   [ ] V8-0458: Implement and test coming-soon state.
-   [ ] V8-0459: Implement and test gateway error state.
-   [ ] V8-0460: Implement and test payment design tests.

## 25.24 Admin Dashboard --- 20 checkpoints

-   [ ] V8-0461: Implement and test admin overview.
-   [ ] V8-0462: Implement and test total users metric.
-   [ ] V8-0463: Implement and test active users metric.
-   [ ] V8-0464: Implement and test new registrations metric.
-   [ ] V8-0465: Implement and test category count metric.
-   [ ] V8-0466: Implement and test published sheet metric.
-   [ ] V8-0467: Implement and test generation metric.
-   [ ] V8-0468: Implement and test attempts metric.
-   [ ] V8-0469: Implement and test completed exam metric.
-   [ ] V8-0470: Implement and test average score metric.
-   [ ] V8-0471: Implement and test pending review metric.
-   [ ] V8-0472: Implement and test payment configuration status.
-   [ ] V8-0473: Implement and test recent activity list.
-   [ ] V8-0474: Implement and test dashboard loading.
-   [ ] V8-0475: Implement and test dashboard error.
-   [ ] V8-0476: Implement and test dashboard refresh.
-   [ ] V8-0477: Implement and test admin grid cards.
-   [ ] V8-0478: Implement and test scrollable layout.
-   [ ] V8-0479: Implement and test module access control.
-   [ ] V8-0480: Implement and test dashboard tests.

## 25.25 Admin User Management --- 20 checkpoints

-   [ ] V8-0481: Implement and test user search.
-   [ ] V8-0482: Implement and test user detail.
-   [ ] V8-0483: Implement and test user status.
-   [ ] V8-0484: Implement and test block user.
-   [ ] V8-0485: Implement and test unblock user.
-   [ ] V8-0486: Implement and test suspend user.
-   [ ] V8-0487: Implement and test restore user.
-   [ ] V8-0488: Implement and test account activity.
-   [ ] V8-0489: Implement and test user quiz history.
-   [ ] V8-0490: Implement and test user result history.
-   [ ] V8-0491: Implement and test user entitlement list.
-   [ ] V8-0492: Implement and test device/session view.
-   [ ] V8-0493: Implement and test admin note.
-   [ ] V8-0494: Implement and test user data export permission.
-   [ ] V8-0495: Implement and test user privacy controls.
-   [ ] V8-0496: Implement and test role display.
-   [ ] V8-0497: Implement and test role change trusted flow.
-   [ ] V8-0498: Implement and test action confirmation.
-   [ ] V8-0499: Implement and test audit log.
-   [ ] V8-0500: Implement and test user management tests.

## 25.26 Admin Roles --- 20 checkpoints

-   [ ] V8-0501: Implement and test user role.
-   [ ] V8-0502: Implement and test admin role.
-   [ ] V8-0503: Implement and test support role.
-   [ ] V8-0504: Implement and test content manager role.
-   [ ] V8-0505: Implement and test least privilege.
-   [ ] V8-0506: Implement and test role assignment approval.
-   [ ] V8-0507: Implement and test custom claim integration.
-   [ ] V8-0508: Implement and test role refresh.
-   [ ] V8-0509: Implement and test unauthorized route denial.
-   [ ] V8-0510: Implement and test admin email allowlist support.
-   [ ] V8-0511: Implement and test no self-promotion.
-   [ ] V8-0512: Implement and test role audit.
-   [ ] V8-0513: Implement and test role revocation.
-   [ ] V8-0514: Implement and test session revalidation.
-   [ ] V8-0515: Implement and test permission matrix.
-   [ ] V8-0516: Implement and test Firestore rules coverage.
-   [ ] V8-0517: Implement and test role error state.
-   [ ] V8-0518: Implement and test role migration.
-   [ ] V8-0519: Implement and test role test cases.
-   [ ] V8-0520: Implement and test role documentation.

## 25.27 Admin Sheet Manager --- 20 checkpoints

-   [ ] V8-0521: Implement and test create sheet.
-   [ ] V8-0522: Implement and test edit sheet metadata.
-   [ ] V8-0523: Implement and test publish sheet.
-   [ ] V8-0524: Implement and test unpublish sheet.
-   [ ] V8-0525: Implement and test archive sheet.
-   [ ] V8-0526: Implement and test restore sheet.
-   [ ] V8-0527: Implement and test sheet number generation.
-   [ ] V8-0528: Implement and test sheet number search.
-   [ ] V8-0529: Implement and test category assignment.
-   [ ] V8-0530: Implement and test question assignment.
-   [ ] V8-0531: Implement and test generation mode.
-   [ ] V8-0532: Implement and test attempt limit.
-   [ ] V8-0533: Implement and test availability schedule.
-   [ ] V8-0534: Implement and test price display metadata.
-   [ ] V8-0535: Implement and test difficulty setting.
-   [ ] V8-0536: Implement and test sheet preview.
-   [ ] V8-0537: Implement and test sheet duplicate warning.
-   [ ] V8-0538: Implement and test sheet audit history.
-   [ ] V8-0539: Implement and test sheet export.
-   [ ] V8-0540: Implement and test sheet permission tests.

## 25.28 Admin Exam Configuration --- 20 checkpoints

-   [ ] V8-0541: Implement and test overall duration.
-   [ ] V8-0542: Implement and test per-question duration.
-   [ ] V8-0543: Implement and test question count.
-   [ ] V8-0544: Implement and test total marks.
-   [ ] V8-0545: Implement and test marks per question.
-   [ ] V8-0546: Implement and test negative marking.
-   [ ] V8-0547: Implement and test pass mark.
-   [ ] V8-0548: Implement and test attempt limit.
-   [ ] V8-0549: Implement and test question navigation policy.
-   [ ] V8-0550: Implement and test auto advance.
-   [ ] V8-0551: Implement and test auto submit.
-   [ ] V8-0552: Implement and test start time.
-   [ ] V8-0553: Implement and test end time.
-   [ ] V8-0554: Implement and test review policy.
-   [ ] V8-0555: Implement and test answer reveal policy.
-   [ ] V8-0556: Implement and test watermark policy.
-   [ ] V8-0557: Implement and test secure screen policy.
-   [ ] V8-0558: Implement and test configuration validation.
-   [ ] V8-0559: Implement and test configuration version.
-   [ ] V8-0560: Implement and test exam config tests.

## 25.29 Admin Branding --- 20 checkpoints

-   [ ] V8-0561: Implement and test app display name.
-   [ ] V8-0562: Implement and test brand name.
-   [ ] V8-0563: Implement and test logo upload.
-   [ ] V8-0564: Implement and test owner name.
-   [ ] V8-0565: Implement and test organization name.
-   [ ] V8-0566: Implement and test address field.
-   [ ] V8-0567: Implement and test contact phone.
-   [ ] V8-0568: Implement and test contact email.
-   [ ] V8-0569: Implement and test website URL.
-   [ ] V8-0570: Implement and test support URL.
-   [ ] V8-0571: Implement and test terms URL.
-   [ ] V8-0572: Implement and test privacy URL.
-   [ ] V8-0573: Implement and test report header.
-   [ ] V8-0574: Implement and test report footer.
-   [ ] V8-0575: Implement and test brand color settings.
-   [ ] V8-0576: Implement and test branding preview.
-   [ ] V8-0577: Implement and test branding version.
-   [ ] V8-0578: Implement and test historical report snapshot.
-   [ ] V8-0579: Implement and test branding permission.
-   [ ] V8-0580: Implement and test branding tests.

## 25.30 Admin Contact --- 20 checkpoints

-   [ ] V8-0581: Implement and test support email.
-   [ ] V8-0582: Implement and test support phone.
-   [ ] V8-0583: Implement and test business address.
-   [ ] V8-0584: Implement and test website contact link.
-   [ ] V8-0585: Implement and test help center URL.
-   [ ] V8-0586: Implement and test social link list.
-   [ ] V8-0587: Implement and test contact visibility.
-   [ ] V8-0588: Implement and test contact validation.
-   [ ] V8-0589: Implement and test contact preview.
-   [ ] V8-0590: Implement and test contact version.
-   [ ] V8-0591: Implement and test contact audit.
-   [ ] V8-0592: Implement and test user contact page.
-   [ ] V8-0593: Implement and test tap-to-call action.
-   [ ] V8-0594: Implement and test email action.
-   [ ] V8-0595: Implement and test external-link validation.
-   [ ] V8-0596: Implement and test empty contact state.
-   [ ] V8-0597: Implement and test contact loading.
-   [ ] V8-0598: Implement and test contact error.
-   [ ] V8-0599: Implement and test privacy review.
-   [ ] V8-0600: Implement and test contact tests.

## 25.31 Admin Banner Manager --- 20 checkpoints

-   [ ] V8-0601: Implement and test login banner list.
-   [ ] V8-0602: Implement and test home banner list.
-   [ ] V8-0603: Implement and test gallery picker.
-   [ ] V8-0604: Implement and test image preview.
-   [ ] V8-0605: Implement and test image crop.
-   [ ] V8-0606: Implement and test title field.
-   [ ] V8-0607: Implement and test subtitle field.
-   [ ] V8-0608: Implement and test alt text.
-   [ ] V8-0609: Implement and test sort order.
-   [ ] V8-0610: Implement and test active toggle.
-   [ ] V8-0611: Implement and test schedule fields.
-   [ ] V8-0612: Implement and test click action.
-   [ ] V8-0613: Implement and test publish action.
-   [ ] V8-0614: Implement and test unpublish action.
-   [ ] V8-0615: Implement and test delete confirmation.
-   [ ] V8-0616: Implement and test upload progress.
-   [ ] V8-0617: Implement and test upload retry.
-   [ ] V8-0618: Implement and test URL validation.
-   [ ] V8-0619: Implement and test banner audit.
-   [ ] V8-0620: Implement and test banner tests.

## 25.32 Image Provider --- 20 checkpoints

-   [ ] V8-0621: Implement and test Photo Picker integration.
-   [ ] V8-0622: Implement and test MIME validation.
-   [ ] V8-0623: Implement and test file-size validation.
-   [ ] V8-0624: Implement and test image compression.
-   [ ] V8-0625: Implement and test thumbnail generation.
-   [ ] V8-0626: Implement and test upload progress.
-   [ ] V8-0627: Implement and test upload retry.
-   [ ] V8-0628: Implement and test provider abstraction.
-   [ ] V8-0629: Implement and test ImageBB configuration UI.
-   [ ] V8-0630: Implement and test secret handling requirement.
-   [ ] V8-0631: Implement and test trusted proxy contract.
-   [ ] V8-0632: Implement and test Firebase Storage alternative.
-   [ ] V8-0633: Implement and test URL metadata.
-   [ ] V8-0634: Implement and test broken image fallback.
-   [ ] V8-0635: Implement and test cache policy.
-   [ ] V8-0636: Implement and test image deletion policy.
-   [ ] V8-0637: Implement and test uploader attribution.
-   [ ] V8-0638: Implement and test image audit.
-   [ ] V8-0639: Implement and test privacy permission review.
-   [ ] V8-0640: Implement and test image upload tests.

## 25.33 Notifications --- 20 checkpoints

-   [ ] V8-0641: Implement and test notification inbox.
-   [ ] V8-0642: Implement and test unread count.
-   [ ] V8-0643: Implement and test mark read.
-   [ ] V8-0644: Implement and test mark all read.
-   [ ] V8-0645: Implement and test notification detail.
-   [ ] V8-0646: Implement and test announcement type.
-   [ ] V8-0647: Implement and test quiz reminder.
-   [ ] V8-0648: Implement and test result notification.
-   [ ] V8-0649: Implement and test admin broadcast.
-   [ ] V8-0650: Implement and test target audience.
-   [ ] V8-0651: Implement and test schedule field.
-   [ ] V8-0652: Implement and test deep link.
-   [ ] V8-0653: Implement and test push permission prompt.
-   [ ] V8-0654: Implement and test FCM token registration.
-   [ ] V8-0655: Implement and test token refresh.
-   [ ] V8-0656: Implement and test delivery state.
-   [ ] V8-0657: Implement and test empty state.
-   [ ] V8-0658: Implement and test notification pagination.
-   [ ] V8-0659: Implement and test notification audit.
-   [ ] V8-0660: Implement and test notification tests.

## 25.34 Support --- 20 checkpoints

-   [ ] V8-0661: Implement and test help center.
-   [ ] V8-0662: Implement and test FAQ list.
-   [ ] V8-0663: Implement and test FAQ search.
-   [ ] V8-0664: Implement and test support ticket create.
-   [ ] V8-0665: Implement and test ticket category.
-   [ ] V8-0666: Implement and test ticket priority.
-   [ ] V8-0667: Implement and test ticket status.
-   [ ] V8-0668: Implement and test ticket conversation.
-   [ ] V8-0669: Implement and test attachment preview.
-   [ ] V8-0670: Implement and test admin reply.
-   [ ] V8-0671: Implement and test user reply.
-   [ ] V8-0672: Implement and test ticket close.
-   [ ] V8-0673: Implement and test reopen request.
-   [ ] V8-0674: Implement and test support notification.
-   [ ] V8-0675: Implement and test support access rules.
-   [ ] V8-0676: Implement and test privacy warning.
-   [ ] V8-0677: Implement and test empty support state.
-   [ ] V8-0678: Implement and test support pagination.
-   [ ] V8-0679: Implement and test support audit.
-   [ ] V8-0680: Implement and test support tests.

## 25.35 Reports --- 20 checkpoints

-   [ ] V8-0681: Implement and test user report.
-   [ ] V8-0682: Implement and test sheet report.
-   [ ] V8-0683: Implement and test attempt report.
-   [ ] V8-0684: Implement and test result report.
-   [ ] V8-0685: Implement and test category report.
-   [ ] V8-0686: Implement and test generation report.
-   [ ] V8-0687: Implement and test leaderboard export.
-   [ ] V8-0688: Implement and test CSV export design.
-   [ ] V8-0689: Implement and test PDF export.
-   [ ] V8-0690: Implement and test date filters.
-   [ ] V8-0691: Implement and test user filters.
-   [ ] V8-0692: Implement and test sheet filters.
-   [ ] V8-0693: Implement and test report job status.
-   [ ] V8-0694: Implement and test large export handling.
-   [ ] V8-0695: Implement and test download permission.
-   [ ] V8-0696: Implement and test export audit.
-   [ ] V8-0697: Implement and test sensitive field masking.
-   [ ] V8-0698: Implement and test report error state.
-   [ ] V8-0699: Implement and test report pagination.
-   [ ] V8-0700: Implement and test report tests.

## 25.36 Audit Logs --- 20 checkpoints

-   [ ] V8-0701: Implement and test admin login event.
-   [ ] V8-0702: Implement and test role change event.
-   [ ] V8-0703: Implement and test user block event.
-   [ ] V8-0704: Implement and test sheet publish event.
-   [ ] V8-0705: Implement and test question edit event.
-   [ ] V8-0706: Implement and test AI generation event.
-   [ ] V8-0707: Implement and test banner publish event.
-   [ ] V8-0708: Implement and test payment setting change.
-   [ ] V8-0709: Implement and test wallet adjustment event.
-   [ ] V8-0710: Implement and test report export event.
-   [ ] V8-0711: Implement and test actor UID.
-   [ ] V8-0712: Implement and test target ID.
-   [ ] V8-0713: Implement and test timestamp.
-   [ ] V8-0714: Implement and test reason field.
-   [ ] V8-0715: Implement and test immutable policy.
-   [ ] V8-0716: Implement and test admin log search.
-   [ ] V8-0717: Implement and test date filter.
-   [ ] V8-0718: Implement and test pagination.
-   [ ] V8-0719: Implement and test sensitive-data redaction.
-   [ ] V8-0720: Implement and test audit tests.

## 25.37 Feature Flags --- 20 checkpoints

-   [ ] V8-0721: Implement and test feature flag list.
-   [ ] V8-0722: Implement and test feature enable.
-   [ ] V8-0723: Implement and test feature disable.
-   [ ] V8-0724: Implement and test role targeting.
-   [ ] V8-0725: Implement and test user targeting.
-   [ ] V8-0726: Implement and test percentage rollout design.
-   [ ] V8-0727: Implement and test flag description.
-   [ ] V8-0728: Implement and test flag owner.
-   [ ] V8-0729: Implement and test flag version.
-   [ ] V8-0730: Implement and test flag audit.
-   [ ] V8-0731: Implement and test safe default.
-   [ ] V8-0732: Implement and test remote refresh.
-   [ ] V8-0733: Implement and test cache fallback.
-   [ ] V8-0734: Implement and test unknown flag behavior.
-   [ ] V8-0735: Implement and test dependency validation.
-   [ ] V8-0736: Implement and test payment flags.
-   [ ] V8-0737: Implement and test AI flags.
-   [ ] V8-0738: Implement and test leaderboard flags.
-   [ ] V8-0739: Implement and test flag permission.
-   [ ] V8-0740: Implement and test flag tests.

## 25.38 App Configuration --- 20 checkpoints

-   [ ] V8-0741: Implement and test maintenance mode.
-   [ ] V8-0742: Implement and test minimum version.
-   [ ] V8-0743: Implement and test latest version.
-   [ ] V8-0744: Implement and test force update.
-   [ ] V8-0745: Implement and test optional update.
-   [ ] V8-0746: Implement and test announcement message.
-   [ ] V8-0747: Implement and test support links.
-   [ ] V8-0748: Implement and test default language.
-   [ ] V8-0749: Implement and test theme default.
-   [ ] V8-0750: Implement and test exam defaults.
-   [ ] V8-0751: Implement and test feature defaults.
-   [ ] V8-0752: Implement and test configuration validation.
-   [ ] V8-0753: Implement and test configuration version.
-   [ ] V8-0754: Implement and test cache refresh.
-   [ ] V8-0755: Implement and test offline fallback.
-   [ ] V8-0756: Implement and test admin permission.
-   [ ] V8-0757: Implement and test config audit.
-   [ ] V8-0758: Implement and test invalid config fallback.
-   [ ] V8-0759: Implement and test startup config loading.
-   [ ] V8-0760: Implement and test config tests.

## 25.39 Firebase Integration --- 20 checkpoints

-   [ ] V8-0761: Implement and test Firebase project setup.
-   [ ] V8-0762: Implement and test google-services integration.
-   [ ] V8-0763: Implement and test Auth initialization.
-   [ ] V8-0764: Implement and test Firestore initialization.
-   [ ] V8-0765: Implement and test Realtime Database initialization.
-   [ ] V8-0766: Implement and test FCM initialization.
-   [ ] V8-0767: Implement and test App Check setup.
-   [ ] V8-0768: Implement and test emulator configuration.
-   [ ] V8-0769: Implement and test Firestore indexes.
-   [ ] V8-0770: Implement and test Firestore rules.
-   [ ] V8-0771: Implement and test Realtime rules.
-   [ ] V8-0772: Implement and test listener lifecycle.
-   [ ] V8-0773: Implement and test pagination queries.
-   [ ] V8-0774: Implement and test transaction usage.
-   [ ] V8-0775: Implement and test offline persistence policy.
-   [ ] V8-0776: Implement and test error mapping.
-   [ ] V8-0777: Implement and test data converters.
-   [ ] V8-0778: Implement and test repository abstraction.
-   [ ] V8-0779: Implement and test environment separation.
-   [ ] V8-0780: Implement and test Firebase integration tests.

## 25.40 Security Rules --- 20 checkpoints

-   [ ] V8-0781: Implement and test deny-by-default rules.
-   [ ] V8-0782: Implement and test profile owner read.
-   [ ] V8-0783: Implement and test profile safe update.
-   [ ] V8-0784: Implement and test role write denial.
-   [ ] V8-0785: Implement and test admin claim check.
-   [ ] V8-0786: Implement and test question answer secrecy.
-   [ ] V8-0787: Implement and test attempt ownership.
-   [ ] V8-0788: Implement and test answer write validation.
-   [ ] V8-0789: Implement and test answer immutability strategy.
-   [ ] V8-0790: Implement and test result write restriction.
-   [ ] V8-0791: Implement and test wallet write restriction.
-   [ ] V8-0792: Implement and test payment verification restriction.
-   [ ] V8-0793: Implement and test banner admin write.
-   [ ] V8-0794: Implement and test category admin write.
-   [ ] V8-0795: Implement and test audit admin write.
-   [ ] V8-0796: Implement and test private field protection.
-   [ ] V8-0797: Implement and test App Check enforcement.
-   [ ] V8-0798: Implement and test rules emulator tests.
-   [ ] V8-0799: Implement and test rules review.
-   [ ] V8-0800: Implement and test security documentation.

## 25.41 Performance --- 20 checkpoints

-   [ ] V8-0801: Implement and test lazy lists.
-   [ ] V8-0802: Implement and test stable keys.
-   [ ] V8-0803: Implement and test pagination.
-   [ ] V8-0804: Implement and test query limits.
-   [ ] V8-0805: Implement and test listener cleanup.
-   [ ] V8-0806: Implement and test search debounce.
-   [ ] V8-0807: Implement and test image cache.
-   [ ] V8-0808: Implement and test image compression.
-   [ ] V8-0809: Implement and test background dispatcher.
-   [ ] V8-0810: Implement and test lifecycle-aware state.
-   [ ] V8-0811: Implement and test structured concurrency.
-   [ ] V8-0812: Implement and test retry backoff.
-   [ ] V8-0813: Implement and test offline cache.
-   [ ] V8-0814: Implement and test startup profiling.
-   [ ] V8-0815: Implement and test frame profiling.
-   [ ] V8-0816: Implement and test memory profiling.
-   [ ] V8-0817: Implement and test large text handling.
-   [ ] V8-0818: Implement and test network timeout.
-   [ ] V8-0819: Implement and test performance dashboard.
-   [ ] V8-0820: Implement and test performance tests.

## 25.42 Accessibility --- 20 checkpoints

-   [ ] V8-0821: Implement and test content descriptions.
-   [ ] V8-0822: Implement and test TalkBack labels.
-   [ ] V8-0823: Implement and test 48dp touch targets.
-   [ ] V8-0824: Implement and test contrast check.
-   [ ] V8-0825: Implement and test font scaling.
-   [ ] V8-0826: Implement and test focus order.
-   [ ] V8-0827: Implement and test keyboard support.
-   [ ] V8-0828: Implement and test error announcements.
-   [ ] V8-0829: Implement and test timer accessibility.
-   [ ] V8-0830: Implement and test option selection semantics.
-   [ ] V8-0831: Implement and test button labels.
-   [ ] V8-0832: Implement and test icon labels.
-   [ ] V8-0833: Implement and test reduced motion consideration.
-   [ ] V8-0834: Implement and test color-independent status.
-   [ ] V8-0835: Implement and test form labels.
-   [ ] V8-0836: Implement and test dialog focus.
-   [ ] V8-0837: Implement and test drawer focus.
-   [ ] V8-0838: Implement and test screen reader test.
-   [ ] V8-0839: Implement and test accessibility audit.
-   [ ] V8-0840: Implement and test accessibility fixes.

## 25.43 Localization --- 20 checkpoints

-   [ ] V8-0841: Implement and test Bangla strings.
-   [ ] V8-0842: Implement and test English strings.
-   [ ] V8-0843: Implement and test localized dates.
-   [ ] V8-0844: Implement and test localized numbers.
-   [ ] V8-0845: Implement and test Bangla option labels.
-   [ ] V8-0846: Implement and test English option labels.
-   [ ] V8-0847: Implement and test language selector.
-   [ ] V8-0848: Implement and test persist language.
-   [ ] V8-0849: Implement and test fallback strings.
-   [ ] V8-0850: Implement and test localized errors.
-   [ ] V8-0851: Implement and test localized notifications.
-   [ ] V8-0852: Implement and test localized exam instructions.
-   [ ] V8-0853: Implement and test localized reports.
-   [ ] V8-0854: Implement and test font coverage.
-   [ ] V8-0855: Implement and test text expansion.
-   [ ] V8-0856: Implement and test plural rules.
-   [ ] V8-0857: Implement and test content language metadata.
-   [ ] V8-0858: Implement and test RTL readiness.
-   [ ] V8-0859: Implement and test translation audit.
-   [ ] V8-0860: Implement and test localization tests.

## 25.44 Offline Reliability --- 20 checkpoints

-   [ ] V8-0861: Implement and test offline banner.
-   [ ] V8-0862: Implement and test cached categories.
-   [ ] V8-0863: Implement and test cached sheet metadata.
-   [ ] V8-0864: Implement and test network reconnect.
-   [ ] V8-0865: Implement and test pending state.
-   [ ] V8-0866: Implement and test retry action.
-   [ ] V8-0867: Implement and test stale data label.
-   [ ] V8-0868: Implement and test no false success.
-   [ ] V8-0869: Implement and test attempt recovery.
-   [ ] V8-0870: Implement and test answer reconciliation.
-   [ ] V8-0871: Implement and test generation pending recovery.
-   [ ] V8-0872: Implement and test image cache fallback.
-   [ ] V8-0873: Implement and test auth offline handling.
-   [ ] V8-0874: Implement and test Firestore offline behavior.
-   [ ] V8-0875: Implement and test conflict handling.
-   [ ] V8-0876: Implement and test duplicate request protection.
-   [ ] V8-0877: Implement and test timeout messaging.
-   [ ] V8-0878: Implement and test connectivity observer.
-   [ ] V8-0879: Implement and test offline test matrix.
-   [ ] V8-0880: Implement and test recovery tests.

## 25.45 Website Readiness --- 20 checkpoints

-   [ ] V8-0881: Implement and test shared domain models.
-   [ ] V8-0882: Implement and test stable identifiers.
-   [ ] V8-0883: Implement and test documented schema.
-   [ ] V8-0884: Implement and test documented permissions.
-   [ ] V8-0885: Implement and test route inventory.
-   [ ] V8-0886: Implement and test business rules separation.
-   [ ] V8-0887: Implement and test backend contract.
-   [ ] V8-0888: Implement and test pagination contract.
-   [ ] V8-0889: Implement and test filter contract.
-   [ ] V8-0890: Implement and test timestamp conventions.
-   [ ] V8-0891: Implement and test image URL conventions.
-   [ ] V8-0892: Implement and test brand tokens.
-   [ ] V8-0893: Implement and test localization keys.
-   [ ] V8-0894: Implement and test report data contract.
-   [ ] V8-0895: Implement and test auth provider plan.
-   [ ] V8-0896: Implement and test role contract.
-   [ ] V8-0897: Implement and test feature flag contract.
-   [ ] V8-0898: Implement and test migration plan.
-   [ ] V8-0899: Implement and test web security review.
-   [ ] V8-0900: Implement and test website readiness checklist.

## 25.46 Release Quality --- 20 checkpoints

-   [ ] V8-0901: Implement and test debug build.
-   [ ] V8-0902: Implement and test release build.
-   [ ] V8-0903: Implement and test APK install test.
-   [ ] V8-0904: Implement and test AAB build.
-   [ ] V8-0905: Implement and test startup test.
-   [ ] V8-0906: Implement and test login test.
-   [ ] V8-0907: Implement and test role test.
-   [ ] V8-0908: Implement and test navigation test.
-   [ ] V8-0909: Implement and test quiz end-to-end test.
-   [ ] V8-0910: Implement and test timer test.
-   [ ] V8-0911: Implement and test answer lock test.
-   [ ] V8-0912: Implement and test result test.
-   [ ] V8-0913: Implement and test Firebase rules test.
-   [ ] V8-0914: Implement and test offline test.
-   [ ] V8-0915: Implement and test accessibility test.
-   [ ] V8-0916: Implement and test crash review.
-   [ ] V8-0917: Implement and test dependency audit.
-   [ ] V8-0918: Implement and test secret scan.
-   [ ] V8-0919: Implement and test release notes.
-   [ ] V8-0920: Implement and test known limitations report.

**Inventory count:** 1000 individually numbered implementation/QA
checkpoints across 50 modules. checkpoints across 46 modules.

These are granular acceptance checkpoints, not a claim that every item
is already implemented. Google AI Studio must map each checkpoint to
actual code, Firebase data, security rules, tests, or a documented
dependency/limitation.

------------------------------------------------------------------------

# 26. GOOGLE AI STUDIO MASTER IMPLEMENTATION PROMPT

Copy the following prompt after uploading this Markdown file and the
user's Firebase configuration file.

## MASTER PROMPT

You are the senior Android architect, Kotlin engineer, Firebase
engineer, UI/UX designer, QA engineer, and security reviewer responsible
for implementing **Online Quiz System Version 8**.

Read the entire `ONLINE_QUIZ_SYSTEM_V8_MASTER_SPEC.md` before changing
code. Treat it as the primary product specification.

### Mandatory workflow

**Step 1 --- Inspect** - Inspect every project file and current build
configuration. - Identify whether this is a new project or an existing
project. - Identify current application ID, modules, Gradle versions,
SDK levels, dependencies, Firebase setup, and existing features. - Do
not overwrite existing working code without explaining why. - Produce a
concise audit and implementation plan.

**Step 2 --- Firebase setup** - Use Firebase only. Do not use
Supabase. - Integrate the Firebase configuration file supplied by the
user into the correct Android app module. - Verify that its Firebase
package/application ID matches `com.onlinequiz`. - If it does not match,
stop and explain the exact Firebase Console action required; do not
fabricate configuration. - Configure Firebase Authentication, Firestore,
and any other Firebase services actually required. - Never commit
private credentials or service-account files. - Generate and test
Firestore rules and required indexes. - Explain any Firebase plan
limitation honestly.

**Step 3 --- Build the architecture** - Use Kotlin, Jetpack Compose,
Material 3, lifecycle-aware state, repository pattern, domain/use-case
separation, and testable components. - Keep business rules independent
of Android UI for future website reuse. - Implement User and Admin role
routing in the same APK. - Enforce roles using trusted Firebase
authorization and Firestore Security Rules. - New registrations must
always be normal users. - Admin access must not be granted by email text
comparison alone.

**Step 4 --- Implement the complete UI** - Follow the Orange + Pink
design system. - Implement Login, Registration, Forgot Password, Google,
and GitHub sign-in flows. - Add the Login image slider. - Add the
separate Home image slider. - Implement the User Home dashboard, quick
actions, drawer, bottom navigation, category pages, quiz catalog,
profile, results, and notifications. - Implement the separate Admin
Dashboard with scrollable module cards and all specified admin
destinations. - Do not leave buttons inert. If a function is
intentionally unavailable, show a clear disabled/Coming Soon state.

**Step 5 --- Implement real Firebase data flow** - Connect every
applicable screen to repositories and Firebase. - Add loading, empty,
error, offline, retry, and success states. - Use pagination and bounded
queries. - Avoid unnecessary realtime listeners. - Never use fake
production data. - Seed demo data only in a clearly separated
development environment.

**Step 6 --- Implement quiz engine** - Implement categories, question
bank, sheet creation, exam configuration, question assignment,
per-question timers, overall timer, first-confirmed-answer lock,
auto-submit, results, and leaderboard. - Use trusted timestamps and
server-side validation for high-integrity exam rules. - Ensure a
repeated request cannot overwrite a locked answer. - Ensure a retry
cannot create duplicate generation jobs or duplicate entitlements. -
Reopening the same attempt must show the same assigned question
snapshot. - Do not reveal correct answers before allowed review.

**Step 7 --- Gemini AI** - AI is Admin-controlled and runs in the
background. - There is no end-user AI chatbot. - Implement structured
generation, schema validation, duplicate detection, review/approval,
failure handling, and generation history. - Never place Gemini API keys
in APK source/resources. - If a trusted backend is not available under
the user's selected Firebase plan, explain exactly what must be deployed
before secure AI generation can go live. Do not substitute an exposed
client API key.

**Step 8 --- Payment design only** - Implement Manual Payment and
Automatic Payment screens and Admin enable/disable settings. - Default
both to OFF. - If both are OFF, show payments unavailable. - Do not
process real payments, create fake transactions, or credit wallet
balances. - Document the trusted gateway verification required for
future activation.

**Step 9 --- Image management** - Use Android Photo Picker for gallery
selection. - Implement image preview, validation, compression, upload
state, retry, and slider publishing. - Provide ImageBB configuration
architecture, but do not expose its API key in the APK. - Use a trusted
backend proxy for production secret protection, or clearly mark the
feature as requiring that deployment. - Keep Firebase Storage as an
alternative provider if configured and available.

**Step 10 --- Test and build** - Add unit tests and Firebase Emulator
tests for critical rules and business logic. - Test authentication, role
routing, category loading, sheet generation workflow, timers, answer
immutability, auto-submit, results, and disabled payment states. - Run
Gradle build and fix compile errors. - Install/run the app where tooling
permits. - Do not report success for tests that were not run. - Produce
a feature matrix with Implemented / Partial / Blocked / Not Implemented
status. - Provide exact remaining manual Firebase Console steps.

### Final delivery requirements

Deliver complete source files, not isolated snippets. Include: - Kotlin
source. - Gradle configuration. - AndroidManifest. - Navigation and
UI. - Firebase repositories and models. - Firestore Security Rules. -
Required Firestore indexes. - Tests. - Setup guide. - Build guide. -
Release checklist. - Website-readiness notes. - Known limitations and
unresolved dependencies.

### Critical instruction

Do not stop after creating a visual prototype. Implement real data
operations and working interactions. Do not claim the entire app is
complete until the build succeeds, critical flows are tested, Firebase
permissions are verified, and every feature's status is honestly
reported.

If a requirement cannot be implemented safely with the available tools,
Firebase plan, or supplied credentials, do not fake it. Explain the
blocker, implement the safe UI/state contract where appropriate, and
provide the exact next action required.

**Begin with Step 1: inspect the uploaded project and Firebase
configuration.**

## Additional Module: Data Governance and Privacy --- 20 checkpoints

-   [ ] V8-0921: Implement and test privacy notice versioning.
-   [ ] V8-0922: Implement and test consent timestamp.
-   [ ] V8-0923: Implement and test data minimization review.
-   [ ] V8-0924: Implement and test profile data export request.
-   [ ] V8-0925: Implement and test account deletion workflow.
-   [ ] V8-0926: Implement and test retention schedule.
-   [ ] V8-0927: Implement and test retention enforcement job contract.
-   [ ] V8-0928: Implement and test personal data access audit.
-   [ ] V8-0929: Implement and test private field classification.
-   [ ] V8-0930: Implement and test public field allowlist.
-   [ ] V8-0931: Implement and test sensitive log redaction.
-   [ ] V8-0932: Implement and test data correction request.
-   [ ] V8-0933: Implement and test consent withdrawal handling.
-   [ ] V8-0934: Implement and test child-safety policy review.
-   [ ] V8-0935: Implement and test regional compliance checklist.
-   [ ] V8-0936: Implement and test data breach response plan.
-   [ ] V8-0937: Implement and test privacy contact route.
-   [ ] V8-0938: Implement and test third-party provider inventory.
-   [ ] V8-0939: Implement and test data processing disclosure.
-   [ ] V8-0940: Implement and test privacy QA review.

## Additional Module: Content Quality and Moderation --- 20 checkpoints

-   [ ] V8-0941: Implement and test question source metadata.
-   [ ] V8-0942: Implement and test question fact-check status.
-   [ ] V8-0943: Implement and test reviewer assignment.
-   [ ] V8-0944: Implement and test review comments.
-   [ ] V8-0945: Implement and test ambiguous question flag.
-   [ ] V8-0946: Implement and test multiple-correct-answer flag.
-   [ ] V8-0947: Implement and test no-correct-answer flag.
-   [ ] V8-0948: Implement and test outdated-content flag.
-   [ ] V8-0949: Implement and test language quality review.
-   [ ] V8-0950: Implement and test spelling review.
-   [ ] V8-0951: Implement and test difficulty calibration review.
-   [ ] V8-0952: Implement and test explanation quality review.
-   [ ] V8-0953: Implement and test sensitive-content review.
-   [ ] V8-0954: Implement and test duplicate similarity review.
-   [ ] V8-0955: Implement and test content version history.
-   [ ] V8-0956: Implement and test content rollback.
-   [ ] V8-0957: Implement and test report question issue.
-   [ ] V8-0958: Implement and test user feedback moderation.
-   [ ] V8-0959: Implement and test content publication approval.
-   [ ] V8-0960: Implement and test content quality audit.

## Additional Module: Operations and Diagnostics --- 20 checkpoints

-   [ ] V8-0961: Implement and test Firebase connection health screen.
-   [ ] V8-0962: Implement and test Firestore read/write diagnostics.
-   [ ] V8-0963: Implement and test authentication provider diagnostics.
-   [ ] V8-0964: Implement and test FCM configuration diagnostics.
-   [ ] V8-0965: Implement and test App Check status display.
-   [ ] V8-0966: Implement and test backend dependency status.
-   [ ] V8-0967: Implement and test AI service availability state.
-   [ ] V8-0968: Implement and test image provider availability state.
-   [ ] V8-0969: Implement and test configuration validation report.
-   [ ] V8-0970: Implement and test index requirement report.
-   [ ] V8-0971: Implement and test security rules deployment checklist.
-   [ ] V8-0972: Implement and test environment label.
-   [ ] V8-0973: Implement and test debug-only diagnostics gate.
-   [ ] V8-0974: Implement and test admin diagnostic export.
-   [ ] V8-0975: Implement and test crash report triage link.
-   [ ] V8-0976: Implement and test support bundle generation.
-   [ ] V8-0977: Implement and test operation status history.
-   [ ] V8-0978: Implement and test maintenance announcement preview.
-   [ ] V8-0979: Implement and test service degradation state.
-   [ ] V8-0980: Implement and test operations runbook.

## Additional Module: Build and Dependency Management --- 20 checkpoints

-   [ ] V8-0981: Implement and test Gradle wrapper validation.
-   [ ] V8-0982: Implement and test Kotlin plugin compatibility.
-   [ ] V8-0983: Implement and test Compose compiler compatibility.
-   [ ] V8-0984: Implement and test Android Gradle Plugin compatibility.
-   [ ] V8-0985: Implement and test minimum SDK review.
-   [ ] V8-0986: Implement and test target SDK review.
-   [ ] V8-0987: Implement and test compile SDK review.
-   [ ] V8-0988: Implement and test dependency version catalog.
-   [ ] V8-0989: Implement and test dependency license inventory.
-   [ ] V8-0990: Implement and test dependency vulnerability scan.
-   [ ] V8-0991: Implement and test unused dependency removal.
-   [ ] V8-0992: Implement and test manifest permission audit.
-   [ ] V8-0993: Implement and test release signing configuration guide.
-   [ ] V8-0994: Implement and test R8/proguard configuration.
-   [ ] V8-0995: Implement and test resource shrinking validation.
-   [ ] V8-0996: Implement and test APK size report.
-   [ ] V8-0997: Implement and test AAB packaging validation.
-   [ ] V8-0998: Implement and test reproducible build notes.
-   [ ] V8-0999: Implement and test CI build workflow.
-   [ ] V8-1000: Implement and test CI test workflow.
