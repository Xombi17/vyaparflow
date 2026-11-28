# Phase 4: Prove the cross-device workflow - Discussion Log

> **Audit trail only.** Do not use as input to planning, research, or execution agents.
> Decisions are captured in CONTEXT.md — this log preserves the alternatives considered.

**Date:** 2026-11-28
**Phase:** 4-Prove the cross-device workflow
**Areas discussed:** Environment & deployment target, Physical device & multi-account setup, Reconnect & duplicate-save handling, Signed-in simulator & Demo Lab gating

---

## Environment & deployment target

### Deployment topology
| Option | Description | Selected |
|--------|-------------|----------|
| Local Next.js + FastAPI over LAN/localhost first, then deploy after sync passes | Recommended | ✓ |
| Deploy FastAPI to Cloud Run and Next.js to Vercel before testing Phase 4 | | |
| Local FastAPI + Vercel preview for Next.js | | |

### Firebase project & Android config status
| Option | Description | Selected |
|--------|-------------|----------|
| Needs setup — register SHA-1/SHA-256, enable Google auth, and download real google-services.json | Recommended | ✓ |
| Already provisioned — real google-services.json and web Firebase config are ready to drop in | | |

### Credentials provisioning
| Option | Description | Selected |
|--------|-------------|----------|
| Local gitignored .env.local for frontend and gcloud ADC / service-account env var for backend | Recommended | ✓ |
| Use Firebase Emulator Suite instead of the live cloud project for Phase 4 | | |

**User's choice:** Selected all recommended options.
**Notes:** Local verification first avoids deployment iteration overhead while testing real Firebase sync.

---

## Physical device & multi-account setup

### Android APK installation
| Option | Description | Selected |
|--------|-------------|----------|
| USB ADB install of app-debug.apk from android/ with logcat monitoring | Recommended | ✓ |
| Wireless ADB / manual APK sideload onto the phone | | |

### Multi-tenant account isolation
| Option | Description | Selected |
|--------|-------------|----------|
| Two real Google accounts (Account A & Account B) tested on browser + FastAPI/Firestore rules checks | Recommended | ✓ |
| One Google account on phone/web + automated unit/mock tests for Account B isolation | | |

### Acceptance run SKU
| Option | Description | Selected |
|--------|-------------|----------|
| Follow the Roadmap demo SKU: Hinglish cotton kurta at ₹850 → correct to ₹800, 20 pcs → 4 pcs (low) → 6 pcs (cleared) | Recommended | ✓ |
| Use any spoken handloom SKU as long as price correction and 4/6 stock threshold are verified | | |

**User's choice:** Selected all recommended options.

---

## Reconnect & duplicate-save handling

### Offline save & reconnect behavior
| Option | Description | Selected |
|--------|-------------|----------|
| Use deterministic doc ID + Firestore offline persistence, showing a Pending Sync badge until server ack | Recommended | ✓ |
| Block offline saves completely and require an active connection before confirming | | |

### Web dashboard disconnected/cached indicator
| Option | Description | Selected |
|--------|-------------|----------|
| Show a visible Reconnecting / Cached (stale) badge when fromCache/disconnected, auto-clearing on server snapshot | Recommended | ✓ |
| Show only a generic loading spinner on disconnect | | |

### Duplicate save prevention
| Option | Description | Selected |
|--------|-------------|----------|
| Disable Confirm while in-flight AND keep deterministic doc ID so retries are idempotent | Recommended | ✓ |
| Rely solely on UI button debounce without idempotent doc IDs | | |

**User's choice:** Selected all recommended options.

---

## Signed-in simulator & Demo Lab gating

### Demo Lab visibility when signed in
| Option | Description | Selected |
|--------|-------------|----------|
| Hide/disable Demo Lab and block simulated order/payment writes at the handler level when signed in | Recommended | ✓ |
| Show Demo Lab as read-only with a banner explaining it is disabled in signed-in mode | | |

### Deep links & voice simulated mutations
| Option | Description | Selected |
|--------|-------------|----------|
| Guard in shared VyaparViewModel/repository action handlers so deep links & voice intents return a clear guest-only notice without mutating orders, ledger, or stock | Recommended | ✓ |
| Disable deep-link intent filters in the manifest for release/connected builds | | |

### Guest mode behavior
| Option | Description | Selected |
|--------|-------------|----------|
| Keep Guest mode fully functional using in-memory/local fixtures, clearly labeled as Guest/Demo data | Recommended | ✓ |
| Require sign-in for all scenarios including Demo Lab | | |

**User's choice:** Selected all recommended options.

---

## the agent's Discretion

- Specific ADB helper scripts, logcat filters, and verification checklist formatting.
- Exact visual styling of "Pending Sync" and "Reconnecting / Cached (stale)" badges.

## Deferred Ideas

None — discussion stayed within phase scope.
