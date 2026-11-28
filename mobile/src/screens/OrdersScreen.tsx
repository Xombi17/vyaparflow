import React, { useState } from 'react';
import { Alert, FlatList, Pressable, ScrollView, StyleSheet, Text, View } from 'react-native';
import { shareInvoicePdf } from '../util/invoice';
import { Button, Card, Empty, Pill } from '../components/ui';
import { colors, radius } from '../theme';
import { useStore } from '../state/store';
import { formatInr } from '../data/gst';
import type { OrderStatus } from '../types';

const FILTERS: { key: OrderStatus | 'ALL'; label: string }[] = [
  { key: 'ALL', label: 'All' },
  { key: 'NEW', label: 'New' },
  { key: 'PICKUP_SCHEDULED', label: 'Pickup' },
  { key: 'DISPATCHED', label: 'Dispatched' },
  { key: 'DELIVERED', label: 'Delivered' },
];

const TONE: Record<OrderStatus, 'saffron' | 'warn' | 'neutral' | 'good' | 'bad'> = {
  NEW: 'saffron', PICKUP_SCHEDULED: 'warn', DISPATCHED: 'neutral', DELIVERED: 'good', CANCELLED: 'bad',
};
const LABEL: Record<OrderStatus, string> = {
  NEW: 'NEW', PICKUP_SCHEDULED: 'PICKUP SCHEDULED', DISPATCHED: 'DISPATCHED', DELIVERED: 'DELIVERED', CANCELLED: 'CANCELLED',
};
const ACTION: Partial<Record<OrderStatus, string>> = {
  NEW: 'Book pickup (10 AM)', PICKUP_SCHEDULED: 'Mark dispatched', DISPATCHED: 'Mark delivered',
};

export function OrdersScreen() {
  const { orders, advanceOrder, cancelOrder, profile } = useStore();
  const invoice = async (o: (typeof orders)[number]) => {
    if (!profile) return;
    try {
      await shareInvoicePdf({ profile, invoiceNumber: o.orderNumber, dateMs: Date.now(), buyerName: o.buyerName, buyerCity: o.buyerCity, description: o.productName, hsnCode: o.hsnCode, gstRatePercent: o.gstRatePercent, quantity: o.quantity, totalInr: o.totalAmountInr, paymentMode: o.paymentMode });
    } catch (e) { Alert.alert('Invoice failed', (e as Error).message); }
  };
  const [filter, setFilter] = useState<OrderStatus | 'ALL'>('ALL');
  const rows = orders.filter((o) => filter === 'ALL' || o.status === filter);

  return (
    <View style={{ flex: 1 }}>
      <View style={{ padding: 18, paddingBottom: 8 }}>
        <Text style={styles.title}>Orders</Text>
        <Text style={styles.sub}>ONDC and WhatsApp orders. Courier booking is simulated in this beta.</Text>
        <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ gap: 8, paddingTop: 12 }}>
          {FILTERS.map((f) => (
            <Pressable key={f.key} onPress={() => setFilter(f.key)} style={[styles.chip, filter === f.key && styles.chipOn]}>
              <Text style={[styles.chipText, filter === f.key && { color: '#fff' }]}>{f.label}</Text>
            </Pressable>
          ))}
        </ScrollView>
      </View>
      <FlatList
        data={rows}
        keyExtractor={(o) => o.id}
        contentContainerStyle={{ padding: 18, paddingTop: 6, gap: 12 }}
        ListEmptyComponent={<Empty title="No orders here" subtitle="Incoming ONDC and WhatsApp orders will show up in this list." />}
        renderItem={({ item: o }) => (
          <Card>
            <View style={{ flexDirection: 'row', justifyContent: 'space-between' }}>
              <Text style={styles.num}>{o.orderNumber}</Text>
              <Pill label={LABEL[o.status]} tone={TONE[o.status]} />
            </View>
            <Text style={styles.buyer}>{o.buyerName} · {o.buyerCity}</Text>
            <Text style={styles.product}>{o.quantity} × {o.productName}</Text>
            <View style={styles.amountRow}>
              <Text style={styles.total}>{formatInr(o.totalAmountInr)}</Text>
              <Text style={styles.gst}>incl. GST {formatInr(o.gstAmountInr)} ({o.gstRatePercent}%)</Text>
            </View>
            <View style={{ flexDirection: 'row', gap: 6, marginTop: 8 }}>
              <Pill label={o.channel} />
              <Pill label={o.paymentMode.replace('_', ' ')} tone="good" />
            </View>
            {o.trackingId && (
              <Text style={styles.track}>{o.courierPartner} · {o.pickupSlot} · AWB {o.trackingId}</Text>
            )}
            {o.status !== 'CANCELLED' && (
              <View style={{ marginTop: 10, alignSelf: 'flex-start' }}><Button small kind="ghost" label="GST invoice PDF" onPress={() => invoice(o)} /></View>
            )}
            {ACTION[o.status] && (
              <View style={{ flexDirection: 'row', gap: 8, marginTop: 12 }}>
                <View style={{ flex: 1 }}><Button small label={ACTION[o.status]!} onPress={() => advanceOrder(o.id)} /></View>
                {o.status === 'NEW' && <Button small kind="danger" label="Cancel" onPress={() => cancelOrder(o.id)} />}
              </View>
            )}
          </Card>
        )}
      />
    </View>
  );
}

const styles = StyleSheet.create({
  title: { fontSize: 28, fontWeight: '800', color: colors.ink },
  sub: { color: colors.inkSecondary, marginTop: 2, lineHeight: 19 },
  chip: { paddingHorizontal: 14, paddingVertical: 8, borderRadius: radius.pill, backgroundColor: colors.sandstone },
  chipOn: { backgroundColor: colors.emeraldMedium },
  chipText: { color: colors.emeraldMedium, fontWeight: '700', fontSize: 13 },
  num: { fontWeight: '800', color: colors.ink, fontSize: 14 },
  buyer: { color: colors.ink, fontSize: 16, fontWeight: '700', marginTop: 8 },
  product: { color: colors.inkSecondary, marginTop: 2 },
  amountRow: { flexDirection: 'row', alignItems: 'baseline', gap: 8, marginTop: 8 },
  total: { fontSize: 20, fontWeight: '800', color: colors.saffron },
  gst: { color: colors.inkSecondary, fontSize: 12 },
  track: { color: colors.emeraldMedium, fontSize: 12, marginTop: 10, fontWeight: '600' },
});
