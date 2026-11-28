# FastAPI backend

Varad owns this service. FastAPI serves health, merchant profile, overview and optional cloud speech.

## Android cloud voice

Set `DEEPGRAM_API_KEY` in the backend runtime's secrets and configure the Android client with the deployed HTTPS API origin. Without the key the routes return 503. Use real Firebase ID token verification and keep mock auth disabled on a deployed service. Cloud requests require merchant opt-in on the client and reject guests.

| Request | Input | Success response |
| --- | --- | --- |
| `POST /v1/voice/transcribe` | `audio/wav` with a 44-byte PCM header, mono 16 kHz signed 16-bit samples, and at most 20 seconds of audio | `{"transcript":"..."}` from multilingual Nova-3. Empty transcript indicates no recognized speech. |
| `POST /v1/voice/speak` | JSON with `text` of 1–500 characters and `language` of `hi` or `en` | `audio/mpeg` from Flux TTS Anjali for Hindi or Haley for English. |

Both routes need `Authorization: Bearer <Firebase ID token>`. Voice payloads are held in memory during the request, and successful responses carry `Cache-Control: no-store`. The gateway sets Deepgram's model-improvement opt-out on forwarded requests. Apply the deployment's request quotas and verify the provider account's retention and billing settings before enabling merchant access. [Nova-3 language hints](https://developers.deepgram.com/docs/nova-3-language-prompting) · [Flux TTS batch API](https://developers.deepgram.com/reference/speak/v-2/audio/generate)

Use the [roadmap contract](../.planning/ROADMAP.md#minimum-implementation-contract) and [team handoff](../.planning/TEAM-HANDOFF.md). Add service run commands and dependencies when the first FastAPI app lands.
