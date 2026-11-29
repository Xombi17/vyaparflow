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
const AUTH_COOKIE = "vf_auth";
const USER_KEY = "vf_user";

const AuthContext = createContext<Ctx>({ mode: "loading", user: null, configured: false, signIn: async () => {}, signOut: async () => {}, enterSample: () => {} });

const readSample = () => {
  try {
    return sessionStorage.getItem(SAMPLE_KEY) === "1";
  } catch {
    return false;
  }
};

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

const getInitialAuth = (initialMode?: AuthMode): { mode: AuthMode; user: AuthUser | null } => {
  if (initialMode && initialMode !== "loading") {
    return { mode: initialMode, user: null };
  }
  if (typeof window !== "undefined") {
    try {
      const hasCookie = document.cookie.split("; ").some((c) => c.trim().startsWith(`${AUTH_COOKIE}=user`));
      const hasStorage = localStorage.getItem(AUTH_COOKIE) === "user";
      if (hasCookie || hasStorage) {
        const stored = localStorage.getItem(USER_KEY);
        const user = stored ? (JSON.parse(stored) as AuthUser) : null;
        return { mode: "user", user };
      }
    } catch {}
  }
  return { mode: initialMode ?? "loading", user: null };
};

export function AuthProvider({ children, initialMode }: { children: ReactNode; initialMode?: AuthMode }) {
  const [initial] = useState(() => getInitialAuth(initialMode));
  const [mode, setMode] = useState<AuthMode>(initial.mode);
  const [user, setUser] = useState<AuthUser | null>(initial.user);

  useEffect(() => {
    if (!FIREBASE_CONFIGURED) {
      setMode("sample");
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
        setMode(readSample() ? "sample" : "signedOut");
      }
    });
  }, []);

  const signIn = useCallback(async () => {
    const { auth } = getFirebase();
    try {
      sessionStorage.removeItem(SAMPLE_KEY);
    } catch {}
    const res = await signInWithPopup(auth, new GoogleAuthProvider());
    if (res.user) {
      const authUser: AuthUser = { uid: res.user.uid, email: res.user.email, name: res.user.displayName };
      setUser(authUser);
      setMode("user");
      setAuthPersistence(authUser);
    }
  }, []);

  const signOut = useCallback(async () => {
    try {
      sessionStorage.removeItem(SAMPLE_KEY);
    } catch {}
    setAuthPersistence(null);
    setUser(null);
    setMode("signedOut");
    if (FIREBASE_CONFIGURED) await fbSignOut(getFirebase().auth);
  }, []);

  const enterSample = useCallback(() => {
    try {
      sessionStorage.setItem(SAMPLE_KEY, "1");
    } catch {}
    setAuthPersistence(null);
    setMode("sample");
  }, []);

  const value = useMemo(() => ({ mode, user, configured: FIREBASE_CONFIGURED, signIn, signOut, enterSample }), [mode, user, signIn, signOut, enterSample]);
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export const useAuth = () => useContext(AuthContext);
