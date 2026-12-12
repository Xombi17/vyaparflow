# Phase 09-03 · Gnani relay

Base: `3c0cde20939bd0111ef03995e03583c73bf39147`. Branch: `codex/phase-09-03-gnani-relay`. Result: the commit containing this summary (see Git history). Scoped changes: `backend/app/voice.py`, `backend/app/security.py`, `backend/tests/test_gnani.py` and this summary. Next owner: Sol for review and integration; 09-04 owner for Android wiring after integration.

## Android contract

Both operations require `Authorization: Bearer <Firebase ID token>` for a non-anonymous account whose UID appears in the server's explicit `GNANI_FIXTURE_UIDS` comma-separated allowlist. Missing allowlist or server-side `GNANI_API_KEY` fails closed with 503; unauthorized fixture or anonymous account gets 403; missing/invalid bearer gets 401. These variables belong in an approved server secret/configuration store, never the Android app. No provider credentials are sent by Android.

- `POST /v1/voice/gnani/transcribe?language=hi-IN` accepts `Content-Type: audio/wav`, a raw canonical 44-byte-header mono PCM16 16 kHz WAV, at most 640044 bytes (20 seconds). Language defaults to `hi-IN`; `en-IN` is also allowed. Success returns JSON `{"transcript":"..."}` and `Cache-Control: no-store`, bounded to 2000 characters. Hindi uses Prisma codemix. A silent clip may return an empty transcript.
- `POST /v1/voice/gnani/speak` accepts `Content-Type: application/json` with `{"text":"...","language":"hi-IN"}`; language is optional and currently only `hi-IN` is supported. Text is trimmed and limited to 1–500 characters. Success returns raw `audio/wav`, 48 kHz, and `Cache-Control: no-store`; output is bounded to 2 MiB.
- Invalid body/options are 422, unsupported content type 415, oversized request 413, provider failure or invalid response 502, timeout 504, and rate limit may return 429. Error bodies do not echo submitted text or provider errors. On any unavailable or unsupported operation, use the existing local/manual correction and device readback fallback; do not mutate stock on speech alone. Legacy Deepgram endpoints remain unchanged.

Provider requests use fixed URLs, server-only `X-API-Key-ID`, `prisma-v3.0` and `timbre-v3.0`, and a 12-second total timeout. Prisma response bytes are limited to 16 KiB; Timbre output is streamed with the 2 MiB bound. Public documentation checked: [Prisma](https://docs.gnani.ai/api/STT/speech-to-text), [transcript formatting](https://docs.gnani.ai/api/STT/transcript-formatting), and [Timbre](https://docs.gnani.ai/api/TTS/tts-inference). No live provider call, credential provisioning, deployment, device test, or receipt was made; actual entitlement, voice behavior and latency remain unverified. The allowlist is a fixture access boundary, while the existing process-local IP rate limit is not a shared production quota.

## Verification

Python 3.14 temporary environment outside the repository: full backend `pytest -q` passed **41 tests** including Gnani provider doubles, malformed and oversized inputs, authorization, error sanitization, output streaming limit and timeout, and existing Deepgram regressions. No stock write was added. Physical-device and live provider evidence remain pending, owned by Varad after applicable authorization.
