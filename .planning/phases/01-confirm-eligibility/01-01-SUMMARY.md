# Phase 1: Confirm eligibility — Summary

## Plan 01-01: Eligibility, Scope, and Schedule Confirmation

### Key Decisions and Findings

1. **Submission Eligibility & Code Reuse Policy**:
   - **Confirmed**: No unauthorized or prohibited codebase reuse.
   - The project was initiated fresh specifically upon receiving Assignment 1 of the challenge.
   - Continuing the development directly from the initial challenge work is permitted under the participant rules. Full planned submission scope remains completely eligible and active.

2. **Submission Deadline & Timebox**:
   - **Absolute Portal Cutoff**: **30th November 2026 at 23:59:59 IST (midnight)**.
   - **Freeze Target**: Target release freeze at least 2–4 hours prior (by 20:00–22:00 IST on 30 November 2026).
   - This provides ~57 hours of execution time from baseline.

3. **Baseline & Workstream Status**:
   - **Monorepo Baseline**: Ready on `main` at `5f038b9` (with Android source snapshot & build wrapper recovered).
   - **Android Lane (Varad)**: Toolchain recovered (Gradle 9.3.1, OpenJDK 17, Android SDK API 36.1, debug APK built, Robolectric unit tests pass). Immediate blocker: Real Firebase configuration (`google-services.json`), OAuth 2.0 Web Client ID, and Android SHA-1/SHA-256 fingerprints registered in Firebase Console for physical device Google sign-in.
   - **Web / Frontend Lane (Shreyesh)**: Next.js App Router workspace prepared under `frontend/`. Fixture-first handloom catalog prototype and dashboard underway.
   - **Physical QA & Demo (Tanmay / Varad)**: Cross-device verification (Android voice item capture -> Next.js live Firestore sync) ready to test once shared Firebase keys and web preview are wired.

4. **Next Phase Routing**:
   - Phase 1 is complete.
   - Routing to **Phase 2 (Recover Android and prepare source)** and **Phase 3 (Get the web and API online)** in parallel.
