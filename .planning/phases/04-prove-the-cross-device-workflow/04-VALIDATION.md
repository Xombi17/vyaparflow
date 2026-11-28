---
phase: "04"
slug: "prove-the-cross-device-workflow"
status: draft
nyquist_compliant: false
wave_0_complete: false
created: "2026-11-28"
---

# Phase 04 — Validation Strategy

> Per-phase validation contract for feedback sampling during execution.

---

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | pytest 9.2 (Backend) · `tsx --test` + `next build` (Frontend) · Gradle + Robolectric / JUnit4 (Android) |
| **Config file** | `backend/pytest.ini` (or `pyproject.toml`) · `frontend/package.json` · `android/app/build.gradle.kts` |
| **Quick run command** | `backend/.venv/bin/pytest backend/tests/ && cd frontend && npx tsx --test src/lib/vyaparLogic.test.ts` |
| **Full suite command** | `backend/.venv/bin/pytest backend/tests/ && (cd frontend && npx tsx --test src/lib/vyaparLogic.test.ts && npm run build) && (cd android && JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :app:assembleDebug :app:testDebugUnitTest)` |
| **Estimated runtime** | ~45 seconds |

---

## Sampling Rate

- **After every task commit:** Run the affected surface's quick command (`pytest`, `tsx --test` + `npm run build`, or `./gradlew :app:testDebugUnitTest`)
- **After every plan wave:** Run full suite command across Backend, Frontend, and Android
- **Before `/gsd-verify-work`:** Full suite must be green + physical device E2E walkthrough logged
- **Max feedback latency:** 45 seconds

---

## Per-Task Verification Map

| Task ID | Plan | Wave | Requirement | Threat Ref | Secure Behavior | Test Type | Automated Command | File Exists | Status |
|---------|------|------|-------------|------------|-----------------|-----------|-------------------|-------------|--------|
| 04-01-01 | 01 | 1 | AUTH-01, API-01 | T-04-01 | Live Firestore adapter & strict Firebase ID token verification (mock tokens gated) | unit/integration | `backend/.venv/bin/pytest backend/tests/` | ✅ | ⬜ pending |
| 04-02-01 | 02 | 1 | AUTH-01, SYNC-01, INV-01 | T-04-02 | Real Google Sign-In, `/login` route, empty catalog state, `fromCache` stale indicator | unit/build | `cd frontend && npx tsx --test src/lib/vyaparLogic.test.ts && npm run build` | ✅ | ⬜ pending |
| 04-03-01 | 03 | 1 | VOICE-01, PRIV-01, SYNC-01 | T-04-03 | `Pending Sync` (`hasPendingWrites`), double-tap guard, signed-in Demo Lab/deep-link/voice gating | unit/apk | `cd android && JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :app:assembleDebug :app:testDebugUnitTest` | ✅ | ⬜ pending |
| 04-04-01 | 04 | 2 | VOICE-01, SYNC-01, INV-01, PRIV-01 | T-04-04 | End-to-end physical phone + laptop + two-account isolation + offline/reconnect check | manual E2E | `/home/varad/Android/Sdk/platform-tools/adb devices -l` | ✅ | ⬜ pending |

*Status: ⬜ pending · ✅ green · ❌ red · ⚠️ flaky*

---

## Wave 0 Requirements

- Existing test infrastructure covers Backend (`backend/tests/`), Frontend (`frontend/src/lib/vyaparLogic.test.ts`), and Android (`android/app/src/test/`).
- Phase 4 plans will add targeted unit tests for:
  - `backend/tests/test_auth.py`: mock token rejected when `FIREBASE_AUTH_MOCK=false`.
  - `android/app/src/test/`: signed-in `VyaparViewModel` blocks simulated order/payment/deep-link/voice actions while guest mode allows them, and double-tap `confirmJarvisPendingAction()` while in-flight is ignored.

---

## Manual-Only Verifications

| Behavior | Requirement | Why Manual | Test Instructions |
|----------|-------------|------------|-------------------|
| Physical phone voice capture → open laptop dashboard sync (₹850 → ₹800, 20 pcs → 4 pcs low-stock → 6 pcs clear) | VOICE-01, SYNC-01, INV-01 | Requires physical microphone, Android SpeechRecognizer/TTS, and live Firestore across two devices | Install `app-debug.apk` via ADB, sign in as Account A on phone and `http://localhost:3000`, run locked demo SKU walkthrough (`D-06`). |
| Web shop-name edit reflected live on Android | SYNC-01 | Requires live two-device observation | Edit shop name in web dashboard (`PUT /v1/profile`), observe Android shop header update without app restart. |
| Airplane mode offline save (`Pending Sync`) → reconnect without duplicate | SYNC-01, VOICE-01 | Requires physical radio toggle and server ack observation | Enable airplane mode on phone, confirm catalog item, verify `Pending Sync` badge, disable airplane mode, verify single row on web. |
| Two-account isolation & signed-in deep-link block | AUTH-01, PRIV-01 | Requires real Google Sign-In Account A & Account B and ADB intent injection | Sign in as Account B on web (confirm Account A data invisible); run `adb shell am start -a android.intent.action.VIEW -d "vyaparflow://payment?type=udhaar&party=Test&amount=500"` while signed in. |

---

## Validation Sign-Off

- [x] All tasks have `<automated>` verify or Wave 0 dependencies
- [x] Sampling continuity: no 3 consecutive tasks without automated verify
- [x] Wave 0 covers all MISSING references
- [x] No watch-mode flags
- [x] Feedback latency < 45s
- [ ] `nyquist_compliant: true` set in frontmatter

**Approval:** pending
