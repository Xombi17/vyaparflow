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
