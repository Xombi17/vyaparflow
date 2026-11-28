import React, { useRef, useState } from 'react';
import { ActivityIndicator, Modal, Pressable, StyleSheet, View } from 'react-native';
import { Text } from './Text';
import { CameraView, useCameraPermissions } from 'expo-camera';
import { manipulateAsync, SaveFormat } from 'expo-image-manipulator';
import { Ionicons } from '@expo/vector-icons';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { Button } from './ui';
import { colors } from '../theme';

export interface Captured { uri: string; base64: string }

/** Resize to maxWidth and re-encode as JPEG so uploads, AI calls and Firestore thumbnails stay small. */
export async function shrinkJpeg(uri: string, maxWidth: number, quality: number): Promise<Captured> {
  const r = await manipulateAsync(uri, [{ resize: { width: maxWidth } }], { compress: quality, format: SaveFormat.JPEG, base64: true });
  return { uri: r.uri, base64: r.base64 ?? '' };
}

/**
 * Smallest JPEG thumbnail under Firestore's 120,000-character photoThumbnailBase64 rule.
 * Tries decreasing sizes until it fits.
 */
export async function catalogThumbnail(uri: string): Promise<string | null> {
  for (const [w, q] of [[480, 0.5], [360, 0.45], [256, 0.4], [160, 0.35]] as const) {
    const c = await shrinkJpeg(uri, w, q);
    if (c.base64 && c.base64.length <= 110000) return c.base64;
  }
  return null;
}

interface Props { visible: boolean; title: string; hint?: string; onCancel: () => void; onCaptured: (c: Captured) => void }

export function CameraCapture({ visible, title, hint, onCancel, onCaptured }: Props) {
  const [perm, requestPerm] = useCameraPermissions();
  const ref = useRef<CameraView>(null);
  const [busy, setBusy] = useState(false);
  const insets = useSafeAreaInsets();

  const shoot = async () => {
    if (!ref.current || busy) return;
    setBusy(true);
    try {
      const pic = await ref.current.takePictureAsync({ quality: 0.8, skipProcessing: false });
      onCaptured(await shrinkJpeg(pic.uri, 1280, 0.7));
    } finally {
      setBusy(false);
    }
  };

  return (
    <Modal visible={visible} animationType="slide" onRequestClose={onCancel} presentationStyle="fullScreen">
      <View style={[styles.root, { paddingTop: insets.top, paddingBottom: insets.bottom + 12 }]}>
        <View style={styles.top}>
          <Pressable accessibilityLabel="Close camera" onPress={onCancel} hitSlop={12}><Ionicons name="close" size={28} color="#fff" /></Pressable>
          <Text style={styles.title}>{title}</Text>
          <View style={{ width: 28 }} />
        </View>
        {!perm ? (
          <ActivityIndicator color="#fff" style={{ flex: 1 }} />
        ) : !perm.granted ? (
          <View style={styles.center}>
            <Text style={styles.msg}>VyaparFlow needs the camera to photograph products and supplier bills. Photos are used only for this action.</Text>
            <View style={{ height: 14 }} />
            <Button label={perm.canAskAgain ? 'Allow camera' : 'Open Settings to allow'} onPress={() => { requestPerm(); }} />
          </View>
        ) : (
          <>
            <CameraView ref={ref} style={styles.cam} facing="back" />
            {hint && <Text style={styles.hint}>{hint}</Text>}
            <Pressable accessibilityLabel="Take photo" onPress={shoot} style={styles.shutterOuter} disabled={busy}>
              {busy ? <ActivityIndicator color={colors.burgundy} /> : <View style={styles.shutter} />}
            </Pressable>
          </>
        )}
      </View>
    </Modal>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: '#000' },
  top: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', paddingHorizontal: 16, paddingVertical: 10 },
  title: { color: '#fff', fontWeight: '800', fontSize: 17 },
  cam: { flex: 1, borderRadius: 20, overflow: 'hidden', marginHorizontal: 8 },
  hint: { color: '#E9E4DA', textAlign: 'center', marginTop: 10, paddingHorizontal: 24 },
  shutterOuter: { alignSelf: 'center', marginTop: 14, width: 78, height: 78, borderRadius: 39, borderWidth: 4, borderColor: '#fff', alignItems: 'center', justifyContent: 'center' },
  shutter: { width: 60, height: 60, borderRadius: 30, backgroundColor: '#fff' },
  center: { flex: 1, alignItems: 'center', justifyContent: 'center', padding: 28 },
  msg: { color: '#fff', textAlign: 'center', lineHeight: 22, fontSize: 15 },
});
