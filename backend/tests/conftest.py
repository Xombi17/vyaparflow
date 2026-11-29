import os
os.environ["FIREBASE_AUTH_MOCK"] = "true"
os.environ["USE_IN_MEMORY_FIRESTORE"] = "true"

import pytest
import httpx
from app.main import app
from app.firestore import get_store

@pytest.fixture(autouse=True)
def clean_firestore():
    store = get_store()
    store.clear()
    yield store
    store.clear()

@pytest.fixture
async def async_client():
    transport = httpx.ASGITransport(app=app)
    async with httpx.AsyncClient(transport=transport, base_url="http://testserver") as client:
        yield client

@pytest.fixture
def user_a_headers():
    return {"Authorization": "Bearer mock-token-user_a_101"}

@pytest.fixture
def user_b_headers():
    return {"Authorization": "Bearer mock-token-user_b_202"}
