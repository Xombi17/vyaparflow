// EXPO_PUBLIC_* must be referenced literally so Expo can inline them. Public identifiers only; no secrets.
export const firebaseConfig = {
  apiKey: process.env.EXPO_PUBLIC_FIREBASE_API_KEY,
  authDomain: process.env.EXPO_PUBLIC_FIREBASE_AUTH_DOMAIN,
  projectId: process.env.EXPO_PUBLIC_FIREBASE_PROJECT_ID,
  appId: process.env.EXPO_PUBLIC_FIREBASE_APP_ID,
};

/** Same named database as Android's firestore_database_id and the web app. */
export const FIRESTORE_DATABASE_ID = process.env.EXPO_PUBLIC_FIRESTORE_DATABASE_ID || 'ai-studio-android-vyaparfl-78216382-6c7a-45c2-aeaa-cec33e548d4e';

export const FIREBASE_CONFIGURED = Boolean(firebaseConfig.apiKey && firebaseConfig.projectId && firebaseConfig.appId);

export const GOOGLE_WEB_CLIENT_ID = process.env.EXPO_PUBLIC_GOOGLE_WEB_CLIENT_ID || '';
export const GOOGLE_IOS_CLIENT_ID = process.env.EXPO_PUBLIC_GOOGLE_IOS_CLIENT_ID || '';
export const GOOGLE_CONFIGURED = FIREBASE_CONFIGURED && Boolean(GOOGLE_IOS_CLIENT_ID || GOOGLE_WEB_CLIENT_ID);

export const AI_ENABLED = FIREBASE_CONFIGURED && process.env.EXPO_PUBLIC_AI_ENABLED === 'true';
