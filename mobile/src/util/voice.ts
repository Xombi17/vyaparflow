// Microphone + "Hey Vyapar" wake word (foreground only, like Android's VoiceSpeechController wake mode).
// expo-speech-recognition is a native module: it works in a development/TestFlight build, not in Expo Go.
import { useCallback, useEffect, useRef, useState } from 'react';
import * as Speech from 'expo-speech';
import type { DialectTag } from '../types';

type SR = typeof import('expo-speech-recognition').ExpoSpeechRecognitionModule;
let mod: SR | null = null;
try {
  // eslint-disable-next-line @typescript-eslint/no-require-imports
  mod = require('expo-speech-recognition').ExpoSpeechRecognitionModule as SR;
  if (!mod || typeof mod.start !== 'function') mod = null;
} catch {
  mod = null;
}

export const VOICE_AVAILABLE = mod !== null;

/** Wake phrase incl. common mis-hearings (mirrors Android's wakePrefixRegex). */
export const WAKE_REGEX =
  /(?:hey|he|hi|hello|ok|okay|namaste|namaskar|vanakkam)\s+(?:vyapar\s*flow|vyaparflow|vyapar|vyapaar|viapar|byapar|wyapar|vapor|vaper)|हे\s*(?:व्यापार|व्यापर)|ओके\s*(?:व्यापार|व्यापर)/i;

export function stripWake(text: string): string {
  return text.replace(WAKE_REGEX, '').replace(/^[\s,.:\-]+/, '').trim();
}

interface Options {
  dialect: DialectTag;
  /** Called with a finished command transcript. */
  onCommand: (text: string) => void;
  /** Speak replies with the soundbox voice (also used for the wake acknowledgement). */
  soundbox: boolean;
}

export type VoiceState = 'idle' | 'wake' | 'listening';

export function useVoice({ dialect, onCommand, soundbox }: Options) {
  const [state, setState] = useState<VoiceState>('idle');
  const [partial, setPartial] = useState('');
  const [error, setError] = useState<string | null>(null);
  const wantWake = useRef(false);
  const stateRef = useRef<VoiceState>('idle');
  const cmd = useRef(onCommand);
  cmd.current = onCommand;
  const speakAck = useRef(soundbox);
  speakAck.current = soundbox;
  const finished = useRef(false);

  const set = (s: VoiceState) => { stateRef.current = s; setState(s); };

  const begin = useCallback((kind: 'wake' | 'listening') => {
    if (!mod) return;
    finished.current = false;
    setPartial('');
    set(kind);
    mod.start({
      lang: dialect,
      interimResults: true,
      continuous: kind === 'wake',
      addsPunctuation: false,
      contextualStrings: ['Hey Vyapar', 'VyaparFlow', 'udhaar', 'kurta', 'saree', 'rupaye', 'stock'],
    });
  }, [dialect]);

  const stop = useCallback(() => {
    wantWake.current = false;
    mod?.abort();
    set('idle');
    setPartial('');
  }, []);

  const requestPermission = useCallback(async (): Promise<boolean> => {
    if (!mod) { setError('Microphone recognition needs the VyaparFlow app build (not Expo Go).'); return false; }
    const r = await mod.requestPermissionsAsync();
    if (!r.granted) { setError('Allow Microphone and Speech Recognition in Settings to use voice.'); return false; }
    setError(null);
    return true;
  }, []);

  /** One-shot: tap the orb, speak a command. */
  const listenOnce = useCallback(async () => {
    if (!(await requestPermission())) return;
    Speech.stop();
    mod?.abort();
    begin('listening');
  }, [begin, requestPermission]);

  const setWake = useCallback(async (on: boolean) => {
    if (!on) { stop(); return; }
    if (!(await requestPermission())) return;
    wantWake.current = true;
    begin('wake');
  }, [begin, requestPermission, stop]);

  useEffect(() => {
    if (!mod) return;
    const subs = [
      mod.addListener('result', (e) => {
        const text = e.results?.[0]?.transcript?.trim() ?? '';
        setPartial(text);
        if (stateRef.current === 'wake' && WAKE_REGEX.test(text)) {
          const rest = stripWake(text);
          if (e.isFinal && rest) { finished.current = true; mod?.abort(); cmd.current(rest); return; }
          if (!rest) {
            // Only the wake phrase so far: acknowledge, then capture the command.
            mod?.abort();
            if (speakAck.current) Speech.speak(dialect === 'en-IN' ? "Yes, I'm listening" : 'Ji, boliye', { language: dialect });
            setTimeout(() => begin('listening'), speakAck.current ? 1300 : 150);
          }
          return;
        }
        if (stateRef.current === 'listening' && e.isFinal && text) {
          finished.current = true;
          cmd.current(stripWake(text) || text);
        }
      }),
      mod.addListener('end', () => {
        if (stateRef.current === 'listening') {
          // Command finished (or nothing heard). Go back to waiting for the wake word if it is on.
          if (wantWake.current) setTimeout(() => begin('wake'), 400); else set('idle');
        } else if (stateRef.current === 'wake' && wantWake.current && finished.current) {
          setTimeout(() => begin('wake'), 600);
        } else if (stateRef.current === 'wake' && wantWake.current) {
          // iOS ends long recognition sessions on its own; restart to keep listening.
          setTimeout(() => { if (wantWake.current && stateRef.current === 'wake') begin('wake'); }, 500);
        }
      }),
      mod.addListener('error', (e) => {
        if (e.error === 'aborted' || e.error === 'no-speech') return;
        setError(e.message || 'Voice recognition error');
        if (!wantWake.current) set('idle');
      }),
    ];
    return () => { subs.forEach((s) => s.remove()); mod?.abort(); wantWake.current = false; };
  }, [begin, dialect]);

  return { state, partial, error, available: VOICE_AVAILABLE, listenOnce, setWake, stop };
}
