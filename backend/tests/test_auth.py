import pytest

@pytest.mark.asyncio
async def test_overview_unauthorized_when_missing_token(async_client):
    response = await async_client.get("/v1/overview")
    assert response.status_code == 401
    assert "Missing Authorization header" in response.json()["detail"]

@pytest.mark.asyncio
async def test_overview_unauthorized_when_malformed_token(async_client):
    response = await async_client.get("/v1/overview", headers={"Authorization": "Basic 12345"})
    assert response.status_code == 401
    assert "Expected 'Bearer <token>'" in response.json()["detail"]

@pytest.mark.asyncio
async def test_overview_unauthorized_when_invalid_token(async_client):
    response = await async_client.get("/v1/overview", headers={"Authorization": "Bearer invalid-token"})
    assert response.status_code == 401
    assert "Invalid or expired" in response.json()["detail"]

@pytest.mark.asyncio
async def test_profile_unauthorized_when_missing_token(async_client):
    payload = {
        "shopName": "Test Shop",
        "ownerName": "Test Owner",
        "city": "Mumbai",
        "preferredDialect": "Hindi (hi-IN)",
    }
    response = await async_client.put("/v1/profile", json=payload)
    assert response.status_code == 401

@pytest.mark.asyncio
async def test_overview_rejects_mock_token_when_mock_disabled(async_client, monkeypatch):
    import app.auth
    monkeypatch.setenv("FIREBASE_AUTH_MOCK", "false")
    response = await async_client.get(
        "/v1/overview",
        headers={"Authorization": "Bearer mock-token-user_a_101"}
    )
    assert response.status_code == 401
    detail = response.json()["detail"]
    assert "Firebase Admin SDK" in detail or "Token verification failed" in detail or "Invalid" in detail


@pytest.mark.asyncio
async def test_overview_rejects_mock_token_in_production_env(async_client, monkeypatch):
    monkeypatch.setenv("FIREBASE_AUTH_MOCK", "true")
    monkeypatch.setenv("ENVIRONMENT", "production")
    response = await async_client.get(
        "/v1/overview",
        headers={"Authorization": "Bearer mock-token-user_a_101"},
    )
    assert response.status_code == 401
