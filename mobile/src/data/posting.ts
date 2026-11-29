import { collection, doc, runTransaction, serverTimestamp, type Firestore, type DocumentData } from 'firebase/firestore';

export const postingId = (db: Firestore, uid: string) => doc(collection(db, 'users', uid, 'ledger')).id;

export const invoiceNumberForPosting = (id: string) => id.slice(0, 16);

// Keep id across retries of the same reviewed draft. Fail offline rather than confirm a payment not recorded.
export async function postLedger(db: Firestore, uid: string, id: string, data: DocumentData, stock: { productId: string; delta: number }[]) {
  const ref = doc(db, 'users', uid, 'ledger', id);
  const deltas = new Map<string, number>();
  for (const { productId, delta } of stock) {
    if (!Number.isSafeInteger(delta)) throw new Error('Invalid stock adjustment');
    deltas.set(productId, (deltas.get(productId) ?? 0) + delta);
  }
  if (deltas.size > 100) throw new Error('Too many stock items in one posting');
  const movements = JSON.stringify([...deltas].sort(([a], [b]) => a < b ? -1 : a === b ? 0 : 1));
  const payload = { ...data, movements };
  await runTransaction(db, async tx => {
    const existing = (await tx.get(ref)).data();
    if (existing) {
      if (!Object.entries(payload).every(([key, value]) => existing[key] === value)) throw new Error('Posting already recorded with different details');
      return;
    }
    const updates = await Promise.all([...deltas].map(async ([key, delta]) => {
      const item = doc(db, 'users', uid, 'products', key);
      const before = (await tx.get(item)).data()?.stockQty;
      const qty = before + delta;
      if (!Number.isSafeInteger(before) || !Number.isSafeInteger(qty) || qty < 0 || qty > 1000000) throw new Error('Invalid resulting stock');
      return { item, qty };
    }));
    for (const { item, qty } of updates) tx.update(item, {stockQty: qty, updatedAt: serverTimestamp()});
    tx.set(ref, { ...payload, createdAt: serverTimestamp(), updatedAt: serverTimestamp() });
  }, {maxAttempts: 5});
  return id;
}
