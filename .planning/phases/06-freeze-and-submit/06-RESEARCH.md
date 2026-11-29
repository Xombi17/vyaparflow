# Phase 6: Freeze and submit — Research

**Researched:** 2026-11-29  
**Domain:** Release evidence and submission  
**Confidence:** HIGH for repository requirements; MEDIUM for current deployment and portal state, which must be rechecked.

## User Constraints

No phase-specific CONTEXT.md was present when research began. Phase 6 is limited to freezing and submitting verified artifacts; pilot work belongs to phase 7. [VERIFIED: .planning/ROADMAP.md]

## Summary

The release must establish one candidate commit and trace the fresh clone, CI run, Android APK, deployed services, and recording to that revision. The roadmap explicitly requires public-repository review, live smoke checks, installation and a portal-compliant submission. [VERIFIED: .planning/ROADMAP.md]

Earlier verification reports claim a successful cross-device rehearsal, but the newer handoff calls for another round trip, airplane-mode voice, and frontend interaction checks after later changes. Treat historical results as evidence for those earlier revisions, not proof for the eventual candidate. [VERIFIED: .planning/phases/05-polish-and-rehearse/05-VERIFICATION.md; .planning/TEAM-HANDOFF.md]

**Primary recommendation:** Establish a candidate SHA, perform an end-to-end tracer on that exact release set, collect evidence and re-run affected checks after any change before submitting.

## Phase Requirements

| ID | Requirement | Research support |
| --- | --- | --- |
| SUB-01 | Confirm portal brief, cutoff, rubric, reuse, deliverables and Wispr instructions | Phase 1 records a 30 November 2026 23:59:59 IST cutoff, but current portal fields and evidence must be checked with its owner. [VERIFIED: .planning/phases/01-confirm-eligibility/01-01-SUMMARY.md; .planning/REQUIREMENTS.md] |
| DEMO-01 | Live workflow and reproducible evidence | Record the phone-to-web path and identify the commit, deployed URLs, APK and recording together. [VERIFIED: .planning/REQUIREMENTS.md; .planning/ROADMAP.md] |
| PRIV-01 | Reviewed public content; simulated paths isolated | Review fresh public clone and artifacts for sensitive content and verify simulator gating. [VERIFIED: .planning/REQUIREMENTS.md] |

## Project Constraints (from AGENTS.md)

- Shreyesh owns frontend; Varad owns Android release, Firebase, backend and integration. Tanmay's release QA remains proposed, not assigned. [VERIFIED: AGENTS.md; .planning/TEAM-HANDOFF.md]
- Android feature work is generated in Google AI Studio and reviewed/imported by Varad; review exports outside the checkout. [VERIFIED: AGENTS.md]
- Preserve other work, coordinate ownership, check remote scope and update the handoff when assignment, deliverable or blocker changes. Keep secrets, signing material and merchant data out of shared notes and artifacts. [VERIFIED: AGENTS.md]
- Use Obscura for headless automation and localhost inspection; never launch headless Chrome or Chromium. [VERIFIED: AGENTS.md]

## Architectural Responsibility Map

| Capability | Primary tier | Secondary tier | Rationale |
| --- | --- | --- | --- |
| Candidate and public tree | Git repository | CI | Exact commit and clean-clone provenance anchor all artifacts. [VERIFIED: .planning/ROADMAP.md] |
| Android APK and voice | Physical Android device | CI/build | Signed APK must install and perform the real capture. [VERIFIED: .planning/REQUIREMENTS.md] |
| Shared store and isolation | Firebase/client and API | Web and Android | Test the actual same-account sync and separate-account isolation. [VERIFIED: .planning/REQUIREMENTS.md] |
| Submission | Participant portal | Human owner | Portal access is needed to verify requirements and receipt. [VERIFIED: .planning/phases/01-confirm-eligibility/01-01-PLAN.md] |

## Standard Stack and Existing Patterns

Use the existing Git, GitHub Actions, Android Gradle wrapper, npm and Python test setup; no additional packages are required for this release phase. [VERIFIED: .github/workflows/ci-cd.yml; frontend/package.json]

- Backend: `cd backend && pytest -v`; frontend: `cd frontend && npm ci`, `npm test`, `npm run lint`, `npm run build`; Android: `cd android && ./gradlew :app:assembleDebug :app:testDebugUnitTest`. CI runs the backend, frontend build and Android build/tests, but the displayed workflow does not run frontend tests or lint, so run them separately. [VERIFIED: .github/workflows/ci-cd.yml; frontend/package.json]
- CI uploads the APK and can update a rolling `v-latest` release on a main push. This makes a mutable release label insufficient by itself as proof of artifact identity; record run SHA and downloaded APK SHA-256. [VERIFIED: .github/workflows/ci-cd.yml] GitHub associates workflow runs with a commit SHA. [CITED: https://docs.github.com/en/actions/concepts/workflows-and-actions/workflows]
- Verify the APK signature using `apksigner verify --print-certs <apk>` and compare its certificate and checksum to the installed/tested file. Android documents certificate printing and signature verification. [CITED: https://developer.android.com/tools/apksigner]
- Don't build a new release system, scanner or recording tool for this phase; use existing workflow and available tools. [ASSUMED]

## Common Pitfalls

1. **Evidence from different revisions:** Historical reports refer to earlier builds and the handoff notes newer unverified changes. Record SHA, CI run, deployment revision, APK hash/version/signer, device, time and recording together; if any candidate changes, repeat affected verification. [VERIFIED: .planning/TEAM-HANDOFF.md; .planning/phases/05-polish-and-rehearse/05-VERIFICATION.md]
2. **Confusing historical acceptance with current acceptance:** The handoff specifically lists airplane-mode voice, cross-device round trip, and frontend interactions/responsiveness as outstanding after recent changes. [VERIFIED: .planning/TEAM-HANDOFF.md]
3. **Unproven deployment provenance:** A working URL does not identify its source commit. The handoff reports an invalid separate GitHub production deployment token while Vercel Git deployment remains active; verify actual deployment metadata and test the resulting URL. [VERIFIED: .planning/TEAM-HANDOFF.md]
4. **Disclosing sensitive data:** Scan tracked files, release APK contents and recording; keep credentials, signing material and real merchant data out of the public package. [VERIFIED: AGENTS.md; .planning/REQUIREMENTS.md]
5. **Assuming portal contents:** Exact fields, recording rules, Wispr instructions and final receipt need a current portal check; the cutoff in phase 1 is historical evidence. [VERIFIED: .planning/phases/01-confirm-eligibility/01-01-PLAN.md]

## Environment Availability

| Dependency | Observed | Release action |
| --- | --- | --- |
| Git, npm, Python, Java, ffmpeg, gh, Vercel CLI | Commands found; node 24.21.0, npm 11.19.0, Python 3.14.4, default Java 25.0.5.1 observed. [VERIFIED: local command probes] | Select the project's required JDK 17 for Android and confirm authenticated service access. [VERIFIED: .github/workflows/ci-cd.yml] |
| adb | Not found on PATH in the local probe. [VERIFIED: local command probe] | Locate Android SDK platform-tools or use the device owner's environment. [ASSUMED] |
| Participant portal, live Firebase, physical device, deployment metadata | Not checked in this research. | Varad and Shreyesh verify access and current state during execution. [ASSUMED] |

## Validation Architecture

| Requirement | Test | Evidence |
| --- | --- | --- |
| SUB-01 | Manual portal check | Fields, deadline, eligibility, evidence requirements, owner and receipt, without credentials. |
| PRIV-01 | Fresh-clone content and artifact review; existing simulator and isolation tests | Commit SHA, scan method/results, signed-in simulation does not mutate real records, two-account denial. |
| DEMO-01 | Physical end-to-end acceptance | Installed APK hash, actual deployment SHA, phone-to-web product creation, low-stock 4/6, web profile change, reconnect, recording and URLs. |

Run existing backend, frontend and Android suites above on the candidate. The human/device and portal requirements cannot be replaced by unit tests. No new test framework or custom scripts are indicated. [ASSUMED]

## Security Domain

Authentication, session isolation and access control apply because the release exposes signed-in merchant data. Use the existing Firebase token verification and owner-scoped rules; test two accounts and avoid relaxing rules to bypass failures. [VERIFIED: .planning/ROADMAP.md; .planning/TEAM-HANDOFF.md] Verify tracked content and submission artifacts do not expose credentials or real merchant data. [VERIFIED: AGENTS.md]

## Assumptions and Open Questions

- Whether the team has current portal access, a physical demo device, deployment provenance, and a working SDK platform-tools path remains unverified. [ASSUMED]
- Reconfirm applicable portal submission fields and artifact constraints; phase 1 records the cutoff and eligibility but not a current complete field list. [VERIFIED: .planning/phases/01-confirm-eligibility/01-01-SUMMARY.md]
- Confirm candidate commit and whether GitHub deployment failure affects the chosen release process. [VERIFIED: .planning/TEAM-HANDOFF.md]

## Sources

- Repository: `.planning/ROADMAP.md`, `.planning/REQUIREMENTS.md`, `.planning/TEAM-HANDOFF.md`, `.planning/phases/01-confirm-eligibility/01-01-SUMMARY.md`, `.planning/phases/05-polish-and-rehearse/05-VERIFICATION.md`, `AGENTS.md`, `.github/workflows/ci-cd.yml`, `frontend/package.json`.
- [GitHub Actions workflow commit association](https://docs.github.com/en/actions/concepts/workflows-and-actions/workflows).
- [Android apksigner verification](https://developer.android.com/tools/apksigner).
