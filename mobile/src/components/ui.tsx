import React from 'react';
import { Pressable, StyleSheet, Text, View, type ViewStyle } from 'react-native';
import * as Haptics from 'expo-haptics';
import { colors, radius, shadow } from '../theme';

export const tap = () => Haptics.impactAsync(Haptics.ImpactFeedbackStyle.Light).catch(() => {});

export function Card({ children, style }: { children: React.ReactNode; style?: ViewStyle }) {
  return <View style={[styles.card, style]}>{children}</View>;
}

export function Pill({ label, tone = 'neutral' }: { label: string; tone?: 'neutral' | 'good' | 'warn' | 'bad' | 'saffron' }) {
  const t = {
    neutral: [colors.sandstone, colors.inkSecondary],
    good: [colors.emeraldTint, colors.emeraldVerified],
    warn: [colors.marigoldContainer, colors.marigold],
    bad: [colors.errorContainer, colors.error],
    saffron: [colors.saffronContainer, colors.saffron],
  }[tone];
  return (
    <View style={[styles.pill, { backgroundColor: t[0] }]}>
      <Text style={[styles.pillText, { color: t[1] }]}>{label}</Text>
    </View>
  );
}

export function Button({
  label, onPress, kind = 'primary', small, disabled,
}: { label: string; onPress: () => void; kind?: 'primary' | 'ghost' | 'danger' | 'light'; small?: boolean; disabled?: boolean }) {
  const bg = kind === 'primary' ? colors.saffron : kind === 'danger' ? colors.errorContainer : 'transparent';
  const fg = kind === 'primary' || kind === 'light' ? '#fff' : kind === 'danger' ? colors.error : colors.emeraldMedium;
  return (
    <Pressable
      accessibilityRole="button"
      disabled={disabled}
      onPress={() => { tap(); onPress(); }}
      style={({ pressed }) => [
        styles.btn, small && styles.btnSmall,
        { backgroundColor: bg, opacity: disabled ? 0.4 : pressed ? 0.8 : 1 },
        kind === 'ghost' && { borderWidth: 1, borderColor: colors.outline },
        kind === 'light' && { borderWidth: 1, borderColor: 'rgba(255,255,255,0.6)' },
      ]}
    >
      <Text style={[styles.btnText, small && { fontSize: 13 }, { color: fg }]}>{label}</Text>
    </Pressable>
  );
}

export function SectionTitle({ children, right }: { children: React.ReactNode; right?: React.ReactNode }) {
  return (
    <View style={styles.sectionRow}>
      <Text style={styles.section}>{children}</Text>
      {right}
    </View>
  );
}

export function Empty({ title, subtitle }: { title: string; subtitle: string }) {
  return (
    <View style={{ padding: 32, alignItems: 'center' }}>
      <Text style={{ fontSize: 17, fontWeight: '700', color: colors.ink, textAlign: 'center' }}>{title}</Text>
      <Text style={{ marginTop: 6, color: colors.inkSecondary, textAlign: 'center', lineHeight: 20 }}>{subtitle}</Text>
    </View>
  );
}

const styles = StyleSheet.create({
  card: { backgroundColor: colors.card, borderRadius: radius.lg, padding: 16, borderWidth: 1, borderColor: colors.sandstoneVariant, ...shadow },
  pill: { paddingHorizontal: 10, paddingVertical: 4, borderRadius: radius.pill, alignSelf: 'flex-start' },
  pillText: { fontSize: 11, fontWeight: '700', letterSpacing: 0.3 },
  btn: { paddingVertical: 14, paddingHorizontal: 20, borderRadius: radius.pill, alignItems: 'center', justifyContent: 'center' },
  btnSmall: { paddingVertical: 8, paddingHorizontal: 14 },
  btnText: { fontSize: 15, fontWeight: '700' },
  sectionRow: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', marginTop: 22, marginBottom: 10 },
  section: { fontSize: 18, fontWeight: '800', color: colors.ink },
});
