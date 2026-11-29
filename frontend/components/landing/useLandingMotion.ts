import type { RefObject } from "react";
import { gsap, MOTION_OK, ScrollTrigger, useGSAP } from "@/lib/gsap";

const entrance = {
  duration: 0.65,
  ease: "power3.out",
  y: 16,
  opacity: 0.55,
  stagger: 0.075,
  clearProps: "transform,opacity",
};

export function useLandingMotion(root: RefObject<HTMLDivElement | null>, lang: string) {
  useGSAP(() => {
    const media = gsap.matchMedia();
    media.add(MOTION_OK, (context) => {
      const find = gsap.utils.selector(root);
      const hero = find(".launch-hero")[0] as HTMLElement;

      if (hero.getBoundingClientRect().bottom > window.innerHeight * 0.35) {
        gsap.timeline({ defaults: entrance })
          .from(find(".nav-inner > *"), { y: -9, duration: 0.5 }, 0)
          .from(find(".hero-circuit .tr, .hero-circuit .nd"), { y: 0, opacity: 0, stagger: 0.025, clearProps: "opacity" }, 0.18);
      }

      // One full dash and gap makes the start and end of the loop identical.
      const pulseOffset = (distance: number) => (index: number, path: SVGPathElement) => {
        const phase = index * 300 + distance;
        return path.closest("[data-mirrored]") ? phase - 1000 : 185 - phase;
      };

      gsap.timeline({
        repeat: -1,
        scrollTrigger: { trigger: hero, start: "top bottom", end: "bottom top", toggleActions: "play pause resume pause" },
      }).fromTo(find(".hero-circuit .glow"),
        { attr: { "stroke-dashoffset": pulseOffset(0) }, opacity: 0.82 },
        { attr: { "stroke-dashoffset": pulseOffset(1200) }, duration: 3.2, ease: "none" },
      );

      const entrances = new Map<Element, () => void>();
      const observer = new IntersectionObserver((entries) => {
        for (const { target, isIntersecting } of entries) {
          if (!isIntersecting) continue;
          entrances.get(target)?.();
          entrances.delete(target);
          observer.unobserve(target);
        }
      }, { rootMargin: "0px 0px -4% 0px" });

      const observe = (trigger: Element, animate: () => void) => {
        entrances.set(trigger, () => { context.add(animate); });
        observer.observe(trigger);
      };

      const reveal = (targets: Element[], trigger = targets[0]) => {
        if (!trigger || !targets.length) return;
        observe(trigger, () => { gsap.from(targets, entrance); });
      };

      for (const heading of find("main .sec-head")) {
        reveal(Array.from(heading.children), heading);
      }

      const featureHeading = find(".launch-feature-heading")[0];
      if (featureHeading) {
        gsap.fromTo(Array.from(featureHeading.children), { opacity: 0, y: 12 }, {
          opacity: 1,
          y: 0,
          stagger: 0.14,
          ease: "none",
          scrollTrigger: { trigger: featureHeading, start: "top 90%", end: "top 58%", scrub: true },
        });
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
        if (trend) timeline.fromTo(trend, { strokeDashoffset: 1 }, { strokeDashoffset: 0, ease: "none" });
      }
      const catalogCard = find('.fc-card[data-feature-story="2"]')[0];
      if (catalogCard) {
        const scan = catalogCard.querySelector(".fc-scan-beam");
        const receipt = catalogCard.querySelector(".fc-receipt");
        const stock = catalogCard.querySelectorAll(".fc-stock");
        const timeline = gsap.timeline({ scrollTrigger: storyTrigger(catalogCard) });
        if (scan) timeline.fromTo(scan, { yPercent: -110, opacity: 0 }, { yPercent: 280, opacity: 1, duration: 0.7, ease: "none" });
        if (receipt) timeline.fromTo(receipt, { opacity: 0, y: 6 }, { opacity: 1, y: 0, ease: "none" });
        timeline.fromTo(stock, { opacity: 0, y: 6 }, { opacity: 1, y: 0, stagger: 0.18, ease: "none" });
      }
      const offlineCard = find('.fc-card[data-feature-story="3"]')[0];
      if (offlineCard) {
        const chip = offlineCard.querySelector(".fc-chip-art");
        const status = offlineCard.querySelector(".fc-device-status");
        const timeline = gsap.timeline({ scrollTrigger: storyTrigger(offlineCard) });
        if (chip) timeline.fromTo(chip, { opacity: 0, scale: 0.94 }, { opacity: 1, scale: 1, ease: "none" });
        if (status) timeline.fromTo(status, { opacity: 0, y: 6 }, { opacity: 1, y: 0, ease: "none" });
      }

      const demo = find("#demo")[0];
      if (demo) {
        gsap.from(find(".dm-console, .dm-view"), {
          ...entrance,
          y: 26,
          opacity: 0.25,
          scale: 0.975,
          immediateRender: false,
          scrollTrigger: {
            trigger: find(".dm-stage")[0],
            start: "top 86%",
            once: true,
            onEnter: () => demo.classList.add("motion-entered"),
          },
        });
      }
      find(".use-card").forEach((card) => {
        observe(card, () => { gsap.from(card, { ...entrance, y: 30, opacity: 0, duration: 0.85 }); });
      });
      reveal(find(".dm-foot > *"));
      reveal(find(".hw-stage"));
      reveal(find(".lg > *"));
      reveal(find(".sx-tabs, .sx-panel"));
      reveal(find(".footer-pitch > *, .footer-actions"));
      reveal(find(".ft-brand, .ft-group"));
      reveal(find(".ft-bot > *"));

      find(".fc-card").forEach((card) => {
        gsap.fromTo(card, { opacity: 0, y: 22, scale: 0.985 }, {
          opacity: 1,
          y: 0,
          scale: 1,
          ease: "none",
          scrollTrigger: { trigger: card, start: "top 88%", end: "top 58%", scrub: true },
        });
      });
      find(".pb-slips > li").forEach((card) => {
        observe(card, () => {
          card.classList.add("motion-entered");
          gsap.from(card, entrance);
        });
      });

      return () => {
        observer.disconnect();
        find(".motion-entered").forEach((element) => element.classList.remove("motion-entered"));
      };
    });
    media.add(`${MOTION_OK} and (min-width: 760px) and (min-height: 620px)`, () => {
      const find = gsap.utils.selector(root);
      const about = find(".launch-about")[0] as HTMLElement | undefined;
      if (!about) return;
      about.dataset.motion = "";
      gsap.to(find(".launch-word"), {
        color: "#fffdf7",
        stagger: 0.045,
        ease: "none",
        scrollTrigger: {
          trigger: about,
          start: () => `top ${getComputedStyle(root.current!).getPropertyValue("--public-nav-height").trim()}`,
          end: () => `+=${window.innerHeight * 0.7}`,
          scrub: true,
          invalidateOnRefresh: true,
        },
      });
      // The About scroll space shifts the triggers below it.
      ScrollTrigger.refresh();
      return () => about.removeAttribute("data-motion");
    });
    return () => media.revert();
  }, { scope: root, dependencies: [lang], revertOnUpdate: true });
}
