import React from 'react';
import { Pressable, StyleSheet, View, type ViewStyle } from 'react-native';
import * as Haptics from 'expo-haptics';
import { Text } from './Text';
import { colors, radius } from '../theme';

export const tap = () => Haptics.impactAsync(Haptics.ImpactFeedbackStyle.Light).catch(() => {});

/** Flat bordered paper panel, like the web's .d-table and .d-stats (no shadow). */
export function Card({ children, style }: { children: React.ReactNode; style?: ViewStyle }) {
  return <View style={[styles.card, style]}>{children}</View>;
}

/** Status pill, like .pill on the web. */
export function Pill({ label, tone = 'neutral' }: { label: string; tone?: 'neutral' | 'good' | 'warn' | 'bad' | 'saffron' | 'dark' }) {
  const t = {
    neutral: ['rgba(29,18,16,0.08)', colors.soft],
    good: [colors.okTint, colors.okText],
    warn: [colors.warnTint, colors.warnText],
    bad: [colors.badTint, colors.bad],
    saffron: [colors.burgundyTint, colors.burgundy],
    dark: ['rgba(255,255,255,0.1)', colors.onDark],
  }[tone];
  return (
    <View style={[styles.pill, { backgroundColor: t[0] }]}>
      <Text style={[styles.pillText, { color: t[1] }]}>{label}</Text>
    </View>
  );
}

/** Uppercase eyebrow tag with a burgundy dot, like .tag on the web. */
export function Tag({ label, dark }: { label: string; dark?: boolean }) {
  return (
    <View style={[styles.tag, dark && { backgroundColor: 'rgba(255,255,255,0.08)', borderColor: colors.lineDark }]}>
      <View style={[styles.tagDot, dark && { backgroundColor: '#e6a3a0' }]} />
      <Text style={[styles.tagText, dark && { color: colors.onDark }]}>{label}</Text>
    </View>
  );
}

type Kind = 'primary' | 'ghost' | 'danger' | 'light';
/** primary = .btn-primary, ghost = .btn-light (light field button), light = .btn-ghost (outline on dark). */
export function Button({ label, onPress, kind = 'primary', small, disabled }: { label: string; onPress: () => void; kind?: Kind; small?: boolean; disabled?: boolean }) {
  const look: Record<Kind, { bg: string; fg: string; border: string }> = {
    primary: { bg: colors.burgundy, fg: '#fff', border: 'transparent' },
    ghost: { bg: colors.field, fg: colors.ink, border: colors.line },
    danger: { bg: colors.badTint, fg: colors.bad, border: 'transparent' },
    light: { bg: 'transparent', fg: colors.onDark, border: 'rgba(255,255,255,0.25)' },
  };
  const l = look[kind];
  return (
    <Pressable
      accessibilityRole="button"
      disabled={disabled}
      onPress={() => { tap(); onPress(); }}
      style={({ pressed }) => [
        styles.btn, small && styles.btnSmall,
        { backgroundColor: pressed && kind === 'primary' ? colors.burgundyHover : l.bg, borderColor: l.border, opacity: disabled ? 0.4 : 1 },
      ]}
    >
      <Text style={[styles.btnText, small && { fontSize: 14 }, { color: l.fg }]}>{label}</Text>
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

/** Row of big light numbers separated by hairlines, like .d-stats. */
export function Stats({ items }: { items: { label: string; value: string; color?: string; onPress?: () => void }[] }) {
  return (
    <View style={styles.stats}>
      {items.map((s, i) => (
        <Pressable key={s.label} onPress={s.onPress} disabled={!s.onPress} style={[styles.stat, i % 2 === 1 && styles.statRight, i >= 2 && styles.statBottom]}>
          <Text style={styles.statLabel}>{s.label}</Text>
          <Text style={[styles.statValue, s.color ? { color: s.color } : null]}>{s.value}</Text>
        </Pressable>
      ))}
    </View>
  );
}

export function Empty({ title, subtitle }: { title: string; subtitle: string }) {
  return (
    <View style={{ padding: 32, alignItems: 'center' }}>
      <Text style={{ fontSize: 18, fontWeight: '500', color: colors.ink, textAlign: 'center', letterSpacing: -0.4 }}>{title}</Text>
      <Text style={{ marginTop: 6, color: colors.muted, textAlign: 'center', lineHeight: 21 }}>{subtitle}</Text>
    </View>
  );
}

const styles = StyleSheet.create({
  card: { backgroundColor: colors.paper, borderRadius: radius.table, padding: 16, borderWidth: 1, borderColor: colors.line },
  pill: { paddingHorizontal: 10, paddingVertical: 3, borderRadius: radius.pill, alignSelf: 'flex-start' },
  pillText: { fontSize: 12, fontWeight: '700', letterSpacing: 0.2 },
  tag: { flexDirection: 'row', alignItems: 'center', gap: 8, alignSelf: 'flex-start', paddingHorizontal: 12, paddingVertical: 6, borderRadius: radius.tag, backgroundColor: colors.chip, borderWidth: 1, borderColor: colors.line },
  tagDot: { width: 6, height: 6, borderRadius: 3, backgroundColor: colors.burgundy },
  tagText: { fontSize: 11, letterSpacing: 1.4, textTransform: 'uppercase', color: colors.ink },
  btn: { paddingVertical: 14, paddingHorizontal: 22, borderRadius: radius.btn, alignItems: 'center', justifyContent: 'center', borderWidth: 1 },
  btnSmall: { paddingVertical: 9, paddingHorizontal: 16, borderRadius: 10 },
  btnText: { fontSize: 16, fontWeight: '500' },
  sectionRow: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', marginTop: 26, marginBottom: 12 },
  section: { fontSize: 22, fontWeight: '500', color: colors.ink, letterSpacing: -0.9 },
  stats: { flexDirection: 'row', flexWrap: 'wrap', backgroundColor: colors.paper, borderWidth: 1, borderColor: colors.line, borderRadius: radius.table, overflow: 'hidden' },
  stat: { width: '50%', padding: 16, gap: 4 },
  statRight: { borderLeftWidth: 1, borderLeftColor: colors.line },
  statBottom: { borderTopWidth: 1, borderTopColor: colors.line },
  statLabel: { fontSize: 13, color: colors.muted },
  statValue: { fontSize: 30, fontWeight: '400', color: colors.ink, letterSpacing: -1.4 },
});

/** Filter chip, like .d-chips button: translucent white, burgundy when selected. */
export function Chip({ label, on, onPress }: { label: string; on?: boolean; onPress: () => void }) {
  return (
    <Pressable accessibilityRole="button" accessibilityState={{ selected: !!on }} onPress={() => { tap(); onPress(); }} style={[chipStyles.chip, on && chipStyles.on]}>
      <Text style={[chipStyles.text, on && { color: '#fff' }]}>{label}</Text>
    </Pressable>
  );
}

/** Screen title block: big light heading and muted subtitle, like the web page headers. */
export function ScreenHead({ title, sub }: { title: string; sub?: string }) {
  return (
    <View>
      <Text style={{ fontSize: 34, fontWeight: '400', color: colors.ink, letterSpacing: -1.6, lineHeight: 38 }}>{title}</Text>
      {!!sub && <Text style={{ color: colors.muted, marginTop: 4, fontSize: 15, lineHeight: 21 }}>{sub}</Text>}
    </View>
  );
}

const chipStyles = StyleSheet.create({
  chip: { paddingHorizontal: 16, paddingVertical: 9, borderRadius: radius.chip, backgroundColor: colors.chip },
  on: { backgroundColor: colors.burgundy },
  text: { fontSize: 15, color: colors.ink },
});
