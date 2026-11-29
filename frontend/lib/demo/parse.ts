// Rule-based command parser for the landing-page demo. This is an explicit SIMULATION: it is deterministic text
// matching, not an AI model, and it never talks to a backend. Treat all input as untrusted: every value is
// validated before it can change the demo state.
import { canonicalUnit, checkPrice, checkQuantity } from "../inventory";
import { matchParty } from "../khaata";

export type DemoProduct = { id: string; nameEnglish: string; nameRegional: string; aliases?: string[]; priceInr: number; stockQty: number; unit: string };
export type DemoParty = { name: string; aliases?: string[] };

export type Intent =
  | { kind: "add_item"; name: string; qty: number; unit: string; priceInr: number; existing?: DemoProduct }
  | { kind: "khaata_add"; party: string; amountInr: number; isNewParty: boolean }
  | { kind: "low_stock" }
  | { kind: "update_price"; product: DemoProduct; priceInr: number };

export type ParseFailure =
  | { ok: false; reason: "empty" }
  | { ok: false; reason: "unsupported" }
  | { ok: false; reason: "missing"; missing: ("name" | "price" | "quantity" | "amount" | "party" | "product")[] }
  | { ok: false; reason: "invalid"; field: "price" | "quantity" | "amount"; detail: "negative" | "invalid" | "not_whole" | "too_large" | "zero" }
  | { ok: false; reason: "ambiguous"; options: DemoProduct[]; priceInr: number };

export type ParseResult = { ok: true; intent: Intent } | ParseFailure;

const DIGITS: Record<string, string> = { "०": "0", "१": "1", "२": "2", "३": "3", "४": "4", "५": "5", "६": "6", "७": "7", "८": "8", "९": "9", "௦": "0", "௧": "1", "௨": "2", "௩": "3", "௪": "4", "௫": "5", "௬": "6", "௭": "7", "௮": "8", "௯": "9" };

const RUPEE = "(?:₹|rs\\.?|inr|rupees?|rupaye|rupaya|रुपये|रुपया|रू|रु\\.?|ரூபாய்)";
const UNIT_WORDS = "(?:kilograms?|kilos?|kgs?|grams?|gm|g|litres?|liters?|ltr|l|packets?|pkts?|packs?|pieces?|pcs?|pc|dozens?|dz|meters?|metres?|m|किलोग्राम|किलो|ग्राम|लीटर|पैकेट|पीस|नग|दर्जन|मीटर|கிலோ|லிட்டர்|பாக்கெட்)";
const NUM = "(\\d+(?:\\.\\d+)?)";

const STOP = new Set([
  "add", "new", "item", "items", "product", "of", "the", "a", "an", "at", "per", "for", "in", "to", "stock", "and", "please", "price", "set", "update", "change", "make",
  "jodo", "jodna", "joddo", "daalo", "dalo", "kar", "karo", "kardo", "do", "ka", "ki", "ke", "hai", "mein", "me", "aur", "daam", "rate", "bhav", "de",
  "जोड़ो", "जोड़", "डालो", "करो", "कर", "दो", "का", "की", "के", "में", "है", "और", "दाम", "भाव", "कीमत", "नया", "चाहिए", "प्रति",
]);

/** Lowercase, ASCII digits, no thousands separators. */
export function normalize(input: string): string {
  let s = input.normalize("NFKC").toLowerCase().replace(/[०-९௦-௯]/g, (c) => DIGITS[c] ?? c);
  s = s.replace(/(\d),(?=\d{2,3}\b)/g, "$1");
  return s.replace(/\s+/g, " ").trim();
}

const hasIndic = (s: string) => /[^\u0000-ɏ]/.test(s);
const esc = (s: string) => s.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");

/** Whole-word match for Latin text; substring match for Indic scripts (no spaces between suffixes). */
function mentions(text: string, term: string): boolean {
  const t = normalize(term);
  if (!t) return false;
  if (hasIndic(t)) return text.includes(t);
  return new RegExp(`(^|[^a-z0-9])${esc(t)}($|[^a-z0-9])`).test(text);
}

export function findProducts(text: string, products: DemoProduct[]): DemoProduct[] {
  const hits: { p: DemoProduct; score: number }[] = [];
  for (const p of products) {
    const terms = [p.nameEnglish, p.nameRegional, ...(p.aliases ?? [])];
    let best = 0;
    for (const term of terms) if (mentions(text, term)) best = Math.max(best, normalize(term).length);
    if (best) hits.push({ p, score: best });
  }
  if (!hits.length) return [];
  const top = Math.max(...hits.map((h) => h.score));
  return hits.filter((h) => h.score === top).map((h) => h.p);
}

function pickPrice(t: string): { value: number; rest: string } | null {
  const pats = [new RegExp(`(?:₹|rs\\.?|inr)\\s*${NUM}`), new RegExp(`${NUM}\\s*${RUPEE}`), new RegExp(`(?:\\bat\\b|@)\\s*${NUM}`)];
  for (const p of pats) {
    const m = t.match(p);
    if (m) return { value: Number(m[1]), rest: t.replace(m[0], " ") };
  }
  return null;
}

function fail(field: "price" | "quantity" | "amount", detail: "negative" | "invalid" | "not_whole" | "too_large" | "zero"): ParseFailure {
  return { ok: false, reason: "invalid", field, detail };
}

const LOW = /(running low|low stock|low on|kam (hai|hain|bache|bacha|stock)|kam bacha|khatam|ख़तम|खत्म|कम (है|हैं|बचा|बचे|स्टॉक)|कमी|குறைவ|கம்மி)/;
const KHAATA = /(khaata|khata|khaate|khate|udhaar|udhar|खाता|खाते|खात्य|उधार|கணக்க|கடன்)/;
const PRICE_WORD = /(price|daam|dam |rate|bhav|दाम|कीमत|भाव|விலை)/;

export function parseCommand(input: string, products: DemoProduct[], parties: DemoParty[]): ParseResult {
  const raw = input.trim();
  if (!raw) return { ok: false, reason: "empty" };
  if (raw.length > 200) return { ok: false, reason: "unsupported" };
  const t = normalize(raw);

  // 1) Khaata: "add ₹200 to Sharmaji's khaata", "Sharmaji ke khaate mein 200 rupaye jodo"
  if (KHAATA.test(t)) {
    const pr = pickPrice(t) ?? (() => { const m = t.match(NUM); return m ? { value: Number(m[1]), rest: t.replace(m[0], " ") } : null; })();
    if (!pr) return { ok: false, reason: "missing", missing: ["amount"] };
    if (pr.value === 0) return fail("amount", "zero");
    const chk = checkPrice(String(pr.value));
    if (!chk.ok) return fail("amount", chk.reason === "empty" ? "invalid" : chk.reason);
    // Party: possessive before "khaata", or the word(s) before "ke khaate".
    const names = parties.flatMap((p) => [p.name, ...(p.aliases ?? [])].map((n) => ({ canon: p.name, n })));
    const known = names.find(({ n }) => mentions(t, n))?.canon;
    let party = known;
    if (!party) {
      const m = raw.match(/(?:to|for)\s+([\p{L}][\p{L}.' ]{1,30}?)(?:'s|’s)?\s+(?:khaata|khata|account|udhaar)/iu) || raw.match(/([\p{L}][\p{L}.]{1,30}(?:\s+[\p{L}.]{2,})?)\s+(?:ke|ka|ki)\s+(?:khaate|khata|khaata)/iu);
      party = m?.[1]?.trim();
    }
    if (!party) return { ok: false, reason: "missing", missing: ["party"] };
    const matched = matchParty(party, parties.map((p) => p.name));
    const display = matched ?? party.replace(/\b\p{L}/gu, (c) => c.toUpperCase());
    return { ok: true, intent: { kind: "khaata_add", party: display, amountInr: chk.value, isNewParty: !matched } };
  }

  // 2) Question: which items are running low
  if (LOW.test(t)) return { ok: true, intent: { kind: "low_stock" } };

  // 3) Price update: "update price of sugar to 48", "cheeni ka daam 48 kar do"
  const matches = findProducts(t, products);
  if (PRICE_WORD.test(t) || /(update|change)/.test(t)) {
    const pr = pickPrice(t) ?? (() => {
      const nums = [...t.matchAll(new RegExp(NUM, "g"))];
      const m = nums[nums.length - 1];
      return m ? { value: Number(m[1]), rest: t } : null;
    })();
    if (pr && (matches.length > 0 || PRICE_WORD.test(t))) {
      if (matches.length === 0) return { ok: false, reason: "missing", missing: ["product"] };
      const chk = checkPrice(String(pr.value));
      if (!chk.ok) return fail("price", chk.reason === "empty" ? "invalid" : chk.reason);
      if (matches.length > 1) return { ok: false, reason: "ambiguous", options: matches, priceInr: chk.value };
      return { ok: true, intent: { kind: "update_price", product: matches[0], priceInr: chk.value } };
    }
  }

  // 4) Add / restock an item
  const looksLikeAdd = /(^|\s)(add|new|jodo|joddo|daalo|dalo|जोड़ो|जोड़|डालो|नया)(\s|$)/.test(t) || (new RegExp(RUPEE).test(t) && new RegExp(`${NUM}\\s*${UNIT_WORDS}`).test(t)) || matches.length > 0;
  if (!looksLikeAdd) return { ok: false, reason: "unsupported" };

  let work = t;
  const price = pickPrice(work);
  if (price) work = price.rest;
  let unitHint: string | undefined;
  work = work.replace(new RegExp(`(?:\\bper\\b|प्रति|/)\\s*${UNIT_WORDS}`, "g"), (m) => {
    unitHint = canonicalUnit(m.replace(/^(per|प्रति|\/)\s*/, ""));
    return " ";
  });
  let qty: number | undefined;
  let unit = unitHint;
  const q1 = work.match(new RegExp(`${NUM}\\s*(${UNIT_WORDS})(?![\\p{L}])`, "u"));
  const q2 = work.match(new RegExp(`(${UNIT_WORDS})\\s*${NUM}`));
  const qm = q1 ?? null;
  if (qm) {
    qty = Number(qm[1]);
    unit = canonicalUnit(qm[2]);
    work = work.replace(qm[0], " ");
  } else if (q2) {
    qty = Number(q2[2]);
    unit = canonicalUnit(q2[1]);
    work = work.replace(q2[0], " ");
  } else {
    const n = work.match(new RegExp(`(?:^|\\s)${NUM}(?=\\s|$)`));
    if (n) { qty = Number(n[1]); work = work.replace(n[0], " "); }
  }

  const existing = findProducts(t, products);
  const words = work.replace(/[^\p{L}\p{N}\s]/gu, " ").split(/\s+/).filter((w) => w && !STOP.has(w) && !/^\d+(\.\d+)?$/.test(w) && !new RegExp(`^${UNIT_WORDS}$`).test(w));
  let name = words.join(" ");
  if (existing.length === 1) name = existing[0].nameEnglish;
  else if (existing.length > 1) return { ok: false, reason: "ambiguous", options: existing, priceInr: price?.value ?? 0 };
  else name = name.replace(/\b\p{L}/gu, (c) => c.toUpperCase());

  const missing: ("name" | "price" | "quantity")[] = [];
  if (!name) missing.push("name");
  if (qty === undefined) missing.push("quantity");
  const ex = existing[0];
  if (!price && !ex) missing.push("price");
  if (missing.length) return { ok: false, reason: "missing", missing };

  const qc = checkQuantity(String(qty));
  if (!qc.ok) return fail("quantity", qc.reason === "empty" ? "invalid" : qc.reason);
  if (qc.value === 0) return fail("quantity", "zero");
  const finalPrice = price ? price.value : ex!.priceInr;
  const pc = checkPrice(String(finalPrice));
  if (!pc.ok) return fail("price", pc.reason === "empty" ? "invalid" : pc.reason);
  if (pc.value === 0) return fail("price", "zero");
  return { ok: true, intent: { kind: "add_item", name, qty: qc.value, unit: unit ?? ex?.unit ?? "piece", priceInr: pc.value, existing: ex } };
}
