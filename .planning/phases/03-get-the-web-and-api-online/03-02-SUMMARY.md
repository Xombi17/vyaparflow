# Phase 3: Get the web and API online — Summary

## Plan 03-02: Next.js Web Integration & Live Firestore Client

### Key Results & Execution Summary

1. **Firebase Web SDK Client Setup (`frontend/src/lib/firebase.ts`)**:
   - Initialized Firebase Web SDK (`firebase/app`, `firebase/auth`, `firebase/firestore`).
   - Configured named Firestore database: `ai-studio-android-vyaparfl-78216382-6c7a-45c2-aeaa-cec33e548d4e`.
   - Provided `.env.example` documenting all client keys and endpoint configuration.
   - Designed with safe fallback detection (`isFirebaseConfigured`) so static builds and offline evaluation run without credential errors.

2. **Reactive Firestore Listener Hook (`frontend/src/lib/useVyaparLiveStore.ts`)**:
   - Implemented `useVyaparLiveStore(uid)` managing real-time `onSnapshot` subscriptions:
     - Profile document: `users/{uid}`
     - Catalog collection: `users/{uid}/products` ordered by newest `createdAt`
   - Maps connection status transitions (`live`, `loading`, `reconnecting`, `error`).
   - Cleanly unbinds active snapshot listeners on unmount or sign-out.

3. **Dashboard Shell Integration (`frontend/src/components/VyaparShell.tsx`)**:
   - Integrated `liveStore` into `VyaparShell`, projecting real-time cloud data when authenticated while preserving local/sample fixture stores for guest demonstrations.
   - Added background HTTP profile sync calling FastAPI `PUT /v1/profile` on shop setup or renaming.
   - Low stock threshold (<= 5 units flagged, >= 6 units clear) dynamically renders on all active items.
   - Clean sign-out resets active session back to guest mode.

4. **Automated Verification**:
   - Bilingual logic and threshold tests passed: `npx tsx --test src/lib/vyaparLogic.test.ts` (6/6 pass).
   - Production Next.js build passed: `npm run build` compiled in 1.9s with 0 errors.
