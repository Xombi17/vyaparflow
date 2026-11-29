// Unit-aware inventory maths. Quantities in different units are NEVER added together:
// 34 pieces + 26 metres is not "60 pieces". Money (price x quantity) is the only thing summed across items.

export const DEFAULT_LOW_STOCK_AT = 5;

export type StockItem = {
  priceInr: number;
  stockQty: number;
  unit: string;
  /** Per-product threshold (Android Product.lowStockThreshold). Falls back to DEFAULT_LOW_STOCK_AT. */
  lowStockThreshold?: number;
};

const UNIT_ALIASES: Record<string, string> = {
  pc: "piece", pcs: "piece", piece: "piece", pieces: "piece",
  kg: "kg", kgs: "kg", kilo: "kg", kilos: "kg", kilogram: "kg", kilograms: "kg",
  g: "g", gm: "g", gram: "g", grams: "g",
  l: "litre", ltr: "litre", liter: "litre", liters: "litre", litre: "litre", litres: "litre",
  m: "meter", meter: "meter", meters: "meter", metre: "meter", metres: "meter",
  pkt: "packet", pkts: "packet", pack: "packet", packs: "packet", packet: "packet", packets: "packet",
  dozen: "dozen", dz: "dozen",
};

/** Normalises spellings ("Kg", "kilos", "pcs") so the same unit always groups together. Unknown units are kept as typed. */
export function canonicalUnit(raw: string): string {
  const k = raw.trim().toLowerCase().replace(/\.$/, "");
  return UNIT_ALIASES[k] ?? (k || "piece");
}

export function isLowStock(i: Pick<StockItem, "stockQty" | "lowStockThreshold">, fallback = DEFAULT_LOW_STOCK_AT): boolean {
  return i.stockQty <= Math.max(0, i.lowStockThreshold ?? fallback);
}

export type UnitTotal = { unit: string; quantity: number; products: number };

export type InventorySummary = {
  /** Number of distinct products (rows), not a quantity. */
  distinct: number;
  lowStock: number;
  /** Quantity per unit, sorted by product count. Never merged across units. */
  byUnit: UnitTotal[];
  /** Estimated retail value: sum of price x quantity, each within its own unit. Not cost, not profit. */
  retailValueInr: number;
};

const money = (n: number) => Math.round(n * 100) / 100;

export function summarizeInventory(items: StockItem[], fallback = DEFAULT_LOW_STOCK_AT): InventorySummary {
  const units = new Map<string, UnitTotal>();
  let value = 0;
  let low = 0;
  for (const i of items) {
    const qty = Number.isFinite(i.stockQty) ? Math.max(0, i.stockQty) : 0;
    const price = Number.isFinite(i.priceInr) ? Math.max(0, i.priceInr) : 0;
    const unit = canonicalUnit(i.unit);
    const t = units.get(unit) ?? { unit, quantity: 0, products: 0 };
    t.quantity += qty;
    t.products += 1;
    units.set(unit, t);
    value += price * qty;
    if (isLowStock({ stockQty: qty, lowStockThreshold: i.lowStockThreshold }, fallback)) low += 1;
  }
  return {
    distinct: items.length,
    lowStock: low,
    byUnit: [...units.values()].sort((a, b) => b.products - a.products || a.unit.localeCompare(b.unit)),
    retailValueInr: money(value),
  };
}

/** Indian digit grouping with the rupee sign, e.g. 1234567 -> "₹12,34,567". */
export function formatInr(n: number): string {
  const v = Number.isFinite(n) ? n : 0;
  const hasPaise = Math.abs(v % 1) > 0.0049;
  return "₹" + v.toLocaleString("en-IN", { minimumFractionDigits: hasPaise ? 2 : 0, maximumFractionDigits: 2 });
}

export type PriceCheck = { ok: true; value: number } | { ok: false; reason: "empty" | "invalid" | "negative" | "too_large" };
export type QtyCheck = { ok: true; value: number } | { ok: false; reason: "empty" | "invalid" | "negative" | "not_whole" | "too_large" };

/** Prices may carry paise. Rules cap at 10,000,000. */
export function checkPrice(raw: string): PriceCheck {
  const s = raw.trim().replace(/,/g, "");
  if (!s) return { ok: false, reason: "empty" };
  if (!/^-?\d+(\.\d{1,2})?$/.test(s)) return { ok: false, reason: "invalid" };
  const v = Number(s);
  if (v < 0) return { ok: false, reason: "negative" };
  if (v > 10_000_000) return { ok: false, reason: "too_large" };
  return { ok: true, value: v };
}

/** The Firestore rules require `stockQty is int`, so stock is whole numbers only (a 2.5 kg pack is stored as 2500 g or 5 x 500 g). */
export function checkQuantity(raw: string): QtyCheck {
  const s = raw.trim();
  if (!s) return { ok: false, reason: "empty" };
  if (!/^-?\d+(\.\d+)?$/.test(s)) return { ok: false, reason: "invalid" };
  const v = Number(s);
  if (v < 0) return { ok: false, reason: "negative" };
  if (!Number.isInteger(v)) return { ok: false, reason: "not_whole" };
  if (v > 1_000_000) return { ok: false, reason: "too_large" };
  return { ok: true, value: v };
}

/** Normalised key for duplicate detection: case, spacing and punctuation insensitive. */
export function nameKey(name: string): string {
  return name.toLowerCase().normalize("NFKC").replace(/[^\p{L}\p{N}]+/gu, " ").trim();
}

export function findDuplicate<T extends { id: string; nameEnglish: string }>(name: string, items: T[], ignoreId?: string): T | undefined {
  const k = nameKey(name);
  return k ? items.find((i) => i.id !== ignoreId && nameKey(i.nameEnglish) === k) : undefined;
}
