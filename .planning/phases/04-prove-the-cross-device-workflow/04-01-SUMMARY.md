# Phase 4 Plan 01 Summary: FastAPI Cloud Firestore Live Adapter & Security Rules

**Execution Date:** 2026-11-28  
**Phase:** 04-prove-the-cross-device-workflow  
**Plan:** 01 (Wave 1)  
**Status:** Completed  

---

### Deliverables Completed

1. **`backend/requirements.txt` & Environment:**
   - Added `firebase-admin>=6.5.0` to backend requirements.
   - Installed dependency into `backend/.venv`.

2. **`backend/app/auth.py` (Strict Mock Token Gating):**
   - Implemented `_is_mock_auth_enabled()` checking `FIREBASE_AUTH_MOCK=true`.
   - Mock bearer tokens (`mock-token-*`, `test-token-*`) are strictly rejected with HTTP 401 unless `FIREBASE_AUTH_MOCK=true`.
   - When live auth is active, tokens are verified against `firebase_admin.auth.verify_id_token`.

3. **`backend/app/firestore.py` (Live Firestore Adapter):**
   - Implemented `LiveFirestoreAdapter` connecting to Cloud Firestore database `ai-studio-android-vyaparfl-78216382-6c7a-45c2-aeaa-cec33e548d4e`.
   - Supports owner-scoped collection paths `/users/{uid}`, `/users/{uid}/products`, `/users/{uid}/orders`, `/users/{uid}/ledger`.
   - Preserves timestamps (`createdAt`) and serializes Firestore timestamps to ISO-8601 strings.
   - `get_store()` dynamically returns `LiveFirestoreAdapter` when `GOOGLE_APPLICATION_CREDENTIALS` or `USE_LIVE_FIRESTORE=true` is set, preserving `InMemoryFirestoreAdapter` for offline unit testing.

4. **`backend/app/main.py` (Local LAN CORS):**
   - Expanded FastAPI CORS middleware to allow local network origins (`192.168.*`, `10.*`, `172.16-31.*`, and `localhost`) for physical phone testing.

5. **`firestore.rules` & `firebase.json`:**
   - Authored and verified by specialist subagent `firestore-rules-author`.
   - Configured root-deny and strict owner-scoped read/write rules:
     - `/users/{uid}`: `request.auth.uid == uid`
     - `/users/{uid}/products/{productId}`: `request.auth.uid == uid`
     - `/users/{uid}/orders/{orderId}`: `request.auth.uid == uid`
     - `/users/{uid}/ledger/{entryId}`: `request.auth.uid == uid`
   - Created `firebase.json` targeting named Firestore database `ai-studio-android-vyaparfl-78216382-6c7a-45c2-aeaa-cec33e548d4e`.

6. **Automated Tests:**
   - `backend/tests/test_auth.py`: Added `test_overview_rejects_mock_token_when_mock_disabled`.
   - Executed `backend/.venv/bin/pytest backend/tests/`: 12/12 tests passed in 0.16s.

---

### Verification Results

- `backend/.venv/bin/pytest backend/tests/`:
  - 12 passed in 0.16s
- Offline test isolation: `test_overview_rejects_mock_token_when_mock_disabled` confirmed mock tokens return 401 when `FIREBASE_AUTH_MOCK=false`.

