"use client";

import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { collection, deleteDoc, doc, increment, limit, onSnapshot, orderBy, query, serverTimestamp, setDoc, updateDoc } from "firebase/firestore";
import { useAuth } from "./auth";
import { api, type Locale, type ProfileInput } from "./api";
import { getFirebase } from "./firebase";
import { DEFAULT_LOW_STOCK_AT } from "./inventory";
import type { LedgerRow } from "./khaata";
import { SAMPLE_LEDGER, SAMPLE_PRODUCTS, SAMPLE_PROFILE } from "./sample";

export type Product = {
  id: string;
  nameEnglish: string;
  nameRegional: string;
  priceInr: number;
  stockQty: number;
  unit: string;
  category: string;
  /** Localised or colloquial names used by search and the voice demo (sample data only; not stored in Firestore). */
  aliases?: string[];
  /** Per-product low-stock threshold (Android Product.lowStockThreshold). Defaults to 5. */
  lowStockThreshold?: number;
  /** Only the sample shop knows where a row came from; Firestore products do not carry this. */
  source?: "voice" | "web" | "sample";
};
export type Profile = { shopName: string; ownerName: string; city: string; preferredDialect: Locale; onboardingCompleted: boolean };
export type ProductDraft = Pick<Product, "nameEnglish" | "nameRegional" | "priceInr" | "stockQty" | "unit" | "category"> & { lowStockThreshold?: number };

/** loading: first server snapshot not yet received · synced · pending: local writes awaiting server · stale: cached data while offline · error */
export type SyncStatus = "loading" | "synced" | "pending" | "stale" | "offline" | "error" | "sample";

export const CATALOG_LIMIT = 50;
export const LOW_STOCK_AT = DEFAULT_LOW_STOCK_AT;

/** Firestore rejects `undefined` field values; drop them before writing. */
const clean = <T extends object>(o: T): Partial<T> => Object.fromEntries(Object.entries(o).filter(([, v]) => v !== undefined)) as Partial<T>;
const num = (v: unknown, d = 0) => (typeof v === "number" && Number.isFinite(v) ? v : d);
const str = (v: unknown, d = "") => (typeof v === "string" ? v : d);

/**
 * One source of truth for the dashboard. Signed in: Firestore snapshot listeners on the owner's profile and a bounded
 * catalog query. Sample: local fictional fixtures. State is cleared whenever the account changes or signs out.
 */
export function useMerchant() {
  const { mode, user } = useAuth();
  const uid = mode === "user" ? user?.uid ?? null : null;

  const [profile, setProfile] = useState<Profile | null | undefined>(undefined); // undefined = not yet received
  const [items, setItems] = useState<Product[]>([]);
  const [meta, setMeta] = useState({ profileServer: false, productsServer: false, pending: false, error: false });
  const sample = useRef({ profile: SAMPLE_PROFILE, items: SAMPLE_PRODUCTS, ledger: SAMPLE_LEDGER });
  const [ledger, setLedger] = useState<LedgerRow[]>([]);
  const [online, setOnline] = useState(true);
  const [lastSyncedAt, setLastSyncedAt] = useState<number | null>(null);

  useEffect(() => {
    setOnline(navigator.onLine);
    const on = () => setOnline(true);
    const off = () => setOnline(false);
    window.addEventListener("online", on);
    window.addEventListener("offline", off);
    return () => { window.removeEventListener("online", on); window.removeEventListener("offline", off); };
  }, []);

  useEffect(() => {
    // Account switch or sign-out: drop everything from the previous merchant before subscribing.
    setItems([]);
    setLedger([]);
    setLastSyncedAt(null);
    setProfile(undefined);
    setMeta({ profileServer: false, productsServer: false, pending: false, error: false });

    if (mode === "sample") {
      setProfile(sample.current.profile);
      setItems(sample.current.items);
      setLedger(sample.current.ledger);
      return;
    }
    if (!uid) return;

    const { db } = getFirebase();
    const unsubProfile = onSnapshot(
      doc(db, "users", uid),
      { includeMetadataChanges: true },
      (snap) => {
        const d = snap.data();
        setProfile(
          snap.exists() && d
            ? {
                shopName: str(d.shopName),
                ownerName: str(d.ownerName),
                city: str(d.city),
                preferredDialect: (str(d.preferredDialect, "hi-IN") as Locale),
                onboardingCompleted: d.onboardingCompleted === true,
              }
            : null,
        );
        setMeta((m) => ({ ...m, profileServer: !snap.metadata.fromCache, pending: m.pending, error: false }));
      },
      () => setMeta((m) => ({ ...m, error: true })),
    );
    const unsubProducts = onSnapshot(
      query(collection(db, "users", uid, "products"), orderBy("createdAt", "desc"), limit(CATALOG_LIMIT)),
      { includeMetadataChanges: true },
      (snap) => {
        setItems(
          snap.docs.map((s) => {
            const d = s.data();
            return {
              id: s.id,
              nameEnglish: str(d.nameEnglish),
              nameRegional: str(d.nameRegional),
              priceInr: num(d.priceInr),
              stockQty: num(d.stockQty),
              unit: str(d.unit, "piece"),
              category: str(d.category, "General"),
              lowStockThreshold: typeof d.lowStockThreshold === "number" ? d.lowStockThreshold : undefined,
            };
          }),
        );
        setMeta((m) => ({ ...m, productsServer: !snap.metadata.fromCache, pending: snap.metadata.hasPendingWrites, error: false }));
        if (!snap.metadata.fromCache && !snap.metadata.hasPendingWrites) setLastSyncedAt(Date.now());
      },
      () => setMeta((m) => ({ ...m, error: true })),
    );
    // Read-only khaata feed. Entries are created on the phone; the web never writes the ledger.
    const unsubLedger = onSnapshot(
      query(collection(db, "users", uid, "ledger"), orderBy("createdAt", "desc"), limit(200)),
      (snap) =>
        setLedger(
          snap.docs.map((s) => {
            const d = s.data();
            const ts = d.createdAt as { toMillis?: () => number } | undefined;
            return { id: s.id, entryType: str(d.entryType), partyName: str(d.partyName), description: str(d.description), amountInr: num(d.amountInr), settled: d.settled === true, createdAtMs: ts?.toMillis?.() };
          }),
        ),
      () => setMeta((m) => ({ ...m, error: true })),
    );
    return () => {
      unsubProfile();
      unsubProducts();
      unsubLedger();
    };
  }, [mode, uid]);

  const status: SyncStatus = useMemo(() => {
    if (mode === "sample") return "sample";
    if (meta.error) return "error";
    if (!online) return "offline";
    if (!meta.productsServer && profile === undefined) return "loading";
    if (!meta.productsServer || !meta.profileServer) return "stale";
    return meta.pending ? "pending" : "synced";
  }, [mode, meta, profile, online]);

  const productRef = useCallback((id: string) => doc(getFirebase().db, "users", uid!, "products", id), [uid]);

  const actions = useMemo(
    () => ({
      async setStock(id: string, qty: number) {
        const q = Math.max(0, Math.min(1_000_000, Math.round(qty)));
        if (mode === "sample") return setItems((xs) => xs.map((x) => (x.id === id ? { ...x, stockQty: q, source: "web" } : x)));
        // Rules allow a stock-only update: affected keys are stockQty + updatedAt.
        await updateDoc(productRef(id), { stockQty: q, updatedAt: serverTimestamp() });
      },
      /**
       * Relative stock change. Uses an atomic server-side increment, so a phone sale and a web click that happen
       * together both count instead of the later write overwriting the earlier one with a stale absolute number.
       */
      async adjustStock(id: string, delta: number) {
        const step = Math.trunc(delta);
        if (!step) return;
        if (mode === "sample") return setItems((xs) => xs.map((x) => (x.id === id ? { ...x, stockQty: Math.max(0, x.stockQty + step), source: "web" } : x)));
        await updateDoc(productRef(id), { stockQty: increment(step), updatedAt: serverTimestamp() });
      },
      async updateProduct(id: string, d: ProductDraft) {
        if (mode === "sample") return setItems((xs) => xs.map((x) => (x.id === id ? { ...x, ...d, source: "web" } : x)));
        await updateDoc(productRef(id), { ...clean(d), nameRegional: d.nameRegional || d.nameEnglish, updatedAt: serverTimestamp() });
      },
      async createProduct(d: ProductDraft) {
        if (mode === "sample") return setItems((xs) => [{ id: "n" + Date.now(), ...d, source: "web" }, ...xs]);
        // Client-generated id keeps a retried write idempotent (no duplicate row). Defaults satisfy the Android-compatible rules.
        const ref = doc(collection(getFirebase().db, "users", uid!, "products"));
        await setDoc(ref, {
          userId: uid,
          skuCode: "WEB-" + ref.id.slice(0, 8).toUpperCase(),
          ...clean(d),
          nameRegional: d.nameRegional || d.nameEnglish,
          variants: [],
          hsnCode: "9999",
          gstRatePercent: 5,
          seoDescriptionEn: d.nameEnglish,
          seoDescriptionRegional: d.nameRegional || d.nameEnglish,
          ondcPublished: false,
          whatsappPublished: false,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        });
      },
      /** Sample-only: the simulated phone capture. Live mode never invents rows. */
      addSimulatedVoice(d: ProductDraft) {
        setItems((xs) => [{ id: "v" + Date.now(), ...d, source: "voice" }, ...xs]);
      },
      async deleteProduct(id: string) {
        if (mode === "sample") return setItems((xs) => xs.filter((x) => x.id !== id));
        await deleteDoc(productRef(id));
      },
      async saveProfile(p: ProfileInput) {
        if (mode === "sample") return setProfile((old) => ({ ...(old ?? SAMPLE_PROFILE), ...p, onboardingCompleted: true }));
        // FastAPI owns the web profile write (users/{uid}); the snapshot listener then delivers the result.
        await api.putProfile(p);
      },
    }),
    [mode, uid, productRef],
  );

  return { mode, user, status, profile, items, ledger, lastSyncedAt, actions, live: mode === "user" };
}
