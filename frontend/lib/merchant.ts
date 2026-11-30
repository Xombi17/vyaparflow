"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import { collection, deleteDoc, deleteField, doc, onSnapshot, runTransaction, serverTimestamp, setDoc, updateDoc } from "firebase/firestore";
import { liveFeed } from "./live-cache";
import type { DocumentSnapshot, QuerySnapshot } from "firebase/firestore";
import { useAuth } from "./auth";
import { api, type Locale, type ProfileInput } from "./api";
import { getFirebase } from "./firebase";
import { DEFAULT_LOW_STOCK_AT } from "./inventory";
import { creditWrite, type CreditChange, type LedgerRow } from "./khaata";
import type { ShopDetails } from "./shop-settings";
import type { ShopOrder } from "./dashboard";

export type Product = {
  id: string;
  nameEnglish: string;
  nameRegional: string;
  priceInr: number;
  stockQty: number;
  unit: string;
  category: string;
  skuCode?: string;
  hsnCode?: string;
  gstRatePercent?: number;
  /** Localised or colloquial names used by search and the voice demo (sample data only; not stored in Firestore). */
  aliases?: string[];
  /** Per-product low-stock threshold (Android Product.lowStockThreshold). Defaults to 5. */
  lowStockThreshold?: number;
  /** Only the sample shop knows where a row came from; Firestore products do not carry this. */
  source?: "voice" | "web" | "sample";
};
export type Profile = ShopDetails & { onboardingCompleted: boolean };
export type ProductDraft = Pick<Product, "nameEnglish" | "nameRegional" | "priceInr" | "stockQty" | "unit" | "category"> & { lowStockThreshold?: number };

/** loading: first server snapshot not yet received · synced · pending: local writes awaiting server · stale: cached data while offline · error */
export type SyncStatus = "loading" | "synced" | "pending" | "stale" | "offline" | "error";

type Feed = "profile" | "products" | "ledger" | "orders";
type FeedState = "waiting" | "cache" | "server" | "error";
const initialFeeds: Record<Feed, FeedState> = { profile: "waiting", products: "waiting", ledger: "waiting", orders: "waiting" };
const newestFirst = (a: { createdAtMs?: number }, b: { createdAtMs?: number }) => (b.createdAtMs ?? 0) - (a.createdAtMs ?? 0);

function millis(value: unknown) {
  const timestamp = value as { toMillis?: () => number } | undefined;
  return typeof timestamp?.toMillis === "function" ? timestamp.toMillis() : undefined;
}
export const LOW_STOCK_AT = DEFAULT_LOW_STOCK_AT;

/** Firestore rejects `undefined` field values; drop them before writing. */
const clean = <T extends object>(o: T): Partial<T> => Object.fromEntries(Object.entries(o).filter(([, v]) => v !== undefined)) as Partial<T>;
const num = (v: unknown, d = 0) => (typeof v === "number" && Number.isFinite(v) ? v : d);
const str = (v: unknown, d = "") => (typeof v === "string" ? v : d);

function readLedger(id: string, d: Record<string, unknown>): LedgerRow {
  const gst = num(d.gstAmountInr, NaN);
  return {
    id, entryType: str(d.entryType), partyName: str(d.partyName),
    description: str(d.description), amountInr: num(d.amountInr), settled: d.settled === true,
    gstAmountInr: Number.isFinite(gst) ? gst : undefined, hsnCode: str(d.hsnCode),
    invoiceNumber: str(d.invoiceNumber), paymentMode: str(d.paymentMode), createdAtMs: millis(d.createdAt),
  };
}

/** Dashboard owns one instance per signed-in account. */
export function useMerchant() {
  const { mode, user } = useAuth();
  const uid = mode === "user" ? user?.uid ?? null : null;

  const [profile, setProfile] = useState<Profile | null | undefined>(undefined);
  const [items, setItems] = useState<Product[]>([]);
  const [ledger, setLedger] = useState<LedgerRow[]>([]);
  const [orders, setOrders] = useState<ShopOrder[]>([]);
  const [feeds, setFeeds] = useState(initialFeeds);
  const [pending, setPending] = useState<Partial<Record<Feed, boolean>>>({});
  const [online, setOnline] = useState(true);
  const [lastSyncedAt, setLastSyncedAt] = useState<number | null>(null);
  const [attempt, setAttempt] = useState(0);
  const retry = useCallback(() => {
    setFeeds(initialFeeds);
    setPending({});
    setAttempt((n) => n + 1);
  }, []);

  useEffect(() => {
    setOnline(navigator.onLine);
    const on = () => { setOnline(true); if (Object.values(feeds).includes("error")) retry(); };
    const off = () => setOnline(false);
    window.addEventListener("online", on);
    window.addEventListener("offline", off);
    return () => { window.removeEventListener("online", on); window.removeEventListener("offline", off); };
  }, [feeds, retry]);

  useEffect(() => {
    if (!uid) return;

    const { db } = getFirebase();
    const options = { includeMetadataChanges: true } as const;
    const synced = (feed: Feed, metadata: { fromCache: boolean; hasPendingWrites?: boolean }, hasData: boolean, receivedAt: number) => {
      const { fromCache, hasPendingWrites = false } = metadata;
      setPending((previous) => previous[feed] === hasPendingWrites ? previous : { ...previous, [feed]: hasPendingWrites });
      setFeeds((previous) => ({
        ...previous,
        [feed]: !fromCache ? "server" : hasData || previous[feed] !== "waiting" ? "cache" : "waiting",
      }));
      if (!fromCache && !hasPendingWrites) setLastSyncedAt(previous => Math.max(previous ?? 0, receivedAt));
    };
    const failed = (feed: Feed) => () => setFeeds((previous) => ({ ...previous, [feed]: "error" }));
    const unsubProfile = liveFeed<DocumentSnapshot>(uid, "profile", (next, error) => onSnapshot(doc(db, "users", uid), options, next, error), (snap, receivedAt) => {
      const d = snap.data();
      if (d || !snap.metadata.fromCache) {
        setProfile(d ? {
          shopName: str(d.shopName),
          ownerName: str(d.ownerName),
          city: str(d.city), businessCategory: str(d.businessCategory),
          gstin: str(d.gstin), udyamNumber: str(d.udyamNumber), upiId: str(d.upiId),
          preferredDialect: str(d.preferredDialect, "hi-IN") as Locale,
          onboardingCompleted: d.onboardingCompleted === true,
        } : null);
      }
      synced("profile", snap.metadata, snap.exists(), receivedAt);
    }, failed("profile"));

    const unsubProducts = liveFeed<QuerySnapshot>(uid, "products", (next, error) => onSnapshot(collection(db, "users", uid, "products"), options, next, error), (snap, receivedAt) => {
      setItems(snap.docs.map((row) => {
        const d = row.data();
        return {
          id: row.id,
          nameEnglish: str(d.nameEnglish), nameRegional: str(d.nameRegional),
          priceInr: num(d.priceInr), stockQty: num(d.stockQty),
          unit: str(d.unit, "piece"), category: str(d.category, "General"),
          skuCode: str(d.skuCode), hsnCode: str(d.hsnCode),
          gstRatePercent: num(d.gstRatePercent, NaN),
          lowStockThreshold: Number.isInteger(d.lowStockThreshold) ? d.lowStockThreshold : undefined,
        };
      }));
      synced("products", snap.metadata, snap.docs.length > 0, receivedAt);
    }, failed("products"));

    const unsubLedger = liveFeed<QuerySnapshot>(uid, "ledger", (next, error) => onSnapshot(collection(db, "users", uid, "ledger"), options, next, error), (snap, receivedAt) => {
      setLedger(snap.docs.map((row) => readLedger(row.id, row.data({ serverTimestamps: "estimate" }))).sort(newestFirst));
      synced("ledger", snap.metadata, snap.docs.length > 0, receivedAt);
    }, failed("ledger"));

    const unsubOrders = liveFeed<QuerySnapshot>(uid, "orders", (next, error) => onSnapshot(collection(db, "users", uid, "orders"), options, next, error), (snap, receivedAt) => {
      setOrders(snap.docs.map((row): ShopOrder => {
        const d = row.data({ serverTimestamps: "estimate" });
        return {
          id: row.id, orderNumber: str(d.orderNumber), buyerName: str(d.buyerName), buyerCity: str(d.buyerCity),
          productName: str(d.productName), channel: str(d.channel), quantity: num(d.quantity),
          totalAmountInr: num(d.totalAmountInr), paymentMode: str(d.paymentMode), status: str(d.status),
          courierPartner: str(d.courierPartner), pickupSlot: str(d.pickupSlot), trackingId: str(d.trackingId),
          createdAtMs: millis(d.createdAt),
        };
      }).sort(newestFirst));
      synced("orders", snap.metadata, snap.docs.length > 0, receivedAt);
    }, failed("orders"));

    return () => { unsubProfile(); unsubProducts(); unsubLedger(); unsubOrders(); };
  }, [uid, attempt]);

  const states = Object.values(feeds);
  const status: SyncStatus = states.includes("error") ? "error"
    : !online ? "offline"
    : states.includes("waiting") ? "loading"
    : states.includes("cache") ? "stale"
    : Object.values(pending).some(Boolean) ? "pending" : "synced";

  const productRef = useCallback((id: string) => doc(getFirebase().db, "users", uid!, "products", id), [uid]);

  const actions = useMemo(
    () => ({
      async adjustStock(id: string, delta: 1 | -1) {
        const ref = productRef(id);
        await runTransaction(getFirebase().db, async (tx) => {
          const current = (await tx.get(ref)).data();
          if (!current) throw new Error("product-missing");
          const qty = Math.max(0, Math.min(1_000_000, Math.round(num(current.stockQty) + delta)));
          if (qty !== current.stockQty) tx.update(ref, { stockQty: qty, updatedAt: serverTimestamp() });
        });
      },
      async changeCredit(row: LedgerRow, change: CreditChange) {
        if (!uid) throw new Error("sign-in-required");
        const { db } = getFirebase();
        const ref = doc(db, "users", uid, "ledger", row.id);
        await runTransaction(db, async (tx) => {
          const data = (await tx.get(ref)).data();
          const patch = creditWrite(row, data ? readLedger(row.id, data) : undefined, change);
          if (patch) tx.update(ref, { ...patch, updatedAt: serverTimestamp() });
          else tx.delete(ref);
        });
      },
      async updateShop(patch: Partial<ShopDetails>) {
        if (!uid) throw new Error("sign-in-required");
        await updateDoc(doc(getFirebase().db, "users", uid), { ...patch, updatedAt: serverTimestamp() });
      },
      async updateProduct(item: Product, d: ProductDraft) {
        const desired = { ...d, nameRegional: d.nameRegional || d.nameEnglish };
        const patch = Object.fromEntries(Object.entries(desired)
          .filter(([key, value]) => item[key as keyof ProductDraft] !== value)
          .map(([key, value]) => [key, value ?? deleteField()]));
        if (Object.keys(patch).length) await updateDoc(productRef(item.id), { ...patch, updatedAt: serverTimestamp() });
      },
      async createProduct(d: ProductDraft) {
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
      async deleteProduct(id: string) {
        await deleteDoc(productRef(id));
      },
      async saveProfile(p: ProfileInput) {
        // FastAPI owns the web profile write (users/{uid}); the snapshot listener then delivers the result.
        await api.putProfile(p);
      },
    }),
    [uid, productRef],
  );

  return { status, profile, items, ledger, orders, feeds, lastSyncedAt, actions, retry };
}
