---
phase: "04"
slug: "prove-the-cross-device-workflow"
status: approved
reviewed_at: "2026-11-28"
shadcn_initialized: false
preset: none
created: "2026-11-28"
---

# Phase 04 — UI Design Contract

> Visual and interaction contract for Phase 04: Prove the cross-device workflow (`frontend/` Next.js 15 dashboard + `android/` companion states). Derived from `frontend/src/` design tokens and `04-CONTEXT.md` (D-01 through D-12).

---

## Design System

| Property | Value |
|----------|-------|
| Tool | none (Tailwind CSS v4 via `@tailwindcss/postcss` 4.1.0) |
| Preset | not applicable |
| Component library | none (custom React 19 components in `frontend/src/components/`) |
| Icon library | `lucide-react` (`^0.546.0`) |
| Font | `Plus Jakarta Sans` (weights 400, 600 via Google Fonts + `--font-sans`) |

Primary visual anchor: Catalog Inventory Table paired with the top Connection & Sync State Bar (`WorkspaceView.tsx`).

---

## Spacing Scale

Declared values (must be multiples of 4):

| Token | Value | Usage |
|-------|-------|-------|
| xs | 4px | Icon gaps (`gap-1`), inline badge padding |
| sm | 8px | Compact element spacing (`gap-2`, `p-2`), table cell vertical rhythm |
| md | 16px | Default element spacing (`p-4`, `gap-4`), card & banner padding |
| lg | 24px | Section padding (`p-6`, `gap-6`, `mb-6`) |
| xl | 32px | Layout gaps (`gap-8`, modal padding `sm:p-8`) |
| 2xl | 48px | Major section breaks (`p-12` empty state) |
| 3xl | 64px | Page-level spacing |

Exceptions: `28px` (`h-7 w-7`) compact stepper buttons (`-` / `+`) in catalog rows.

---

## Typography

| Role | Size | Weight | Line Height |
|------|------|--------|-------------|
| Body | 14px (`text-sm`) | 400 | 1.43 (`20px`) |
| Label | 12px (`text-xs`) | 600 | 1.33 (`16px`) |
| Heading | 18px (`text-lg`) | 600 | 1.33 (`24px`) |
| Display | 24px (`text-2xl`) | 600 (`tabular-nums`) | 1.25 (`30px`) |

---

## Color

Monochrome editorial palette (`frontend/src/app/globals.css`, `WorkspaceView.tsx`):

| Role | Value | Usage |
|------|-------|-------|
| Dominant (60%) | `#ffffff` / `#fafafa` (`bg-white` / `bg-neutral-50`) | Page background, table surface, reconnecting banner surface |
| Secondary (30%) | `#f5f5f5` / `#e5e5e5` / `#737373` (`neutral-100`, `neutral-200`, `neutral-500`) | Inactive filter pills, 1px hairline borders, metadata labels |
| Accent (10%) | `#0a0a0a` (`neutral-950`) | Primary CTAs, active filter/tab pills, active account card, `Low stock` badge text, `Reconnecting` banner border |
| Destructive | `#0a0a0a` (`bg-neutral-950 text-white`) | Sync error banner (`Sync interrupted.`), delete row icon hover |

Accent reserved for:
- Primary action buttons (`Add Entry`, `Open Sample Shop`, `Reconnect & Sync`, `Add First Catalog Entry`)
- Active state indicators (selected category pill, active connection mode pill, active merchant account card)
- Critical inventory/sync callouts (`Low stock` row label when `stockQty <= 5`, `Reconnecting` banner border, `Sync interrupted.` error banner)

---

## Copywriting Contract

| Element | Copy |
|---------|------|
| Primary CTA | `Add Entry` (header) / `Add First Catalog Entry` (empty catalog) |
| Empty state heading | `Your shop catalog is empty` (no SKUs) / `No matching catalog entries` (filtered) |
| Empty state body | `Speak an item description on the Android Phone Bridge or add your first handloom item manually.` / `Clear your search query or reset the active category filter.` |
| Error state | `Sync interrupted. Unable to reach merchant catalog endpoint for {session.uid}.` + `Retry Connection` button |
| Stale / Reconnecting state (Web, D-08) | `Reconnecting / Cached (stale)` badge in Connection bar + banner: `Reconnecting to shared shop stream. Android captures queue safely and merge by document ID without duplicating SKUs.` (auto-clears when live server snapshot `!metadata.fromCache` arrives) |
| Pending Sync state (Android, D-07) | `Pending Sync` badge on unacknowledged offline catalog writes until server acknowledgment (`!metadata.hasPendingWrites`) |
| Low-stock badge (`INV-01`, D-06) | `Low stock` (`12px` / `text-xs`, `stockQty <= 5`; clears automatically at `stockQty >= 6` on the same document ID row) |
| Guest-only simulator notice (Android, D-10/D-11) | `Demo Lab and simulated order/payment actions are disabled in signed-in merchant mode. Switch to Guest mode to run stage simulations.` |
| Destructive confirmation | `Delete {item.nameEnglish}` (inline row action with `Trash2` icon and `aria-label="Delete {item.nameEnglish}"`, scoped to current merchant UID) |

---

## UI Considerations

Applicable state considerations resolved: 7 covered, 0 backstop, 0 unresolved.

| Category | Element(s) | Status | Resolution / Reason |
|----------|------------|--------|---------------------|
| empty | Catalog table (`products.length === 0` & filtered 0) | ✅ covered | Renders documented empty-state heading, body, and CTA (`Add First Catalog Entry` or `Show All Entries`) in `WorkspaceView.tsx` |
| loading | Catalog table (`connectionStatus === 'loading'`) | ✅ covered | Renders 4-row `animate-pulse` skeleton with `aria-label="Loading catalog"` |
| error | Sync status banner (`connectionStatus === 'error'`) | ✅ covered | Renders high-contrast `bg-neutral-950 text-white` error banner with `Retry Connection` CTA |
| stale / offline | Web `SnapshotMetadata.fromCache` indicator (D-08) | ✅ covered | Surfaces `Reconnecting / Cached (stale)` indicator when `metadata.fromCache` or listener disconnect is active; auto-clears on live server snapshot |
| pending-write / double-tap | Android `Pending Sync` badge & Confirm button (D-07, D-09) | ✅ covered | Deterministic document IDs prevent duplicates; Confirm button disabled while in-flight; `Pending Sync` badge clears on server ack |
| low-stock threshold | Catalog row & KPI strip (`INV-01`, D-06) | ✅ covered | `stockQty <= 5` (e.g., 4) displays `Low stock` badge and increments `Low Stock (≤ 5)` KPI; `stockQty >= 6` (e.g., 6) clears badge on the same row |
| auth-mode gating | Android Demo Lab & Guest Banner (D-10, D-11, D-12) | ✅ covered | Signed-in session hides/disables Demo Lab and returns guest-only notice on simulated order/payment intents; Guest mode retains full fixture functionality with Guest banner |

---

## Registry Safety

| Registry | Blocks Used | Safety Gate |
|----------|-------------|-------------|
| shadcn official | none | not applicable (`Tool: none`) |

---

## Checker Sign-Off

- [x] Dimension 1 Copywriting: PASS
- [x] Dimension 2 Visuals: PASS
- [x] Dimension 3 Color: PASS
- [x] Dimension 4 Typography: PASS
- [x] Dimension 5 Spacing: PASS
- [x] Dimension 6 Registry Safety: PASS
- [x] Dimension 7 Inventory Provenance: PASS

**Approval:** approved
