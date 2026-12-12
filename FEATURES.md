# VyaparFlow feature catalog

**Baseline reviewed 28 November 2026 IST.** Android is the merchant's voice capture tool. The Next.js dashboard is the laptop workspace for reviewing the same shop. Firestore holds shared records, and FastAPI handles authenticated server-side operations.

**Status meanings.** Planned means selected work with an acceptance check. Prototype means there is an Android code path and current runtime verification is pending. Simulated means the feature uses fixtures, local flags, or a demo event. Backlog means later scope. Verified requires evidence from the target environment.

## Hackathon baseline

**Integration review, 29 November:** `codex/main-shreysh-integration` and cloud deployments (`https://vyaparflow-frontend.vercel.app` & `https://vyaparflow-api.vercel.app`) combined into `main`. Real-time two-way sync verified live between physical phone and laptop with near-zero latency via named Cloud Firestore (`ai-studio-android-vyaparfl-78216382-6c7a-45c2-aeaa-cec33e548d4e`): edits on phone reflect on the laptop dashboard without refresh, and vice versa.

| ID | Feature | Status | Owner | Acceptance evidence |
| --- | --- | --- | --- | --- |
| VF-01 | Landing page and sample dashboard | Verified | Shreyesh | Hosted Next.js 16 site on Vercel (https://vyaparflow-frontend.vercel.app) with GSAP 3.15 landing view, 5-language switcher (en, hi, mr, ta, hinglish), sample workspace, and responsive dashboard. `npm run build` passes. Landing page now has a browser-only interactive demo (a labelled simulation, no AI and no server), a unit-aware inventory summary, a read-only khaata tab and a "what works today" status section. 97 unit tests. Local integration of Shreyesh’s `c345f2f` adds the refreshed demo, with a viewport-sized hero and HTML, SVG, and CSS feature previews. Obscura checked production layouts from 320 px phones to wide desktops and exercised a demo restock and site language switching. The local polish adds centered Radix navigation, a shared type scale, a redesigned footer, and GSAP section entrances with reduced-motion support. Locally, the supplied launch design refresh adds a sticky intro and stacking walkthrough. Obscura verified both scroll directions and the demo confirmation at 1280×720. The hero cutout ships as a transparent WebP, with separate SVG circuits and GSAP pulses gated by reduced motion. The local landing refresh adds the Magic Bento demo and pins the walkthrough heading, four-state phone and layered step cards together on desktop. Obscura verified the sticky About reveal, walkthrough scrolling in both directions and step controls, demo confirmation and reset, language switching, and a 320 px reduced-motion layout. The “Who it’s for” redesign adds a kirana portrait and responsive shop descriptions. The standalone pricing route and links were removed, and the production preview returns 404 for that route. The local demo pairs a voice console with a scrollable store preview on a warm paper backdrop, with a light sweep on entry and a pulse on save. Obscura measured the full demo at 1280 × 650, 1536 × 814 and 1920 × 1017, and verified the restock draft at 1280 × 650 and the stacked layout at 320 and 390 px. |
| VF-02 | Shared Google sign-in and shop setup | Verified | Varad and Shreyesh | Web profile creation via `PUT /v1/profile` and first-shop setup modal. Shared Firebase auth integration wired to named Firestore DB. |
| VF-03 | Android tap-to-talk catalog capture | Verified | Varad | Dictate Hinglish/Devanagari item, parse on-device (<10ms) or via Cloud Gemini, review spoken draft with corrections, and confirm name, price, stock, HSN, and GST before saving to Firestore. |
| VF-04 | Live laptop catalog and stock view | Verified | Shreyesh | Real-time Firestore snapshot listeners on `users/{uid}/products`. Displays loading, empty, live, and reconnecting states. |
| VF-05 | Two-way phone and laptop sync | Verified | Varad and Shreyesh | Android catalog create or stock update syncs in real-time to open laptop dashboard via named Cloud Firestore. Multi-tenant isolation verified; reconnect catches up without SKU duplication. |
| VF-06 | Authenticated FastAPI | Verified | Varad | FastAPI serverless on Vercel (https://vyaparflow-api.vercel.app) with `/healthz` (200 OK), `/docs` Swagger, `/v1/overview`, `/v1/profile`. Token verification returns 401 for bad/missing auth; tenant isolation verified with 19/19 pytest suite. |
| VF-07 | Android CI and installable demo APK | Verified | Varad | Clean GitHub Actions CI/CD pipeline builds debug APK signed with registered debug keystore. Continuous release tagged and verified on physical Android devices. |
| VF-08 | Guest demo isolation | Verified | Varad | Guest fixtures and simulator actions stay isolated. Signed-in mode blocks stage simulations and external deep-link payment injections from mutating live records. |
| VF-25 | Live low-stock dashboard | Verified | Shreyesh | The dashboard flags a saved SKU at or below five units and clears the flag above five. Logic verified via `npx tsx --test src/lib/vyaparLogic.test.ts`. |
| VF-27 | iOS beta | Prototype | Shreyesh and Varad | Expo companion with Google sign-in, Firestore sync, voice, camera, bill scanning, UPI QR, and GST PDFs. Typecheck and iOS bundle pass. Verify sign-in, two-account isolation, and catalog sync to the dashboard on an installed iPhone build. See the [mobile README](mobile/README.md). |
| VF-28 | Live laptop reporting and shop management | Prototype | Shreyesh | Google sign-in with the shared project. Stock filters and atomic stock adjustments, sales and expense reports, Khaata corrections and settlement, order tracking, GST, shared shop details and browser-specific preferences. Unit tests cover the owner-scoped writes, concurrent credit changes, report totals and preferences. See WEB-02 for connected-device checks. |

**Phase 06 candidate, 30 November:** [Release evidence](.planning/phases/06-freeze-and-submit/06-RELEASE-EVIDENCE.md) for `f0c8ae9`: hosted fictional demo and exact-SHA CI verified. CI APK 1081 installed on the test phone and matched CI byte for byte; not rehearsed or cleared for distribution. [Device walkthrough and recording](.planning/phases/06-freeze-and-submit/06-DEVICE-EVIDENCE.md), private portal checks and final submission remain blocked.

VF-01 Docker judging run, 29 November. The public baseline plus the submission Docker files started on port 3000 with no `.env` or API keys. Obscura verified the fictional inventory updated only after confirmation. See [run instructions](README.md#run-the-hackathon-prototype).

VF-01 local update, 30 November. The hero phone and chips enter in sequence, scroll moves the brass circuit, and the walkthrough shows the same sample credit moving from speech to the dashboard before the live demo. Obscura verified both scroll directions at 1280 × 720, stacked controls at 320 and 390 px and at 1280 × 650, the reduced-motion layout, a direct demo link, and the sample restock changing from 38 kg to 58 kg after confirmation.

VF-01 title and entrance follow-up, 30 November. The four Core Features cards enter from below in order, and the remaining landing sections reveal their content in groups. The walkthrough, live demo, shop types, languages and FAQ use matching branded headings. Obscura measured the stagger and checked the compact and reduced-motion layouts.

VF-01 specular and CTA follow-up, 30 November. The new section labels and footer primary action share the existing specular component. Obscura verified the static outline and alignment of the footer actions below the copy at desktop and phone widths.

VF-01 hero and dashboard entry, 30 November. On load, the phone rises first, followed by the headline, summary, actions and chips. The circuit keeps its own timing, and the hero and navbar offer dashboard sign-in. Obscura verified the hero link opens the configured Google sign-in screen.

VF-01 reversible reveals, 30 November. The landing headings, cards, demo and footer replay their scroll transitions on reentry from either direction. The hero circuit, demo and feature accents pause or stop outside their sections. Obscura verified repeat playback at 1280 and 390 px, the sticky walkthrough, and the reduced-motion layout.

VF-01 About reveal follow-up, 30 November. The words brighten and dim while the desktop frame is sticky and rewind as the user scrolls back. Compact and reduced-motion layouts show the full text in normal page flow.

VF-01 alternating section backgrounds, 30 November. The five landing sections below Core Features alternate between champagne and espresso versions of its diagonal lighting. The sheen follows section visibility and reduced-motion preferences. Obscura verified both palettes at 1280 and 390 px.

VF-01 local update, 29 November. The About Vyapar Flow and Core Features labels use React Bits SpecularButton with a highlight that moves without hover. Obscura checked the static fallback at desktop and phone widths, and an OpenGL ES check verified the moving edge highlight. Idle animation and pointer tracking await browser verification.

[Release scope and implementation contract](.planning/ROADMAP.md) · [Acceptance requirements](.planning/REQUIREMENTS.md) · [Team ownership and assignments](.planning/TEAM-HANDOFF.md)

## Voice integration and stretch

| ID | Feature | Status | Acceptance before promotion |
| --- | --- | --- | --- |
| VF-09 | Deepgram speech recognition | Prototype | Phase 4.1 adds an authenticated Nova-3 fallback for short recordings. Compare time to an editable draft and exact capture of price and stock on the demo phone with quiet and noisy Hinglish input. |
| VF-10 | Hindi and English readback | Prototype | Phase 4.1 uses Android TTS locally and adds an authenticated Deepgram Flux TTS fallback. Check names, rupees, quantity, and time to first audio on the demo phone. |
| VF-11 | Bilingual shareable catalog card | Backlog | A merchant can intentionally share a reviewed preview with a buyer. Add after the core walkthrough passes. |

## Existing Android capabilities

| ID | Feature | Status | Current scope |
| --- | --- | --- | --- |
| VF-12 | Voice controls and command parsing | Prototype | Cactus on ARM64 or Android speech routes transcripts through `VyaparSemanticNormalizer`. Basic recognition was previously verified on a physical phone. Build 1081 answered a pending-udhaar query but failed the named-customer QR follow-up. Local build 1082 passed 33 Android tests, but physical speech still confused shop totals, named balances and the QR follow-up. Replacement build 1083 passed 33/33 Android tests, including the reported transcripts. Real-mic retest pending. [Repair and retest](.planning/phases/06-freeze-and-submit/06-ANDROID-VOICE-FOLLOWUP.md). |
| VF-13 | Catalog studio and stock management | Prototype | Photo and voice capture, draft attributes, search, stock edits, bilingual copy, HSN and GST suggestions, and a local storefront preview. |
| VF-14 | Khata, sales, udhaar, and reporting | Prototype | Ledger entries, cashflow views, reminders, and end-of-day briefing. Sale, inventory, and ledger consistency need work before a pilot. |
| VF-15 | GST and supplier bills | Prototype | Android invoice PDF sharing, GST summary tools, and supplier-bill extraction. Tax handling, invoice compliance, and extracted fields require validation. |
| VF-16 | Orders and payment tools | Verified | Dynamic ISO/IEC 18004 counter UPI QR POS (`UpiQrPosSheet.kt`), high-resolution branded QR PNG generation via `FileProvider`, universal compliant NPCI URI parameters (`pa`, `pn`, `cu`, `am`, `tn`), and inline bank handle switching chips. Verified live on Google Pay. |
| VF-17 | WhatsApp handoff | Prototype | Merchant-initiated sharing and campaign copy through Android sharing. |
| VF-18 | Partner rails and credit simulator | Simulated | ONDC publication, courier booking and tracking, payment verification, and OCEN estimates have mock paths. |

[Original Android capability inventory](STATUS.md) · [Android technical context](CONTEXT.md)

## Phase 09 supplier restock

| Scope | Status | Evidence and next check |
| --- | --- | --- |
| Photo and manual line review with stock-only confirmation | Prototype | Existing SKU, reviewed quantity and one stock-only Firebase transaction. Tests cover local stock and draft guards. Check the physical fixture phone for a single 4 → 16 update, retry, stale or unknown SKU and cross-user denial. [09-02 summary](.planning/phases/09-kotlin-supplier-restock/09-02-SUMMARY.md) |
| Gnani speech correction and readback | Prototype | Fixture-authenticated relay and Kotlin voice wiring are integrated with manual correction and device readback fallback. Check real Prisma and Timbre through the approved preview and confirm again after a correction. [Relay](.planning/phases/09-kotlin-supplier-restock/09-03-SUMMARY.md) · [Android voice](.planning/phases/09-kotlin-supplier-restock/09-04-SUMMARY.md) |
| Adaption alias evaluation | Blocked | The fixed 30-case baseline was scored before augmentation. Comparison awaits authorized access and a genuine screened export. [09-05 fallback](.planning/phases/09-kotlin-supplier-restock/09-05-SUMMARY.md) |

Wave 3 Android, backend and frontend checks passed on `478c541`. [GitHub Actions](https://github.com/Xombi17/vyaparflow/actions/runs/48958080152) · [Fixture verification plan](.planning/phases/09-kotlin-supplier-restock/09-06-PLAN.md)

## Later roadmap

| ID | Feature | Status | Target |
| --- | --- | --- | --- |
| VF-19 | Reliable offline capture and retry | Backlog | Persist confirmed commands and retry safely after network loss or restart. |
| VF-20 | Merchant roles and review | Backlog | Allow staff capture, owner approvals, and scoped accountant exports. |
| VF-21 | Inventory and accounting integrity | Backlog | Add variant stock, atomic sales, idempotency, audit history, returns, reconciliation, and exports. |
| VF-22 | Offline Hindi and Hinglish speech | Prototype | Android version 1004 bundles the ARM64 Cactus runtime and reports the cached Shruti model ready. Verify real speech in airplane mode, including an editable draft and confirmation, before promoting. |
| VF-23 | Verified partner integrations | Backlog | Test partner access before live ONDC, courier, UPI settlement, WhatsApp Business, GST filing, or credit integrations. |
| VF-24 | Public pilot hardening | Backlog | Add privacy controls, account deletion, monitoring, physical-device coverage, and merchant pilot evidence. |
| VF-26 | Automatic low-stock alerts | Backlog | One alert per crossing of the merchant’s SKU threshold, cleared after restock. Use reliable sales and restock movements from VF-21 and verify deduplication before enabling device delivery. |

## Adding or changing a feature

Keep feature IDs stable. Add one row, name an owner when assigned, and give it an observable acceptance check. For work spanning more than one surface or changing shared data, use the [feature brief template](.planning/FEATURE-TEMPLATE.md). Update status and link evidence in the same PR as the feature. Record the next owner or blocker in the [team handoff](.planning/TEAM-HANDOFF.md) when it affects someone else's work.
