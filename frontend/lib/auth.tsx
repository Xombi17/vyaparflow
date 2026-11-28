"use client";

import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from "react";
import { GoogleAuthProvider, onAuthStateChanged, signInWithPopup, signOut as fbSignOut } from "firebase/auth";
import { FIREBASE_CONFIGURED, getFirebase } from "./firebase";

export type AuthUser = { uid: string; email: string | null; name: string | null };
/** loading: resolving; user: signed in; sample: fictional shop; signedOut: needs login */
export type AuthMode = "loading" | "user" | "sample" | "signedOut";

type Ctx = {
  mode: AuthMode;
  user: AuthUser | null;
  configured: boolean;
  signIn: () => Promise<void>;
  signOut: () => Promise<void>;
  enterSample: () => void;
};

const SAMPLE_KEY = "vf-sample";
const AuthContext = createContext<Ctx>({ mode: "loading", user: null, configured: false, signIn: async () => {}, signOut: async () => {}, enterSample: () => {} });

const readSample = () => {
  try {
    return sessionStorage.getItem(SAMPLE_KEY) === "1";
  } catch {
    return false;
  }
};

export function AuthProvider({ children }: { children: ReactNode }) {
  const [mode, setMode] = useState<AuthMode>("loading");
  const [user, setUser] = useState<AuthUser | null>(null);

  useEffect(() => {
    if (!FIREBASE_CONFIGURED) {
      setMode("sample");
      return;
    }
    const { auth } = getFirebase();
    return onAuthStateChanged(auth, (u) => {
      if (u) {
        setUser({ uid: u.uid, email: u.email, name: u.displayName });
        setMode("user");
      } else {
        setUser(null);
        setMode(readSample() ? "sample" : "signedOut");
      }
    });
  }, []);

  const signIn = useCallback(async () => {
    const { auth } = getFirebase();
    try {
      sessionStorage.removeItem(SAMPLE_KEY);
    } catch {}
    await signInWithPopup(auth, new GoogleAuthProvider());
  }, []);

  const signOut = useCallback(async () => {
    try {
      sessionStorage.removeItem(SAMPLE_KEY);
    } catch {}
    if (FIREBASE_CONFIGURED) await fbSignOut(getFirebase().auth);
    else setMode("sample");
  }, []);

  const enterSample = useCallback(() => {
    try {
      sessionStorage.setItem(SAMPLE_KEY, "1");
    } catch {}
    setMode("sample");
  }, []);

  const value = useMemo(() => ({ mode, user, configured: FIREBASE_CONFIGURED, signIn, signOut, enterSample }), [mode, user, signIn, signOut, enterSample]);
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export const useAuth = () => useContext(AuthContext);
