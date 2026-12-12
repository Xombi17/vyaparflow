# Phase 09 context · Kotlin supplier restock

**State at handoff, 12 December 2026.** Claude takes the next orchestration session from `docs/phase-09-handoff`. Plans 09-01 through 09-04 are implemented and integrated on `codex/phase-09-wave-3` at `478c541c185c0a29dde1fbaf3c944789a16b09cb`. Android debug assembly and unit tests, 46 backend tests and frontend tests/build passed on that exact code. This handoff branch adds documentation over the tested revision. The planning baseline on `main` was `7f6cece5e0e8b84a404eeb873efe311921c059da`. [GitHub Actions](https://github.com/Xombi17/vyaparflow/actions/runs/48958080152)

[09-05](09-05-SUMMARY.md) records the frozen baseline fallback while authorized Adaption access and a genuine screened export are pending. [09-06](09-06-PLAN.md) is the next assignment when Varad asks to start. Physical-device, live stock 4 → 16, cross-user denial and real Gnani evidence remain pending. The code merge review follows fixture verification. Release and submission have separate approval gates.

## Locked decisions

- Improve the **existing VyaparFlow Android application** in Kotlin and reuse Compose, Firebase Auth, named Firestore, supplier-note capture and the current catalog. The existing Next.js dashboard can observe the same stock record. Its code and Firestore rules are outside this assignment.
- **Relay A.** Add bounded Firebase-authenticated Gnani speech operations to the existing FastAPI service and keep the existing Deepgram routes compatible. Keep credentials in the authorized preview’s server secret store. Prune is a stretch text operation considered only after the Gnani and restock path is verified. Avoid feature work for the other sponsors.
- Demo one fictional note against one existing SKU. Show the photo and source line, review missing or ambiguous values, accept a spoken Hinglish correction, read back the revised item and quantity, and require an explicit tap to confirm. Use one stock transaction and show stock **4 to 16** in Android. If the existing laptop viewer is available, show the same SKU updating there. Display **Manual line entry** both in the app and recording when OCR falls back.
- Leave financial posting, GST/ITC, new products, auto-listing, UPI, document or image retention, multi-line processing and production onboarding outside the phase. The stock guard covers a repeated tap/retry of the active draft. Persistent idempotency after an app reinstall or an independent rescan is a future decision.
- Adaption improves alias suggestions only. Freeze 25–30 difficult holdout cases and score the baseline before requesting augmentation. Generate Hindi and Hinglish variants from fictional train-only examples. Compare the same Kotlin matcher, candidates, normalization and abstention threshold with and without the reviewed export. Keep the baseline if the update does not help. Publish actual scores and limitations.

## Orchestration

| Role | Tool or model | Work |
| --- | --- | --- |
| Active orchestration lead | Claude | Resume 09-06 when asked, record the base SHA and current evidence, assign any authorized independent checks or repairs and review results. |
| Codex orchestration lead on return | `gpt-6.2-sol` | Audit scope, assign disjoint work, coordinate integration and review evidence. |
| Codex implementation worker | `gpt-6.1-terra` | Implement or repair the assigned Android or FastAPI scope in an isolated worktree. |
| Codex bounded task or verification worker | `gpt-6-luna` | Fixture and benchmark work, bounded evidence collection and final verification. |
| Product and release owner | Varad | Authorize fixture accounts, device access, provider and preview actions, and any release or submission. |

Start in the handoff worktree, read AGENTS.md, CLAUDE.md, TEAM-HANDOFF.md and the next numbered plan, then fetch and compare the actual base and working tree. A tool change does not restart a completed plan. Keep one active orchestration lead and one writer for each file scope. If work is delegated, give the worker the numbered plan, verified base SHA and exact file scope. Record the model actually used and report any unavailable assigned model before substitution.

Commit each finished numbered plan with a single author and omit co-author trailers. Use GitHub Actions via `gh` for build and test verification. Reuse the recorded run for the same source and use a `codex/*` branch to trigger CI for a source change. Before switching tools or pausing, update the plan summary and team handoff with the branch, base and result SHAs, run link and tested SHA, changed scopes, remaining blockers, and next action and owner. Keep credentials, account identifiers and real merchant data out of Git. Preview deployment, paid or account actions, APK release and submission require corresponding approval.

| Wave | Plans | Dispatch and integration gate |
| --- | --- | --- |
| 1 | [09-01](09-01-PLAN.md) | Complete. [Frozen matcher and baseline](09-01-SUMMARY.md). |
| 2 | [09-02](09-02-PLAN.md) and [09-03](09-03-PLAN.md) | Complete. [Android review and stock guards](09-02-SUMMARY.md) and [fixture-authenticated Gnani relay](09-03-SUMMARY.md) are integrated. |
| 3 | [09-04](09-04-PLAN.md) and [09-05](09-05-PLAN.md) | 09-04 is integrated and CI-verified. [Voice handoff](09-04-SUMMARY.md). 09-05 is blocked pending authorized access and a genuine export. [Baseline fallback](09-05-SUMMARY.md). |
| 4 | [09-06](09-06-PLAN.md) | Next. Claude coordinates verification of the exact integrated revision. Varad handles physical-device and fixture access, consent and publication decisions. Record verified, fallback and blocked results. |

GitHub CI covers provider doubles and the Android transaction guards. Real provider proof requires authorized live calls. If Gnani access is unavailable, record the manual correction or device-readback result and the exact blocker for Varad’s review. Actual fixture-phone stock evidence is still required for merge review. Keep the sponsor and publication gates below separate.

## Time, eligibility and evidence

- The public schedule recorded during planning listed **Sunday, 13 December 2026, 12:00 PM IST**. A separate signed-in submission timer was not verified. Check it at resumption, use the earlier applicable time and target release at least 90 minutes ahead. Preserve device QA and sleep if the window is still open. If it has closed, treat Phase 09 as a product continuation and do not submit.
- **The previous submission was VyaparFlow at the Wispr Flow / India Runs on Voice hackathon.** Devfolio’s general judging rules exclude modified prior projects by default. Treat the continuation as prize-ineligible until Webwiz explicitly confirms the intended award categories. Disclosure is required even if an exception is granted. Discord membership screening prevented sending the prepared message, and both Cyberwave steps remain unverified. Verify the program application required to submit and the platform signup required for Open separately. Do not infer completion from Devfolio application status.
- Suggested Webwiz message: “Hi Webwiz, I previously submitted VyaparFlow to the Wispr Flow / India Runs on Voice hackathon. For HackOdisha I’d retain the existing Android app and Git history, build one new Kotlin supplier-restock feature with Gnani and Adaption during this event, and disclose the baseline and new commits. Is the continuation eligible for Open and each of Gnani, Adaption and Prune, or for showcase only? Is the project publish deadline noon IST on 13 December?”
- Use real provider receipts or live outputs only for tracks actually exercised. Use a normal-speed, 720p-or-higher desktop screen recording of 2–4 minutes if submitting. Capture the phone screen digitally and verify signed-out access to allowable artifacts. Record source SHA, fixture checks, device evidence and outstanding decisions before closure.

[Schedule](https://hackodisha-6a.devfolio.co/schedule) · [Private dashboard](https://hackodisha-6a.devfolio.co/application) · [Organizer Discord](https://discord.gg/sfzRETyx6r) · [Devfolio Code of Conduct](https://devfolio.co/code-of-conduct) · [Judging guide](https://guide.devfolio.co/docs/guide/participating-in-hackathons/judging-1) · [Sponsor and overlap research](09-RESEARCH.md)
