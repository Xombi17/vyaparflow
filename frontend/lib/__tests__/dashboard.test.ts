import { describe, expect, it } from "vitest";
import { reportCsv, summarizePeriod } from "../dashboard";
import type { LedgerRow } from "../khaata";

const now = Date.parse("2026-11-29T10:00:00+05:30");
const row = (id: string, entryType: string, amountInr: number, at?: string, gstAmountInr?: number): LedgerRow => ({
  id, entryType, amountInr, partyName: "Example", settled: true,
  createdAtMs: at ? Date.parse(at) : undefined, gstAmountInr,
});

describe("dashboard period reports", () => {
  it("uses Indian calendar days, sums in paise, and keeps udhaar out of sales and spending", () => {
    const report = summarizePeriod([
      row("start", "SALE", 10.1, "2026-11-23T00:00:00+05:30", 0),
      row("next", "SALE", 0.2, "2026-11-29T23:59:59+05:30"),
      row("stock", "PURCHASE", 2.5, "2026-11-29T09:00:00+05:30", 0.12),
      row("delivery", "EXPENSE", 1, "2026-11-29T09:00:00+05:30"),
      row("credit", "UDHAAR_GIVEN", 99, "2026-11-29T09:00:00+05:30"),
      row("old", "SALE", 99, "2026-11-22T23:59:59+05:30"),
      row("tomorrow", "SALE", 99, "2026-11-30T00:00:00+05:30"),
      row("undated", "SALE", 99),
    ], 7, now);

    expect(report).toMatchObject({ sales: 10.3, spend: 3.5, gstRecorded: 1, salesGst: 0, purchaseGst: 0.12 });
    expect(report.transactions.map((r) => r.id)).toEqual(["start", "next", "stock", "delivery"]);
    expect(report.buckets[0].sales).toBe(10.1);
    expect(report.buckets.at(-1)).toMatchObject({ sales: 0.2, spend: 3.5 });
  });

  it("covers every day exactly once at longer periods", () => {
    for (const days of [30, 90] as const) {
      const { start, end, buckets } = summarizePeriod([], days, now);
      expect(buckets[0].start).toBe(start);
      expect(buckets.at(-1)?.end).toBe(end);
      expect(buckets.slice(1).every((bucket, i) => bucket.start === buckets[i].end)).toBe(true);
      expect((end - start) / 86_400_000).toBe(days);
    }
  });

  it("quotes merchant text and escapes spreadsheet formulas without changing numeric cells", () => {
    expect(reportCsv([['"Groceries", rice', " =1+2", "\tcmd", -25.75]])).toBe(
      '\uFEFF"""Groceries"", rice","\' =1+2","\'\tcmd",-25.75',
    );
  });
});
