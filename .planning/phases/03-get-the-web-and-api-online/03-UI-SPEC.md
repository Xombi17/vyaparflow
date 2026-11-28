---
phase: "03"
slug: "get-the-web-and-api-online"
status: approved
shadcn_initialized: false
preset: "Liquid Bharat Glass"
created: "2026-11-28"
---

# Phase 03 — UI Design Contract

> Visual and interaction contract for frontend phases. Aligned with existing Next.js 15 App Router codebase in `frontend/`.

---

## Design System

| Property | Value |
|----------|-------|
| Tool | none (Tailwind CSS v4 custom theme) |
| Preset | Liquid Bharat Glass |
| Component library | none (custom React 19 components) |
| Icon library | lucide-react (0.546.0) |
| Font | Plus Jakarta Sans, system-ui |

---

## Component Inventory

Enumerated from `frontend/package.json` and `frontend/src/components/` — 6 components — 2026-11-28.

| Component | Import path | Notes |
|-----------|-------------|-------|
| VyaparShell | `@/components/VyaparShell` | Master state container, tenant store, route controller |
| LandingView | `@/components/LandingView` | Public marketing hero, workflow cards, sign-in CTA |
| WorkspaceView | `@/components/WorkspaceView` | Merchant laptop dashboard, catalog table, metrics, low-stock badge |
| TopBar | `@/components/TopBar` | Tenant switcher, connection status, shop identity pill |
| AuthAndShopModal | `@/components/Modals` | Google sign-in and first-shop profile setup form |
| ProductModal | `@/components/Modals` | Add / edit product modal with INR price and stock |
| ShareCatalogCardModal | `@/components/Modals` | Bilingual WhatsApp/ONDC catalog card generator |

---

## Spacing Scale

Declared values (multiples of 4):

| Token | Value | Usage |
|-------|-------|-------|
| xs | 4px | Icon gaps, inline padding |
| sm | 8px | Compact badge padding, table cell gaps |
| md | 16px | Card padding, form input spacing |
| lg | 24px | Section padding, grid gaps |
| xl | 32px | Container gutters |
| 2xl | 48px | Section headers |
| 3xl | 64px | Hero spacing |

Exceptions: none

---

## Typography

| Role | Size | Weight | Line Height |
|------|------|--------|-------------|
| Body | 14px / 16px | 400 (normal) / 500 (medium) | 1.5 |
| Label | 12px / 13px | 600 (semibold) | 1.2 |
| Heading | 20px / 24px | 700 (bold) | 1.3 |
| Display | 32px / 40px | 800 (extrabold) | 1.15 |

---

## Color

| Role | Value | Usage |
|------|-------|-------|
| Dominant (60%) | `#ffffff` / `#f8fafc` | Background, surfaces |
| Secondary (30%) | `#0f172a` / `#1e293b` | Dark slate cards, headers, borders |
| Accent (10%) | `#f97316` (Saffron/Orange) / `#10b981` (Emerald) | Sync indicator, active tabs, primary CTAs |
| Low Stock / Warning | `#ef4444` / `#f59e0b` | Low stock flag (<= 5 units), amber reconnecting badge |
| Destructive | `#dc2626` | Sign out, remove item |

Accent reserved for: Primary action buttons ("Save Shop", "Add Product"), live sync active dot, low-stock alert badges.

---

## Copywriting Contract

| Element | Copy |
|---------|------|
| Primary CTA | "Set Up Your Shop" / "Open Laptop Dashboard" |
| Empty state heading | "No products in your catalog yet" |
| Empty state body | "Speak items on your Android phone using 'Hey Vyapar' or add your first product here." |
| Error state | "Unable to connect to live sync. Displaying cached shop data." |
| Low stock badge | "Low Stock (<= 5 units)" |
| Destructive confirmation | "Sign out of {shopName}? Cached offline data will be cleared." |

---

## UI Considerations

Applicable state considerations resolved:

| Category | Element(s) | Status | Resolution / Reason |
|----------|------------|--------|---------------------|
| empty | Catalog Table | ✅ covered | Shows bilingual starter prompts when products array is empty |
| loading | Firestore Sync | ✅ covered | Pulsing connection status pill ("Connecting...", "Syncing...") |
| error | Auth / Network | ✅ covered | Graceful fallback to fixture/sample store with retry banner |
| low-stock | Stock Counter | ✅ covered | Rows with `stockQty <= 5` highlighted with red badge; `stockQty >= 6` normal |

---

## Checker Sign-Off

- [x] Dimension 1 Copywriting: PASS
- [x] Dimension 2 Visuals: PASS
- [x] Dimension 3 Color: PASS
- [x] Dimension 4 Typography: PASS
- [x] Dimension 5 Spacing: PASS
- [x] Dimension 6 Registry Safety: PASS
- [x] Dimension 7 Inventory Provenance: PASS

**Approval:** approved 2026-11-28
