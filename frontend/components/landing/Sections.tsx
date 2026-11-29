"use client";

import { useRef, useState } from "react";
import Image from "next/image";
import { Boxes, Languages, NotebookText, Repeat } from "lucide-react";
import { useI18n } from "@/lib/i18n";
import { SITE } from "@/lib/dict/site";
import { EXTRA } from "@/lib/dict/extra";
import shopkeeper from "@/public/landing/kirana-shopkeeper.webp";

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

const USE_ICONS = [
  <><path d="M5 11h22l-2 14H7L5 11Z" /><path d="m9 11 4-6m10 6-4-6M9 16h14M11 20h10M13 13v10m6-10v10" /></>,
  <><path d="M10 5 6 8l2 6 3-1v14h10V13l3 1 2-6-4-3-4 3h-4l-4-3Z" /><path d="M14 8c0 2 4 2 4 0M12 19h8M12 22h8" /></>,
  <><path d="M10 14c0-3 2-5 6-5s6 2 6 5c0 2-2 3-2 5v2H12v-2c0-2-2-3-2-5ZM12 24h8M14 27h4" /><path d="M13 14c1-1 2-1 3 0s2 1 3 0M16 5V3M8 8 6 6m18 2 2-2" /></>,
  <><path d="M5 13 8 6h16l3 7M6 14v12h20V14M4 13c0 2 3 3 4 1 1 2 3 2 4 0 1 2 3 2 4 0 1 2 3 2 4 0 1 2 3 2 4 0 1 2 4 1 4-1" /><path d="M10 26v-8h7v8m3-8h3v4h-3z" /></>,
];

export function UseCases() {
  const { lang } = useI18n();
  const { uses } = SITE[lang];

  return (
    <section className="uses card on-dark" id="uses" aria-labelledby="uses-h">
      <div className="wrap uses-layout">
        <div className="sec-head">
          <h2 className="h-display h-section" id="uses-h">{uses.title}</h2>
        </div>
        <div className="uses-photo">
          <Image src={shopkeeper} alt="" fill sizes="(max-width: 760px) calc(100vw - 32px), (max-width: 1180px) 41vw, 460px" />
        </div>
        <ul className="use-grid">
          {uses.items.map((item, index) => {
            return (
              <li className="use-card" key={item.t}>
                <span className="use-icon" aria-hidden="true"><svg viewBox="0 0 32 32" fill="none" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" strokeLinejoin="round">{USE_ICONS[index]}</svg></span>
                <div>
                  <h3>{item.t}</h3>
                  <p>{item.d}</p>
                </div>
              </li>
            );
          })}
        </ul>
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

const FAQ_MOTION_LABELS = {
  en: ["Pause scrolling", "Resume scrolling"], hi: ["स्क्रॉल रोकें", "स्क्रॉल फिर शुरू करें"],
  hinglish: ["Scrolling rokein", "Scrolling chalu karein"], mr: ["स्क्रोल थांबवा", "स्क्रोल पुन्हा सुरू करा"],
  ta: ["நகர்வை நிறுத்து", "நகர்வைத் தொடரு"],
};

export function Faq() {
  const { lang } = useI18n();
  const f = SITE[lang].faq;
  const [paused, setPaused] = useState(false);
  return (
    <section className="faq card card-cream" id="faq" aria-labelledby="faq-h">
      <div className="wrap">
        <div className="sec-head"><h2 className="h-display h-section" id="faq-h">{f.title}</h2></div>
        <div className="faq-scroller" data-paused={paused || undefined}>
          {[f.items.slice(0, 3), f.items.slice(3)].map((row, index) => (
            <div className="faq-scroll-window" key={index} tabIndex={0}>
              <div className="faq-scroll-track">
                {[false, true].map((duplicate) => (
                  <div className="faq-scroll-group" aria-hidden={duplicate || undefined} key={String(duplicate)}>
                    {row.map((item) => <article className="faq-scroll-card" key={item.q}><h3>{item.q}</h3><p>{item.a}</p></article>)}
                  </div>
                ))}
              </div>
            </div>
          ))}
        </div>
        <button className="faq-motion-toggle" type="button" onClick={() => setPaused(!paused)} aria-pressed={paused}>
          <span aria-hidden="true">{paused ? "▶" : "Ⅱ"}</span> {FAQ_MOTION_LABELS[lang][paused ? 1 : 0]}
        </button>
      </div>
    </section>
  );
}
