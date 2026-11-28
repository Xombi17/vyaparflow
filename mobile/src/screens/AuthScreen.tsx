import React from 'react';
import { Image, ImageBackground, StyleSheet, Text, View } from 'react-native';
import { LinearGradient } from 'expo-linear-gradient';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { Button } from '../components/ui';
import { colors } from '../theme';
import { useStore } from '../state/store';
import { GoogleSignInButton } from '../components/GoogleSignInButton';
import { GOOGLE_CONFIGURED } from '../config';

export function AuthScreen() {
  const { startGuestDemo } = useStore();
  const insets = useSafeAreaInsets();
  return (
    <ImageBackground source={require('../../assets/auth-hero.jpg')} style={styles.bg} resizeMode="cover">
      <LinearGradient colors={['rgba(10,18,16,0.25)', 'rgba(10,18,16,0.92)']} style={StyleSheet.absoluteFill} />
      <View style={[styles.content, { paddingTop: insets.top + 24, paddingBottom: insets.bottom + 24 }]}>
        <Image source={require('../../assets/logo.jpg')} style={styles.logo} />
        <View style={{ flex: 1 }} />
        <Text style={styles.title}>VyaparFlow</Text>
        <Text style={styles.tagline}>Voice-First Commerce &amp; GST OS for Bharat</Text>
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
    </ImageBackground>
  );
}

const styles = StyleSheet.create({
  bg: { flex: 1, backgroundColor: colors.emeraldDeep },
  content: { flex: 1, paddingHorizontal: 24 },
  logo: { width: 64, height: 64, borderRadius: 16 },
  title: { color: '#fff', fontSize: 38, fontWeight: '800' },
  tagline: { color: '#FFB98F', fontSize: 16, fontWeight: '700', marginTop: 4 },
  sub: { color: '#E9E4DA', fontSize: 15, lineHeight: 22, marginTop: 12 },
  note: { color: '#B4C4BC', fontSize: 12, textAlign: 'center', marginTop: 12, lineHeight: 17 },
});
