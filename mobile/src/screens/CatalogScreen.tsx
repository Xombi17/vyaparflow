import React, { useMemo, useState } from 'react';
import { FlatList, Image, Pressable, ScrollView, StyleSheet, Text, TextInput, View } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { Card, Empty, Pill, tap } from '../components/ui';
import { colors, radius } from '../theme';
import { useStore } from '../state/store';
import { formatInr } from '../data/gst';
import { isLowStock } from '../data/stock';
import { useSheets } from '../state/sheets';

export function CatalogScreen() {
  const { products, updateStock } = useStore();
  const { open: openSheet } = useSheets();
  const [q, setQ] = useState('');
  const [cat, setCat] = useState<string>('All');
  const [open, setOpen] = useState<string | null>(null);

  const cats = useMemo(() => ['All', 'Low stock', ...Array.from(new Set(products.map((p) => p.category)))], [products]);
  const rows = useMemo(() => {
    const s = q.trim().toLowerCase();
    return products.filter((p) => {
      if (cat === 'Low stock' && !isLowStock(p)) return false;
      if (cat !== 'All' && cat !== 'Low stock' && p.category !== cat) return false;
      if (!s) return true;
      return [p.nameEnglish, p.nameRegional, p.skuCode, p.hsnCode].some((v) => v.toLowerCase().includes(s));
    });
  }, [products, q, cat]);

  return (
    <View style={{ flex: 1 }}>
      <View style={{ padding: 18, paddingBottom: 8 }}>
        <Text style={styles.title}>Catalog</Text>
        <Text style={styles.sub}>{products.length} items · tap a card for HSN, GST and variants</Text>
        <Pressable accessibilityLabel="Scan and speak a new item" onPress={() => { tap(); openSheet('catalog'); }} style={styles.scan}>
          <Ionicons name="camera" size={18} color="#fff" /><Text style={{ color: '#fff', fontWeight: '800' }}>Scan & speak new item</Text>
        </Pressable>
        <View style={styles.search}>
          <Ionicons name="search" size={18} color={colors.inkSecondary} />
          <TextInput
            value={q} onChangeText={setQ} placeholder="Search name, SKU or HSN" placeholderTextColor={colors.inkSecondary}
            style={{ flex: 1, color: colors.ink, fontSize: 15 }} accessibilityLabel="Search catalog"
          />
          {q ? <Pressable onPress={() => setQ('')} accessibilityLabel="Clear search"><Ionicons name="close-circle" size={18} color={colors.inkSecondary} /></Pressable> : null}
        </View>
        <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ gap: 8, paddingTop: 12 }}>
          {cats.map((c) => (
            <Pressable key={c} onPress={() => { tap(); setCat(c); }} style={[styles.chip, cat === c && styles.chipOn]}>
              <Text style={[styles.chipText, cat === c && { color: '#fff' }]}>{c}</Text>
            </Pressable>
          ))}
        </ScrollView>
      </View>
      <FlatList
        data={rows}
        keyExtractor={(p) => p.id}
        contentContainerStyle={{ padding: 18, paddingTop: 6, gap: 12 }}
        ListEmptyComponent={<Empty title="Nothing matches" subtitle="Try a different search, or add an item by voice from the Voice OS tab." />}
        renderItem={({ item: p }) => {
          const low = isLowStock(p);
          const expanded = open === p.id;
          return (
            <Pressable onPress={() => { tap(); setOpen(expanded ? null : p.id); }}>
              <Card>
                <View style={{ flexDirection: 'row', justifyContent: 'space-between', gap: 10 }}>
                  <View style={{ flex: 1 }}>
                    <Text style={styles.name}>{p.nameEnglish}</Text>
                    <Text style={styles.regional}>{p.nameRegional}</Text>
                  </View>
                  <Text style={styles.price}>{formatInr(p.priceInr)}</Text>
                </View>
                <View style={{ flexDirection: 'row', alignItems: 'center', marginTop: 12, justifyContent: 'space-between' }}>
                  <View style={{ flexDirection: 'row', gap: 6, flex: 1, flexWrap: 'wrap' }}>
                    <Pill label={low ? `LOW · ${p.stockQty} ${p.unit}` : `${p.stockQty} ${p.unit} in stock`} tone={low ? 'bad' : 'good'} />
                    <Pill label={`GST ${p.gstRatePercent}%`} />
                  </View>
                  <View style={styles.stepper}>
                    <Pressable accessibilityLabel={`Decrease stock of ${p.nameEnglish}`} onPress={() => { tap(); updateStock(p.id, -1); }} style={styles.stepBtn}>
                      <Ionicons name="remove" size={18} color={colors.emeraldMedium} />
                    </Pressable>
                    <Pressable accessibilityLabel={`Increase stock of ${p.nameEnglish}`} onPress={() => { tap(); updateStock(p.id, 1); }} style={styles.stepBtn}>
                      <Ionicons name="add" size={18} color={colors.emeraldMedium} />
                    </Pressable>
                  </View>
                </View>
                {expanded && (
                  <View style={styles.detail}>
                    {!!p.photoThumbnailBase64 && <Image source={{ uri: `data:image/jpeg;base64,${p.photoThumbnailBase64}` }} style={{ width: '100%', height: 160, borderRadius: 12, marginBottom: 10 }} resizeMode="cover" />}
                    <Text style={styles.detailLine}>SKU {p.skuCode} · HSN {p.hsnCode} · {p.category}</Text>
                    {p.variants.length > 0 && <Text style={styles.detailLine}>Variants: {p.variants.join(', ')}</Text>}
                    {!!p.seoDescriptionEn && <Text style={[styles.detailLine, { marginTop: 6 }]}>{p.seoDescriptionEn}</Text>}
                    <View style={{ flexDirection: 'row', gap: 6, marginTop: 10 }}>
                      <Pill label={p.ondcPublished ? 'ONDC: published' : 'ONDC: off'} tone={p.ondcPublished ? 'good' : 'neutral'} />
                      <Pill label={p.whatsappPublished ? 'WhatsApp: on' : 'WhatsApp: off'} tone={p.whatsappPublished ? 'good' : 'neutral'} />
                    </View>
                    <Text style={styles.simNote}>Publishing flags are simulated in this beta.</Text>
                  </View>
                )}
              </Card>
            </Pressable>
          );
        }}
      />
    </View>
  );
}

const styles = StyleSheet.create({
  title: { fontSize: 28, fontWeight: '800', color: colors.ink },
  sub: { color: colors.inkSecondary, marginTop: 2 },
  search: { flexDirection: 'row', alignItems: 'center', gap: 8, backgroundColor: colors.card, borderWidth: 1, borderColor: colors.outline, borderRadius: radius.pill, paddingHorizontal: 14, paddingVertical: 11, marginTop: 12 },
  scan: { flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 8, backgroundColor: colors.saffron, borderRadius: radius.pill, paddingVertical: 12, marginTop: 12 },
  chip: { paddingHorizontal: 14, paddingVertical: 8, borderRadius: radius.pill, backgroundColor: colors.sandstone },
  chipOn: { backgroundColor: colors.emeraldMedium },
  chipText: { color: colors.emeraldMedium, fontWeight: '700', fontSize: 13 },
  name: { fontSize: 16, fontWeight: '700', color: colors.ink },
  regional: { color: colors.inkSecondary, marginTop: 2 },
  price: { fontSize: 18, fontWeight: '800', color: colors.saffron },
  stepper: { flexDirection: 'row', gap: 6, marginLeft: 8 },
  stepBtn: { width: 34, height: 34, borderRadius: 17, backgroundColor: colors.emeraldTint, alignItems: 'center', justifyContent: 'center' },
  detail: { marginTop: 12, paddingTop: 12, borderTopWidth: 1, borderTopColor: colors.sandstoneVariant },
  detailLine: { color: colors.inkSecondary, lineHeight: 19, fontSize: 13 },
  simNote: { color: colors.marigold, fontSize: 11, marginTop: 8 },
});
