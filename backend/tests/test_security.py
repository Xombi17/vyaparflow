import pytest
from httpx import AsyncClient, ASGITransport
from app.main import app


@pytest.mark.asyncio
async def test_security_headers_present():
    async with AsyncClient(transport=ASGITransport(app=app), base_url="http://test") as ac:
        response = await ac.get("/healthz")
        assert response.status_code == 200
        assert response.headers.get("x-content-type-options") == "nosniff"
        assert response.headers.get("x-frame-options") == "DENY"
        assert response.headers.get("referrer-policy") == "strict-origin-when-cross-origin"
        assert "default-src 'none'" in response.headers.get("content-security-policy", "")


@pytest.mark.asyncio
async def test_rate_limiting_enforcement():
    from fastapi import FastAPI
    from app.security import RateLimiterMiddleware
    isolated = FastAPI()
    isolated.add_middleware(RateLimiterMiddleware, max_requests=100)
    async with AsyncClient(transport=ASGITransport(app=isolated), base_url="http://test") as ac:
        # Trigger requests up to limit
        for _ in range(100):
            res = await ac.get("/docs", headers={"x-forwarded-for": f"198.51.100.{_}"})
            assert res.status_code in (200, 307)
        
        # 101st request should be rate-limited
        res = await ac.get("/docs", headers={"x-forwarded-for": f"198.51.100.{_}"})
        assert res.status_code == 429
        data = res.json()
        assert data.get("error") == "too_many_requests"
        assert "retry_after_seconds" in data


async def test_cors_rejects_unrelated_vercel_origin(async_client):
    response = await async_client.options("/v1/profile", headers={
        "Origin": "https://unrelated.vercel.app", "Access-Control-Request-Method": "PUT",
    })
    assert response.status_code == 400
    assert "access-control-allow-origin" not in response.headers


def test_storage_defaults_to_live_and_never_falls_back(monkeypatch):
    from app import firestore
    from google.cloud import firestore as google_firestore
    import firebase_admin
    monkeypatch.delenv("USE_IN_MEMORY_FIRESTORE", raising=False)
    monkeypatch.setattr(firestore, "_live_store", None)
    assert isinstance(firestore.get_store(), firestore.LiveFirestoreAdapter)
    monkeypatch.setattr(firebase_admin, "_apps", {"test": object()})
    def fail(**kwargs):
        raise RuntimeError("named database unavailable")
    monkeypatch.setattr(google_firestore, "Client", fail)
    with pytest.raises(RuntimeError, match="named database unavailable"):
        firestore.get_store()._get_client()


async def test_auth_does_not_expose_sdk_errors(async_client, monkeypatch):
    from firebase_admin import auth
    import firebase_admin
    monkeypatch.setenv("FIREBASE_AUTH_MOCK", "false")
    monkeypatch.setattr(firebase_admin, "_apps", {"test": object()})
    def fail(token):
        raise ValueError("private provider detail")
    monkeypatch.setattr(auth, "verify_id_token", fail)
    response = await async_client.get("/v1/overview", headers={"Authorization": "Bearer synthetic"})
    assert response.status_code == 401
    assert "private provider detail" not in response.text


def test_verified_voice_budget_independent_of_ip(monkeypatch):
    from app.voice import deepgram_key
    from fastapi import HTTPException
    monkeypatch.setenv('DEEPGRAM_API_KEY', 'synthetic')
    for _ in range(12):
        deepgram_key({'uid':'fixture-voice-limit'})
    with pytest.raises(HTTPException) as err:
        deepgram_key({'uid':'fixture-voice-limit'})
    assert err.value.status_code == 429
    assert deepgram_key({'uid':'fixture-independent'}) == 'synthetic'


def test_rules_sources_match():
    from pathlib import Path
    root = Path(__file__).resolve().parents[2]
    assert (root/'firestore.rules').read_bytes() == (root/'android/firestore.rules').read_bytes()


async def test_chunked_json_has_preparse_limit(async_client, user_a_headers):
    async def chunks():
        for _ in range(9):
            yield b' ' * 8192
    response = await async_client.put('/v1/profile', content=chunks(), headers={**user_a_headers, 'Content-Type':'application/json'})
    assert response.status_code == 413


@pytest.mark.asyncio
async def test_serverless_entrypoint_exports_hardened_app():
    from api.index import app as serverless_app
    assert serverless_app is app
    async with AsyncClient(transport=ASGITransport(app=serverless_app), base_url="http://test") as ac:
        res = await ac.get("/v1/overview", headers={"Authorization": "Bearer secret-token-value"})
        assert res.status_code == 401
        assert "secret-token-value" not in res.text
        unknown = await ac.get("/nonexistent-echo-check", headers={"X-Secret-Header": "must-not-echo"})
        assert unknown.status_code == 404
        assert "must-not-echo" not in unknown.text
