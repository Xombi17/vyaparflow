import pytest

@pytest.mark.asyncio
async def test_profile_create_success(async_client, user_a_headers):
    payload = {
        "shopName": "Kaveri Handloom House",
        "ownerName": "Meera Devi",
        "city": "Varanasi",
        "preferredDialect": "Hinglish (hi-IN / en-IN)",
    }
    response = await async_client.put("/v1/profile", json=payload, headers=user_a_headers)
    assert response.status_code == 200
    data = response.json()
    assert data["uid"] == "user_a_101"
    assert data["shopName"] == "Kaveri Handloom House"
    assert data["ownerName"] == "Meera Devi"
    assert data["city"] == "Varanasi"
    assert data["preferredDialect"] == "Hinglish (hi-IN / en-IN)"
    assert data["onboardingCompleted"] is True
    assert "createdAt" in data
    assert "updatedAt" in data

@pytest.mark.asyncio
async def test_profile_update_preserves_created_at(async_client, user_a_headers):
    payload1 = {
        "shopName": "Initial Shop",
        "ownerName": "Meera",
        "city": "Varanasi",
        "preferredDialect": "Hinglish (hi-IN / en-IN)",
    }
    res1 = await async_client.put("/v1/profile", json=payload1, headers=user_a_headers)
    created_at = res1.json()["createdAt"]

    payload2 = {
        "shopName": "Updated Handloom Store",
        "ownerName": "Meera Devi",
        "city": "Varanasi",
        "preferredDialect": "Hinglish (hi-IN / en-IN)",
    }
    res2 = await async_client.put("/v1/profile", json=payload2, headers=user_a_headers)
    assert res2.status_code == 200
    data2 = res2.json()
    assert data2["shopName"] == "Updated Handloom Store"
    assert data2["createdAt"] == created_at

@pytest.mark.asyncio
async def test_profile_rejects_empty_shop_name(async_client, user_a_headers):
    payload = {
        "shopName": "   ",
        "ownerName": "Owner",
        "city": "Jaipur",
        "preferredDialect": "Hindi (hi-IN)",
    }
    response = await async_client.put("/v1/profile", json=payload, headers=user_a_headers)
    assert response.status_code == 422

@pytest.mark.asyncio
async def test_profile_rejects_exceeded_lengths(async_client, user_a_headers):
    # shopName > 80 chars
    payload = {
        "shopName": "A" * 81,
        "ownerName": "Owner",
        "city": "Jaipur",
        "preferredDialect": "Hindi (hi-IN)",
    }
    response = await async_client.put("/v1/profile", json=payload, headers=user_a_headers)
    assert response.status_code == 422

@pytest.mark.asyncio
async def test_profile_rejects_invalid_dialect(async_client, user_a_headers):
    payload = {
        "shopName": "Valid Shop",
        "ownerName": "Valid Owner",
        "city": "Jaipur",
        "preferredDialect": "Klingon (kl)",
    }
    response = await async_client.put("/v1/profile", json=payload, headers=user_a_headers)
    assert response.status_code == 422


async def test_profile_accepts_web_locale_and_prevents_shared_caching(async_client, user_a_headers):
    r = await async_client.put('/v1/profile', headers=user_a_headers, json={
        'shopName':'Shop', 'ownerName':'Owner', 'city':'Pune', 'preferredDialect':'hi-IN',
    })
    assert r.status_code == 200
    assert 'no-store' in r.headers['cache-control']
