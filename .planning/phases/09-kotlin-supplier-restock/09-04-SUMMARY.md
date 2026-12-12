# Phase 09-04 · supplier voice handoff

**Integrated result.** `codex/phase-09-wave-3` at `478c541c185c0a29dde1fbaf3c944789a16b09cb` integrates the UI and transport. GitHub Actions passed the Android build and unit tests, 46 backend tests and frontend build and tests. The compiled client defaults to an empty preview origin. Physical permission and audio behavior and live Gnani remain pending in [09-06](09-06-PLAN.md). [GitHub Actions](https://github.com/Xombi17/vyaparflow/actions/runs/48958080152)

Base: `b7e81d676a97160280911d279219afa7fafd8475`; reviewed wave 3 base `bcbf25189658862456bea1e3b21cb62919301db2`. Branch: `codex/phase-09-04-restock-voice`; result: commit containing this summary. The UI lane depended on the independently assigned voice client, which was combined in the integrated result above.

The stock-only sheet adds bounded microphone capture, a separate editable correction, explicit quantity application, and readback of the selected item and quantity. A correction invalidates review and does not write stock. The existing photo and manual line remain intact, selection remains explicit and the existing confirmation path writes. Cloud requests require cloud AI mode, connectivity, a configured client, and the matching non-anonymous signed-in account. Device readback and manual correction are fallbacks. The sheet cancels voice work on draft edits, lifecycle pause, account changes and close; the speech controller suspends wake capture while supplier audio is active.

Only `git diff --check` was run; no CI, local build or tests, provider calls, Firebase actions, or device testing were performed in this lane. The lane handed client integration and CI verification to the orchestrator. Varad owns the remaining physical-device QA and authorized provider setup.

## Focused review repair

In-memory MediaPlayer playback accepts supported WAV layouts without assuming a fixed header. Permission callbacks are tied to the originating draft and revision. Audio operations retain exclusive controller ownership until recorder or player release, and prevent overlapping operations and confirmation. Quantity parsing accepts only a complete explicit phrase; uncertain or multi-value corrections require manual entry. Readback requests mixed Hindi-English audio. The lane added focused parser tests for the integrated CI run. Live provider and device evidence remain pending. `git diff --check` passed.

The final UI repair adds a bounded playback timeout, idempotent player release, synchronous modal-close cancellation, permission retry feedback and positive bounded quantity parsing with sentence punctuation. Parser tests were extended but remain unrun.
