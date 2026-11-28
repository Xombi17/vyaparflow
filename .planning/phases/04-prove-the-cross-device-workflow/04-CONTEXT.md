# Phase 4: Prove the cross-device workflow - Context

**Gathered:** 2026-11-28
**Status:** Ready for planning

<domain>
## Phase Boundary

Verify end-to-end live synchronization between the physical Android app and the Next.js web dashboard + FastAPI backend against the shared Firebase Auth and named Cloud Firestore database (`ai-studio-android-vyaparfl-78216382-6c7a-45c2-aeaa-cec33e548d4e`), including the 5-unit low-stock threshold, web-to-Android shop profile sync, multi-account isolation, offline/reconnect & duplicate-save safety, and guest-only simulator gating.

</domain>

<decisions>
## Implementation Decisions

### Environment & Deployment Target
- **D-01:** Run Next.js and FastAPI locally over LAN/localhost first for Phase 4 cross-device verification, then deploy to Cloud Run / Vercel after live sync passes.
- **D-02:** Firebase provisioning is part of Phase 4 setup: register debug keystore SHA-1/SHA-256 fingerprints in the Firebase Console, enable Google Sign-In, and replace the inert `android/app/google-services.json` fixture with the real config (without committing secrets).
- **D-03:** Supply frontend Firebase client config via gitignored `frontend/.env.local` and backend Firebase Admin credentials via `gcloud` Application Default Credentials (ADC) or a local service-account environment variable.

### Physical Device & Multi-Account Setup
- **D-04:** Install `app-debug.apk` from `android/` onto the physical Android phone via USB ADB and monitor behavior with `adb logcat`.
- **D-05:** Verify multi-tenant isolation (`AUTH-01`, `API-01`, `SYNC-01`) using two real Google test accounts (Account A & Account B) in the browser alongside automated FastAPI and Firestore Rules checks.
- **D-06:** Lock the Roadmap demo SKU as the Phase 4 acceptance run: speak a Hinglish cotton kurta at ₹850 with 20 pieces, correct the price to ₹800, confirm on Android, verify it appears automatically on the open laptop dashboard, update stock to 4 (low-stock badge appears) and then to 6 (low-stock badge clears), and edit the shop name on web and verify it updates on Android.

### Reconnect & Duplicate-Save Handling
- **D-07:** On Android, use deterministic custom document IDs + Firestore offline persistence so confirmed offline saves show a "Pending Sync" badge until server acknowledgment and sync cleanly on reconnect without creating duplicates.
- **D-08:** On Next.js, surface a visible "Reconnecting / Cached (stale)" indicator derived from Firestore `SnapshotMetadata.fromCache` / disconnect state, auto-clearing once a live server snapshot arrives.
- **D-09:** Prevent duplicate saves on rapid double-tap or reconnect retry by disabling the Confirm control while in-flight AND using deterministic document IDs so writes are idempotent.

### Signed-In Simulator & Demo Lab Gating
- **D-10:** When signed into a real Google account on Android, hide/disable Demo Lab and block simulated order/payment mutations at the handler level.
- **D-11:** Guard deep links and voice intents inside shared `VyaparViewModel`/repository action handlers so simulated order/payment commands in a signed-in session return a clear guest-only notice without mutating orders, ledger, or stock.
- **D-12:** Keep Guest mode fully functional using in-memory/local fixtures, clearly labeled as Guest/Demo data.

### the agent's Discretion
- Specific ADB helper scripts, logcat filters, or verification checklist formatting used during Phase 4 execution.
- Exact UI copy/styling of the "Pending Sync" and "Reconnecting / Cached (stale)" badges as long as they are clearly visible and auto-clear on server ack.

</decisions>

<canonical_refs>
## Canonical References

**Downstream agents MUST read these before planning or implementing.**

### Project & Requirements
- `.planning/ROADMAP.md` — Phase 4 goal, success criteria, and minimum implementation contract
- `.planning/REQUIREMENTS.md` — `VOICE-01`, `AUTH-01`, `API-01`, `PRIV-01`, `SYNC-01`, `INV-01` acceptance evidence
- `.planning/PROJECT.md` — Architecture decision and Android-in-AI-Studio workflow policy
- `.planning/TEAM-HANDOFF.md` — Current owners, SHA-1/SHA-256 fingerprints, and integration checkpoint

### Codebase Integration Points
- `android/app/src/main/res/values/firebase_applet_config.xml` — Named Firestore database ID (`ai-studio-android-vyaparfl-78216382-6c7a-45c2-aeaa-cec33e548d4e`)
- `android/app/src/main/java/com/example/ui/VyaparViewModel.kt` — Android voice capture, confirmation, and guest/signed-in action handlers
- `frontend/src/lib/firebase.ts` — Next.js Firebase SDK initialization targeting the named database
- `backend/app/firestore.py` — FastAPI Firestore client targeting `FIRESTORE_DATABASE_ID`

</canonical_refs>

<code_context>
## Existing Code Insights

### Reusable Assets
- `android/app/src/main/java/com/example/data/VyaparRepository.kt`: Already initializes Firestore with `R.string.firestore_database_id` and supports connected vs guest repositories.
- `frontend/src/lib/vyaparLogic.ts`: Contains the 5-unit low-stock threshold helper (`<= 5` flagged, `>= 6` cleared) verified by unit tests.
- `backend/app/firestore.py`: Configured with `DEFAULT_FIRESTORE_DATABASE_ID = "ai-studio-android-vyaparfl-78216382-6c7a-45c2-aeaa-cec33e548d4e"` and FastAPI Bearer token auth.

### Established Patterns
- Android source edits are authored in Google AI Studio and imported into `android/`, with local verification via `./gradlew :app:assembleDebug :app:testDebugUnitTest`.
- Real `google-services.json`, `.env.local`, and service-account credentials stay gitignored / outside the repo.

### Integration Points
- `users/{uid}` for merchant profile (`shopName`, `ownerName`, `city`, `preferredDialect`, `onboardingCompleted`).
- `users/{uid}/products/{productId}` for catalog items (`id`, `nameEnglish`, `nameRegional`, `priceInr`, `stockQty`).

</code_context>

<specifics>
## Specific Ideas

- Demo SKU walkthrough: Hinglish cotton kurta at ₹850 → corrected to ₹800, 20 pcs → 4 pcs (low stock) → 6 pcs (cleared), plus web shop-name edit reflected on Android.

</specifics>

<deferred>
## Deferred Ideas

None — discussion stayed within phase scope

</deferred>

---

*Phase: 4-Prove the cross-device workflow*
*Context gathered: 2026-11-28*
