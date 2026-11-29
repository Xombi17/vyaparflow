"use client";

import { useEffect, useRef, useState } from "react";
import { Boxes, Languages, NotebookText, Palette, Repeat, Shirt, ShoppingBasket, Store } from "lucide-react";
import { gsap, ScrollTrigger, useGSAP, MOTION_OK } from "@/lib/gsap";
import { useI18n } from "@/lib/i18n";
import { SITE } from "@/lib/dict/site";
import { EXTRA } from "@/lib/dict/extra";
import { scrollToY } from "@/lib/scroll";

const PROBLEM_ICONS = [Boxes, NotebookText, Repeat, Languages];
const PROBLEM_ACCENTS = ["#6e2c33", "#a8681a", "#2f6b49", "#3c4f8a"];

export function Problems() {
  const { lang } = useI18n();
  const p = SITE[lang].problems;

  return (
    <section className="problems card" id="problems" aria-labelledby="problems-h">
      <div className="wrap">
        <div className="sec-head">
          <span className="tag"><i /> {p.tag}</span>
          <h2 className="h-display h-section" id="problems-h">{p.title}</h2>
        </div>
        <ul className="pb-slips">
          {p.items.map((it, i) => {
            const Icon = PROBLEM_ICONS[i % PROBLEM_ICONS.length];
            return (
              <li key={it.t}>
                <article className="pb-card" style={{ "--a": PROBLEM_ACCENTS[i % PROBLEM_ACCENTS.length] } as React.CSSProperties}>
                  <span className="pb-ico" aria-hidden><Icon size={24} strokeWidth={1.8} /></span>
                  <h3>{it.t}</h3>
                  <p>{it.d}</p>
                </article>
              </li>
            );
          })}
        </ul>
      </div>
    </section>
  );
}

const USE_ICONS = [ShoppingBasket, Shirt, Palette, Store];

/** A 3D ring of cards that turns as you scroll and settles on each one (pinned). Reduced motion gets a plain grid. */
export function UseCases() {
  const { lang } = useI18n();
  const u = SITE[lang].uses;
  const root = useRef<HTMLElement>(null);
  const trigger = useRef<ScrollTrigger | null>(null);
  const [idx, setIdx] = useState(0);
  const n = u.items.length;

  useGSAP(
    () => {
      const mm = gsap.matchMedia();
      mm.add(`${MOTION_OK} and (min-width: 1100px) and (min-height: 820px)`, () => {
        const section = root.current!;
        section.dataset.motion = "";
        const ring = section.querySelector<HTMLElement>(".ring")!;
        const cards = gsap.utils.toArray<HTMLElement>(".ring-card");
        const face = () => {
          const rot = Number(gsap.getProperty(ring, "rotationY")) || 0;
          cards.forEach((c, i) => {
            const a = (((i * (360 / n) + rot) % 360) + 540) % 360 - 180; // -180..180, 0 = facing you
            c.style.opacity = String(Math.max(0, 0.3 + 0.7 * Math.cos((a * Math.PI) / 180)));
          });
        };
        face();
        const tween = gsap.to(ring, {
          rotationY: -(n - 1) * (360 / n), ease: "none", onUpdate: face,
          scrollTrigger: {
            trigger: ".ring-pin", start: "center center+=20", end: () => `+=${Math.max(window.innerHeight * 0.75, 460) * (n - 1)}`,
            pin: true, scrub: 0.6, anticipatePin: 1, invalidateOnRefresh: true,
            snap: { snapTo: 1 / (n - 1), duration: { min: 0.2, max: 0.55 }, ease: "power1.inOut" },
            onUpdate: (self) => { const i = Math.round(self.progress * (n - 1)); setIdx((p) => (p === i ? p : i)); },
          },
        });
        trigger.current = tween.scrollTrigger ?? null;
        return () => { trigger.current = null; delete section.dataset.motion; cards.forEach((c) => (c.style.opacity = "")); };
      });
      return () => mm.revert();
    },
    { scope: root, dependencies: [lang] },
  );

  const go = (i: number) => {
    const st = trigger.current;
    if (!st) return;
    scrollToY(st.start + (i / (n - 1)) * (st.end - st.start));
  };

  return (
    <section className="uses card on-dark" id="uses" aria-labelledby="uses-h" ref={root}>
      <div className="wrap">
        <div className="sec-head">
          <span className="tag"><i /> {u.tag}</span>
          <h2 className="h-display h-section" id="uses-h">{u.title}</h2>
        </div>
        <div className="ring-pin">
          <div className="ring-scene">
            <div className="ring-shift">
              <ul className="ring">
                {u.items.map((it, i) => {
                  const Icon = USE_ICONS[i % USE_ICONS.length];
                  return (
                    <li className="ring-card" key={it.t} style={{ "--i": i } as React.CSSProperties}>
                      <span className="ring-ico" aria-hidden><Icon size={26} strokeWidth={1.7} /></span>
                      <h3>{it.t}</h3>
                      <p>{it.d}</p>
                    </li>
                  );
                })}
              </ul>
            </div>
          </div>
          <div className="ring-dots">
            {u.items.map((it, i) => (
              <button key={it.t} aria-label={it.t} aria-current={idx === i} onClick={() => go(i)} />
            ))}
          </div>
        </div>
      </div>
    </section>
  );
}

/** Honest status as three tabs instead of three side-by-side cards. */
export function Status() {
  const { lang } = useI18n();
  const s = SITE[lang].status;
  const label = EXTRA[lang].status.tabs;
  const [tab, setTab] = useState(0);
  const tabs = useRef<(HTMLButtonElement | null)[]>([]);
  const col = s.cols[tab];

  const onKey = (e: React.KeyboardEvent) => {
    const d = e.key === "ArrowRight" ? 1 : e.key === "ArrowLeft" ? -1 : 0;
    if (!d) return;
    e.preventDefault();
    const next = (tab + d + s.cols.length) % s.cols.length;
    setTab(next);
    tabs.current[next]?.focus();
  };

  return (
    <section className="status card card-dark on-dark" id="status" aria-labelledby="status-h">
      <div className="wrap">
        <div className="sec-head">
          <span className="tag"><i /> {s.tag}</span>
          <h2 className="h-display h-section" id="status-h">{s.title}</h2>
          <p>{s.sub}</p>
        </div>
        <div className="sx-tabs">
          <div className="dm-seg" role="tablist" aria-label={label} onKeyDown={onKey}>
            {s.cols.map((c, i) => (
              <button
                key={c.h} ref={(el) => { tabs.current[i] = el; }} role="tab" id={`sx-tab-${i}`} aria-selected={tab === i} aria-controls="sx-panel"
                tabIndex={tab === i ? 0 : -1} className={c.tone} onClick={() => setTab(i)}
              >
                <i aria-hidden />{c.h}
              </button>
            ))}
          </div>
        </div>
        <ul className="sx-panel" id="sx-panel" role="tabpanel" aria-labelledby={`sx-tab-${tab}`} data-tone={col.tone} key={tab}>
          {col.items.map((it, i) => (
            <li key={it} style={{ "--n": i } as React.CSSProperties}>{it}</li>
          ))}
        </ul>
      </div>
    </section>
  );
}

export function Faq() {
  const { lang } = useI18n();
  const f = SITE[lang].faq;
  return (
    <section className="faq card card-cream" id="faq" aria-labelledby="faq-h">
      <div className="wrap">
        <div className="sec-head">
          <span className="tag"><i /> {f.tag}</span>
          <h2 className="h-display h-section" id="faq-h">{f.title}</h2>
        </div>
        <div className="fq-list">
          {f.items.map((it) => (
            <details key={it.q}>
              <summary>{it.q}</summary>
              <p>{it.a}</p>
            </details>
          ))}
        </div>
      </div>
    </section>
  );
}
