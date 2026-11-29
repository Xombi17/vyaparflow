# VyaparFlow landing page motion plan

29 November 2026 · VF-01 / WEB-01 · Frontend owner Shreyesh

Make the public homepage feel like one continuous scroll from the hero to the footer. Use Kelder’s pacing for headings and product panels, and Relay’s recurring accent as a cue across selected section boundaries. The implementation scope is the homepage at `/`. The baseline is `2089162` plus the in-progress landing edits in the current checkout. Start implementation from that reviewed work so the demo framing and navigation fixes carry forward.

## What the recordings show

Times are approximate positions in the supplied videos. They describe visible sequences. The recordings establish neither the original implementation nor which individual effects continue when the viewer stops scrolling.

| Recording | Time | Visible sequence |
| --- | --- | --- |
| Kelder — GetLayers AI.mp4 | 0–2.5 s | The hero copy moves up as a tilted dashboard rises and flattens into a readable panel. Its counter and chart resolve while the background gives way to the light section. The next heading enters while the dashboard still occupies the top of the frame. |
| Kelder | 2.5–6 s | The rules grid reveals charts and numbers as it travels through the viewport. The next heading leads into a row of instrument cards. Their dotted illustrations take shape and values settle shortly afterward. |
| Kelder | 6–9 s | A blue timeline panel rises into view and its step highlights appear in sequence. It is still leaving at the top when the use-case heading arrives and chart cards begin to fill below. |
| Kelder | 9–12.6 s | The use-case charts give way to the pricing and newsletter visuals. The last light panel moves up as the blue footer and large wordmark are uncovered. The persistent nav keeps a stable reference during the long scroll. |
| Kelder — GetLayers AI (1).mp4, showing Relay | 0–3.5 s | A lime shape clears to reveal the hero. The luminous path bends past the workflow mockup and is still visible below the fold as the first product heading arrives. |
| Relay | 3.5–6 s | Compact workflows, bars and blocks build as their rows enter. A small lime shape expands into a statement panel and contracts again as the next section approaches. The underlying path remains visible across the handoff. |
| Relay | 6–10.43 s | Reliability cards and dashboard widgets build into counters and charts. The sweep reappears behind pricing and leads into the final signup and footer. The nav remains visible through the sequence. |

The recurring pattern is that the incoming section becomes identifiable while the previous section is still visible. The heading or surface establishes the next subject, then its illustration or product details animate. Kelder gets much of that effect from the page layout and timing. Relay adds a visual element that can be followed from section to section.

## Implementation order

### 1. Establish a reliable scroll baseline

- Record the current homepage end to end on desktop and phone. Log where the page pauses, snaps or lands at the wrong offset. Reproduce the handoff’s reported `#demo` case in Firefox at the reported zoom. Also test `#product`, `#how`, `#faq`, `#top` and the skip link from the desktop and mobile navigation, hero and footer.
- Reuse one Lenis instance driven by the GSAP ticker and scope `SmoothScroll` to the landing page. Keep native touch, keyboard and reduced-motion scrolling. Start by tuning the existing wheel inertia with both a mouse and trackpad. Use the existing `scrollToY` helper for desktop walkthrough step buttons so a programmatic scroll uses the same engine as wheel input.
- Keep real fragment links and confirm URL history, focus, direct hash loads and reload behavior. Diagnose the reported jump before changing anchor handling. Use the computed nav height for offsets, with the existing full-bleed demo and feature alignment accounted for once. Preserve native scrolling inside the demo records and test how page scrolling resumes when the pointer or touch leaves that area.
- In `SmoothScroll.tsx`, `useLandingMotion.ts` and `How.tsx`, verify that route changes, locale changes and breakpoint changes clean up their ticker callbacks, observers, triggers and styles. Recalculate trigger positions when fonts, viewport dimensions or content height change, and check for repeat refreshes after sticky sections resize.

### 2. Prototype one complete handoff

- Start with **Hero → About → Core Features**. Keep hero copy and CTAs readable on load. As the hero leaves, move a decorative circuit or brass accent toward the existing ribbon, then let the same accent fade into the About backdrop. Use a continuous gradient or aligned decorative elements across the boundary. Keep text and interactive controls in normal document flow.
- Adjust the existing sticky About reveal and the first feature heading together. The first feature heading should arrive while the previous section still has a visible edge, with its feature card preview catching up as it enters. Preserve the final word color and a fully readable static fallback. Reduce sticky travel where it creates a long hold before the next section.
- Starting values for the prototype are a 12–20 px rise, a 60–90 ms stagger for related elements and a 450–650 ms eased entry. For a scrubbed illustration, try starting when its container reaches roughly 88% of the viewport and finishing around 58%. Treat these as tuning values. Keep translations and short screens readable, and test whether Lenis provides enough smoothing before adding any scrub delay.
- Compare normal-speed and slow forward and reverse passes. Approve this transition before changing the rest of the page.

### 3. Carry the same timing through the rest of the page

| Handoff | Implementation |
| --- | --- |
| Core Features → Demo | Retain the existing scrubbed voice, bill, scan and status illustrations. End their final movement in time for a low-opacity brass highlight to lead into the demo backdrop. Ease the console and preview in once. Keep input, draft, confirmation and tabs responsive to user actions at every scroll position. |
| Demo → How it works | Let the demo surface give way to the walkthrough heading in normal flow. On viewports that fit the walkthrough, keep the existing sticky phone and cards and align the four steps to scroll progress. Hold the final state long enough to read, then release directly into the next section. Stack all steps on mobile and short screens. |
| How it works → Who it’s for → Languages | Keep the scroll moving after the walkthrough. Give shop rows short entrances and let the languages heading arrive before its preview. Keep the language preview’s own transition tied to language selection. |
| Languages → FAQ → Footer | Give the FAQ heading a light entrance and keep disclosure interactions immediate. Use the existing footer artwork as the last visual bridge, with a small decorative lift as the footer enters. Keep the CTA and back-to-top link available throughout. |

Coordinate these changes mainly in `useLandingMotion.ts`, `landing.css` and `Demo.css`. Use reversible scrub for progress that explains a feature, one-time easing for ordinary entrances, and component state for interaction feedback. Keep decoration on transform and opacity where practical, pause decorative loops offscreen, and preserve static content for reduced motion and before JavaScript initializes.

### 4. Verify and hand off

- Run `npm run lint`, `npm test` and `npm run build` from `frontend/`. Use Obscura for headless layout and state checks. Have Shreyesh verify real scrolling playback in Firefox and a Chromium browser on desktop and on physical Android and iOS devices.
- Record before and after at 1280 × 650 and 1440 × 900, plus a phone around 390 px wide. Check 320 px, zoom, resize across sticky breakpoints and switch between the longest available localized headings. Capture one uninterrupted hero-to-footer pass and one reverse pass. Spot-check the transition at a slow wheel pace and a fast fling.
- Pass when the incoming heading appears before the outgoing boundary clears at the two featured handoffs, sticky sections release without a blank stretch or jump, and each walkthrough state is correct in both directions. Link targets must land visibly below the nav or at their intentional full-bleed offset. Verify hash reload, Back and Forward, tab focus, skip link, demo scrolling and confirmation, language selection, FAQ interaction and back-to-top.
- Verify that reduced motion presents the full page and all four walkthrough descriptions without sticky travel or animated ornaments. Check a desktop scroll trace for repeated layout work during scroll and compare it with the baseline. Record the tested revision, clips, device results and next owner in the frontend PR and team handoff.
