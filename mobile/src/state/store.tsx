import React, { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState } from 'react';
import { onAuthStateChanged, signOut as fbSignOut } from 'firebase/auth';
import { demoLedger, demoOrders, demoProducts, demoProfile } from '../data/fixtures';
import { processTurn, type AgentOutcome, type PendingDraft } from '../data/agent';
import { splitInclusiveGst } from '../data/gst';
import { FIREBASE_CONFIGURED } from '../config';
import { getFirebase } from '../data/firebase';
import * as repo from '../data/repo';
import { invoiceNumberForPosting } from '../data/posting';
import type { LedgerEntry, MerchantProfile, Order, OrderStatus, Product, TabKey } from '../types';

export interface ChatTurn { id: number; from: 'merchant' | 'assistant'; text: string }
export type Mode = 'signedOut' | 'demo' | 'live';
export type SyncState = 'demo' | 'connecting' | 'live' | 'offline' | 'saving' | 'error';

export interface SaleInput {
  postingId?: string;
  partyName: string; description: string; amountInr: number; gstRatePercent: number; hsnCode?: string;
  paymentMode: 'UPI' | 'CASH' | 'UDHAAR' | 'BANK'; productId?: string; quantity?: number;
}
export interface PurchaseInput {
  postingId?: string;
  supplierName: string; invoiceNumber: string; description: string; totalInr: number; itcInr: number;
  stock: { productId: string; qty: number }[];
}

interface Store {
  mode: Mode;
  uid: string | null;
  signedIn: boolean;
  sync: SyncState;
  syncError: string | null;
  profile: MerchantProfile | null;
  products: Product[];
  orders: Order[];
  ledger: LedgerEntry[];
  pending: PendingDraft | null;
  turns: ChatTurn[];
  lastReceipt: string | null;
  tab: TabKey;
  setTab: (t: TabKey) => void;
  startGuestDemo: () => void;
  signOut: () => Promise<void>;
  submitCommand: (text: string) => AgentOutcome;
  updateStock: (id: string, delta: number) => void;
  advanceOrder: (id: string) => void;
  cancelOrder: (id: string) => void;
  settleUdhaar: (id: string) => void;
  addProduct: (p: repo.NewProduct) => Promise<void>;
  recordSale: (s: SaleInput) => Promise<LedgerEntry>;
  recordPurchase: (p: PurchaseInput) => Promise<void>;
  saveProfile: (p: repo.ProfileEdit) => Promise<void>;
}

const Ctx = createContext<Store | null>(null);
export const useStore = () => {
  const s = useContext(Ctx);
  if (!s) throw new Error('useStore outside provider');
  return s;
};

const NEXT: Partial<Record<OrderStatus, OrderStatus>> = { NEW: 'PICKUP_SCHEDULED', PICKUP_SCHEDULED: 'DISPATCHED', DISPATCHED: 'DELIVERED' };
const PICKUP = () => ({ courierPartner: 'Shiprocket Express', pickupSlot: 'Tomorrow 10:00 AM', trackingId: `SR${Math.floor(10000000 + Math.random() * 89999999)}IN` });

let seq = 1;
const uid8 = () => `${Date.now().toString(36)}${(seq++).toString(36)}`;
const invoiceNo = () => {
  const d = new Date();
  return `INV-${String(d.getFullYear()).slice(2)}${String(d.getMonth() + 1).padStart(2, '0')}${String(d.getDate()).padStart(2, '0')}-${Math.floor(1000 + Math.random() * 9000)}`;
};
const ledgerMode = (m?: string): SaleInput['paymentMode'] => (m === 'CASH' ? 'CASH' : m === 'UDHAAR' ? 'UDHAAR' : m === 'BANK' || m === 'CARD' ? 'BANK' : 'UPI');

export function StoreProvider({ children }: { children: React.ReactNode }) {
  const [mode, setMode] = useState<Mode>('signedOut');
  const [uid, setUid] = useState<string | null>(null);
  const [sync, setSync] = useState<SyncState>('demo');
  const [syncError, setSyncError] = useState<string | null>(null);
  const [profile, setProfile] = useState<MerchantProfile | null>(null);
  const [products, setProducts] = useState<Product[]>([]);
  const [orders, setOrders] = useState<Order[]>([]);
  const [ledger, setLedger] = useState<LedgerEntry[]>([]);
  const [pending, setPending] = useState<PendingDraft | null>(null);
  const [turns, setTurns] = useState<ChatTurn[]>([]);
  const [lastReceipt, setReceipt] = useState<string | null>(null);
  const [tab, setTab] = useState<TabKey>('voice');
  const unsub = useRef<null | (() => void)>(null);
  const modeRef = useRef<Mode>('signedOut');
  modeRef.current = mode;

  const clearAll = useCallback(() => {
    // Account change or sign-out must never leave the previous merchant's data on screen.
    setProfile(null); setProducts([]); setOrders([]); setLedger([]); setPending(null); setTurns([]); setReceipt(null);
    setSyncError(null);
  }, []);

  const generation = useRef(0);
  const stopListening = useCallback(() => { generation.current++; unsub.current?.(); unsub.current = null; }, []);

  // Firebase auth drives live mode. Without config the app runs on the fictional demo shop only.
  useEffect(() => {
    if (!FIREBASE_CONFIGURED) return;
    const { auth } = getFirebase();
    const off = onAuthStateChanged(auth, async (user) => {
      stopListening();
      const ticket = generation.current;
      const current = () => generation.current === ticket && auth.currentUser?.uid === user?.uid;
      if (!user) {
        if (modeRef.current !== 'demo') { clearAll(); setMode('signedOut'); setUid(null); }
        return;
      }
      clearAll();
      setMode('live'); setUid(user.uid); setSync('connecting'); setTab('voice');
      try {
        await repo.ensureMerchantProfile(user.uid, user.displayName ?? '');
      } catch (e) {
        if (!current()) return;
        setSync('error'); setSyncError((e as Error).message);
      }
      if (!current()) return;
      const track = (m: repo.SyncMeta) => setSync(m.pending ? 'saving' : m.fromCache ? 'offline' : 'live');
      unsub.current = repo.subscribeAll(user.uid, {
        profile: (p, m) => { if (!current()) return; setProfile(p); track(m); },
        products: (r, m) => { if (!current()) return; setProducts(r); track(m); },
        orders: (r, m) => { if (!current()) return; setOrders(r); track(m); },
        ledger: (r, m) => { if (!current()) return; setLedger(r); track(m); },
        error: (e) => { if (!current()) return; setSync('error'); setSyncError(e.message); },
      });
    });
    return () => { off(); stopListening(); };
  }, [clearAll, stopListening]);

  const startGuestDemo = useCallback(() => {
    stopListening(); clearAll();
    setProfile(demoProfile()); setProducts(demoProducts()); setOrders(demoOrders()); setLedger(demoLedger());
    setMode('demo'); setUid(null); setSync('demo'); setTab('voice');
  }, [clearAll, stopListening]);

  const signOut = useCallback(async () => {
    stopListening();
    if (modeRef.current === 'live' && FIREBASE_CONFIGURED) { try { await fbSignOut(getFirebase().auth); } catch { /* listener clears state */ } }
    clearAll(); setMode('signedOut'); setUid(null);
  }, [clearAll, stopListening]);

  /** Run a live write; surface failures instead of silently losing them. */
  const live = useCallback(async (p: Promise<unknown>) => {
    try { await p; setSyncError(null); } catch (e) { setSync('error'); setSyncError((e as Error).message); throw e; }
  }, []);
  const isLive = mode === 'live' && uid;

  const addProduct = useCallback(async (p: repo.NewProduct) => {
    if (isLive) return live(repo.createProduct(uid!, p, products.length + 1));
    setProducts((prev) => [{ ...p, id: `prod_${uid8()}`, skuCode: `VF-NEW-${String(prev.length + 1).padStart(3, '0')}` }, ...prev]);
  }, [isLive, uid, products.length, live]);

  const setStockTo = useCallback((id: string, qty: number) => {
    const next = Math.max(0, Math.round(qty));
    if (isLive) { live(repo.setProductStock(uid!, id, next)).catch(() => {}); return; }
    setProducts((prev) => prev.map((p) => (p.id === id ? { ...p, stockQty: next } : p)));
  }, [isLive, uid, live]);

  const updateStock = useCallback((id: string, delta: number) => {
    if (isLive) { live(repo.adjustProductStock(uid!, id, delta)).catch(() => {}); return; }
    setProducts((rows) => rows.map((p) => p.id === id ? { ...p, stockQty: Math.max(0, p.stockQty + delta) } : p));
  }, [isLive, uid, live]);

  const recordSale = useCallback(async (s: SaleInput): Promise<LedgerEntry> => {
    const [, gst] = splitInclusiveGst(s.amountInr, s.gstRatePercent);
    const entry: NewEntry = {
      entryType: s.paymentMode === 'UDHAAR' ? 'UDHAAR_GIVEN' : 'SALE', partyName: s.partyName || 'Walk-in customer', description: s.description,
      amountInr: s.amountInr, gstAmountInr: s.paymentMode === 'UDHAAR' ? 0 : gst, hsnCode: s.hsnCode, paymentMode: s.paymentMode,
      settled: s.paymentMode !== 'UDHAAR', invoiceNumber: s.paymentMode === 'UDHAAR' ? undefined : s.postingId ? invoiceNumberForPosting(s.postingId) : invoiceNo(),
    };
    const prod = s.productId ? products.find((p) => p.id === s.productId) : undefined;
    const stock = s.productId ? [{ productId: s.productId, delta: -(s.quantity ?? 1) }] : [];
    if (isLive) {
      await live(repo.createLedgerWithStock(uid!, entry, stock, s.postingId));
    } else {
      setLedger((prev) => [{ ...entry, id: `led_${uid8()}`, createdAtMs: Date.now() }, ...prev]);
      if (prod) setProducts((prev) => prev.map((p) => (p.id === prod.id ? { ...p, stockQty: Math.max(0, p.stockQty - (s.quantity ?? 1)) } : p)));
    }
    return { ...entry, id: `local_${uid8()}`, createdAtMs: Date.now() };
  }, [isLive, uid, products, live]);

  const recordPurchase = useCallback(async (p: PurchaseInput) => {
    const entry: NewEntry = {
      entryType: 'PURCHASE', partyName: p.supplierName || 'Supplier', description: p.description, amountInr: p.totalInr,
      gstAmountInr: p.itcInr, paymentMode: 'BANK', settled: true, invoiceNumber: p.invoiceNumber,
    };
    if (isLive) return live(repo.createLedgerWithStock(uid!, entry, p.stock.map((s) => ({ productId: s.productId, delta: s.qty })), p.postingId));
    const stock = p.stock.map((s) => ({ productId: s.productId, stockQty: (products.find((x) => x.id === s.productId)?.stockQty ?? 0) + s.qty }));
    setLedger((prev) => [{ ...entry, id: `led_${uid8()}`, createdAtMs: Date.now() }, ...prev]);
    setProducts((prev) => prev.map((x) => { const s = stock.find((y) => y.productId === x.id); return s ? { ...x, stockQty: s.stockQty } : x; }));
  }, [isLive, uid, products, live]);

  const settleUdhaar = useCallback((id: string) => {
    if (isLive) { live(repo.settleLedger(uid!, id)).catch(() => {}); return; }
    setLedger((prev) => prev.map((l) => (l.id === id ? { ...l, settled: true } : l)));
  }, [isLive, uid, live]);

  const changeOrder = useCallback((id: string, status: OrderStatus, extra: ReturnType<typeof PICKUP> | Record<string, never> = {}) => {
    if (isLive) { live(repo.setOrderStatus(uid!, id, status, extra)).catch(() => {}); return; }
    setOrders((prev) => prev.map((o) => (o.id === id ? { ...o, status, ...extra } : o)));
  }, [isLive, uid, live]);

  const advanceOrder = useCallback((id: string) => {
    const o = orders.find((x) => x.id === id);
    const next = o && NEXT[o.status];
    if (o && next) changeOrder(id, next, next === 'PICKUP_SCHEDULED' ? PICKUP() : {});
  }, [orders, changeOrder]);

  const cancelOrder = useCallback((id: string) => {
    const o = orders.find((x) => x.id === id);
    if (o && (o.status === 'NEW' || o.status === 'PICKUP_SCHEDULED')) changeOrder(id, 'CANCELLED');
  }, [orders, changeOrder]);

  const saveProfile = useCallback(async (p: repo.ProfileEdit) => {
    if (isLive) return live(repo.updateMerchantProfile(uid!, p));
    setProfile((cur) => (cur ? { ...cur, ...p, preferredDialect: p.preferredDialect as MerchantProfile['preferredDialect'] } : cur));
  }, [isLive, uid, live]);

  const draftIds = useRef(new WeakMap<PendingDraft, string>());
  const apply = useCallback((d: PendingDraft): string => {
    let postingId = draftIds.current.get(d);
    if (uid && !postingId && ["ADD_SALE", "ADD_UDHAAR", "ADD_EXPENSE"].includes(d.action)) {
      postingId = repo.newPostingId(uid); draftIds.current.set(d, postingId);
    }
    switch (d.action) {
      case 'ADD_PRODUCT':
        addProduct({
          nameEnglish: d.productName ?? 'New Product', nameRegional: d.productName ?? 'New Product', category: d.category ?? 'General',
          priceInr: d.priceInr ?? 0, stockQty: d.stockQty ?? 0, unit: d.unit ?? 'piece', variants: [], hsnCode: d.hsnCode ?? '9999',
          gstRatePercent: d.gstRatePercent ?? 5, seoDescriptionEn: d.productName ?? '', seoDescriptionRegional: d.productName ?? '',
          ondcPublished: true, whatsappPublished: true,
        }).catch(() => {});
        return `Added ${d.productName} to catalog`;
      case 'UPDATE_STOCK': {
        const cur = products.find((p) => p.id === d.productId);
        if (cur && d.absoluteStock != null) setStockTo(cur.id, d.absoluteStock);
        else if (cur) updateStock(cur.id, d.stockDelta ?? 0);
        return `Stock updated for ${d.productName}`;
      }
      case 'ADD_SALE':
        recordSale({
          postingId, partyName: d.partyName ?? '', description: `${d.quantity ?? 1}x ${d.productName || 'items'}`, amountInr: d.amountInr ?? 0,
          gstRatePercent: d.gstRatePercent ?? 5, hsnCode: d.hsnCode, paymentMode: ledgerMode(d.paymentMode), productId: d.productId, quantity: d.quantity,
        }).catch(() => {});
        return `Sale of ₹${d.amountInr} recorded`;
      case 'ADD_UDHAAR':
        recordSale({ postingId, partyName: d.partyName ?? '', description: d.description ?? 'Udhaar', amountInr: d.amountInr ?? 0, gstRatePercent: 0, paymentMode: 'UDHAAR' }).catch(() => {});
        return `Udhaar added for ${d.partyName}`;
      case 'SETTLE_UDHAAR':
        if (d.ledgerId) settleUdhaar(d.ledgerId);
        return `${d.partyName}'s udhaar settled`;
      case 'ADD_EXPENSE': {
        const e: NewEntry = { entryType: 'EXPENSE', partyName: 'Shop expense', description: d.description ?? 'Expense', amountInr: d.amountInr ?? 0, gstAmountInr: 0, paymentMode: 'UPI', settled: true };
        if (isLive) live(repo.createLedgerEntry(uid!, e, postingId)).catch(() => {});
        else setLedger((prev) => [{ ...e, id: `led_${uid8()}`, createdAtMs: Date.now() }, ...prev]);
        return 'Expense logged';
      }
      case 'ADVANCE_ORDER':
        if (d.orderId) changeOrder(d.orderId, 'PICKUP_SCHEDULED', PICKUP());
        return 'Pickup booked for tomorrow 10:00 AM';
      default:
        return '';
    }
  }, [addProduct, products, setStockTo, updateStock, recordSale, settleUdhaar, changeOrder, isLive, uid, live]);

  const submitCommand = useCallback((text: string): AgentOutcome => {
    const out = processTurn(text, { products, orders, ledger, pending });
    setTurns((t) => [...t, { id: seq++, from: 'merchant', text }, { id: seq++, from: 'assistant', text: out.reply }]);
    if (out.execute) {
      const receipt = apply(out.execute);
      setReceipt(isLive ? 'Submitted. Check sync status before relying on this entry.' : receipt);
      setPending(null);
    }
    else setPending(out.pending ?? null);
    if (out.tab) setTab(out.tab);
    return out;
  }, [products, orders, ledger, pending, apply, isLive]);

  const value = useMemo<Store>(() => ({
    mode, uid, signedIn: mode !== 'signedOut', sync, syncError, profile, products, orders, ledger, pending, turns, lastReceipt, tab, setTab,
    startGuestDemo, signOut, submitCommand, updateStock, advanceOrder, cancelOrder, settleUdhaar, addProduct, recordSale, recordPurchase, saveProfile,
  }), [mode, uid, sync, syncError, profile, products, orders, ledger, pending, turns, lastReceipt, tab, startGuestDemo, signOut, submitCommand,
    updateStock, advanceOrder, cancelOrder, settleUdhaar, addProduct, recordSale, recordPurchase, saveProfile]);

  return <Ctx.Provider value={value}>{children}</Ctx.Provider>;
}

type NewEntry = repo.NewLedger;
