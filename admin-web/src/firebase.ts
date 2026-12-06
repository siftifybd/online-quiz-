import { initializeApp } from "firebase/app";
import { getAuth, GoogleAuthProvider } from "firebase/auth";
import { doc, getFirestore, serverTimestamp, setDoc } from "firebase/firestore";
import { getFunctions, httpsCallable } from "firebase/functions";
import { getMessaging, getToken, isSupported, onMessage } from "firebase/messaging";

export const FIRESTORE_DATABASE_ID =
  "ai-studio-android-onlinequ-eef2f770-c77b-4b4f-a3ca-2813879b3374";

export const BOOTSTRAP_SUPER_ADMIN_EMAIL = "mdaponww2025@gmail.com";

export const WEB_PUSH_VAPID_KEY =
  "BCX3txyGs6unrrcvgk0est6SN7C80YlXBARWgrATafgPz7LUV0H2Pi4SM-rWiipjcQWdV7iiJX9btBAgwV7ptgo";

const firebaseConfig = {
  apiKey: "AIzaSyB-BPHB1yBkqW-Pzrjk-BrJx-Tao2iKkyg",
  authDomain: "golden-ripsaw-449503-c9.firebaseapp.com",
  databaseURL: "https://golden-ripsaw-449503-c9-default-rtdb.firebaseio.com",
  projectId: "golden-ripsaw-449503-c9",
  storageBucket: "golden-ripsaw-449503-c9.firebasestorage.app",
  messagingSenderId: "732970624069",
  appId: "1:732970624069:web:8f0fd18ee657d708582f2c",
  measurementId: "G-S67LZNNNEM",
};

export const firebaseApp = initializeApp(firebaseConfig);
export const auth = getAuth(firebaseApp);
export const googleProvider = new GoogleAuthProvider();
export const db = getFirestore(firebaseApp, FIRESTORE_DATABASE_ID);
export const functions = getFunctions(firebaseApp, "asia-southeast1");

export async function registerWebPushToken(
  userId: string,
  vapidKey: string = WEB_PUSH_VAPID_KEY,
  language: string = "en"
): Promise<{ token: string; docId: string }> {
  const supported = await isSupported().catch(() => false);
  if (!supported || typeof window === "undefined" || !("Notification" in window)) {
    throw new Error("Web Push / Messaging is not supported in this browser.");
  }
  const permission =
    Notification.permission === "granted"
      ? "granted"
      : await Notification.requestPermission();
  if (permission !== "granted") {
    throw new Error("Browser notification permission was denied.");
  }

  let swRegistration: ServiceWorkerRegistration | undefined;
  if ("serviceWorker" in navigator) {
    swRegistration = await navigator.serviceWorker.register("/firebase-messaging-sw.js");
  }
  const messaging = getMessaging(firebaseApp);
  const token = await getToken(messaging, {
    vapidKey: vapidKey.trim() || WEB_PUSH_VAPID_KEY,
    serviceWorkerRegistration: swRegistration,
  });
  if (!token) {
    throw new Error("FCM did not return a Web Push registration token.");
  }

  const deviceId =
    localStorage.getItem("oq_web_device_id") ||
    (() => {
      const id = `web_${Math.random().toString(36).slice(2, 10)}`;
      localStorage.setItem("oq_web_device_id", id);
      return id;
    })();

  const installationId = `${userId}_${deviceId}`;

  try {
    const fn = httpsCallable(functions, "registerInstallation");
    const res: any = await fn({
      installationId,
      token,
      platform: "web",
      language,
      webPushVapidKey: vapidKey.trim() || WEB_PUSH_VAPID_KEY,
    });
    return { token, docId: res?.data?.installationId || installationId };
  } catch {
    await setDoc(
      doc(db, "fcm_installations", installationId),
      {
        userId,
        token,
        platform: "web",
        deviceId,
        language,
        webPushVapidKey: vapidKey.trim() || WEB_PUSH_VAPID_KEY,
        updatedAt: serverTimestamp(),
      },
      { merge: true }
    );
    return { token, docId: installationId };
  }
}

export async function listenForegroundWebPush(
  onPayload: (title: string, body: string) => void
): Promise<() => void> {
  const supported = await isSupported().catch(() => false);
  if (!supported) return () => {};
  const messaging = getMessaging(firebaseApp);
  return onMessage(messaging, (payload) => {
    const data = payload?.data || {};
    const title = payload?.notification?.title || data.titleEn || data.titleBn || "ONLINE QUIZ";
    const body = payload?.notification?.body || data.bodyEn || data.bodyBn || "";
    onPayload(title, body);
  });
}
