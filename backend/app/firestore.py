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


class LiveFirestoreAdapter:
    """
    Live Cloud Firestore adapter for production and cross-device testing.
    Connects to the named database FIRESTORE_DATABASE_ID using firebase-admin / google-cloud-firestore.
    """
    def __init__(self, database_id: str = FIRESTORE_DATABASE_ID):
        self.database_id = database_id
        self._client = None

    def _get_client(self):
        if self._client is None:
            import firebase_admin
            from firebase_admin import firestore
            if not firebase_admin._apps:
                try:
                    firebase_admin.initialize_app()
                except Exception:
                    pass
            try:
                from google.cloud import firestore as g_firestore
                project = os.environ.get("GOOGLE_CLOUD_PROJECT") or os.environ.get("FIREBASE_PROJECT_ID")
                self._client = g_firestore.Client(project=project, database=self.database_id)
            except Exception:
                self._client = firestore.client()
        return self._client

    def get_profile(self, uid: str) -> Optional[Dict[str, Any]]:
        client = self._get_client()
        doc_ref = client.collection("users").document(uid)
        snap = doc_ref.get()
        if not snap.exists:
            return None
        data = snap.to_dict() or {}
        for ts_field in ("createdAt", "updatedAt"):
            val = data.get(ts_field)
            if hasattr(val, "isoformat"):
                data[ts_field] = val.isoformat()
        return data

    def upsert_profile(self, uid: str, data: Dict[str, Any]) -> Dict[str, Any]:
        from google.cloud import firestore as g_firestore
        client = self._get_client()
        doc_ref = client.collection("users").document(uid)
        snap = doc_ref.get()
        now_iso = utc_now_iso()

        clean_data = {k: v for k, v in data.items() if v is not None}
        clean_data["updatedAt"] = g_firestore.SERVER_TIMESTAMP

        if snap.exists:
            existing = snap.to_dict() or {}
            doc_ref.set(clean_data, merge=True)
            existing.update(clean_data)
            existing["updatedAt"] = now_iso
            for ts_field in ("createdAt", "updatedAt"):
                val = existing.get(ts_field)
                if hasattr(val, "isoformat"):
                    existing[ts_field] = val.isoformat()
            return existing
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
                "createdAt": g_firestore.SERVER_TIMESTAMP,
                "updatedAt": g_firestore.SERVER_TIMESTAMP,
            }
            new_profile.update(clean_data)
            doc_ref.set(new_profile, merge=True)
            result = dict(new_profile)
            result["createdAt"] = now_iso
            result["updatedAt"] = now_iso
            return result

    def get_catalog(self, uid: str, limit: int = 50) -> List[Dict[str, Any]]:
        client = self._get_client()
        products_ref = client.collection("users").document(uid).collection("products")
        from google.cloud import firestore as g_firestore
        query = products_ref.order_by("createdAt", direction=g_firestore.Query.DESCENDING).limit(limit)
        docs = query.stream()
        catalog = []
        for doc in docs:
            d = doc.to_dict() or {}
            d["id"] = doc.id
            for ts_field in ("createdAt", "updatedAt"):
                val = d.get(ts_field)
                if hasattr(val, "isoformat"):
                    d[ts_field] = val.isoformat()
            catalog.append(d)
        return catalog


_in_memory_store = InMemoryFirestoreAdapter()
_live_store: Optional[LiveFirestoreAdapter] = None

def get_store():
    if "PYTEST_CURRENT_TEST" in os.environ:
        return _in_memory_store

    if os.getenv("GOOGLE_APPLICATION_CREDENTIALS") or os.getenv("USE_LIVE_FIRESTORE", "false").lower() in ("true", "1", "yes"):
        global _live_store
        if _live_store is None:
            _live_store = LiveFirestoreAdapter()
        return _live_store

    return _in_memory_store
