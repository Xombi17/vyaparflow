# 09-06 · Fixture verification blocker checkpoint

**Status: blocked; walkthrough incomplete.** Private packaging and installation are verified; product behavior is not.

## Checkpoint identity

- Previous checkpoint result: `4b8ccc146248bb72b5f471deac5b061e3fc76b0f`.
- This documentation update is intended for guarded branch `codex/phase-09-fixture-apk` after packaging commit `f419b4f46333405fa76260132a719285e7aea1f4`, not the docs branch, to avoid Vercel Git Integration deployments. Its result SHA remains pending.
- Android product source remains `478c541c185c0a29dde1fbaf3c944789a16b09cb` (`codex/phase-09-wave-3`). Packaging changed the workflow and two branch-specific Vercel no-deploy configurations, not Android product source.
- Sol orchestrated and reviews; Sonnet performed packaging and documentation; Haiku performed tooling and device checks.

## CI and installation evidence

[GitHub Actions run 48962180272](https://github.com/Xombi17/vyaparflow/actions/runs/48962180272) passed Android JDK 17 `:app:assembleDebug` and `:app:testDebugUnitTest`, 46 backend tests, 114 frontend tests and the frontend build. Actions deploy jobs were skipped; no Vercel deployment checks were posted for the packaging SHA. Private artifact `16611109092` has one-day retention.

Private package delivery and use of one USB test phone were authorized. Version 1094 / 1.0.90 was freshly installed. `apksigner` reported a valid APK Signature Scheme v2; signer SHA-256 `ab12877afbd0f411c649b603143c8654a856b073f21d4403d092aca3f8e97fe1`. APK SHA-256 `a4cdfa45c31e09a4aa027bd6e159fd60428820c8711a383dc1288d01ba7f5693` matched the installed base APK byte hash. The APK includes the SDK App Check debug registrar; inspection found no custom debug-token identifier. Runtime App Check configuration remains unverified.

The app launch was requested successfully on the authorized phone; UI was not observed. No permission grants, taps, screenshots or logs were taken. Execution stopped for Varad to enter a fictional account.

## Product and release gates

| Gate | Status and evidence |
| --- | --- |
| Fixture setup | **Blocked.** Varad must sign in with an authorized fictional fixture account and identify one existing SKU at stock 4 on the existing named database. A second authorized fictional account is needed. |
| Photo, source line and review | **Not observed.** No photo/source line, manual-entry label, unknown SKU, stale review or ambiguous-quantity behavior was exercised. |
| Stock confirmation and replay | **Not observed.** No 4 → 16 confirmation, repeated tap/retry, or unresolved-outcome check was performed. Do not write to real accounts. |
| Account isolation | **Not observed.** Record direct owner-scope denial separately from relay denial. |
| Audio and live Gnani | **Not observed.** No approved HTTPS preview was supplied; live Gnani also requires a server-side fixture-account allowlist and provider credentials. |
| Manual fallback | **Planned, not verified.** Manual correction and device readback have not been observed. |
| Adaption | **Blocked; baseline frozen.** A genuine authorized screened export is unavailable. |
| Merge, APK release and submission | **Not done.** These remain separate approval gates. Webwiz eligibility, both Cyberwave steps and the signed-in Devfolio cutoff remain unverified. |

## Next action

Varad signs in and identifies the fictional fixture SKU; arrange the second authorized fictional account. Verify the walkthrough and record actual outcomes. Sol reviews evidence before requesting merge. Keep account/device identifiers, private configuration and secrets out of the repository.
