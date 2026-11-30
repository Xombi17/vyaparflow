# Phase 6 release evidence

Checked 30 November 2026, 16:47 UTC / 22:17 IST. Release owner: Varad. Web review: Shreyesh. This is not release approval.

## Candidate and portal — SUB-01

- Audit candidate: [`f0c8ae966f492aaf4999c361dd43be77e1ba8891`](https://github.com/Xombi17/vyaparflow/tree/f0c8ae966f492aaf4999c361dd43be77e1ba8891). Public `main`, the fetched remote, and an unauthenticated HTTPS clone agreed. Local landing edits are excluded. A code/config change requires a new SHA and renewed affected checks. Final freeze approval remains pending.
- The [public event page](https://hackos.scaler.com/wispr/), checked 30 November, lists 30 November for Round 2 submissions. [Phase 1](../01-confirm-eligibility/01-01-SUMMARY.md) records 23:59:59 IST and a fresh-project eligibility determination. **BLOCKED:** Varad must confirm the current participant portal's problem statement, exact time and timezone, rubric, eligibility/reuse/AI rules, required formats and links, video length/access, APK requirement, and Wispr Flow evidence. Public and historical information does not verify these fields.

## Clone, CI, and deployments

| Check | Result |
| --- | --- |
| Frontend clean clone | `npm ci --offline`; `npm test`: 111 passed in 8 suites. Fresh `npm run lint` initially failed with `TS2307: Cannot find module '@/public/landing/kirana-shopkeeper.webp' or its corresponding type declarations.` After `npm run build` generated Next.js declarations, build, `tsc --noEmit`, and `npm run lint` all passed. |
| Backend clean clone | `python -m pytest -q` using the existing local dependency environment: 34 passed. |
| Android clean clone | JDK 17, NDK `27.2.12479018`, `./scripts/provision_cactus_shruti.sh` passed. Without team Firebase config, `./gradlew :app:assembleDebug :app:testDebugUnitTest --no-daemon` failed with `Unresolved reference 'default_web_client_id'` at `android/app/src/main/java/com/example/auth/GoogleAuthHelper.kt:63` and `:110`. Rerun with the team's local Firebase client config and an ephemeral signer: build passed and 32/32 unit tests passed in 4 suites. The local APK is not the CI artifact. |
| Exact-SHA CI | [Run 46463548247](https://github.com/Xombi17/vyaparflow/actions/runs/46463548247) passed all five jobs, including Android build/tests/APK upload and both deployments. |
| Hosted web | [CI deployment job](https://github.com/Xombi17/vyaparflow/actions/runs/46463548247/job/142006803578) shows `vyaparflow-frontend-o7yj55p03-varadaj47-gmailcoms-projects.vercel.app` aliased to `https://vyaparflow-frontend.vercel.app`, HTTP 200. Obscura opened the public landing and `/#demo`. |
| Hosted API | [CI deployment job](https://github.com/Xombi17/vyaparflow/actions/runs/46463548247/job/142006221013) shows `vyaparflow-240a1ewik-varadaj47-gmailcoms-projects.vercel.app` aliased to `https://vyaparflow-api.vercel.app`, HTTP 200. Obscura saw `/healthz` return `status: ok`, version `0.1.0`. |

`vercel inspect --json` independently matched the production aliases to the exact deployment URLs in CI: frontend `dpl_HGXNLMPypg5Q9yXFzzvYXQGybEXu`, API `dpl_2nVAyRhMMEe3q4hzDZjdk7iHQMLs`, both READY. Vercel did not return a commit SHA; source provenance comes from the exact-SHA CI checkout and deploy logs. Browser health is not proof of authenticated cloud behavior.

## APK and privacy — PRIV-01

- [CI artifact 15399552811](https://github.com/Xombi17/vyaparflow/actions/runs/46463548247/artifacts/15399552811) records the full candidate SHA. Raw `app-debug.apk` was byte-identical to the `v-latest` asset at check time. Raw SHA-256: `c0a7abfcd8dfa616379bc408494b6ba456ae3e4c8f975e054893aa220b4b175d`. `aapt` identified `com.aistudio.vyaparflow.krmxvp`, `1.0.77` / `1081`; `apksigner verify --print-certs` passed, certificate SHA-256 `ab12877afbd0f411c649b603143c8654a856b073f21d4403d092aca3f8e97fe1`. APK includes the ARM64 Cactus runtime. This is a debug build, not a merchant release.
- **BLOCKED for judge APK distribution:** `android/app/src/main/java/com/example/firebase/AppCheckSetup.kt:26–46` embeds a shared debug fallback and logs it. The candidate DEX contains the fallback. Registration and enforcement were not checked. Varad must check registration privately, revoke if registered, remove the fallback/logging through the Android workflow and re-test any replacement. Omit the APK if the portal allows. Do not treat current public availability as clearance.
- **Wrong link:** The hosted `Get Android app` link points to `/releases/latest`, which resolved to `v1.0.0-beta.5`. `v-latest` is mutable and its tag resolves to `56cd927ac519bdcde2735576da378fb446c04ef8`; neither is an immutable reference to the candidate. Do not use either as candidate submission provenance.
- Scoped privacy review: inventory of 404 tracked entries; targeted string-pattern checks on 282 candidate text blobs, 774 text blobs across 99 fetched public branch/tag commits, and 228 APK DEX/resource/asset entries. Confirmed the App Check finding and Firebase client-key-format strings (source: `mobile/GoogleService-Info.plist`). A DEX private-key delimiter had no complete PEM block. No other checked private-key, service-account, or provider-token patterns matched. These checks do not clear all binary/history or real merchant data; privacy sign-off remains blocked. No findings containing secret values were retained in this evidence.

## Walkthrough and artifacts — DEMO-01

- Obscura verified the hosted **fictional simulator**: sugar stayed at 38 kg during the draft, reached 58 kg after Confirm, and showed `Dashboard updated`. No live Firebase write, voice capture, payment settlement, ONDC order, or loan was tested. Android tests exercise signed-in simulation/deep-link gating and unchanged order and ledger counts using a fake repository; they do not assert unchanged stock. API tenant isolation tests passed. Neither substitutes for physical two-account checks.
- The candidate tracks a seven-page deck at `submission/idea-deck/VyaparFlow.pdf` and a byte-identical web copy at `frontend/public/VyaparFlow-Idea-Deck.pdf`. SHA-256 `f81d3539c0ec7a40b08e81459fde64c79d96a91c34d8587dc8a24992e176ab18`. Portal format and judge access still need checking.
- **BLOCKED:** Candidate install verified on the team test phone; see [device evidence](06-DEVICE-EVIDENCE.md). Sign-in, sync, account isolation, cold airplane-mode speech, recording and fallback remain unverified. No submission or receipt.

Acceptance: [SUB-01, PRIV-01, DEMO-01](../../REQUIREMENTS.md) in `.planning/REQUIREMENTS.md`.
