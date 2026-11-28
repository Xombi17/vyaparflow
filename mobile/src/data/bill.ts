// Supplier bill model + offline parser (port of android OnDeviceVyaparAgent.parseOfflineSupplierBill).
import { normalizeGstRate, round2, splitInclusiveGst } from './gst';
import { extractPrice } from './agent';

export interface BillItem { name: string; quantity: number; unitCostInr: number; hsnCode: string; gstRatePercent: number }
export interface BillDraft {
  supplierName: string; invoiceNumber: string; items: BillItem[]; notes: string; source: 'cloud' | 'offline';
}

export const lineTotal = (i: BillItem) => round2(i.quantity * i.unitCostInr);
export const billTotal = (b: BillDraft) => round2(b.items.reduce((s, i) => s + lineTotal(i), 0));
/** Input tax credit: GST contained in each GST-inclusive line total. */
export const billItc = (b: BillDraft) => round2(b.items.reduce((s, i) => s + splitInclusiveGst(lineTotal(i), i.gstRatePercent)[1], 0));

const RULES: [string[], string, number, number][] = [
  [['kurta', 'kurti', 'shirt', 'dress', 'lehenga'], '6205', 5, 12],
  [['saree', 'sari', 'silk', 'dupatta', 'shawl', 'handloom', 'fabric', 'cotton'], '5007', 5, 5],
  [['bedsheet', 'curtain', 'towel', 'blanket'], '6304', 5, 12],
  [['diya', 'brass', 'idol', 'terracotta', 'kulhad'], '8306', 12, 12],
  [['chappal', 'sandal', 'shoe', 'kolhapuri'], '6403', 12, 18],
  [['bag', 'tote', 'jute', 'wallet'], '4202', 18, 18],
  [['saffron', 'masala', 'spice', 'tea'], '0910', 5, 5],
  [['oil', 'ghee', 'rice', 'atta', 'dal', 'sugar'], '1508', 5, 5],
  [['charger', 'cable', 'earphone', 'bulb'], '8504', 18, 18],
];

function rule(lower: string) {
  const r = RULES.find(([k]) => k.some((w) => lower.includes(w)));
  return r ? { hsn: r[1], low: r[2], high: r[3] } : { hsn: '6205', low: 5, high: 12 };
}

/** Parse free text like "Supplier: Jaipur Looms; 12 x cotton kurta 480 rs; 10 brass diya set 360 rupaye". */
export function parseOfflineBill(notes: string): BillDraft {
  const raw = notes.trim();
  if (!raw) {
    return {
      supplierName: 'Jaipur Looms Wholesale Co.', invoiceNumber: `SUP-${Math.floor(1000 + Math.random() * 9000)}`, source: 'offline',
      items: [
        { name: 'Jaipur Handblock Cotton Kurta', quantity: 12, unitCostInr: 480, hsnCode: '6205', gstRatePercent: 5 },
        { name: 'Brass Diya Set (Pack of 4)', quantity: 10, unitCostInr: 360, hsnCode: '8306', gstRatePercent: 12 },
      ],
      notes: 'Sample bill (no text entered). Parsed on this phone. Check every line before saving.',
    };
  }
  let supplier = 'Wholesale Distributor';
  const items: BillItem[] = [];
  for (const line of raw.split(/\n|;|,/).map((l) => l.trim()).filter(Boolean)) {
    const lower = line.toLowerCase();
    if (lower.startsWith('supplier') || lower.startsWith('from ')) {
      supplier = line.replace(/^supplier\s*:?|^from\s+/i, '').trim() || supplier;
      continue;
    }
    const qty = Number(lower.match(/(\d+)\s*(?:x|pcs|pc|piece|pieces|sets?|pairs?|bottles?|kg)/)?.[1] ?? 10);
    const price = extractPrice(lower) ?? Number(lower.match(/(\d+(?:\.\d+)?)\s*$/)?.[1] ?? 450);
    const unit = price > 2500 && qty > 1 ? round2(price / qty) : price;
    const r = rule(lower);
    const name = line.replace(/\d[\d,.]*\s*(?:x|pcs|pc|piece|pieces|sets?|pairs?|bottles?|kg|rs|rupaye|rupees)?/gi, ' ').replace(/\s+/g, ' ').trim();
    items.push({
      name: name || 'Wholesale Stock Item', quantity: Math.min(500, Math.max(1, qty)), unitCostInr: Math.max(10, unit),
      hsnCode: r.hsn, gstRatePercent: normalizeGstRate(unit > 1000 ? r.high : r.low),
    });
  }
  return {
    supplierName: supplier, invoiceNumber: `SUP-${Math.floor(1000 + Math.random() * 9000)}`, source: 'offline',
    items: items.length ? items : [{ name: 'Wholesale Inventory Restock', quantity: 10, unitCostInr: 450, hsnCode: '6205', gstRatePercent: 5 }],
    notes: 'Parsed on this phone. Check every line before saving.',
  };
}

/** Find the catalog product a bill line most likely restocks (at least two shared words, or a one/two-word name). */
export function matchCatalog<T extends { id: string; nameEnglish: string }>(name: string, products: T[]): T | undefined {
  const lower = name.toLowerCase();
  let best: { p: T; score: number } | undefined;
  for (const p of products) {
    const words = p.nameEnglish.toLowerCase().split(/[^a-z0-9]+/).filter((w) => w.length > 2);
    const score = words.filter((w) => lower.includes(w)).length;
    if ((score >= 2 || (words.length <= 2 && score >= 1)) && (!best || score > best.score)) best = { p, score };
  }
  return best?.p;
}
