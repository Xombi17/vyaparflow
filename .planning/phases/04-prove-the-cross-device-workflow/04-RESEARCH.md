# Phase 04: Prove the Cross-Device Workflow — Research

**Researched:** 2026-11-28
**Phase Goal:** Verify Android-to-web inventory sync and web-to-Android profile sync against the shared Firebase Auth and named Cloud Firestore database (`ai-studio-android-vyaparfl-78216382-6c7a-45c2-aeaa-cec33e548d4e`), including the 5-unit low-stock threshold, multi-account isolation, offline/reconnect & duplicate-save safety, and guest-only simulator gating.
**Requirements:** `VOICE-01`, `AUTH-01`, `API-01`, `PRIV-01`, `SYNC-01`, `INV-01`

---

## 1. Environment & Provisioning Readiness

### Local Tooling Inventory
| Tool | Status | Location / Notes |
|---|---|---|
| `adb` | Present (not in `$PATH`) | `/home/varad/Android/Sdk/platform-tools/adb` |
| `java` / Gradle / Android SDK | Present & verified | OpenJDK 17, Gradle 9.3.1, Android SDK 36.1 (`android/debug.keystore` generated) |
| `python3` / FastAPI venv | Present & verified | `backend/.venv/bin/pytest` (Python 3.14.4, pytest 9.2.0) |
| `node` / Next.js | Present & verified | `frontend/` (Next.js 15.2.4, Firebase JS SDK `^13.4.0`) |
| `gcloud` / `firebase` CLI | Absent from `$PATH` | Use Firebase Console + ADC / service-account JSON for provisioning, or `npx firebase-tools` if needed |

### Provisioning Gaps to Resolve First (D-01, D-02, D-03)
1. **Android `google-services.json` (`D-02`)**:
   - Currently `android/app/google-services.json` is an inert compilation fixture (`project_id: "vyaparflow-dev"`, mock `default_web_client_id`).
   - **Action:** In Firebase Console for the project owning `ai-studio-android-vyaparfl-78216382-6c7a-45c2-aeaa-cec33e548d4e`, register Android package `com.aistudio.vyaparflow.krmxvp` with the local debug keystore fingerprints from `.planning/TEAM-HANDOFF.md`:
     - SHA-1: `84:E0:16:FE:FD:52:57:58:E9:E4:4A:07:14:90:39:66:9C:1A:A0:F7`
     - SHA-256: `9D:19:86:8E:44:2E:AC:B7:C5:93:A8:9E:96:14:81:28:42:F9:63:7C:75:C6:0C:65:C4:82:25:94:F7:9D:C6:74`
   - Enable **Google Sign-In** provider, download real `google-services.json` into `android/app/google-services.json` (gitignored / never committed).
   - `android/app/src/main/res/values/firebase_applet_config.xml` already has `<string name="firestore_database_id">ai-studio-android-vyaparfl-78216382-6c7a-45c2-aeaa-cec33e548d4e</string>`.
2. **Frontend `.env.local` (`D-03`)**:
   - `frontend/.env.local` does not exist yet (only `frontend/.env.example` exists).
   - **Action:** Populate gitignored `frontend/.env.local` with real `NEXT_PUBLIC_FIREBASE_*` keys, `NEXT_PUBLIC_FIREBASE_DATABASE_ID=ai-studio-android-vyaparfl-78216382-6c7a-45c2-aeaa-cec33e548d4e`, and `NEXT_PUBLIC_API_URL=http://localhost:8000` (or LAN IP when testing from another device).
3. **Backend Credentials (`D-03`)**:
   - `backend/.env` does not exist yet. Needs `GOOGLE_APPLICATION_CREDENTIALS` pointing to a local service-account JSON outside the repo (since `gcloud` is not installed for `gcloud auth application-default login`), plus `FIRESTORE_DATABASE_ID=ai-studio-android-vyaparfl-78216382-6c7a-45c2-aeaa-cec33e548d4e`.
4. **Firestore Security Rules (`AUTH-01`, `API-01`)**:
   - `firestore.rules` and `firebase.json` are absent from the repo root.
   - **Action:** Create owner-scoped `firestore.rules` for `/users/{uid}` and `/users/{uid}/products/{productId}` (`allow read, write: if request.auth != null && request.auth.uid == uid;`) and verify/deploy them on the named database `ai-studio-android-vyaparfl-78216382-6c7a-45c2-aeaa-cec33e548d4e`.

---

## 2. Codebase Audit & Implementation Gaps

### A. Backend (`backend/`)
- **`backend/app/firestore.py` (CRITICAL GAP):** Currently only implements `InMemoryFirestoreAdapter` (`_store = InMemoryFirestoreAdapter()`). It does **not** connect to live Cloud Firestore yet, and `backend/requirements.txt` does not list `firebase-admin` or `google-cloud-firestore`.
  - **Required for Phase 4:** Add `firebase-admin>=6.5.0` (which includes `google-cloud-firestore`) to `backend/requirements.txt`. Implement a `LiveFirestoreAdapter` using `firebase_admin.firestore.client(database_id=FIRESTORE_DATABASE_ID)` (or `google.cloud.firestore.Client(database=FIRESTORE_DATABASE_ID)`) with the exact same `get_profile`, `upsert_profile`, and `get_catalog` contract, selected automatically when `GOOGLE_APPLICATION_CREDENTIALS` or ADC is configured (falling back to `InMemoryFirestoreAdapter` in unit tests).
  - Note on `upsert_profile`: Must preserve `createdAt` (`FieldValue.serverTimestamp()` on create only), set `updatedAt = SERVER_TIMESTAMP`, and return ISO strings in `MerchantProfile` response.
- **`backend/app/auth.py`:** Already implements `firebase_admin.auth.verify_id_token(token)`! However, lines 40-48 accept `mock-token-*` and `test-token-*` even when `FIREBASE_AUTH_MOCK` is `false`. For Phase 4 live verification, gate mock tokens strictly behind `FIREBASE_AUTH_MOCK=true` (set in `tests/conftest.py`) so live mode rejects fake tokens with `401`.
- **`backend/app/main.py` CORS (`D-01`):** `allow_origin_regex` currently matches `localhost`, `127.0.0.1`, and `*.vercel.app`. Add support for local LAN origins (e.g. `192.168.*` / `10.*` or a `CORS_ALLOW_ORIGINS` env var) if Next.js is accessed over LAN.

### B. Frontend (`frontend/`)
- **`frontend/src/lib/firebase.ts`:** Correctly initializes `FirebaseApp`, `Auth`, and `Firestore` targeting `FIRESTORE_DATABASE_ID` (`ai-studio-android-vyaparfl-78216382-6c7a-45c2-aeaa-cec33e548d4e`).
- **Real Google Sign-In & ID Token Wiring (`AUTH-01`, `D-05` — CRITICAL GAP):**
  - `frontend/src/components/Modals.tsx` (`AuthAndShopModal`) and `frontend/src/components/VyaparShell.tsx` currently only switch between fixture `DEMO_ACCOUNTS` or generate synthetic `uid_${Date.now().toString(36)}` with `Authorization: Bearer mock-token-${activeUid}`.
  - **Required for Phase 4:** Wire real Firebase Google Sign-In (`GoogleAuthProvider`, `signInWithPopup(auth, provider)`, `onAuthStateChanged(auth, ...)`, `signOut(auth)`) when `isFirebaseConfigured` is true, and fetch real ID tokens via `await auth.currentUser.getIdToken()` for `PUT /v1/profile` and `GET /v1/overview`. Also add `frontend/src/app/login/page.tsx` if `/login` is part of the minimum implementation contract (`ROADMAP.md` line 155).
  - On sign-out or account switch (`D-05`, `SYNC-01`), clear active merchant state and `localStorage` cache so Account B never sees Account A's data.
- **Empty Catalog Fallback Bug (`VyaparShell.tsx` lines 109–112):**
  - Currently: `products: liveStore.isLive && liveStore.products.length > 0 ? liveStore.products : baseStore.products`.
  - When a real signed-in merchant has 0 products (`liveStore.products.length === 0`), this falls back to `baseStore.products` (fictional sample SKUs) instead of showing the empty catalog state (`Your shop catalog is empty`).
  - **Fix:** When `liveStore.isLive` and a real Firebase user is signed in, use `liveStore.products` unconditionally (even when empty).
- **`SnapshotMetadata.fromCache` Stale / Reconnecting Indicator (`D-08` — GAP):**
  - `frontend/src/lib/useVyaparLiveStore.ts` currently uses `onSnapshot(query, callback)` without `{ includeMetadataChanges: true }` and does not read `snapshot.metadata.fromCache`.
  - **Fix:** Pass `{ includeMetadataChanges: true }` to `onSnapshot` and track `isFromCache = profileSnap.metadata.fromCache || productsSnap.metadata.fromCache` (plus `window` `online`/`offline` listeners). Set `connectionStatus = 'reconnecting'` when `fromCache` is true or offline, and auto-clear back to `'live'` once a server snapshot (`!snapshot.metadata.fromCache`) arrives. `WorkspaceView.tsx` already renders the `Reconnecting to shared shop stream...` banner when `connectionStatus === 'reconnecting'`; align its badge copy with `04-UI-SPEC.md` (`Reconnecting / Cached (stale)`).
- **Low-Stock Threshold (`INV-01`, `D-06`):**
  - `frontend/src/lib/vyaparLogic.ts` already implements `stockQty <= 5` flagged and `>= 6` cleared, verified by `vyaparLogic.test.ts`. No logic change needed.

### C. Android (`android/`)
> Note: Per `AGENTS.md` and `PROJECT.md`, Android feature changes are authored in Google AI Studio and imported into `android/`, or tracked carefully if patched locally during integration.
- **Profile Bootstrap & Live Sync (`SYNC-01`):**
  - `VyaparRepository.kt` (`ensureMerchantProfile`, lines 150–185) already checks `if (!existing.exists())` before creating — so it **creates only if absent** and preserves web-created profiles!
  - `observeProfile` (lines 44–70) listens via `.snapshots()` on `users/{uid}`, so a web `PUT /v1/profile` `shopName` edit will automatically update Android.
- **Confirm In-Flight Guard & Deterministic IDs (`VOICE-01`, `D-07`, `D-09`):**
  - `VyaparRepository.addProduct` (lines 314–392) already accepts `documentId: String?` and performs an idempotency check (`existingSnap.exists()` → `update` instead of creating a duplicate).
  - `VoiceDraftComponents.kt` (lines 1088–1113) already disables Confirm/Edit buttons with `enabled = !processingVoice`.
  - **Minor hardening:** Add `if (_processingVoice.value) return` at the top of `VyaparViewModel.confirmJarvisPendingAction()` (line 1109) to guarantee rapid double-taps cannot launch two concurrent coroutines.
- **"Pending Sync" Badge via `hasPendingWrites` (`D-07` — GAP):**
  - Currently `hasPendingWrites` is **not** observed in `VyaparRepository.kt` or `Product` model.
  - **Fix:** In `VyaparRepository.observeProducts`, use `.snapshots(MetadataChanges.INCLUDE)` and map `docSnap.metadata.hasPendingWrites` onto `Product` (e.g. `val hasPendingWrites: Boolean = false`). Surface a `Pending Sync` badge on any catalog row where `product.hasPendingWrites == true`, auto-clearing when Firestore server acknowledgment arrives (`!hasPendingWrites`).
- **Guest-Only Simulator & Demo Lab Gating (`PRIV-01`, `D-10`, `D-11`, `D-12` — CRITICAL GAP):**
  - Currently `VyaparApp.kt` allows opening `HackathonAdminSheet` (Demo Lab) even when `isGuestDemo == false` (lines 891, 1145, 1151) and dispatches `viewModel.handleExternalDeepLinkPayment(...)` unconditionally (line 522).
  - `VyaparViewModel.kt` has no `isGuestDemo` flag and executes `simulateStageOrder`, `simulateStageUpiUdhaarReceived`, `handleExternalDeepLinkPayment`, and voice-triggered simulated order/payment commands in signed-in mode.
  - **Fix:**
    1. Pass `isGuestDemo: Boolean` into `VyaparViewModel` (or derive from `repository is GuestDemoRepository`).
    2. In `VyaparApp.kt`, hide/disable Demo Lab triggers (`onOpenAdminLab`, long-press shop name) when `!isGuestDemo`.
    3. In `VyaparViewModel.kt`, guard `simulateStageOrder`, `simulateStageUpiUdhaarReceived`, `handleExternalDeepLinkPayment`, and any simulated order/payment branch in `performResolvedVoiceAction` when `!isGuestDemo`: abort mutation and emit the guest-only notice from `04-UI-SPEC.md` (`"Demo Lab and simulated order/payment actions are disabled in signed-in merchant mode. Switch to Guest mode to run stage simulations."`).
    4. Keep Guest mode (`GuestDemoRepository`) 100% functional with its in-memory fixtures.

---

## 3. Validation Architecture (Nyquist)

All Phase 4 changes must be verified across automated unit/integration suites and the physical-device E2E acceptance run:

### 1. Backend Verification (FastAPI + Tenant Isolation)
- **Unit & API tests (mocked auth/store):**
  ```bash
  backend/.venv/bin/pytest backend/tests/
  ```
  *Current baseline:* 11/11 passing (`test_auth.py`, `test_health.py`, `test_profile.py`, `test_tenant_isolation.py`).
- **Live Firestore & Token Verification:**
  Start local server with ADC/service account and `FIRESTORE_DATABASE_ID=ai-studio-android-vyaparfl-78216382-6c7a-45c2-aeaa-cec33e548d4e`:
  ```bash
  backend/.venv/bin/uvicorn app.main:app --host 0.0.0.0 --port 8000
  ```
  Verify `GET /healthz` returns `200`, `GET /v1/overview` without token returns `401`, and `PUT /v1/profile` with Account A's real Firebase ID token writes to `/users/{uidA}` in the named Firestore database while Account B's token cannot read Account A's data.

### 2. Frontend Verification (Next.js 15 + Live Firestore)
- **Unit tests & production build:**
  ```bash
  cd frontend && npx tsx --test src/lib/vyaparLogic.test.ts && npm run build
  ```
  *Current baseline:* 6/6 unit tests passing; `npm run build` succeeds.
- **Local dev server for cross-device LAN/localhost testing:**
  ```bash
  cd frontend && npm run dev -- -H 0.0.0.0 -p 3000
  ```
  Verify with Obscura (`obscura` MCP / CLI) or browser: Google Sign-In for Account A and Account B, empty catalog state (`Your shop catalog is empty`), `Reconnecting / Cached (stale)` indicator on offline/cache transition, and `PUT /v1/profile` shop-name edit.

### 3. Android Build & Unit Tests
- **Toolchain build & Robolectric/unit tests:**
  ```bash
  cd android && JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :app:assembleDebug :app:testDebugUnitTest
  ```
  Add unit tests in `android/app/src/test/` verifying:
  - Signed-in `VyaparViewModel` blocks `simulateStageOrder`, `simulateStageUpiUdhaarReceived`, `handleExternalDeepLinkPayment`, and simulated voice intents while leaving orders, ledger, and stock untouched.
  - Guest `VyaparViewModel` allows Demo Lab / deep-link simulations.
  - Double-tap `confirmJarvisPendingAction()` while in-flight is ignored.

### 4. Physical Device E2E Acceptance (`D-04`, `D-06`, `VOICE-01`, `SYNC-01`, `INV-01`, `PRIV-01`)
- **Install & monitor via ADB:**
  ```bash
  /home/varad/Android/Sdk/platform-tools/adb devices -l
  /home/varad/Android/Sdk/platform-tools/adb install -r android/app/build/outputs/apk/debug/app-debug.apk
  /home/varad/Android/Sdk/platform-tools/adb logcat -s VyaparViewModel:D VyaparRepository:D FirebaseAuth:D
  ```
- **Deep-link signed-in isolation check (`PRIV-01`):**
  ```bash
  /home/varad/Android/Sdk/platform-tools/adb shell am start -a android.intent.action.VIEW -d "vyaparflow://payment?type=udhaar&party=Test&amount=500"
  ```
  Verify guest-only notice appears and orders/ledger/stock are untouched when signed in.
- **Locked Demo SKU Walkthrough (`D-06`):**
  1. Sign in as Account A on laptop (`http://localhost:3000`) and on physical Android phone.
  2. Speak Hinglish cotton kurta at ₹850 with 20 pieces → correct price to ₹800 → confirm.
  3. Verify single row appears automatically on open laptop dashboard (₹800, 20 pcs).
  4. Update stock to 4 on Android → verify `Low stock` badge appears on same row on laptop.
  5. Update stock to 6 on Android → verify `Low stock` badge clears on same row on laptop.
  6. Edit shop name on web → verify `shopName` updates live on Android.
  7. Toggle airplane mode on phone, confirm an item → verify `Pending Sync` badge appears, reconnect → verify single item syncs with no duplicate.
  8. Sign in as Account B on web → verify Account A's data is never visible.
