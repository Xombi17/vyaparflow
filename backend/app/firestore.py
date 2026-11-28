import os
from datetime import datetime, timezone
from typing import Dict, Any, List, Optional

DEFAULT_FIRESTORE_DATABASE_ID = "ai-studio-android-vyaparfl-78216382-6c7a-45c2-aeaa-cec33e548d4e"
FIRESTORE_DATABASE_ID = os.getenv("FIRESTORE_DATABASE_ID", DEFAULT_FIRESTORE_DATABASE_ID)

def utc_now_iso() -> str:
    return datetime.now(timezone.utc).isoformat()


class InMemoryFirestoreAdapter:
    """
    In-memory isolated Firestore representation for offline testing and development.
    Preserves exact tenant isolation semantics matching Firestore collections:
      /users/{uid}
      /users/{uid}/products/{productId}
    """
    def __init__(self):
        # uid -> profile dict
        self._profiles: Dict[str, Dict[str, Any]] = {}
        # uid -> {product_id -> product dict}
        self._products: Dict[str, Dict[str, Dict[str, Any]]] = {}

    def get_profile(self, uid: str) -> Optional[Dict[str, Any]]:
        prof = self._profiles.get(uid)
        return dict(prof) if prof else None

    def upsert_profile(self, uid: str, data: Dict[str, Any]) -> Dict[str, Any]:
        now = utc_now_iso()
        existing = self._profiles.get(uid)
        if existing:
            updated = dict(existing)
            for k, v in data.items():
                if v is not None:
                    updated[k] = v
            updated["updatedAt"] = now
            self._profiles[uid] = updated
            return dict(updated)
        else:
            new_profile = {
                "uid": uid,
                "shopName": data.get("shopName", "").strip(),
                "ownerName": data.get("ownerName", "").strip(),
                "city": data.get("city", "").strip(),
                "category": data.get("category", "Retail / General"),
                "preferredDialect": data.get("preferredDialect", "Hinglish (hi-IN / en-IN)"),
                "onboardingCompleted": True,
                "walkthroughCompleted": False,
                "publishToOndc": False,
                "publishToWhatsApp": False,
                "createdAt": now,
                "updatedAt": now,
            }
            self._profiles[uid] = new_profile
            return dict(new_profile)

    def get_catalog(self, uid: str, limit: int = 50) -> List[Dict[str, Any]]:
        tenant_products = self._products.get(uid, {})
        # Sort by createdAt desc, then document ID as tiebreaker
        sorted_items = sorted(
            tenant_products.values(),
            key=lambda x: (x.get("createdAt", ""), x.get("id", "")),
            reverse=True,
        )
        return [dict(item) for item in sorted_items[:limit]]

    def upsert_product(self, uid: str, product_id: str, data: Dict[str, Any]) -> Dict[str, Any]:
        now = utc_now_iso()
        if uid not in self._products:
            self._products[uid] = {}
        item = dict(data)
        item["id"] = product_id
        if "createdAt" not in item:
            item["createdAt"] = now
        item["updatedAt"] = now
        self._products[uid][product_id] = item
        return dict(item)

    def clear(self):
        self._profiles.clear()
        self._products.clear()


# Default global store instance (can be swapped in tests or wired to live Firestore)
_store = InMemoryFirestoreAdapter()

def get_store() -> InMemoryFirestoreAdapter:
    return _store
