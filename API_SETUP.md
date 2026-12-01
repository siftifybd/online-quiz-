# EXTERNAL API, PAYMENT GATEWAY & BUILD SETUP — ONLINE QUIZ

## 1. Server-Side API Secrets (Firebase Secret Manager)

Set secrets on Firebase rather than placing keys in Android source files or `.env`:
```bash
firebase functions:secrets:set GEMINI_API_KEY --project golden-ripsaw-449503-c9
firebase functions:secrets:set IMAGEBB_API_KEY --project golden-ripsaw-449503-c9
```
Verify connectivity from **Admin Console → API & Integrations** (`testGeminiConnection`, `testImageBBConnection`).

## 2. Meta / Facebook Login Setup

1. Create an app on [Meta for Developers](https://developers.facebook.com/) and add **Facebook Login**.
2. Register package `com.onlinequiz`, main activity `com.example.MainActivity`, and both Debug & Release Android key hashes.
3. Replace the placeholder values in `app/src/main/res/values/strings.xml`:
   - `facebook_app_id`
   - `fb_login_protocol_scheme` (`fb<YOUR_APP_ID>`)
   - `facebook_client_token`
4. Enable Facebook in **Firebase Console → Authentication → Sign-in method**.

## 3. Payment Gateways for Paid Educational Packs (`৳` BDT)

Paid Educational Packs (`accessType = "paid_pack"`, priced in `৳`) currently unlock via:
- Admin-issued Study Pack Coupons (`redeemCoupon`)
- Approved non-cash Learning Points benefit redemptions (`redeemLearningBenefit`)
- Admin-granted unlocks (`grantPackAccess`)

To enable automated online payments later, complete merchant onboarding and add server-side verification Cloud Functions for one or more of:
- **bKash Tokenized Checkout:** Merchant `app_key`, `app_secret`, username/password, and callback verification.
- **Nagad Merchant API:** Merchant ID and RSA key pair signing.
- **SSLCommerz:** Store ID, Store Password, and IPN/validator API integration.
- **Google Play Billing:** Google Play Console merchant account + RTDN / Play Developer API server purchase acknowledgment.

## 4. Automated GitHub Actions & Local / Termux Android Build

- **GitHub Actions CI (`.github/workflows/android-build.yml`):**
  - Runs Android unit/Robolectric tests, `lintDebug`, `assembleDebug`, and Cloud Functions + Admin Console builds automatically on push/PR.
  - To enable signed Release AAB builds, add repository secrets: `UPLOAD_KEYSTORE_BASE64`, `UPLOAD_STORE_PASSWORD`, and `UPLOAD_KEY_PASSWORD`.
- **Local / Linux / Termux Build Notes:**
  - Android builds require **JDK 17** and **Android SDK Platform 36 / Build-Tools** (`ANDROID_SDK_ROOT` set).
  - Run `gradle :app:assembleDebug --no-daemon` (avoid creating `local.properties` in shared environments).
  - On ARM64 Termux, native x86_64 `aapt2` binaries require using `android.aapt2FromMavenOverride` pointing to an ARM64 `aapt2` binary and sufficient swap/heap (`-Xmx2048m`).
