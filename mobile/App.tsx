import React from 'react';
import { Pressable, StyleSheet, View } from 'react-native';
import { Text } from './src/components/Text';
import { StatusBar } from 'expo-status-bar';
import { SafeAreaProvider, useSafeAreaInsets } from 'react-native-safe-area-context';
import { Ionicons } from '@expo/vector-icons';
import { useFonts, InterTight_400Regular, InterTight_500Medium, InterTight_600SemiBold, InterTight_700Bold } from '@expo-google-fonts/inter-tight';
import { StoreProvider, useStore } from './src/state/store';
import { SheetProvider, useSheets } from './src/state/sheets';
import { BillScannerSheet, CatalogCaptureSheet, ProfileSheet, UpiQrSheet } from './src/screens/Sheets';
import { AuthScreen } from './src/screens/AuthScreen';
import { VoiceHomeScreen } from './src/screens/VoiceHomeScreen';
import { CatalogScreen } from './src/screens/CatalogScreen';
import { OrdersScreen } from './src/screens/OrdersScreen';
import { KhataScreen } from './src/screens/KhataScreen';
import { tap } from './src/components/ui';
import { colors, radius } from './src/theme';
import type { TabKey } from './src/types';

type IconName = React.ComponentProps<typeof Ionicons>['name'];
const TABS: { key: TabKey; label: string; icon: IconName; iconOn: IconName }[] = [
  { key: 'voice', label: 'Voice OS', icon: 'mic-outline', iconOn: 'mic' },
  { key: 'catalog', label: 'Catalog', icon: 'storefront-outline', iconOn: 'storefront' },
  { key: 'orders', label: 'Orders', icon: 'cube-outline', iconOn: 'cube' },
  { key: 'khata', label: 'Khata & GST', icon: 'book-outline', iconOn: 'book' },
];

function Shell() {
  const { signedIn, tab, setTab, orders } = useStore();
  const insets = useSafeAreaInsets();
  const { sheet, close } = useSheets();

  if (!signedIn) {
    return (
      <View style={[styles.frame, { paddingTop: insets.top + 6, paddingBottom: Math.max(insets.bottom, 6) }]}>
        <StatusBar style="light" />
        <AuthScreen />
      </View>
    );
  }

  const newCount = orders.filter((o) => o.status === 'NEW').length;
  return (
    <View style={[styles.frame, { paddingTop: insets.top + 6, paddingBottom: Math.max(insets.bottom, 6) }]}>
      <StatusBar style="light" />
      {/* Cream page card inside the maroon frame, like the web's .dash */}
      <View style={styles.page}>
        {tab === 'voice' && <VoiceHomeScreen />}
        {tab === 'catalog' && <CatalogScreen />}
        {tab === 'orders' && <OrdersScreen />}
        {tab === 'khata' && <KhataScreen />}
      </View>
      {sheet === 'catalog' && <CatalogCaptureSheet onClose={close} />}
      {sheet === 'bill' && <BillScannerSheet onClose={close} />}
      {sheet === 'upi' && <UpiQrSheet onClose={close} />}
      {sheet === 'profile' && <ProfileSheet onClose={close} />}
      {/* Nav like the web sidebar: paper panel, burgundy active item */}
      <View style={styles.dock}>
        {TABS.map((t) => {
          const on = tab === t.key;
          return (
            <Pressable
              key={t.key}
              accessibilityRole="tab"
              accessibilityState={{ selected: on }}
              onPress={() => { tap(); setTab(t.key); }}
              style={[styles.tab, on && styles.tabOn]}
            >
              <View>
                <Ionicons name={on ? t.iconOn : t.icon} size={22} color={on ? '#fff' : colors.soft} />
                {t.key === 'orders' && newCount > 0 && (
                  <View style={[styles.badge, on && { backgroundColor: '#fff' }]}><Text style={[styles.badgeText, on && { color: colors.burgundy }]}>{newCount}</Text></View>
                )}
              </View>
              <Text style={[styles.tabText, on && { color: '#fff' }]}>{t.label}</Text>
            </Pressable>
          );
        })}
      </View>
    </View>
  );
}

export default function App() {
  const [loaded] = useFonts({ InterTight_400Regular, InterTight_500Medium, InterTight_600SemiBold, InterTight_700Bold });
  if (!loaded) return <View style={{ flex: 1, backgroundColor: colors.frame }} />;
  return (
    <SafeAreaProvider>
      <StoreProvider>
        <SheetProvider>
          <Shell />
        </SheetProvider>
      </StoreProvider>
    </SafeAreaProvider>
  );
}

const styles = StyleSheet.create({
  frame: { flex: 1, backgroundColor: colors.frame, paddingHorizontal: 6 },
  page: { flex: 1, backgroundColor: colors.cream, borderRadius: radius.card, overflow: 'hidden' },
  dock: { flexDirection: 'row', gap: 4, marginTop: 6, padding: 6, backgroundColor: colors.paper, borderRadius: radius.card, borderWidth: 1, borderColor: colors.line },
  tab: { flex: 1, alignItems: 'center', gap: 3, paddingVertical: 8, borderRadius: radius.btn },
  tabOn: { backgroundColor: colors.burgundy },
  tabText: { fontSize: 11, fontWeight: '500', color: colors.soft },
  badge: { position: 'absolute', top: -5, right: -11, backgroundColor: colors.burgundy, minWidth: 16, height: 16, borderRadius: 8, alignItems: 'center', justifyContent: 'center', paddingHorizontal: 3 },
  badgeText: { color: '#fff', fontSize: 10, fontWeight: '700' },
});
