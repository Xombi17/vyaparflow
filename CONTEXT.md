# VyaparFlow — Engineering & Product Context (`CONTEXT.md`)

This document is the single source of truth for understanding **VyaparFlow's** architecture, business domain, AI pipeline, data contracts, security model, performance engineering, and critical invariants. Keep this file updated whenever major architectural decisions change.

---

## 1. Product Vision & Domain

**VyaparFlow** is a voice-first autonomous commerce and GST operating system built for Bharat's MSMEs (handloom artisans, kirana stores, footwear/handicraft makers, electronics retailers, and small distributors).

### Target User Problems Solved
1. **Typing & English Barrier:** Small merchants struggle with dense ERP/catalog forms. VyaparFlow replaces forms with natural conversational voice in **Hindi/Hinglish (`hi-IN`), Marathi (`mr-IN`), Tamil (`ta-IN`), and Indian English (`en-IN`)**.
2. **Slow / Costly Cloud AI & Connectivity Drops:** Tier-2/3 shops face patchy mobile data and need instant counter-speed responses. VyaparFlow runs an **On-Device Edge AI layer (`<20ms`, 100% offline)** ahead of Cloud Gemini, plus an **Offline Action Queue**.
3. **Fragmented Operations:** Cataloging (ONDC/WhatsApp), order dispatch, UPI counter billing, udhaar (credit) recovery, GST invoicing/ITC tracking, and working capital readiness are unified into 4 glassmorphic tabs.

---

## 2. System Architecture

VyaparFlow follows **MVVM + Repository Abstraction** with unidirectional state flow (`StateFlow` + `collectAsStateWithLifecycle`) and zero third-party DI framework overhead (clean constructor injection via `viewModelFactory` in `VyaparApp.kt`).

```text
┌─────────────────────────────────────────────────────────────────────────┐
│                         MainActivity.kt                                 │
│  1. configureAppCheck()  2. DisplayPerformanceController (120Hz/ARR)    │
│  3. VyaparNotificationManager  4. Deep-Link Parser (vyaparflow://)      │
└───────────────────────────────┬─────────────────────────────────────────┘
                                │
                                ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                       VyaparApp.kt (Compose Root)                       │
│  Auth Gate (Google Sign-In / Guest Demo) → Onboarding → 4-Tab Shell     │
│  (Voice OS | Catalog | Orders | Khata & GST) + Modal Sheets & Overlays  │
└───────────────────────────────┬─────────────────────────────────────────┘
                                │ observes StateFlows / dispatches intents
                                ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                        VyaparViewModel.kt                               │
│  • Reactive Metrics & Business CFO Aggregations (combine Flows)         │
│  • Jarvis Multi-Turn State Machine (IDLE → COLLECTING → CONFIRMATION)   │
│  • Offline Sync Queue & Connectivity Replay                             │
│  • Non-Interruptive Alert Router (Banner vs Notification Center)        │
└──────────┬───────────────────────────────────────────┬──────────────────┘
           │                                           │
           ▼                                           ▼
┌──────────────────────────────┐         ┌────────────────────────────────┐
│   VyaparDataSource (iface)   │         │        VyaparAiEngine.kt       │
├──────────────────────────────┤         ├────────────────────────────────┤
│ 1. VyaparRepository          │         │ Layer 1: OnDeviceVyaparAgent   │
│    (Live Firebase Firestore  │         │  • <20ms offline multilingual  │
│     named database)          │         │    intent & slot parser        │
│ 2. GuestDemoRepository       │         │  • HSN/GST slab rules engine   │
│    (In-memory pre-seeded     │         │  • Local store CFO analytics   │
│     store: 10 SKUs, 8 orders,│         ├────────────────────────────────┤
│     14 Khata entries)        │         │ Layer 2: Firebase AI Logic     │
└──────────────────────────────┘         │  • gemini-3.5-flash-lite       │
                                         │    (fast structured JSON)      │
                                         │  • gemini-3.8-flash            │
                                         │    (vision: SKU photo & bills) │
                                         │  • 24-entry LRU Q&A cache      │
                                         └────────────────────────────────┘
```

---

## 3. Hybrid Voice & AI Pipeline

### Speech Input & Hands-Free Wake Word (`VoiceSpeechController.kt`)
- Uses native Android `SpeechRecognizer` (requires `RECORD_AUDIO` runtime permission) and `TextToSpeech` (TTS) configured to the merchant's selected `VoiceDialect` (`hi-IN`, `mr-IN`, `ta-IN`, `en-IN`).
- Supports continuous background wake-word listening for **"Hey Vyapar"** (plus regional phonetic variants such as *Hey VyaparFlow*, *OK Vyapar*, *हे व्यापार*, *Namaste Vyapar*).
- **Audio Focus / Echo Avoidance:** Pauses wake-word listening while Soundbox TTS is speaking and resumes cleanly after utterance completion.
- **Auto-Listen Loop:** When Jarvis asks a follow-up question or confirmation prompt (`SpokenEvent.autoListenAfter = true`), the microphone automatically opens once TTS finishes so the merchant never touches the screen.

### Three Execution Modes (`AiExecutionMode`)
1. **`ON_DEVICE_FIRST` (Default):** Routes every voice command to `OnDeviceVyaparAgent` first (`<20ms`, zero network). Only escalates to Cloud Gemini for open-ended reasoning, unrecognized queries, or multimodal vision tasks (SKU photos, supplier bills).
2. **`OFFLINE_ONLY`:** Strictly keeps all processing inside `OnDeviceVyaparAgent`. Zero bytes leave the phone.
3. **`CLOUD_GEMINI`:** Sends commands directly to Firebase AI Logic (`gemini-3.5-flash-lite` with slimmed JSON `Schema`, falling back cleanly to `OnDeviceVyaparAgent` on timeout or network failure).

### Jarvis Conversational State Machine
Defined in `VyaparModels.kt`, `OnDeviceVyaparAgent.kt`, and `VyaparViewModel.kt`:
- **Phases (`JarvisPhase`):** `IDLE` → `AWAITING_SLOT` (e.g., asks for price or stock quantity when user says *"Add cotton kurta to catalog"*) → `AWAITING_CONFIRMATION` (summarizes draft and asks *"Say Yes / Haan to confirm"*).
- Supports multilingual affirmative (`yes`, `haan`, `hanji`, `theek hai`, `ho`, `aama`, `seri`) and negative (`no`, `nahi`, `cancel`, `nako`, `illa`) responses, plus spoken Hindi/Marathi/Tamil/English number words.

### Supported Voice Actions (`VoiceActionType`)
`ADD_SALE`, `ADD_UDHAAR`, `SETTLE_UDHAAR`, `ADD_EXPENSE`, `CONFIRM_PICKUP`, `ADVANCE_ORDER`, `ADD_PRODUCT`, `UPDATE_STOCK`, `OPEN_UPI_QR`, `BUSINESS_QUERY`, `CATALOG_INTENT`, `ASK_FOLLOWUP`.

---

## 4. Data Layer, Firestore Schema & Security

### Database Configuration
- **Firestore Database ID:** Named database `ai-studio-android-vyaparfl-78216382-6c7a-45c2-aeaa-cec33e548d4e` configured in `app/src/main/res/values/firebase_applet_config.xml` and `firebase.json`.
- **Initialization:** `VyaparRepository` ALWAYS calls `FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))`.
- **Schema Blueprint:** Defined in `/firebase-blueprint.json` and strictly enforced by `/firestore.rules`.

### Collections & Ownership Model (Zero-Trust)
All collections are strictly scoped under `/users/{userId}` with `isOwner(userId)` (`request.auth != null && request.auth.uid == userId`), default-deny catch-all, strict field allow-lists (`hasAll` + `hasOnly`), type/range checks, immutable `userId`/`createdAt` on updates, and valid server timestamps (`ts <= request.time`):

| Path | Model (`VyaparModels.kt`) | Purpose |
|---|---|---|
| `/users/{userId}` | `MerchantProfile` | Shop name, owner, GSTIN, Udyam, city, business category, preferred dialect, UPI VPA, ONDC/WhatsApp flags, onboarding & walkthrough flags. |
| `/users/{userId}/products/{productId}` | `Product` | SKU code, English & regional titles, category, INR price, stock qty, unit, up to 12 variants, HSN code, GST slab (`0/5/12/18/28`), bilingual SEO, publish flags, optional compressed Base64 thumbnail (`<= 120KB`). |
| `/users/{userId}/orders/{orderId}` | `Order` | Order number, buyer info, channel (`ONDC`/`WHATSAPP`/`WALK_IN`), GST breakdown, payment mode (`UPI_PAID`/`COD`/`UDHAAR`), UPI ref, state-machine status (`NEW` → `PICKUP_SCHEDULED` → `DISPATCHED` → `DELIVERED` / `CANCELLED`), courier & tracking ID. |
| `/users/{userId}/ledger/{entryId}` | `LedgerEntry` | Entry type (`SALE`/`PURCHASE`/`UDHAAR_GIVEN`/`UDHAAR_RECEIVED`/`EXPENSE`), party name, amount, GST amount, HSN, payment mode (`UPI`/`CASH`/`UDHAAR`/`BANK`), `settled` flag, invoice number. |

### Authentication & App Check
- **Authentication (`GoogleAuthHelper.kt`):** Uses Jetpack `CredentialManager` with **one credential option per request**:
  - Startup silent sign-in: `GetGoogleIdOption` (`setFilterByAuthorizedAccounts(true)`, `setAutoSelectEnabled(true)`).
  - Interactive sign-in button: `GetSignInWithGoogleOption`.
  - Sign-out: Runs inside `withContext(NonCancellable)` to clear Credential Manager state before `Firebase.auth.signOut()`.
  - Anonymous auth is **never** used.
- **App Check (`AppCheckSetup.kt`):** Runs as **Step 1 of `MainActivity.onCreate()`** before any Firebase or UI initialization:
  - `DEBUG` builds: Installs `DebugAppCheckProviderFactory` and reads optional Intent extra `FIREBASE_APPCHECK_DEBUG_TOKEN`, persisting synchronously via `prefs.edit().commit()` before factory installation.
  - `RELEASE` builds: Installs `RecaptchaAppCheckProviderFactory` using `R.string.recaptcha_site_key` (for Play Store production, consider upgrading/adding Play Integrity API — see `STATUS.md`).

---

## 5. Performance, Adaptive UI & Motion Systems

### 120Hz+ & Adaptive Refresh Rate (`DisplayPerformanceController.kt`)
- Selects the highest-refresh `Display.Mode` matching native resolution on startup, `onResume`, `onWindowFocusChanged`, and display changes.
- Uses Android 15+ / Compose Adaptive Refresh Rate (ARR) frame-rate hints (`HighRefreshFramePacingEffect`, `ArrScrollVelocityEffect`) to boost refresh rate during scrolling/animations and conserve battery at idle.
- Optional **Live 120Hz FPS & Refresh HUD** toggleable in Profile/Demo Lab (`LiveFpsHudOverlay`), driven by `Choreographer.FrameCallback`.
- All Compose data classes carry `@Immutable` / `@Keep` annotations to minimize recompositions; product thumbnails are decoded off-main-thread and cached in `ProductBitmapCache.kt`.

### Design System (`ui/theme/`)
- **"Liquid Bharat Glass" Theme:** Dual palette supporting **Ivory Glass (Light)** and **Obsidian Dark Glass (Dark)** plus `ThemePreference.SYSTEM`.
- Adaptive responsive layout: Bottom floating glass dock (`FloatingGlassBottomDock`) on `Compact` phones; switches to `NavigationRail` and constrained content width (`widthIn`) on `Medium`/`Expanded` tablets and foldables.
- Edge-to-edge enabled via `enableEdgeToEdge()` with proper `WindowInsets` handling.

### Non-Interruptive Notifications & Deep Links
- **Deep Link Scheme:** `vyaparflow://payment?type=udhaar|upi|order&party=...&amount=...` declared in `AndroidManifest.xml` (`launchMode="singleTop"`).
- **Busy-State Awareness:** If the merchant is actively mid-task (e.g., speaking to Voice OS, cataloging a product, scanning a bill, or checking out on UPI POS), incoming payment clearances/orders route silently into the **Notification Center** (`NotificationCenterSheet`) with an unread badge instead of stealing focus; otherwise they trigger an `InAppGlassAlertBanner` + system notification + Soundbox TTS announcement.

### Kinetic Motion Demo Video (`DemoReelScenes.kt`, `KineticDemoReelOverlay.kt`, `KineticAudioEngine.kt`)
- A 6-shot (~26.6s) dark-studio product promo rendered natively in Compose at 120 FPS:
  1. `Shot1TriplePhoneCarousel` (*"Speak Your Store"*)
  2. `Shot2TiltedPhoneAndSideTitle` (*"Command By Voice"*)
  3. `Shot3GetTheAlertDrop` (*"Get The Alert"*)
  4. `Shot4FollowTheMoneyRadar` (*"Follow The Money"*)
  5. `Shot5MakeTheCallFingerTap` (*"Make The Call"*)
  6. `Shot6MinimalistLogoFinale` (*"VyaparFlow"*)
- Backed by `KineticAudioEngine.kt`: real-time procedural 124 BPM PCM audio synthesizer (`AudioTrack`) with kick, clap, bassline, pads, arpeggios, UI SFX (`WHOOSH`, `POP`, `CLICK`, `CHIME`, `RISER`, `IMPACT`), beat-pulse `StateFlow`, and automatic broadcast sidechain ducking during Voiceover narration.
- Includes a **Clean Mode** toggle to hide HUD controls for screen recording.

---

## 6. Complete Codebase Map

| File | Responsibility |
|---|---|
| `app/src/main/java/com/example/MainActivity.kt` | App Check init, 120Hz/ARR setup, notification channels, `vyaparflow://` deep-link handling, Compose root. |
| `auth/GoogleAuthHelper.kt` | Credential Manager Google Sign-In, silent auto sign-in, `authStateFlow()`, clean sign-out. |
| `firebase/AppCheckSetup.kt` | Debug/Release Firebase App Check provider configuration. |
| `firebase/FirestoreErrorHandler.kt` | Structured permission/network error diagnostics for Firestore operations. |
| `data/VyaparModels.kt` | Immutable Firestore models, dialects, categories, AI modes, Jarvis conversation models, notifications, offline queue models. |
| `data/VyaparDataSource.kt` | Interface + `GuestDemoRepository` (10 pre-seeded SKUs, 8 orders, 14 Khata entries). |
| `data/VyaparRepository.kt` | Live Firestore CRUD & reactive snapshot listeners against the named database. |
| `data/OnDeviceVyaparAgent.kt` | Offline `<20ms` multilingual voice NLU, Jarvis slot-filling/confirmation, HSN/GST classifier, local CFO analytics. |
| `data/VyaparAiEngine.kt` | Hybrid coordinator (Edge Agent + Firebase AI Logic Gemini 3.5/3.8 structured JSON + vision + LRU cache). |
| `ui/VyaparApp.kt` | Auth gate, onboarding flow, responsive 4-tab scaffold, modal sheets, walkthrough & demo reel host. |
| `ui/VyaparViewModel.kt` | Central state holder, reactive business metrics, Jarvis turn orchestration, offline sync queue, alert routing. |
| `ui/screens/AuthScreen.kt` | Sign-In hero screen, Google Sign-In CTA, Guest Demo launcher, Motion Demo Video launcher. |
| `ui/screens/OnboardingScreen.kt` | First-time shop setup (shop name, owner, city, category, dialect, GSTIN/UPI). |
| `ui/screens/VoiceHomeScreen.kt` | Voice OS tab: animated Voice Orb, `"Hey Vyapar"` toggle, AI mode pill, Jarvis chat feed, starter checklist, quick actions. |
| `ui/screens/CatalogScreen.kt` | Catalog tab: SKU cards, search/filter, Scan & Speak Catalog Studio modal, Buyer Storefront Preview. |
| `ui/screens/OrdersScreen.kt` | Orders tab: incoming ONDC/WhatsApp/Walk-In orders, courier booking, status progression, GST Invoice PDF share. |
| `ui/screens/KhataGstScreen.kt` | Khata & GST tab: KPI summary, GSTR-1 readiness, udhaar settlement & WhatsApp reminders, analytics launcher. |
| `ui/screens/KhataAnalyticsWidgets.kt` & `ui/components/KhataAnalyticsCharts.kt` | 7-day interactive Cashflow & GST bar/line charts and category breakdowns. |
| `ui/screens/UpiQrPosSheet.kt` | Counter UPI QR generator, instant sale logging & Soundbox confirmation. |
| `ui/screens/SupplierBillScannerSheet.kt` | Camera/Photo Picker wholesaler bill scanner (Gemini Vision) → stock update + GST ITC entry. |
| `ui/screens/GrowthCampaignSheet.kt` | WhatsApp festive & restock promotional poster/message studio. |
| `ui/screens/OcenCreditSimulatorSheet.kt` | Working-capital OCEN 4.0 credit eligibility calculator driven by live Khata/GST turnover. |
| `ui/screens/EodBriefingSheet.kt` | "Dukaan Close" End-of-Day spoken CFO summary & shareable report. |
| `ui/screens/NotificationCenterSheet.kt` | Unread/read payment clearance, udhaar, and order notification inbox with TTS replay. |
| `ui/screens/HackathonAdminSheet.kt` | Demo Lab for simulating live ONDC orders, UPI clearances, Airplane Mode, FPS HUD, voice personas & Demo Reel. |
| `ui/screens/WalkthroughAndVoiceGuide.kt` | Interactive spotlight walkthrough overlay, Help Quick Menu, Language Picker, Merchant Profile editor, Voice Command Guide. |
| `ui/screens/DemoReelScenes.kt` & `KineticDemoReelOverlay.kt` | 6-shot kinetic motion demo video player + Clean Record mode + theme switch. |
| `ui/components/GlassComponents.kt` | Reusable Liquid Glass cards, floating dock, alert banner, speaking pill, haptics helper. |
| `util/DisplayPerformanceController.kt` | 120Hz/144Hz mode selection, ARR scroll pacing, live Choreographer FPS HUD. |
| `util/VoiceSpeechController.kt` | SpeechRecognizer, `"Hey Vyapar"` wake-word loop, regional TTS Soundbox. |
| `util/GstInvoicePdfGenerator.kt` | Native Android `PdfDocument` GST Tax Invoice generator + `FileProvider` sharing. |
| `util/KineticAudioEngine.kt` | Procedural 124 BPM PCM BGM + UI SFX synthesizer with voiceover ducking. |
| `util/NetworkConnectivityMonitor.kt` | Real-time `ConnectivityManager` online/offline `StateFlow`. |
| `util/ProductBitmapCache.kt` | Async Base64 thumbnail decoder & LRU bitmap cache. |
| `util/VyaparNotificationManager.kt` | Android NotificationChannels (`POST_NOTIFICATIONS` aware) for orders, UPI, and low stock. |

---

## 7. Critical Engineering Invariants ("Do Not Break")

1. **`namespace` vs `applicationId`:** `namespace` in `app/build.gradle.kts` is `"com.example"` (matches the Kotlin package tree `com.example.*` and generated `R` class). Only `defaultConfig.applicationId` changes for store publishing.
2. **App Check Must Initialize First:** `configureAppCheck(this, intent)` MUST remain the very first step in `MainActivity.onCreate()` before `Firebase.auth`, `FirebaseFirestore`, or `Firebase.ai` are touched.
3. **Named Firestore Database:** Never replace `FirebaseFirestore.getInstance(databaseId)` with `Firebase.firestore` unless you migrate away from the named database in `firebase_applet_config.xml`.
4. **Firestore Rule Parity:** Every new field added to `MerchantProfile`, `Product`, `Order`, or `LedgerEntry` MUST also be added to `firebase-blueprint.json` AND the `hasOnly([...])` lists in `firestore.rules`, or writes will fail with `PERMISSION_DENIED`.
5. **Credential Manager Single-Option Rule:** Never combine `GetGoogleIdOption` and `GetSignInWithGoogleOption` in the same `GetCredentialRequest`.
6. **Zero Broad Storage Permissions:** Always use Android Photo Picker (`PickVisualMedia`) for selecting product/bill photos to remain compliant with Google Play's Photo and Video Permissions policy.
7. **Secrets & Signing:** Never commit `.env`, `debug.keystore`, `my-upload-key.jks`, or hardcoded API keys into Git. Keep `debug.keystore.base64` untouched if sharing builds across team members/CI.
