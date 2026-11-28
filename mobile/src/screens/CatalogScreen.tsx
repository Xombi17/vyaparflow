import React, { useMemo, useState } from 'react';
import { FlatList, Image, Pressable, ScrollView, StyleSheet, View } from 'react-native';
import { Text, TextInput } from '../components/Text';
import { Ionicons } from '@expo/vector-icons';
import { Button, Chip, Empty, Pill, ScreenHead, tap } from '../components/ui';
import { colors, radius } from '../theme';
import { useStore } from '../state/store';
import { formatInr } from '../data/gst';
import { isLowStock } from '../data/stock';
import { useSheets } from '../state/sheets';

/** Catalog laid out like the web dashboard table: search, chips, bordered rows with square steppers. */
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

  const header = (
    <View style={{ paddingBottom: 6 }}>
      <ScreenHead title="Catalog" sub={`${products.length} items · tap a row for HSN, GST and variants`} />
      <View style={{ height: 14 }} />
      <Button label="Scan & speak a new item" onPress={() => openSheet('catalog')} />
      <View style={styles.search}>
        <Ionicons name="search" size={18} color={colors.muted} />
        <TextInput
          value={q} onChangeText={setQ} placeholder="Search name, SKU or HSN" placeholderTextColor={colors.muted}
          style={{ flex: 1, color: colors.ink, fontSize: 16, paddingVertical: 14 }} accessibilityLabel="Search catalog"
        />
        {q ? <Pressable onPress={() => setQ('')} accessibilityLabel="Clear search"><Ionicons name="close-circle" size={18} color={colors.muted} /></Pressable> : null}
      </View>
      <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ gap: 8, paddingTop: 14 }}>
        {cats.map((c) => <Chip key={c} label={c} on={cat === c} onPress={() => setCat(c)} />)}
      </ScrollView>
    </View>
  );

  return (
    <FlatList
      data={rows}
      keyExtractor={(p) => p.id}
      ListHeaderComponent={header}
      contentContainerStyle={{ padding: 18, paddingBottom: 30 }}
      showsVerticalScrollIndicator={false}
      ListEmptyComponent={<Empty title="Nothing matches" subtitle="Try a different search, or add an item by voice from the Voice OS tab." />}
      renderItem={({ item: p, index }) => {
        const low = isLowStock(p);
        const expanded = open === p.id;
        const first = index === 0, last = index === rows.length - 1;
        return (
          <Pressable onPress={() => { tap(); setOpen(expanded ? null : p.id); }} style={[styles.row, first && styles.rowFirst, last && styles.rowLast]}>
            <View style={{ flexDirection: 'row', justifyContent: 'space-between', gap: 10 }}>
              <View style={{ flex: 1 }}>
                <Text style={styles.name}>{p.nameEnglish}</Text>
                <Text style={styles.regional}>{p.nameRegional}</Text>
              </View>
              <Text style={styles.price}>{formatInr(p.priceInr)}</Text>
            </View>
            <View style={{ flexDirection: 'row', alignItems: 'center', marginTop: 12, justifyContent: 'space-between' }}>
              <View style={{ flexDirection: 'row', gap: 6, flex: 1, flexWrap: 'wrap' }}>
                <Pill label={low ? `LOW · ${p.stockQty} ${p.unit}` : `${p.stockQty} ${p.unit}`} tone={low ? 'warn' : 'good'} />
                <Pill label={`GST ${p.gstRatePercent}%`} />
              </View>
              <View style={styles.stepper}>
                <Pressable accessibilityLabel={`Decrease stock of ${p.nameEnglish}`} onPress={() => { tap(); updateStock(p.id, -1); }} style={styles.stepBtn}>
                  <Ionicons name="remove" size={18} color={colors.ink} />
                </Pressable>
                <Pressable accessibilityLabel={`Increase stock of ${p.nameEnglish}`} onPress={() => { tap(); updateStock(p.id, 1); }} style={styles.stepBtn}>
                  <Ionicons name="add" size={18} color={colors.ink} />
                </Pressable>
              </View>
            </View>
            {expanded && (
              <View style={styles.detail}>
                {!!p.photoThumbnailBase64 && <Image source={{ uri: `data:image/jpeg;base64,${p.photoThumbnailBase64}` }} style={{ width: '100%', height: 160, borderRadius: radius.btn, marginBottom: 10 }} resizeMode="cover" />}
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
          </Pressable>
        );
      }}
    />
  );
}

const styles = StyleSheet.create({
  search: { flexDirection: 'row', alignItems: 'center', gap: 10, backgroundColor: colors.field, borderWidth: 1, borderColor: colors.line, borderRadius: radius.btn, paddingHorizontal: 16, marginTop: 12 },
  row: { backgroundColor: colors.paper, borderLeftWidth: 1, borderRightWidth: 1, borderTopWidth: 1, borderColor: colors.line, padding: 18 },
  rowFirst: { borderTopLeftRadius: radius.table, borderTopRightRadius: radius.table },
  rowLast: { borderBottomLeftRadius: radius.table, borderBottomRightRadius: radius.table, borderBottomWidth: 1 },
  name: { fontSize: 17, fontWeight: '500', color: colors.ink, lineHeight: 22 },
  regional: { color: colors.muted, marginTop: 2, fontSize: 14 },
  price: { fontSize: 17, fontWeight: '700', color: colors.ink },
  stepper: { flexDirection: 'row', gap: 8, marginLeft: 8 },
  stepBtn: { width: 34, height: 34, borderRadius: radius.chip, borderWidth: 1, borderColor: colors.line, backgroundColor: colors.field, alignItems: 'center', justifyContent: 'center' },
  detail: { marginTop: 14, paddingTop: 14, borderTopWidth: 1, borderTopColor: colors.line },
  detailLine: { color: colors.soft, lineHeight: 20, fontSize: 14 },
  simNote: { color: colors.warnText, fontSize: 12, marginTop: 8 },
});
