# ONLINE QUIZ V2 — Full Project Audit, Gemini Live WebSocket & Release Upgrade Plan

**Source archive:** `online-quiz-v2.zip`  
**Audit date:** 2026-12-06  
**Target:** Existing Android Kotlin + Jetpack Compose app, React Admin Web, Firebase Auth/Firestore/Realtime Database/Cloud Functions  
**Purpose:** Give Google AI Studio one implementation specification and one master prompt to safely upgrade the existing project without replacing or breaking working features.

> **Important:** This document distinguishes (A) facts observed in the supplied ZIP, (B) required changes, and (C) recommended architecture. It is not a claim that the app has already been built, deployed, or live-tested. The AI coding agent must inspect the complete repository and run the actual build/tests before reporting completion.

---

## 1. Executive audit

The ZIP is a substantial existing project, not a blank starter. It already contains:

- Android app using Kotlin, Jetpack Compose and Material 3 (`applicationId = com.onlinequiz`, namespace `com.example`).
- React/Vite Admin Web (`admin-web/`).
- Firebase Authentication, Firestore, Realtime Database, Cloud Functions and Storage integration.
- Firebase security rules, indexes, configuration and schema/blueprint files.
- Gemini direct WebSocket client code in `app/src/main/java/com/example/data/remote/DirectApiClients.kt`.
- Server-side Gemini integration and question generation in `functions/src/index.ts`.
- Admin Gemini UI in `AdminGeminiTab.kt` and the web Admin Integrations section.
- Existing question selection, option shuffling, private answer-key storage and quiz-session creation.
- Wallet/deposit-related UI and Cloud Functions.
- Tests including `GeminiWebSocketAndPolishTest.kt`, quiz engine tests and Robolectric UI tests.

**Main conclusion:** Do not replace the app or create a second disconnected Gemini implementation. Refactor the current code into one secure, observable Gemini integration with separate responsibilities for normal quiz generation and optional Live WebSocket connectivity.

### Critical issues identified

| Priority | Finding from ZIP | Required action |
|---|---|---|
| Critical | Android contains a direct Gemini WebSocket client that builds a URL with the long-lived API key in the query string. | Remove the production use of a permanent key on the Android client. Use a server-issued, short-lived Live API token for client-to-Gemini WebSocket connections, or keep the whole connection server-side. |
| Critical | `FunctionsRepository.testGeminiConnection()` first attempts a local direct-key fallback before calling the server callable. | Make the server the authority. Do not save or use the permanent Gemini key in the APK. Remove the direct-key fallback from production flows. |
| High | The Android `GeminiDirectClient` currently has fallback model IDs including older/preview Live model names. | Use a server-controlled, configurable Live model ID verified against the current official Live API model list. Do not silently cycle through retired/unsupported models. |
| High | The existing `testGeminiConnection` Cloud Function tests `generateContent` (REST), not the Live WebSocket. | Keep this as the REST/API health test and add a separate authenticated Live-token/Live-WebSocket diagnostic path. Label each test accurately. |
| High | The Android WebSocket test combines a Live WebSocket attempt with a REST request. | Split the result into REST status and Live WebSocket status. A REST success must never be displayed as “WebSocket connected.” |
| High | Admin AI generation has no visible per-question timing controls in `AdminGeminiTab.kt`. | Add a dedicated Question Configuration screen/activity and persist the settings on the quiz sheet. |
| High | `adminGenerateAndSolveQuiz` creates sheets with `durationSeconds = max(120, questionCount * 60)` and does not write `perQuestionSeconds`, `autoAdvanceOnQuestionTimeout`, or generation mode. | Accept, validate and persist the full quiz timing/configuration fields. |
| High | `createQuizSession` already randomly selects approved questions and shuffles options, but `generationMode` is only copied from the sheet; it does not create AI-generated questions uniquely for every user. | Implement explicit `common_bank_randomized` and `personalized_bank` modes. Do not claim per-user AI generation unless implemented and load-tested. |
| High | `QuizSessionViewModel` derives each question countdown from local `System.currentTimeMillis()` when the question index changes. | Use a server-authoritative per-question deadline persisted per session/question. Reopening the app must not reset a question's time. |
| High | Payment documentation says real-money wallet deposits/withdrawals are disabled and payment gateways are not configured, while the ZIP contains deposit UI and manual/auto-payment record functions. | Reconcile the product policy and code. Do not label a TrxID/RTDB record match as a verified gateway payment. |
| Medium | Admin Android and Admin Web both expose Gemini integration controls, so status and configuration can drift if not using the same server source. | Both panels must call the same Cloud Functions and subscribe/read the same sanitized `integration_status/gemini` record. |
| Medium | Current status data is mostly REST status/latency. | Add independent `restStatus`, `liveTokenStatus`, `liveWebSocketStatus`, last check, latency, error code/category and model fields. Never expose keys or tokens. |
| Medium | Existing generated-question preview displays question/option text in compact rows. | Improve responsive layout and text wrapping without changing global font sizes or existing visual identity. |

---

## 2. Gemini architecture — what should use WebSocket and what should not

The app has two different AI workloads. They must not be confused.

### A. Normal quiz generation, checking and explanations

Use **server-side Gemini `generateContent` (REST/SDK)** through Firebase Cloud Functions.

Use this for:
- Admin creates a quiz from a topic.
- Admin manually enters a question and asks Gemini to solve/check it.
- Gemini drafts MCQs, bilingual options and explanations.
- Gemini verifies answer keys.
- Optional background generation of question-bank batches.

This is request/response work. A persistent WebSocket is not necessary. Keeping this server-side protects the permanent API key and keeps the correct answers on the server.

### B. Gemini Live WebSocket

Use **Gemini Live API** only where true real-time, bidirectional streaming is useful, for example:
- “Ask Gemini about this question” voice/text conversation.
- Live AI tutor that can listen and respond while the user is interacting.
- Real-time spoken explanation or spoken quiz practice.
- A genuine WebSocket connectivity diagnostic.

Do not keep a WebSocket permanently connected in the background for every quiz user. It increases resource use, quota/cost and connection failure complexity without improving normal MCQ delivery.

**Recommended production approach:** Firebase Cloud Function authenticates the user and issues a short-lived Gemini Live ephemeral token. Android uses that temporary token to open the Live WebSocket directly. The permanent `GEMINI_API_KEY` remains in Firebase Secret Manager. The official Gemini documentation recommends ephemeral tokens for production client-to-server Live API use.

### C. Correct connection lifecycle

1. User/Admin signs in with Firebase Auth.
2. Android requests a Live session token from a callable Cloud Function.
3. Cloud Function verifies Firebase ID token, account status, App Check (where enforced), role/feature entitlement and rate limit.
4. Cloud Function reads `GEMINI_API_KEY` from Secret Manager.
5. Cloud Function creates a short-lived Live API ephemeral token with a single-use session constraint and an allowed model/configuration.
6. Cloud Function returns only the ephemeral token, expiry time, allowed model and non-secret session metadata.
7. Android opens the official Live WebSocket using the ephemeral token and the correct Live API endpoint/version.
8. Android sends a `setup` message and waits for `setupComplete`.
9. Only after `setupComplete`, Android enables the text-test/send control.
10. Android sends a small text turn and waits for a response plus `turnComplete`.
11. Android records latency, server errors, close code/reason and timestamps without recording credentials or private user content.
12. On Disconnect, timeout, logout, app background policy or terminal error, close the socket and clear the in-memory token.
13. Reconnect only on user action or a controlled retry policy. Do not loop indefinitely.

### D. Important protocol distinction

- A WebSocket transport Ping/Pong is a keepalive/transport check. It does **not** prove that Gemini has processed a prompt.
- A “Text Test” must send a small real prompt and wait for a valid Gemini response and `turnComplete`.
- Display both metrics separately:
  - **Socket Ping/Pong:** transport RTT, if supported by the chosen client library.
  - **Gemini Text Round-trip:** time from sending test prompt to receiving completed response.
- The current Android OkHttp client has `pingInterval(15 seconds)`. Keep this only as a transport keepalive if appropriate; do not call it a Gemini AI ping.
- Parse server messages including setup completion, text chunks, turn completion, errors, server close, and relevant lifecycle/resumption messages. Unknown messages must not crash the client.

### E. Token and WebSocket requirements

- Use the official current Live API documentation and SDK/protocol examples at implementation time.
- Current official ephemeral-token documentation describes short-lived tokens, a limited window to start a session, and a separate expiration for an active connection. It also documents token constraints and Live API-only compatibility.
- Use the exact API version, endpoint, auth method and model supported by the current official docs. Do not copy an old forum snippet or assume a previous preview model still works.
- If using raw WebSocket rather than the SDK, follow the current documented ephemeral-token authentication format exactly (for example, the documented `access_token` query parameter or `Token` authorization scheme as applicable to the selected API version).
- Do not put the permanent API key in the WebSocket URL, Android resources, BuildConfig, local preferences, Firestore, Realtime Database, logs or crash reports.
- Never write the ephemeral token to persistent storage, analytics, logs or Firestore.
- Do not put a permanent key in an Admin Web browser. The Admin Web key input should send it once over HTTPS to the privileged server callable and clear the input after success.
- If token creation fails, show a useful safe error such as `NOT_CONFIGURED`, `PERMISSION_DENIED`, `QUOTA_EXCEEDED`, `MODEL_UNAVAILABLE`, `NETWORK_ERROR` or `PROVIDER_ERROR`; never return the raw key or full provider request headers.

---

## 3. Firebase Cloud Functions — required backend work

Existing relevant code:
- `functions/src/index.ts`
- `functions/package.json` (`@google/genai` is already a dependency)
- Existing `testGeminiConnection`
- Existing `generateGeminiQuestionDraft`
- Existing `adminGenerateAndSolveQuiz`
- Existing `adminSolveQuestionWithGemini`
- Existing integration secret helpers and `integration_status` record.

### Required functions (reuse naming conventions and region)

1. `issueGeminiLiveToken`
   - Callable, authenticated.
   - Check active account, role/entitlement and App Check policy.
   - Apply per-UID and global rate limits.
   - Read permanent key only from Secret Manager.
   - Create short-lived Live token using current supported SDK/API version.
   - Return `{ token, expiresAt, newSessionExpiresAt, model, sessionId }` only.
   - Do not write token into Firestore or logs.
   - If the token API is unavailable for the selected model/project, return a clear safe error; do not fall back to exposing the permanent key.

2. `testGeminiRestConnection`
   - Admin/super_admin only.
   - Test `generateContent` with a tiny low-cost prompt.
   - Return REST-specific status and latency.

3. `testGeminiLiveProvisioning`
   - Admin/super_admin only.
   - Test whether the server can provision a valid ephemeral Live token.
   - Do not claim the device's WebSocket is connected merely because token creation succeeded.

4. `saveGeminiIntegration`
   - Admin/super_admin only (prefer super_admin for replacing/deleting production secret).
   - Save the key through Firebase Secret Manager or the existing secure secret helper.
   - Validate by performing a small REST test.
   - Never save the raw key in Firestore.
   - Return masked hint only.

5. `getGeminiIntegrationStatus`
   - Return sanitized status only.
   - No secrets, token, key fragments beyond a short masked hint, or provider headers.

6. `removeGeminiIntegration`
   - Super_admin only.
   - Remove/disable the server secret and set status to `not_configured`.
   - Audit-log the operation.

**Do not duplicate** existing functions without checking their current call sites, security rules and deployment names. Migrate old `testGeminiConnection` callers safely or keep a compatibility wrapper that delegates to the new REST test.

### Status document shape

Store only safe fields in `integration_status/gemini`:

```json
{
  "provider": "gemini",
  "restStatus": "connected",
  "liveProvisioningStatus": "connected",
  "liveWebSocketStatus": "not_tested",
  "restModel": "server-configured-model",
  "liveModel": "server-configured-live-model",
  "restLatencyMs": 420,
  "liveProvisioningLatencyMs": 180,
  "lastCheckedAt": "server timestamp",
  "lastErrorCode": null,
  "lastMessage": "REST connected; Live token provisioning ready",
  "maskedKeyHint": "••••1234",
  "updatedAt": "server timestamp"
}
```

The actual Android WebSocket status is device/session-specific. Do not store one user's socket state as if it were a global server status. If admin diagnostics need it, store a short-lived, sanitized diagnostic event keyed by user/session with TTL and strict access rules.

---

## 4. Android Gemini UI and behavior

### Dedicated Admin screen

Add a dedicated destination named **Gemini Live & AI Settings** (or localized equivalent). Do not overload the existing question-generation form. Keep the existing Admin navigation and styling.

Recommended screen hierarchy:

1. **Integration overview card**
   - Gemini REST: Connected / Disconnected / Not Configured / Error.
   - Live token service: Ready / Error.
   - Device WebSocket: Connected / Disconnected / Connecting.
   - Selected model.
   - Last checked timestamp.
   - Latency values with labels.
2. **API Key configuration**
   - Password/secure input.
   - Save & Validate.
   - Masked saved-key hint.
   - Clear key (super_admin only).
   - “Get Gemini API Key” external link.
   - Never display or retrieve the full saved key.
3. **Live WebSocket controls**
   - Connect.
   - Disconnect.
   - Socket Ping/Pong test.
   - Gemini Text Test.
   - Reconnect (only after a failed/closed connection).
4. **Diagnostic panel**
   - Current state, last successful handshake, last text round-trip, close code, safe error category.
   - Copy sanitized diagnostics button.
   - No API key, token or user private quiz answers in diagnostics.
5. **Usage/limits**
   - Server-side quota/usage summary if available.
   - Per-user daily request cap and admin-configurable feature toggle.

### Required states

`NOT_CONFIGURED → IDLE → REQUESTING_TOKEN → CONNECTING → WAITING_SETUP → CONNECTED → TESTING → CONNECTED`

Error/disconnect states:
- `AUTH_REQUIRED`
- `PERMISSION_DENIED`
- `TOKEN_EXPIRED`
- `NETWORK_ERROR`
- `TIMEOUT`
- `MODEL_UNAVAILABLE`
- `QUOTA_EXCEEDED`
- `PROVIDER_ERROR`
- `DISCONNECTED`

Buttons must have real actions:
- Connect requests a fresh token and opens the socket.
- Disconnect closes the socket and cancels pending callbacks/timeouts.
- Ping tests transport RTT only.
- Text Test sends an actual text turn and shows round-trip latency.
- Save & Validate saves on the server and runs REST validation.
- Clear Key removes the server secret after explicit confirmation and role check.

### UI polish constraints

- Follow existing Material 3 theme, colors, shape and typography. Do not introduce a new unrelated visual design.
- Keep all text using existing `MaterialTheme.typography` styles. Do not globally enlarge/reduce font sizes.
- Use `fillMaxWidth`, adaptive FlowRow/Column layouts and scrollable content on small devices.
- Keep buttons at consistent heights and wrap button rows on narrow screens.
- Show progress inside the active button; prevent duplicate taps.
- Use clear status text plus icons; do not rely on color alone.
- Long errors must wrap and remain readable.
- Add accessibility labels/content descriptions and stable test tags.
- Support English and Bangla using the existing localization system; no hard-coded English-only strings in production UI.
- Avoid layout shifts when status text or errors appear.

---

## 5. Admin Question Configuration — dedicated screen

The current Admin Gemini form supports topic, subject, difficulty, language, 3/5/10 question presets, access type, price/reward and publish-now. It does not expose per-question timing or all session rules.

Add a button near the Gemini quiz generator:

**Question Configuration**

It opens a separate Compose destination/activity/screen (use the project's existing navigation architecture; do not create a second Android task unless necessary).

### Configuration fields

**A. Question count**
- Allow 1–10 questions (the requested range).
- Default: 10.
- Validate integer 1–10.
- Disable generation if fewer than the requested number of approved/generated questions are available.

**B. Time per question**
- Enable/disable per-question timer.
- Select seconds: 10, 15, 20, 30, 45, 60, 90, 120.
- Also allow a custom valid value from 5–300 seconds if custom input is supported.
- Show calculated total duration automatically: `questionCount × perQuestionSeconds`.
- Example: 10 questions × 30 seconds = 300 seconds (5 minutes).
- Admin may separately set a total exam deadline. The effective deadline must be the earlier of the total session deadline and per-question deadline.

**C. Timeout behavior**
- Auto-advance to next question: on/off.
- On timeout, mark unanswered question as skipped.
- Do not award marks for unanswered questions.
- Do not allow a late answer after the authoritative deadline.
- Last question timeout submits/finalizes the session.

**D. Navigation and answer policy**
- Allow back navigation: on/off.
- Answer policy: `editable_until_submit` or `lock_on_first_select`.
- Pause timer on network loss: default off for competitive quizzes; if enabled, use server-controlled pause rules, not client-only pause.
- Randomize question order: on/off.
- Randomize option order: on by default (the current engine already shuffles options).

**E. Difficulty and language**
- Difficulty: easy / medium / hard / mixed.
- Language: English / বাংলা / bilingual.
- Keep current existing controls and values compatible.

**F. Result rules**
- Marks per question.
- Negative marks.
- Pass percentage.
- Delayed result release.
- Certificate enabled/disabled.
- Reward/prize fields must obey the app's approved non-wagering/payment policy; never imply a cash prize or betting feature unless legally and operationally approved.

### Data model additions

Persist these settings in `quiz_sheets` and copy a validated immutable snapshot into `quiz_sessions` at session creation:

```json
{
  "questionCount": 10,
  "durationSeconds": 300,
  "perQuestionSeconds": 30,
  "autoAdvanceOnQuestionTimeout": true,
  "allowQuestionBackNav": false,
  "answerPolicy": "lock_on_first_select",
  "randomizeQuestionOrder": true,
  "randomizeOptions": true,
  "generationMode": "common_bank_randomized",
  "difficulty": "mixed",
  "language": "bilingual"
}
```

Use existing field names where they already exist. Do not create duplicate names or break old documents. Add safe defaults when reading old quiz sheets.

### Backend enforcement

- Validate all fields in Cloud Functions; never trust Android-supplied timing or price values.
- Store `startedAt`, `expiresAt` and per-question deadlines using server timestamps/Firestore Timestamp.
- Store current question index and its deadline on the server, or derive it from a server-verified event sequence.
- Every answer submission must be rejected after its server deadline.
- `submitQuiz` and `finalizeExpiredQuiz` must enforce deadlines independently of the client timer.
- Client timer is only a display; server is authoritative.
- Use transactions/idempotency to prevent double submit and duplicate rewards/results.
- Ensure question timeout advances only once, even if the client retries.
- Keep answer keys in `quiz_session_keys`; never expose correct options before submission/result release.

### Fix required in current countdown

`QuizSessionViewModel` currently creates a local deadline from `System.currentTimeMillis()` when the current index changes. This can reset when a user navigates/re-enters and is not authoritative. Replace this with a server-issued deadline for each question. The UI may render a local ticking countdown from that fixed server deadline, but the deadline itself must not be reset locally.

---

## 6. Per-user randomization vs personalized AI generation

The current project already uses `selectQuestionsForSession()` to select random approved questions and `shuffleQuestionOptions()` to shuffle option order. `createQuizSession` stores a per-user session and private answer keys. This is a useful foundation.

However, the existing `generationMode` value is not proof of personalized AI generation. `createQuizSession` reads the field, but the current selection flow selects from the approved bank. The AI admin generation function also writes `aiPersonalized: false`.

Implement two explicit modes:

### Mode 1 — Common Bank, Randomized (recommended default)

- Admin creates/approves a question bank.
- Each user receives a unique random subset/order from the bank.
- Options are independently shuffled per user.
- Use a cryptographically secure random selection.
- Store the selected question IDs and private answer-key mapping per session.
- Do not reuse the same deterministic seed across users.
- Do not expose the whole bank or answer key to the client.
- This is lower-cost, easier to validate and more reliable for high-volume quizzes.

### Mode 2 — Personalized AI Quiz (optional, controlled)

- Server generates a user-specific set using topic, difficulty, language, allowed question count and prior learning level.
- Run generation only after the user starts/requests the quiz, not continuously in the background.
- Apply per-user quotas, rate limits, cost limits and abuse protection.
- Validate every generated question against a strict schema.
- Run a second verification pass or admin review for high-stakes questions.
- Reject duplicate/empty/ambiguous questions and invalid answer keys.
- Store the final approved session snapshot and private keys server-side.
- Do not use a user profile or past answer data beyond the minimum necessary and disclosed personalization settings.
- Provide a fallback to the approved question bank if Gemini is unavailable.
- Never generate a fresh question for every screen refresh or reconnect; use idempotency keys.

**Important:** “Questions keep changing” should mean a new server-created randomized assignment for a new attempt/session, not changing the question while the user is answering it.

---

## 7. Payment system audit and required decision

The ZIP's `API_SETUP.md` says external payment gateways are not yet configured and that paid study packs currently unlock through coupons, approved non-cash Learning Points benefits or admin grants. `SECURITY.md` also says real-money wallet deposits/withdrawals and betting/staking are disabled.

At the same time, the codebase contains wallet/deposit UI and functions such as `addAutoPaymentRecord` and `submitDepositRequest`, including checks against Realtime Database records such as `auto_payments` and `sms_inbox`.

This needs a deliberate reconciliation before release.

### Required safe payment architecture for paid educational packs

1. User selects a fixed-price educational pack.
2. App creates a server-side payment order with a unique order ID, user ID, amount, currency BDT, provider and `pending` state.
3. Server starts the merchant checkout using the official merchant API.
4. User completes checkout with the provider.
5. Provider sends a signed webhook/IPN/callback to the server.
6. Server verifies signature, transaction status, merchant identity, amount, currency, order ID and duplicate transaction state directly with the provider.
7. A Firestore transaction atomically marks the payment verified and creates the user's pack unlock.
8. The user app observes the verified order/unlock status.
9. Duplicate callbacks are idempotent; refunds/reversals revoke or adjust entitlements through audited server operations.
10. Admin sees payment status, provider reference, timestamps and audit trail, but cannot mark a gateway payment verified merely by editing a client document.

### Do not treat these as real gateway verification

- User-entered TrxID alone.
- SMS text parsed on the user's phone.
- An admin-created `auto_payment_records` document.
- A matching RTDB `sms_inbox`/`auto_payments` record without a trusted provider callback/verification.
- A client-side “Payment successful” flag.

If a provider does not offer a supported API or merchant onboarding is incomplete, display **Manual Review / Not Configured**. Never fabricate an automated payment success.

### Provider integration

Implement one provider at a time after merchant credentials and test/live credentials are provided:
- bKash merchant checkout and server-side verification/callback.
- Nagad merchant integration and server-side verification.
- SSLCommerz hosted checkout and IPN/validation.
- Google Play Billing for digital goods where required by Google Play policy.

Keep all merchant secrets in Secret Manager. Add webhook signature validation, replay protection, amount/currency checks, idempotency, audit logs and reconciliation reports. Do not enable real-money wallet cash-out, P2P transfer or quiz wagering as part of this task.

---

## 8. Firestore / RTDB / Security requirements

Review and update, without replacing working rules wholesale:

- `firestore.rules`
- `database.rules.json`
- `storage.rules`
- `firestore.indexes.json`
- `database.schema.json`
- `firebase.json`
- `functions/src/index.ts`

Required invariants:

- Only authenticated users can start their own quiz sessions.
- Users can read only their own session and allowed public question data.
- Students cannot read `questions` answer keys, `quiz_session_keys`, secret integration records or admin audit logs.
- Only privileged server functions write correct answers, grades, payment verification, pack unlocks and admin claims.
- Client cannot update role/status/accountStatus or payment verification fields.
- Gemini key and ephemeral tokens are never stored in public Firestore/RTDB.
- Admin functions verify role server-side on every call; hiding a button is not authorization.
- App Check and Firebase Auth checks are enforced according to the project's production policy.
- Add rate limits to token issuance, AI generation, quiz creation, payment order creation and verification endpoints.
- Validate all strings, numeric ranges, enum values, document ownership and request size.
- Avoid logging email, phone, API key, ephemeral token, payment secrets or full private prompt content.
- Audit admin changes and payment state transitions.
- Add TTL/cleanup for temporary Live diagnostic records and expired sessions where suitable.

---

## 9. UI/UX audit and recommended layout

### Android User App

Keep the current app identity, navigation, home content and existing working screens. Do not redesign the whole app.

Recommended quiz screen order:
1. Quiz title + subject + attempt label.
2. Compact total-time indicator and progress (`Question 3 of 10`).
3. Per-question timer with accessible numeric text.
4. Question text (English/Bangla according to selected mode).
5. Four answer cards with clear selected/locked state.
6. Previous/Next controls only when policy permits.
7. Submit action with confirmation and unanswered count.
8. Result/review only after server-authorized release.

For small screens:
- Long Bangla/English text must wrap naturally.
- Do not force a fixed height on question text or answer cards.
- Keep the main action reachable without overlapping system navigation/keyboard.
- Use scroll for long content; avoid shrinking font to fit.
- Show offline/network state separately from timer state.

### Android Admin App

- Keep existing Admin Panel navigation.
- Add **Question Configuration** as a clear button in the Gemini generation card.
- Add **Gemini Live & AI Settings** as a separate destination.
- Do not put every setting in one long card.
- Use grouped cards: Generation, Timing, Randomization, Access/Price, Publishing.
- Show a concise calculated summary before saving.
- Show a warning when selected question count exceeds available approved questions.
- Preserve all current admin features and role-based access.

### Admin Web

The web Admin already has a Gemini API card with status, latency, model, password input, Save & Test and Disconnect/Clear Key actions. Keep the card's visual language but split its statuses:
- REST API.
- Live token provisioning.
- Live device connection is not globally knowable; show per-device diagnostics only when explicitly submitted.
- Use one backend source of truth for Android and web.
- Keep key input masked, clear it after save and never put it in React state longer than needed.
- Add a dedicated Question Timing & Randomization configuration section alongside quiz/content controls.
- Make tables horizontally scrollable on mobile and avoid hard-coded narrow columns.

### Typography and layout safety

- Do not globally change font scale, `Type.kt`, theme dimensions or every screen's padding to fix one screen.
- Use local modifiers and existing typography tokens.
- Check at 320dp, 360dp, 393dp and tablet widths.
- Check both English and Bangla text.
- Avoid `maxLines`/ellipsis on actual quiz question/answer content unless there is an explicit expand action.
- Preserve dark/light theme behavior if already supported.

---

## 10. Testing and acceptance criteria

### Unit/backend tests

- Token issuance rejects unauthenticated users.
- Token issuance rejects banned/suspended users.
- Non-admin cannot change Gemini key or global settings.
- Rate limit blocks abuse.
- No permanent API key is returned or written to Firestore/RTDB/logs.
- REST status is not confused with Live status.
- Token expiry and invalid model errors map to safe UI states.
- `setupComplete`, text chunks, `turnComplete`, provider error, close, timeout and reconnect are handled.
- Text test only succeeds after a valid completed response.
- Ping/Pong latency is labeled as transport RTT.
- Unknown server messages do not crash the client.
- Disconnect cancels pending work and closes socket.
- Quiz count validates 1–10.
- Per-question seconds validates allowed range.
- Total duration calculation is correct.
- Two users get independently randomized question/option orders where bank capacity permits.
- Correct answer remains private before submission.
- Late answer is rejected by server deadline.
- Repeated submit/timeout callback does not double-grade or double-credit.
- AI-generated output is schema-validated and deduplicated.
- Payment callback verification is idempotent and rejects wrong amount/currency/provider/order.
- Unverified TrxID/SMS data never unlocks a paid pack.

### Android tests/build

Run at minimum:
```bash
./gradlew :app:testDebugUnitTest --no-daemon
./gradlew :app:lintDebug --no-daemon
./gradlew :app:assembleDebug --no-daemon
```

### Cloud Functions/Admin Web

```bash
npm --prefix functions ci
npm --prefix functions run build
npm --prefix functions test

npm --prefix admin-web ci
npm --prefix admin-web run build
```

Run Firebase Emulator tests for Firestore rules, callable functions and payment state transitions. Verify the actual deployed Functions region and Firebase project before deployment.

### Manual device tests

- Fresh install and sign-in.
- Admin vs normal user access.
- Save key → REST test → issue token → connect → setupComplete → text test → disconnect.
- Wrong key, revoked key, no network, airplane mode, expired token, unsupported model and quota exceeded.
- App background/foreground and process death during quiz.
- Timer expiry while online/offline.
- Reopen a quiz session and verify countdown does not reset.
- Multiple users start the same sheet and get independent assignments.
- Payment pending, success callback, duplicate callback, failure, cancel and refund/reversal.
- Verify English/Bangla layout and small-screen overflow.

**Release gate:** Do not report “production ready” until builds, tests, Firebase rules/emulator tests and a real device end-to-end test pass. Do not deploy secrets or production rules automatically without the project owner's explicit approval.

---

## 11. Implementation order

1. **Baseline:** inspect Git status, branch, project configuration and current build. Make a backup branch before editing.
2. **Security first:** remove production direct permanent-key usage from Android; retain server Secret Manager as the only permanent-key source.
3. **Gemini backend:** add ephemeral-token issuance and split REST vs Live status.
4. **Gemini Android:** add a lifecycle-safe WebSocket manager and dedicated status/test UI.
5. **Admin Web:** use the same server integration status and callable functions.
6. **Question Configuration:** add 1–10 question count, per-question timing, total duration, timeout behavior, navigation and randomization.
7. **Quiz Engine:** persist settings, implement independent random assignment and server-authoritative deadlines.
8. **Payment audit:** resolve documentation/code mismatch; implement only genuine server-verified merchant checkout or keep it explicitly disabled/manual review.
9. **UI polish:** fix only demonstrated layout issues; preserve global typography and existing screens.
10. **Tests/build:** run all required checks, fix failures and report evidence.
11. **Deployment handoff:** list exact Firebase secrets, functions, rules, indexes and user actions still required. Do not claim deployed if not deployed.

---

## 12. Files to inspect/edit first

| Area | Existing files |
|---|---|
| Gemini raw WebSocket | `app/src/main/java/com/example/data/remote/DirectApiClients.kt` |
| API key storage | `app/src/main/java/com/example/core/security/SecureApiKeyStore.kt` |
| AI fallback path | `app/src/main/java/com/example/data/remote/FirestoreQuizAndAiFallbackRepository.kt` |
| Callable wrapper | `app/src/main/java/com/example/data/remote/FunctionsRepository.kt` |
| Admin Gemini UI | `app/src/main/java/com/example/feature/admin/AdminGeminiTab.kt` |
| Admin state/actions | `app/src/main/java/com/example/feature/main/AppViewModel.kt` and relevant repositories |
| Quiz session timer | `app/src/main/java/com/example/feature/quiz/QuizSessionViewModel.kt` |
| Quiz session UI | `app/src/main/java/com/example/feature/quiz/QuizSessionScreen.kt` |
| Quiz models | `app/src/main/java/com/example/data/model/QuizModels.kt` |
| Question selection/shuffle | `functions/src/quizEngine.ts` |
| Cloud Functions | `functions/src/index.ts` |
| Admin Web Gemini | `admin-web/src/components/SystemAndIntegrationsSections.tsx` |
| Admin Web quiz controls | `admin-web/src/components/ContentAndQuizSections.tsx` |
| Rules | `firestore.rules`, `database.rules.json`, `storage.rules` |
| Tests | `app/src/test/java/com/example/GeminiWebSocketAndPolishTest.kt`, `functions/test/quizEngine.test.js`, Firestore emulator tests |

---

## 13. External technical references

Use these official/current references during implementation; do not hard-code assumptions from older preview examples:

- Gemini Live API overview: https://ai.google.dev/gemini-api/docs/live
- Gemini Live API ephemeral tokens: https://ai.google.dev/gemini-api/docs/live-api/ephemeral-tokens
- Gemini Live API session management: https://ai.google.dev/gemini-api/docs/live-api/session-management
- Google GenAI TypeScript SDK: https://github.com/googleapis/js-genai
- Official Gemini Live API examples: https://github.com/google-gemini/gemini-live-api-examples
- Firebase Cloud Functions v2: https://firebase.google.com/docs/functions
- Firebase App Check: https://firebase.google.com/docs/app-check

---

# 14. GOOGLE AI STUDIO — MASTER IMPLEMENTATION PROMPT

Copy the entire prompt below into Google AI Studio while the **existing ONLINE QUIZ project/repository** is open and this Markdown specification is available to the agent.

---

## MASTER PROMPT START

You are a senior Android/Kotlin, Jetpack Compose, React/TypeScript, Firebase, Cloud Functions, Gemini Live API, security and QA engineer.

I have provided the existing project source and the document `ONLINE_QUIZ_V2_FULL_AUDIT_GEMINI_LIVE_UPGRADE.md`. Treat the existing repository and that document as the authoritative project context. Your task is to AUDIT, FIX and IMPLEMENT the required changes directly in the existing project.

### NON-NEGOTIABLE PRESERVATION RULES

1. Do not create a new app or replace the existing project.
2. Do not delete, rename or redesign existing working screens/features unless the specification explicitly requires a targeted change.
3. Preserve `applicationId = com.onlinequiz`, namespace `com.example`, Firebase project linkage, package structure, signing configuration, Gradle conventions, existing navigation and all working user/admin features.
4. Preserve Home Screen layout, current brand identity, theme, existing typography scale, English/Bangla localization and responsive behavior.
5. Never globally increase/decrease text size to solve one layout issue. Fix local constraints, wrapping, scrolling and component sizing.
6. Do not remove existing Firebase Auth, Firestore, RTDB, Storage, Cloud Functions, App Check, notifications, wallet/pack access, quiz, profile, admin, support, reporting or other existing features.
7. Do not use fake API responses, fake connected states, demo payment success, mock users or simulated production devices.
8. Do not expose permanent Gemini API keys or payment merchant secrets in Android APK, Admin Web bundle, Firestore, RTDB, logs or analytics.
9. Do not report a task as complete unless code was changed, relevant tests/builds were run and actual results are summarized.
10. Before editing, inspect the whole repository, current Git status and existing implementations. Create a safe implementation plan and preserve unrelated user changes.

### PHASE 1 — FULL BASELINE AUDIT

- Inspect the complete Android app, Admin Web, Firebase configuration, Cloud Functions, rules, indexes, tests and current documentation.
- Map existing Gemini call paths and all callers of `GeminiDirectClient`, `SecureApiKeyStore`, `testGeminiConnection`, `generateGeminiQuestionDraft`, `adminGenerateAndSolveQuiz` and `adminSolveQuestionWithGemini`.
- Map current question-sheet creation, question-bank selection, per-user quiz session, answer saving, grading, timeout and result publishing.
- Map all wallet/deposit/payment UI and server functions. Identify contradictions between docs and implementation.
- Record existing working behavior and do not break it.
- Do not assume that old model IDs, preview APIs or current status fields are valid. Verify the current official Gemini Live API docs and SDK.

### PHASE 2 — SECURE GEMINI INTEGRATION

Implement the architecture in the Markdown specification.

**Permanent API key**
- Permanent `GEMINI_API_KEY` must exist only in Firebase Secret Manager/server-side secret storage.
- Remove Android production paths that use `SecureApiKeyStore` to save/read a permanent Gemini key.
- Remove the Android direct WebSocket URL construction using the permanent API key.
- Remove direct-key fallback behavior in `FunctionsRepository` and `FirestoreQuizAndAiFallbackRepository` for production.
- Keep compatibility wrappers only if needed to avoid breaking callers, but make them call the secure backend.
- Do not return the permanent key from any callable function.

**REST generation**
- Keep ordinary quiz generation, question solving, explanations and verification on server-side `generateContent` via Firebase Cloud Functions.
- These are request/response tasks and must not require a permanently open WebSocket.
- Preserve the existing server-side Gemini generation and schema validation logic; improve it safely.

**Live WebSocket**
- Add authenticated Cloud Function `issueGeminiLiveToken` using the current official Gemini SDK/API to issue a short-lived ephemeral token.
- Validate Firebase Auth, user status, roles/entitlements, App Check policy and rate limits.
- Use a single-use/short-expiry token and allowed model/configuration constraints supported by current official docs.
- Return only the ephemeral token and safe metadata; never store/log it.
- Android opens the Gemini Live WebSocket with the ephemeral token using the correct current official endpoint, API version and authentication method.
- Do not use a retired preview model as a silent fallback. Model ID must be configurable server-side and verified against current supported models.
- Implement lifecycle-safe connect, setup, text turn, message parsing, timeout, disconnect and bounded reconnect.
- Wait for `setupComplete` before sending text.
- Handle text chunks and `turnComplete`; treat provider error, socket close, timeout and unknown frames safely.
- Clear in-memory ephemeral token on disconnect/logout/session end.
- Do not keep every quiz user's socket open in the background.

**Independent health checks**
- `testGeminiRestConnection`: REST health only.
- `testGeminiLiveProvisioning`: token provisioning only.
- Device WebSocket status is local to the device/session and must not be falsely represented by server REST success.
- A transport Ping/Pong is not a Gemini text response. Label transport RTT and Gemini Text Round-trip separately.
- Text Test must send a real short prompt and wait for a completed Gemini response.
- Save key must save server-side and run a small REST validation. Clear the field after save.
- Remove key must be super_admin protected and audit logged.
- Both Android Admin and Admin Web must use the same backend status source.

### PHASE 3 — GEMINI ADMIN UI

- Add a dedicated `Gemini Live & AI Settings` screen/destination using the existing Compose navigation and Material 3 theme.
- Show REST status, Live token provisioning status, device WebSocket state, model, last check, latency and safe error category.
- Provide masked API key entry, Save & Validate, Connect, Disconnect, Socket Ping/Pong, Gemini Text Test, Clear Key and sanitized diagnostics.
- Buttons must perform real operations and show loading/disabled states correctly.
- Use existing English/Bangla localization.
- Do not hard-code visible English labels where localization strings are expected.
- Do not change global typography or unrelated screen layouts.
- In Admin Web, extend the existing Gemini integration card instead of building a disconnected second integration system.
- Do not display a global “Live connected” status based on one device or a REST test.

### PHASE 4 — QUESTION CONFIGURATION SCREEN

In the existing Admin Gemini quiz-generation area add a clearly visible `Question Configuration` button. It must open a dedicated configuration screen, not expand the existing screen into an unmanageable long form.

Support:
- Question count: 1–10.
- Per-question timer: enable/disable.
- Preset seconds: 10, 15, 20, 30, 45, 60, 90, 120; optional validated custom 5–300 seconds.
- Automatically calculate total time.
- Separate total quiz deadline if enabled.
- Auto-advance on timeout.
- Mark unanswered timed-out questions as skipped.
- Allow/disallow back navigation.
- Answer policy: editable until submit / lock on first select.
- Random question order.
- Random option order.
- Difficulty: easy/medium/hard/mixed.
- Language: English/Bangla/bilingual.
- Marks, negative marks, pass percentage, delayed results and certificate options consistent with existing models.

Persist settings in `quiz_sheets`, then copy a validated immutable snapshot into `quiz_sessions`. Maintain backward compatibility with old documents using safe defaults.

The backend must validate all fields. Do not trust client-supplied duration, reward, price or question count.

### PHASE 5 — RANDOMIZED/PERSONALIZED QUIZ ENGINE

Implement two explicit modes:

1. `common_bank_randomized` (default): select a cryptographically random question subset for each new user session, independently shuffle question order and option order, store private answer keys server-side.
2. `personalized_bank` (optional): generate user-specific questions server-side with quotas, cost limits, idempotency, schema validation, duplicate detection and safe fallback.

Do not claim the existing random bank selection is per-user AI generation. Do not generate a new set on every screen refresh or reconnect. New questions are generated/assigned once per new attempt/session.

Fix the existing local countdown behavior. The current per-question countdown is based on a new local deadline when the question index changes. Use a server-authoritative deadline for every question. Local UI countdown is display-only. Reopening the app or changing device clock must not reset time.

Enforce deadlines in server answer-save, timeout/advance and submit/finalize functions. Ensure idempotency and prevent duplicate grading/reward.

Never expose correct answer keys before allowed result release.

### PHASE 6 — PAYMENT SAFETY AND CONSISTENCY

Audit all payment UI, `addAutoPaymentRecord`, `submitDepositRequest`, wallet functions, RTDB auto-payment/SMS nodes, `API_SETUP.md` and `SECURITY.md`.

Resolve the mismatch between the current documentation (real-money wallet actions/gateway integrations disabled) and payment/deposit code.

For paid educational packs, only unlock access after server-side merchant verification:
- Create unique server payment order.
- Start official merchant checkout.
- Verify signed callback/IPN with provider API.
- Validate order ID, amount, currency, provider, transaction status and signature.
- Use Firestore transaction and idempotency.
- Record audit logs.
- Handle duplicate callbacks, cancellation, refund/reversal and reconciliation.
- Never treat user-entered TrxID, client SMS parsing, admin-seeded RTDB data or an unverified `auto_payment_records` match as a verified gateway payment.
- If merchant onboarding/API credentials are unavailable, keep the feature clearly `Not Configured` or `Manual Review`; do not fake success.
- Do not introduce wagering, betting, cash-out or P2P transfer.

Keep merchant secrets in Secret Manager only.

### PHASE 7 — SECURITY/RULES

Review and minimally update Firestore rules, RTDB rules, Storage rules, indexes and functions.

Ensure:
- Students cannot read `quiz_session_keys`, secret integrations, private answer keys or admin audit logs.
- Users can only access their own sessions/results/payment orders.
- Client cannot set admin role, account status, payment verified state or pack unlock.
- Every admin callable verifies role server-side.
- App Check and rate limits are enforced as configured.
- All numeric/string/enumeration inputs are validated.
- No permanent API key, ephemeral token or payment credential is logged or stored in public data.
- Add TTL/cleanup for short-lived diagnostic/session data where appropriate.
- Keep existing bootstrap admin/claims logic intact unless a verified security defect requires a carefully tested fix.

### PHASE 8 — DESIGN POLISH

Review Android User, Android Admin and Admin Web screens at 320dp, 360dp, 393dp and tablet widths. Test both Bangla and English.

Fix only demonstrated issues:
- overflow, clipped question/answer text, broken rows, tiny tap targets, inconsistent spacing, confusing status states, keyboard overlap, loading states and empty/error states.
- Long question text must wrap and scroll; never shrink all text to fit.
- Keep current theme, colors, component style and typography scale.
- Use adaptive layouts and existing theme typography tokens.
- Add accessibility labels and test tags.
- Do not change unrelated screens or remove existing features.

### PHASE 9 — TESTS AND BUILD

Add/update tests for:
- Auth/role/rate limit and token expiry.
- REST vs Live status separation.
- Live WebSocket setup, text chunks, turnComplete, errors, close, timeout, disconnect and reconnect.
- No permanent key in Android or client bundle.
- Question count 1–10 and timing validation.
- Server-authoritative per-question deadlines.
- Random independent assignments for different users.
- Answer key isolation.
- Idempotent submission and timeout.
- Payment callback signature/amount/currency/idempotency.
- English/Bangla UI and small-screen layout.

Run:
```bash
./gradlew :app:testDebugUnitTest --no-daemon
./gradlew :app:lintDebug --no-daemon
./gradlew :app:assembleDebug --no-daemon

npm --prefix functions ci
npm --prefix functions run build
npm --prefix functions test

npm --prefix admin-web ci
npm --prefix admin-web run build
```

Also run Firebase Emulator security/function tests if configured. Fix failures caused by your changes. If a pre-existing failure is unrelated, document it with exact output; do not hide it.

### PHASE 10 — FINAL REPORT

At completion provide:
1. Files changed and why.
2. Existing features preserved.
3. Gemini architecture and exact connection flow.
4. How to configure the permanent API key securely.
5. How Connect, Disconnect, Ping/Pong and Text Test work.
6. Question Configuration fields and how they are enforced server-side.
7. How per-user randomization works and whether personalized AI mode is actually implemented.
8. Payment system status: genuinely verified gateway vs disabled/manual review.
9. Exact test/build commands and pass/fail output.
10. Firebase secrets, functions, rules, indexes and manual console actions still required.
11. Any blockers or unsupported model/API features.

Never say “complete”, “production-ready” or “deployed” if the corresponding build, test, device verification or deployment did not actually happen.

**Start by auditing the repository and current call paths. Then implement in small, safe phases. Preserve existing functionality at every step.**

## MASTER PROMPT END

---

## 15. Final audit verdict

The project already has a useful foundation for Gemini-powered quizzes and randomized sessions. The most important correction is to stop using a permanent Gemini API key from Android and separate REST generation health from Live WebSocket health.

For normal MCQ generation, keep Gemini REST on Firebase Cloud Functions. Add Live WebSocket as a controlled, short-lived feature for genuine real-time tutor/text/voice interactions and diagnostics. Add the missing Question Configuration screen and server-authoritative per-question timing. Reconcile payment code with the documented non-wagering, non-verified-gateway policy before enabling real payments.

**Do not ask an AI coding agent to “rewrite the whole app.” Give it this specification and require an audit-first, incremental implementation with tests.**
