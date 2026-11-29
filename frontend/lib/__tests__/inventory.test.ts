import { describe, expect, it } from "vitest";
import { canonicalUnit, checkPrice, checkQuantity, findDuplicate, formatInr, isLowStock, summarizeInventory } from "../inventory";
import { khaataBalances, matchParty, totalOutstanding } from "../khaata";

describe("summarizeInventory", () => {
  it("never merges quantities across incompatible units (the old '60 total pieces' bug)", () => {
    const s = summarizeInventory([
      { priceInr: 4850, stockQty: 14, unit: "piece" },
      { priceInr: 1650, stockQty: 20, unit: "pcs" },
      { priceInr: 680, stockQty: 26, unit: "meter" },
    ]);
    expect(s.distinct).toBe(3);
    expect(s.byUnit).toEqual([
      { unit: "piece", quantity: 34, products: 2 },
      { unit: "meter", quantity: 26, products: 1 },
    ]);
    expect(s.byUnit.some((u) => u.quantity === 60)).toBe(false);
  });

  it("computes retail stock value as price x quantity per item", () => {
    const s = summarizeInventory([
      { priceInr: 45, stockQty: 38, unit: "kg" },
      { priceInr: 135, stockQty: 12, unit: "litre" },
      { priceInr: 84, stockQty: 5, unit: "dozen" },
    ]);
    expect(s.retailValueInr).toBe(45 * 38 + 135 * 12 + 84 * 5);
  });

  it("counts low stock with the default threshold of 5 and per-product overrides", () => {
    const s = summarizeInventory([
      { priceInr: 10, stockQty: 5, unit: "kg" },
      { priceInr: 10, stockQty: 6, unit: "kg" },
      { priceInr: 10, stockQty: 20, unit: "kg", lowStockThreshold: 25 },
      { priceInr: 10, stockQty: 0, unit: "kg", lowStockThreshold: 0 },
    ]);
    expect(s.lowStock).toBe(3);
    expect(isLowStock({ stockQty: 6 })).toBe(false);
  });

  it("handles empty and malformed rows without NaN", () => {
    expect(summarizeInventory([])).toEqual({ distinct: 0, lowStock: 0, byUnit: [], retailValueInr: 0 });
    const s = summarizeInventory([{ priceInr: NaN, stockQty: -4, unit: "" }]);
    expect(s.retailValueInr).toBe(0);
    expect(s.byUnit[0]).toEqual({ unit: "piece", quantity: 0, products: 1 });
  });

  it("groups unit spellings together", () => {
    expect(["Kg", "kilos", "KGS", "kg."].map(canonicalUnit)).toEqual(["kg", "kg", "kg", "kg"]);
    expect(canonicalUnit("bundle")).toBe("bundle");
  });
});

describe("formatInr", () => {
  it("uses Indian digit grouping", () => {
    expect(formatInr(1234567)).toBe("₹12,34,567");
    expect(formatInr(45)).toBe("₹45");
    expect(formatInr(1650.5)).toBe("₹1,650.50");
  });
});

describe("input validation", () => {
  it("validates prices", () => {
    expect(checkPrice("45")).toEqual({ ok: true, value: 45 });
    expect(checkPrice("1,250.50")).toEqual({ ok: true, value: 1250.5 });
    expect(checkPrice("")).toEqual({ ok: false, reason: "empty" });
    expect(checkPrice("abc")).toEqual({ ok: false, reason: "invalid" });
    expect(checkPrice("-5")).toEqual({ ok: false, reason: "negative" });
    expect(checkPrice("1.234")).toEqual({ ok: false, reason: "invalid" });
    expect(checkPrice("10000001")).toEqual({ ok: false, reason: "too_large" });
  });

  it("validates whole-number stock (Firestore rules require int)", () => {
    expect(checkQuantity("20")).toEqual({ ok: true, value: 20 });
    expect(checkQuantity("2.5")).toEqual({ ok: false, reason: "not_whole" });
    expect(checkQuantity("-1")).toEqual({ ok: false, reason: "negative" });
    expect(checkQuantity("1000001")).toEqual({ ok: false, reason: "too_large" });
    expect(checkQuantity("x")).toEqual({ ok: false, reason: "invalid" });
  });

  it("detects duplicate product names ignoring case and punctuation", () => {
    const items = [{ id: "a", nameEnglish: "Basmati Rice" }, { id: "b", nameEnglish: "Sugar" }];
    expect(findDuplicate("basmati  rice!", items)?.id).toBe("a");
    expect(findDuplicate("Basmati Rice", items, "a")).toBeUndefined();
    expect(findDuplicate("Salt", items)).toBeUndefined();
  });
});

describe("khaata balances", () => {
  const rows = [
    { id: "1", entryType: "UDHAAR_GIVEN", partyName: "Sharmaji", amountInr: 180, settled: false },
    { id: "2", entryType: "UDHAAR_GIVEN", partyName: "sharmaji ", amountInr: 20, settled: false },
    { id: "3", entryType: "UDHAAR_GIVEN", partyName: "Verma Stores", amountInr: 340, settled: false },
    { id: "4", entryType: "UDHAAR_GIVEN", partyName: "Paid Up", amountInr: 999, settled: true },
    { id: "5", entryType: "SALE", partyName: "Walk-in", amountInr: 500, settled: true },
    { id: "6", entryType: "UDHAAR_GIVEN", partyName: "Bad", amountInr: -10, settled: false },
  ];

  it("sums only unsettled udhaar per customer, case-insensitively", () => {
    const b = khaataBalances(rows);
    expect(b.map((x) => [x.party, x.owedInr])).toEqual([["Verma Stores", 340], ["Sharmaji", 200]]);
    expect(totalOutstanding(b)).toBe(540);
  });

  it("matches parties tolerant of honorifics", () => {
    expect(matchParty("Sharma ji", ["Sharmaji", "Verma Stores"])).toBe("Sharmaji");
    expect(matchParty("Nobody", ["Sharmaji"])).toBeUndefined();
  });
});
