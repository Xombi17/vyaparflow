"use client";

import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { collection, deleteDoc, doc, limit, onSnapshot, orderBy, query, serverTimestamp, setDoc, updateDoc } from "firebase/firestore";
import { useAuth } from "./auth";
import { api, type Locale, type ProfileInput } from "./api";
import { getFirebase } from "./firebase";

export type Product = {
  id: string;
  nameEnglish: string;
  nameRegional: string;
  priceInr: number;
  stockQty: number;
  unit: string;
  category: string;
  /** Only the sample shop knows where a row came from; Firestore products do not carry this. */
  source?: "voice" | "web" | "sample";
};
export type Profile = { shopName: string; ownerName: string; city: string; preferredDialect: Locale; onboardingCompleted: boolean };
export type ProductDraft = Pick<Product, "nameEnglish" | "nameRegional" | "priceInr" | "stockQty" | "unit" | "category">;

/** loading: first server snapshot not yet received · synced · pending: local writes awaiting server · stale: cached data while offline · error */
export type SyncStatus = "loading" | "synced" | "pending" | "stale" | "error" | "sample";

export const CATALOG_LIMIT = 50;
export const LOW_STOCK_AT = 4;

const SAMPLE_PROFILE: Profile = { shopName: "Kaveri Handloom House (Sample)", ownerName: "Meera Iyer", city: "Varanasi, Uttar Pradesh", preferredDialect: "hi-IN", onboardingCompleted: true };

export const SAMPLE_PRODUCTS: Product[] = [
  { id: "i1", nameEnglish: "Banarasi Katan Silk Saree — Crimson Zari", nameRegional: "बनारसी कतान सिल्क साड़ी — लाल ज़री", priceInr: 4850, stockQty: 14, unit: "piece", category: "Sarees", source: "voice" },
  { id: "i2", nameEnglish: "Chanderi Cotton-Silk Dupatta — Ivory Border", nameRegional: "चंदेरी कॉटन सिल्क दुपट्टा — सफ़ेद ज़री", priceInr: 1650, stockQty: 3, unit: "piece", category: "Dupattas", source: "voice" },
  { id: "i3", nameEnglish: "Pochampally Ikat Cotton Yardage — Charcoal Loom", nameRegional: "पोचमपल्ली इकत कॉटन थान — चारकोल", priceInr: 680, stockQty: 26, unit: "meter", category: "Yardage", source: "web" },
  { id: "i4", nameEnglish: "Bhagalpuri Tussar Silk Stole — Natural Unbleached", nameRegional: "भागलपुरी तसर सिल्क स्टोल — नेचुरल", priceInr: 1350, stockQty: 4, unit: "piece", category: "Stoles", source: "voice" },
  { id: "i5", nameEnglish: "Maheshwari Handloom Saree — Slate Temple Border", nameRegional: "माहेश्वरी हैंडलूम साड़ी — स्लेट बॉर्डर", priceInr: 2950, stockQty: 2, unit: "piece", category: "Sarees", source: "sample" },
  { id: "i6", nameEnglish: "Handspun Muslin Khadi Dupatta — Woven Selvedge", nameRegional: "खादी मलमल दुपट्टा — बुना किनारा", priceInr: 1150, stockQty: 11, unit: "piece", category: "Dupattas", source: "sample" },
];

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
  const sample = useRef({ profile: SAMPLE_PROFILE, items: SAMPLE_PRODUCTS });

  useEffect(() => {
    // Account switch or sign-out: drop everything from the previous merchant before subscribing.
    setItems([]);
    setProfile(undefined);
    setMeta({ profileServer: false, productsServer: false, pending: false, error: false });

    if (mode === "sample") {
      setProfile(sample.current.profile);
      setItems(sample.current.items);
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
            };
          }),
        );
        setMeta((m) => ({ ...m, productsServer: !snap.metadata.fromCache, pending: snap.metadata.hasPendingWrites, error: false }));
      },
      () => setMeta((m) => ({ ...m, error: true })),
    );
    return () => {
      unsubProfile();
      unsubProducts();
    };
  }, [mode, uid]);

  const status: SyncStatus = useMemo(() => {
    if (mode === "sample") return "sample";
    if (meta.error) return "error";
    if (!meta.productsServer && profile === undefined) return "loading";
    if (!meta.productsServer || !meta.profileServer) return "stale";
    return meta.pending ? "pending" : "synced";
  }, [mode, meta, profile]);

  const productRef = useCallback((id: string) => doc(getFirebase().db, "users", uid!, "products", id), [uid]);

  const actions = useMemo(
    () => ({
      async setStock(id: string, qty: number) {
        const q = Math.max(0, Math.min(1_000_000, Math.round(qty)));
        if (mode === "sample") return setItems((xs) => xs.map((x) => (x.id === id ? { ...x, stockQty: q, source: "web" } : x)));
        // Rules allow a stock-only update: affected keys are stockQty + updatedAt.
        await updateDoc(productRef(id), { stockQty: q, updatedAt: serverTimestamp() });
      },
      async updateProduct(id: string, d: ProductDraft) {
        if (mode === "sample") return setItems((xs) => xs.map((x) => (x.id === id ? { ...x, ...d, source: "web" } : x)));
        await updateDoc(productRef(id), { ...d, nameRegional: d.nameRegional || d.nameEnglish, updatedAt: serverTimestamp() });
      },
      async createProduct(d: ProductDraft) {
        if (mode === "sample") return setItems((xs) => [{ id: "n" + Date.now(), ...d, source: "web" }, ...xs]);
        // Client-generated id keeps a retried write idempotent (no duplicate row). Defaults satisfy the Android-compatible rules.
        const ref = doc(collection(getFirebase().db, "users", uid!, "products"));
        await setDoc(ref, {
          userId: uid,
          skuCode: "WEB-" + ref.id.slice(0, 8).toUpperCase(),
          ...d,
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

  return { mode, user, status, profile, items, actions, live: mode === "user" };
}
