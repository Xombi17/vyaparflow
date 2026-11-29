"use client";

import { useEffect } from "react";
import Lenis from "lenis";
import { gsap, ScrollTrigger } from "@/lib/gsap";
import { scrollToTarget, setLenis } from "@/lib/scroll";

/**
 * Inertial page scrolling, same feel as varadjoshi.dev: Lenis (duration 1.15, exponential ease-out,
 * touch multiplier 1.8) driven by the GSAP ticker so ScrollTrigger stays in sync. Off for reduced motion.
 */
export default function SmoothScroll() {
  useEffect(() => {
    if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) return;

    const lenis = new Lenis({
      duration: 1.15,
      easing: (t) => Math.min(1, 1.001 - Math.pow(2, -10 * t)),
      orientation: "vertical",
      gestureOrientation: "vertical",
      smoothWheel: true,
      touchMultiplier: 1.8,
    });
    setLenis(lenis);
    lenis.on("scroll", ScrollTrigger.update);
    const tick = (time: number) => lenis.raf(time * 1000);
    gsap.ticker.add(tick);
    gsap.ticker.lagSmoothing(0);

    // In-page anchors (#features, #how, ...) glide instead of jumping.
    const onClick = (e: MouseEvent) => {
      const a = (e.target as Element).closest<HTMLAnchorElement>('a[href^="#"]');
      const id = a?.getAttribute("href");
      if (!a || !id || id === "#" || id === "#main" || e.defaultPrevented || e.metaKey || e.ctrlKey) return;
      const target = document.querySelector<HTMLElement>(id);
      if (!target) return;
      e.preventDefault();
      // Lenis reads the same scroll padding as native anchors.
      scrollToTarget(target);
      history.replaceState(null, "", id);
    };
    document.addEventListener("click", onClick);

    // Re-measure when fonts or layout change height.
    // Pinned sections add spacers, so only refresh when the height really changed (avoids a refresh loop).
    let lastH = document.body.offsetHeight;
    let raf = 0;
    const ro = new ResizeObserver(() => {
      cancelAnimationFrame(raf);
      raf = requestAnimationFrame(() => {
        const h = document.body.offsetHeight;
        if (Math.abs(h - lastH) > 1) { lastH = h; ScrollTrigger.refresh(); }
      });
    });
    ro.observe(document.body);

    return () => {
      document.removeEventListener("click", onClick);
      ro.disconnect();
      cancelAnimationFrame(raf);
      gsap.ticker.remove(tick);
      lenis.destroy();
      setLenis(null);
    };
  }, []);
  return null;
}
