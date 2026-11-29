import type { LedgerRow } from "./khaata";

export type Period = 7 | 30 | 90;

export type ShopOrder = {
  id: string;
  orderNumber: string;
  buyerName: string;
  buyerCity: string;
  productName: string;
  channel: string;
  quantity: number;
  totalAmountInr: number;
  paymentMode: string;
  status: string;
  courierPartner: string;
  pickupSlot: string;
  trackingId: string;
  createdAtMs?: number;
};

export const ORDER_STATUSES = ["NEW", "PICKUP_SCHEDULED", "DISPATCHED", "DELIVERED", "CANCELLED"] as const;
export const CASH_TYPES = ["SALE", "PURCHASE", "EXPENSE"] as const;

const DAY = 86_400_000;
const IST_OFFSET = 19_800_000;
const paise = (amount: number) => Math.round(amount * 100);

export function summarizePeriod(ledger: LedgerRow[], days: Period, now: number) {
  const today = Math.floor((now + IST_OFFSET) / DAY) * DAY - IST_OFFSET;
  const start = today - (days - 1) * DAY;
  const end = today + DAY;
  const step = days === 90 ? 7 : days === 30 ? 3 : 1;
  const buckets = Array.from({ length: Math.ceil(days / step) }, (_, index) => ({
    start: start + index * step * DAY,
    end: Math.min(end, start + (index + 1) * step * DAY),
    sales: 0,
    spend: 0,
  }));
  const transactions: LedgerRow[] = [];
  const invoices: LedgerRow[] = [];
  let sales = 0, spend = 0, salesGst = 0, purchaseGst = 0, gstRecorded = 0;
  for (const row of ledger) {
    const at = row.createdAtMs;
    if (at === undefined || !Number.isFinite(at) || at < start || at >= end) continue;
    const bucket = buckets[Math.floor((at - start) / (step * DAY))];
    const amount = paise(row.amountInr);
    if (row.entryType === "SALE") {
      sales += amount;
      bucket.sales += amount;
      if (row.gstAmountInr !== undefined) {
        salesGst += paise(row.gstAmountInr);
        gstRecorded++;
      }
      invoices.push(row);
    } else if (row.entryType === "PURCHASE" || row.entryType === "EXPENSE") {
      spend += amount;
      bucket.spend += amount;
      if (row.entryType === "PURCHASE") purchaseGst += paise(row.gstAmountInr ?? 0);
    } else continue;
    transactions.push(row);
  }

  return {
    start, end, transactions, invoices, gstRecorded,
    sales: sales / 100, spend: spend / 100, salesGst: salesGst / 100, purchaseGst: purchaseGst / 100,
    buckets: buckets.map((b) => ({ ...b, sales: b.sales / 100, spend: b.spend / 100 })),
  };
}

export function reportCsv(rows: (string | number)[][]) {
  return "\uFEFF" + rows.map((row) => row.map((value) => {
    if (typeof value === "number") return String(value);
    const safe = /^[\s\uFEFF]*[=+\-@\t\r\n]/u.test(value) ? "'" + value : value;
    return '"' + safe.replaceAll('"', '""') + '"';
  }).join(",")).join("\r\n");
}
