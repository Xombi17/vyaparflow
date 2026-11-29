# Phase 6 release evidence — in progress

Checked 29 November 2026, 08:02 UTC (13:32 IST). Owner: Varad; frontend review: Shreyesh. This is not a release approval.

## Candidate and portal

- Provisional candidate: `18ac55efd9457e2d6067c310dd1d339b82fc8756` on `main`. `git ls-remote origin refs/heads/main` returned the same SHA. The planning files are uncommitted and are not part of this candidate. A code or configuration change requires a new candidate and renewed affected checks.
- **BLOCKED:** Varad must confirm the candidate and the current participant portal brief, cutoff, rubric, eligibility, artifact formats, video length and Wispr evidence. Phase 1 records a cutoff of 30 November 2026 at 23:59:59 IST and permitted fresh-project scope; it does not substitute for a current portal check.

## Clone, tests and CI

- Local fresh clone at `/tmp/vyaparflow-phase6-candidate` checked out the candidate. This is a local clone, not a public-network clone. GitHub reports the repository as PUBLIC.
- Frontend `npm ci --offline` succeeded; `npm test` passed 97 tests across 6 files. `./node_modules/.bin/tsc --noEmit` passed. `npm run build` passed after network access was enabled for Google Fonts. The sandboxed build could not fetch fonts. `npm run lint` output was obscured by the command wrapper; its configured command is `tsc --noEmit`, which passed directly.
- Backend tests in the fresh clone using the existing workspace virtual environment were interrupted after hanging with 14 progress dots; no local result is claimed. Candidate CI backend tests passed.
- **BLOCKED:** Candidate [CI run 46234856237](https://github.com/Xombi17/vyaparflow/actions/runs/46234856237) failed. Frontend build and backend tests passed. Android unit testing reported 26 tests, two failures in Robolectric setup while fetching Maven artifacts (`MavenArtifactFetcher`, `IOException`). APK upload was skipped. Backend deployment failed because the Vercel token was invalid; frontend deployment was skipped. CI does not run frontend unit tests or lint.
- **BLOCKED:** Fresh-clone Android build and tests have not run; the clone lacks Firebase configuration and the provisioned Cactus runtime. The existing signed local APK is not evidence of a candidate build.
- Existing tests include Android signed-in simulation gating and backend tenant isolation, and a frontend test for simulated items in a live shop. Android gating tests failed to initialize in this CI run; physical two-account and direct rules checks remain pending.

## Deployment and APK

- Obscura loaded the frontend landing page and the API `/healthz` returned `status: ok`. **BLOCKED:** neither response establishes deployment revision or configured authenticated behavior; verify deployment metadata against the candidate.
- An existing local APK has version code 15, SHA-256 `f3264f105ad824b7bd3ef3e5a5b3c369a14edc13a1ee4e4b6ce05c1dfbe5633a`, and signer certificate SHA-256 `ab12877afbd0f411c649b603143c8654a856b073f21d4403d092aca3f8e97fe1`. It cannot be tied to the candidate and is not the version 1004 described in the latest handoff. No device was listed by `adb devices`; installed APK identity and candidate installation remain **BLOCKED**.

## Privacy and submission

- A tracked filename inventory identified example environment files and `mobile/GoogleService-Info.plist`; filename checks alone cannot establish their safety. No tracked files matched the checked keystore/private-key filename patterns. **BLOCKED:** complete a proper secret and merchant-data scan of the public tree, relevant history and the actual candidate APK; available scanner binaries were not found. Do not place sensitive findings here.
- **BLOCKED:** verify portal deliverables, judge-accessible artifact links, labeled simulator paths, physical walkthrough, airplane-mode speech, account isolation, recording and labeled fallback. No submission has been made.
