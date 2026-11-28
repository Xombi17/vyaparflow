import React from 'react';
import { KeyboardAvoidingView, Modal, Platform, Pressable, ScrollView, StyleSheet, View, type TextInputProps } from 'react-native';
import { Text, TextInput } from './Text';
import { Ionicons } from '@expo/vector-icons';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { colors, radius } from '../theme';

export function Sheet({ visible, title, onClose, children }: { visible: boolean; title: string; onClose: () => void; children: React.ReactNode }) {
  const insets = useSafeAreaInsets();
  return (
    <Modal visible={visible} animationType="slide" presentationStyle="pageSheet" onRequestClose={onClose}>
      <KeyboardAvoidingView style={{ flex: 1, backgroundColor: colors.cream }} behavior={Platform.OS === 'ios' ? 'padding' : undefined}>
        <View style={styles.head}>
          <Text style={styles.title}>{title}</Text>
          <Pressable accessibilityLabel="Close" onPress={onClose} hitSlop={12}><Ionicons name="close-circle" size={28} color={colors.soft} /></Pressable>
        </View>
        <ScrollView contentContainerStyle={{ padding: 18, paddingBottom: insets.bottom + 30 }} keyboardShouldPersistTaps="handled">{children}</ScrollView>
      </KeyboardAvoidingView>
    </Modal>
  );
}

export function Field({ label, ...p }: { label: string } & TextInputProps) {
  return (
    <View style={{ marginBottom: 12 }}>
      <Text style={styles.label}>{label}</Text>
      <TextInput placeholderTextColor={colors.soft} {...p} style={[styles.input, p.multiline && { minHeight: 80, textAlignVertical: 'top' }, p.style]} />
    </View>
  );
}

const styles = StyleSheet.create({
  head: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', padding: 18, paddingBottom: 6 },
  title: { fontSize: 30, fontWeight: '400', color: colors.ink, flex: 1, letterSpacing: -1.3 },
  label: { color: colors.muted, fontSize: 13, fontWeight: '500', marginBottom: 6 },
  input: { backgroundColor: colors.field, borderWidth: 1, borderColor: colors.line, borderRadius: radius.btn, paddingHorizontal: 14, paddingVertical: 13, color: colors.ink, fontSize: 16 },
});
