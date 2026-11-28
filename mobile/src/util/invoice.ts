// GST tax invoice PDF (HTML -> PDF with expo-print, shared via the iOS share sheet). Mirrors android GstInvoicePdfGenerator.
import * as Print from 'expo-print';
import * as Sharing from 'expo-sharing';
import { formatInr, round2, splitInclusiveGst } from '../data/gst';
import type { LedgerEntry, MerchantProfile } from '../types';

const esc = (s: string) => s.replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]!));

export interface InvoiceInput {
  profile: MerchantProfile;
  invoiceNumber: string;
  dateMs: number;
  buyerName: string;
  buyerCity?: string;
  description: string;
  hsnCode: string;
  gstRatePercent: number;
  quantity: number;
  totalInr: number; // GST-inclusive
  paymentMode: string;
}

export function invoiceFromLedger(l: LedgerEntry, profile: MerchantProfile, gstRatePercent: number): InvoiceInput {
  return {
    profile, invoiceNumber: l.invoiceNumber ?? l.id.slice(0, 10).toUpperCase(), dateMs: l.createdAtMs, buyerName: l.partyName,
    description: l.description, hsnCode: l.hsnCode ?? '9999', gstRatePercent, quantity: 1, totalInr: l.amountInr, paymentMode: l.paymentMode,
  };
}

export function buildInvoiceHtml(i: InvoiceInput): string {
  const [taxable, gst] = splitInclusiveGst(i.totalInr, i.gstRatePercent);
  const half = round2(gst / 2);
  const rate = i.gstRatePercent / 2;
  const date = new Date(i.dateMs).toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' });
  return `<!doctype html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<style>
  body{font-family:"Inter Tight",-apple-system,Helvetica,Arial,sans-serif;color:#1d1210;margin:32px;font-size:13px}
  h1{margin:0;font-size:22px;color:#3a1517} .muted{color:#6d675c} .row{display:flex;justify-content:space-between;gap:24px}
  .tag{background:#eadbd6;color:#6e2c33;padding:3px 10px;border-radius:12px;font-weight:700;font-size:11px}
  table{width:100%;border-collapse:collapse;margin-top:18px} th{background:#3a1517;color:#fff;text-align:left;padding:8px;font-size:12px}
  td{padding:8px;border-bottom:1px solid #d9d4c5} td.r,th.r{text-align:right}
  .sum{margin-left:auto;width:260px;margin-top:14px} .sum div{display:flex;justify-content:space-between;padding:4px 0}
  .tot{border-top:2px solid #3a1517;font-weight:800;font-size:15px;margin-top:4px;padding-top:8px!important}
  .foot{margin-top:36px;font-size:11px;color:#6d675c}
</style></head><body>
  <div class="row"><div><h1>${esc(i.profile.shopName)}</h1>
    <div class="muted">${esc(i.profile.ownerName)} · ${esc(i.profile.city)}</div>
    ${i.profile.gstin ? `<div>GSTIN: <b>${esc(i.profile.gstin)}</b></div>` : ''}
    ${i.profile.upiId ? `<div class="muted">UPI: ${esc(i.profile.upiId)}</div>` : ''}</div>
    <div style="text-align:right"><span class="tag">TAX INVOICE</span><div style="margin-top:8px">No. <b>${esc(i.invoiceNumber)}</b></div><div class="muted">${date}</div></div></div>
  <div style="margin-top:20px"><div class="muted">Billed to</div><b>${esc(i.buyerName)}</b>${i.buyerCity ? ` · ${esc(i.buyerCity)}` : ''}</div>
  <table><tr><th>Description</th><th>HSN</th><th class="r">Qty</th><th class="r">Taxable</th><th class="r">GST %</th><th class="r">Total</th></tr>
    <tr><td>${esc(i.description)}</td><td>${esc(i.hsnCode)}</td><td class="r">${i.quantity}</td><td class="r">${formatInr(taxable)}</td>
    <td class="r">${i.gstRatePercent}%</td><td class="r">${formatInr(i.totalInr)}</td></tr></table>
  <div class="sum"><div><span>Taxable value</span><span>${formatInr(taxable)}</span></div>
    <div><span>CGST (${rate}%)</span><span>${formatInr(half)}</span></div>
    <div><span>SGST (${rate}%)</span><span>${formatInr(round2(gst - half))}</span></div>
    <div class="tot"><span>Total (incl. GST)</span><span>${formatInr(i.totalInr)}</span></div>
    <div class="muted"><span>Payment</span><span>${esc(i.paymentMode)}</span></div></div>
  <div class="foot">Computer-generated invoice from VyaparFlow. Intra-state supply assumed (CGST + SGST). Verify tax details with your CA before filing.</div>
</body></html>`;
}

/** Create the PDF and open the iOS share sheet (Save to Files, WhatsApp, Mail). Returns the local file URI. */
export async function shareInvoicePdf(i: InvoiceInput): Promise<string> {
  const { uri } = await Print.printToFileAsync({ html: buildInvoiceHtml(i), width: 595, height: 842 });
  if (await Sharing.isAvailableAsync()) {
    await Sharing.shareAsync(uri, { mimeType: 'application/pdf', UTI: 'com.adobe.pdf', dialogTitle: `Invoice ${i.invoiceNumber}` });
  }
  return uri;
}
