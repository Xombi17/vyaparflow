// Pure state transitions for the landing-page demo. The UI only ever calls applyIntent after the user confirms.
import { canonicalUnit, isLowStock } from "../inventory";
import { khaataBalances, type LedgerRow } from "../khaata";
import type { DemoProduct, Intent } from "./parse";

export type DemoState = { products: DemoProduct[]; ledger: LedgerRow[] };

export type Change =
  | { kind: "restock"; productId: string; name: string; unit: string; before: number; after: number; priceBefore: number; priceAfter: number }
  | { kind: "new_item"; productId: string; name: string; unit: string; qty: number; priceInr: number }
  | { kind: "khaata"; party: string; before: number; after: number; isNewParty: boolean }
  | { kind: "price"; productId: string; name: string; unit: string; before: number; after: number }
  | { kind: "none" };

export const cloneState = (s: DemoState): DemoState => ({ products: s.products.map((p) => ({ ...p })), ledger: s.ledger.map((l) => ({ ...l })) });

export function balanceOf(ledger: LedgerRow[], party: string): number {
  return khaataBalances(ledger).find((b) => b.party.toLowerCase() === party.trim().toLowerCase())?.owedInr ?? 0;
}

/** Previews what a draft would change without touching state (shown as "before / after" on the draft card). */
export function previewIntent(state: DemoState, intent: Intent): Change {
  switch (intent.kind) {
    case "add_item":
      if (intent.existing) {
        const p = state.products.find((x) => x.id === intent.existing!.id)!;
        return { kind: "restock", productId: p.id, name: p.nameEnglish, unit: canonicalUnit(p.unit), before: p.stockQty, after: p.stockQty + intent.qty, priceBefore: p.priceInr, priceAfter: intent.priceInr };
      }
      return { kind: "new_item", productId: "", name: intent.name, unit: canonicalUnit(intent.unit), qty: intent.qty, priceInr: intent.priceInr };
    case "khaata_add": {
      const before = balanceOf(state.ledger, intent.party);
      return { kind: "khaata", party: intent.party, before, after: Math.round((before + intent.amountInr) * 100) / 100, isNewParty: intent.isNewParty };
    }
    case "update_price": {
      const p = state.products.find((x) => x.id === intent.product.id)!;
      return { kind: "price", productId: p.id, name: p.nameEnglish, unit: canonicalUnit(p.unit), before: p.priceInr, after: intent.priceInr };
    }
    default:
      return { kind: "none" };
  }
}

let seq = 0;

/** Returns a NEW state. Call only after explicit confirmation. */
export function applyIntent(state: DemoState, intent: Intent, now = Date.now()): { state: DemoState; change: Change } {
  const next = cloneState(state);
  const change = previewIntent(state, intent);
  switch (intent.kind) {
    case "add_item": {
      if (intent.existing) {
        const p = next.products.find((x) => x.id === intent.existing!.id)!;
        p.stockQty += intent.qty;
        p.priceInr = intent.priceInr;
      } else {
        const id = `demo-new-${now}-${seq++}`;
        next.products.unshift({ id, nameEnglish: intent.name, nameRegional: intent.name, priceInr: intent.priceInr, stockQty: intent.qty, unit: canonicalUnit(intent.unit) });
        return { state: next, change: { ...(change as Extract<Change, { kind: "new_item" }>), productId: id } };
      }
      break;
    }
    case "khaata_add":
      next.ledger.push({ id: `demo-k-${now}-${seq++}`, entryType: "UDHAAR_GIVEN", partyName: intent.party, amountInr: intent.amountInr, settled: false, createdAtMs: now });
      break;
    case "update_price": {
      const p = next.products.find((x) => x.id === intent.product.id)!;
      p.priceInr = intent.priceInr;
      break;
    }
    default:
      break;
  }
  return { state: next, change };
}

export function lowStockProducts(state: DemoState): DemoProduct[] {
  return state.products.filter((p) => isLowStock(p));
}
