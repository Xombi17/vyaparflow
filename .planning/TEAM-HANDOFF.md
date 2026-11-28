# VyaparFlow team handoff

**Updated 28 November 2026 IST.** The local monorepo baseline is ready. Frontend research and a fixture-only prototype can start, and reviewed ZIP changes can be imported into `frontend/` from the shared baseline.

## Current assignments

| Owner | Assignment | Status | Handoff evidence |
| --- | --- | --- | --- |
| Varad | MONO-01 · Establish and review the local monorepo baseline | Local baseline complete | Root Git tracks ordinary `android/`, `frontend/`, and `backend/` directories. Record the baseline commit and how to run each available project. |
| Shreyesh (Shresh) | WEB-01 · Own the entire Next.js frontend | Reference research and prototype can start | References and rationale, reviewed Next.js import on a frontend branch, build result, mobile and laptop screenshots, and a screen recording or screenshots of dashboard states. |
| Varad | AUTH-01 / API-01 · Android build, FastAPI, and shared identity | Parallel with fixture design | Firebase project and named database wiring, Android APK sign-in, frontend contract, and staging API details through the team's private channel. |
| Tanmay | SYNC-01 / DEMO-01 · Physical-device and release QA | Proposed, pending assignment | Repeatable phone-to-laptop test, account-isolation result, and demo evidence. |

Varad owns Firebase provisioning, rules, Android signing, FastAPI, and the integration release. Shreyesh owns frontend delivery and can use his cloud access to help set up the frontend preview after the baseline. Coordinate project and deployment configuration with Varad. Share configuration through the team's existing private channel and grant only the access needed for the task.

## First local monorepo baseline

1. Record the current Android revision and inventory tracked, modified, untracked, and ignored files. Preserve the original Android checkout, its Git history, and local work. Use a separate local staging checkout for the submission so the original stays available for recovery.
2. Initialize one root Git repository. Import the reviewed Android source under `android/` without a nested Git directory. Bring root planning and agent instructions into the new repository and create `frontend/` and `backend/` with tracked entry points. Keep environment files, keys, raw media, and local tool settings outside the import unless explicitly reviewed for inclusion.
3. Adjust Android-relative paths and commands in CI and docs. Verify the imported tree and record the baseline commit before Shreyesh merges a ZIP. The old Android checkout remains the source archive.
4. Confirm Round 2 reuse and submission rules, review files and history planned for publication, then create the public remote when authorized. Shreyesh starts the tracked frontend on `codex/shreyesh-frontend` from the shared baseline. Varad handles Android and backend on separate branches as practical.

## Shreyesh's first task

1. Collect three to five references covering voice-product landing pages, merchant onboarding, and inventory dashboards. Record the source and a specific design idea to borrow from each. Use original layouts and approved media.
2. In Google AI Studio Web Build mode, ask for **Next.js App Router and TypeScript**. Build a public homepage, a fixture-only Google sign-in screen, first-shop setup, and a laptop-first dashboard with catalog, price, stock, and sync states. Use fixtures for a fictional handloom shop. Allow visitors to view the sample without a real account during prototype review.
3. Export the ZIP to a temporary folder. Inspect `package.json`, scripts, and route structure. If it is React/Vite or includes a generated Node server, port the UI and assets into the monorepo's Next.js frontend. Next.js is the repository requirement. AI Studio defaults to React.
4. Import only relevant code and assets into `frontend/`. Keep provider configuration, generated backend code, rules, environment values, and local ZIP files out of the import. Run the frontend's lockfile-based install and production build. Review at laptop and phone widths.
5. Wire approved shared Firebase in the monorepo once Varad supplies the environment values privately. Review against account isolation and live sync with Varad or Tanmay before merging.

### Prompt to paste into AI Studio

> You are helping Shreyesh build the VyaparFlow frontend. The website is the public introduction and the merchant's laptop workspace. Android is the tap-to-talk tool used in the shop. Build the frontend in Next.js App Router with TypeScript. Create a landing page with approved media placeholders, a mock Google sign-in screen, a first-shop form, and a responsive dashboard for a fictional handloom merchant. Show item name, price in INR, stock, and synced, pending, loading, empty, and reconnecting states. Use static fictional fixtures and simulate catalog updates in the preview. Keep the UI easy to export as reusable components. Do not enable or provision Firebase, Firestore, Google sign-in, a Node backend, or any cloud services. Do not request credentials. The real authentication and data integration will happen in the shared monorepo.

If AI Studio offers an **Enable Firebase** card, leave it unapproved and continue with mock interactions. Use the prompt's simulated sign-in state in the preview. [Google AI Studio web defaults and ZIP export](https://aistudio.google.com/docs/aistudio-build-mode) · [Firebase provisioning in AI Studio](https://firebase.google.com/docs/ai-assistance/ai-studio-integration)

## Integration agreement

- Next.js routes are `/`, `/login`, and `/dashboard`. The landing page introduces the capture-to-dashboard workflow and shows what is actually available in the demo.
- Firebase Auth is the shared identity. The browser and Android use the same project and named Firestore database. The browser subscribes to the signed-in merchant's profile and bounded catalog. Sign-out or account change clears the prior data.
- FastAPI verifies Firebase ID tokens, handles `PUT /v1/profile`, and provides authenticated services and an overview endpoint. The frontend can work from fixtures until the profile contract and shared Firebase environment are available. FastAPI speech integration does not block frontend visual work.
- Use `shopName` and `onboardingCompleted` for the shop fixture. Use `id` for the Firestore document ID and `nameEnglish`, `nameRegional`, `priceInr`, and `stockQty` for product fixtures. Price is a number in rupees and stock is an integer. The shop form submits `shopName`, `ownerName`, `city`, and `preferredDialect` to the profile endpoint after auth is wired.
- The integration checkpoint is web setup → same shop on Android → confirmed spoken product → automatic new row on the open laptop dashboard → web shop-name edit visible on Android. Verify a second account is isolated. See [SYNC-01](REQUIREMENTS.md) and the [minimum implementation contract](ROADMAP.md#minimum-implementation-contract).

## Keep this handoff current

Use the [feature catalog](../FEATURES.md) for feature scope and implementation status. Refer to the feature ID in handoff notes when it helps the next person find the acceptance check.

Update the assignment table whenever the next action, owner, dependency, or status changes. Add a dated note below for a meaningful handoff with the branch or commit, what was verified, what remains, and the next owner. Link the affected contract if it changed.

- **28 November 2026 IST** · Initial handoff recorded. Shreyesh owns the frontend. Varad owns Android, backend, authentication, and the repository baseline. Tanmay's QA role is proposed. Next handoff is the local baseline commit.
- **28 November 2026 IST** · Added the shared feature catalog and agent entry files. New sessions should check the working revision, then use this handoff for current assignments.
- **28 November 2026 IST** · Created a separate monorepo on `main`. Android source came from `9f64270`. Varad owns Android build recovery and FastAPI. Shreyesh can branch from this baseline for the fixture-only UI and reviewed ZIP import.
- **28 November 2026 IST** · WEB-01 / VF-01: scaffolded `frontend/` (Next.js App Router, TypeScript, GSAP) on `codex/shreyesh-frontend` from `d8cb888`, uncommitted. The landing page is built with a phone-in-hand voice demo and five languages (English, Hindi, Hinglish, Marathi, Tamil). `/login` and `/dashboard` are placeholders. `npm run build` passes and all routes return 200. Not yet verified in a browser at laptop or phone width because Obscura isn't installed locally. Next owner: Shreyesh for visual QA and screenshots, then the fixture dashboard.
- **28 November 2026 IST** · WEB-01: landing page reworked (hero phone, pinned how-it-works story, merged about text). `/dashboard` is a fixture-only catalog (search, filters, stock steppers, add/edit/delete, simulated voice input, shop details) in five languages. `/login` is still a placeholder. Build passes; no browser QA yet. Next owner: Shreyesh for QA, then login and first-shop setup.

- **28 November 2026 IST** · VF-25: added `mobile/` (Expo, TypeScript) as the iOS beta, branch `shreysh` from `39e86d2`, uncommitted. New scope outside the original assignments, so Varad should confirm ownership. Verified `tsc` and `expo export --platform ios`; parser spot-checked with sample phrases. Not run on a device. Blockers: Apple Developer account and EAS signing for TestFlight, shared Firebase config for sign-in and sync, and a speech-recognition module for the mic. Next owner: Varad for the Firebase config and the TestFlight decision; Shreyesh or Tanmay for iPhone QA.
- **29 November 2026 IST** · VF-25 follow-up: `mobile/` now has Google sign-in, Firestore sync on the Android paths and field allow-lists, microphone and wake word, camera capture, bill scanner, UPI QR, and invoice PDFs. Env names are in `mobile/.env.example`. Verified `tsc` and the iOS bundle only. **For Varad:** supply the Firebase config values, create an iOS OAuth client for `com.vyaparflow.app`, add the iOS app to the project, and decide App Check for iOS (Firestore enforcement would block it). Android's keys are not in the repo, so sign-in and sync are untested. Voice, camera, and wake word need a dev or TestFlight build, not Expo Go.
- **29 November 2026 IST** · Handoff for push to `shreysh` (base `39e86d2`; `origin/main` has since moved to `6e6dd9a` and is not merged). **Contents:** `mobile/` iOS beta (VF-25) plus FEATURES.md and this file. **Checks:** `tsc --noEmit` clean; `expo export --platform ios` bundles; voice and bill parsers spot-checked in Node. **Not verified:** any run on an iPhone or simulator; Google sign-in, Firestore sync, Gemini (no keys in repo); voice, camera and wake word (need a dev or TestFlight build). **Frontend (Shreyesh):** Lenis-style smooth scrolling and fit-to-screen layout fixes for laptops are requested but not yet in this push. **Next action, Varad:** share Firebase env values, create an iOS OAuth client for `com.vyaparflow.app`, add the iOS app to the project, decide iOS App Check and the TestFlight account. **Then:** Shreyesh or Tanmay for iPhone QA using `mobile/README.md`.

## WEB-01 frontend → backend findings (28 November 2026 IST)

**Branch** `codex/shreyesh-frontend` from `d8cb888`, uncommitted. **Built:** landing page, login (Google via Firebase Auth), `/dashboard` with Firestore snapshot listeners on `users/{uid}` and a 50-row `products` query ordered by `createdAt desc`. `lib/api.ts` implements `GET /healthz`, `GET /v1/overview` and `PUT /v1/profile` with a bearer ID token. With no `NEXT_PUBLIC_FIREBASE_*` values the site runs on the labeled fictional sample shop. See `frontend/.env.example`.

**Verified:** `tsc` and `next build` pass. Static routes return 200. Sample mode logic is exercised only by build, not in a browser. **Not verified:** anything live. `backend/` contains only a README (no FastAPI yet), and no Firebase web config has been supplied. Sign-in, listeners, writes and the profile call are written against the contract and `android/firestore.rules` but untested end to end.

**For Varad (backend, rules, config):**
1. **API missing.** `GET /healthz`, `GET /v1/overview`, `PUT /v1/profile` do not exist. The client sends `PUT {shopName, ownerName, city, preferredDialect}` and expects 2xx on success, 401 on a bad token, and FastAPI's default 422 `{detail:[{loc:[..., "city"], msg}]}` (field errors are mapped from `loc`). Please confirm the success response shape.
2. **Dialect values.** Rules accept only `hi-IN`, `mr-IN`, `ta-IN`, `en-IN`. Hinglish has no value, so the web maps Hinglish to `hi-IN` and the form offers four locales. Confirm that is acceptable or add a value.
3. **Web product writes are outside the contract.** The contract defines only `PUT /v1/profile`. The web currently writes products straight to Firestore: stock and edit updates (allowed by the rules) and creates with defaults (`skuCode` `WEB-<id>`, `hsnCode` `9999`, `gstRatePercent` 5, SEO text copied from the name, `variants` empty, ONDC and WhatsApp publish off, client-generated doc ID so retries don't duplicate). Decide whether to keep direct writes or add `POST/PATCH /v1/products` so the server owns HSN/GST defaults. Android defaults publish flags to true; the web uses false.
4. **`nameRegional` is required by the rules (size ≥ 1).** The web falls back to the English name when blank.
5. **Categories and units are free text** (`category`, `unit` such as `piece`). The web builds filter chips from the categories present, and treats `stockQty <= 4` as low stock. That threshold is a frontend choice, not in the schema. The "added by voice / edited on web" labels exist only in the sample shop because products carry no source field.
6. **Overview vs snapshots.** `api.overview()` exists but the dashboard relies on snapshots, as the contract says. If overview should prime first paint, tell me.
7. **CORS and origins.** The API needs the exact web origins (`http://localhost:3000` plus the deployed URL).
8. **App Check.** Android has `AppCheckSetup.kt`. If Firestore enforcement is on, the web needs an App Check provider (reCAPTCHA) or enforcement must be off for web. Not set up.
9. **Database.** Frontend defaults to `vyaparflow-demo` (from `android/firebase.json` and the Android resource). Keep `FIRESTORE_DATABASE_ID` equal.
10. **Profile bootstrap.** Rules also let the client create or update `users/{uid}` directly. The contract wants FastAPI to own the web write and Android to create only if absent. Confirm Android will not overwrite a web-created profile.
11. **Two-account isolation** is untested from the web side. The frontend clears items, profile and filters on account change and sign-out.

**Next owner:** Varad for items 1–3 and 7–10. Shreyesh for browser QA and screenshots, then a live run once the web config and API exist.
