"use client";

import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from "react";
import { GoogleAuthProvider, onAuthStateChanged, signInWithPopup, signOut as fbSignOut } from "firebase/auth";
import { FIREBASE_CONFIGURED, getFirebase } from "./firebase";

export type AuthUser = { uid: string; email: string | null; name: string | null };
/** loading: resolving; user: signed in; signedOut: needs login */
export type AuthMode = "loading" | "user" | "signedOut";

type Ctx = {
  mode: AuthMode;
  user: AuthUser | null;
  configured: boolean;
  signIn: () => Promise<void>;
  signOut: () => Promise<void>;
};

const AUTH_COOKIE = "vf_auth";
const USER_KEY = "vf_user";

const AuthContext = createContext<Ctx>({ mode: "loading", user: null, configured: false, signIn: async () => {}, signOut: async () => {} });

const setAuthPersistence = (user: AuthUser | null) => {
  try {
    if (user) {
      document.cookie = `${AUTH_COOKIE}=user; path=/; max-age=2592000; SameSite=Lax`;
      localStorage.setItem(AUTH_COOKIE, "user");
      localStorage.setItem(USER_KEY, JSON.stringify(user));
    } else {
      document.cookie = `${AUTH_COOKIE}=; path=/; expires=Thu, 01 Jan 1970 00:00:00 GMT; SameSite=Lax`;
      localStorage.removeItem(AUTH_COOKIE);
      localStorage.removeItem(USER_KEY);
    }
  } catch {}
};

export function AuthProvider({ children }: { children: ReactNode }) {
  // Firebase must resolve the current account before merchant data is accessed.
  const [mode, setMode] = useState<AuthMode>("loading");
  const [user, setUser] = useState<AuthUser | null>(null);

  useEffect(() => {
    if (!FIREBASE_CONFIGURED) {
      setMode("signedOut");
      return;
    }
    const { auth } = getFirebase();
    return onAuthStateChanged(auth, (u) => {
      if (u) {
        const authUser: AuthUser = { uid: u.uid, email: u.email, name: u.displayName };
        setUser(authUser);
        setMode("user");
        setAuthPersistence(authUser);
      } else {
        setUser(null);
        setAuthPersistence(null);
        setMode("signedOut");
      }
    });
  }, []);

  const signIn = useCallback(async () => {
    const { auth } = getFirebase();
    const res = await signInWithPopup(auth, new GoogleAuthProvider());
    if (res.user) {
      const authUser: AuthUser = { uid: res.user.uid, email: res.user.email, name: res.user.displayName };
      setUser(authUser);
      setMode("user");
      setAuthPersistence(authUser);
    }
  }, []);

  const signOut = useCallback(async () => {
    setAuthPersistence(null);
    setUser(null);
    setMode("signedOut");
    if (FIREBASE_CONFIGURED) await fbSignOut(getFirebase().auth);
  }, []);

  const value = useMemo(() => ({ mode, user, configured: FIREBASE_CONFIGURED, signIn, signOut }), [mode, user, signIn, signOut]);
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export const useAuth = () => useContext(AuthContext);
