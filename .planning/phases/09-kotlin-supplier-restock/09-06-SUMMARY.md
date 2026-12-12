# 09-06 · Fixture verification blocker checkpoint

**Status: fixture acceptance resumed; device test pending.** Plans 09-01–04 are integrated, 09-05 baseline fallback delivered, and 09-06 CI and private APK delivery completed. Varad confirmed the currently signed-in shop is fictional and authorized one 4→16 stock test. Use manual correction plus device readback; live Gnani is not a prerequisite and remains unverified. Identify and verify an existing SKU at 4 before any update. A second authorized fictional account remains needed. No Adaption experiment or sponsor claim without an authorized genuine screened export; no merge, APK release or submission.

## Checkpoint identity

- Previous checkpoint result: `9ca783f1b6c021144ec295ea6dd0b094a2a2088f`.
- Updated on guarded branch `codex/phase-09-fixture-apk` after packaging commit `f419b4f46333405fa76260132a719285e7aea1f4`, not the docs branch, to avoid Vercel Git Integration deployments.
- Android product source remains `478c541c185c0a29dde1fbaf3c944789a16b09cb` (`codex/phase-09-wave-3`). Packaging changed the workflow and two branch-specific Vercel no-deploy configurations, not Android product source.
- Sol orchestrated and reviews; Sonnet performed packaging and documentation; Haiku performed tooling and device checks.

## CI and installation evidence

[GitHub Actions run 48962180272](https://github.com/Xombi17/vyaparflow/actions/runs/48962180272) passed Android JDK 17 `:app:assembleDebug` and `:app:testDebugUnitTest`, 46 backend tests, 114 frontend tests and the frontend build. Actions deploy jobs were skipped; no Vercel deployment checks were posted for the packaging SHA. Private artifact `16611109092` has one-day retention.

Private package delivery and use of one USB test phone were authorized. Version 1094 / 1.0.90 was freshly installed. `apksigner` reported a valid APK Signature Scheme v2; signer SHA-256 `ab12877afbd0f411c649b603143c8654a856b073f21d4403d092aca3f8e97fe1`. APK SHA-256 `a4cdfa45c31e09a4aa027bd6e159fd60428820c8711a383dc1288d01ba7f5693` matched the installed base APK byte hash. The APK includes the SDK App Check debug registrar; inspection found no custom debug-token identifier. Runtime App Check configuration remains unverified.

Varad confirmed the signed-in shop is fictional and authorized one 4 → 16 stock update. Luna fixed the local Mobile MCP client to send newline-delimited JSON-RPC instead of Content-Length framing. MCP then reached the app on the authorized USB phone and opened the stock-only supplier sheet via `Scan Bill (ITC)`. The visible catalog had no SKU at stock 4. Varad authorized creating one disposable fictional SKU at 4 with external publishing off, then restocking only that SKU.

## Product and release gates

| Gate | Status and evidence |
| --- | --- |
| Fixture setup | **Authorized; blocked on starting stock.** No stock-4 SKU was visible. `New SKU` opened Catalog Studio; the device worker lost local MCP access before it could verify on-device draft mode and both publishing switches off. No SKU was created or reset. A second authorized fictional account is needed. |
| Photo, source line and review | **Partial.** Local Mobile MCP opened the stock-only supplier sheet via `Scan Bill (ITC)`. Photo, source line and review guards were not exercised. |
| Stock confirmation and replay | **Not run.** No qualifying starting SKU was observed. No confirmation, stock change, duplicate tap/retry or unresolved-outcome check. |
| Account isolation | **Not observed.** Record direct owner-scope denial separately from relay denial. |
| Audio and live Gnani | **Not observed.** No approved HTTPS preview was supplied; live Gnani also requires a server-side fixture-account allowlist and provider credentials. |
| Manual fallback | **Agreed, not verified.** Use manual correction and device readback; no outcome observed yet. |
| Adaption | **Blocked; baseline frozen.** A genuine authorized screened export is unavailable. |
| Merge, APK release and submission | **Not done.** These remain separate approval gates. Webwiz eligibility, both Cyberwave steps and the signed-in Devfolio cutoff remain unverified. |

## Next action

Prepare the one authorized disposable SKU with stock 4 and publishing off. Then complete the 4 → 16 walkthrough with manual correction and device readback. Arrange a second authorized fictional account for isolation checks. Sol reviews evidence before requesting merge. Keep account/device identifiers, private configuration and secrets out of the repository.
