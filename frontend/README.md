# VyaparFlow Web Frontend (Next.js App Router)

Minimalist black-and-white web application for VyaparFlow with GSAP ScrollTrigger parallax animations, universal Plus Jakarta Sans typography, Next.js Image optimization, and interactive phone-to-web catalog synchronization.

## Local Setup

```bash
cd frontend
npm install
npm run dev
```

Open `http://localhost:3000` for the public landing page and `http://localhost:3000/dashboard` for the merchant catalog workspace.

## Routes & Modules

- `src/app/page.tsx` — Public landing page with GSAP ScrollTrigger parallax, Hinglish voice draft rehearsal, and benchmark proof.
- `src/app/dashboard/page.tsx` — Live merchant workspace with Android Phone Bridge simulator, two-way shop profile sync, spoken low-stock query, timed rehearsal benchmark, and bilingual shareable catalog cards.
- `src/lib/vyaparLogic.ts` — Pure Hinglish parser, INR formatter, low-stock query engine, and idempotent SKU upsert logic.
