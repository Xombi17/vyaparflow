"use client";

import { getApp, getApps, initializeApp, type FirebaseApp } from "firebase/app";
import { getAuth, type Auth } from "firebase/auth";
import { initializeAppCheck, ReCaptchaEnterpriseProvider } from "firebase/app-check";
import { getFirestore, type Firestore } from "firebase/firestore";

// NEXT_PUBLIC_* must be referenced literally so Next can inline them. Client Firebase identifiers are public by design.
const cfg = {
  apiKey: process.env.NEXT_PUBLIC_FIREBASE_API_KEY,
  authDomain: process.env.NEXT_PUBLIC_FIREBASE_AUTH_DOMAIN,
  projectId: process.env.NEXT_PUBLIC_FIREBASE_PROJECT_ID,
  appId: process.env.NEXT_PUBLIC_FIREBASE_APP_ID,
};

/** Named Firestore database; must match Android's firestore_database_id and the API's FIRESTORE_DATABASE_ID. */
export const FIRESTORE_DATABASE_ID =
  process.env.NEXT_PUBLIC_FIRESTORE_DATABASE_ID ||
  process.env.NEXT_PUBLIC_FIREBASE_DATABASE_ID ||
  "ai-studio-android-vyaparfl-78216382-6c7a-45c2-aeaa-cec33e548d4e";

export const API_BASE_URL = (
  process.env.NEXT_PUBLIC_API_BASE_URL ||
  process.env.NEXT_PUBLIC_API_URL ||
  ""
).replace(/\/$/, "");

/** True only when the shared Firebase web config has been supplied. Otherwise the site runs on the labeled sample shop. */
export const FIREBASE_CONFIGURED = Boolean(cfg.apiKey && cfg.projectId && cfg.appId);

let cached: { app: FirebaseApp; auth: Auth; db: Firestore } | null = null;

export function getFirebase() {
  if (!FIREBASE_CONFIGURED) throw new Error("Firebase is not configured");
  if (!cached) {
    const app = getApps().length ? getApp() : initializeApp(cfg);
    const siteKey = process.env.NEXT_PUBLIC_FIREBASE_APPCHECK_SITE_KEY;
    if (typeof window !== "undefined" && siteKey) initializeAppCheck(app, {
      provider: new ReCaptchaEnterpriseProvider(siteKey), isTokenAutoRefreshEnabled: true,
    });
    cached = { app, auth: getAuth(app), db: getFirestore(app, FIRESTORE_DATABASE_ID) };
  }
  return cached;
}
