# Requirements and audit evidence

## Submission requirements

| ID | Requirement | Evidence to collect |
| --- | --- | --- |
| SUB-01 | Confirm the Round 2 brief, deadline in IST, rubric, reuse rules, deliverables and Wispr Flow instructions in the participant portal. | Save a short local checklist with the exact rules and compare the demo flow to the brief. |
| BUILD-02 | Start the judging prototype from the public repository with Docker Compose, without a `.env` file or API keys. | From a clean checkout, run `docker compose up --build`, open port 3000, and confirm a sample command updates the fictional shop. |
| MONO-01 | Prepare a local root monorepo and preserve the original Android checkout. | Reviewed Android source and tracked frontend/backend entry points, baseline commit, run instructions, and original checkout recoverable. See [team handoff](TEAM-HANDOFF.md). |
| BUILD-01 | Build Android reproducibly from a clean clone. | Wrapper validation, assemble and unit test results, downloadable signed demo APK and installation on a physical phone. |
| AUTH-01 | Website signup and Android sign-in identify the same merchant. | Two real test accounts, same-account UID on web and phone, successful profile read/write where applicable, sign-out and isolation checks. |
| API-01 | FastAPI reads the authenticated merchant's data. | Test a missing or invalid token, account B's inability to read account A data, the expected named database, and empty/new shop state. |
| VOICE-01 | Merchant can speak, correct and confirm a catalog entry. | Demo phone capture shows the transcript, structured preview, correction, confirmation, and exactly one saved item. |
| VOICE-02 | Hindi, English and Hinglish catalog capture can run offline on the supported Android demo phone after model setup. | In airplane mode, cold-launch, capture real speech through Cactus and Shruti, correct the draft, and hear readback through an installed offline Android voice. Check permission denial, cancellation, no speech, missing model or voice pack, and typed recovery. |
| VOICE-03 | A signed-in merchant can opt into online transcription and Hindi or English readback. | With configured FastAPI, exercise Deepgram speech-to-text and text-to-speech, then simulate an outage. Verify guest requests are rejected and offline mode sends no voice requests. |
| SYNC-01 | Phone and laptop show the same shop and update automatically over a working connection. | Leave both screens open. Android add and stock change appear on the laptop with the same document ID and values. A web shop-name edit appears on Android. Check that reconnect catches up, sign-out clears live state, and account B never receives account A data. |
| INV-01 | Show low stock from saved inventory on the open dashboard. | At the demo threshold of five units, an Android edit to four flags the item and an edit to six clears it, with the same row throughout. |
| WEB-01 | The public site explains the workflow and supports first use. | Hosted landing page with images or a short clip, Google signup, shop setup, a dashboard with catalog and stock, and useful empty, loading and error states. |
| WEB-02 | The laptop workspace shows the signed-in shop’s records for detailed review and management. | Use the same merchant on phone and web. Record a sale and update an order on the phone, adjust stock on the web, then check both clients without reload. On a disposable Khaata record, check edits, full settlement with payment method and confirmed deletion on both clients. Save shop identity and UPI details and confirm they reach the phone. Reload the web dashboard and check its saved report period, low-stock default and inventory density. |
| PRIV-01 | Publish only reviewed content and isolate real writes from simulator paths. | Fresh public clone with setup instructions, allowlisted tree and secret scan, guest-only simulator checks, no production credentials or merchant information in artifacts. |
| DEMO-01 | Demonstrate the workflow live and provide reproducible evidence. | Short uncut real capture, live URL, repository link and APK or install instructions according to portal requirements. Retain a clearly labeled fallback recording. |

## Pilot requirements

| ID | Requirement | Evidence to collect |
| --- | --- | --- |
| INV-02 | Persist automatic inventory movements and low-stock alerts. | Confirmed sale deducts stock, restock adds it, and retries apply once. Crossing from above to at or below the SKU threshold opens one alert. An additional decrease creates no duplicate. Restocking above clears it, and a later crossing can open another alert. |

## Phase 09 supplier restock

| ID | Requirement | Evidence to collect |
| --- | --- | --- |
| RESTOCK-01 | Review one photographed supplier line against one existing SKU. | Actual photo and visible source line, editable SKU and quantity, and a clear label when source text was entered manually. Missing or ambiguous values require review. |
| RESTOCK-02 | Confirm one stock-only change on an authorized fixture account. | Existing Firebase transaction shows stock 4 → 16 on Android and, where available, in the dashboard. Check unknown SKU, duplicate tap/retry and cross-user write. |
| RESTOCK-03 | Use authenticated Gnani speech to correct and read back the draft. | Real Prisma and Timbre responses on the test path, visible Hinglish correction and a fresh confirm. Existing Deepgram routes pass their checks. Label any fallback. |
| RESTOCK-04 | Measure the effect of Adaption-generated aliases. | Freeze 25–30 holdout cases and score the baseline before augmentation. Record the export and controlled comparison, including abstentions and misses. |
| RESTOCK-05 | Deliver fixture-only evidence within the authorized scope. | Exact SHA, API and Android test results, physical phone walkthrough, limits and sponsor evidence. Pursue publication only in an approved eligibility lane. |

**Current coverage.** [GitHub Actions](https://github.com/Xombi17/vyaparflow/actions/runs/48958080152) passed on wave 3 source `478c541`. The unit tests cover the stock guards and mocked relay. Phone behavior, the live 4 → 16 write, cross-user denial and live Gnani remain pending in [09-06](phases/09-kotlin-supplier-restock/09-06-PLAN.md). The frozen baseline exists and Adaption comparison awaits a genuine export. [09-05 fallback](phases/09-kotlin-supplier-restock/09-05-SUMMARY.md)

## Original baseline audit (28 November 2026)

| Area | Observed | Consequence |
| --- | --- | --- |
| Docs | README and CONTEXT describe Firebase sync and hybrid voice. STATUS's readiness score is self-reported and its simulated-rails section is more precise. | Treat “ready” as unverified until a clean build, sign-in and physical-device run succeed. |
| Build | The wrapper properties are tracked. Wrapper scripts and JAR, standard Firebase client JSON, custom debug keystore and GitHub Actions are absent from this checkout. Android code references the generated web OAuth client resource. | Restore the toolchain and demo auth configuration first. Diagnose compilation, authentication and Firestore access as separate stages. |
| Data | Firebase Auth and named Firestore already support connected mode. The guest repository holds demo state in memory. | Reuse merchant data contracts and Android listeners. Add authenticated web listeners for the same profile and catalog. Keep guest state isolated. |
| Voice | Local parsing exists after recognition. The app uses Android's system recognizer and the explicit deferred-action queue is in memory, with incomplete failure recovery. | Verify each advertised language and offline behavior on the demo phone. Describe offline parsing and offline speech separately. |
| Commerce | Publication flags and local tracking IDs support simulation. WhatsApp uses a real share action. Counter QR generation is separate from payment verification. | Label simulated ONDC, courier, UPI verification and credit. Disable demo payment and order mutations in connected APKs. |
| Integrity | Some existing actions perform order, stock and ledger updates as separate writes. The payment intent and Demo Lab need explicit isolation. Weekly profit language is stronger than the current analytics. | Use the catalog-only live path for the submission. For a pilot, add atomic idempotent writes, verified event sources, period filters and accounting definitions. |
| GST and AI | Invoices and tax suggestions exist, along with Firebase AI Logic paths and local fallbacks. | Use draft HSN/GST language and sample invoice branding until reviewed. Test model availability separately from the main phone-to-web flow. |
| Working tree | The monorepo baseline is published. The original Android checkout keeps its Git history, local tooling, and media. | Preserve them and inspect publication inputs explicitly. |

References: [README](../README.md) · [Architecture context](../CONTEXT.md) · [Status](../STATUS.md) · [Android build](../android/app/build.gradle.kts) · [Voice controller](../android/app/src/main/java/com/example/util/VoiceSpeechController.kt) · [Android workflow and writes](../android/app/src/main/java/com/example/ui/VyaparViewModel.kt) · [Android manifest](../android/app/src/main/AndroidManifest.xml) · [Speech API](https://developer.android.com/reference/android/speech/SpeechRecognizer) · [ONDC seller network](https://www.ondc.org/pages/seller-network-participants.html)
