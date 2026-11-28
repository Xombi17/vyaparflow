import React from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import { StatusBar } from 'expo-status-bar';
import { SafeAreaProvider, useSafeAreaInsets } from 'react-native-safe-area-context';
import { Ionicons } from '@expo/vector-icons';
import { StoreProvider, useStore } from './src/state/store';
import { SheetProvider, useSheets } from './src/state/sheets';
import { BillScannerSheet, CatalogCaptureSheet, ProfileSheet, UpiQrSheet } from './src/screens/Sheets';
import { AuthScreen } from './src/screens/AuthScreen';
import { VoiceHomeScreen } from './src/screens/VoiceHomeScreen';
import { CatalogScreen } from './src/screens/CatalogScreen';
import { OrdersScreen } from './src/screens/OrdersScreen';
import { KhataScreen } from './src/screens/KhataScreen';
import { tap } from './src/components/ui';
import { colors } from './src/theme';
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
      <>
        <StatusBar style="light" />
        <AuthScreen />
      </>
    );
  }

  const newCount = orders.filter((o) => o.status === 'NEW').length;
  return (
    <View style={{ flex: 1, backgroundColor: colors.ivory }}>
      <StatusBar style="dark" />
      <View style={{ flex: 1, paddingTop: insets.top }}>
        {tab === 'voice' && <VoiceHomeScreen />}
        {tab === 'catalog' && <CatalogScreen />}
        {tab === 'orders' && <OrdersScreen />}
        {tab === 'khata' && <KhataScreen />}
      </View>
      {sheet === 'catalog' && <CatalogCaptureSheet onClose={close} />}
      {sheet === 'bill' && <BillScannerSheet onClose={close} />}
      {sheet === 'upi' && <UpiQrSheet onClose={close} />}
      {sheet === 'profile' && <ProfileSheet onClose={close} />}
      <View style={[styles.dock, { paddingBottom: Math.max(insets.bottom, 10) }]}>
        {TABS.map((t) => {
          const on = tab === t.key;
          return (
            <Pressable
              key={t.key}
              accessibilityRole="tab"
              accessibilityState={{ selected: on }}
              onPress={() => { tap(); setTab(t.key); }}
              style={styles.tab}
            >
              <View>
                <Ionicons name={on ? t.iconOn : t.icon} size={24} color={on ? colors.saffron : colors.inkSecondary} />
                {t.key === 'orders' && newCount > 0 && (
                  <View style={styles.badge}><Text style={styles.badgeText}>{newCount}</Text></View>
                )}
              </View>
              <Text style={[styles.tabText, on && { color: colors.saffron }]}>{t.label}</Text>
            </Pressable>
          );
        })}
      </View>
    </View>
  );
}

export default function App() {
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
  dock: { flexDirection: 'row', backgroundColor: colors.card, borderTopWidth: 1, borderTopColor: colors.sandstoneVariant, paddingTop: 8 },
  tab: { flex: 1, alignItems: 'center', gap: 3, paddingVertical: 2 },
  tabText: { fontSize: 11, fontWeight: '700', color: colors.inkSecondary },
  badge: { position: 'absolute', top: -4, right: -10, backgroundColor: colors.saffron, minWidth: 16, height: 16, borderRadius: 8, alignItems: 'center', justifyContent: 'center', paddingHorizontal: 3 },
  badgeText: { color: '#fff', fontSize: 10, fontWeight: '800' },
});
