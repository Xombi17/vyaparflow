// Firestore access mirroring android VyaparRepository.kt: same named database, same paths
// users/{uid}[/products|orders|ledger], same field names, and only writes allowed by android/firestore.rules.
import {
  collection, doc, increment, runTransaction, limit, onSnapshot, orderBy, query, serverTimestamp, setDoc, updateDoc,
  type DocumentData, type Firestore, type QueryDocumentSnapshot, type Unsubscribe,
} from 'firebase/firestore';
import { postingId, postLedger } from './posting';
import { getFirebase } from './firebase';
import type { LedgerEntry, MerchantProfile, Order, OrderStatus, Product } from '../types';

const db = (): Firestore => getFirebase().db;
const userDoc = (uid: string) => doc(db(), 'users', uid);
const sub = (uid: string, name: 'products' | 'orders' | 'ledger') => collection(db(), 'users', uid, name);

const ms = (v: unknown): number => (v && typeof (v as { toMillis?: () => number }).toMillis === 'function' ? (v as { toMillis: () => number }).toMillis() : Date.now());

export interface SyncMeta { fromCache: boolean; pending: boolean }

export async function ensureMerchantProfile(uid: string, ownerName: string): Promise<void> {
  const ref = userDoc(uid);
  const owner = (ownerName.trim() || 'Bharat Merchant').slice(0, 80);
  await runTransaction(db(), async (tx) => {
    if ((await tx.get(ref)).exists()) return;
    tx.set(ref, {
      userId: uid,
      shopName: `${owner.split(' ')[0]}'s Vyapar Store`.slice(0, 80),
      ownerName: owner,
      city: 'Pune, Maharashtra',
      businessCategory: 'Handloom & Apparel',
      preferredDialect: 'hi-IN',
      ondcSellerEnabled: true,
      whatsappCatalogEnabled: true,
      onboardingCompleted: false,
      walkthroughCompleted: false,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  });
}

const toProfile = (id: string, d: DocumentData): MerchantProfile => ({
  id, shopName: d.shopName ?? 'My Vyapar Store', ownerName: d.ownerName ?? 'Merchant', gstin: d.gstin ?? '',
  udyamNumber: d.udyamNumber ?? '', city: d.city ?? '', businessCategory: d.businessCategory ?? '',
  preferredDialect: d.preferredDialect ?? 'hi-IN', upiId: d.upiId ?? '', onboardingCompleted: Boolean(d.onboardingCompleted),
});

const toProduct = (s: QueryDocumentSnapshot): Product => {
  const d = s.data();
  return {
    id: s.id, skuCode: d.skuCode ?? '', nameEnglish: d.nameEnglish ?? '', nameRegional: d.nameRegional ?? d.nameEnglish ?? '',
    category: d.category ?? 'General', priceInr: Number(d.priceInr ?? 0), stockQty: Number(d.stockQty ?? 0), lowStockThreshold: d.lowStockThreshold != null ? Number(d.lowStockThreshold) : undefined, unit: d.unit ?? 'piece',
    variants: d.variants ?? [], hsnCode: d.hsnCode ?? '9999', gstRatePercent: Number(d.gstRatePercent ?? 5),
    seoDescriptionEn: d.seoDescriptionEn ?? '', seoDescriptionRegional: d.seoDescriptionRegional ?? '',
    photoThumbnailBase64: d.photoThumbnailBase64 ?? null, ondcPublished: Boolean(d.ondcPublished), whatsappPublished: Boolean(d.whatsappPublished),
  };
};

const toOrder = (s: QueryDocumentSnapshot): Order => {
  const d = s.data();
  return {
    id: s.id, orderNumber: d.orderNumber ?? s.id, buyerName: d.buyerName ?? '', buyerCity: d.buyerCity ?? '', channel: d.channel ?? 'ONDC',
    productName: d.productName ?? '', hsnCode: d.hsnCode ?? '9999', gstRatePercent: Number(d.gstRatePercent ?? 5), quantity: Number(d.quantity ?? 1),
    unitPriceInr: Number(d.unitPriceInr ?? 0), taxableAmountInr: Number(d.taxableAmountInr ?? 0), gstAmountInr: Number(d.gstAmountInr ?? 0),
    totalAmountInr: Number(d.totalAmountInr ?? 0), paymentMode: d.paymentMode ?? 'UPI_PAID', upiRef: d.upiRef ?? undefined,
    status: d.status ?? 'NEW', courierPartner: d.courierPartner ?? undefined, pickupSlot: d.pickupSlot ?? undefined, trackingId: d.trackingId ?? undefined,
  };
};

const toLedger = (s: QueryDocumentSnapshot): LedgerEntry => {
  const d = s.data();
  return {
    id: s.id, entryType: d.entryType ?? 'SALE', partyName: d.partyName ?? '', description: d.description ?? '', amountInr: Number(d.amountInr ?? 0),
    gstAmountInr: Number(d.gstAmountInr ?? 0), hsnCode: d.hsnCode ?? undefined, paymentMode: d.paymentMode ?? 'UPI', settled: Boolean(d.settled),
    invoiceNumber: d.invoiceNumber ?? undefined, createdAtMs: ms(d.createdAt),
  };
};

export interface Listeners {
  profile: (p: MerchantProfile | null, m: SyncMeta) => void;
  products: (rows: Product[], m: SyncMeta) => void;
  orders: (rows: Order[], m: SyncMeta) => void;
  ledger: (rows: LedgerEntry[], m: SyncMeta) => void;
  error: (e: Error) => void;
}

/** Live snapshot listeners, same bounded queries as the web dashboard. Returns one unsubscribe. */
export function subscribeAll(uid: string, l: Listeners): Unsubscribe {
  const options = { includeMetadataChanges: true };
  const meta = (m: { fromCache: boolean; hasPendingWrites: boolean }): SyncMeta => ({ fromCache: m.fromCache, pending: m.hasPendingWrites });
  const recent = (n: 'products' | 'orders' | 'ledger', max: number) => query(sub(uid, n), orderBy('createdAt', 'desc'), limit(max));
  const offs = [
    onSnapshot(userDoc(uid), options, (s) => l.profile(s.exists() ? toProfile(s.id, s.data()) : null, meta(s.metadata)), l.error),
    onSnapshot(recent('products', 200), options, (s) => l.products(s.docs.map(toProduct), meta(s.metadata)), l.error),
    onSnapshot(recent('orders', 100), options, (s) => l.orders(s.docs.map(toOrder), meta(s.metadata)), l.error),
    onSnapshot(recent('ledger', 200), options, (s) => l.ledger(s.docs.map(toLedger), meta(s.metadata)), l.error),
  ];
  return () => offs.forEach((o) => o());
}

export interface ProfileEdit {
  shopName: string; ownerName: string; city: string; businessCategory: string; gstin: string; udyamNumber: string;
  upiId: string; preferredDialect: string;
}

export async function updateMerchantProfile(uid: string, p: ProfileEdit) {
  await updateDoc(userDoc(uid), {
    shopName: p.shopName.trim().slice(0, 80) || 'My Vyapar Store',
    ownerName: p.ownerName.trim().slice(0, 80) || 'Merchant',
    city: p.city.trim().slice(0, 60) || 'India',
    businessCategory: p.businessCategory.trim().slice(0, 60),
    preferredDialect: ['hi-IN', 'mr-IN', 'ta-IN', 'en-IN'].includes(p.preferredDialect) ? p.preferredDialect : 'hi-IN',
    gstin: p.gstin.trim().toUpperCase().slice(0, 20),
    udyamNumber: p.udyamNumber.trim().toUpperCase().slice(0, 32),
    upiId: p.upiId.trim().slice(0, 64),
    onboardingCompleted: true,
    updatedAt: serverTimestamp(),
  });
}

export type NewProduct = Omit<Product, 'id' | 'skuCode'>;

export async function createProduct(uid: string, p: NewProduct, skuSeq: number): Promise<string> {
  const ref = doc(sub(uid, 'products'));
  const payload: DocumentData = {
    userId: uid,
    skuCode: `VF-${(p.category.slice(0, 3) || 'GEN').toUpperCase()}-${String(100 + skuSeq).slice(-3)}${ref.id.slice(0, 2).toUpperCase()}`.slice(0, 40),
    nameEnglish: p.nameEnglish.slice(0, 120) || 'New Product',
    nameRegional: (p.nameRegional || p.nameEnglish).slice(0, 120) || 'New Product',
    category: p.category.slice(0, 50) || 'General',
    priceInr: Math.max(0, p.priceInr),
    stockQty: Math.max(0, Math.round(p.stockQty)),
    unit: p.unit.slice(0, 24) || 'piece',
    variants: p.variants.slice(0, 12).map((v) => v.slice(0, 40)),
    hsnCode: p.hsnCode,
    gstRatePercent: p.gstRatePercent,
    seoDescriptionEn: (p.seoDescriptionEn || p.nameEnglish).slice(0, 600),
    seoDescriptionRegional: (p.seoDescriptionRegional || p.seoDescriptionEn || p.nameEnglish).slice(0, 600),
    ondcPublished: p.ondcPublished,
    whatsappPublished: p.whatsappPublished,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };
  if (p.photoThumbnailBase64 && p.photoThumbnailBase64.length <= 120000) payload.photoThumbnailBase64 = p.photoThumbnailBase64;
  await setDoc(ref, payload);
  return ref.id;
}

export const setProductStock = (uid: string, productId: string, stockQty: number) =>
  updateDoc(doc(sub(uid, 'products'), productId), { stockQty: Math.max(0, Math.round(stockQty)), updatedAt: serverTimestamp() });

export function adjustProductStock(uid: string, productId: string, delta: number) {
  if (!Number.isSafeInteger(delta)) throw new Error('Invalid stock adjustment');
  return updateDoc(doc(sub(uid, 'products'), productId), { stockQty: increment(delta), updatedAt: serverTimestamp() });
}

export interface NewLedger {
  entryType: LedgerEntry['entryType']; partyName: string; description: string; amountInr: number; gstAmountInr: number;
  hsnCode?: string; paymentMode: 'UPI' | 'CASH' | 'UDHAAR' | 'BANK'; settled: boolean; invoiceNumber?: string;
}

function ledgerPayload(uid: string, e: NewLedger): DocumentData {
  const d: DocumentData = {
    userId: uid, entryType: e.entryType, partyName: (e.partyName || 'Walk-in customer').slice(0, 80),
    description: (e.description || e.entryType).slice(0, 240), amountInr: Math.max(0, e.amountInr), gstAmountInr: Math.max(0, e.gstAmountInr),
    paymentMode: e.paymentMode, settled: e.settled,
  };
  if (e.hsnCode) d.hsnCode = e.hsnCode.slice(0, 12);
  if (e.invoiceNumber) d.invoiceNumber = e.invoiceNumber.slice(0, 40);
  return d;
}

export const newPostingId = (uid: string) => postingId(db(), uid);
export async function createLedgerEntry(uid: string, e: NewLedger, id = newPostingId(uid)) {
  return createLedgerWithStock(uid, e, [], id);
}

export async function createLedgerWithStock(uid: string, e: NewLedger, stock: { productId: string; delta: number }[], id = newPostingId(uid)) {
  return postLedger(db(), uid, id, ledgerPayload(uid, e), stock);
}

export const settleLedger = (uid: string, entryId: string) =>
  updateDoc(doc(sub(uid, 'ledger'), entryId), { settled: true, updatedAt: serverTimestamp() });

export function setOrderStatus(uid: string, orderId: string, status: OrderStatus, extra: { courierPartner?: string; pickupSlot?: string; trackingId?: string } = {}) {
  return updateDoc(doc(sub(uid, 'orders'), orderId), { status, ...extra, updatedAt: serverTimestamp() });
}
