import { initializeApp } from "firebase/app";
import { getAuth, GoogleAuthProvider } from "firebase/auth";
import { getFirestore } from "firebase/firestore";
import { getFunctions } from "firebase/functions";

export const FIRESTORE_DATABASE_ID =
  "ai-studio-android-onlinequ-eef2f770-c77b-4b4f-a3ca-2813879b3374";

export const BOOTSTRAP_SUPER_ADMIN_EMAIL = "mdaponww2025@gmail.com";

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
