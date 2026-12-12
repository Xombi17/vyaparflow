# Phase 09-04 · partial voice contract

Base: `bcbf25189658862456bea1e3b21cb62919301db2`. Branch: `codex/phase-09-04-restock-voice`. Result: the commit containing this summary. This is an incomplete foundation, not a completed voice integration.

Added isolated helpers for canonical 16 kHz mono PCM16 WAV encoding, a fail-closed HTTPS origin and account/mode gate, and draft/account/revision equality, with focused unit tests. These helpers are not connected to production capture, transport or review and do not establish any runtime behavior. They require review and integration before use.

Still needed: compile-time preview configuration, authenticated bounded Gnani requests and playback, microphone and wake-word exclusion and lifecycle cancellation, correction parsing and UI, revision invalidation across every edit/session change, reviewed readback and explicit confirmation integration. The existing stock-only manual path is unchanged. No provider, account, preview or device access was attempted.

Verification: `git diff --check` passed. Per assignment no local build or tests were run; GitHub Actions verification is pending the orchestrator. Physical-device, cloud-provider and fixture evidence remain outstanding. Next owner: Sol to decide whether to continue this partial lane or replace it, review implementation and arrange CI; Varad owns device and authorized preview verification.
