# Next.js frontend

Shreyesh owns the public landing page, Google sign-in, first-shop setup, and the live merchant dashboard. See the [team handoff](../.planning/TEAM-HANDOFF.md) for status and the backend findings.

## Run

```bash
cd frontend
npm ci
npm run dev      # http://localhost:3000
npm run build    # production build
npm run lint     # type check
```

Without Firebase values the site runs on a labeled fictional sample shop (`/dashboard?demo=1`). To use real sign-in and live data, copy `.env.example` to `.env.local` and fill in the shared web config from Varad. Never commit `.env*` files.

## Layout

- `app/` routes: `/`, `/login`, `/dashboard`
- `components/landing/` landing page sections, `components/dashboard/`, `components/auth/`
- `lib/i18n.tsx` and `lib/dict/` five languages: English, Hindi, Hinglish, Marathi, Tamil
- `lib/firebase.ts`, `lib/auth.tsx`, `lib/merchant.ts`, `lib/api.ts` Firebase Auth, Firestore listeners, and the FastAPI client
- `lib/gsap.ts` GSAP and ScrollTrigger setup; animations respect `prefers-reduced-motion`
