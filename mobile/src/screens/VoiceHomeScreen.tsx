import React, { useRef, useState } from 'react';
import { Animated, Easing, KeyboardAvoidingView, Platform, Pressable, ScrollView, StyleSheet, View } from 'react-native';
import { Text, TextInput } from '../components/Text';
import * as Speech from 'expo-speech';
import { LinearGradient } from 'expo-linear-gradient';
import { Ionicons } from '@expo/vector-icons';
import { Button, Card, Chip, Pill, ScreenHead, SectionTitle, Stats, tap } from '../components/ui';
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

  const scale = pulse.interpolate({ inputRange: [0, 1], outputRange: [1, 1.18] });
  const ringOpacity = pulse.interpolate({ inputRange: [0, 1], outputRange: [0.55, 0] });
  const listening = voice.state === 'listening';

  const syncPill = {
    connecting: ['CONNECTING…', 'warn'], live: ['LIVE · SYNCED', 'good'], offline: ['OFFLINE · SAVED DATA', 'warn'],
    saving: ['SAVING…', 'warn'], error: ['SYNC ERROR', 'bad'], demo: ['DEMO', 'saffron'],
  } as const;

  return (
    <KeyboardAvoidingView style={{ flex: 1 }} behavior={Platform.OS === 'ios' ? 'padding' : undefined} keyboardVerticalOffset={90}>
      <ScrollView ref={scroller} contentContainerStyle={styles.pad} keyboardShouldPersistTaps="handled" showsVerticalScrollIndicator={false}>
        {/* Header: shop name like .d-head, with profile and soundbox controls */}
        <View style={styles.header}>
          <View style={{ flex: 1 }}>
            <Text style={styles.hello}>Namaste, {profile?.ownerName.split(' ')[0]}</Text>
          </View>
          <Pressable accessibilityLabel="Toggle soundbox voice" onPress={() => { tap(); setSoundbox((s) => !s); }} style={styles.iconBtn}>
            <Ionicons name={soundbox ? 'volume-high' : 'volume-mute'} size={19} color={colors.ink} />
          </Pressable>
          <Pressable accessibilityLabel="Shop profile and sign out" onPress={() => open('profile')} style={[styles.iconBtn, { backgroundColor: colors.burgundy, borderColor: colors.burgundy }]}>
            <Ionicons name="person" size={18} color="#fff" />
          </Pressable>
        </View>
        <ScreenHead title={profile?.shopName ?? ''} />
        <View style={{ flexDirection: 'row', gap: 6, flexWrap: 'wrap', marginTop: 10 }}>
          {mode === 'demo' ? <Pill label="DEMO STORE · FICTIONAL DATA" tone="saffron" /> : <Pill label={syncPill[sync][0]} tone={syncPill[sync][1]} />}
        </View>
        {syncError && <Text style={{ color: colors.bad, fontSize: 12, marginTop: 6 }}>{syncError}</Text>}

        <View style={{ height: 16 }} />
        <Stats
          items={[
            { label: 'Sales', value: formatInr(sales) },
            { label: 'Udhaar due', value: formatInr(owed), onPress: () => setTab('khata') },
            { label: 'New orders', value: String(newOrders), onPress: () => setTab('orders') },
            { label: 'Low stock', value: String(lowStock), color: lowStock ? colors.warnText : colors.ink, onPress: () => setTab('catalog') },
          ]}
        />

        {/* Dark "phone screen" card, like the landing page phone */}
        <LinearGradient colors={['#5b2328', '#2a0f11', '#170708']} locations={[0, 0.55, 1]} style={styles.stage}>
          <View style={styles.brandRow}><View style={styles.brandDot} /><Text style={styles.brandText}>VyaparFlow</Text></View>
          <Text style={styles.status}>{listening ? 'Listening…' : voice.state === 'wake' ? 'Say “Hey Vyapar”' : 'Tap and speak, or type below'}</Text>

          <View style={styles.orbWrap}>
            <Animated.View style={[styles.ring, { transform: [{ scale }], opacity: ringOpacity }]} />
            <Pressable accessibilityLabel="Tap and speak" onPress={() => { tap(); listening ? voice.stop() : voice.listenOnce(); }}>
              <LinearGradient colors={listening ? ['#d9f0df', '#6fbf8c', '#2f6b49'] : ['#ffd9d2', '#d9777c', '#8e2f3a']} start={{ x: 0.3, y: 0.2 }} end={{ x: 0.8, y: 1 }} style={styles.orb}>
                <Ionicons name={listening ? 'stop' : 'mic'} size={38} color="#fff" />
              </LinearGradient>
            </Pressable>
          </View>

          <View style={styles.bubble}>
            <Text style={styles.bubbleTag}>{voice.partial ? 'HEARD' : 'HINDI · HINGLISH · MARATHI · TAMIL · ENGLISH'}</Text>
            <Text style={styles.bubbleText}>{voice.partial || 'Everything is confirmed before it is saved.'}</Text>
          </View>
          {voice.error && <Text style={{ color: '#ffb4a8', textAlign: 'center', marginTop: 8, fontSize: 12 }}>{voice.error}</Text>}
          {!voice.available && <Text style={{ color: '#e6c9c4', textAlign: 'center', marginTop: 8, fontSize: 12 }}>Microphone needs the installed VyaparFlow build. In Expo Go you can type commands.</Text>}
          {voice.available && (
            <Pressable onPress={() => { tap(); setWakeOn((w) => !w); }} style={[styles.wake, wakeOn && { backgroundColor: 'rgba(63,125,88,0.3)', borderColor: '#6fbf8c' }]}>
              <Ionicons name="ear-outline" size={16} color={colors.onDark} />
              <Text style={{ color: colors.onDark, fontWeight: '500', fontSize: 13 }}>{wakeOn ? 'Hey Vyapar is on (app open only)' : 'Turn on “Hey Vyapar” wake word'}</Text>
            </Pressable>
          )}
        </LinearGradient>

        <View style={styles.tiles}>
          <Tile icon="camera-outline" label="Scan item" onPress={() => open('catalog')} />
          <Tile icon="receipt-outline" label="Supplier bill" onPress={() => open('bill')} />
          <Tile icon="qr-code-outline" label="UPI QR" onPress={() => open('upi')} />
        </View>

        {pending && (
          <Card style={{ marginTop: 14, borderColor: colors.burgundy }}>
            <Text style={styles.pendTitle}>WAITING FOR YOUR CONFIRMATION</Text>
            <Text style={styles.pendText}>{describeDraft(pending)}</Text>
            <View style={{ flexDirection: 'row', gap: 10, marginTop: 14 }}>
              <View style={{ flex: 1 }}><Button label="Yes, confirm" onPress={() => send('yes')} /></View>
              <View style={{ flex: 1 }}><Button label="Cancel" kind="ghost" onPress={() => send('cancel')} /></View>
            </View>
          </Card>
        )}

        {lastReceipt && !pending && (
          <View style={styles.receipt}>
            <Ionicons name="checkmark-circle" size={20} color={colors.okText} />
            <Text style={{ color: colors.okText, fontWeight: '600', flex: 1 }}>{lastReceipt}</Text>
          </View>
        )}

        {turns.length > 0 && (
          <>
            <SectionTitle>Conversation</SectionTitle>
            {turns.slice(-8).map((t) => (
              <View key={t.id} style={[styles.msg, t.from === 'merchant' ? styles.mine : styles.theirs]}>
                <Text style={{ color: t.from === 'merchant' ? '#fff' : colors.ink, lineHeight: 21, fontSize: 15 }}>{t.text}</Text>
              </View>
            ))}
          </>
        )}

        <SectionTitle>Try saying</SectionTitle>
        <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ gap: 8 }}>
          {SAMPLES.map((s) => <Chip key={s} label={s} onPress={() => send(s)} />)}
        </ScrollView>
      </ScrollView>

      <View style={styles.inputBar}>
        <View style={styles.inputWrap}>
          <TextInput
            value={text}
            onChangeText={setText}
            onSubmitEditing={() => send(text)}
            placeholder="e.g. Ramesh ko 2 kurta becha 1700 rupaye"
            placeholderTextColor={colors.muted}
            style={styles.input}
            returnKeyType="send"
          />
        </View>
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
      <Card style={{ alignItems: 'center', paddingVertical: 14, paddingHorizontal: 6 }}>
        <Ionicons name={icon} size={24} color={colors.burgundy} />
        <Text style={{ marginTop: 6, fontWeight: '500', color: colors.ink, fontSize: 13 }}>{label}</Text>
      </Card>
    </Pressable>
  );
}

const styles = StyleSheet.create({
  pad: { padding: 18, paddingBottom: 24 },
  header: { flexDirection: 'row', alignItems: 'center', marginBottom: 6, gap: 8 },
  hello: { color: colors.muted, fontSize: 15 },
  iconBtn: { width: 38, height: 38, borderRadius: radius.btn, backgroundColor: colors.field, borderWidth: 1, borderColor: colors.line, alignItems: 'center', justifyContent: 'center' },
  stage: { borderRadius: radius.card, padding: 20, marginTop: 14, alignItems: 'center', overflow: 'hidden' },
  brandRow: { flexDirection: 'row', alignItems: 'center', gap: 6, opacity: 0.8 },
  brandDot: { width: 7, height: 7, borderRadius: 4, backgroundColor: '#e6a3a0' },
  brandText: { color: colors.onDark, fontSize: 13, letterSpacing: 0.5 },
  status: { color: '#e6c9c4', marginTop: 12, fontSize: 15 },
  orbWrap: { alignItems: 'center', justifyContent: 'center', height: 150, width: 150, marginTop: 6 },
  ring: { position: 'absolute', width: 110, height: 110, borderRadius: 55, borderWidth: 1.5, borderColor: 'rgba(240,160,160,0.7)' },
  orb: { width: 96, height: 96, borderRadius: 48, alignItems: 'center', justifyContent: 'center', shadowColor: '#e2787d', shadowOpacity: 0.7, shadowRadius: 22, shadowOffset: { width: 0, height: 0 } },
  bubble: { alignSelf: 'stretch', backgroundColor: 'rgba(255,255,255,0.08)', borderWidth: 1, borderColor: 'rgba(255,255,255,0.12)', borderRadius: 16, padding: 14, marginTop: 6 },
  bubbleTag: { color: '#bf9a95', fontSize: 10, letterSpacing: 1.3, marginBottom: 4 },
  bubbleText: { color: '#fff', fontSize: 16, lineHeight: 22, letterSpacing: -0.2 },
  wake: { flexDirection: 'row', alignItems: 'center', gap: 6, marginTop: 12, paddingHorizontal: 14, paddingVertical: 8, borderRadius: radius.chip, borderWidth: 1, borderColor: 'rgba(255,255,255,0.25)' },
  tiles: { flexDirection: 'row', gap: 10, marginTop: 12 },
  pendTitle: { color: colors.burgundy, fontWeight: '700', fontSize: 11, letterSpacing: 1.4 },
  pendText: { color: colors.ink, marginTop: 8, lineHeight: 22, fontSize: 16 },
  receipt: { flexDirection: 'row', alignItems: 'center', gap: 8, marginTop: 14, padding: 14, borderRadius: radius.table, backgroundColor: colors.okTint },
  msg: { padding: 12, borderRadius: radius.table, marginBottom: 8, maxWidth: '88%' },
  mine: { backgroundColor: colors.burgundy, alignSelf: 'flex-end' },
  theirs: { backgroundColor: colors.paper, borderWidth: 1, borderColor: colors.line, alignSelf: 'flex-start' },
  inputBar: { flexDirection: 'row', gap: 8, paddingHorizontal: 14, paddingVertical: 10, borderTopWidth: 1, borderTopColor: colors.line, backgroundColor: colors.paper },
  inputWrap: { flex: 1, backgroundColor: colors.field, borderWidth: 1, borderColor: colors.line, borderRadius: radius.btn, paddingHorizontal: 14 },
  input: { paddingVertical: 12, color: colors.ink, fontSize: 15 },
  send: { width: 46, height: 46, borderRadius: radius.btn, backgroundColor: colors.burgundy, alignItems: 'center', justifyContent: 'center' },
});
