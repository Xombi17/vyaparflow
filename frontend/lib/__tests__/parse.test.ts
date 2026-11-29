import { describe, expect, it } from "vitest";
import { parseCommand, type DemoParty } from "../demo/parse";
import { SAMPLE_PRODUCTS } from "../sample";

const parties: DemoParty[] = [
  { name: "Sharmaji", aliases: ["शर्माजी", "sharma ji"] },
  { name: "Verma Stores", aliases: ["verma", "वर्मा"] },
  { name: "Mrs. Iyer", aliases: ["iyer"] },
];
const P = SAMPLE_PRODUCTS;
const run = (s: string, products = P) => parseCommand(s, products, parties);
const intent = (s: string) => {
  const r = run(s);
  if (!r.ok) throw new Error(`expected ok for "${s}", got ${JSON.stringify(r)}`);
  return r.intent;
};

describe("add / restock item", () => {
  it("English: restocks an existing item and keeps the unit", () => {
    const i = intent("Add 20 kilograms of sugar at ₹45 per kilogram");
    expect(i).toMatchObject({ kind: "add_item", name: "Sugar", qty: 20, unit: "kg", priceInr: 45 });
    if (i.kind === "add_item") expect(i.existing?.id).toBe("s1");
  });

  it("English: creates a new item that is not in the catalog", () => {
    const i = intent("Add 20 kg poha at ₹60 per kg");
    expect(i).toMatchObject({ kind: "add_item", name: "Poha", qty: 20, unit: "kg", priceInr: 60 });
    if (i.kind === "add_item") expect(i.existing).toBeUndefined();
  });

  it("Hinglish: 'cheeni 45 rupaye, 20 kilo' resolves the alias to Sugar", () => {
    expect(intent("cheeni 45 rupaye, 20 kilo")).toMatchObject({ kind: "add_item", name: "Sugar", qty: 20, unit: "kg", priceInr: 45 });
  });

  it("Hindi script with Devanagari digits", () => {
    expect(intent("२० किलो चीनी ४५ रुपये")).toMatchObject({ kind: "add_item", name: "Sugar", qty: 20, priceInr: 45 });
  });

  it("asks for what is missing instead of guessing", () => {
    expect(run("Add poha at ₹60 per kg")).toMatchObject({ ok: false, reason: "missing", missing: ["quantity"] });
    expect(run("Add 20 kg poha")).toMatchObject({ ok: false, reason: "missing", missing: ["price"] });
  });

  it("rejects decimal stock, zero and oversized values", () => {
    expect(run("Add 2.5 kg poha at ₹60")).toMatchObject({ ok: false, reason: "invalid", field: "quantity", detail: "not_whole" });
    expect(run("Add 0 kg poha at ₹60")).toMatchObject({ ok: false, reason: "invalid", field: "quantity", detail: "zero" });
    expect(run("Add 5 kg poha at ₹99999999")).toMatchObject({ ok: false, reason: "invalid", field: "price", detail: "too_large" });
  });
});

describe("khaata", () => {
  it("English possessive", () => {
    expect(intent("Add ₹200 to Sharmaji's khaata")).toEqual({ kind: "khaata_add", party: "Sharmaji", amountInr: 200, isNewParty: false });
  });

  it("Hinglish", () => {
    expect(intent("Sharmaji ke khaate mein 200 rupaye jodo")).toMatchObject({ kind: "khaata_add", party: "Sharmaji", amountInr: 200 });
  });

  it("Hindi script resolves to the same customer", () => {
    expect(intent("शर्माजी के खाते में 200 रुपये जोड़ो")).toMatchObject({ kind: "khaata_add", party: "Sharmaji", amountInr: 200, isNewParty: false });
  });

  it("flags a customer that does not exist yet", () => {
    expect(intent("Add ₹75 to Gupta's khaata")).toMatchObject({ kind: "khaata_add", party: "Gupta", amountInr: 75, isNewParty: true });
  });

  it("does not execute a khaata entry without an amount or with zero", () => {
    expect(run("Add to Sharmaji's khaata")).toMatchObject({ ok: false, reason: "missing", missing: ["amount"] });
    expect(run("Add ₹0 to Sharmaji's khaata")).toMatchObject({ ok: false, reason: "invalid", field: "amount", detail: "zero" });
  });
});

describe("queries and price updates", () => {
  it("recognises the low-stock question in English, Hinglish and Hindi", () => {
    for (const s of ["Show products running low", "kaunsa item kam hai", "कौन सा सामान कम है"]) expect(intent(s)).toEqual({ kind: "low_stock" });
  });

  it("updates the price of a known product", () => {
    expect(intent("Update the price of sugar to 48")).toMatchObject({ kind: "update_price", priceInr: 48, product: { id: "s1" } });
    expect(intent("cheeni ka daam 48 kar do")).toMatchObject({ kind: "update_price", priceInr: 48, product: { id: "s1" } });
  });

  it("returns candidates when a name matches several products, never guessing", () => {
    const products = [...P, { id: "x1", nameEnglish: "Sona Masoori Rice", nameRegional: "सोना मसूरी चावल", aliases: ["chawal"], priceInr: 70, stockQty: 40, unit: "kg" }];
    const r = parseCommand("chawal ka daam 95 kar do", products, parties);
    expect(r).toMatchObject({ ok: false, reason: "ambiguous", priceInr: 95 });
    if (!r.ok && r.reason === "ambiguous") expect(r.options.map((o) => o.id).sort()).toEqual(["s2", "x1"]);
  });

  it("rejects unrelated and empty input", () => {
    expect(run("what is the weather today")).toEqual({ ok: false, reason: "unsupported" });
    expect(run("   ")).toEqual({ ok: false, reason: "empty" });
    expect(run("x".repeat(500))).toEqual({ ok: false, reason: "unsupported" });
  });
});

import { SITE } from "../dict/site";
import { SAMPLE_PARTIES } from "../sample";
import type { Lang } from "../i18n";

describe("every language's suggested demo commands are understood", () => {
  const expected = ["add_item", "khaata_add", "low_stock", "update_price"];
  for (const lang of Object.keys(SITE) as Lang[]) {
    it(`${lang}: the four examples parse to the four supported actions`, () => {
      const kinds = SITE[lang].demo.examples.map((ex) => {
        const r = parseCommand(ex, P, SAMPLE_PARTIES);
        if (!r.ok) throw new Error(`${lang}: "${ex}" failed with ${JSON.stringify(r)}`);
        return r.intent.kind;
      });
      expect(kinds).toEqual(expected);
    });
  }
});
