import React, { useRef, useState } from 'react';
import { Animated, Easing, KeyboardAvoidingView, Platform, Pressable, ScrollView, StyleSheet, Text, TextInput, View } from 'react-native';
import * as Speech from 'expo-speech';
import { Ionicons } from '@expo/vector-icons';
import { Button, Card, Pill, SectionTitle, tap } from '../components/ui';
import { colors, radius } from '../theme';
import { useStore } from '../state/store';
import { formatInr } from '../data/gst';
import { isLowStock } from '../data/stock';
import { describeDraft } from '../data/agent';
import { useVoice } from '../util/voice';
import { useSheets } from '../state/sheets';
import type { DialectTag } from '../types';

const SAMPLES = [
  'Ramesh ko 2 cotton kurta becha 1700 rupaye UPI pe',
  'Paithani saree stock 5 badha do',
  'Add product brass diya 650 rupaye 20 piece',
  'Aaj ka profit kitna hua',
  'Kaunsa item khatam ho raha hai',
  'Suresh ne udhaar chuka diya',
  'Pickup book karo',
];

const SPEECH_LANG: Record<DialectTag, string> = { 'hi-IN': 'hi-IN', 'mr-IN': 'mr-IN', 'ta-IN': 'ta-IN', 'en-IN': 'en-IN' };

export function VoiceHomeScreen() {
  const { profile, products, orders, ledger, pending, turns, lastReceipt, submitCommand, setTab, mode, sync, syncError } = useStore();
  const { sheet, open } = useSheets();
  const [text, setText] = useState('');
  const [soundbox, setSoundbox] = useState(true);
  const pulse = useRef(new Animated.Value(0)).current;
  const scroller = useRef<React.ComponentRef<typeof ScrollView>>(null);

  React.useEffect(() => {
    const loop = Animated.loop(
      Animated.sequence([
        Animated.timing(pulse, { toValue: 1, duration: 1400, easing: Easing.inOut(Easing.quad), useNativeDriver: true }),
        Animated.timing(pulse, { toValue: 0, duration: 1400, easing: Easing.inOut(Easing.quad), useNativeDriver: true }),
      ]),
    );
    loop.start();
    return () => loop.stop();
  }, [pulse]);

  const sales = ledger.filter((l) => l.entryType === 'SALE').reduce((s, l) => s + l.amountInr, 0);
  const owed = ledger.filter((l) => l.entryType === 'UDHAAR_GIVEN' && !l.settled).reduce((s, l) => s + l.amountInr, 0);
  const lowStock = products.filter(isLowStock).length;
  const newOrders = orders.filter((o) => o.status === 'NEW').length;

  const [wakeOn, setWakeOn] = useState(false);
  const send = (value: string) => {
    const v = value.trim();
    if (!v) return;
    const out = submitCommand(v);
    setText('');
    if (soundbox && profile) {
      Speech.stop();
      Speech.speak(out.reply, { language: SPEECH_LANG[profile.preferredDialect] });
    }
    setTimeout(() => scroller.current?.scrollToEnd({ animated: true }), 120);
  };

  const voice = useVoice({ dialect: profile?.preferredDialect ?? 'hi-IN', onCommand: send, soundbox });

  // Give the microphone to a sheet (dictation, camera) while it is open.
  React.useEffect(() => { if (sheet) voice.stop(); }, [sheet]); // eslint-disable-line react-hooks/exhaustive-deps
  React.useEffect(() => { if (!wakeOn) return; if (sheet) return; voice.setWake(true); return () => voice.stop(); }, [wakeOn, sheet]); // eslint-disable-line react-hooks/exhaustive-deps

  const scale = pulse.interpolate({ inputRange: [0, 1], outputRange: [1, 1.12] });
  const ringOpacity = pulse.interpolate({ inputRange: [0, 1], outputRange: [0.35, 0] });

  return (
    <KeyboardAvoidingView style={{ flex: 1 }} behavior={Platform.OS === 'ios' ? 'padding' : undefined} keyboardVerticalOffset={90}>
      <ScrollView ref={scroller} contentContainerStyle={styles.pad} keyboardShouldPersistTaps="handled">
        <View style={styles.header}>
          <View style={{ flex: 1 }}>
            <Text style={styles.hello}>Namaste, {profile?.ownerName.split(' ')[0]}</Text>
            <Text style={styles.shop}>{profile?.shopName}</Text>
          </View>
          <Pressable accessibilityLabel="Toggle soundbox voice" onPress={() => { tap(); setSoundbox((s) => !s); }} style={styles.iconBtn}>
            <Ionicons name={soundbox ? 'volume-high' : 'volume-mute'} size={20} color={colors.emeraldMedium} />
          </Pressable>
          <Pressable accessibilityLabel="Shop profile and sign out" onPress={() => open('profile')} style={styles.iconBtn}>
            <Ionicons name="person-circle-outline" size={22} color={colors.emeraldMedium} />
          </Pressable>
        </View>
        <View style={{ flexDirection: 'row', gap: 6, flexWrap: 'wrap' }}>
          {mode === 'demo' ? <Pill label="DEMO STORE · FICTIONAL DATA" tone="saffron" /> : (
            <Pill label={{ connecting: 'CONNECTING…', live: 'LIVE · SYNCED', offline: 'OFFLINE · SHOWING SAVED DATA', saving: 'SAVING…', error: 'SYNC ERROR', demo: 'DEMO' }[sync]} tone={sync === 'live' ? 'good' : sync === 'error' ? 'bad' : 'warn'} />
          )}
        </View>
        {syncError && <Text style={{ color: colors.error, fontSize: 12, marginTop: 6 }}>{syncError}</Text>}

        <View style={styles.metricRow}>
          <Metric label="Sales" value={formatInr(sales)} tone={colors.emeraldVerified} />
          <Metric label="Udhaar due" value={formatInr(owed)} tone={colors.marigold} onPress={() => setTab('khata')} />
        </View>
        <View style={styles.metricRow}>
          <Metric label="New orders" value={String(newOrders)} tone={colors.saffron} onPress={() => setTab('orders')} />
          <Metric label="Low stock" value={String(lowStock)} tone={colors.error} onPress={() => setTab('catalog')} />
        </View>

        <View style={styles.orbWrap}>
          <Animated.View style={[styles.orbRing, { transform: [{ scale }], opacity: ringOpacity }]} />
          <Pressable accessibilityLabel="Tap and speak" onPress={() => { tap(); voice.state === 'listening' ? voice.stop() : voice.listenOnce(); }} style={[styles.orb, voice.state === 'listening' && { backgroundColor: colors.emeraldVerified }]}>
            <Ionicons name={voice.state === 'listening' ? 'stop' : 'mic'} size={44} color="#fff" />
          </Pressable>
        </View>
        <Text style={styles.orbLabel}>{voice.state === 'listening' ? 'Listening…' : voice.state === 'wake' ? 'Say “Hey Vyapar”' : 'Tap and speak, or type'}</Text>
        <Text style={styles.orbSub}>{voice.partial || 'Hindi · Hinglish · Marathi · Tamil · English. Everything is confirmed before it is saved.'}</Text>
        {voice.error && <Text style={{ color: colors.error, textAlign: 'center', marginTop: 6, fontSize: 12 }}>{voice.error}</Text>}
        {!voice.available && <Text style={{ color: colors.marigold, textAlign: 'center', marginTop: 6, fontSize: 12 }}>Microphone needs the installed VyaparFlow build. In Expo Go you can type commands.</Text>}
        {voice.available && (
          <Pressable onPress={() => { tap(); setWakeOn((w) => !w); }} style={[styles.wake, wakeOn && { backgroundColor: colors.emeraldTint, borderColor: colors.emeraldVerified }]}>
            <Ionicons name="ear-outline" size={16} color={colors.emeraldMedium} />
            <Text style={{ color: colors.emeraldMedium, fontWeight: '700', fontSize: 13 }}>{wakeOn ? 'Hey Vyapar is on (app open only)' : 'Turn on “Hey Vyapar” wake word'}</Text>
          </Pressable>
        )}

        <View style={styles.tiles}>
          <Tile icon="camera" label="Scan item" onPress={() => open('catalog')} />
          <Tile icon="receipt" label="Supplier bill" onPress={() => open('bill')} />
          <Tile icon="qr-code" label="UPI QR" onPress={() => open('upi')} />
        </View>

        {pending && (
          <Card style={{ marginTop: 14, borderColor: colors.saffron }}>
            <Text style={styles.pendTitle}>Waiting for your confirmation</Text>
            <Text style={styles.pendText}>{describeDraft(pending)}</Text>
            <View style={{ flexDirection: 'row', gap: 10, marginTop: 12 }}>
              <View style={{ flex: 1 }}><Button label="Yes, confirm" onPress={() => send('yes')} /></View>
              <View style={{ flex: 1 }}><Button label="Cancel" kind="ghost" onPress={() => send('cancel')} /></View>
            </View>
          </Card>
        )}

        {lastReceipt && !pending && (
          <Card style={{ marginTop: 14, backgroundColor: colors.emeraldTint, borderColor: colors.emeraldVerified }}>
            <Text style={{ color: colors.emeraldDeep, fontWeight: '700' }}>✓ {lastReceipt}</Text>
          </Card>
        )}

        {turns.length > 0 && (
          <>
            <SectionTitle>Conversation</SectionTitle>
            {turns.slice(-8).map((t) => (
              <View key={t.id} style={[styles.bubble, t.from === 'merchant' ? styles.mine : styles.theirs]}>
                <Text style={{ color: t.from === 'merchant' ? '#fff' : colors.ink, lineHeight: 20 }}>{t.text}</Text>
              </View>
            ))}
          </>
        )}

        <SectionTitle>Try saying</SectionTitle>
        <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ gap: 8 }}>
          {SAMPLES.map((s) => (
            <Pressable key={s} onPress={() => { tap(); send(s); }} style={styles.chip}>
              <Text style={styles.chipText}>{s}</Text>
            </Pressable>
          ))}
        </ScrollView>
      </ScrollView>

      <View style={styles.inputBar}>
        <TextInput
          value={text}
          onChangeText={setText}
          onSubmitEditing={() => send(text)}
          placeholder="e.g. Ramesh ko 2 kurta becha 1700 rupaye"
          placeholderTextColor={colors.inkSecondary}
          style={styles.input}
          returnKeyType="send"
        />
        <Pressable accessibilityLabel="Send command" onPress={() => send(text)} style={styles.send}>
          <Ionicons name="arrow-up" size={20} color="#fff" />
        </Pressable>
      </View>
    </KeyboardAvoidingView>
  );
}

function Tile({ icon, label, onPress }: { icon: React.ComponentProps<typeof Ionicons>['name']; label: string; onPress: () => void }) {
  return (
    <Pressable accessibilityLabel={label} onPress={() => { tap(); onPress(); }} style={{ flex: 1 }}>
      <Card style={{ alignItems: 'center', paddingVertical: 14 }}>
        <Ionicons name={icon} size={24} color={colors.saffron} />
        <Text style={{ marginTop: 6, fontWeight: '700', color: colors.ink, fontSize: 12 }}>{label}</Text>
      </Card>
    </Pressable>
  );
}

function Metric({ label, value, tone, onPress }: { label: string; value: string; tone: string; onPress?: () => void }) {
  return (
    <Pressable onPress={onPress} style={{ flex: 1 }}>
      <Card style={{ padding: 14 }}>
        <Text style={{ color: colors.inkSecondary, fontSize: 12, fontWeight: '600' }}>{label}</Text>
        <Text style={{ color: tone, fontSize: 22, fontWeight: '800', marginTop: 4 }}>{value}</Text>
      </Card>
    </Pressable>
  );
}

const styles = StyleSheet.create({
  pad: { padding: 18, paddingBottom: 24 },
  header: { flexDirection: 'row', alignItems: 'center', marginBottom: 8 },
  hello: { color: colors.inkSecondary, fontSize: 14 },
  shop: { color: colors.ink, fontSize: 22, fontWeight: '800' },
  iconBtn: { width: 38, height: 38, borderRadius: 19, backgroundColor: colors.sandstone, alignItems: 'center', justifyContent: 'center', marginLeft: 8 },
  metricRow: { flexDirection: 'row', gap: 12, marginTop: 12 },
  orbWrap: { alignItems: 'center', justifyContent: 'center', height: 170, marginTop: 14 },
  orbRing: { position: 'absolute', width: 130, height: 130, borderRadius: 65, backgroundColor: colors.saffronBright },
  orb: { width: 104, height: 104, borderRadius: 52, backgroundColor: colors.saffron, alignItems: 'center', justifyContent: 'center' },
  wake: { flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 6, alignSelf: 'center', marginTop: 12, paddingHorizontal: 14, paddingVertical: 8, borderRadius: radius.pill, borderWidth: 1, borderColor: colors.outline },
  tiles: { flexDirection: 'row', gap: 10, marginTop: 16 },
  orbLabel: { textAlign: 'center', fontSize: 18, fontWeight: '800', color: colors.ink },
  orbSub: { textAlign: 'center', color: colors.inkSecondary, marginTop: 4, lineHeight: 19, paddingHorizontal: 12 },
  pendTitle: { color: colors.saffron, fontWeight: '800', fontSize: 12, letterSpacing: 0.5 },
  pendText: { color: colors.ink, marginTop: 6, lineHeight: 21, fontSize: 15 },
  bubble: { padding: 12, borderRadius: radius.md, marginBottom: 8, maxWidth: '88%' },
  mine: { backgroundColor: colors.emeraldMedium, alignSelf: 'flex-end' },
  theirs: { backgroundColor: colors.sandstone, alignSelf: 'flex-start' },
  chip: { backgroundColor: colors.card, borderWidth: 1, borderColor: colors.outline, paddingHorizontal: 14, paddingVertical: 10, borderRadius: radius.pill },
  chipText: { color: colors.emeraldMedium, fontWeight: '600', fontSize: 13 },
  inputBar: { flexDirection: 'row', gap: 8, paddingHorizontal: 14, paddingVertical: 10, borderTopWidth: 1, borderTopColor: colors.sandstoneVariant, backgroundColor: colors.ivory },
  input: { flex: 1, backgroundColor: colors.card, borderWidth: 1, borderColor: colors.outline, borderRadius: radius.pill, paddingHorizontal: 16, paddingVertical: 11, color: colors.ink, fontSize: 15 },
  send: { width: 44, height: 44, borderRadius: 22, backgroundColor: colors.saffron, alignItems: 'center', justifyContent: 'center' },
});
