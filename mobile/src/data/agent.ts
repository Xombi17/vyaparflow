// Compact TypeScript port of android OnDeviceVyaparAgent: offline Hindi/Hinglish/Marathi/Tamil/English
// intent parsing with confirm-before-write. Runs entirely on the phone.
import type { LedgerEntry, Order, Product, TabKey } from '../types';
import { normalizeGstRate, splitInclusiveGst, formatInr } from './gst';
import { isLowStock } from './stock';

export type ActionType =
  | 'ADD_SALE' | 'ADD_UDHAAR' | 'SETTLE_UDHAAR' | 'ADD_EXPENSE' | 'ADD_PRODUCT' | 'UPDATE_STOCK'
  | 'ADVANCE_ORDER' | 'NAVIGATE_TAB' | 'BUSINESS_QUERY' | 'ASK_FOLLOWUP' | 'CANCELLED';

export interface PendingDraft {
  action: ActionType;
  productName?: string;
  productId?: string;
  priceInr?: number;
  stockQty?: number;
  stockDelta?: number;
  absoluteStock?: number;
  partyName?: string;
  amountInr?: number;
  quantity?: number;
  paymentMode?: string;
  description?: string;
  hsnCode?: string;
  gstRatePercent?: number;
  unit?: string;
  category?: string;
  orderId?: string;
  ledgerId?: string;
}

export interface AgentOutcome {
  reply: string;
  title: string;
  detail?: string;
  action: ActionType;
  /** Draft to be shown for confirmation. */
  pending?: PendingDraft;
  /** Draft that was confirmed and must now be applied. */
  execute?: PendingDraft;
  tab?: TabKey;
  latencyMs: number;
}

interface Ctx {
  products: Product[];
  orders: Order[];
  ledger: LedgerEntry[];
  pending: PendingDraft | null;
}

const AFFIRM = ['yes', 'yeah', 'yep', 'ok', 'okay', 'sure', 'confirm', 'go ahead', 'save', 'done', 'haan', 'han', 'ha', 'haanji', 'ji', 'theek hai', 'thik hai', 'kar do', 'kardo', 'pakka', 'bilkul', 'sahi', 'ho', 'hoy', 'barobar', 'aama', 'seri'];
const NEGATE = ['no', 'nope', 'cancel', 'stop', 'abort', 'nahi', 'nahin', 'mat karo', 'ruko', 'band karo', 'nako', 'illa', 'vendam'];

const HSN: { keys: string[]; category: string; hsn: string; low: number; high: number; unit: string }[] = [
  { keys: ['bangle', 'necklace', 'earring', 'jewellery', 'ring'], category: 'Jewellery & Accessories', hsn: '7117', low: 12, high: 12, unit: 'set' },
  { keys: ['kurta', 'kurti', 'shirt', 'dress', 'lehenga', 'salwar'], category: 'Handloom & Apparel', hsn: '6205', low: 5, high: 12, unit: 'piece' },
  { keys: ['saree', 'sari', 'paithani', 'banarasi', 'silk', 'dupatta', 'shawl', 'handloom'], category: 'Handloom & Apparel', hsn: '5007', low: 5, high: 5, unit: 'piece' },
  { keys: ['bedsheet', 'curtain', 'pillow', 'towel', 'blanket'], category: 'Home & Kitchen', hsn: '6304', low: 5, high: 12, unit: 'set' },
  { keys: ['diya', 'brass', 'idol', 'lamp', 'terracotta', 'kulhad', 'clay'], category: 'Handicrafts & Decor', hsn: '8306', low: 12, high: 12, unit: 'set' },
  { keys: ['chappal', 'sandal', 'shoe', 'kolhapuri', 'juti'], category: 'Footwear & Leather', hsn: '6403', low: 12, high: 18, unit: 'pair' },
  { keys: ['bag', 'tote', 'jute', 'purse', 'wallet'], category: 'Footwear & Leather', hsn: '4202', low: 18, high: 18, unit: 'piece' },
  { keys: ['saffron', 'kesar', 'masala', 'haldi', 'turmeric', 'jeera', 'tea', 'chai'], category: 'Spices & Organic', hsn: '0910', low: 5, high: 5, unit: 'pack' },
  { keys: ['oil', 'tel', 'ghee', 'rice', 'chawal', 'atta', 'dal', 'sugar', 'honey'], category: 'Kirana & Groceries', hsn: '1508', low: 5, high: 5, unit: 'bottle' },
  { keys: ['charger', 'cable', 'earphone', 'phone', 'speaker', 'bulb'], category: 'Electronics & Utility', hsn: '8504', low: 18, high: 18, unit: 'piece' },
];

const WORD_NUMBERS: Record<string, number> = {
  ek: 1, one: 1, do: 2, two: 2, teen: 3, three: 3, char: 4, chaar: 4, four: 4, panch: 5, paanch: 5, five: 5,
  chhe: 6, six: 6, saat: 7, seven: 7, aath: 8, eight: 8, nau: 9, nine: 9, das: 10, ten: 10,
  pandra: 15, bees: 20, twenty: 20, pachis: 25, tees: 30, thirty: 30, chalis: 40, pachas: 50, fifty: 50,
};
const MULTIPLIERS: Record<string, number> = { sau: 100, hundred: 100, hazaar: 1000, hazar: 1000, thousand: 1000 };

const has = (text: string, words: string[]) => words.some((w) => text.includes(w));
const isWord = (text: string, list: string[]) => {
  const t = text.trim();
  return list.some((w) => t === w || t.startsWith(w + ' '));
};

function spokenNumber(lower: string): number | undefined {
  const tokens = lower.split(/\s+/);
  for (let i = 0; i < tokens.length - 1; i++) {
    const base = WORD_NUMBERS[tokens[i]];
    const mult = MULTIPLIERS[tokens[i + 1]];
    if (base && mult) return base * mult;
  }
  return undefined;
}

export function extractPrice(lower: string): number | undefined {
  const patterns = [
    /(?:₹|rs\.?|inr|price|daam|kimmat|vilai|rate)\s*(\d+(?:,\d+)*(?:\.\d+)?)/,
    /(\d+(?:,\d+)*(?:\.\d+)?)\s*(?:rupaye|rupees|rupee|rupaya|rs\.?|roobai|inr)/,
  ];
  for (const p of patterns) {
    const m = lower.match(p);
    if (m) {
      const v = parseFloat(m[1].replace(/,/g, ''));
      if (v > 0) return v;
    }
  }
  return spokenNumber(lower);
}

function extractStock(lower: string): number | undefined {
  const ps = [
    /(\d+)\s*(?:pieces|piece|pcs|pc|units|unit|sets|set|pairs|pair|bottles|bottle|boxes|box|kg|kilo|stock|packs|pack)/,
    /(?:stock|qty|quantity|add|increase|badha|set)\s*(?:of|to|by|mein|me)?\s*(\d+)/,
  ];
  for (const p of ps) {
    const m = lower.match(p);
    if (m) return parseInt(m[1], 10);
  }
  return undefined;
}

function extractQty(lower: string): number {
  // First small number that is not a price ("2 cotton kurta", "3x diya"; not "1700 rupaye").
  const re = /(\d+)\s*(x\b)?\s*([a-z]+)?/g;
  let m: RegExpExecArray | null;
  while ((m = re.exec(lower))) {
    const n = parseInt(m[1], 10);
    const next = m[3] ?? '';
    if (/^(?:rupaye|rupees|rupee|rupaya|rs|inr|roobai)$/.test(next)) continue;
    if (lower[m.index - 1] === '₹') continue;
    if (n >= 1 && n <= 99) return n;
  }
  return 1;
}

function extractParty(raw: string): string {
  const m =
    raw.match(/\b(?:to|ko|from|se|sathi|kku)\s+([A-Z][\p{L}]+(?:\s+[A-Z][\p{L}]+)?)/u) ||
    raw.match(/^([A-Z][\p{L}]+(?:\s+[A-Z][\p{L}]+)?)\s+(?:ko|ne|se)\b/u);
  return m ? m[1].trim() : '';
}

function matchProduct(lower: string, products: Product[]): Product | undefined {
  let best: { p: Product; score: number } | undefined;
  for (const p of products) {
    const words = p.nameEnglish.toLowerCase().split(/[^a-z0-9]+/).filter((w) => w.length > 2);
    const score = words.filter((w) => lower.includes(w)).length;
    const enough = score >= 2 || (words.length <= 2 && score >= 1);
    if (enough && (!best || score > best.score)) best = { p, score };
  }
  return best?.p;
}

function titleCase(s: string) {
  return s.replace(/\b\w/g, (c) => c.toUpperCase()).trim();
}

function cleanTitle(raw: string): string {
  let t = raw
    .replace(/(?:₹|rs\.?)\s*\d[\d,]*/gi, ' ')
    .replace(/\d[\d,]*\s*(?:rupaye|rupees|rupee|rs|pieces|piece|pcs|sets|set|pairs|pair|stock|units?)/gi, ' ')
    .replace(/\b(?:add|new|product|catalog|catalogue|mein|me|ka|ki|ke|hai|ye|yeh|this|is|a|an|stock|price|in|at|for|with|and|aur|please|karo|kar|do)\b/gi, ' ')
    .replace(/\d+/g, ' ')
    .replace(/\s+/g, ' ');
  t = t.trim();
  return t ? titleCase(t) : 'New Product';
}

function classify(lower: string, price: number) {
  const rule = HSN.find((r) => has(lower, r.keys));
  if (!rule) return { category: 'General', hsn: '9999', gst: 5, unit: 'piece' };
  const gst = normalizeGstRate(price > 1000 ? rule.high : rule.low);
  return { category: rule.category, hsn: rule.hsn, gst, unit: rule.unit };
}

const done = (start: number, o: Omit<AgentOutcome, 'latencyMs'>): AgentOutcome => ({
  ...o,
  latencyMs: Math.max(1, Math.round(Date.now() - start)),
});

export function describeDraft(d: PendingDraft): string {
  switch (d.action) {
    case 'ADD_PRODUCT':
      return `Add "${d.productName}" at ${formatInr(d.priceInr ?? 0)}, ${d.stockQty ?? 0} ${d.unit ?? 'piece'} in stock (HSN ${d.hsnCode}, GST ${d.gstRatePercent}%).`;
    case 'UPDATE_STOCK':
      return d.absoluteStock != null
        ? `Set stock of "${d.productName}" to ${d.absoluteStock}.`
        : `Change stock of "${d.productName}" by ${d.stockDelta! >= 0 ? '+' : ''}${d.stockDelta}.`;
    case 'ADD_SALE':
      return `Record sale of ${d.quantity ?? 1} × ${d.productName || 'items'} to ${d.partyName || 'walk-in customer'} for ${formatInr(d.amountInr ?? 0)} via ${d.paymentMode}.`;
    case 'ADD_UDHAAR':
      return `Add udhaar of ${formatInr(d.amountInr ?? 0)} for ${d.partyName}.`;
    case 'SETTLE_UDHAAR':
      return `Mark ${d.partyName}'s udhaar of ${formatInr(d.amountInr ?? 0)} as settled.`;
    case 'ADD_EXPENSE':
      return `Log expense of ${formatInr(d.amountInr ?? 0)}${d.description ? ` for ${d.description}` : ''}.`;
    case 'ADVANCE_ORDER':
      return `Book pickup for order ${d.description}.`;
    default:
      return '';
  }
}

function businessQuery(lower: string, c: Ctx): { reply: string; title: string } {
  const sales = c.ledger.filter((l) => l.entryType === 'SALE');
  const revenue = sales.reduce((s, l) => s + l.amountInr, 0);
  const cost = c.ledger.filter((l) => l.entryType === 'PURCHASE' || l.entryType === 'EXPENSE').reduce((s, l) => s + l.amountInr, 0);
  const low = c.products.filter(isLowStock);
  const pending = c.ledger.filter((l) => l.entryType === 'UDHAAR_GIVEN' && !l.settled);
  const owed = pending.reduce((s, l) => s + l.amountInr, 0);
  if (has(lower, ['stock', 'khatam', 'sampat', 'low', 'running'])) {
    return {
      title: 'Low stock',
      reply: low.length
        ? `${low.length} items are running low: ${low.map((p) => `${p.nameEnglish} (${p.stockQty})`).join(', ')}.`
        : 'All items are comfortably in stock.',
    };
  }
  if (has(lower, ['udhaar', 'baaki', 'pending', 'owe', 'credit'])) {
    return {
      title: 'Pending udhaar',
      reply: pending.length
        ? `You are owed ${formatInr(owed)} by ${pending.map((l) => l.partyName).join(', ')}.`
        : 'No pending udhaar. Your khata is clean.',
    };
  }
  if (has(lower, ['profit', 'labh', 'labh', 'nafa', 'munafa'])) {
    return { title: 'Profit', reply: `Sales ${formatInr(revenue)}, costs ${formatInr(cost)}. Estimated profit ${formatInr(revenue - cost)}.` };
  }
  const newOrders = c.orders.filter((o) => o.status === 'NEW').length;
  return {
    title: 'Shop summary',
    reply: `Sales ${formatInr(revenue)}, ${newOrders} new orders, ${low.length} low-stock items and ${formatInr(owed)} udhaar pending.`,
  };
}

export function processTurn(transcript: string, c: Ctx): AgentOutcome {
  const start = Date.now();
  const raw = transcript
    .trim()
    .replace(/^(?:hey|hi|hello|ok|okay|namaste)\s+vyapar(?:flow)?[,.:\-\s]*/i, '');
  const lower = raw.toLowerCase();

  if (!raw) {
    return done(start, { action: 'ASK_FOLLOWUP', title: 'Listening', reply: 'I am listening. What can I do for your shop?' });
  }

  // Confirmation turn.
  if (c.pending) {
    if (isWord(lower, AFFIRM)) {
      return done(start, { action: c.pending.action, title: 'Confirmed', reply: 'Done.', execute: c.pending });
    }
    if (isWord(lower, NEGATE)) {
      return done(start, { action: 'CANCELLED', title: 'Cancelled', reply: 'Okay, cancelled. Nothing was saved.' });
    }
    // Allow an inline correction of price / stock.
    const price = extractPrice(lower);
    const stock = extractStock(lower);
    if (c.pending.action === 'ADD_PRODUCT' && (price || stock != null)) {
      const next = { ...c.pending, priceInr: price ?? c.pending.priceInr, stockQty: stock ?? c.pending.stockQty };
      return done(start, { action: 'ADD_PRODUCT', title: 'Updated draft', reply: `Updated. ${describeDraft(next)} Say yes to confirm.`, pending: next });
    }
    return done(start, { action: 'ASK_FOLLOWUP', title: 'Please confirm', reply: 'Say yes to confirm or no to cancel.', pending: c.pending });
  }

  // Navigation and tools.
  const nav: [string[], TabKey, string][] = [
    [['catalog', 'inventory', 'products', 'stock dikhao'], 'catalog', 'Catalog'],
    [['orders', 'order dikhao', 'pickup list'], 'orders', 'Orders'],
    [['khata', 'ledger', 'gst', 'hisaab', 'hisab'], 'khata', 'Khata & GST'],
  ];
  if (has(lower, ['open', 'show', 'dikhao', 'kholo', 'go to', 'jao']) || lower.split(' ').length <= 2) {
    for (const [keys, tab, label] of nav) {
      if (has(lower, keys) && !has(lower, ['add', 'becha', 'sold', 'sale'])) {
        return done(start, { action: 'NAVIGATE_TAB', title: `Opened ${label}`, reply: `Opening ${label}.`, tab });
      }
    }
  }

  // Order pickup.
  if (has(lower, ['pickup', 'courier', 'dispatch', 'ship'])) {
    const target = c.orders.find((o) => o.status === 'NEW');
    if (!target) return done(start, { action: 'ASK_FOLLOWUP', title: 'No new orders', reply: 'There are no new orders waiting for pickup.' });
    const d: PendingDraft = { action: 'ADVANCE_ORDER', orderId: target.id, description: `${target.orderNumber} for ${target.buyerName}` };
    return done(start, { action: 'ADVANCE_ORDER', title: 'Book pickup', reply: `${describeDraft(d)} Say yes to confirm.`, pending: d });
  }

  // Settle udhaar.
  if (has(lower, ['settle', 'paid', 'chuka', 'wapas', 'returned', 'clear']) && has(lower, ['udhaar', 'khata', 'paid', 'diya', 'chuka'])) {
    const open = c.ledger.filter((l) => l.entryType === 'UDHAAR_GIVEN' && !l.settled);
    const hit = open.find((l) => l.partyName.toLowerCase().split(/\s+/).some((w) => w.length > 2 && lower.includes(w)));
    if (hit) {
      const d: PendingDraft = { action: 'SETTLE_UDHAAR', ledgerId: hit.id, partyName: hit.partyName, amountInr: hit.amountInr };
      return done(start, { action: 'SETTLE_UDHAAR', title: 'Settle udhaar', reply: `${describeDraft(d)} Say yes to confirm.`, pending: d });
    }
    return done(start, { action: 'ASK_FOLLOWUP', title: 'Who paid?', reply: `Whose udhaar is settled? Pending: ${open.map((l) => l.partyName).join(', ') || 'none'}.` });
  }

  // Udhaar given.
  if (has(lower, ['udhaar', 'udhar', 'credit pe', 'baaki'])) {
    const amount = extractPrice(lower);
    const party = extractParty(raw);
    if (amount && party) {
      const d: PendingDraft = { action: 'ADD_UDHAAR', partyName: party, amountInr: amount, description: raw };
      return done(start, { action: 'ADD_UDHAAR', title: 'Add udhaar', reply: `${describeDraft(d)} Say yes to confirm.`, pending: d });
    }
    if (!has(lower, ['kitna', 'how much', 'pending', 'show', 'dikhao'])) {
      return done(start, { action: 'ASK_FOLLOWUP', title: 'Need details', reply: 'Tell me the customer name and amount, for example: Suresh ko 2000 rupaye udhaar.' });
    }
  }

  // Expense.
  if (has(lower, ['expense', 'kharcha', 'kharch', 'bill paid', 'rent', 'electricity'])) {
    const amount = extractPrice(lower);
    if (amount) {
      const d: PendingDraft = { action: 'ADD_EXPENSE', amountInr: amount, description: cleanTitle(raw).toLowerCase() };
      return done(start, { action: 'ADD_EXPENSE', title: 'Log expense', reply: `${describeDraft(d)} Say yes to confirm.`, pending: d });
    }
  }

  // Sale.
  if (has(lower, ['sold', 'becha', 'bech', 'sale', 'vikri', 'vikla', 'vitten'])) {
    const amount = extractPrice(lower);
    const matched = matchProduct(lower, c.products);
    const qty = extractQty(lower);
    const total = amount ?? (matched ? matched.priceInr * qty : undefined);
    if (total) {
      const mode = has(lower, ['cash']) ? 'CASH' : has(lower, ['card']) ? 'CARD' : 'UPI';
      const d: PendingDraft = {
        action: 'ADD_SALE', partyName: extractParty(raw), productName: matched?.nameEnglish ?? '', productId: matched?.id,
        quantity: qty, amountInr: total, paymentMode: mode, hsnCode: matched?.hsnCode ?? '9999', gstRatePercent: matched?.gstRatePercent ?? 5,
      };
      return done(start, { action: 'ADD_SALE', title: 'Record sale', reply: `${describeDraft(d)} Say yes to confirm.`, pending: d });
    }
    return done(start, { action: 'ASK_FOLLOWUP', title: 'Need amount', reply: 'How much was the sale for?' });
  }

  // Stock update on an existing product.
  const matched = matchProduct(lower, c.products);
  const explicitNew = has(lower, ['add product', 'new product', 'naya product', 'catalog mein']);
  if (matched && !explicitNew && has(lower, ['stock', 'badha', 'add', 'kam', 'reduce', 'set', 'update']) && extractStock(lower) != null) {
    const n = extractStock(lower)!;
    const reduce = has(lower, ['kam', 'reduce', 'remove', 'minus', 'ghata']);
    const absolute = has(lower, ['set', 'total', 'ab', 'update']) && !has(lower, ['add', 'badha']);
    const d: PendingDraft = {
      action: 'UPDATE_STOCK', productId: matched.id, productName: matched.nameEnglish,
      ...(absolute ? { absoluteStock: n } : { stockDelta: reduce ? -n : n }),
    };
    return done(start, { action: 'UPDATE_STOCK', title: 'Update stock', reply: `${describeDraft(d)} Say yes to confirm.`, pending: d });
  }

  // Add product.
  const price = extractPrice(lower);
  if (has(lower, ['add', 'new product', 'catalog', 'hai', 'hain', 'aahe', 'irukku']) && price && (!matched || explicitNew)) {
    const title = cleanTitle(raw);
    const k = classify(lower, price);
    const d: PendingDraft = {
      action: 'ADD_PRODUCT', productName: title, priceInr: price, stockQty: extractStock(lower) ?? 1,
      unit: k.unit, category: k.category, hsnCode: k.hsn, gstRatePercent: k.gst,
    };
    return done(start, { action: 'ADD_PRODUCT', title: 'Add product', reply: `${describeDraft(d)} Say yes to confirm, or tell me a new price or stock.`, pending: d });
  }
  if (has(lower, ['add product', 'new product', 'naya product', 'catalog mein'])) {
    return done(start, { action: 'ASK_FOLLOWUP', title: 'Need details', reply: 'Tell me the item, its price and stock, for example: cotton kurta 850 rupaye 20 piece.' });
  }

  // Business queries and default.
  if (has(lower, ['profit', 'labh', 'sales', 'bikri', 'kitna', 'how much', 'summary', 'report', 'stock', 'low', 'udhaar', 'pending', 'khatam', 'what', 'kya', 'aaj'])) {
    const q = businessQuery(lower, c);
    return done(start, { action: 'BUSINESS_QUERY', title: q.title, reply: q.reply });
  }

  return done(start, {
    action: 'ASK_FOLLOWUP',
    title: 'Try again',
    reply: 'I did not catch that. Try: "Ramesh ko 2 kurta becha 1700 rupaye UPI pe" or "Saree stock 5 badha do".',
  });
}

export { splitInclusiveGst };

/** Product draft from a spoken or typed description (used by the camera catalog flow). */
export function draftProductFromText(raw: string) {
  const lower = raw.toLowerCase();
  const price = extractPrice(lower) ?? 0;
  const k = classify(lower, price);
  return {
    nameEnglish: raw.trim() ? cleanTitle(raw) : '',
    category: k.category, hsnCode: k.hsn, gstRatePercent: k.gst, unit: k.unit,
    priceInr: price, stockQty: extractStock(lower) ?? 1,
  };
}
