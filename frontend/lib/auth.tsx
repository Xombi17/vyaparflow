"use client";

import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from "react";
import { GoogleAuthProvider, onAuthStateChanged, signInWithPopup, signOut as fbSignOut } from "firebase/auth";
import { selectLiveOwner } from "./live-cache";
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

export function AuthProvider({ children }: { children: ReactNode }) {
  // Firebase must resolve the current account before merchant data is accessed.
  const [mode, setMode] = useState<AuthMode>("loading");
  const [user, setUser] = useState<AuthUser | null>(null);

  useEffect(() => {
    // Migrate away from the old, unverified identity hint. Firebase owns persistence.
    try { localStorage.removeItem(USER_KEY); localStorage.removeItem(AUTH_COOKIE); document.cookie = "vf_auth=; Max-Age=0; Path=/; SameSite=Lax"; } catch {}
    if (!FIREBASE_CONFIGURED) {
      setMode("signedOut");
      return;
    }
    const { auth } = getFirebase();
    return onAuthStateChanged(auth, (u) => {
      selectLiveOwner(u?.uid ?? null);
      if (u) {
        const authUser: AuthUser = { uid: u.uid, email: u.email, name: u.displayName };
        setUser(authUser);
        setMode("user");
      } else {
        setUser(null);
        setMode("signedOut");
      }
    });
  }, []);

  const signIn = useCallback(async () => {
    const { auth } = getFirebase();
    await signInWithPopup(auth, new GoogleAuthProvider());
  }, []);

  const signOut = useCallback(async () => {
    selectLiveOwner(null);
    setUser(null);
    setMode("signedOut");
    if (FIREBASE_CONFIGURED) await fbSignOut(getFirebase().auth);
  }, []);

  const value = useMemo(() => ({ mode, user, configured: FIREBASE_CONFIGURED, signIn, signOut }), [mode, user, signIn, signOut]);
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export const useAuth = () => useContext(AuthContext);
