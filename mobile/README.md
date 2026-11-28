# VyaparFlow mobile (iOS beta)

Expo / React Native (TypeScript) companion to the Android app. It follows the Android layout and palette: four-tab dock (Voice OS, Catalog, Orders, Khata & GST), a tap-to-talk style voice home, and the same fictional demo shop. Expo was chosen because Swift builds need a Mac, and this lets the team produce iOS builds from any machine through EAS Build.

## What is built

- **Demo store** with fictional data, used when no Firebase keys are set or when the tester taps *Launch Demo Store*. Nothing leaves the phone.
- **Google sign-in and Firestore sync** (`src/data/firebase.ts`, `repo.ts`, `components/GoogleSignInButton.tsx`). Same named database (`ai-studio-android-vyaparfl-78216382-6c7a-45c2-aeaa-cec33e548d4e`), same `users/{uid}/products|orders|ledger` paths and the same field allow-lists as `android/firestore.rules`. Live snapshot listeners, offline/saving/error states, a first-login profile that never overwrites one made on web or Android, and all merchant data cleared on sign-out or account change.
- **Microphone and "Hey Vyapar" wake word** (`src/util/voice.ts`) through `expo-speech-recognition`, in the shop's language (hi, mr, ta, en-IN). Wake word works while the app is open, like Android's foreground mode. Replies are read aloud.
- **Camera catalog capture**: photo plus spoken or typed description becomes an editable product draft with HSN and GST. The photo is saved as a Firestore-sized thumbnail (under the 120,000-character rule).
- **Supplier bill scanner**: photo plus optional text lines. Items match your catalog, restock stock, and log a purchase with GST input tax credit in one atomic write.
- **UPI QR counter**: a real `upi://pay` QR for your UPI ID and amount, then log the sale.
- **GST invoice PDFs** from the ledger, orders, or the QR sale, with CGST/SGST split, shared through the iOS share sheet.
- Voice OS parser (sales, udhaar, expenses, stock, add product, pickup), catalog search and filters, orders flow, Khata and GST charts, shop profile.

## Configure the shared Firebase project

Android reads its project values from `google-services.json` and `res/values/firebase_applet_config.xml`, neither of which is in the repository. Copy `.env.example` to `.env` and fill it from Varad's private channel. Never commit `.env`.

| Variable | Same as Android |
| --- | --- |
| `EXPO_PUBLIC_FIREBASE_API_KEY`, `_AUTH_DOMAIN`, `_PROJECT_ID`, `_APP_ID` | The Firebase **web app** config of the same project (a new iOS app in the project also works with the iOS app ID) |
| `EXPO_PUBLIC_FIRESTORE_DATABASE_ID` | `firestore_database_id` (`ai-studio-android-vyaparfl-78216382-6c7a-45c2-aeaa-cec33e548d4e`) |
| `EXPO_PUBLIC_GOOGLE_WEB_CLIENT_ID` | `default_web_client_id` |
| `EXPO_PUBLIC_GOOGLE_IOS_CLIENT_ID` | **New.** Android's keys cannot sign in on iOS. Create an OAuth client of type iOS for bundle ID `com.vyaparflow.app` in the same Google Cloud project |
| `EXPO_PUBLIC_AI_ENABLED` | Optional. Turns on Gemini photo cataloging and bill OCR with Android's models. Needs App Check for iOS |

Open items for Varad: Firebase App Check for iOS (Android uses reCAPTCHA or debug providers, so Firestore enforcement would block this app), and adding the iOS app to the Firebase project.

## Not built or not verified

- Nothing has run on a physical iPhone or the simulator. The keys above do not exist in this repo, so sign-in, sync, and Gemini are untested against the real project.
- Voice, camera, and wake word need a development or TestFlight build. They do not work in Expo Go (typing still does).
- Cloud bill OCR is off by default. Without it, the scanner parses typed lines, and a photo alone produces a clearly labeled sample bill.
- UPI payments are not verified automatically (same as Android). Orders are read from Firestore and status-updated here; creating ONDC and WhatsApp orders is not part of this app.
- Not ported: onboarding walkthrough, notification center, OCEN simulator, campaign studio, end-of-day briefing, deep link receiver.

## Run it

```bash
cd mobile
npm install
npx expo start        # Expo Go: demo store and typed commands only
npx expo run:ios      # development build on a Mac, or: eas build --profile development
npm run lint          # tsc --noEmit
npx expo export --platform ios   # verifies the iOS bundle compiles
```

## Ship an iOS beta (TestFlight)

This needs credentials only Varad or Shreyesh hold. Do not commit them.

1. Enrol in the Apple Developer Program and create an app in App Store Connect with bundle ID `com.vyaparflow.app` (change `ios.bundleIdentifier` in `app.json` first if the brand ID differs).
2. `npm i -g eas-cli`, then `eas login` and `eas init` in `mobile/`.
3. `eas build --platform ios --profile production` (EAS manages signing).
4. `eas submit --platform ios`, then add testers in App Store Connect > TestFlight. Testers install through the TestFlight app via a public link or email invite.
5. Without a paid Apple account, use `eas build --profile development` for the simulator, or Expo Go for quick demos.

Record the build number and the tester link in `.planning/TEAM-HANDOFF.md`, not in this repo's code.

## Status

Typechecks and bundles for iOS (`expo export --platform ios`). Bill parser and voice parser spot-checked in Node. Not yet run on an iPhone or the simulator.
