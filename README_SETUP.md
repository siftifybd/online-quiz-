# ONLINE QUIZ — Setup, Build & Deployment Guide

- **Android Application ID (`package_name`):** `com.onlinequiz`
- **Android Namespace:** `com.example` (kept intact for resource & generated `R` stability)
- **Firebase Project ID:** `golden-ripsaw-449503-c9`
- **Project Number:** `732970624069`
- **Named Firestore Database ID:** `ai-studio-android-onlinequ-eef2f770-c77b-4b4f-a3ca-2813879b3374`
- **Realtime Database URL:** `https://golden-ripsaw-449503-c9-default-rtdb.firebaseio.com`
- **Cloud Functions Region:** `asia-southeast1`

---

## 1. Required Firebase Setup Checklist

1. **Create / Open Firebase Project:** Ensure `golden-ripsaw-449503-c9` is active in the Firebase Console.
2. **Register Android App:** Package name `com.onlinequiz` is already registered in `app/google-services.json`.
3. **Add `google-services.json`:** Located at `app/google-services.json` (do not commit private service account keys).
4. **Add Debug & Release SHA-1 / SHA-256 Fingerprints:**
   - Debug SHA-1 (`6f1be4b45051e581c0f322a9051be7c8221cca48`) is registered in `app/google-services.json`.
   - For release APKs/AABs, run `keytool -list -v -keystore my-upload-key.jks -alias upload` and add both SHA-1 and SHA-256 to **Firebase Console → Project Settings → Your apps → com.onlinequiz**.
5. **Enable Email/Password Authentication:**
   - Go to **Firebase Console → Authentication → Sign-in method → Email/Password** and enable **Email/Password**.
   - Optionally customize the **Email verification** and **Password reset** templates under **Authentication → Templates**.
6. **Enable Google Sign-In:**
   - Go to **Firebase Console → Authentication → Sign-in method → Google**, enable it, and verify the Web Client ID (`732970624069-puje8fjavbhcmnvilcqmjimevsoed186.apps.googleusercontent.com`) matches `default_web_client_id` generated from `app/google-services.json`.
7. **Configure Facebook Developer App & Enable Facebook Sign-In:**
   - Create an app at [Meta for Developers](https://developers.facebook.com/) and add the **Facebook Login** product.
   - Add your Android package (`com.onlinequiz`), main class (`com.example.MainActivity`), and key hashes (`keytool -exportcert -alias androiddebugkey -keystore debug.keystore | openssl sha1 -binary | openssl base64`).
   - Copy your **App ID**, **App Secret**, and **Client Token**.
   - In **Firebase Console → Authentication → Sign-in method → Facebook**, enable Facebook and paste your **App ID** and **App Secret**, then add the Firebase OAuth redirect URI into Meta Developer **Valid OAuth Redirect URIs**.
   - Replace the placeholders in `app/src/main/res/values/strings.xml`:
     - `facebook_app_id` → your numeric Meta App ID
     - `fb_login_protocol_scheme` → `fb<YOUR_META_APP_ID>`
     - `facebook_client_token` → your Meta Client Token
8. **Enable Cloud Firestore & Deploy Security Rules:**
   - Ensure the named Firestore database `ai-studio-android-onlinequ-eef2f770-c77b-4b4f-a3ca-2813879b3374` is provisioned.
   - Deploy rules & indexes:
     ```bash
     firebase deploy --only firestore:rules,firestore:indexes --project golden-ripsaw-449503-c9
     ```
   - Verify rules locally with the emulator:
     ```bash
     npx firebase-tools emulators:exec --only firestore --project demo-no-project "FIRESTORE_EMULATOR_HOST=127.0.0.1:8085 node --test firestore.test.js"
     ```
9. **Configure Authorized Domains:**
   - Under **Firebase Console → Authentication → Settings → Authorized domains**, ensure `golden-ripsaw-449503-c9.firebaseapp.com` and your admin hosting domain are listed.
10. **Verify User Document Schema (`users/{uid}`):**
    - `uid` / `userId`, `fullName` / `displayName`, `email`, `phoneNumber` / `phone`, `photoURL` / `photoUrl`, `authProvider` (`email` | `google` | `facebook`), `role` (default `"user"`, client-immutable), `emailVerified`, `accountStatus` / `status` (`"active"`), `preferredLanguage` (`"en"` | `"bn"`), `createdAt`, `updatedAt`.
11. **App Check & Verification:**
    - Debug provider is active in debug builds (`BuildConfig.DEBUG`); Play Integrity is active in release builds (`AppCheckConfig.kt`). Register your release SHA-256 in **Firebase Console → App Check**.

---

## 2. Local & CI Android Build Commands

```bash
# Run unit & Robolectric tests
gradle :app:testDebugUnitTest

# Run Android lint
gradle :app:lintDebug

# Build debug APK
gradle :app:assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk
```

### Signed Release AAB (CI or Local)
Provide environment variables without committing keystores:
```bash
export KEYSTORE_PATH=/path/to/my-upload-key.jks
export STORE_PASSWORD=...
export KEY_PASSWORD=...
gradle :app:bundleRelease
```

---

## 3. Cloud Functions & Web Admin Console (`functions/`, `admin-web/`)

```bash
# Cloud Functions (Blaze plan; server-side secrets only)
firebase functions:secrets:set GEMINI_API_KEY --project golden-ripsaw-449503-c9
firebase functions:secrets:set IMAGEBB_API_KEY --project golden-ripsaw-449503-c9
npm --prefix functions install && npm --prefix functions run build && npm --prefix functions test
firebase deploy --only functions --project golden-ripsaw-449503-c9

# Web Admin Console
npm --prefix admin-web install && npm --prefix admin-web run build
firebase deploy --only hosting --project golden-ripsaw-449503-c9
```

Bootstrap Super Admin email: `mdaponww2025@gmail.com` (requires verified Google Sign-In). Additional staff roles can be assigned via **Roles & Admin Management** (`setAdminRole`).
