# Phase 3: Get the web and API online — Summary

## Plan 03-01: Authenticated FastAPI Backend & Multi-Tenant Security

### Key Results & Execution Summary

1. **FastAPI Endpoints Delivered (`backend/app/main.py`)**:
   - `GET /healthz`: Public service probe returning `{"status": "ok", "service": "vyaparflow-api", "version": "0.1.0"}`.
   - `GET /v1/overview`: Authenticated overview endpoint returning merchant shop profile and up to 50 newest catalog products.
   - `PUT /v1/profile`: Authenticated profile management endpoint. Validates trimmed shop/owner names (1..80), city (1..60), and valid dialects. Creates or merges profile at `/users/{uid}`, updating timestamps and preserving `createdAt`.

2. **Security & Zero-Trust Token Verification (`backend/app/auth.py`)**:
   - Implemented `verify_firebase_token` FastAPI dependency.
   - Strictly extracts `uid` from token claims, rejecting missing/malformed/invalid/expired tokens with HTTP 401.
   - Excludes caller-supplied identity from request bodies to prevent spoofing.

3. **Named Firestore Database Support (`backend/app/firestore.py`)**:
   - Configured for named database ID `ai-studio-android-vyaparfl-78216382-6c7a-45c2-aeaa-cec33e548d4e`.
   - Includes isolated in-memory storage adapter for zero-credential testability and development.

4. **Automated Verification (`backend/tests/`)**:
   - Ran `backend/.venv/bin/pytest backend/tests/ -v`.
   - **11 passed in 0.02s**:
     - `test_health.py`: Healthcheck 200 verification.
     - `test_auth.py`: 401 on missing, malformed, and invalid bearer tokens.
     - `test_profile.py`: 200 on creation/update, preservation of `createdAt`, and 422 on invalid/empty fields.
     - `test_tenant_isolation.py`: Verified that User B cannot view or access User A's profile or catalog.
