// Cloud multimodal AI through Firebase AI Logic, same models as android VyaparAiEngine.kt.
// Optional: enabled only when EXPO_PUBLIC_AI_ENABLED=true and Firebase is configured (needs App Check for iOS).
// Every function returns null on any failure so callers fall back to the offline path, like Android.
import { getAI, getGenerativeModel, GoogleAIBackend } from 'firebase/ai';
import { AI_ENABLED } from '../config';
import { getFirebase } from './firebase';
import { normalizeGstRate } from './gst';
import type { BillDraft } from './bill';

const PRIMARY = 'gemini-3.5-flash-lite';
const FALLBACK = 'gemini-3.8-flash';
const TIMEOUT_MS = 20_000;

export const AI_AVAILABLE = AI_ENABLED;

async function askJson(prompt: string, jpegBase64: string): Promise<Record<string, unknown> | null> {
  if (!AI_ENABLED) return null;
  const ai = getAI(getFirebase().app, { backend: new GoogleAIBackend() });
  for (const name of [PRIMARY, FALLBACK]) {
    try {
      const model = getGenerativeModel(ai, { model: name, generationConfig: { temperature: 0.15, responseMimeType: 'application/json' } });
      const run = model.generateContent([prompt, { inlineData: { mimeType: 'image/jpeg', data: jpegBase64 } } as never]);
      const res = await Promise.race([run, new Promise<never>((_, rej) => setTimeout(() => rej(new Error('timeout')), TIMEOUT_MS))]);
      return JSON.parse(res.response.text());
    } catch {
      /* try next model */
    }
  }
  return null;
}

export interface PhotoCatalogDraft {
  nameEnglish: string; nameRegional: string; category: string; priceInr?: number; stockQty?: number; unit: string;
  hsnCode: string; gstRatePercent: number; seoDescriptionEn: string; seoDescriptionRegional: string;
}

export async function catalogFromPhoto(jpegBase64: string, note: string, dialectName: string): Promise<PhotoCatalogDraft | null> {
  const j = await askJson(
    `You are VyaparFlow's Indian catalog assistant. Identify the product in the photo. Merchant note (may be Hindi/Hinglish/Marathi/Tamil): "${note}". ` +
      `Return JSON with nameEnglish, nameRegional (in ${dialectName}), category, priceInr (number, only if stated), stockQty (integer, only if stated), unit, ` +
      `hsnCode (4-8 digits), gstRatePercent (0/5/12/18/28), seoDescriptionEn, seoDescriptionRegional (in ${dialectName}), each description under 300 characters.`,
    jpegBase64,
  );
  if (!j || !j.nameEnglish) return null;
  const num = (v: unknown) => (typeof v === 'number' && isFinite(v) ? v : undefined);
  return {
    nameEnglish: String(j.nameEnglish).slice(0, 120),
    nameRegional: String(j.nameRegional ?? j.nameEnglish).slice(0, 120),
    category: String(j.category ?? 'General').slice(0, 50),
    priceInr: num(j.priceInr), stockQty: num(j.stockQty) != null ? Math.round(num(j.stockQty)!) : undefined,
    unit: String(j.unit ?? 'piece').slice(0, 24),
    hsnCode: String(j.hsnCode ?? '9999').replace(/\D/g, '') || '9999',
    gstRatePercent: normalizeGstRate(Number(j.gstRatePercent ?? 5)),
    seoDescriptionEn: String(j.seoDescriptionEn ?? j.nameEnglish).slice(0, 600),
    seoDescriptionRegional: String(j.seoDescriptionRegional ?? j.nameRegional ?? j.nameEnglish).slice(0, 600),
  };
}

export async function billFromPhoto(jpegBase64: string, note: string, dialectName: string): Promise<BillDraft | null> {
  const j = await askJson(
    `You are VyaparFlow's Indian GST Wholesale Bill Scanner. Extract supplierName, invoiceNumber, items (name, quantity, unitCostInr, 4-8 digit hsnCode, ` +
      `gstRatePercent 0/5/12/18/28), totalAmountInr, inputTaxCreditInr (claimable GST). ${note ? `Merchant note: "${note}". ` : ''}` +
      `Write notes as a one-sentence summary in ${dialectName}.`,
    jpegBase64,
  );
  const raw = (j?.items as Record<string, unknown>[] | undefined) ?? [];
  const items = raw
    .filter((i) => String(i.name ?? '').trim())
    .map((i) => ({
      name: String(i.name).trim().slice(0, 120),
      quantity: Math.min(1000, Math.max(1, Math.round(Number(i.quantity ?? 5)))),
      unitCostInr: Math.max(1, Number(i.unitCostInr ?? 250)),
      hsnCode: String(i.hsnCode ?? '6205').replace(/\D/g, '') || '6205',
      gstRatePercent: normalizeGstRate(Number(i.gstRatePercent ?? 5)),
    }));
  if (!j || items.length === 0) return null;
  return { supplierName: String(j.supplierName ?? 'Supplier').slice(0, 80), invoiceNumber: String(j.invoiceNumber ?? '').slice(0, 40), items, notes: String(j.notes ?? ''), source: 'cloud' };
}
