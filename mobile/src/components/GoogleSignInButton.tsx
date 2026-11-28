import React, { useEffect, useState } from 'react';
import { Platform } from 'react-native';
import { Text } from './Text';
import * as Google from 'expo-auth-session/providers/google';
import * as WebBrowser from 'expo-web-browser';
import { GoogleAuthProvider, signInWithCredential } from 'firebase/auth';
import { getFirebase } from '../data/firebase';
import { GOOGLE_IOS_CLIENT_ID, GOOGLE_WEB_CLIENT_ID } from '../config';
import { Button } from './ui';

WebBrowser.maybeCompleteAuthSession();

/**
 * Google sign-in into the shared Firebase project. Mount only when GOOGLE_CONFIGURED is true.
 * Uses the same Web client ID Android passes to CredentialManager (default_web_client_id) plus an iOS client ID.
 */
export function GoogleSignInButton() {
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [request, response, promptAsync] = Google.useIdTokenAuthRequest({
    iosClientId: GOOGLE_IOS_CLIENT_ID || undefined,
    webClientId: GOOGLE_WEB_CLIENT_ID || undefined,
    clientId: GOOGLE_WEB_CLIENT_ID || undefined,
    redirectUri: Platform.OS === 'ios' && GOOGLE_IOS_CLIENT_ID
      ? `${GOOGLE_IOS_CLIENT_ID.split('.').reverse().join('.')}:/oauthredirect`
      : undefined,
  });

  useEffect(() => {
    if (!response) return;
    if (response.type === 'success') {
      const idToken = response.params?.id_token;
      if (!idToken) { setError('Google did not return an ID token.'); setBusy(false); return; }
      signInWithCredential(getFirebase().auth, GoogleAuthProvider.credential(idToken))
        .catch((e: Error) => setError(e.message))
        .finally(() => setBusy(false));
    } else {
      setBusy(false);
      if (response.type === 'error') setError(response.error?.message ?? 'Google sign-in failed.');
    }
  }, [response]);

  return (
    <>
      <Button
        label={busy ? 'Signing in…' : 'Continue with Google'}
        disabled={!request || busy}
        onPress={() => { setError(null); setBusy(true); promptAsync().catch((e: Error) => { setError(e.message); setBusy(false); }); }}
      />
      {error && <Text style={{ color: '#FFB4A8', fontSize: 12, textAlign: 'center', marginTop: 8 }}>{error}</Text>}
    </>
  );
}
