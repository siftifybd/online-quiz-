# FIREBASE SETUP GUIDE — ONLINE QUIZ

- **Firebase Project ID:** `golden-ripsaw-449503-c9`
- **Project Number:** `732970624069`
- **Named Firestore Database ID:** `ai-studio-android-onlinequ-eef2f770-c77b-4b4f-a3ca-2813879b3374`
- **Realtime Database URL:** `https://golden-ripsaw-449503-c9-default-rtdb.firebaseio.com`
- **Cloud Functions Region:** `asia-southeast1`
- **Android Application ID:** `com.onlinequiz`

## Required External Firebase Console Steps (User Action Needed)

1. **Billing Plan (Blaze):**
   - Enable the Blaze (pay-as-you-go) plan on `golden-ripsaw-449503-c9` to deploy Cloud Functions (`functions/`) and Secret Manager secrets.
2. **Authentication Providers (`Firebase Console → Authentication → Sign-in method`):**
   - **Email/Password:** Enable Email/Password authentication and verify Email Verification + Password Reset templates.
   - **Google:** Enable Google Sign-In; verify Web Client ID `732970624069-puje8fjavbhcmnvilcqmjimevsoed186.apps.googleusercontent.com` matches `app/google-services.json`. Add your release SHA-1 and SHA-256 fingerprints in Project Settings → Android App (`com.onlinequiz`).
   - **Facebook:** After creating your Meta App (see `API_SETUP.md`), enable Facebook provider in Firebase Authentication with your Meta App ID & App Secret and copy the Firebase OAuth redirect URI back into Meta Console.
   - **Authorized Domains:** Add your Admin Hosting domain (`golden-ripsaw-449503-c9.web.app` / `.firebaseapp.com` or custom domain).
3. **Named Firestore Database & Rules:**
   - Security rules (`firestore.rules`) and indexes (`firestore.indexes.json`) target the named database. Deploy updates with:
     ```bash
     firebase deploy --only firestore:rules,firestore:indexes --project golden-ripsaw-449503-c9
     ```
4. **Public App Config Document (`app_config/public_settings`):**
   - Controlled safely via Admin Console (**App Config**, **Theme Manager**, **Navigation Builder**, **Home Layout Builder**, **Maintenance Mode**, and **Learning Points & Packs**).
5. **Firebase App Check:**
   - Register your release SHA-256 certificate under **Firebase Console → App Check → Android (`com.onlinequiz`) → Play Integrity**.
6. **Deploy Cloud Functions & Admin Hosting:**
   ```bash
   npm --prefix functions install && npm --prefix functions run build && npm --prefix functions test
   firebase deploy --only functions --project golden-ripsaw-449503-c9

   npm --prefix admin-web install && npm --prefix admin-web run build
   firebase deploy --only hosting --project golden-ripsaw-449503-c9
   ```
7. **Super Admin Login:**
   - Open the deployed Web Admin Console and sign in with Google using `mdaponww2025@gmail.com`. Assign additional staff roles under **Admin & Roles** (`setAdminRole`).
