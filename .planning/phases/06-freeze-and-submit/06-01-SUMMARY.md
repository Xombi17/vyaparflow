---
phase: 06-freeze-and-submit
plan: "01"
subsystem: release
requirements-completed: []
completed: 2026-11-30
---

# Phase 06 Plan 01: Candidate audit

Audited public `main` at `f0c8ae966f492aaf4999c361dd43be77e1ba8891`. See [release evidence](06-RELEASE-EVIDENCE.md) for exact build, deployment and artifact provenance. Audit complete; freeze and release not approved.

- Public fresh clone: 111 frontend tests, 34 API tests, and 32 configured Android tests passed. Frontend build and subsequent lint/typecheck passed; pre-build lint and Android without team Firebase config failed as documented.
- Exact-SHA CI [46463548247](https://github.com/Xombi17/vyaparflow/actions/runs/46463548247) passed. Production aliases matched the candidate deployment logs. CI and current continuous-release APK bytes matched; the old `/releases/latest` did not belong to this candidate.
- Fictional hosted draft/confirm and tracked PDF verified. Scoped privacy audit found an APK App Check debug fallback; distribution and privacy sign-off blocked. Portal rules, phone rehearsal and recordings are outstanding.

## Next gate

Varad: confirm private portal fields, handle App Check disposition, prepare a controlled physical test. Shreyesh: verify web on the same candidate and fix or hide the incorrect APK CTA through the frontend assignment. Any code/config fix invalidates the audited SHA for submission. No commits, deploys, distribution or submission were made during the audit.
