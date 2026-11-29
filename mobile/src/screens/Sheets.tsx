import { newPostingId } from '../data/repo';
import React, { useRef, useState } from 'react';
import { ActivityIndicator, Alert, Image, Pressable, StyleSheet, View } from 'react-native';
import { Text } from '../components/Text';
import QRCode from 'react-native-qrcode-svg';
import { Ionicons } from '@expo/vector-icons';
import { Button, Card, Pill, SectionTitle, tap } from '../components/ui';
import { Field, Sheet } from '../components/Sheet';
import { CameraCapture, catalogThumbnail, type Captured } from '../components/CameraCapture';
import { colors, radius } from '../theme';
import { useStore } from '../state/store';
import { useVoice } from '../util/voice';
import { shareInvoicePdf } from '../util/invoice';
import { draftProductFromText } from '../data/agent';
import { AI_AVAILABLE, billFromPhoto, catalogFromPhoto } from '../data/ai';
import { billItc, billTotal, lineTotal, matchCatalog, parseOfflineBill, type BillDraft } from '../data/bill';
import { formatInr, splitInclusiveGst } from '../data/gst';
import type { DialectTag } from '../types';

const SLABS = [0, 5, 12, 18, 28];
const DIALECTS: { tag: DialectTag; label: string }[] = [
  { tag: 'hi-IN', label: 'हिन्दी' }, { tag: 'mr-IN', label: 'मराठी' }, { tag: 'ta-IN', label: 'தமிழ்' }, { tag: 'en-IN', label: 'English' },
];
const DIALECT_NAME: Record<DialectTag, string> = { 'hi-IN': 'Hindi', 'mr-IN': 'Marathi', 'ta-IN': 'Tamil', 'en-IN': 'Indian English' };

function Chips<T extends string | number>({ options, value, onChange, label }: { options: { v: T; l: string }[]; value: T; onChange: (v: T) => void; label?: string }) {
  return (
    <View style={{ marginBottom: 12 }}>
      {label && <Text style={styles.label}>{label}</Text>}
      <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: 8 }}>
        {options.map((o) => (
          <Pressable key={String(o.v)} onPress={() => { tap(); onChange(o.v); }} style={[styles.chip, value === o.v && styles.chipOn]}>
            <Text style={[styles.chipText, value === o.v && { color: '#fff' }]}>{o.l}</Text>
          </Pressable>
        ))}
      </View>
    </View>
  );
}

/** Small mic that dictates into a text field using the same recognizer as the Voice OS tab. */
function DictateButton({ dialect, onText }: { dialect: DialectTag; onText: (t: string) => void }) {
  const v = useVoice({ dialect, onCommand: onText, soundbox: false });
  if (!v.available) return null;
  return (
    <View style={{ marginBottom: 12 }}>
      <Button small kind="ghost" label={v.state === 'listening' ? `Listening… ${v.partial}` : 'Dictate with microphone'} onPress={() => (v.state === 'listening' ? v.stop() : v.listenOnce())} />
      {v.error && <Text style={styles.err}>{v.error}</Text>}
    </View>
  );
}

// ─── Catalog capture: photo + voice → product ───────────────────────────────────────────────
export function CatalogCaptureSheet({ onClose }: { onClose: () => void }) {
  const { profile, addProduct } = useStore();
  const dialect = profile?.preferredDialect ?? 'hi-IN';
  const [cam, setCam] = useState(true);
  const [photo, setPhoto] = useState<Captured | null>(null);
  const [note, setNote] = useState('');
  const [busy, setBusy] = useState(false);
  const [f, setF] = useState({ nameEnglish: '', nameRegional: '', category: 'General', priceInr: '', stockQty: '1', unit: 'piece', hsnCode: '9999', gst: 5, seoEn: '', seoReg: '' });
  const [drafted, setDrafted] = useState(false);
  const [note2, setNote2] = useState<string | null>(null);

  const draft = async () => {
    setBusy(true); setNote2(null);
    let used = 'Drafted on this phone from your description.';
    const local = draftProductFromText(note);
    let d = { ...local, nameRegional: local.nameEnglish, seoDescriptionEn: local.nameEnglish, seoDescriptionRegional: local.nameEnglish } as Record<string, any>;
    if (photo && AI_AVAILABLE) {
      const ai = await catalogFromPhoto(photo.base64, note, DIALECT_NAME[dialect]);
      if (ai) { d = { ...d, ...ai, priceInr: ai.priceInr ?? local.priceInr, stockQty: ai.stockQty ?? local.stockQty }; used = 'Drafted by Gemini from your photo and note.'; }
      else used = 'Cloud AI unavailable, so this was drafted on the phone.';
    }
    setF({
      nameEnglish: d.nameEnglish ?? '', nameRegional: d.nameRegional ?? d.nameEnglish ?? '', category: d.category ?? 'General',
      priceInr: d.priceInr ? String(d.priceInr) : '', stockQty: String(d.stockQty ?? 1), unit: d.unit ?? 'piece', hsnCode: d.hsnCode ?? '9999',
      gst: d.gstRatePercent ?? 5, seoEn: d.seoDescriptionEn ?? '', seoReg: d.seoDescriptionRegional ?? '',
    });
    setNote2(used); setDrafted(true); setBusy(false);
  };

  const save = async () => {
    const price = parseFloat(f.priceInr);
    if (!f.nameEnglish.trim() || !(price >= 0) || f.priceInr === '') { Alert.alert('Check details', 'Add a name and a price in rupees.'); return; }
    setBusy(true);
    try {
      const thumb = photo ? await catalogThumbnail(photo.uri) : null;
      await addProduct({
        nameEnglish: f.nameEnglish.trim(), nameRegional: f.nameRegional.trim() || f.nameEnglish.trim(), category: f.category.trim() || 'General',
        priceInr: price, stockQty: Math.max(0, parseInt(f.stockQty, 10) || 0), unit: f.unit.trim() || 'piece', variants: [], hsnCode: f.hsnCode.trim() || '9999',
        gstRatePercent: f.gst, seoDescriptionEn: f.seoEn || f.nameEnglish, seoDescriptionRegional: f.seoReg || f.nameRegional || f.nameEnglish,
        ondcPublished: true, whatsappPublished: true, photoThumbnailBase64: thumb,
      });
      onClose();
    } catch (e) {
      Alert.alert('Could not save', (e as Error).message);
    } finally {
      setBusy(false);
    }
  };

  const set = (k: keyof typeof f) => (v: string) => setF((p) => ({ ...p, [k]: v }));

  return (
    <>
      <CameraCapture visible={cam} title="Photograph the product" hint="Fill the frame. You can skip the photo and describe it instead." onCancel={() => setCam(false)} onCaptured={(c) => { setPhoto(c); setCam(false); }} />
      <Sheet visible={!cam} title="Scan & speak a new item" onClose={onClose}>
        {photo ? <Image source={{ uri: photo.uri }} style={styles.photo} /> : (
          <Pressable onPress={() => setCam(true)} style={[styles.photo, styles.photoEmpty]}><Ionicons name="camera" size={30} color={colors.burgundy} /><Text style={{ color: colors.burgundy, fontWeight: '700', marginTop: 6 }}>Take photo</Text></Pressable>
        )}
        {photo && <Button small kind="ghost" label="Retake photo" onPress={() => setCam(true)} />}
        <View style={{ height: 14 }} />
        <Field label="Say or type the name, price and stock" value={note} onChangeText={setNote} multiline placeholder="Ye pure cotton kurta hai, 850 rupaye, 20 piece" />
        <DictateButton dialect={dialect} onText={(t) => setNote((n) => (n ? `${n} ${t}` : t))} />
        <Button label={busy ? 'Working…' : drafted ? 'Redraft' : 'Create draft'} kind={drafted ? 'ghost' : 'primary'} onPress={draft} disabled={busy || (!note.trim() && !photo)} />
        {busy && <ActivityIndicator style={{ marginTop: 10 }} color={colors.burgundy} />}
        {drafted && (
          <>
            <SectionTitle>Review before saving</SectionTitle>
            {note2 && <Text style={styles.note}>{note2} Check every field.</Text>}
            <Field label="Name (English)" value={f.nameEnglish} onChangeText={set('nameEnglish')} />
            <Field label={`Name (${DIALECT_NAME[dialect]})`} value={f.nameRegional} onChangeText={set('nameRegional')} />
            <View style={{ flexDirection: 'row', gap: 10 }}>
              <View style={{ flex: 1 }}><Field label="Price ₹" value={f.priceInr} onChangeText={set('priceInr')} keyboardType="decimal-pad" /></View>
              <View style={{ flex: 1 }}><Field label="Stock" value={f.stockQty} onChangeText={set('stockQty')} keyboardType="number-pad" /></View>
              <View style={{ flex: 1 }}><Field label="Unit" value={f.unit} onChangeText={set('unit')} /></View>
            </View>
            <Field label="Category" value={f.category} onChangeText={set('category')} />
            <Field label="HSN code" value={f.hsnCode} onChangeText={set('hsnCode')} keyboardType="number-pad" />
            <Chips label="GST slab" options={SLABS.map((s) => ({ v: s, l: `${s}%` }))} value={f.gst} onChange={(g) => setF((p) => ({ ...p, gst: g }))} />
            <Button label="Save to catalog" onPress={save} disabled={busy} />
          </>
        )}
      </Sheet>
    </>
  );
}

// ─── Supplier bill scanner ──────────────────────────────────────────────────────────────────
export function BillScannerSheet({ onClose }: { onClose: () => void }) {
  const { uid, profile, products, recordPurchase } = useStore();
  const posting = useRef<string | undefined>(undefined);
  const dialect = profile?.preferredDialect ?? 'hi-IN';
  const [cam, setCam] = useState(true);
  const [photo, setPhoto] = useState<Captured | null>(null);
  const [notes, setNotes] = useState('');
  const [bill, setBill] = useState<BillDraft | null>(null);
  const [busy, setBusy] = useState(false);
  const [saved, setSaved] = useState<string | null>(null);

  const scan = async () => {
    setBusy(true);
    let b: BillDraft | null = null;
    if (photo && AI_AVAILABLE) b = await billFromPhoto(photo.base64, notes, DIALECT_NAME[dialect]);
    if (!b) {
      b = parseOfflineBill(notes);
      if (photo && !notes.trim()) b = { ...b, notes: AI_AVAILABLE ? 'Cloud scan failed, so this is a SAMPLE bill. Type the lines instead.' : 'Photo text reading needs cloud AI, which is off. This is a SAMPLE bill. Type the bill lines to parse them.' };
    }
    posting.current = undefined; setSaved(null); setBill(b); setBusy(false);
  };

  const matches = bill ? bill.items.map((i) => matchCatalog(i.name, products)) : [];

  const save = async () => {
    if (!bill) return;
    setBusy(true);
    try {
      const stock = bill.items.flatMap((i, k) => (matches[k] ? [{ productId: matches[k]!.id, qty: i.quantity }] : []));
      if (uid) posting.current ??= newPostingId(uid);
      await recordPurchase({
        postingId: posting.current,
        supplierName: bill.supplierName, invoiceNumber: bill.invoiceNumber || `SUP-${posting.current ?? Date.now().toString().slice(-6)}`,
        description: `Supplier bill: ${bill.items.map((i) => `${i.quantity}x ${i.name}`).join(', ')}`.slice(0, 240),
        totalInr: billTotal(bill), itcInr: billItc(bill), stock,
      });
      setSaved(`Purchase logged. ${stock.length} catalog item${stock.length === 1 ? '' : 's'} restocked. ITC ${formatInr(billItc(bill))}.`);
    } catch (e) {
      Alert.alert('Could not save', (e as Error).message);
    } finally { setBusy(false); }
  };

  return (
    <>
      <CameraCapture visible={cam} title="Photograph the bill" hint="Lay the bill flat in good light." onCancel={() => setCam(false)} onCaptured={(c) => { setPhoto(c); setCam(false); }} />
      <Sheet visible={!cam} title="Supplier bill scanner" onClose={onClose}>
        {photo ? <Image source={{ uri: photo.uri }} style={[styles.photo, { height: 150 }]} resizeMode="cover" /> : null}
        <Button small kind="ghost" label={photo ? 'Retake photo' : 'Take photo'} onPress={() => setCam(true)} />
        <View style={{ height: 12 }} />
        <Field label="Bill lines (optional if cloud AI is on)" value={notes} onChangeText={setNotes} multiline placeholder={'Supplier: Jaipur Looms\n12 x cotton kurta 480 rs\n10 brass diya set 360 rs'} />
        <DictateButton dialect={dialect} onText={(t) => setNotes((n) => (n ? `${n}\n${t}` : t))} />
        <Button label={busy ? 'Scanning…' : bill ? 'Scan again' : 'Scan bill'} kind={bill ? 'ghost' : 'primary'} onPress={scan} disabled={busy} />
        {bill && (
          <>
            <SectionTitle>{bill.supplierName}</SectionTitle>
            <Pill label={bill.source === 'cloud' ? 'READ BY GEMINI' : 'PARSED ON PHONE'} tone={bill.source === 'cloud' ? 'good' : 'warn'} />
            <Text style={styles.note}>{bill.notes}</Text>
            {bill.items.map((i, k) => (
              <Card key={k} style={{ marginTop: 10, padding: 12 }}>
                <Text style={{ fontWeight: '700', color: colors.ink }}>{i.name}</Text>
                <Text style={{ color: colors.soft, marginTop: 2 }}>{i.quantity} × {formatInr(i.unitCostInr)} = {formatInr(lineTotal(i))} · HSN {i.hsnCode} · GST {i.gstRatePercent}%</Text>
                <Text style={{ color: matches[k] ? colors.ok : colors.warn, marginTop: 4, fontSize: 12, fontWeight: '700' }}>
                  {matches[k] ? `Restocks: ${matches[k]!.nameEnglish}` : 'Not in catalog (stock not changed)'}
                </Text>
              </Card>
            ))}
            <Card style={{ marginTop: 12 }}>
              <Row k="Bill total" v={formatInr(billTotal(bill))} />
              <Row k="Input tax credit" v={formatInr(billItc(bill))} bold />
            </Card>
            {saved ? <Text style={[styles.note, { color: colors.ok, fontWeight: '700' }]}>{saved}</Text> : (
              <View style={{ marginTop: 12 }}><Button label="Log purchase & restock" onPress={save} disabled={busy} /></View>
            )}
          </>
        )}
      </Sheet>
    </>
  );
}

// ─── UPI QR counter POS ─────────────────────────────────────────────────────────────────────
export function UpiQrSheet({ onClose }: { onClose: () => void }) {
  const { uid, profile, recordSale } = useStore();
  const posting = useRef<string | undefined>(undefined);
  const [amount, setAmount] = useState('');
  const [gst, setGst] = useState(5);
  const [item, setItem] = useState('');
  const [done, setDone] = useState<null | { total: number; invoice: string; ledgerId: string }>(null);
  const [busy, setBusy] = useState(false);
  if (!profile) return null;

  const slug = profile.shopName.toLowerCase().replace(/[^a-z0-9]/g, '').slice(0, 14) || 'vyaparflow';
  const vpa = profile.upiId.trim() || `${slug}@upi`;
  const placeholderVpa = !profile.upiId.trim();
  const amt = Math.min(100000, Math.max(0, parseFloat(amount) || 0));
  const uri = `upi://pay?pa=${encodeURIComponent(vpa)}&pn=${encodeURIComponent(profile.shopName.trim().slice(0, 24) || 'VyaparFlow Store')}&cu=INR${amt > 0 ? `&am=${amt.toFixed(2)}` : ''}`;
  const [taxable, gstAmt] = splitInclusiveGst(amt, gst);

  const received = async () => {
    if (amt <= 0) return;
    setBusy(true);
    try {
      if (uid) posting.current ??= newPostingId(uid);
      const e = await recordSale({ postingId: posting.current, partyName: 'UPI counter customer', description: item.trim() || 'Counter sale (UPI QR)', amountInr: amt, gstRatePercent: gst, paymentMode: 'UPI' });
      setDone({ total: amt, invoice: e.invoiceNumber ?? '', ledgerId: e.id });
    } catch (e) { Alert.alert('Could not save', (e as Error).message); } finally { setBusy(false); }
  };

  const invoice = async () => {
    try {
      await shareInvoicePdf({ profile, invoiceNumber: done!.invoice, dateMs: Date.now(), buyerName: 'UPI counter customer', description: item.trim() || 'Counter sale (UPI QR)', hsnCode: '9999', gstRatePercent: gst, quantity: 1, totalInr: done!.total, paymentMode: 'UPI' });
    } catch (e) { Alert.alert('Invoice failed', (e as Error).message); }
  };

  return (
    <Sheet visible title="UPI QR counter" onClose={onClose}>
      <Field label="Amount ₹ (GST inclusive)" value={amount} onChangeText={(t) => { setAmount(t); posting.current = undefined; setDone(null); }} keyboardType="decimal-pad" placeholder="e.g. 850" />
      <Field label="Item (optional)" value={item} onChangeText={setItem} placeholder="Cotton kurta" />
      <Chips label="GST slab" options={SLABS.map((s) => ({ v: s, l: `${s}%` }))} value={gst} onChange={setGst} />
      <View style={styles.qrBox}>
        <QRCode value={uri} size={210} backgroundColor="#fff" color="#3a1517" />
        <Text style={styles.vpa}>{vpa}</Text>
        {amt > 0 && <Text style={styles.qrAmt}>{formatInr(amt)}</Text>}
      </View>
      {amt > 0 && <Text style={styles.note}>Taxable {formatInr(taxable)} + GST {formatInr(gstAmt)} ({gst}%)</Text>}
      {placeholderVpa && <Text style={[styles.note, { color: colors.bad }]}>No UPI ID in your profile, so this QR uses a placeholder. Add your real UPI ID in Shop profile before using it with customers.</Text>}
      <Text style={styles.note}>Payment is not verified automatically in this beta. Confirm the credit in your UPI app before tapping the button below.</Text>
      {done ? (
        <>
          <Card style={{ backgroundColor: colors.okTint, marginTop: 8 }}><Text style={{ color: colors.maroon, fontWeight: '800' }}>✓ Sale of {formatInr(done.total)} logged · {done.invoice}</Text></Card>
          <View style={{ height: 10 }} />
          <Button label="Share GST invoice PDF" onPress={invoice} />
        </>
      ) : (
        <View style={{ marginTop: 8 }}><Button label={busy ? 'Saving…' : 'Payment received · log sale'} onPress={received} disabled={amt <= 0 || busy} /></View>
      )}
    </Sheet>
  );
}

// ─── Shop profile ───────────────────────────────────────────────────────────────────────────
export function ProfileSheet({ onClose }: { onClose: () => void }) {
  const { profile, saveProfile, signOut, mode, sync, syncError } = useStore();
  const [f, setF] = useState(() => ({
    shopName: profile?.shopName ?? '', ownerName: profile?.ownerName ?? '', city: profile?.city ?? '', businessCategory: profile?.businessCategory ?? '',
    gstin: profile?.gstin ?? '', udyamNumber: profile?.udyamNumber ?? '', upiId: profile?.upiId ?? '', preferredDialect: profile?.preferredDialect ?? 'hi-IN',
  }));
  const [busy, setBusy] = useState(false);
  const set = (k: keyof typeof f) => (v: string) => setF((p) => ({ ...p, [k]: v }));

  const save = async () => {
    setBusy(true);
    try { await saveProfile(f); onClose(); } catch (e) { Alert.alert('Could not save', (e as Error).message); } finally { setBusy(false); }
  };

  return (
    <Sheet visible title="Shop profile" onClose={onClose}>
      <Pill label={mode === 'live' ? `SYNCED ACCOUNT · ${sync.toUpperCase()}` : 'DEMO STORE · FICTIONAL DATA'} tone={mode === 'live' ? 'good' : 'saffron'} />
      {syncError && <Text style={styles.err}>{syncError}</Text>}
      <View style={{ height: 14 }} />
      <Field label="Shop name" value={f.shopName} onChangeText={set('shopName')} />
      <Field label="Owner name" value={f.ownerName} onChangeText={set('ownerName')} />
      <Field label="City" value={f.city} onChangeText={set('city')} />
      <Field label="Business category" value={f.businessCategory} onChangeText={set('businessCategory')} />
      <Field label="GSTIN" value={f.gstin} onChangeText={set('gstin')} autoCapitalize="characters" />
      <Field label="Udyam number" value={f.udyamNumber} onChangeText={set('udyamNumber')} autoCapitalize="characters" />
      <Field label="UPI ID (used for the QR)" value={f.upiId} onChangeText={set('upiId')} autoCapitalize="none" placeholder="shop@upi" />
      <Chips label="Voice language" options={DIALECTS.map((d) => ({ v: d.tag as string, l: d.label }))} value={f.preferredDialect as string} onChange={(v) => setF((p) => ({ ...p, preferredDialect: v as DialectTag }))} />
      <Button label={busy ? 'Saving…' : 'Save profile'} onPress={save} disabled={busy} />
      <View style={{ height: 10 }} />
      <Button label="Sign out" kind="danger" onPress={async () => { onClose(); await signOut(); }} />
    </Sheet>
  );
}

function Row({ k, v, bold }: { k: string; v: string; bold?: boolean }) {
  return (
    <View style={{ flexDirection: 'row', justifyContent: 'space-between', paddingVertical: 5 }}>
      <Text style={{ color: colors.soft, fontWeight: bold ? '800' : '500' }}>{k}</Text>
      <Text style={{ color: colors.ink, fontWeight: bold ? '800' : '600' }}>{v}</Text>
    </View>
  );
}

const styles = StyleSheet.create({
  label: { color: colors.muted, fontSize: 13, fontWeight: '500', marginBottom: 6 },
  chip: { paddingHorizontal: 16, paddingVertical: 9, borderRadius: radius.chip, backgroundColor: colors.chip },
  chipOn: { backgroundColor: colors.burgundy },
  chipText: { color: colors.ink, fontSize: 15 },
  photo: { width: '100%', height: 220, borderRadius: radius.table, marginBottom: 10 },
  photoEmpty: { backgroundColor: colors.chip, borderWidth: 1, borderColor: colors.line, alignItems: 'center', justifyContent: 'center' },
  note: { color: colors.soft, fontSize: 12, lineHeight: 18, marginTop: 8 },
  err: { color: colors.bad, fontSize: 12, marginTop: 6 },
  qrBox: { alignSelf: 'center', alignItems: 'center', backgroundColor: '#fff', padding: 20, borderRadius: radius.table, borderWidth: 1, borderColor: colors.line, marginTop: 6 },
  vpa: { marginTop: 10, color: colors.soft, fontWeight: '600' },
  qrAmt: { marginTop: 4, fontSize: 24, fontWeight: '800', color: colors.burgundy },
});
