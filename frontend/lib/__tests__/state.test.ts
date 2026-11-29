import { describe, expect, it } from "vitest";
import { parseCommand } from "../demo/parse";
import { applyIntent, balanceOf, lowStockProducts, previewIntent, type DemoState } from "../demo/state";
import { SAMPLE_LEDGER, SAMPLE_PARTIES, SAMPLE_PRODUCTS } from "../sample";
import { summarizeInventory } from "../inventory";

const fresh = (): DemoState => ({ products: SAMPLE_PRODUCTS.map((p) => ({ ...p })), ledger: SAMPLE_LEDGER.map((l) => ({ ...l })) });
const intentOf = (s: string) => {
  const r = parseCommand(s, SAMPLE_PRODUCTS, SAMPLE_PARTIES);
  if (!r.ok) throw new Error(JSON.stringify(r));
  return r.intent;
};

describe("demo state", () => {
  it("the sample shop mixes units and the summary keeps them apart", () => {
    const s = summarizeInventory(fresh().products);
    expect(s.distinct).toBe(9);
    expect(s.byUnit.map((u) => u.unit).sort()).toEqual(["dozen", "kg", "litre", "packet"]);
    expect(s.byUnit.find((u) => u.unit === "kg")).toMatchObject({ quantity: 38 + 60 + 4 + 35 + 3, products: 5 });
    expect(s.lowStock).toBe(3 + 0 + 0); // toor dal 4, besan 3, eggs 5
  });

  it("previewing never mutates; applying returns a new state", () => {
    const state = fresh();
    const intent = intentOf("Add 20 kg of sugar at ₹45 per kg");
    expect(previewIntent(state, intent)).toMatchObject({ kind: "restock", before: 38, after: 58 });
    expect(state.products.find((p) => p.id === "s1")!.stockQty).toBe(38);
    const { state: next, change } = applyIntent(state, intent);
    expect(change).toMatchObject({ kind: "restock", before: 38, after: 58 });
    expect(next.products.find((p) => p.id === "s1")!.stockQty).toBe(58);
    expect(state.products.find((p) => p.id === "s1")!.stockQty).toBe(38);
  });

  it("adds a new item once with its own unit", () => {
    const { state, change } = applyIntent(fresh(), intentOf("Add 20 kg poha at ₹60 per kg"));
    expect(state.products).toHaveLength(10);
    expect(state.products[0]).toMatchObject({ nameEnglish: "Poha", stockQty: 20, unit: "kg", priceInr: 60 });
    expect(change).toMatchObject({ kind: "new_item", name: "Poha", qty: 20 });
  });

  it("khaata: balance before and after, summed per customer", () => {
    const state = fresh();
    expect(balanceOf(state.ledger, "Sharmaji")).toBe(180);
    const { state: next, change } = applyIntent(state, intentOf("Add ₹200 to Sharmaji's khaata"));
    expect(change).toMatchObject({ kind: "khaata", party: "Sharmaji", before: 180, after: 380, isNewParty: false });
    expect(balanceOf(next.ledger, "Sharmaji")).toBe(380);
    expect(balanceOf(state.ledger, "Sharmaji")).toBe(180);
  });

  it("settled udhaar does not count towards a balance", () => {
    expect(balanceOf(fresh().ledger, "Deepak Gift Emporium")).toBe(0);
  });

  it("price update changes only the price", () => {
    const { state } = applyIntent(fresh(), intentOf("Update the price of sugar to 48"));
    expect(state.products.find((p) => p.id === "s1")).toMatchObject({ priceInr: 48, stockQty: 38 });
  });

  it("low-stock query lists the right items and restocking clears the flag", () => {
    let state = fresh();
    expect(lowStockProducts(state).map((p) => p.nameEnglish).sort()).toEqual(["Besan", "Eggs", "Toor Dal"]);
    state = applyIntent(state, intentOf("Add 10 kg of toor dal at ₹150 per kg")).state;
    expect(lowStockProducts(state).map((p) => p.nameEnglish)).not.toContain("Toor Dal");
  });
});
