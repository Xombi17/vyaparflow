# Frontend audit and overhaul log

Scope: `frontend/` (Next.js App Router). Method: reading the repository, running `tsc`, `next build`, a unit-test suite added in this pass, and plain HTTP requests against a local production build. **No browser was used.** `AGENTS.md` bans headless Chrome and Playwright, and the approved tool (Obscura) is not installed on this machine. So there are no screenshots, no console-error capture and no network-failure capture. See "Not verified".

Feature status below follows [FEATURES.md](../FEATURES.md). "Implemented" means verified there, "Prototype" means working but under test, "Simulated" means mock behaviour.

## Findings

| # | Issue | Where | Reproduce | Severity | Fix | Status |
|---|---|---|---|---|---|---|
| 1 | Hero headline "Your voice is the new ledger" frames a narrow bookkeeping tool | `components/landing/Hero.tsx`, `lib/dict/en.ts` | Open `/` | Medium | New headline "Run your business. Just speak." with supporting copy limited to verified features | Fixed |
| 2 | Landing promised grocery and khaata, dashboard opened a handloom shop | `lib/merchant.ts` fixtures, landing mock | Open `/`, then `/dashboard?demo=1` | High (trust) | One fictional kirana store (`lib/sample.ts`) shared by the hero, the landing demo, the product panels and the dashboard | Fixed |
| 3 | "60 total pieces on shelf" added 34 pieces and 26 metres | `Dashboard.tsx` `totalPieces`, `dash.ts` `s1n` | Open sample dashboard | High (data integrity) | `lib/inventory.ts` groups quantity by unit and never merges units; stock value is price x quantity per item. unit tests | Fixed |
| 4 | "Request a walkthrough" linked to `#features`, not a walkthrough | `Hero.tsx` | Click the secondary hero CTA | Medium | Removed. Hero CTAs are "Try live demo" (`#demo`) and "See how it works" (`#how`). Test: every in-page `href` resolves to an element id | Fixed |
| 5 | Khaata advertised, no khaata anywhere on the web dashboard | landing vs `Dashboard.tsx` | Compare `/` and `/dashboard` | High | Read-only Khaata tab backed by a live `ledger` listener (live) or sample ledger (demo). Marked as still being tested, since Android khaata is a prototype (VF-14). Web does not write the ledger | Fixed (read-only) |
| 6 | Invented numbers: widgets "₹1,240" and "128", a random bar chart, three "stats" | `Hero.tsx`, `Features.tsx` | Open `/` | Medium | Widgets now derive from the sample data; decorative chart and stats removed | Fixed |
| 7 | Fake email `sample@vyaparflow.local` shown as the visitor's account | `Dashboard.tsx` sidebar | Open sample dashboard | Low | Removed. A persistent "Sample data" banner replaces it | Fixed |
| 8 | "Voice speed check" sat in the merchant sidebar | `Dashboard.tsx` | Open sample dashboard | Low | Moved to Shop settings > Developer and demo tools, labelled as a simulation | Fixed |
| 9 | "Phone voice input" was ambiguous (browser mic? pairing? simulation?) | `Dashboard.tsx` | Click it | Medium | Renamed "Add by voice". Live: explains capture happens in the Android app signed in with the same account. Sample: labelled simulation | Fixed |
| 10 | `--muted` (#8b857a) and `--on-dark-dim` (#8f7771) failed WCAG AA (4.11:1 and 3.88:1) | `globals.css` | Contrast test | Medium | Darkened/lightened the tokens. New test reads the real stylesheet and asserts 17 pairs at 4.5:1 | Fixed |
| 11 | Stock +/- wrote an absolute number from a possibly stale local copy, so a simultaneous phone sale could be overwritten | `lib/merchant.ts` `setStock` | Change stock on phone and web together | High (data integrity) | `adjustStock` uses Firestore `increment` | Fixed |
| 12 | Delete had no confirmation | `Dashboard.tsx` | Click the bin | High | Confirmation dialog, plus an Undo action in the toast | Fixed |
| 13 | "Card text copied" shown even if the clipboard write failed | `Dashboard.tsx` `share` | Block clipboard permission | Low | Success message only on success; a failure message otherwise | Fixed |
| 14 | Item form: integer-only price (no paise), no duplicate check, free-text unit, no per-field errors | `ItemForm` | Add an item priced 45.50 | Medium | Rupee and paise validation, whole-number stock with a clear message, duplicate-name check, unit select, per-product low-stock threshold (matches Android `lowStockThreshold`), errors tied to fields with `aria-describedby` | Fixed |
| 15 | `undefined` fields would make Firestore writes throw once optional fields were added | `lib/merchant.ts` | n/a | Medium | `clean()` strips them | Fixed |
| 16 | Sync status had no offline state or last-synced time | `useMerchant` | Go offline | Medium | Added `offline` (browser online/offline events) and a last-synced time | Fixed |
| 17 | Language menu not operable by keyboard; mobile menu did not trap focus or restore it | `Nav.tsx` | Tab through | Medium | Arrow/Home/End/Escape and focus return in the language menu; focus trap and restore in the mobile menu; modals in the dashboard trap focus too | Fixed |
| 18 | Login gave no explanation and one generic error | `Login.tsx` | Open `/login` | Medium | Explains what signing in does and why the same Google account matters; offers the no-account demo; separate messages for cancelled, blocked pop-up, offline, unauthorised domain and generic failure | Fixed |
| 19 | Row-by-row stagger animation on every filter change | `Dashboard.tsx` | Change a filter | Low | Removed | Fixed |
| 20 | Inventory was a div grid with no table semantics and no sorting | `Dashboard.tsx` | Screen reader | Medium | Semantic `<table>`, sortable columns with `aria-sort`, result count, search over name, category and aliases, cards below 760px width | Fixed |
| 21 | Navigation lacked structure | `Nav.tsx` | Open `/` | Low | Centre links with an active-section indicator, "Log in" and "Try live demo" on the right | Fixed |
| 22 | No way to try the product from the landing page | `/` | Open `/` | High | New interactive demo section (see below) | Fixed |

## What the landing demo is

A browser-only **simulation**. `lib/demo/parse.ts` matches commands with rules; it is not an AI model and sends nothing to a server. It understands four actions (add or restock an item, add to a customer's khaata, list low stock, change a price) in all five languages, shows an editable draft with before/after values, and changes state only after the visitor confirms. Ambiguous product names ask which one is meant. The microphone (browser speech recognition, where available) starts only when the visitor presses Speak, and text input always works. Tests check that each language's four suggested commands parse to the four actions.

## Open items

| # | Issue | Owner | Severity | Notes |
|---|---|---|---|---|
| A | **Deployed Firestore rules do no validation.** `firebase.json` deploys the root `firestore.rules`, which allows any write by the owner. The strict schema rules live only in `android/firestore.rules`. The web's client-side checks are the only guard | Varad | High | Decide which file is authoritative and deploy the strict one, or merge them |
| B | Stock is whole numbers only because the strict rules require `stockQty is int`. Fractions (2.5 kg) need a smaller unit | Varad / product | Medium | The form says so; a schema change is a contract decision |
| C | Web writes products directly to Firestore, outside the `PUT /v1/profile` contract (existing finding) | Varad | Medium | Unchanged |
| D | Firestore web SDK uses its default memory cache, so changes made offline are lost on reload | Shreyesh | Medium | The UI says "Offline, showing saved data" and does not claim offline editing |
| E | No stock-adjustment audit history | Product | Medium | Not in the data model (VF-21) |
| F | Stepper decrement can still go below zero if the local copy is stale and the strict rules are not deployed | Varad | Low | Tied to item A |
| G | Product share is "copy text". The shareable catalog card is backlog (VF-11) | Product | Low | Not advertised as a card |
| H | Orders, billing and insights have no web screens | Product | n/a | Not built and not advertised. The landing page lists them under "Planned, not live" |
| I | Dead CSS and dictionary keys remain (`.features`, `.feat`, `.stats`, old `dash.ts` metric strings) | Shreyesh | Low | Safe to prune after a visual check |

## Not verified

- **Any browser behaviour.** No screenshots at desktop or mobile widths, no console or network capture, no real microphone test, no keyboard walkthrough. Needs Obscura or a manual pass.
- **Visual design.** The brand palette is kept. Semantic tokens were added for new components and two failing tokens were corrected, but there was no palette change, no font change (Inter Tight remains) and no before/after screenshots, so a broader visual overhaul was not attempted blind.
- **Hero animation sequence.** The existing phone mock is unchanged. The interactive demo carries the cause-and-effect story instead.
- **Translations.** Hindi and Hinglish were written carefully; **Marathi and Tamil need review by native speakers** before launch. Tests check structure, placeholders and scripts, not idiom.
- **Live Firebase.** Listeners, the ledger read and `increment` writes follow the existing patterns but were not run against the real project.

## Evidence

- `npm test`: 95 tests across inventory maths, khaata balances, the command parser, demo state, translation integrity and contrast.
- `npx tsc --noEmit` and `npm run build`: clean.
- HTTP check on a local production build: old headline and "Request a walkthrough" absent; all in-page anchors resolve to elements; document title is localised; `/`, `/login`, `/dashboard` and `/dashboard?demo=1` return 200.
