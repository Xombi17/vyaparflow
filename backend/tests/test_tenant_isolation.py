import pytest
from app.firestore import get_store

@pytest.mark.asyncio
async def test_tenant_isolation_between_accounts(async_client, user_a_headers, user_b_headers):
    store = get_store()

    # User A creates profile and adds a product
    payload_a = {
        "shopName": "User A Textiles",
        "ownerName": "Artisan A",
        "city": "Surat",
        "preferredDialect": "Gujarati (gu-IN)",  # fallback test
    }
    # Fix to allowed dialect
    payload_a["preferredDialect"] = "Hindi (hi-IN)"
    res_a = await async_client.put("/v1/profile", json=payload_a, headers=user_a_headers)
    assert res_a.status_code == 200

    store.upsert_product(
        uid="user_a_101",
        product_id="prod_a_99",
        data={
            "nameEnglish": "Surat Silk Saree",
            "nameRegional": "सूरत सिल्क साड़ी",
            "priceInr": 3500.0,
            "stockQty": 12,
        },
    )

    # User B creates their own profile
    payload_b = {
        "shopName": "User B Handicrafts",
        "ownerName": "Artisan B",
        "city": "Bhopal",
        "preferredDialect": "Hinglish (hi-IN / en-IN)",
    }
    res_b = await async_client.put("/v1/profile", json=payload_b, headers=user_b_headers)
    assert res_b.status_code == 200

    # User B requests overview: must strictly contain User B data and NO products from User A
    overview_b = await async_client.get("/v1/overview", headers=user_b_headers)
    assert overview_b.status_code == 200
    data_b = overview_b.json()
    assert data_b["uid"] == "user_b_202"
    assert data_b["shopName"] == "User B Handicrafts"
    assert len(data_b["catalog"]) == 0  # Zero products from User A!

    # User A requests overview: must contain User A's product
    overview_a = await async_client.get("/v1/overview", headers=user_a_headers)
    assert overview_a.status_code == 200
    data_a = overview_a.json()
    assert data_a["uid"] == "user_a_101"
    assert data_a["shopName"] == "User A Textiles"
    assert len(data_a["catalog"]) == 1
    assert data_a["catalog"][0]["id"] == "prod_a_99"
    assert data_a["catalog"][0]["nameEnglish"] == "Surat Silk Saree"
