# Phase 4 Plan 02 Summary: Next.js Real Auth, /login Route, & Stale Snapshot Indicator

**Execution Date:** 2026-11-28  
**Phase:** 04-prove-the-cross-device-workflow  
**Plan:** 02 (Wave 1)  
**Status:** Completed  

---

### Deliverables Completed

1. **Next.js `/login` Route (`frontend/src/app/login/page.tsx`):**
   - Created dedicated login page rendering `<VyaparShell initialView="login" />`.
   - Provides a direct URL entry point for signing into Google or switching accounts.

2. **Real Firebase Google Authentication (`frontend/src/components/Modals.tsx` & `VyaparShell.tsx`):**
   - Added `Continue with Google` button using `GoogleAuthProvider` + `signInWithPopup(auth, provider)` gated on `isFirebaseConfigured && auth`.
   - Wired `onAuthStateChanged(auth, ...)` in `VyaparShell.tsx` to handle live user sessions (`mode: 'authenticated'`, `uid: user.uid`, `email: user.email`).
   - Profile update handler retrieves real Firebase ID token via `await auth.currentUser.getIdToken()` for `Authorization: Bearer <token>` requests to `PUT /v1/profile`.
   - Sign-out handler calls `signOut(auth)`, purges `vyaparflow_active_uid_v1` and authenticated tenant state from `localStorage`, and routes back to home.

3. **Empty-Catalog Fallback Fix (`frontend/src/components/VyaparShell.tsx`):**
   - Fixed empty catalog bug for new live accounts: when a signed-in merchant has 0 Firestore products, the catalog renders "Your shop catalog is empty" rather than falling back to sample fixture products.

4. **Snapshot Metadata & Offline Stale Indicator (`frontend/src/lib/useVyaparLiveStore.ts` & `WorkspaceView.tsx`):**
   - Enabled `{ includeMetadataChanges: true }` in `useVyaparLiveStore`.
   - Tracks `SnapshotMetadata.fromCache` and browser `online`/`offline` window events.
   - When cached or offline, surfaces `Reconnecting / Cached (stale)` indicator and a sync banner. Auto-clears when server snapshot arrives.

---

### Verification Results

- `cd frontend && npx tsx --test src/lib/vyaparLogic.test.ts`:
  - 6/6 tests passed cleanly in 68ms.
- `cd frontend && npm run build`:
  - Compiled successfully with 0 TypeScript and 0 ESLint errors.
  - Generated static routes: `/`, `/_not-found`, `/dashboard`, `/login`.

