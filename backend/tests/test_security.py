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
    # Use client with specific IP via x-forwarded-for
    headers = {"x-forwarded-for": "198.51.100.42"}
    async with AsyncClient(transport=ASGITransport(app=app), base_url="http://test") as ac:
        # Trigger requests up to limit
        for _ in range(100):
            res = await ac.get("/docs", headers=headers)
            assert res.status_code in (200, 307)
        
        # 101st request should be rate-limited
        res = await ac.get("/docs", headers=headers)
        assert res.status_code == 429
        data = res.json()
        assert data.get("error") == "too_many_requests"
        assert "retry_after_seconds" in data
