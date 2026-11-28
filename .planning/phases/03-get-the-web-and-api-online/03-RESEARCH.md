# Phase 03: Get the web and API online — Research & Architecture

**Phase**: 03  
**Slug**: `get-the-web-and-api-online`  
**Date**: 2026-11-28  
**Requirements**: `WEB-01`, `API-01`, `AUTH-01`, `SYNC-01`, `INV-01`

---

## 1. Executive Summary

Phase 3 establishes the cloud and web foundation for VyaparFlow:
1. **Authenticated FastAPI Backend** (`backend/`):
   - Exposes `GET /healthz`, `GET /v1/overview`, and `PUT /v1/profile`.
   - Validates Firebase ID tokens via `firebase-admin` (returning 401 on missing or invalid tokens).
   - Interacts with the named Firestore database (`ai-studio-android-vyaparfl-78216382-6c7a-45c2-aeaa-cec33e548d4e`), matching Android's `firestore_database_id`.
   - Enforces strict tenant isolation: Caller UID is extracted exclusively from the validated token, ignoring caller-supplied identity.
2. **Next.js Web Dashboard & Firebase Client** (`frontend/`):
   - Already provides Next.js 15 App Router structure with Tailwind CSS v4 and passing unit tests.
   - Adds Firebase client integration (`firebase/app`, `firebase/auth`, `firebase/firestore`) targeting the named database.
   - Implements live Firestore `onSnapshot` listeners on `users/{uid}` (profile) and `users/{uid}/products` (catalog).
   - Supports first-shop setup form submitting to `PUT /v1/profile`.
   - Implements low-stock thresholding (<= 5 units flagged, >= 6 units clear).
   - Handles clean sign-out clearing local state and unsubscribing listeners.

---

## 2. API Contract Specification

### Base Endpoints

- `GET /healthz`
  - Auth: None (public).
  - Response: `{"status": "ok", "service": "vyaparflow-api", "version": "0.1.0"}`.
  - HTTP Status: 200.

- `GET /v1/overview`
  - Auth: `Authorization: Bearer <firebase_id_token>` (Required).
  - Errors: 401 for missing/invalid/expired token.
  - Behavior:
    - Verifies token and resolves `uid`.
    - Reads `/users/{uid}`. If absent, returns `{"onboardingCompleted": false, "shopName": null, "catalog": []}`.
    - If present, reads `/users/{uid}/products` ordered by `createdAt` descending (limit 50).
    - Returns `{ "uid": uid, "shopName": profile.shopName, "ownerName": profile.ownerName, "onboardingCompleted": profile.onboardingCompleted, "catalog": [...] }`.
  - Catalog Row Schema:
    - `id`: Firestore document ID.
    - `nameEnglish`: String.
    - `nameRegional`: String.
    - `priceInr`: Number (float/int).
    - `stockQty`: Integer.
    - `category`: String.
    - `unit`: String (default `"pcs"`).
    - `createdAt`: ISO timestamp string.

- `PUT /v1/profile`
  - Auth: `Authorization: Bearer <firebase_id_token>` (Required).
  - Request Body:
    ```json
    {
      "shopName": "Kaveri Handloom House",
      "ownerName": "Meera Devi",
      "city": "Varanasi",
      "preferredDialect": "Hinglish (hi-IN / en-IN)"
    }
    ```
  - Validation:
    - `shopName`: Trimmed string, length 1..80.
    - `ownerName`: Trimmed string, length 1..80.
    - `city`: Trimmed string, length 1..60.
    - `preferredDialect`: Must match one of the allowed dialects:
      `["Hinglish (hi-IN / en-IN)", "Hindi (hi-IN)", "Marathi (mr-IN)", "Tamil (ta-IN)", "English (en-IN)"]`.
    - If validation fails: HTTP 422 with descriptive error details.
  - Behavior:
    - If document `/users/{uid}` does not exist, creates it with `onboardingCompleted: true`, `walkthroughCompleted: false`, `category: "Retail / General"`, `createdAt: serverTimestamp()`, `updatedAt: serverTimestamp()`.
    - If document exists, merges updated fields and sets `updatedAt: serverTimestamp()`, preserving `createdAt`.
  - Response: Updated profile object (HTTP 200).

---

## 3. Security & Multi-Tenancy Architecture

1. **Zero-Trust Token Extraction**:
   - The API strictly derives `uid` from the verified Firebase ID token claims (`decoded_token["uid"]`).
   - Request bodies NEVER accept a `uid` or `userId` parameter.
2. **Tenant Isolation Guarantee**:
   - A caller authenticated as User A can only read and write documents under `/users/UserA`.
   - Access to `/users/UserB` is structurally unreachable through the authenticated endpoints.
3. **Firestore Security Rules Parity**:
   - Matches existing `firestore.rules` where `request.auth.uid == userId`.
4. **Environment & Secrets**:
   - `FIRESTORE_DATABASE_ID`: Environment variable defaulting to `ai-studio-android-vyaparfl-78216382-6c7a-45c2-aeaa-cec33e548d4e`.
   - `FIREBASE_PROJECT_ID`: Shared Firebase project ID.
   - In test/mock mode, an auth mock provider allows verifying endpoints without live credentials.

---

## 4. Frontend Web Architecture

1. **Next.js 15 Client Integration**:
   - Firebase client SDK initialized with standard public web config (`NEXT_PUBLIC_FIREBASE_*`).
   - Dedicated service hook/module `useVyaparSync(uid)` managing:
     - Real-time `onSnapshot` on `doc(db, "users", uid)`
     - Real-time `onSnapshot` on `collection(db, "users", uid, "products")`
     - Connection status transitions (`disconnected`, `connecting`, `connected`, `stale`).
2. **Low-Stock Logic**:
   - Threshold defined as 5 units:
     - `stockQty <= 5` triggers `lowStock: true` badge in catalog table and dashboard stats.
     - `stockQty >= 6` removes the badge cleanly.
3. **Session Switching**:
   - On sign-out or switching accounts, all snapshot listener unsubscribers are called immediately.
   - Merchant store state is reset to empty or guest fixture mode.

---

## 5. Validation Architecture

1. **Backend Tests** (`backend/tests/`):
   - `test_health.py`: Validates `/healthz` returns 200 and expected payload.
   - `test_auth.py`: Validates 401 response on missing Bearer header, malformed token, and expired token.
   - `test_profile.py`: Validates 422 on invalid/empty fields, 200 on valid create/merge, and verifies fields.
   - `test_overview.py`: Validates 200 overview payload with catalog rows.
   - `test_tenant_isolation.py`: Simulates User A and User B to assert zero cross-tenant leak.
2. **Frontend Tests** (`frontend/src/lib/`):
   - Unit tests covering `parseHinglishVoiceInput`, `queryLowStockItems`, `upsertCatalogProduct`, and `computeCatalogMetrics` (already passing 6/6).
   - Production Next.js build validation (`npm run build`).
