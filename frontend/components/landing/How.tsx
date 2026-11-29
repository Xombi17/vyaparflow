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

export default function How() {
  const { lang } = useI18n();
  const h = SITE[lang];
  const root = useRef<HTMLElement>(null);

  useGSAP(
    () => {
      const mm = gsap.matchMedia();
      mm.add(MOTION_OK, () => {
        gsap.utils.toArray<HTMLElement>(".node").forEach((node, i) => {
          gsap.from(node, {
            y: 55, scale: 0.94, opacity: 0.5, duration: 0.9, delay: i * 0.12, ease: "power4.out",
            scrollTrigger: { trigger: node, start: "top 88%", toggleActions: "play none none reverse" },
          });
        });
        gsap.utils.toArray<HTMLElement>(".link i").forEach((line) => {
          gsap.from(line, {
            scale: 0.2, opacity: 0.2, duration: 0.8, ease: "power4.out",
            scrollTrigger: { trigger: line, start: "top 88%", toggleActions: "play none none reverse" },
          });
        });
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
                <div className="link" aria-hidden><i /></div>
              )}
            </li>
          ))}
        </ol>
      </div>
    </section>
  );
}
