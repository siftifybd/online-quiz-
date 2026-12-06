/* Firebase Cloud Messaging Service Worker for Online Quiz Admin Console */
importScripts("https://www.gstatic.com/firebasejs/11.4.0/firebase-app-compat.js");
importScripts("https://www.gstatic.com/firebasejs/11.4.0/firebase-messaging-compat.js");

firebase.initializeApp({
  apiKey: "AIzaSyB-BPHB1yBkqW-Pzrjk-BrJx-Tao2iKkyg",
  authDomain: "golden-ripsaw-449503-c9.firebaseapp.com",
  databaseURL: "https://golden-ripsaw-449503-c9-default-rtdb.firebaseio.com",
  projectId: "golden-ripsaw-449503-c9",
  storageBucket: "golden-ripsaw-449503-c9.firebasestorage.app",
  messagingSenderId: "732970624069",
  appId: "1:732970624069:web:8f0fd18ee657d708582f2c",
  measurementId: "G-S67LZNNNEM",
});

const messaging = firebase.messaging();

messaging.onBackgroundMessage((payload) => {
  const data = payload?.data || {};
  const title =
    payload?.notification?.title ||
    data.titleEn ||
    data.titleBn ||
    "ONLINE QUIZ";
  const body =
    payload?.notification?.body ||
    data.bodyEn ||
    data.bodyBn ||
    "You have a new quiz alert.";

  self.registration.showNotification(title, {
    body,
    data: {
      deepLink: data.deepLink || "/",
      notificationId: data.notificationId || "",
      category: data.category || "announcements",
    },
  });
});

self.addEventListener("notificationclick", (event) => {
  event.notification.close();
  event.waitUntil(
    self.clients.matchAll({ type: "window", includeUncontrolled: true }).then((clientsArr) => {
      if (clientsArr.length > 0) {
        return clientsArr[0].focus();
      }
      return self.clients.openWindow("/");
    })
  );
});
