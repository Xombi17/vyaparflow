"use client";

import { useRef, useState } from "react";
import { useI18n } from "@/lib/i18n";
import { SITE } from "@/lib/dict/site";
import { gsap, ScrollTrigger, useGSAP, MOTION_OK } from "@/lib/gsap";
import PhoneMock from "./PhoneMock";

const ICONS = [
  <path key="a" d="M12 3a3 3 0 0 0-3 3v6a3 3 0 0 0 6 0V6a3 3 0 0 0-3-3zM5 11a7 7 0 0 0 14 0M12 18v3" />,
  <path key="b" d="M4 6h16M4 12h10M4 18h7M17 15l2 2 3-4" />,
  <path key="d" d="M5 12.5l4.5 4.5L19 7.5" />,
  <path key="c" d="M3 6h18v10H3zM8 20h8M12 16v4" />,
];
/** Which phone screen (0 voice, 1 draft, 2 synced) belongs to each step. */
const SCREEN = [0, 1, 1, 2];

/**
 * Steps are nodes on a rail. The node nearest the middle of the screen lights up, the rail fills behind it,
 * and the phone beside it switches to that step's screen.
 */
export default function How() {
  const { lang } = useI18n();
  const h = SITE[lang];
  const root = useRef<HTMLElement>(null);
  const [active, setActive] = useState(0);

  useGSAP(
    () => {
      const mm = gsap.matchMedia();
      mm.add(MOTION_OK, () => {
        // The whole block is pinned, so the page cannot scroll past the last step before the phone has switched to it.
        const n = h.steps.length;
        const st = ScrollTrigger.create({
          trigger: ".how .wrap", start: "top 80px", end: () => `+=${window.innerHeight * 0.6 * (n - 1)}`, pin: true, anticipatePin: 1, invalidateOnRefresh: true,
          snap: { snapTo: 1 / (n - 1), duration: { min: 0.2, max: 0.5 }, ease: "power1.inOut" },
          onUpdate: (self) => { const i = Math.round(self.progress * (n - 1)); setActive((p) => (p === i ? p : i)); },
        });
        return () => st.kill();
      });
    },
    { scope: root, dependencies: [lang] },
  );

  return (
    <section className="how card" id="how" ref={root} aria-labelledby="how-h">
      <div className="wrap">
        <div className="sec-head">
          <span className="tag"><i /> {h.how.tag}</span>
          <h2 className="h-display h-section" id="how-h">{h.how.title}</h2>
        </div>
        <div className="hw">
          <div className="hw-phone" aria-hidden>
            <PhoneMock active={SCREEN[active] ?? 0} float={false} />
          </div>
          <ol className="hw-rail">
            {h.steps.map((s, i) => (
              <li className="hw-step" key={s.t} data-on={active === i || undefined} data-done={active > i || undefined}>
                <span className="hw-node" aria-hidden>
                  <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.9" strokeLinecap="round" strokeLinejoin="round">{ICONS[i]}</svg>
                </span>
                <article className="hw-card">
                  <h3>{s.t}</h3>
                  <p>{s.d}</p>
                </article>
              </li>
            ))}
          </ol>
        </div>
      </div>
    </section>
  );
}
