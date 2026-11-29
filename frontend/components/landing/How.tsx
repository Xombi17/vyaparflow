"use client";

import { useRef, useState } from "react";
import { useI18n } from "@/lib/i18n";
import { SITE } from "@/lib/dict/site";
import { gsap, useGSAP, MOTION_OK } from "@/lib/gsap";
import PhoneMock from "./PhoneMock";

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
  const [active, setActive] = useState(0);

  useGSAP(
    () => {
      const mm = gsap.matchMedia();
      mm.add(`${MOTION_OK} and (min-width: 900px) and (min-height: 640px)`, () => {
        const section = root.current!;
        const steps = [...section.querySelectorAll<HTMLElement>(".hw-step")];
        const count = steps.length - 1;
        section.dataset.motion = "";
        const timeline = gsap.timeline({
          scrollTrigger: {
            trigger: section,
            start: () => {
              const styles = getComputedStyle(section);
              return `top+=${parseFloat(styles.paddingTop)} ${styles.getPropertyValue("--public-nav-height").trim()}`;
            },
            end: () => `+=${window.innerHeight * 0.47 * count}`,
            scrub: true,
            invalidateOnRefresh: true,
            onUpdate: ({ progress }) => setActive(Math.min(count, Math.round(progress * count))),
          },
        });
        gsap.set(steps.slice(1), { autoAlpha: 0, y: 95 });
        steps.slice(1).forEach((step, index) => {
          timeline.to(step, { autoAlpha: 1, y: 0, duration: 1, ease: "power2.out" }, index);
          timeline.to(steps.slice(0, index + 1), {
            y: (previous) => -22 * (index + 1 - previous),
            scale: (previous) => 1 - 0.035 * (index + 1 - previous),
            duration: 1,
            ease: "power2.out",
          }, index);
        });
        return () => { delete section.dataset.motion; setActive(0); };
      });
      return () => mm.revert();
    },
    { scope: root, dependencies: [lang], revertOnUpdate: true },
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
            <PhoneMock active={active} float={false} />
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
