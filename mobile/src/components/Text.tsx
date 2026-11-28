import React from 'react';
import { StyleSheet, Text as RNText, TextInput as RNTextInput, type TextInputProps, type TextProps } from 'react-native';
import { fonts } from '../theme';

/** Map a numeric fontWeight to the matching Inter Tight file, since RN needs one family per weight. */
function withFont<T extends { fontWeight?: any; fontFamily?: string }>(style: unknown): T[] {
  const flat = (StyleSheet.flatten(style as never) || {}) as T;
  const w = String(flat.fontWeight ?? '400');
  const family = flat.fontFamily ?? (w === 'bold' || w >= '800' ? fonts.bold : w >= '700' ? fonts.semibold : w >= '500' ? fonts.medium : fonts.regular);
  return [{ ...flat, fontFamily: family, fontWeight: 'normal' } as T];
}

export function Text({ style, ...p }: TextProps) {
  return <RNText {...p} style={withFont(style)} />;
}

export const TextInput = React.forwardRef<React.ComponentRef<typeof RNTextInput>, TextInputProps>(function TextInput({ style, ...p }, ref) {
  return <RNTextInput ref={ref} {...p} style={withFont(style)} />;
});
