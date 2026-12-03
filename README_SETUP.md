# ONLINE QUIZ — Setup, Build & Deployment Guide

- **Android Application ID (`package_name`):** `com.onlinequiz`
- **Android Namespace:** `com.example` (kept intact for resource & generated `R` stability)
- **Firebase Project ID:** `golden-ripsaw-449503-c9`
- **Project Number:** `732970624069`
- **Named Firestore Database ID:** `ai-studio-android-onlinequ-eef2f770-c77b-4b4f-a3ca-2813879b3374`
- **Realtime Database URL:** `https://golden-ripsaw-449503-c9-default-rtdb.firebaseio.com`
- **Cloud Functions Region:** `asia-southeast1`

---

## 1. Required Firebase & OAuth Setup Checklist

1. **Firebase Project & Android App:** Ensure `golden-ripsaw-449503-c9` is active; `com.onlinequiz` is configured in `app/google-services.json`. Add release SHA-1 and SHA-256 fingerprints in **Firebase Console → Project Settings → Your apps** before shipping release builds.
2. **Enable Email/Password & Google Sign-In:**
   - **Authentication → Sign-in method**: enable **Email/Password** and **Google** (verify Web Client ID matches `app/google-services.json`).
3. **Enable GitHub OAuth Sign-In:**
   - Go to **GitHub → Settings → Developer settings → OAuth Apps → New OAuth App**.
   - Set **Authorization callback URL** to `https://golden-ripsaw-449503-c9.firebaseapp.com/__/auth/handler`.
   - Go to **Firebase Console → Authentication → Sign-in method → GitHub**, enable it, and paste your **Client ID** and **Client Secret**.
4. **Configure Facebook Login (Optional / Production):**
   - Create an app on Meta for Developers (`com.onlinequiz` / `com.example.MainActivity`), enable Facebook in Firebase Console, and update `facebook_app_id`, `fb_login_protocol_scheme`, and `facebook_client_token` in `app/src/main/res/values/strings.xml`.
5. **Deploy Firestore, RTDB Rules, Indexes, Functions & Web Admin Console:**
   - Updated `firestore.rules` is deployed. Deploy the remaining Firebase services:
     ```bash
     firebase deploy --only firestore:indexes,database,functions,hosting --project golden-ripsaw-449503-c9
     ```
6. **App Check:**
   - Register your release SHA-256 in **Firebase Console → App Check (Play Integrity)**.

---

## 2. Server Secrets & API Keys (`GEMINI_API_KEY`, `IMAGEBB_API_KEY`)

Never commit raw keys or place them in Android resources. Configure them either inside the Admin Portal (**Backup & Keys** / Web Admin **Integrations**, stored encrypted/server-side in `integration_secrets`) or via Firebase Secret Manager:

```bash
firebase functions:secrets:set GEMINI_API_KEY --project golden-ripsaw-449503-c9
firebase functions:secrets:set IMAGEBB_API_KEY --project golden-ripsaw-449503-c9
```

---

## 3. Local Build & Test Commands

```bash
# Cloud Functions build + unit tests
npm --prefix functions ci && npm --prefix functions run build && npm --prefix functions test

# Firestore Security Rules emulator tests
firebase emulators:exec --only firestore "node --test firestore.test.js"

# Web Admin Console production build
npm --prefix admin-web ci && npm --prefix admin-web run build

# Android Robolectric unit tests
gradle :app:testDebugUnitTest --no-daemon

# Android Debug APK
gradle :app:assembleDebug
```

Bootstrap Super Admin email: `mdaponww2025@gmail.com` (also syncs automatically to RTDB `/admins/{uid}`; additional admins can be added by email via Admin Portal → **Admins** tab or Web Admin Console → **Roles & Admin Management**).
