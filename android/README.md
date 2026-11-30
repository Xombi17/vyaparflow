# VyaparFlow for Android

> **Monorepo baseline.** Open this directory in Android Studio. The local Firebase config and demo signing material are provided through the team. Restore the Gradle wrapper scripts and JAR before using the wrapper commands below. The checked-in database ID is a placeholder and the reCAPTCHA site key is empty. Set the actual named database consistently here, in `firebase.json`, and in the backend configuration before testing live sync.


**Voice-First Autonomous Commerce, ONDC Cataloging, Order Logistics & GST Invoicing OS for Bharat's MSMEs.**

VyaparFlow lets neighborhood shopkeepers, handloom weavers, kirana owners, and small wholesalers run their entire business hands-free in **Hindi / Hinglish, Marathi, Tamil, or Indian English**. Speak naturally (or say **"Hey Vyapar"**) to catalog products with automatic HSN/GST classification, publish to ONDC & WhatsApp, log sales/udhaar, generate GST Tax Invoice PDFs, scan wholesaler bills for Input Tax Credit (ITC), and hear real-time UPI Soundbox alerts — all rendered in a smooth **120Hz+ adaptive Liquid Bharat Glass** Jetpack Compose interface.

> **New to this codebase?**
> - Start with [FEATURES.md](../FEATURES.md) for release scope and feature status, and the [team handoff](../.planning/TEAM-HANDOFF.md) for ownership and integration.
> - Agent entry points: [AGENTS.md](../AGENTS.md), [CLAUDE.md](../CLAUDE.md), and [GEMINI.md](../GEMINI.md).
> - Read **[`CONTEXT.md`](../CONTEXT.md)** for full architecture, data models, Firebase rules, hybrid AI pipeline, and engineering invariants.
> - Read **[`STATUS.md`](../STATUS.md)** for what is complete, what is currently simulated for demo/hackathon mode, and the complete checklist of tasks pending before Google Play & market launch.

---

## Core Capabilities

- **Hybrid Voice OS ("Jarvis" Multi-Turn Agent + `"Hey Vyapar"` Wake Word)**
  - **On-Device Edge AI (`<20ms`, 100% Offline):** Instant multilingual NLU, conversational slot-filling (asks follow-up questions & voice confirmation before saving), Indian HSN/GST slab lookup, and store CFO analytics with zero data leaving the phone.
  - **Cloud Multimodal AI (Firebase AI Logic — Gemini 3.5 Flash Lite / Gemini 3.8 Flash):** Handles complex conversational reasoning, product photo → ONDC SEO cataloging, and wholesaler paper bill OCR for ITC capture.
  - **3 Switchable AI Modes:** `Edge AI First`, `100% Offline`, and `Gemini 3 Cloud`.
- **4 Regional Dialects + Soundbox TTS:** Hindi/Hinglish (`hi-IN`), Marathi (`mr-IN`), Tamil (`ta-IN`), and Indian English (`en-IN`).
- **ONDC & WhatsApp Catalog Studio:** Photo + voice SKU creation, bilingual SEO descriptions, live stock controls, Buyer Storefront Preview, and WhatsApp broadcast studio.
- **Orders, UPI QR Counter POS & Soundbox Alerts:** Incoming order queue, courier pickup scheduling, instant scannable Bharat UPI QR counter checkout, non-interruptive **Notification Center**, and external payment clearance deep-link (`vyaparflow://payment`).
- **Khata, GST & Cashflow Analytics:** 7-day interactive revenue/expense/GST charts, GSTR-1 filing readiness summary, GST Tax Invoice PDF generation & sharing (`FileProvider`), Udhaar tracking with WhatsApp reminders, and **OCEN 4.0 Credit Simulator**.
- **Offline-First Resilience:** Real-time connectivity monitoring + offline action queue with simulated Airplane Mode testing.
- **High-Refresh Performance Engine:** Native 120Hz/144Hz display mode negotiation, Android Adaptive Refresh Rate (ARR) frame-rate hints, in-memory bitmap LRU caching, and an optional live Choreographer FPS HUD.
- **Built-In Motion Demo Reel:** 6-shot dark-studio kinetic product promo video with 124 BPM procedural BGM, UI SFX, voiceover ducking, and a **Clean Mode** toggle for watermark-free screen recording.

---

## Tech Stack & Requirements

| Component | Version / Details |
|---|---|
| **Language** | Kotlin `2.4.21` (100% Kotlin + Coroutines/Flow) |
| **UI Toolkit** | Jetpack Compose (BOM `2024.09.00`) + Material 3 |
| **Android Gradle Plugin** | `9.1.1` |
| **Gradle** | `9.3.1` |
| **SDK Targets** | `compileSdk = 36` (`minorApiLevel = 1`), `targetSdk = 36`, `minSdk = 24` |
| **JDK Required** | **JDK 17 or JDK 21** (Android Studio bundled JBR works out of the box) |
| **Backend & AI** | Firebase BOM `35.1.0` (Auth, Firestore named DB, Firebase AI Logic, App Check) |
| **Authentication** | Google Sign-In via Jetpack `CredentialManager` (`GetSignInWithGoogleOption`) |
| **Image Loading** | Coil Compose `2.7.0` |
| **Testing** | JUnit 4, Robolectric `4.16.1`, Coroutines Test, Firebase Rules Node tests (`firestore.test.js`) |

---

## Quick Start: Running in Android Studio

Because this project was exported from a cloud build environment, two local files are intentionally omitted from Git for security/portability:
1. `debug.keystore` (stored safely in base64 as `debug.keystore.base64` so every developer gets the exact same debug SHA-1/SHA-256 fingerprint).
2. `local.properties` (points Gradle to your machine's Android SDK path).

Use the automated setup script below to prepare your local machine in under 30 seconds.

### Option A: Automated Setup Script (Recommended)

#### macOS / Linux
```bash
chmod +x scripts/setup-android-studio.sh
./scripts/setup-android-studio.sh
```

#### Windows (PowerShell)
```powershell
Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass
.\scripts\setup-android-studio.ps1
```

**What the script automatically does:**
- Verifies your **JDK (17+)** and **Android SDK** installation.
- Decodes `debug.keystore.base64` → `debug.keystore` (without overwriting if it already exists) and prints your **SHA-1 / SHA-256** fingerprints.
- Creates `.env` from `.env.example` if missing.
- Creates `local.properties` pointing to your local Android SDK (gitignored).
- Bootstraps the Gradle wrapper (`./gradlew` / `gradlew.bat`) if `gradle` is installed on your PATH.
- Checks `app/google-services.json` and prints your exact next steps for Android Studio.

---

### Offline voice on an ARM64 phone

On Linux x86-64, install Android NDK `27.2.12479018`, set `ANDROID_HOME`, then run these commands from the Android project:

```bash
./scripts/provision_cactus_shruti.sh
./gradlew :app:assembleDebug :app:testDebugUnitTest
```

The provisioner verifies Cactus 4.1.4 and builds the ARM64 JNI library. On the app's voice home screen, choose **Enable offline Hindi and Hinglish speech** to download and verify the 29.5 MB Shruti model. The app reopens the cached model automatically. Tap the mic, speak, then tap Stop. The **Soundbox** uses an installed offline Android TTS voice for the selected language. Android speech and typed entry are available in builds without the Cactus library.

Cactus transcription, local command parsing and Soundbox readback do not require a hosted FastAPI server. Test the offline workflow in a fictional guest session. Live Google sign-in and catalog sync use the team's Firebase configuration.

### Option B: Manual Setup in Android Studio

1. **Install Prerequisites:**
   - **Android Studio** (latest Canary/Beta/Stable release supporting **AGP 9.1.1** and **Gradle 9.3.1**).
   - **Android SDK Platform 36** (SDK Manager → SDK Platforms → Android 16 / API 36, including minor API 36.1 if prompted) + **Android SDK Build-Tools 36**.
   - **JDK 17 or 21** (Settings → Build, Execution, Deployment → Build Tools → Gradle → Gradle JDK → Embedded JBR 21).

2. **Decode the Shared Debug Keystore (Critical for Google Sign-In):**
   - **macOS/Linux:**
     ```bash
     base64 --decode debug.keystore.base64 > debug.keystore
     ```
     *(On older macOS BSD `base64`, use `base64 -D -i debug.keystore.base64 -o debug.keystore`)*
   - **Windows PowerShell:**
     ```powershell
     [IO.File]::WriteAllBytes("debug.keystore", [Convert]::FromBase64String((Get-Content "debug.keystore.base64" -Raw)))
     ```

3. **Create `.env`:**
   ```bash
   cp .env.example .env
   ```
   *(No `GEMINI_API_KEY` is required — VyaparFlow uses Firebase AI Logic authenticated via Firebase App Check.)*

4. **Open in Android Studio:**
   - Choose **File → Open** and select the project root folder (containing `settings.gradle.kts`).
   - Wait for **Gradle Sync** to finish.
   - *(Optional)* If you want `./gradlew` on CLI and didn't run the script, open Android Studio's Terminal and run `gradle wrapper --gradle-version 9.3.1`.

5. **Configure App Check for local debugging:** Existing debug installations may retain the formerly shared token. Preserve any needed local data before clearing app data: clearing removes local app data, including unsynced work. After clearing, run the debug app, find its newly generated token in Logcat under `DebugAppCheckProvider`, and privately register it in **Firebase Console → App Check → Apps → VyaparFlow → Manage debug tokens**. Coordinate replacement registrations across developers before revoking the shared token. Do not share tokens or distribute debug APKs.

6. **Run on Device or Emulator:**
   - Select an Android 7.0+ (API 24+) emulator **with Google Play Services** (required for Google Sign-In via Credential Manager) or a physical Android device with USB Debugging enabled.
   - Click **Run (`▶`)**.
   - Want to test immediately without signing into Google? Tap **"Launch Demo User (Pre-Seeded Store)"** on the Sign-In screen to load 10 SKUs, 8 orders, and 14 Khata/GST entries locally.

---

## Using Your Own Firebase Project (Required for Production)

If you are deploying VyaparFlow under your own Firebase/GCP account instead of the starter project:

1. Create a Firebase project at [console.firebase.google.com](https://console.firebase.google.com).
2. Add an Android app with your `applicationId` (currently `com.aistudio.vyaparflow.krmxvp` in `app/build.gradle.kts` — see `STATUS.md` before changing for Play Store).
3. Register both your **Debug** and **Release / Play App Signing** SHA-1 and SHA-256 fingerprints in Firebase Project Settings:
   ```bash
   keytool -list -v -keystore debug.keystore -alias androiddebugkey -storepass android -keypass android
   ```
4. Enable **Firebase Authentication → Sign-in method → Google**.
5. Create a **Cloud Firestore** database and update `firestore_database_id` in `app/src/main/res/values/firebase_applet_config.xml` (use `(default)` if using the default database).
6. Deploy security rules:
   ```bash
   firebase deploy --only firestore:rules
   ```
7. Enable **Firebase AI Logic** (Gemini Developer API / Vertex AI in Firebase) and **Firebase App Check** (Play Integrity for Play Store release; Debug provider for local dev).
8. Download the new `google-services.json` and replace `app/google-services.json`.

---

## Public APK release

Use the dedicated release keystore (`upload` alias). Set `KEYSTORE_PATH`, `STORE_PASSWORD` and `KEY_PASSWORD` through your private environment. With the matching Firebase client config and ARM64 offline runtime provisioned, build with JDK 17:

```bash
VERSION_NAME=1.0.78 VERSION_CODE=1085 ./gradlew :app:assembleRelease :app:testDebugUnitTest --no-daemon
```

Use a version code above all prior builds. Register the release certificate SHA-1 and SHA-256 in Firebase; refresh client config when needed. Confirm the old shared App Check debug token is absent or revoked, and verify the release provider, Google sign-in, fictional shop sync and voice confirmation on a clean physical test device. An existing debug-signed install cannot be upgraded in place by an APK signed with a different key. Do not uninstall a user's app to force the upgrade.

Only publish the verified, non-debuggable `app-release.apk` from the tagged source, with its SHA-256 and signing fingerprint. Never publish the keystore, credentials or a debug APK.

## Testing & Verification Commands

### 1. Build Debug APK (CLI)
```bash
./gradlew :app:assembleDebug
# Or if using system Gradle:
gradle :app:assembleDebug
```

### 2. Run Local JVM & Robolectric Unit Tests
```bash
./gradlew :app:testDebugUnitTest
```
*(Note: See `STATUS.md` — `ExampleRobolectricTest.kt` currently checks the old `"My Application"` template string and should be updated to `"VyaparFlow"`.)*

### 3. Test Firestore Security Rules Locally (Firebase Emulator)
Requires Node.js + Firebase CLI (`npm install -g firebase-tools`):
```bash
firebase emulators:exec --only firestore "node --test firestore.test.js"
```

### 4. Simulate an External Payment / Udhaar Clearance Deep-Link via ADB
Trigger live Soundbox + Notification Center pop-ups from your terminal while the app is open:
```bash
adb shell am start -W -a android.intent.action.VIEW \
  -d "vyaparflow://payment?type=udhaar&party=Ramesh%20Traders&amount=2450" \
  com.aistudio.vyaparflow.krmxvp
```
Supported `type` values: `udhaar`, `upi`, `order`.

---

## Project Structure

```text
VyaparFlow/
├── README.md                              # Setup guide & project overview (this file)
├── CONTEXT.md                             # Full architecture, AI/Firebase design & invariants
├── STATUS.md                              # Market readiness scorecard & pending tasks checklist
├── scripts/
│   ├── setup-android-studio.sh            # One-command macOS/Linux Android Studio setup
│   └── setup-android-studio.ps1           # One-command Windows PowerShell Android Studio setup
├── firebase-blueprint.json                # Canonical Firestore schema specification
├── firestore.rules                        # Zero-trust owner-scoped Firestore security rules
├── firestore.test.js                      # Automated Firestore rules test suite
├── firebase.json                          # Firebase emulator & named DB rules config
├── debug.keystore.base64                  # Shared debug keystore (decoded locally via script)
├── gradle/libs.versions.toml              # Centralized Gradle Version Catalog
└── app/
    ├── build.gradle.kts                   # App dependencies, SDK targets & signing configs
    ├── google-services.json               # Firebase Android client configuration
    └── src/main/
        ├── AndroidManifest.xml            # Permissions, FileProvider & vyaparflow:// deep-link
        ├── res/                           # Drawables, adaptive icons, strings, themes & config XML
        └── java/com/example/
            ├── MainActivity.kt            # Entry point, App Check, 120Hz setup & deep-link parser
            ├── auth/                      # Google Sign-In via Credential Manager
            ├── data/                      # Models, Firestore Repo, Demo Repo, Edge AI & Gemini Engine
            ├── firebase/                  # App Check initializer & Firestore error mapping
            ├── ui/                        # VyaparApp, VyaparViewModel, screens, components, theme
            └── util/                      # Speech/TTS, 120Hz/ARR controller, PDF, Audio, Notifications
```

---

## Additional Documentation

- **[`CONTEXT.md`](../CONTEXT.md)** — Deep technical reference for developers and AI assistants working on VyaparFlow.
- **[`STATUS.md`](../STATUS.md)** — Production launch tracker, simulated-vs-real matrix, and pending founder/engineering action items.
