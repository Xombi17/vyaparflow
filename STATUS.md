# VyaparFlow — Project Status & Market Launch Roadmap (`STATUS.md`)

**Last Updated:** 2026-11-27
**Current Version:** `1.0` (`versionCode = 1`)
**Current Package ID:** `com.aistudio.vyaparflow.krmxvp` *(pre-launch prototype ID — replace before Play Store release)*

---

## 1. Readiness Scorecard

| Stage | Status | Summary |
|---|---|---|
| **Hackathon / Investor Demo** | 🟢 **100% Ready** | End-to-end voice OS, hybrid AI, Firestore sync, Demo Store, Demo Lab simulator, and built-in 6-shot Motion Demo Video all compile and work seamlessly. |
| **Closed Beta / Merchant Pilot (10–50 Shops)** | 🟡 **~75% Ready** | Core Khata, GST invoicing, Voice OS, Catalog, and Firestore persistence are live. Needs unit test fixes, R8 release verification, Crashlytics, Play Integrity App Check, and gating/hiding the Hackathon Demo Lab. |
| **Commercial Public Market / Google Play Launch** | 🔴 **~45% Ready** | Requires replacing simulated DPI/fintech rails (ONDC Beckn, real UPI PSP webhooks, real Courier APIs, WABA, OCEN) OR scoping v1.0 honestly as a **Voice Khata, GST & Catalog OS** first, plus Play Console legal/KYC/signing items listed below. |

> **Strategic Launch Recommendation:** Do **not** wait for every DPI integration (ONDC Seller NP + OCEN + GSTN GSP) before launching v1.0. Ship **v1.0** to Google Play as a real **Voice-First Digital Khata, GST Invoicing, UPI QR POS & WhatsApp Catalog OS** (where 100% of features work genuinely today), and roll out live **ONDC**, **Courier APIs**, and **OCEN Credit** in v1.1–v1.3 once partner onboarding clears.

---

## 2. What Is Complete & Working Today

### Authentication, Cloud & Security
- [x] Google Sign-In via Jetpack `CredentialManager` (silent auto sign-in + interactive sign-in + clean `NonCancellable` sign-out).
- [x] Zero-trust owner-scoped Firestore Security Rules (`firestore.rules`) with schema validation, field allow-lists, and order state-machine guards.
- [x] Named Firestore database integration (`VyaparRepository.kt`) with real-time reactive `snapshots()` Flows.
- [x] Firebase App Check initialization (`AppCheckSetup.kt`) before Firebase/UI boot.
- [x] Pre-seeded `GuestDemoRepository` (10 SKUs, 8 Orders, 14 Khata/GST entries) for zero-friction evaluation.

### Voice OS & Hybrid AI
- [x] On-Device Edge AI Engine (`OnDeviceVyaparAgent.kt`): `<20ms`, 100% offline multilingual NLU (Hindi/Hinglish, Marathi, Tamil, English), Jarvis multi-turn slot-filling & voice confirmation, HSN/GST slab classification, and instant local store CFO analytics.
- [x] Cloud Multimodal AI (`VyaparAiEngine.kt`) via Firebase AI Logic (`gemini-3.5-flash-lite` + `gemini-3.8-flash`) with slimmed JSON schema and 24-entry LRU Q&A cache.
- [x] Switchable 3-mode AI execution (`Edge AI First`, `100% Offline`, `Gemini 3 Cloud`).
- [x] Hands-free **"Hey Vyapar"** wake-word listener (`VoiceSpeechController.kt`) + regional Soundbox TTS with auto-listen loop.

### Commerce, GST, Analytics & Utilities
- [x] First-time shop onboarding (`OnboardingScreen.kt`) + interactive spotlight walkthrough & Voice Command Guide.
- [x] Multimodal Catalog Studio (Photo + Voice → HSN/GST + Bilingual SEO) + Catalog search/filter + Buyer Storefront Preview.
- [x] Orders management (New → Pickup Scheduled → Dispatched → Delivered / Cancelled) + native GST Tax Invoice PDF generation & sharing (`GstInvoicePdfGenerator.kt` + `FileProvider`).
- [x] Wholesaler Paper Bill Scanner (`SupplierBillScannerSheet.kt`) extracting line items, stock increments, and GST Input Tax Credit (ITC).
- [x] Khata & GST Ledger with 7-day interactive Cashflow/GST charts, GSTR-1 filing readiness summary, and 1-tap WhatsApp Udhaar reminders.
- [x] Counter UPI QR POS (`UpiQrPosSheet.kt`) generating valid `upi://pay` QR codes with instant GST sale logging.
- [x] WhatsApp Growth & Festive Campaign Studio (`GrowthCampaignSheet.kt`) + Dukaan Close End-of-Day Voice Briefing (`EodBriefingSheet.kt`).
- [x] OCEN 4.0 Working Capital Credit Eligibility Simulator (`OcenCreditSimulatorSheet.kt`).
- [x] Non-interruptive **Notification Center** + `vyaparflow://payment` external deep-link receiver.
- [x] Offline connectivity monitor + queued offline actions with Airplane Mode testing.
- [x] 120Hz/144Hz adaptive refresh rate + ARR scroll pacing + live Choreographer FPS HUD + Bitmap LRU cache.
- [x] Built-in 6-shot dark-studio Kinetic Motion Demo Video with 124 BPM procedural BGM, SFX, Voiceover ducking, and Clean Record mode.

---

## 3. What Is Currently Simulated (Demo / Prototype Rails)

Before promising these as live integrations in marketing or Google Play descriptions, know their exact current state:

| Feature | Current Implementation | Required for Live Market Production |
|---|---|---|
| **ONDC Storefront Publishing** | Saves `ondcPublished = true` in Firestore and previews in an in-app Buyer Storefront modal. | Register as an ONDC Seller Network Participant (NP) or integrate a licensed ONDC Seller App aggregator (e.g., Mystore, SellerApp, uEngage) implementing Beckn protocol APIs (`/search`, `/select`, `/init`, `/confirm`, `/status`). |
| **Live UPI Payment Verification** | Generates a real scannable `upi://pay` QR URI for the merchant's UPI ID, but payment clearance is manually confirmed or triggered via Demo Lab / `vyaparflow://payment` deep-link. | Integrate a PSP / Payment Aggregator (Razorpay, Cashfree, PhonePe PG, or NPCI UPI Merchant Webhook) + backend Cloud Function that verifies signed webhooks and writes verified payment status to Firestore / pushes FCM. |
| **Courier Pickup Booking** | Stores selected courier partner/slot and generates a local tracking ID in Firestore. | Integrate Shiprocket, Delhivery, or ONDC Logistics Buyer API for live rate quotes, AWB generation, manifest PDFs, and real-time webhook tracking updates. |
| **WhatsApp Catalog & Campaigns** | Launches native Android Share / WhatsApp Intent with pre-formatted copy & posters (real, works today without fees!). | Optional upgrade: Integrate Meta WhatsApp Business Cloud API (WABA) for automated catalog sync and scheduled broadcast templates. |
| **OCEN 4.0 Credit Offers** | Calculates estimated credit score & limit locally from Firestore turnover/GST metrics. | Partner with an RBI-licensed Account Aggregator (Sahamati) + Loan Service Provider (LSP) / NBFC lending partner. |
| **GST / GSTR-1 Filing** | Generates accurate GST Tax Invoice PDFs and GSTR-1 text summaries locally. | Optional upgrade: Partner with a GST Suvidha Provider (GSP — e.g., ClearTax, Masters India, Cygnet) for direct API-based GSTR-1 upload and e-Invoice IRN generation. |
| **Offline Sync Queue** | Queues actions in ViewModel memory (plus Firestore SDK's built-in local disk cache). | Persist explicit offline command queue in **Room + WorkManager** so queued AI/voice mutations survive full app kill/reboot during multi-hour rural outages. |

---

## 4. Pending Tasks — Engineering & QA (Before Release)

### P0 — Must Complete Before Any Public Beta / Play Store Build
- [ ] **Finalize Production `applicationId`:** Replace `com.aistudio.vyaparflow.krmxvp` in `app/build.gradle.kts` with your permanent brand package ID (e.g., `in.vyaparflow.app` or `com.vyaparflow.android`). *Warning: Google Play locks `applicationId` forever after first upload. Updating it requires registering the new package in Firebase Console and replacing `app/google-services.json`.*
- [ ] **Create Production Upload Keystore:** Generate a secure release keystore (`my-upload-key.jks`), back it up offline in a password manager/vault, and configure `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` in your CI/build environment.
- [ ] **Enable R8 Code Shrinking & Obfuscation:** In `app/build.gradle.kts`, set `isMinifyEnabled = true` and `isShrinkResources = true` for the `release` buildType, add keep rules in `app/proguard-rules.pro` (Firestore `@Keep` models, Firebase AI, Credential Manager), and smoke-test a signed release APK on a real phone.
- [ ] **Upgrade Release App Check to Play Integrity:** `AppCheckSetup.kt` currently uses `RecaptchaAppCheckProviderFactory` in release builds. Add `com.google.firebase:firebase-appcheck-playintegrity` and switch release builds to `PlayIntegrityAppCheckProviderFactory` (standard for Google Play apps) + link your Google Cloud project in Play Console.
- [ ] **Gate or Remove Demo/Hackathon UI for Production:** Hide `HackathonAdminSheet` ("Hackathon Demo Lab") behind `BuildConfig.DEBUG` (or convert to a clearly labeled "Sandbox Training Mode" in Settings) so live merchants don't accidentally inject fake orders into their real GST Khata.
- [ ] **Fix Failing Template Unit Test:** Update `app/src/test/java/com/example/ExampleRobolectricTest.kt` line 19 from `assertEquals("My Application", appName)` to `assertEquals("VyaparFlow", appName)`.
- [ ] **Add Core Automated Test Suite:** Add JUnit/Robolectric tests covering:
  - `OnDeviceVyaparAgent` (Hindi/Marathi/Tamil/English voice commands, multi-turn slot-filling, confirmation & cancellation).
  - `GstCalculator` & `GstInvoicePdfGenerator` (CGST/SGST splits across 0/5/12/18/28% slabs).
  - `VyaparViewModel` offline queue & busy-state notification routing.
  - Run `firebase emulators:exec --only firestore "node --test firestore.test.js"` in CI on every PR.
- [ ] **Add Production Observability:** Integrate **Firebase Crashlytics** and **Firebase Performance Monitoring** so crashes on budget Indian Android devices (2GB–4GB RAM, Android 7–15) are surfaced immediately.
- [ ] **Implement In-App Account & Data Deletion:** Google Play **strictly requires** an in-app option + web URL to delete user accounts and associated Firestore data (`/users/{uid}` and all subcollections: `products`, `orders`, `ledger`) for any app with account creation. Add a Cloud Function or batch delete flow for cascading subcollection deletion.

### P1 — High-Value Hardening Before Scale
- [ ] **Migrate Offline Queue to Room + WorkManager** for guaranteed durability across app restarts.
- [ ] **Add Firebase Cloud Messaging (FCM)** so real server-side order/payment events wake the merchant's phone even when the app is closed.
- [ ] **Verify Real-Device Speech & TTS Matrix:** Test `SpeechRecognizer` and `"Hey Vyapar"` wake-word battery impact across Xiaomi (MIUI/HyperOS), Samsung (One UI), Vivo/Oppo, and Realme devices running Android 10–15, including Hindi/Marathi/Tamil offline voice packs.
- [ ] **Store Photo Optimization:** Move product thumbnails and scanned supplier bills from Firestore Base64 strings (`<= 120KB`) to **Firebase Cloud Storage** with signed/owner-scoped rules once SKU counts grow beyond ~100 per merchant.
- [ ] **Add Firestore Composite Indexes & Pagination:** Paginate `products`, `orders`, and `ledger` queries (`limit(50)` + cursor pagination) for high-volume merchants with >1,000 monthly transactions.
- [ ] **Set Firebase Budget Alerts & AI Quotas:** Configure Google Cloud Billing alerts and Firebase AI Logic per-user rate limits / App Check enforcement so viral growth or abuse cannot cause runaway Gemini API bills.

---

## 5. Pending Tasks — Your Side (Founder, Play Console & Legal)

### Google Play Console & Store Submission
- [ ] **Register Google Play Developer Account** ($25 one-time fee; complete D-U-N-S verification if registering as an Organization/Company — recommended over Personal to avoid the 14-day/12-tester closed testing mandate).
- [ ] **Create Public Legal Pages (Required by Play Store):**
  - Privacy Policy URL (must explicitly disclose Microphone/Audio, Camera/Photos, Google Account info, Firebase Firestore storage, and Gemini AI processing; align with India's **DPDP Act 2023**).
  - Terms of Service URL (include GST/tax calculation disclaimer stating merchant is responsible for final GST filing verification).
  - Web Account Deletion Request URL (for users who uninstalled the app).
- [ ] **Complete Play Console Declarations:**
  - **Data Safety Form** (declare Google Sign-In identity, business financial records, audio/photo processing, encryption in transit via HTTPS/TLS, and data deletion support).
  - **App Content / Financial Features Declaration** (if keeping OCEN Credit Simulator, clearly label it as an educational eligibility estimator — NOT a direct lending app — otherwise Play Store enforces strict RBI Personal Loan app documentation!).
  - **Target Audience & Content Rating** (IARC questionnaire; target 18+ business users).
  - **App Access Instructions** (provide Google Play reviewers instructions to use Demo Mode or a test Google account).
- [ ] **Prepare Store Listing Assets:**
  - High-res 512×512 PNG app icon.
  - 1024×500 Feature Graphic.
  - 4–8 Phone screenshots + 7-inch & 10-inch Tablet screenshots (Hindi + English localized listings recommended).
  - Promo Video: Screen-record the built-in **Motion Demo Video** in **Clean Mode**, upload to YouTube, and link in Play Console!
- [ ] **Enroll in Play App Signing & Upload Signed `.aab`:**
  - Build release Android App Bundle (`./gradlew :app:bundleRelease`).
  - Copy the **Play App Signing SHA-1 & SHA-256** from Play Console → Setup → App Signing into **Firebase Console → Project Settings** (critical, otherwise Google Sign-In breaks for Play Store installs!).
- [ ] **Run Closed Testing Track:** Onboard 15–20 real local shopkeepers for 14 days to gather crash telemetry, dialect accuracy feedback, and Play Console production approval.

### Business, Compliance & Partnerships (Post-v1.0)
- [ ] **Company / Entity Registration & Current Account** (Sole Proprietorship / LLP / Pvt Ltd) + Trademark check for **"VyaparFlow"**.
- [ ] **Payment Gateway Merchant Onboarding** (Razorpay / Cashfree / PhonePe) for real UPI Soundbox webhook settlement and optional SaaS subscriptions (Google Play Billing required if selling digital in-app subscriptions inside the Play Store app).
- [ ] **ONDC Seller Aggregator / NP Onboarding** (only when launching live ONDC sync).
- [ ] **Merchant Support Channel** (dedicated WhatsApp Business support number + in-app feedback link).

---

## 6. Suggested Launch Milestones

| Phase | Target Scope | Exit Criteria |
|---|---|---|
| **Phase 1: Release Hardening** | Fix `ExampleRobolectricTest`, add unit tests, set final `applicationId`, enable R8, add Crashlytics + Play Integrity App Check, gate Demo Lab, add account deletion. | Clean signed `.aab` passes QA on 3+ real Android phones (Android 10–15) with zero crashes and verified Google Sign-In. |
| **Phase 2: Closed Pilot (Play Internal/Closed Track)** | 15–30 friendly shopkeepers across Kirana, Apparel & Handicrafts using Voice Khata, GST Invoices, UPI QR POS & WhatsApp Catalog. | 14 days live, <0.5% crash rate, voice command accuracy verified in Hindi/Marathi/Tamil, Play Console production access unlocked. |
| **Phase 3: Public Play Store Launch (v1.0)** | Launch nationwide on Google Play with Hindi & English store listings + Clean Mode promo video. | Public Play Store listing live, billing alerts & App Check enforcement active, support channel operational. |
| **Phase 4: Live DPI & Fintech Rails (v1.1–v1.3)** | Live UPI PSP webhooks + FCM Soundbox, Shiprocket/Delhivery courier APIs, ONDC Seller NP integration, Room+WorkManager offline queue, Cloud Storage media. | Real end-to-end ONDC orders & automated UPI settlements running in production. |
