import type { RefObject } from "react";
import { gsap, MOTION_OK, ScrollTrigger, useGSAP } from "@/lib/gsap";

type RevealOptions = { distance?: number; opacity?: number; duration?: number; split?: boolean };

export function useLandingMotion(root: RefObject<HTMLDivElement | null>, lang: string) {
  useGSAP(() => {
    const media = gsap.matchMedia();
    media.add({ motion: MOTION_OK, wide: "(min-width: 760px) and (min-height: 620px)" }, ({ conditions }) => {
      if (!conditions?.motion) return;
      const find = gsap.utils.selector(root);
      const hero = find(".launch-hero")[0] as HTMLElement;
      const about = find(".launch-about")[0] as HTMLElement;

      if (conditions.wide) {
        about.dataset.motion = "";
        // The walkthrough registers before this hook adds About's scroll space.
        ScrollTrigger.refresh();
      }

      const aboutContent = find(".launch-about h2, .launch-statement, .launch-stats");
      const aboutWords = find(".launch-about .launch-word");
      const mutedWord = "#b4957d";
      gsap.timeline({
        scrollTrigger: {
          trigger: about,
          start: conditions.wide ? "top 84%" : "top 96%",
          end: conditions.wide ? "bottom 25%" : "bottom 10%",
          scrub: true,
        },
      })
        .fromTo(aboutContent, { y: 42, opacity: 0.35 }, {
          y: 0, opacity: 1, duration: 0.22, stagger: 0.02, ease: "power3.out", immediateRender: false,
        })
        .set(aboutWords, { color: mutedWord }, 0)
        .to(aboutWords, {
          color: "#fffdf7", duration: 0.1, stagger: { amount: 0.18 }, ease: "none",
        }, 0.14)
        .fromTo(aboutWords, { color: "#fffdf7" }, {
          color: mutedWord, duration: 0.1, stagger: { amount: 0.2, from: "end" }, ease: "none", immediateRender: false,
        }, 0.54)
        .to(aboutContent, { y: -42, opacity: 0.35, duration: 0.45, ease: "power2.out" }, 0.55);

      const watchViewport = (trigger: Element, change: (visible: boolean) => void) => {
        const sync = ({ isActive }: ScrollTrigger) => change(isActive);
        ScrollTrigger.create({ trigger, start: "top 100%", end: "bottom 0%", onToggle: sync, onRefresh: sync });
      };

      const pulseOffset = (distance: number) => (index: number, path: SVGPathElement) => {
        const phase = index * 300 + distance;
        return path.closest("[data-mirrored]") ? phase - 1000 : 185 - phase;
      };

      const circuit = gsap.timeline({ paused: true })
        .from(find(".hero-circuit .tr, .hero-circuit .nd"), {
          duration: 0.65, ease: "power3.out", opacity: 0.55, stagger: 0.025, clearProps: "opacity",
        })
        .fromTo(find(".hero-circuit .glow"),
          { attr: { "stroke-dashoffset": pulseOffset(0) }, opacity: 0.78 },
          { attr: { "stroke-dashoffset": pulseOffset(1200) }, duration: 3.2, ease: "none", repeat: -1 },
          0,
        );
      watchViewport(hero, (visible) => { circuit.paused(!visible); });

      const reveal = (trigger: Element, targets: Element[], { distance = 34, opacity = 0.18, duration = 0.18, split = false }: RevealOptions = {}) => {
        for (const item of targets) item.setAttribute("data-scroll-reveal", "");
        const x = (index: number) => split && window.innerWidth > 760 ? (index === 0 ? -22 : 22) : 0;

        gsap.timeline({
          scrollTrigger: {
            trigger, start: "top 100%", end: "bottom 0%", scrub: true, invalidateOnRefresh: true,
          },
        })
          .fromTo(targets, { x, y: distance, opacity }, {
            x: 0, y: 0, opacity: 1, duration, stagger: 0.012, ease: "power3.out", immediateRender: false,
          })
          .to(targets, { x: (index: number) => -x(index), y: -distance, opacity, duration: 0.18, ease: "power3.in" }, 0.82);
      };

      // The section bounds stay in flow while the walkthrough is sticky.
      reveal(find("#how")[0], find(".how-heading > *, .how-layout"));
      for (const heading of find(".launch-feature-heading, main .sec-head:not(.how-heading)")) {
        reveal(heading, Array.from(heading.children), { distance: 24, opacity: 0.35 });
      }
      find(".fc-card").forEach((card, index) => {
        reveal(card, [card], {
          distance: gsap.utils.clamp(44, 76, window.innerHeight * 0.09), opacity: 0.08, duration: 0.18 + index * 0.03,
        });
      });
      reveal(find(".dm-stage")[0], find(".dm-console, .dm-view"), { distance: 38, split: true });
      reveal(find(".dm-foot")[0], find(".dm-foot > *"), { distance: 24 });
      for (const photo of find(".uses-photo")) reveal(photo, [photo]);
      reveal(find(".use-grid")[0], find(".use-card"));
      reveal(find(".lg")[0], find(".lg-stage, .lg-controls, .langs-note"));
      reveal(find(".faq-scroller")[0], find(".faq-scroll-window, .faq-motion-toggle"), { distance: 26 });
      reveal(find(".footer-cta")[0], find(".footer-pitch > *, .footer-actions"), { distance: 22 });
      reveal(find(".ft-top")[0], find(".ft-brand, .ft-group, .ft-bot > *"), { distance: 22 });

      const chapters = find("#product, #how, #demo, #faq");
      for (const chapter of chapters) {
        watchViewport(chapter, (visible) => { chapter.toggleAttribute("data-motion-visible", visible); });
      }

      const storyTrigger = (card: Element) => ({ trigger: card, start: "top 84%", end: "top 40%", scrub: true });
      const voiceCard = find('.fc-card[data-feature-story="0"]')[0];
      if (voiceCard) {
        gsap.fromTo(voiceCard.querySelectorAll(".fc-voice p span"), { opacity: 0.08 }, {
          opacity: 1,
          stagger: 0.025,
          ease: "none",
          scrollTrigger: storyTrigger(voiceCard),
        });
      }
      const billCard = find('.fc-card[data-feature-story="1"]')[0];
      if (billCard) {
        const rows = billCard.querySelectorAll(".fc-sheet dl div");
        const pdf = billCard.querySelector(".fc-pdf");
        const graph = billCard.querySelector(".fc-graph");
        const trend = graph?.querySelector(".fc-trend");
        const timeline = gsap.timeline({ scrollTrigger: storyTrigger(billCard) });
        timeline.fromTo(rows, { opacity: 0, y: 7 }, { opacity: 1, y: 0, stagger: 0.16, ease: "none" });
        if (pdf) timeline.fromTo(pdf, { opacity: 0, y: 6 }, { opacity: 1, y: 0, ease: "none" });
        if (graph) timeline.fromTo(graph, { opacity: 0, y: 7 }, { opacity: 1, y: 0, ease: "none" });
        if (trend) timeline.fromTo(trend, { attr: { "stroke-dashoffset": 1 } }, {
          attr: { "stroke-dashoffset": 0 }, ease: "none",
        });
      }
      const catalogCard = find('.fc-card[data-feature-story="2"]')[0];
      if (catalogCard) {
        const scan = catalogCard.querySelector(".fc-scan-beam");
        const receipt = catalogCard.querySelector(".fc-receipt");
        const stock = catalogCard.querySelectorAll(".fc-stock");
        const timeline = gsap.timeline({ scrollTrigger: storyTrigger(catalogCard) });
        if (scan) timeline.fromTo(scan, { yPercent: -110, opacity: 0 }, { yPercent: 280, opacity: 1, duration: 0.7, ease: "none" });
        if (receipt) timeline.fromTo(receipt, { opacity: 0, y: 14 }, { opacity: 1, y: 0, ease: "none" });
        timeline.fromTo(stock, { opacity: 0, y: 10 }, { opacity: 1, y: 0, stagger: 0.18, ease: "none" });
      }
      const offlineCard = find('.fc-card[data-feature-story="3"]')[0];
      if (offlineCard) {
        const chip = offlineCard.querySelector(".fc-chip-art");
        const status = offlineCard.querySelector(".fc-device-status");
        const timeline = gsap.timeline({ scrollTrigger: storyTrigger(offlineCard) });
        if (chip) timeline.fromTo(chip, { opacity: 0, scale: 0.94 }, { opacity: 1, scale: 1, ease: "none" });
        if (status) timeline.fromTo(status, { opacity: 0, y: 6 }, { opacity: 1, y: 0, ease: "none" });
      }

      return () => {
        about.removeAttribute("data-motion");
        for (const chapter of chapters) chapter.removeAttribute("data-motion-visible");
        for (const item of find("[data-scroll-reveal]")) item.removeAttribute("data-scroll-reveal");
      };
    });
    return () => media.revert();
  }, { scope: root, dependencies: [lang], revertOnUpdate: true });
}
