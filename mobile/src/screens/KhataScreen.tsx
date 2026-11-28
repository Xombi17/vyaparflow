import React, { useMemo } from 'react';
import { Alert, Linking, ScrollView, Share, StyleSheet, Text, View } from 'react-native';
import { shareInvoicePdf, invoiceFromLedger } from '../util/invoice';
import { Button, Card, Empty, Pill, SectionTitle } from '../components/ui';
import { colors, radius } from '../theme';
import { useStore } from '../state/store';
import { formatInr, normalizeGstRate, round2 } from '../data/gst';

const DAY = 86_400_000;

export function KhataScreen() {
  const { ledger, profile, settleUdhaar } = useStore();

  const t = useMemo(() => {
    const sales = ledger.filter((l) => l.entryType === 'SALE');
    const costs = ledger.filter((l) => l.entryType === 'PURCHASE' || l.entryType === 'EXPENSE');
    const owed = ledger.filter((l) => l.entryType === 'UDHAAR_GIVEN' && !l.settled);
    const outputGst = round2(sales.reduce((s, l) => s + l.gstAmountInr, 0));
    const itc = round2(costs.reduce((s, l) => s + l.gstAmountInr, 0));
    const revenue = round2(sales.reduce((s, l) => s + l.amountInr, 0));
    const spent = round2(costs.reduce((s, l) => s + l.amountInr, 0));
    const days = Array.from({ length: 7 }, (_, i) => {
      const end = Date.now() - (6 - i) * DAY;
      const total = sales.filter((l) => l.createdAtMs > end - DAY && l.createdAtMs <= end).reduce((s, l) => s + l.amountInr, 0);
      return { label: new Date(end).toLocaleDateString('en-IN', { weekday: 'short' }), total };
    });
    return { sales, owed, outputGst, itc, revenue, spent, netGst: round2(outputGst - itc), days };
  }, [ledger]);

  const max = Math.max(1, ...t.days.map((d) => d.total));

  const invoice = async (l: (typeof ledger)[number]) => {
    if (!profile) return;
    const taxable = l.amountInr - l.gstAmountInr;
    const rate = taxable > 0 ? normalizeGstRate(Math.round((l.gstAmountInr / taxable) * 100)) : 0;
    try { await shareInvoicePdf(invoiceFromLedger(l, profile, rate)); } catch (e) { Alert.alert('Invoice failed', (e as Error).message); }
  };

  const remind = (party: string, amount: number) => {
    const msg = `Namaste ${party}, a friendly reminder of ${formatInr(amount)} pending at ${profile?.shopName}. Pay via UPI: ${profile?.upiId}. Thank you!`;
    Linking.openURL(`whatsapp://send?text=${encodeURIComponent(msg)}`).catch(() => Share.share({ message: msg }));
  };

  const shareGstr1 = () =>
    Share.share({
      message:
        `GSTR-1 summary · ${profile?.shopName} (${profile?.gstin})\n` +
        `Outward taxable supplies: ${formatInr(round2(t.revenue - t.outputGst))}\n` +
        `Output GST: ${formatInr(t.outputGst)}\nInput tax credit: ${formatInr(t.itc)}\nNet GST payable: ${formatInr(t.netGst)}\n` +
        `Estimate only. Verify with your CA before filing.`,
    });

  return (
    <ScrollView contentContainerStyle={{ padding: 18, paddingBottom: 30 }}>
      <Text style={styles.title}>Khata &amp; GST</Text>
      <Text style={styles.sub}>Sales, udhaar and tax in one ledger</Text>

      <View style={{ flexDirection: 'row', gap: 12, marginTop: 14 }}>
        <Stat label="Revenue" value={formatInr(t.revenue)} color={colors.emeraldVerified} />
        <Stat label="Costs" value={formatInr(t.spent)} color={colors.error} />
      </View>

      <SectionTitle>Last 7 days sales</SectionTitle>
      <Card>
        <View style={styles.chart}>
          {t.days.map((d, i) => (
            <View key={i} style={{ flex: 1, alignItems: 'center', justifyContent: 'flex-end' }}>
              <View style={{ width: 18, height: Math.max(4, (d.total / max) * 100), backgroundColor: colors.saffron, borderRadius: 6 }} />
              <Text style={styles.axis}>{d.label}</Text>
            </View>
          ))}
        </View>
      </Card>

      <SectionTitle>GSTR-1 readiness</SectionTitle>
      <Card>
        <Row k="Output GST (sales)" v={formatInr(t.outputGst)} />
        <Row k="Input tax credit" v={formatInr(t.itc)} />
        <Row k="Net GST payable" v={formatInr(t.netGst)} bold />
        <View style={{ height: 12 }} />
        <Button small kind="ghost" label="Share GSTR-1 summary" onPress={shareGstr1} />
        <Text style={styles.warn}>Estimates from your entries. Invoice PDFs and GSP filing are not in this beta.</Text>
      </Card>

      <SectionTitle>Udhaar pending · {formatInr(t.owed.reduce((s, l) => s + l.amountInr, 0))}</SectionTitle>
      {t.owed.length === 0 ? (
        <Empty title="Your khata is clean" subtitle="No pending udhaar right now." />
      ) : (
        t.owed.map((l) => (
          <Card key={l.id} style={{ marginBottom: 10 }}>
            <View style={{ flexDirection: 'row', justifyContent: 'space-between' }}>
              <Text style={styles.party}>{l.partyName}</Text>
              <Text style={[styles.amt, { color: colors.marigold }]}>{formatInr(l.amountInr)}</Text>
            </View>
            <Text style={styles.desc}>{l.description}</Text>
            <View style={{ flexDirection: 'row', gap: 8, marginTop: 10 }}>
              <View style={{ flex: 1 }}><Button small kind="ghost" label="WhatsApp reminder" onPress={() => remind(l.partyName, l.amountInr)} /></View>
              <View style={{ flex: 1 }}><Button small label="Mark settled" onPress={() => settleUdhaar(l.id)} /></View>
            </View>
          </Card>
        ))
      )}

      <SectionTitle>All entries</SectionTitle>
      {ledger.length === 0 ? (
        <Empty title="Ledger is empty" subtitle="Speak a sale or expense on the Voice OS tab to log it." />
      ) : (
        [...ledger].sort((a, b) => b.createdAtMs - a.createdAtMs).map((l) => {
          const money = l.entryType === 'SALE' || l.entryType === 'UDHAAR_RECEIVED' || (l.entryType === 'UDHAAR_GIVEN' && l.settled);
          return (
            <View key={l.id} style={styles.entry}>
              <View style={{ flex: 1 }}>
                <Text style={styles.party}>{l.partyName}</Text>
                <Text style={styles.desc} numberOfLines={2}>{l.description}</Text>
                <View style={{ flexDirection: 'row', gap: 6, marginTop: 6 }}>
                  <Pill label={l.entryType.replace('_', ' ')} tone={l.entryType === 'SALE' ? 'good' : l.entryType === 'UDHAAR_GIVEN' && !l.settled ? 'warn' : 'neutral'} />
                  {l.invoiceNumber && <Pill label={l.invoiceNumber} />}
                </View>
                {l.entryType === 'SALE' && (
                  <View style={{ marginTop: 8, alignSelf: 'flex-start' }}><Button small kind="ghost" label="GST invoice PDF" onPress={() => invoice(l)} /></View>
                )}
              </View>
              <Text style={[styles.amt, { color: money ? colors.emeraldVerified : colors.error }]}>
                {money ? '+' : '−'}{formatInr(l.amountInr)}
              </Text>
            </View>
          );
        })
      )}
    </ScrollView>
  );
}

function Stat({ label, value, color }: { label: string; value: string; color: string }) {
  return (
    <Card style={{ flex: 1, padding: 14 }}>
      <Text style={{ color: colors.inkSecondary, fontSize: 12, fontWeight: '600' }}>{label}</Text>
      <Text style={{ color, fontSize: 22, fontWeight: '800', marginTop: 4 }}>{value}</Text>
    </Card>
  );
}

function Row({ k, v, bold }: { k: string; v: string; bold?: boolean }) {
  return (
    <View style={{ flexDirection: 'row', justifyContent: 'space-between', paddingVertical: 5 }}>
      <Text style={{ color: colors.inkSecondary, fontWeight: bold ? '800' : '500' }}>{k}</Text>
      <Text style={{ color: colors.ink, fontWeight: bold ? '800' : '600' }}>{v}</Text>
    </View>
  );
}

const styles = StyleSheet.create({
  title: { fontSize: 28, fontWeight: '800', color: colors.ink },
  sub: { color: colors.inkSecondary, marginTop: 2 },
  chart: { flexDirection: 'row', height: 130, alignItems: 'flex-end' },
  axis: { color: colors.inkSecondary, fontSize: 11, marginTop: 6 },
  warn: { color: colors.marigold, fontSize: 11, marginTop: 10, lineHeight: 16 },
  party: { fontSize: 15, fontWeight: '700', color: colors.ink, flexShrink: 1 },
  desc: { color: colors.inkSecondary, marginTop: 3, fontSize: 13, lineHeight: 18 },
  amt: { fontSize: 16, fontWeight: '800' },
  entry: { flexDirection: 'row', gap: 10, backgroundColor: colors.card, borderRadius: radius.md, padding: 14, marginBottom: 8, borderWidth: 1, borderColor: colors.sandstoneVariant },
});
