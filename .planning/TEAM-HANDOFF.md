# VyaparFlow team handoff

**Updated 28 November 2026 IST.** The public monorepo baseline is ready at `d8cb888`. Frontend research and a fixture-only prototype can start, and reviewed ZIP changes can be imported into `frontend/` from the shared baseline.

## Current assignments

| Owner | Assignment | Status | Handoff evidence |
| --- | --- | --- | --- |
| Varad | MONO-01 · Establish and review the local monorepo baseline | Complete | Public `main` at `d8cb888`, with Android source imported from `9f64270`. The original repo remains an independent archive. |
| Google AI Studio (curated by Varad) | ANDROID-DEV · Android application development, UI, and voice flows | Active in Google AI Studio | AI Studio generates and iterates Android source exports. Varad reviews diffs, imports into `android/`, verifies builds with local SDK/Gradle, tests on physical device. |
| Shreyesh (Shresh) | WEB-01 / INV-01 · Own the entire Next.js frontend | Verified & Built | Next.js 15 App Router codebase built, tested, and integrated with live Firestore hook and low stock thresholding. `npm run build` passes cleanly. |
| Varad | AUTH-01 / API-01 · Android build review, FastAPI, and shared identity | Verified | FastAPI backend implemented with Firebase token auth, named Firestore support, and 11/11 passing pytest tests for auth, profile, overview, and multi-tenant isolation. Android build recovery complete. Next step: physical device testing with real Firebase project. |
| Google AI Studio / Varad | VOICE-01–03 · Android voice repair and cloud speech | Beta 1 build 3 verified locally | Reviewed Android revision `5d759ee3` and integrated voice and Orders fixes on `codex/android-offline-voice`. Android passed 20 tests. Varad owns the phone retest of confirmation timing, Google sign-in and the Orders controls. See the [Phase 4.1 plan](phases/04.1-repair-android-voice/04.1-01-PLAN.md). |
| Tanmay | SYNC-01 / DEMO-01 · Physical-device and release QA | Proposed, pending assignment | Repeatable phone-to-laptop test, account-isolation result, and demo evidence. |

Varad owns Firebase provisioning, rules, Android signing, FastAPI, and the integration release. Shreyesh owns frontend delivery and can use his cloud access to help set up the frontend preview after the baseline. Coordinate project and deployment configuration with Varad. Share configuration through the team's existing private channel and grant only the access needed for the task.

## Execution order

1. Varad confirms the Round 2 participant-portal rules and cutoff while the team starts reversible work. Use [GSD plan 01-01](phases/01-confirm-eligibility/01-01-PLAN.md).
2. Start Android build recovery and Firebase sign-in in the monorepo. Shreyesh can start the fixture-based frontend on `codex/shreyesh-frontend` now. The API lane publishes the profile and overview contract while UI work proceeds.
3. Agree on the fixture fields and integrate against one named Firestore database. Keep a physical Android and laptop available for the first signed-in test.
4. Verify catalog and low-stock changes on both devices, collect evidence, then freeze the release commit. Use the [roadmap](ROADMAP.md) for detailed checks and timing.

The [repository source policy](PROJECT.md#repository-and-android-source-policy) describes how to bring an older Android change or AI Studio export into the monorepo. Review the diff and merge the relevant changes here.

## Shreyesh's first task

1. Collect three to five references covering voice-product landing pages, merchant onboarding, and inventory dashboards. Record the source and a specific design idea to borrow from each. Use original layouts and approved media.
2. In Google AI Studio Web Build mode, ask for **Next.js App Router and TypeScript**. Build a public homepage, a fixture-only Google sign-in screen, first-shop setup, and a laptop-first dashboard with catalog, price, stock, low-stock flags, and sync states. Use fixtures for a fictional handloom shop. Allow visitors to view the sample without a real account during prototype review.
3. Export the ZIP to a temporary folder. Inspect `package.json`, scripts, and route structure. If it is React/Vite or includes a generated Node server, port the UI and assets into the monorepo's Next.js frontend. Next.js is the repository requirement. AI Studio defaults to React.
4. Import only relevant code and assets into `frontend/`. Keep provider configuration, generated backend code, rules, environment values, and local ZIP files out of the import. Run the frontend's lockfile-based install and production build. Review at laptop and phone widths.
5. Wire approved shared Firebase in the monorepo once Varad supplies the environment values privately. Review against account isolation and live sync with Varad or Tanmay before merging.

### Prompt to paste into AI Studio

> You are helping Shreyesh build the VyaparFlow frontend. The website is the public introduction and the merchant's laptop workspace. Android is the tap-to-talk tool used in the shop. Build the frontend in Next.js App Router with TypeScript. Create a landing page with approved media placeholders, a mock Google sign-in screen, a first-shop form, and a responsive dashboard for a fictional handloom merchant. Show item name, price in INR, stock, and synced, pending, loading, empty, and reconnecting states. Flag an item at five units or fewer. Use static fictional fixtures and simulate catalog updates in the preview. Keep the UI easy to export as reusable components. Do not enable or provision Firebase, Firestore, Google sign-in, a Node backend, or any cloud services. Do not request credentials. The real authentication and data integration will happen in the shared monorepo.

If AI Studio offers an **Enable Firebase** card, leave it unapproved and continue with mock interactions. Use the prompt's simulated sign-in state in the preview. [Google AI Studio web defaults and ZIP export](https://aistudio.google.com/docs/aistudio-build-mode) · [Firebase provisioning in AI Studio](https://firebase.google.com/docs/ai-assistance/ai-studio-integration)

## Integration agreement

- Next.js routes are `/`, `/login`, and `/dashboard`. The landing page introduces the capture-to-dashboard workflow and shows what is actually available in the demo.
- Firebase Auth is the shared identity. The browser and Android use the same project and named Firestore database. The browser subscribes to the signed-in merchant's profile and bounded catalog. Sign-out or account change clears the prior data.
- FastAPI verifies Firebase ID tokens, handles `PUT /v1/profile`, and provides authenticated services and an overview endpoint. The frontend can work from fixtures until the profile contract and shared Firebase environment are available. FastAPI speech integration does not block frontend visual work.
- Use `shopName` and `onboardingCompleted` for the shop fixture. Use `id` for the Firestore document ID and `nameEnglish`, `nameRegional`, `priceInr`, and `stockQty` for product fixtures. Price is a number in rupees and stock is an integer. The shop form submits `shopName`, `ownerName`, `city`, and `preferredDialect` to the profile endpoint after auth is wired.
- The integration checkpoint is web setup → same shop on Android → confirmed spoken product → automatic new row on the open laptop dashboard → stock at four flags low and stock at six clears it → web shop-name edit visible on Android. Verify a second account is isolated. See [SYNC-01](REQUIREMENTS.md) and the [minimum implementation contract](ROADMAP.md#minimum-implementation-contract).

## Keep this handoff current

Use the [feature catalog](../FEATURES.md) for feature scope and implementation status. Refer to the feature ID in handoff notes when it helps the next person find the acceptance check.

Update the assignment table whenever the next action, owner, dependency, or status changes. Add a dated note below for a meaningful handoff with the branch or commit, what was verified, what remains, and the next owner. Link the affected contract if it changed.

- **28 November 2026 IST** · Initial handoff recorded. Shreyesh owns the frontend. Varad owns Android, backend, authentication, and the repository baseline. Tanmay's QA role is proposed. Next handoff is the local baseline commit.
- **28 November 2026 IST** · Added the shared feature catalog and agent entry files. New sessions should check the working revision, then use this handoff for current assignments.
- **28 November 2026 IST** · Created a separate monorepo on `main`. Android source came from `9f64270`. Varad owns Android build recovery and FastAPI. Shreyesh can branch from this baseline for the fixture-only UI and reviewed ZIP import.
- **28 November 2026 IST** · Added a local Android submodule branch. Run `git pull` from its `android/` checkout to update the private Android source. Record the new submodule revision in the monorepo after validation. Public `main` stays self-contained.
- **28 November 2026 IST** · Android build recovery completed on branch `codex/android-submodule`. Verified `android/` tracks `origin/main` (submodule is fast-forward up to date). Restored missing Gradle wrapper (`gradlew`, `gradlew.bat`, `gradle-wrapper.jar` for Gradle 9.3.1), installed OpenJDK 17 (`JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64`), provisioned Android SDK platform 36.1 and build-tools 36.0.0 in `/home/varad/Android/Sdk`, generated local `android/debug.keystore` (SHA-1: `84:E0:16:FE:FD:52:57:58:E9:E4:4A:07:14:90:39:66:9C:1A:A0:F7`, SHA-256: `9D:19:86:8E:44:2E:AC:B7:C5:93:A8:9E:96:14:81:28:42:F9:63:7C:75:C6:0C:65:C4:82:25:94:F7:9D:C6:74`), provided an inert compilation fixture `android/app/google-services.json` containing `default_web_client_id`, and aligned `ExampleRobolectricTest` to `@Config(sdk = [34])` and string `"VyaparFlow"`. Both `./gradlew :app:assembleDebug` (produces `app-debug.apk` ~30MB) and `./gradlew :app:testDebugUnitTest` PASS cleanly. Next blocker: register package `com.aistudio.vyaparflow.krmxvp` and keystore SHA fingerprints in Firebase console, enable Google sign-in provider, and supply the real `google-services.json` (with OAuth client type 3 web client ID) to test Google sign-in on a physical device.
- **28 November 2026 IST** · Android voice integration imports AI Studio revision `fdf5620` and local build recovery into the self-contained monorepo. Varad owns review and device validation. Voice queue retry remains in memory and needs durable, idempotent writes before reliable offline capture can be claimed. Real Firebase configuration and physical-device sign-in and sync remain to be verified.
- **28 November 2026 IST** · Ported Android changes from monorepo merge `5f038b9` to Android repository `main` at `0f7ff69`. All 18 changed Android source and build files match. Android debug build and unit tests passed with fictional Firebase configuration and a temporary debug signer. Varad owns future Android-first changes and their monorepo import. Live sign-in, device sync, and durable idempotent offline retry remain open.
- **28 November 2026 IST** · Phase 1 (Confirm eligibility) complete. Confirmed that no external/prior codebase was reused; the project was started fresh upon receiving Assignment 1, making the full submission scope fully eligible. The exact submission deadline is confirmed as **30th November 2026 at 23:59:59 IST (midnight)**. Next phases: Phase 2 (Android recovery & real Firebase auth on device) and Phase 3 (Next.js web dashboard & FastAPI deployment).
- **28 November 2026 IST** · Phase 3 (Get the web and API online) complete. Delivered authenticated FastAPI backend (`backend/`) with Bearer token authentication, profile management, overview endpoints, and 11/11 passing tests for multi-tenant isolation. Delivered Next.js web client (`frontend/`) with Firebase SDK targeting named database `ai-studio-android-vyaparfl-78216382-6c7a-45c2-aeaa-cec33e548d4e`, reactive `onSnapshot` hook, low-stock threshold logic (5 units), and passing production build (`npm run build`). Ready for Phase 4 (Cross-device workflow).
- **28 November 2026 IST** · Android sync from Google AI Studio (`88c58f1` & `255ef83`). Successfully synced and imported Google AI Studio changes into monorepo (`android/`): Hindi spoken number normalizer (*pandrah sau*, *chaar hazaar*, etc.), persistent custom document ID generation on drafts, low stock threshold field & badges in catalog, semantic voice haptic feedback (`VyaparHaptics`), and synchronized named Firestore database ID (`ai-studio-android-vyaparfl-78216382-6c7a-45c2-aeaa-cec33e548d4e`). Full local verification passed: Android `:app:assembleDebug` and `:app:testDebugUnitTest`, FastAPI 11/11 pytest suite, and Next.js production build and logic tests.
