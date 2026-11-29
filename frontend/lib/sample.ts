// One fictional kirana store, used by the landing-page demo, the hero phone and the sample dashboard so the
// marketing story and the product match. Every name and number here is invented. Never present it as real data.
import type { Product, Profile } from "./merchant";
import type { LedgerRow } from "./khaata";

export const SAMPLE_PROFILE: Profile = {
  shopName: "Sharma General Store (Sample)",
  ownerName: "Rakesh Sharma",
  city: "Pune, Maharashtra",
  preferredDialect: "hi-IN",
  onboardingCompleted: true,
};

export const SAMPLE_PRODUCTS: Product[] = [
  { id: "s1", nameEnglish: "Sugar", nameRegional: "चीनी", aliases: ["cheeni", "chini", "shakkar", "साखर", "சர்க்கரை"], priceInr: 45, stockQty: 38, unit: "kg", category: "Staples", source: "sample" },
  { id: "s2", nameEnglish: "Basmati Rice", nameRegional: "बासमती चावल", aliases: ["chawal", "rice"], priceInr: 110, stockQty: 60, unit: "kg", category: "Staples", source: "sample" },
  { id: "s3", nameEnglish: "Toor Dal", nameRegional: "तूर दाल", aliases: ["arhar", "dal"], priceInr: 150, stockQty: 4, unit: "kg", category: "Pulses", source: "sample" },
  { id: "s4", nameEnglish: "Atta", nameRegional: "आटा", aliases: ["flour", "wheat flour"], priceInr: 52, stockQty: 35, unit: "kg", category: "Staples", source: "sample" },
  { id: "s5", nameEnglish: "Besan", nameRegional: "बेसन", aliases: ["gram flour"], priceInr: 78, stockQty: 3, unit: "kg", category: "Pulses", source: "sample" },
  { id: "s6", nameEnglish: "Sunflower Oil", nameRegional: "सूरजमुखी तेल", aliases: ["tel", "oil"], priceInr: 135, stockQty: 12, unit: "litre", category: "Oils", source: "sample" },
  { id: "s7", nameEnglish: "Chai Patti", nameRegional: "चाय पत्ती", aliases: ["tea", "chai"], priceInr: 120, stockQty: 8, unit: "packet", category: "Beverages", source: "sample" },
  { id: "s8", nameEnglish: "Salt", nameRegional: "नमक", aliases: ["namak"], priceInr: 28, stockQty: 24, unit: "packet", category: "Staples", source: "sample" },
  { id: "s9", nameEnglish: "Eggs", nameRegional: "अंडे", aliases: ["ande", "egg"], priceInr: 84, stockQty: 5, unit: "dozen", category: "Dairy & Eggs", source: "sample" },
];

/** Customers with the spellings the voice demo should recognise in each supported script. */
export const SAMPLE_PARTIES = [
  { name: "Sharmaji", aliases: ["sharma ji", "शर्माजी", "சர்மாஜி"] },
  { name: "Verma Stores", aliases: ["verma", "वर्मा"] },
  { name: "Mrs. Iyer", aliases: ["iyer", "ऐयर"] },
  { name: "Deepak Gift Emporium", aliases: ["deepak"] },
];

const DAY = 86_400_000;
const ago = (d: number) => Date.now() - d * DAY;

/** Open udhaar only (unsettled UDHAAR_GIVEN rows), the same shape the Android ledger uses. */
export const SAMPLE_LEDGER: LedgerRow[] = [
  { id: "k1", entryType: "UDHAAR_GIVEN", partyName: "Sharmaji", description: "Monthly groceries", amountInr: 180, settled: false, createdAtMs: ago(2) },
  { id: "k2", entryType: "UDHAAR_GIVEN", partyName: "Verma Stores", description: "Rice and dal on credit", amountInr: 340, settled: false, createdAtMs: ago(4) },
  { id: "k3", entryType: "UDHAAR_GIVEN", partyName: "Mrs. Iyer", description: "Tea and sugar", amountInr: 120, settled: false, createdAtMs: ago(1) },
  { id: "k4", entryType: "UDHAAR_GIVEN", partyName: "Deepak Gift Emporium", description: "Settled via UPI", amountInr: 260, settled: true, createdAtMs: ago(7) },
];
