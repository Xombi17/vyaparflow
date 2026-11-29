"use client";

import { useRef, useState } from "react";
import { DICTS, LANGS, useI18n } from "@/lib/i18n";
import { SITE } from "@/lib/dict/site";
import { EXTRA } from "@/lib/dict/extra";
import { gsap, useGSAP, MOTION_OK } from "@/lib/gsap";

const firstGrapheme = (s: string) =>
  typeof Intl !== "undefined" && "Segmenter" in Intl ? (new Intl.Segmenter(undefined, { granularity: "grapheme" }).segment(s)[Symbol.iterator]().next().value?.segment ?? s[0]) : Array.from(s)[0];

/** Five nodes on a line. The big card shows the language you pick. */
export default function Languages() {
  const { lang, setLang } = useI18n();
  const L = SITE[lang].langs;
  const x = EXTRA[lang].langs;
  const root = useRef<HTMLElement>(null);
  const nodes = useRef<(HTMLButtonElement | null)[]>([]);
  const [i, setI] = useState(() => Math.max(0, LANGS.findIndex((l) => l.code === lang)));
  const cur = LANGS[i];

  useGSAP(
    () => {
      gsap.matchMedia().add(MOTION_OK, () => {
        gsap.fromTo(".lg-eng, .lg-word, .lg-cap", { y: 22, opacity: 0, filter: "blur(6px)" }, { y: 0, opacity: 1, filter: "blur(0px)", duration: 0.7, stagger: 0.07, ease: "power3.out" });
      });
    },
    { scope: root, dependencies: [i] },
  );

  const pick = (n: number) => setI(n);
  const onKey = (e: React.KeyboardEvent) => {
    const d = e.key === "ArrowRight" ? 1 : e.key === "ArrowLeft" ? -1 : 0;
    if (!d) return;
    e.preventDefault();
    const n = (i + d + LANGS.length) % LANGS.length;
    pick(n);
    nodes.current[n]?.focus();
  };

  return (
    <section className="langs card" id="languages" aria-labelledby="langs-h" ref={root}>
      <div className="wrap">
        <div className="sec-head">
          <span className="tag"><i /> {L.tag}</span>
          <h2 className="h-display h-section" id="langs-h">{L.title}</h2>
          <p>{L.sub}</p>
        </div>

        <div className="lg">
          <div className="lg-stage" role="tabpanel" id="lg-panel" aria-labelledby={`lg-tab-${cur.code}`} lang={cur.html}>
            <p className="lg-eng">{cur.english}</p>
            <p className="lg-word">{cur.native}</p>
            <q className="lg-cap">{DICTS[cur.code].phone.caption}</q>
          </div>

          <div className="lg-nodes" role="tablist" aria-label={x.pick} style={{ "--p": i / (LANGS.length - 1) } as React.CSSProperties} onKeyDown={onKey}>
            {LANGS.map((l, n) => (
              <button
                key={l.code} ref={(el) => { nodes.current[n] = el; }} role="tab" id={`lg-tab-${l.code}`} className="lg-node" aria-selected={n === i} aria-controls="lg-panel"
                tabIndex={n === i ? 0 : -1} data-past={n < i || undefined} onClick={() => pick(n)} lang={l.html}
              >
                <span aria-hidden>{firstGrapheme(l.native)}</span>
                {l.native}
              </button>
            ))}
          </div>

          <button className="btn btn-primary" disabled={cur.code === lang} onClick={() => setLang(cur.code)}>
            {cur.code === lang ? x.inUse : x.use}
          </button>
          <p className="langs-note">{L.note}</p>
        </div>
      </div>
    </section>
  );
}
