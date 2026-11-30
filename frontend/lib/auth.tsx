"use client";

import { createContext, useCallback, useContext, useEffect, useLayoutEffect, useMemo, useState, type ReactNode } from "react";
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
  /** UI-only hint from last verified session so landing CTAs do not flash "Log in" while Firebase resolves. */
  sessionHint: boolean;
  signIn: () => Promise<void>;
  signOut: () => Promise<void>;
};

const AUTH_COOKIE = "vf_auth";
const USER_KEY = "vf_user";
const UI_SESSION_HINT_KEY = "vf_ui_session";

const useIsomorphicLayoutEffect = typeof window !== "undefined" ? useLayoutEffect : useEffect;

function writeSessionHint(active: boolean) {
  try {
    if (active) localStorage.setItem(UI_SESSION_HINT_KEY, "1");
    else localStorage.removeItem(UI_SESSION_HINT_KEY);
  } catch {}
}

/** True when Firebase has a verified user, or while resolving a previously verified session for UI CTAs only. */
export function isSignedInUi(mode: AuthMode, sessionHint = false): boolean {
  return mode === "user" || (mode === "loading" && sessionHint);
}

const AuthContext = createContext<Ctx>({ mode: "loading", user: null, configured: false, sessionHint: false, signIn: async () => {}, signOut: async () => {} });

export function AuthProvider({ children }: { children: ReactNode }) {
  // Firebase must resolve the current account before merchant data is accessed.
  const [mode, setMode] = useState<AuthMode>("loading");
  const [user, setUser] = useState<AuthUser | null>(null);
  const [sessionHint, setSessionHint] = useState<boolean>(false);

  useIsomorphicLayoutEffect(() => {
    try {
      if (localStorage.getItem(UI_SESSION_HINT_KEY) === "1") setSessionHint(true);
    } catch {}
  }, []);

  useEffect(() => {
    // Migrate away from the old, unverified identity hint. Firebase owns persistence.
    try { localStorage.removeItem(USER_KEY); localStorage.removeItem(AUTH_COOKIE); document.cookie = "vf_auth=; Max-Age=0; Path=/; SameSite=Lax"; } catch {}
    if (!FIREBASE_CONFIGURED) {
      writeSessionHint(false);
      setSessionHint(false);
      setMode("signedOut");
      return;
    }
    const { auth } = getFirebase();
    return onAuthStateChanged(auth, (u) => {
      selectLiveOwner(u?.uid ?? null);
      if (u) {
        const authUser: AuthUser = { uid: u.uid, email: u.email, name: u.displayName };
        writeSessionHint(true);
        setSessionHint(true);
        setUser(authUser);
        setMode("user");
      } else {
        writeSessionHint(false);
        setSessionHint(false);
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
    writeSessionHint(false);
    setSessionHint(false);
    setUser(null);
    setMode("signedOut");
    if (FIREBASE_CONFIGURED) await fbSignOut(getFirebase().auth);
  }, []);

  const value = useMemo(() => ({ mode, user, configured: FIREBASE_CONFIGURED, sessionHint, signIn, signOut }), [mode, user, sessionHint, signIn, signOut]);
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export const useAuth = () => useContext(AuthContext);
