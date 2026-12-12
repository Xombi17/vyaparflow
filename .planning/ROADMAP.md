# VyaparFlow roadmap

## Overview

The submission proves one merchant workflow. Sign up on a laptop, use the same account to add a product by voice on Android, and see the product and low-stock state update on the open dashboard. The reverse check is a shop-name edit from web that appears on Android. The final-year project adds dependable inventory transactions and automatic alerts.

Use the 24-hour time boxes from kickoff. Anchor release work to the participant portal's actual IST cutoff and freeze at least two hours before it. The web fixture prototype and local toolchain recovery can begin while eligibility is being checked. Use the portal rules to decide what goes into the hackathon entry.

## How we work

- The active orchestrator coordinates planning, file ownership, integration and verification. Use the [team handoff](TEAM-HANDOFF.md) to record deliverables, blockers and the next owner.
- Varad owns Android, FastAPI, Firebase, and release integration. Delegate Android and API work as separate lanes with a named integration owner when they touch the same contract.
- Shreyesh owns Next.js. Build the fixture-only UI in Google AI Studio, review the ZIP, and import it into the monorepo. Connect the approved Firebase project during integration.
- Tanmay is the proposed physical-device and demo QA owner. Varad covers the checks if the assignment is still open.
- Work from monorepo `main` on feature branches and merge through reviewed PRs. Define profile and catalog fields before wiring clients, use fixtures during parallel work, and attach test evidence to the PR. Update the catalog and handoff when scope, implementation status, or ownership changes.

## Phases

- [x] **Phase 1: Confirm eligibility**
- [x] **Phase 2: Recover Android and prepare source**
- [x] **Phase 3: Get the web and API online**
- [x] **Phase 4: Prove the cross-device workflow**
- [x] **Phase 4.1: Repair and verify Android voice**
- [x] **Phase 5: Polish and rehearse** (completed 2026-11-29)
- [x] **Phase 5.1: Cloud deployment & Vercel serverless integration**
- [ ] **Phase 6: Freeze and submit**
- [ ] **Phase 6.1: Production readiness for real users**
- [ ] **Phase 7: Final-year pilot**
- [ ] **Phase 8: Production and partner integrations**
- [ ] **Phase 9: Kotlin supplier restock** (implementation ready; fixture acceptance resumed)

## Phase Details

### Phase 1: Confirm eligibility

**Goal**: Confirm the submission rules and open the right work lanes.

- **Time**: H0–H1
- **Depends on**: None
- **Requirements**: SUB-01

**Success Criteria** (what must be TRUE):
  1. Record the cutoff, code reuse decision, required evidence, and dependency owners.
  2. Identify the eligible submission scope or a fallback.

**Plans**: 1 plan

- [x] 01-01: Confirm eligibility and verify workstream readiness

Open the Round 2 portal. Record the common brief, absolute cutoff in IST, judging rubric, code reuse rules, public repo requirement, demo length and Wispr Flow evidence requirements. Assign an owner to Android, web/API and submission, verify Firebase, hosting and phone access, and choose a portal-compliant fallback. Public organizer date is 29 November 2026.

### Phase 2: Recover Android and prepare source

**Goal**: Produce a reproducible Android build and confirm shared Google sign-in.

- **Time**: H1–H5
- **Depends on**: Phase 1
- **Requirements**: MONO-01, BUILD-01, AUTH-01, PRIV-01

**Success Criteria** (what must be TRUE):
  1. A clean checkout builds with the pinned toolchain.
  2. The CI APK installs and signs in on a real phone, and signed-in simulator writes are blocked.

**Plans**: 1 plan

- [x] 02-01: Toolchain verification, Firebase readiness, and Google AI Studio delegation

Preserve the Android checkout and local assets. Validate wrapper, compatible JDK and SDK, correct generated OAuth resource, and the matching package and signer configuration. Set shared demo action gates before any signed-in smoke test. Build both CI lanes, install the trusted APK on a physical phone, check guest navigation, and smoke-test Google sign-in by H5. Use the published monorepo baseline `d8cb888` for Android recovery and the frontend ZIP import. See the [team handoff](TEAM-HANDOFF.md).

### Phase 3: Get the web and API online

**Goal**: Deploy the fixture-first Next.js site and authenticated FastAPI against the shared Firebase project.

- **Time**: H2–H10
- **Depends on**: Phase 1
- **Requirements**: WEB-01, API-01, AUTH-01, SYNC-01, INV-01

**Success Criteria** (what must be TRUE):
  1. A merchant can create a profile from the web.
  2. The dashboard subscribes to merchant data and a second account cannot read it.

**Plans**: 2 plans

- [x] 03-01: Authenticated FastAPI backend & multi-tenant security
- [x] 03-02: Next.js web dashboard integration & live Firestore client

Build Next.js landing, Firebase Google signup, onboarding, and the catalog dashboard. Deploy FastAPI and connect it and the web Firestore listener to the same named Firestore database. Verify requests and tenant isolation as soon as both URLs work.

### Phase 4: Prove the cross-device workflow

**Goal**: Verify Android-to-web inventory sync and web-to-Android profile sync.

- **Time**: H9–H16
- **Depends on**: Phases 2 and 3
- **Requirements**: VOICE-01, AUTH-01, API-01, PRIV-01, SYNC-01, INV-01

**Success Criteria** (what must be TRUE):
  1. A confirmed Android item and stock update appear automatically in the browser.
  2. At four units the demo item is low stock and at six units it clears. A web shop-name edit appears on Android.

On a physical phone, capture a new item by voice, correct a field, and confirm. Leave the web dashboard open and verify it updates automatically for item creation and a stock change. Edit the shop name on the web and check that Android updates. Check a second account, empty states, duplicate saves and reconnect behavior. Verify that deep links, voice and Demo Lab cannot inject simulated order or payment data in a signed-in session and that guest scenarios still work.

### Phase 4.1: Repair and verify Android voice

**Goal**: Launch the Android app and complete a spoken Hinglish catalog entry with editable fields and audible readback.

- **Depends on**: Android build recovery. Run with fictional guest data while Phase 4 verifies shared Firebase.
- **Requirements**: BUILD-01, VOICE-01, VOICE-02, VOICE-03, PRIV-01
- **Owner**: Varad integrates the Android export and owns FastAPI and physical-device verification.

Provision Cactus Needle and Shruti on supported devices, use Android TTS for offline readback, and connect the optional Deepgram fallback through FastAPI. On the demo phone, cold-launch, dictate in airplane mode after provisioning, edit the price, hear the confirmed details, and verify one save. Check microphone denial, cancellation, an unavailable model or voice pack, and cloud failure. [Implementation and verification plan](phases/04.1-repair-android-voice/04.1-01-PLAN.md)

### Phase 5: Polish and rehearse

**Goal**: Rehearse a reliable, clearly labeled live walkthrough.

- **Time**: H16–H20
- **Depends on**: Phases 4 and 4.1
- **Requirements**: VOICE-01, WEB-01, DEMO-01

**Success Criteria** (what must be TRUE):
  1. Record a full rehearsal with the expected price and quantity, including sync and fallback states.
  2. Cross-device real-time sync verified live between phone and laptop dashboard with near-zero latency without page refresh.

**Plans**: 1/1 plans complete

- [x] 05-01: Cross-device rehearsal and two-way sync verification (Verified live on physical phone + Vercel laptop dashboard)

### Phase 5.1: Cloud deployment & Vercel serverless integration

**Goal**: Deploy FastAPI backend as a Vercel serverless function and Next.js frontend with live cloud interconnect.

- **Time**: H17–H20
- **Depends on**: Phase 4.1, Phase 5
- **Requirements**: WEB-01, API-01, SYNC-01, AUTH-01

**Success Criteria** (what must be TRUE):
  1. Shreyesh's frontend is cleanly integrated with GSAP landing, multilingual UI, and dashboard.
  2. FastAPI is deployed as a Vercel Serverless Function serving `/healthz`, `/v1/overview`, and `/v1/profile`.
  3. Next.js is deployed to Vercel and wired to the live serverless API and shared named Firestore database.
  4. End-to-end cloud triangulation verified across browser, API, and Firestore.

**Plans**: 1 plan

- [x] 05.1-01: Shreyesh frontend integration, Vercel serverless FastAPI, and live cloud deployment

[Phase 5.1 Plan](phases/05.1-cloud-deployment/05.1-01-PLAN.md) · [Phase 5.1 Summary](phases/05.1-cloud-deployment/05.1-01-SUMMARY.md)

### Phase 5.2: Comprehensive security hardening & anti-reverse engineering

**Goal**: Protect the application, API, database, and client bundles against injections, denial of service / rate limiting, AI-based code reverse engineering, and data leaks.

- **Time**: H20–H22
- **Depends on**: Phase 5.1
- **Requirements**: SEC-01, API-01, WEB-01, ANDROID-01

**Success Criteria** (what must be TRUE):
  1. FastAPI backend enforces sliding-window rate limiting, input sanitation, and OWASP security headers.
  2. Next.js production builds disable source maps, strip framework fingerprints, set strict CSP / anti-clickjacking headers, and block AI scraper decompilers in `robots.txt`.
  3. Android release builds configure R8/ProGuard obfuscation, resource shrinking, and symbol stripping to prevent AI/JEB decompilation.
  4. Cloud Firestore rules enforce strict data-type checking, value bounds, and owner-only mutation guards.

**Plans**: 1 plan

- [x] 05.2-01: Cross-stack security hardening, rate limiting, and anti-reverse engineering

[Phase 5.2 Plan](phases/05.2-security-hardening/05.2-01-PLAN.md) · [Phase 5.2 Summary](phases/05.2-security-hardening/05.2-01-SUMMARY.md)

### Phase 6: Freeze and submit

**Goal**: Freeze the verified revision and submit the required artifacts.

- **Time**: H20–H24
- **Depends on**: Phase 5
- **Requirements**: DEMO-01, SUB-01, PRIV-01

**Success Criteria** (what must be TRUE):
  1. A fresh clone, hosted URLs, APK and recording match the tested commit and applicable portal requirements.

**Plans**: 3 plans

- [x] 06-01: Select the candidate and audit release evidence ([evidence](phases/06-freeze-and-submit/06-RELEASE-EVIDENCE.md); not a freeze approval)
- [ ] 06-02: Verify the device walkthrough and recording ([blocked at human checkpoint](phases/06-freeze-and-submit/06-DEVICE-EVIDENCE.md))
- [ ] 06-03: Assemble the submission and record confirmation

Fresh-clone smoke, CI run, APK install, live URLs and public repository scan. Label demo-only paths. Freeze the tested commit, produce the recording and complete portal submission with time to spare.

### Phase 6.1: Production readiness for real users (INSERTED)

**Goal**: Close the [production-readiness audit](PRODUCTION-READINESS.md) release blockers before onboarding a real merchant. Preserve the Phase 6 submission candidate.

- **Depends on**: Phase 6
- **Requirements**: AUTH-01, API-01, SYNC-01, WEB-02, PRIV-01; transaction integrity prerequisite for INV-02.
- **Owners**: Varad for Firebase, API, reviewed AI Studio Android exports and device evidence; Shreyesh for web verification. Coordinate Expo compatibility with Varad.

**Success Criteria** (evidence required):
1. Two fictional accounts verify permitted edits, denied cross-shop reads/writes, and legacy profile compatibility in an approved isolated test project. Use the phone test app, not an emulator or production merchant data.
2. Concurrent sales, duplicate confirmation, reconnect and process restart produce one ledger/order posting and the correct stock, or an explicit failure with no partial writes. Verify on the candidate Android build, not just transaction doubles.
3. Browser refresh, navigation, mutation and account switching preserve freshness without exposing the previous shop. Paginated details reconcile to complete report totals. Record observed operations separately from quota estimates.
4. Verify named-database free quota, App Check rollout compatibility, debug-token remediation and dependency dispositions. Record quota monitoring, backup limitations, rollback procedure and a go/no-go decision. No billing, paid infrastructure or unapproved deployment.

**Plans**: 0 plans. Run `/gsd-plan-phase 6.1`.

### Phase 7: Final-year pilot

**Goal**: Make inventory and accounting dependable for a merchant pilot.

- **Time**: After submission
- **Depends on**: Phase 6.1
- **Requirements**: INV-02, Pilot backlog

**Success Criteria** (what must be TRUE):
  1. Sales and restocks update stock once per confirmed action.
  2. A product crossing its configured threshold opens one alert and restocking above it clears the alert.

Move sales, restocks and inventory movements to FastAPI transactions with integer paise where applicable, idempotency, and audit events. Store per-SKU thresholds, create a single alert when stock crosses into the low range, and clear it above the threshold. Use the same alert record for the dashboard and any later phone notification delivery. Add Room and WorkManager for a durable queue. Add owner, staff and accountant scopes, variant stock, reconciliation and CSV exports. Validate tax handling with a qualified reviewer and pilot with merchants.

### Phase 8: Production and partner integrations

**Goal**: Add partner integrations after pilot evidence and sandbox access.

- **Time**: After pilot
- **Depends on**: Phase 7
- **Requirements**: Production backlog

**Success Criteria** (what must be TRUE):
  1. Provider callbacks and partner workflows have verified sandbox evidence before going live.

Measure voice accuracy across dialects and device tiers, implement deletion and retention, instrument reliability, and integrate partner sandbox and then live ONDC, logistics, signed payments, WhatsApp Business or accounting APIs according to actual access.

### Phase 9: Kotlin supplier restock

**Goal**: Capture one supplier delivery-note line in the existing Android app, correct it by voice, confirm one stock-only restock, and evaluate whether Adaption aliases improve SKU matching.

- **Depends on**: The catalog and Firebase baseline from Phase 4, the FastAPI voice boundary from Phase 4.1, and explicit authorization to execute. Production and partner integrations are outside this phase’s prerequisites.
- **Requirements**: RESTOCK-01, RESTOCK-02, RESTOCK-03, RESTOCK-04, RESTOCK-05.
- **Owner**: Varad. Claude leads the next orchestration session from the [Phase 09 handoff](phases/09-kotlin-supplier-restock/09-CONTEXT.md).

**Plans:** 6 plans

- [x] [09-01](phases/09-kotlin-supplier-restock/09-01-PLAN.md) Freeze the fixture evaluation and score the baseline.
- [x] [09-02](phases/09-kotlin-supplier-restock/09-02-PLAN.md) Build the Android supplier photo, review and stock transaction.
- [x] [09-03](phases/09-kotlin-supplier-restock/09-03-PLAN.md) Add the authenticated Gnani FastAPI relay.
- [x] [09-04](phases/09-kotlin-supplier-restock/09-04-PLAN.md) Wire Kotlin speech correction and read-back.
- [ ] [09-05](phases/09-kotlin-supplier-restock/09-05-PLAN.md) Blocked on authorized Adaption access and a genuine export. [Baseline fallback](phases/09-kotlin-supplier-restock/09-05-SUMMARY.md).
- [ ] [09-06](phases/09-kotlin-supplier-restock/09-06-PLAN.md) CI and phone APK delivery done; fixture acceptance resumed. Verify stock, replay, isolation, and the agreed manual correction and device readback fallback before merge review.

Wave 3 source `478c541c185c0a29dde1fbaf3c944789a16b09cb` passed Android, backend and frontend checks in [GitHub Actions](https://github.com/Xombi17/vyaparflow/actions/runs/48958080152). The main merge review follows 09-06 and the fixture-phone walkthrough. Release and submission have separate approvals.

## Minimum implementation contract

- Demo inventory uses the saved catalog `stockQty` and Android’s existing threshold of five units. Display the low-stock state from the same live catalog subscription. Four units must be flagged, and six must clear it. Scope the display to the loaded catalog until a separate inventory query is warranted. Automatic phone alerts and sale-linked stock automation belong to the pilot.
- Next.js serves `/`, `/login` and `/dashboard`. The dashboard has a first-login shop form with shop name, owner name, city and preferred language. After sign-in, use Firestore snapshot listeners on the shared profile and bounded catalog query so the open dashboard updates automatically. Unsubscribe and clear merchant state on sign-out or account switch. Display cached or disconnected data as stale until a server snapshot arrives.
- FastAPI serves `GET /healthz`, `GET /v1/overview` and `PUT /v1/profile`. The two merchant endpoints accept a Firebase bearer token and return 401 for missing or invalid credentials. Ignore any caller-provided identity by excluding it from request schemas. Overview returns the shop name and onboarding state, or an empty onboarding state, plus up to 50 catalog rows ordered by newest `createdAt` with document ID as tiebreaker. Rows return document ID, English and regional names, existing numeric INR price, and integer stock. Overview is a one-time API read. Firestore snapshots drive the open dashboard.
- FastAPI owns the web profile write to `users/{uid}`. Validate trimmed shop/owner names up to 80 characters, city up to 60, and an Android locale from the existing rules. Create missing records with the verified UID, server timestamps, the Android-compatible category default, `onboardingCompleted=true`, `walkthroughCompleted=false`, and ONDC/WhatsApp publication preferences off. Merge only supplied profile fields on updates, preserve `createdAt`, and use a server timestamp for `updatedAt`. Reject invalid input with 422. Change Android's initial profile bootstrap to create only if absent, then verify it sees the web-created profile and skips duplicate setup.
- Read the catalog at `users/{uid}/products/{productId}` in the same challenge database. Keep the existing Android catalog writer and owner-scoped Firestore Rules. Use the Firestore document ID as the stable row key. Android shows pending sync or retry when a save lacks server acknowledgement. Measure reconnection behavior before promising durable offline voice actions. Set FastAPI `FIRESTORE_DATABASE_ID` to the same value as Android's `firestore_database_id` resource and the database in `firebase.json`. Document it in challenge setup. Use a managed service identity with the required Firestore access, an owner-scoped token dependency, and an exact website-origin CORS allowlist for direct requests. Log request metadata without tokens, personal data or raw speech.
- Android CI validates the Gradle wrapper and runs `./gradlew :app:assembleDebug :app:testDebugUnitTest` from `android/` using the pinned Gradle 9.3.1, JDK 17 and Android API 36.1 SDK. Fork PRs use an inert local Firebase config fixture that generates the resource and standard generated debug signing. On trusted pushes or manual dispatch, materialize the challenge Firebase config at `android/app/google-services.json` and restore a stable test signer from protected settings. Register its SHA-1 and SHA-256, enable Google auth, redownload the config, and test the resulting APK on the phone. Keep real keys and signing credentials out of YAML, logs and artifacts. Do not ship an App Check debug token with the APK. Client Firebase identifiers remain visible in an APK or browser bundle.
- Check both API isolation and direct Firestore Rules with two accounts, including attempts to access another account's documents. Exercise the guest-only simulator check in shared action handlers and assert that signed-in simulated actions leave orders, ledger and stock untouched. Add web build and type checks and API tests in CI. Repeat the real-device walkthrough against the deployed build.

## Recovery gates

- H1: Eligibility is a hackathon submission gate. If the existing app cannot be reused, design a compliant subset or use VyaparFlow only for the final-year track.
- H5: If cloud sign-in is still blocked, continue web and FastAPI deployment, and preserve a buildable guest APK. A clearly marked guest walkthrough is fallback evidence. Reserve time to restore the shared connected path before calling it live.
- H12: If safe profile writes, storefront sharing or extra dialects are slipping, keep the existing validated onboarding path and the one-device Hinglish flow. Prioritize shared catalog, brand polish and evidence.
- H18: If deployment or devices fail, keep verified links and record the successful paths clearly. Disclose which parts use seeded or prerecorded data. Cut external integrations and new features before cutting end-to-end verification.

## Demo sequence

Show the busy shop scenario in one sentence. Sign in and show a sparse dashboard. Rehearse Hinglish at H5. Dictate a cotton kurta at ₹850 with 20 pieces, correct the price to ₹800, and hear the confirmed details if device TTS works. Keep the laptop dashboard open and show one matching product at ₹800 and 20 pieces as it appears, without reloading. Set the stock to four on Android and show the dashboard flag the same row as low. Restock to six and show it clear. Change the shop name on web and show it on Android. Check that retry or reconnect does not duplicate the product. If voice correction fails, show the visible correction control and describe the result as voice capture with manual confirmation. Close by showing the existing shop view or a real share link if it passes. Use a real Wispr-dictated development moment if the organizer asks for one. Bring a backup APK and short uncut recording.

[Official Round 2 schedule and FAQ](https://hackos.scaler.com/wispr/) · [Gradle Wrapper](https://docs.gradle.org/current/userguide/gradle_wrapper.html) · [Firebase Google Sign-In on Android](https://firebase.google.com/docs/auth/android/google-signin) · [Firebase configuration identifiers](https://firebase.google.com/docs/android/google-services-plugin-and-file) · [GitHub Actions secrets](https://docs.github.com/en/actions/security-for-github-actions/security-guides/using-secrets-in-github-actions)

[Firestore snapshot listeners](https://firebase.google.com/docs/firestore/query-data/listen) · [Firestore offline and cached data](https://firebase.google.com/docs/firestore/manage-data/enable-offline)
