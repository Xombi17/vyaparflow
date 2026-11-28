# VyaparFlow mobile (iOS beta)

Expo / React Native (TypeScript) companion to the Android app. It follows the Android layout and palette: four-tab dock (Voice OS, Catalog, Orders, Khata & GST), a tap-to-talk style voice home, and the same fictional demo shop. Expo was chosen because Swift builds need a Mac, and this lets the team produce iOS builds from any machine through EAS Build.

## What is built

- **Demo store** with fictional data, used when no Firebase keys are set or when the tester taps *Launch Demo Store*. Nothing leaves the phone.
- **Google sign-in and Firestore sync** (`src/data/firebase.ts`, `repo.ts`, `components/GoogleSignInButton.tsx`). Uses the named database and owner-scoped `users/{uid}/products|orders|ledger` paths shared with Android and web. Live snapshot listeners, offline/saving/error states, a first-login profile that never overwrites one made on web or Android, and all merchant data cleared on sign-out or account change.
- **Microphone and "Hey Vyapar" wake word** (`src/util/voice.ts`) through `expo-speech-recognition`, in the shop's language (hi, mr, ta, en-IN). Wake word works while the app is open, like Android's foreground mode. Replies are read aloud.
- **Camera catalog capture**: photo plus spoken or typed description becomes an editable product draft with HSN and GST. The photo is saved as a Firestore-sized thumbnail (under the 120,000-character rule).
- **Supplier bill scanner**: photo plus optional text lines. Items match your catalog, restock stock, and log a purchase with GST input tax credit in one atomic write.
- **UPI QR counter**: a real `upi://pay` QR for your UPI ID and amount, then log the sale.
- **GST invoice PDFs** from the ledger, orders, or the QR sale, with CGST/SGST split, shared through the iOS share sheet.
- Voice OS parser (sales, udhaar, expenses, stock, add product, pickup), catalog search and filters, orders flow, Khata and GST charts, shop profile.

## Configure the shared Firebase project

Copy `.env.example` to `.env` and fill it with the client configuration from Varad's private channel. The iOS app is registered in the shared Firebase project with bundle ID `com.vyaparflow.app`. Never commit `.env`.

| Variable | Same as Android |
| --- | --- |
| `EXPO_PUBLIC_FIREBASE_API_KEY`, `_AUTH_DOMAIN`, `_PROJECT_ID`, `_APP_ID` | Firebase web app config for the shared project |
| `EXPO_PUBLIC_FIRESTORE_DATABASE_ID` | The live named database from Android's `firestore_database_id`, also listed in `.env.example` |
| `EXPO_PUBLIC_GOOGLE_WEB_CLIENT_ID` | `default_web_client_id` |
| `EXPO_PUBLIC_GOOGLE_IOS_CLIENT_ID` | The iOS OAuth client ID from the registered iOS app's `GoogleService-Info.plist` |
| `EXPO_PUBLIC_AI_ENABLED` | Optional. Turns on Gemini photo cataloging and bill OCR with Android's models. Needs App Check for iOS |

As of 29 November 2026 IST, the live database uses the repository-root `firestore.rules`. Firestore App Check is unenforced and Firebase AI Logic enforces App Check. Keep Gemini disabled until iOS attestation is wired and verified.

## Not built or not verified

- Physical iPhone and simulator runs are pending. Live sign-in, sync, and Gemini still need device verification.
- Voice, camera, and wake word need a development or TestFlight build. They do not work in Expo Go (typing still does).
- Cloud bill OCR is off by default. Without it, the scanner parses typed lines, and a photo alone produces a clearly labeled sample bill.
- UPI payments are not verified automatically (same as Android). Orders are read from Firestore and status-updated here; creating ONDC and WhatsApp orders is not part of this app.
- Not ported: onboarding walkthrough, notification center, OCEN simulator, campaign studio, end-of-day briefing, deep link receiver.

## Run it

```bash
cd mobile
npm install
npx expo start        # Expo Go: demo store and typed commands only
npx expo run:ios      # development build on a Mac
npm run lint          # tsc --noEmit
npx expo export --platform ios   # verifies the iOS bundle compiles
```

For an internal iPhone build, link `mobile/` to the team's Expo project with `eas init`. Run `eas env:push preview --path .env`, register the test iPhone with `eas device:create`, then run `eas build --platform ios --profile beta` with Apple signing. The `development` profile targets the iOS simulator.

## Ship an iOS beta (TestFlight)

This needs credentials only Varad or Shreyesh hold. Do not commit them.

1. Enrol in the Apple Developer Program and create an app in App Store Connect with bundle ID `com.vyaparflow.app` (change `ios.bundleIdentifier` in `app.json` first if the brand ID differs).
2. `npm i -g eas-cli`, then `eas login` and `eas init` in `mobile/`.
3. Run `eas env:push production --path .env`, then `eas build --platform ios --profile production` with Apple signing.
4. `eas submit --platform ios`, then add testers in App Store Connect > TestFlight. Testers install through the TestFlight app via a public link or email invite.
5. Without a paid Apple account, use `eas build --profile development` for the simulator, or Expo Go for quick demos.

Record the build number and QA results in `.planning/TEAM-HANDOFF.md`. Share the tester link through the team's private channel.

## Status

Typechecks and bundles for iOS (`expo export --platform ios`). Bill parser and voice parser spot-checked in Node. Not yet run on an iPhone or the simulator.
