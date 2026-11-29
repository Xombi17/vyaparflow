import type { ProfileInput } from "./api";
import type { Period } from "./dashboard";
import { checkQuantity, DEFAULT_LOW_STOCK_AT } from "./inventory";

export const REPORT_PERIODS = [7, 30, 90] as const;
export const SHOP_CATEGORIES = [
  "Handloom & Apparel", "Kirana & Grocery", "Handicrafts & Decor", "Footwear & Bags", "Electronics & Mobile", "General Retail",
];

export type ShopDetails = ProfileInput & { businessCategory: string; gstin: string; udyamNumber: string; upiId: string };
export type DashboardPrefs = { period: Period; lowStock: number; compact: boolean };
export const DEFAULT_PREFS: DashboardPrefs = { period: 7, lowStock: DEFAULT_LOW_STOCK_AT, compact: false };

export function checkStockThreshold(value: string) {
  const quantity = checkQuantity(value);
  return quantity.ok && quantity.value <= 100_000 ? quantity.value : undefined;
}

export function readDashboardPrefs(raw: string | null): DashboardPrefs {
  let parsed: Partial<DashboardPrefs> | null = null;
  try { parsed = raw ? JSON.parse(raw) : null; } catch {}
  return {
    period: parsed?.period && REPORT_PERIODS.includes(parsed.period) ? parsed.period : DEFAULT_PREFS.period,
    lowStock: typeof parsed?.lowStock === "number" ? checkStockThreshold(String(parsed.lowStock)) ?? DEFAULT_PREFS.lowStock : DEFAULT_PREFS.lowStock,
    compact: parsed?.compact === true,
  };
}

export function shopChanges(initial: ShopDetails, draft: ShopDetails) {
  const changes: Partial<ShopDetails> = {};
  const errors: (keyof ShopDetails)[] = [];
  const text = {
    shopName: [80, /\S/], ownerName: [80, /\S/], city: [60, /\S/], businessCategory: [60, /.*/],
    gstin: [20, /^(?:[0-9A-Z]{15})?$/], udyamNumber: [32, /^(?:UDYAM-[A-Z]{2}-\d{2}-\d{7})?$/],
    upiId: [64, /^(?:[a-z0-9._+-]+@[a-z0-9.-]+)?$/i],
  } as const;
  for (const key of Object.keys(text) as (keyof typeof text)[]) {
    if (initial[key] === draft[key]) continue;
    const trimmed = draft[key].trim();
    const value = key === "gstin" || key === "udyamNumber" ? trimmed.toUpperCase() : trimmed;
    if (value === initial[key]) continue;
    const [max, pattern] = text[key];
    if (value.length > max || !pattern.test(value)) errors.push(key);
    else changes[key] = value;
  }
  if (initial.preferredDialect !== draft.preferredDialect) {
    if (["en-IN", "hi-IN", "mr-IN", "ta-IN"].includes(draft.preferredDialect)) changes.preferredDialect = draft.preferredDialect;
    else errors.push("preferredDialect");
  }
  return { changes, errors };
}
