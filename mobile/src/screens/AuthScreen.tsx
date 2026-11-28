import React from 'react';
import { Image, ImageBackground, StyleSheet, View } from 'react-native';
import { Text } from '../components/Text';
import { LinearGradient } from 'expo-linear-gradient';
import { Button, Tag } from '../components/ui';
import { colors, radius } from '../theme';
import { useStore } from '../state/store';
import { GoogleSignInButton } from '../components/GoogleSignInButton';
import { GOOGLE_CONFIGURED } from '../config';

/** Dark maroon card with big light type, like the web hero and CTA sections. */
export function AuthScreen() {
  const { startGuestDemo } = useStore();
  return (
    <View style={styles.card}>
      <ImageBackground source={require('../../assets/auth-hero.jpg')} style={StyleSheet.absoluteFill} resizeMode="cover" />
      <LinearGradient colors={['rgba(58,21,23,0.55)', 'rgba(58,21,23,0.94)', colors.maroon]} locations={[0, 0.55, 0.9]} style={StyleSheet.absoluteFill} />
      <View style={styles.content}>
        <View style={styles.logoPill}>
          <Image source={require('../../assets/logo.jpg')} style={styles.logo} />
          <Text style={styles.logoText}>VyaparFlow</Text>
        </View>
        <View style={{ flex: 1 }} />
        <Tag label="Voice-first commerce for Bharat" dark />
        <Text style={styles.title}>Run your shop <Text style={{ color: colors.onDarkDim }}>by speaking.</Text></Text>
        <Text style={styles.sub}>
          Speak in Hindi, Hinglish, Marathi, or Tamil to catalog items, track orders, and keep your khata and GST in order.
        </Text>
        <View style={{ height: 22 }} />
        {GOOGLE_CONFIGURED && (
          <>
            <GoogleSignInButton />
            <View style={{ height: 10 }} />
          </>
        )}
        <Button label="Launch Demo Store (fictional data)" kind={GOOGLE_CONFIGURED ? 'light' : 'primary'} onPress={startGuestDemo} />
        <Text style={styles.note}>
          {GOOGLE_CONFIGURED
            ? 'Sign in with the same Google account you use on Android and the web dashboard to see your shop. The demo store is fictional and stays on this phone.'
            : 'Google sign-in turns on when the shared Firebase keys are added (see mobile/.env.example). The demo store is fictional and stays on this phone.'}
        </Text>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  card: { flex: 1, backgroundColor: colors.maroon, borderRadius: radius.card, overflow: 'hidden' },
  content: { flex: 1, padding: 22 },
  logoPill: { flexDirection: 'row', alignItems: 'center', gap: 8, alignSelf: 'flex-start', backgroundColor: 'rgba(243,240,231,0.9)', paddingVertical: 7, paddingLeft: 8, paddingRight: 14, borderRadius: radius.btn, borderWidth: 1, borderColor: colors.line },
  logo: { width: 24, height: 24, borderRadius: 8 },
  logoText: { fontSize: 17, fontWeight: '700', color: colors.ink, letterSpacing: -0.4 },
  title: { color: colors.onDark, fontSize: 48, lineHeight: 50, fontWeight: '400', letterSpacing: -2.2, marginTop: 16 },
  sub: { color: '#e1cbbf', fontSize: 17, lineHeight: 24, marginTop: 14 },
  note: { color: colors.onDarkDim, fontSize: 12, textAlign: 'center', marginTop: 14, lineHeight: 17 },
});
