import io
import wave
from unittest.mock import AsyncMock

import httpx
import pytest

from app import voice
from app.auth import verify_firebase_token
from app.main import app


def wav_clip():
    output = io.BytesIO()
    with wave.open(output, "wb") as wav:
        wav.setparams((1, 2, 16_000, 0, "NONE", "not compressed"))
        wav.writeframes(b"\x01\x00" * 160)
    return output.getvalue()


@pytest.fixture
def provider(monkeypatch):
    monkeypatch.setenv("DEEPGRAM_API_KEY", "test-key")
    mocked = AsyncMock()
    monkeypatch.setattr(voice, "deepgram_request", mocked)
    return mocked


async def test_voice_requires_auth_and_configuration(async_client, user_a_headers, monkeypatch):
    monkeypatch.delenv("DEEPGRAM_API_KEY", raising=False)
    payload = {"text": "कुर्ता 850 रुपये", "language": "hi"}
    assert (await async_client.post("/v1/voice/speak", json=payload)).status_code == 401
    assert (
        await async_client.post("/v1/voice/speak", json=payload, headers=user_a_headers)
    ).status_code == 503


async def test_anonymous_user_cannot_use_cloud_voice(async_client, provider):
    app.dependency_overrides[verify_firebase_token] = lambda: {
        "uid": "guest", "firebase": {"sign_in_provider": "anonymous"},
    }
    try:
        result = await async_client.post("/v1/voice/speak", json={"text": "Hello", "language": "en"})
        assert result.status_code == 403
        provider.assert_not_called()
    finally:
        del app.dependency_overrides[verify_firebase_token]


async def test_transcribe_hinglish(async_client, user_a_headers, provider):
    provider.return_value = httpx.Response(200, json={
        "results": {"channels": [{"alternatives": [{"transcript": "  कुर्ता 850 रुपये stock 20  "}]}]},
    })
    audio = wav_clip()
    result = await async_client.post(
        "/v1/voice/transcribe", content=audio,
        headers={**user_a_headers, "Content-Type": "audio/wav"},
    )
    assert result.status_code == 200
    assert result.json() == {"transcript": "कुर्ता 850 रुपये stock 20"}
    assert result.headers["cache-control"] == "no-store"
    assert provider.call_args.args == ("/v1/listen", "test-key")
    assert ("language_hint", "hi") in provider.call_args.kwargs["params"]
    assert provider.call_args.kwargs["content"] == audio


@pytest.mark.parametrize("body,status", [(b"not audio", 422), (b"0" * (voice.MAX_WAV_BYTES + 1), 413)])
async def test_invalid_audio_is_never_forwarded(async_client, user_a_headers, provider, body, status):
    result = await async_client.post(
        "/v1/voice/transcribe", content=body,
        headers={**user_a_headers, "Content-Type": "audio/wav"},
    )
    assert result.status_code == status
    provider.assert_not_called()


async def test_hindi_readback_and_provider_error(async_client, user_a_headers, provider):
    provider.return_value = httpx.Response(200, content=b"fake mp3", headers={"Content-Type": "audio/mpeg"})
    payload = {"text": " कुर्ता 850 रुपये ", "language": "hi"}
    result = await async_client.post("/v1/voice/speak", json=payload, headers=user_a_headers)
    assert result.status_code == 200
    assert result.content == b"fake mp3"
    assert result.headers["cache-control"] == "no-store"
    assert provider.call_args.args == ("/v2/speak", "test-key")
    assert provider.call_args.kwargs["params"]["model"] == "flux-anjali-hi"
    assert provider.call_args.kwargs["json"] == {"text": payload["text"].strip()}

    provider.return_value = httpx.Response(200, json={"unexpected": "response"})
    result = await async_client.post("/v1/voice/speak", json=payload, headers=user_a_headers)
    assert result.status_code == 502
