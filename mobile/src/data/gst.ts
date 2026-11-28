const VALID_SLABS = [0, 5, 12, 18, 28];

export const round2 = (v: number) => Math.round(v * 100) / 100;

export function normalizeGstRate(raw: number): number {
  if (VALID_SLABS.includes(raw)) return raw;
  return VALID_SLABS.reduce((a, b) => (Math.abs(b - raw) < Math.abs(a - raw) ? b : a), 5);
}

/** GST-inclusive total -> [taxable value, gst amount]. Same maths as Android GstCalculator. */
export function splitInclusiveGst(totalInr: number, ratePercent: number): [number, number] {
  const total = Math.max(0, totalInr);
  if (ratePercent <= 0) return [round2(total), 0];
  const taxable = total / (1 + ratePercent / 100);
  return [round2(taxable), round2(total - taxable)];
}

export const formatInr = (v: number) =>
  '₹' + v.toLocaleString('en-IN', { maximumFractionDigits: 2, minimumFractionDigits: v % 1 ? 2 : 0 });
