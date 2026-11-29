// Customer khaata (udhaar) balances. Mirrors the Android ledger: an entry of type UDHAAR_GIVEN that is not
// settled is money a customer still owes. Settled entries and every other entry type do not count.

export type LedgerRow = {
  id: string;
  entryType: string;
  partyName: string;
  description?: string;
  amountInr: number;
  settled: boolean;
  gstAmountInr?: number;
  hsnCode?: string;
  invoiceNumber?: string;
  paymentMode?: string;
  createdAtMs?: number;
};

export type KhaataBalance = { party: string; owedInr: number; entries: number; lastAtMs?: number };

const key = (s: string) => s.trim().toLowerCase().replace(/\s+/g, " ");
const round2 = (n: number) => Math.round(n * 100) / 100;

export function khaataBalances(rows: LedgerRow[]): KhaataBalance[] {
  const map = new Map<string, KhaataBalance>();
  for (const r of rows) {
    if (r.entryType !== "UDHAAR_GIVEN" || r.settled) continue;
    if (!Number.isFinite(r.amountInr) || r.amountInr <= 0) continue;
    const party = r.partyName.trim();
    if (!party) continue;
    const k = key(party);
    const cur = map.get(k) ?? { party, owedInr: 0, entries: 0 };
    cur.owedInr = round2(cur.owedInr + r.amountInr);
    cur.entries += 1;
    cur.lastAtMs = Math.max(cur.lastAtMs ?? 0, r.createdAtMs ?? 0) || undefined;
    map.set(k, cur);
  }
  return [...map.values()].sort((a, b) => b.owedInr - a.owedInr || a.party.localeCompare(b.party));
}

export const totalOutstanding = (b: KhaataBalance[]) => round2(b.reduce((s, x) => s + x.owedInr, 0));

/** Finds a party by name, tolerant of case, spacing and honorifics like "ji" ("Sharmaji" vs "Sharma ji"). */
export function matchParty(name: string, parties: string[]): string | undefined {
  const norm = (s: string) => key(s).replace(/\s*(ji|bhai|sahab|saheb)$/g, "").replace(/\s+/g, "");
  const n = norm(name);
  if (!n) return undefined;
  return parties.find((p) => norm(p) === n);
}

export const PAYMENT_METHODS = ["CASH", "UPI", "BANK"] as const;
export type KhaataPayment = (typeof PAYMENT_METHODS)[number];
export type CreditChange =
  | { kind: "edit"; partyName: string; description: string; amountInr: number }
  | { kind: "paid"; paymentMode: KhaataPayment }
  | { kind: "delete" };

export const isCredit = (row: Pick<LedgerRow, "entryType">) =>
  row.entryType === "UDHAAR_GIVEN" || row.entryType === "UDHAAR_RECEIVED";

export function creditWrite(expected: LedgerRow, current: LedgerRow | undefined, change: CreditChange) {
  if (!current || !isCredit(current) || (["entryType", "partyName", "description", "amountInr", "settled", "paymentMode"] as const)
    .some((key) => current[key] !== expected[key])) throw new Error("credit-changed");

  if (change.kind === "delete") return null;
  if (change.kind === "paid") {
    if (current.settled || !PAYMENT_METHODS.includes(change.paymentMode)) throw new Error("credit-changed");
    return { settled: true, paymentMode: change.paymentMode };
  }

  const partyName = change.partyName.trim();
  const description = change.description.trim();
  if (!partyName || partyName.length > 80 || !description || description.length > 240) throw new Error("credit-invalid");
  // Paid entries retain the amount already recorded as received.
  if (current.settled) {
    if (change.amountInr !== current.amountInr) throw new Error("credit-changed");
    return { partyName, description };
  }
  const amountInr = change.amountInr;
  if (!Number.isFinite(amountInr) || amountInr <= 0 || amountInr > 100_000_000 || round2(amountInr) !== amountInr) {
    throw new Error("credit-invalid");
  }
  return { partyName, description, amountInr };
}
