import type Lenis from "lenis";

/** Single Lenis instance, set by <SmoothScroll />. Null when reduced motion is on or before mount. */
let instance: Lenis | null = null;
export const setLenis = (l: Lenis | null) => { instance = l; };

/** Smooth-scroll to an absolute page position (used by scroll-driven pickers). */
export function scrollToY(y: number) {
  if (instance) instance.scrollTo(y);
  else window.scrollTo({ top: y, behavior: window.matchMedia("(prefers-reduced-motion: reduce)").matches ? "auto" : "smooth" });
}

/** Smooth-scroll to an element or hash target. Falls back to native scrolling when Lenis is off. */
export function scrollToTarget(target: string | HTMLElement, offset = 0) {
  const el = typeof target === "string" ? document.querySelector<HTMLElement>(target) : target;
  if (!el) return;
  if (instance) instance.scrollTo(el, { offset });
  else el.scrollIntoView({ behavior: window.matchMedia("(prefers-reduced-motion: reduce)").matches ? "auto" : "smooth" });
}
