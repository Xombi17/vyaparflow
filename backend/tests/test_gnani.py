import json
import io
import wave
from unittest.mock import AsyncMock

import httpx
import pytest
from app import voice
from app.auth import verify_firebase_token
from app.main import app
def wav_clip(rate=16000):
    output = io.BytesIO()
    with wave.open(output, "wb") as wav:
        wav.setparams((1, 2, rate, 0, "NONE", "not compressed"))
        wav.writeframes(b"\x01\x00" * 160)
    return output.getvalue()


@pytest.fixture
def provider(monkeypatch):
    monkeypatch.setenv("GNANI_FIXTURE_UIDS", "user_a_101")
    monkeypatch.setenv("GNANI_API_KEY", "fake-key")
    mock = AsyncMock(return_value=(json.dumps({"success": True, "transcript": "  twelve  "}).encode(), "application/json"))
    monkeypatch.setattr(voice, "gnani_request", mock)
    app.dependency_overrides[verify_firebase_token] = lambda: {"uid": "user_a_101", "firebase": {"sign_in_provider": "google.com"}}
    yield mock
    app.dependency_overrides.pop(verify_firebase_token, None)


async def test_auth_and_fixture_access(async_client, user_a_headers, user_b_headers, provider, monkeypatch):
    path = "/v1/voice/gnani/speak"
    app.dependency_overrides.pop(verify_firebase_token)
    assert (await async_client.post(path, json={"text": "hi"})).status_code == 401
    assert (await async_client.post(path, headers={"Authorization": "Bearer invalid-token"}, json={"text": "hi"})).status_code == 401
    assert (await async_client.post(path, headers=user_a_headers, json={"text": "hi"})).status_code == 403
    app.dependency_overrides[verify_firebase_token] = lambda: {"uid": "user_b_202", "firebase": {"sign_in_provider": "google.com"}}
    assert (await async_client.post(path, headers=user_b_headers, json={"text": "hi"})).status_code == 403
    app.dependency_overrides[verify_firebase_token] = lambda: {"uid": "user_a_101", "firebase": {"sign_in_provider": "anonymous"}}
    try:
        assert (await async_client.post(path, json={"text": "hi"})).status_code == 403
    finally:
        del app.dependency_overrides[verify_firebase_token]
    app.dependency_overrides[verify_firebase_token] = lambda: {"uid": "user_a_101", "firebase": {"sign_in_provider": "google.com"}}
    monkeypatch.delenv("GNANI_FIXTURE_UIDS")
    assert (await async_client.post(path, headers=user_a_headers, json={"text": "hi"})).status_code == 503
    provider.assert_not_called()


async def test_stt_forward_and_validation(async_client, user_a_headers, provider):
    path = "/v1/voice/gnani/transcribe"
    headers = {**user_a_headers, "Content-Type": "audio/wav"}
    result = await async_client.post(path, headers=headers, content=wav_clip())
    assert result.status_code == 200 and result.json() == {"transcript": "twelve"}
    assert result.headers["cache-control"] == "no-store"
    assert provider.call_args.args[:2] == (voice.GNANI_STT_URL, "fake-key")
    assert provider.call_args.kwargs["data"] == {"model": "prisma-v3.0", "language_code": "hi-IN", "format": "codemix"}
    assert provider.call_args.kwargs["files"]["audio_file"][1] == wav_clip()
    assert (await async_client.post(path + "?language=bad", headers=headers, content=wav_clip())).status_code == 422
    assert (await async_client.post(path, headers=user_a_headers, content=wav_clip())).status_code == 415
    assert (await async_client.post(path, headers=headers, content=b"bad")).status_code == 422
    assert (await async_client.post(path, headers=headers, content=b"x" * (voice.MAX_WAV_BYTES + 1))).status_code == 413
    assert provider.call_count == 1


async def test_tts_forward_and_safe_validation(async_client, user_a_headers, provider):
    path = "/v1/voice/gnani/speak"
    provider.return_value = (wav_clip(48000), "audio/wav")
    result = await async_client.post(path, headers=user_a_headers, json={"text": " hello "})
    assert result.status_code == 200 and result.content == wav_clip(48000)
    assert provider.call_args.kwargs["json"] == {"text": "hello", "voice": "Shivani", "model": "timbre-v3.0", "language": "hi-IN", "audio_config": {"sample_rate": 48000, "container": "wav"}}
    for payload in ({"text": ["secret"]}, {"text": "secret", "language": "fr-FR"}, {"text": "x" * 501}, {"text": "secret", "model": "other"}):
        result = await async_client.post(path, headers=user_a_headers, json=payload)
        assert result.status_code == 422 and "secret" not in result.text
    assert (await async_client.post(path, headers=user_a_headers, content=b"{}" )).status_code == 415
    assert (await async_client.post(path, headers=user_a_headers, content=b"x" * 65537)).status_code == 413
    provider.return_value = (b"private provider detail", "application/json")
    result = await async_client.post(path, headers=user_a_headers, json={"text": "hi"})
    assert result.status_code == 502 and "private" not in result.text


async def test_upstream_errors_and_output_bounds(monkeypatch):
    class Client:
        def __init__(self, **kwargs): pass
        async def __aenter__(self): return self
        async def __aexit__(self, *args): pass
        def stream(self, *args, **kwargs): raise httpx.ConnectError("secret provider detail")
    monkeypatch.setattr(voice.httpx, "AsyncClient", Client)
    with pytest.raises(voice.HTTPException) as exc:
        await voice.gnani_request(voice.GNANI_STT_URL, "fake-key", 10)
    assert exc.value.status_code == 502 and "secret" not in exc.value.detail


async def test_streaming_limit_and_timeout(monkeypatch):
    class Response:
        headers = {"content-type": "audio/wav"}
        async def __aenter__(self): return self
        async def __aexit__(self, *args): pass
        def raise_for_status(self): pass
        async def aiter_bytes(self):
            yield b"123456"
            yield b"78901"
    class Client:
        def __init__(self, **kwargs): pass
        async def __aenter__(self): return self
        async def __aexit__(self, *args): pass
        def stream(self, *args, **kwargs): return Response()
    monkeypatch.setattr(voice.httpx, "AsyncClient", Client)
    with pytest.raises(voice.HTTPException) as exc:
        await voice.gnani_request(voice.GNANI_TTS_URL, "fake-key", 10)
    assert exc.value.status_code == 502
    def timeout(*args, **kwargs): raise httpx.ReadTimeout("secret")
    monkeypatch.setattr(Client, "stream", timeout)
    with pytest.raises(voice.HTTPException) as exc:
        await voice.gnani_request(voice.GNANI_TTS_URL, "fake-key", 10)
    assert exc.value.status_code == 504 and "secret" not in exc.value.detail


@pytest.mark.parametrize("language", ["hi-IN", "en-IN", "hi-en"])
async def test_tts_documented_languages(async_client, user_a_headers, provider, language):
    provider.return_value = (wav_clip(48000), "audio/wav")
    result = await async_client.post("/v1/voice/gnani/speak", headers=user_a_headers, json={"text": "hello", "language": language})
    assert result.status_code == 200
    assert provider.call_args.kwargs["json"]["language"] == language
    assert provider.call_args.kwargs["json"]["voice"] == "Shivani"


async def test_malformed_payloads_are_sanitized(async_client, user_a_headers, provider):
    path = "/v1/voice/gnani/speak"
    headers = {**user_a_headers, "Content-Type": "application/json"}
    for body in (b'{"text":"\xff"}', b'{"text":"\\ud800"}', b'[' * 1100 + b']' * 1100):
        result = await async_client.post(path, headers=headers, content=body)
        assert result.status_code == 422 and result.json() == {"detail": "Invalid speech options"}
    provider.assert_not_called()
    stt_headers = {**user_a_headers, "Content-Type": "audio/wav"}
    for body in (b'\xff', b'[' * 1100 + b']' * 1100, b'{"success":true,"transcript":"\\ud800"}'):
        provider.return_value = (body, "application/json")
        result = await async_client.post("/v1/voice/gnani/transcribe", headers=stt_headers, content=wav_clip())
        assert result.status_code == 502 and result.json() == {"detail": "Invalid speech provider response"}


async def test_truncated_transcript_and_invalid_audio(async_client, user_a_headers, provider):
    headers = {**user_a_headers, "Content-Type": "audio/wav"}
    provider.return_value = (b'{"success":true,"transcript":"partial","truncated":true}', "application/json")
    result = await async_client.post("/v1/voice/gnani/transcribe", headers=headers, content=wav_clip())
    assert result.status_code == 502 and "partial" not in result.text
    provider.return_value = (b'{"success":true,"transcript":""}', "application/json")
    assert (await async_client.post("/v1/voice/gnani/transcribe", headers=headers, content=wav_clip())).json() == {"transcript": ""}
    for body in (wav_clip(), wav_clip(48000)[:-2], wav_clip(48000)[:44]):
        provider.return_value = (body, "audio/wav")
        result = await async_client.post("/v1/voice/gnani/speak", headers=user_a_headers, json={"text": "hello"})
        assert result.status_code == 502
