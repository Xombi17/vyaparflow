"use client";

import { useRef } from "react";
import { useI18n } from "@/lib/i18n";
import { SITE } from "@/lib/dict/site";
import { gsap, useGSAP, MOTION_OK } from "@/lib/gsap";

const ICONS = [
  <path key="a" d="M12 3a3 3 0 0 0-3 3v6a3 3 0 0 0 6 0V6a3 3 0 0 0-3-3zM5 11a7 7 0 0 0 14 0M12 18v3" />,
  <path key="b" d="M4 6h16M4 12h10M4 18h7M17 15l2 2 3-4" />,
  <path key="d" d="M5 12.5l4.5 4.5L19 7.5" />,
  <path key="c" d="M3 6h18v10H3zM8 20h8M12 16v4" />,
];

/** Three boxed nodes joined by connectors; a pulse travels node to node on a loop. */
export default function How() {
  const { lang } = useI18n();
  const h = SITE[lang];
  const root = useRef<HTMLElement>(null);

  useGSAP(
    () => {
      const mm = gsap.matchMedia();
      mm.add(MOTION_OK, (ctx) => {
        const horizontal = window.matchMedia("(min-width: 900px)").matches;
        const nodes = gsap.utils.toArray<HTMLElement>(".node");
        const links = gsap.utils.toArray<HTMLElement>(".link");
        const dots = gsap.utils.toArray<HTMLElement>(".link b");

        // Reveal: node, line draws, next node
        const reveal = gsap.timeline({ scrollTrigger: { trigger: ".flow", start: "top 80%", once: true } });
        reveal.from(".how .sec-head > *", { y: 28, opacity: 0, stagger: 0.1, duration: 0.8, ease: "power3.out" });
        nodes.forEach((n, i) => {
          reveal.from(n, { y: 40, opacity: 0, scale: 0.94, duration: 0.7, ease: "power3.out" }, i * 0.45 + 0.2);
          if (links[i]) reveal.from(links[i].querySelector("i"), { [horizontal ? "scaleX" : "scaleY"]: 0, transformOrigin: horizontal ? "left center" : "center top", duration: 0.45, ease: "none" }, i * 0.45 + 0.55);
        });

        // Looping pulse: ring on a node, then a dot travels the connector to the next one
        const loop = gsap.timeline({ repeat: -1, repeatDelay: 0.8, delay: 2.2, scrollTrigger: { trigger: ".flow", start: "top 80%" } });
        nodes.forEach((n, i) => {
          loop.to(n, { boxShadow: "0 0 0 6px rgba(110,44,51,0.18), 0 24px 50px -28px rgba(58,21,23,0.6)", borderColor: "#6e2c33", duration: 0.35 })
            .to(n.querySelector(".ico"), { scale: 1.12, rotate: 8, duration: 0.3, ease: "back.out(3)" }, "<");
          if (dots[i]) loop.fromTo(dots[i], { [horizontal ? "x" : "y"]: 0, opacity: 1 }, { [horizontal ? "x" : "y"]: horizontal ? 34 : 56, duration: 0.6, ease: "power1.inOut" }, "-=0.05")
            .set(dots[i], { opacity: 0 });
          loop.to(n, { boxShadow: "0 0 0 0 rgba(110,44,51,0), 0 24px 50px -28px rgba(58,21,23,0.25)", borderColor: "rgba(29,18,16,0.12)", duration: 0.4 }, "-=0.1")
            .to(n.querySelector(".ico"), { scale: 1, rotate: 0, duration: 0.3 }, "<");
        });
        ctx.add(() => {});
      });
    },
    { scope: root, dependencies: [lang] },
  );

  return (
    <section className="how card" id="how" ref={root}>
      <div className="wrap">
        <div className="sec-head">
          <span className="tag"><i /> {h.how.tag}</span>
          <h2 className="h-display h-section">{h.how.title}</h2>
        </div>
        <ol className="flow">
          {h.steps.map((s, i) => (
            <li className="flow-item" key={i}>
              <article className="node">
                <span className="ico" aria-hidden>
                  <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="#fff" strokeWidth="1.9" strokeLinecap="round" strokeLinejoin="round">{ICONS[i]}</svg>
                </span>
                <span className="idx" aria-hidden>0{i + 1}</span>
                <h3>{s.t}</h3>
                <p>{s.d}</p>
              </article>
              {i < h.steps.length - 1 && (
                <div className="link" aria-hidden><i /><b /></div>
              )}
            </li>
          ))}
        </ol>
      </div>
    </section>
  );
}
