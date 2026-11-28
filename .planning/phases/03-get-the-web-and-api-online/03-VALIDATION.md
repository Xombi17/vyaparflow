---
phase: "03"
slug: "get-the-web-and-api-online"
status: draft
nyquist_compliant: true
wave_0_complete: false
created: "2026-11-28"
---

# Phase 03 — Validation Strategy

> Per-phase validation contract for feedback sampling during execution.

---

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | pytest 8.x (backend) / node:test & tsx (frontend) |
| **Config file** | `backend/pyproject.toml` |
| **Quick run command** | `pytest backend/tests/` & `cd frontend && npx tsx --test src/lib/vyaparLogic.test.ts` |
| **Full suite command** | `pytest backend/tests/ && cd frontend && npm run build` |
| **Estimated runtime** | ~10 seconds |

---

## Sampling Rate

- **After every task commit:** Run quick run command
- **After every plan wave:** Run full suite command
- **Before `/gsd-verify-work`:** Full suite must be green
- **Max feedback latency:** 15 seconds

---

## Per-Task Verification Map

| Task ID | Plan | Wave | Requirement | Threat Ref | Secure Behavior | Test Type | Automated Command | File Exists | Status |
|---------|------|------|-------------|------------|-----------------|-----------|-------------------|-------------|--------|
| 03-01-01 | 01 | 1 | API-01 | T-03-01 | Missing/bad token rejected with 401 | unit | `pytest backend/tests/test_auth.py` | ❌ W0 | ⬜ pending |
| 03-01-02 | 01 | 1 | API-01 | T-03-02 | Profile write strictly enforces schema & sanitization | unit | `pytest backend/tests/test_profile.py` | ❌ W0 | ⬜ pending |
| 03-01-03 | 01 | 1 | AUTH-01 | T-03-03 | Cross-tenant data access blocked (User A cannot access User B) | integration | `pytest backend/tests/test_tenant_isolation.py` | ❌ W0 | ⬜ pending |
| 03-02-01 | 02 | 2 | WEB-01 | T-03-04 | Frontend builds without errors | build | `cd frontend && npm run build` | ✅ | ⬜ pending |
| 03-02-02 | 02 | 2 | INV-01 | T-03-05 | Low stock threshold flags <= 5 units | unit | `cd frontend && npx tsx --test src/lib/vyaparLogic.test.ts` | ✅ | ⬜ pending |

---

## Wave 0 Requirements

- [ ] `backend/tests/test_auth.py` — Auth 401 verification tests
- [ ] `backend/tests/test_profile.py` — Profile validation & update tests
- [ ] `backend/tests/test_tenant_isolation.py` — Multi-tenant isolation tests
- [ ] `backend/requirements.txt` — FastAPI, uvicorn, pydantic, pytest dependencies

---

## Manual-Only Verifications

| Behavior | Requirement | Why Manual | Test Instructions |
|----------|-------------|------------|-------------------|
| Real Google sign-in popup on browser | AUTH-01 | Requires active browser and user interaction | Open Next.js login screen, click Google Sign-In, inspect authenticated session |

---

## Validation Sign-Off

- [x] All tasks have `<automated>` verify or Wave 0 dependencies
- [x] Sampling continuity: no 3 consecutive tasks without automated verify
- [x] Wave 0 covers all MISSING references
- [x] No watch-mode flags
- [x] Feedback latency < 15s
- [x] `nyquist_compliant: true` set in frontmatter

**Approval:** approved 2026-11-28
