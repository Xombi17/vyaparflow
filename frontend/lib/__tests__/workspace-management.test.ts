import { describe, expect, it } from "vitest";
import { isLowStock, summarizeInventory } from "../inventory";
import { creditWrite, khaataBalances, type LedgerRow } from "../khaata";
import { DEFAULT_PREFS, readDashboardPrefs, shopChanges, type ShopDetails } from "../shop-settings";

const credit: LedgerRow = {
  id: "entry", entryType: "UDHAAR_GIVEN", partyName: "Customer", description: "Goods", paymentMode: "UDHAAR", amountInr: 85, settled: false,
};

describe("credit management", () => {
  it("corrects an outstanding balance and clears it once payment is recorded", () => {
    const patch = creditWrite(credit, credit, { kind: "edit", partyName: " Customer ", description: " Updated ", amountInr: 52.5 });
    const updated = { ...credit, ...patch };
    expect(khaataBalances([updated])[0].owedInr).toBe(52.5);
    expect(creditWrite(credit, credit, { kind: "delete" })).toBeNull();
    const settlement = creditWrite(updated, updated, { kind: "paid", paymentMode: "UPI" });
    expect(khaataBalances([{ ...updated, ...settlement }])).toEqual([]);
  });

  it("protects other ledger types, paid amounts and paise precision", () => {
    const sale = { ...credit, entryType: "SALE" };
    expect(() => creditWrite(sale, sale, { kind: "delete" })).toThrow("credit-changed");
    const paid = { ...credit, settled: true };
    const edit = { kind: "edit" as const, partyName: "Customer", description: "Updated", amountInr: 50.009 };
    expect(() => creditWrite(credit, credit, edit)).toThrow("credit-invalid");
    expect(() => creditWrite(paid, paid, edit)).toThrow("credit-changed");
    expect(creditWrite(paid, paid, { ...edit, amountInr: paid.amountInr })).toEqual({ partyName: "Customer", description: "Updated" });
  });
});

describe("shop settings", () => {
  const profile: ShopDetails = {
    shopName: "Shop", ownerName: "Owner", city: "Pune", preferredDialect: "hi-IN", businessCategory: "General Retail",
    upiId: "", gstin: "", udyamNumber: "",
  };

  it("validates and normalizes only changed fields before syncing to the phone", () => {
    expect(shopChanges(profile, { ...profile, udyamNumber: " udyam-mh-01-0000001 ", upiId: " shop@bank " })).toEqual({
      changes: { udyamNumber: "UDYAM-MH-01-0000001", upiId: "shop@bank" }, errors: [],
    });
    expect(shopChanges(profile, { ...profile, shopName: " ", upiId: "invalid" }).errors).toEqual(["shopName", "upiId"]);
  });

  it("loads browser defaults and preserves per-product thresholds", () => {
    expect(readDashboardPrefs("{bad")).toEqual(DEFAULT_PREFS);
    expect(readDashboardPrefs('{"period":30,"lowStock":12,"compact":true}')).toEqual({ period: 30, lowStock: 12, compact: true });
    expect(readDashboardPrefs('{"period":999,"lowStock":100001}')).toEqual(DEFAULT_PREFS);
    const item = { stockQty: 8, priceInr: 1, unit: "piece" };
    expect(isLowStock(item, 12)).toBe(true);
    expect(summarizeInventory([item, { ...item, lowStockThreshold: 5 }], 12).lowStock).toBe(1);
  });
});
