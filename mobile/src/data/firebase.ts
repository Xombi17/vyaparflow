import { getApp, getApps, initializeApp, type FirebaseApp } from 'firebase/app';
import { getAuth, getReactNativePersistence, initializeAuth, type Auth } from 'firebase/auth';
import { getFirestore, type Firestore } from 'firebase/firestore';
import AsyncStorage from '@react-native-async-storage/async-storage';
import { FIREBASE_CONFIGURED, FIRESTORE_DATABASE_ID, firebaseConfig } from '../config';

let cached: { app: FirebaseApp; auth: Auth; db: Firestore } | null = null;

export function getFirebase() {
  if (!FIREBASE_CONFIGURED) throw new Error('Firebase is not configured');
  if (!cached) {
    const fresh = getApps().length === 0;
    const app = fresh ? initializeApp(firebaseConfig as Record<string, string>) : getApp();
    const auth = fresh ? initializeAuth(app, { persistence: getReactNativePersistence(AsyncStorage) }) : getAuth(app);
    cached = { app, auth, db: getFirestore(app, FIRESTORE_DATABASE_ID) };
  }
  return cached;
}
