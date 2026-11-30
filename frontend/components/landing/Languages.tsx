"use client";

import { useEffect, useRef, useState } from "react";
import { ArrowRight, AudioLines } from "lucide-react";
import { DICTS, LANGS, useI18n } from "@/lib/i18n";
import { SITE } from "@/lib/dict/site";
import { EXTRA } from "@/lib/dict/extra";
import { gsap, useGSAP, MOTION_OK } from "@/lib/gsap";
import SectionHeading from "./SectionHeading";

const firstGrapheme = (s: string) =>
  typeof Intl !== "undefined" && "Segmenter" in Intl ? (new Intl.Segmenter(undefined, { granularity: "grapheme" }).segment(s)[Symbol.iterator]().next().value?.segment ?? s[0]) : Array.from(s)[0];

export default function Languages() {
  const { lang, setLang } = useI18n();
  const L = SITE[lang].langs;
  const x = EXTRA[lang].langs;
  const root = useRef<HTMLElement>(null);
  const nodes = useRef<(HTMLButtonElement | null)[]>([]);
  const [i, setI] = useState(() => Math.max(0, LANGS.findIndex((l) => l.code === lang)));
  const cur = LANGS[i];

  useEffect(() => setI(LANGS.findIndex((language) => language.code === lang)), [lang]);

  useGSAP(
    () => {
      const media = gsap.matchMedia();
      media.add(MOTION_OK, () => {
        gsap.from(".lg-eng, .lg-word, .lg-cap", { y: 9, opacity: 0.35, duration: 0.36, stagger: 0.04, ease: "power3.out" });
      });
      return () => media.revert();
    },
    { scope: root, dependencies: [i], revertOnUpdate: true },
  );

  const onKey = (e: React.KeyboardEvent) => {
    const d = ["ArrowDown", "ArrowRight"].includes(e.key) ? 1 : ["ArrowUp", "ArrowLeft"].includes(e.key) ? -1 : 0;
    if (!d && e.key !== "Home" && e.key !== "End") return;
    e.preventDefault();
    const n = e.key === "Home" ? 0 : e.key === "End" ? LANGS.length - 1 : (i + d + LANGS.length) % LANGS.length;
    setI(n);
    nodes.current[n]?.focus();
  };

  return (
    <section className="langs card on-dark" id="languages" aria-labelledby="langs-h" ref={root}>
      <div className="wrap">
        <SectionHeading id="langs-h" label={SITE[lang].nav.languages} title={L.title} description={L.sub} />

        <div className="lg">
          <div className="lg-stage" role="tabpanel" id="lg-panel" aria-labelledby={`lg-tab-${cur.code}`} lang={cur.html}>
            <AudioLines className="lg-wave" size={26} aria-hidden="true" />
            {cur.english !== cur.native && <p className="lg-eng" lang="en">{cur.english}</p>}
            <p className="lg-word">{cur.native}</p>
            <q className="lg-cap">{DICTS[cur.code].phone.caption}</q>
          </div>

          <div className="lg-controls">
            <div className="lg-nodes" role="tablist" aria-label={x.pick} aria-orientation="vertical" onKeyDown={onKey}>
              {LANGS.map((l, n) => (
                <button
                  key={l.code} ref={(el) => { nodes.current[n] = el; }} role="tab" id={`lg-tab-${l.code}`} className="lg-node" aria-selected={n === i} aria-controls="lg-panel"
                  tabIndex={n === i ? 0 : -1} onClick={() => setI(n)} lang={l.html}
                >
                  <span aria-hidden>{firstGrapheme(l.native)}</span>
                  {l.native}
                  <ArrowRight size={16} aria-hidden="true" />
                </button>
              ))}
            </div>
            <button className="btn btn-primary" disabled={cur.code === lang} onClick={() => setLang(cur.code)}>
              {cur.code === lang ? x.inUse : x.use}
            </button>
          </div>

          <p className="langs-note">{L.note}</p>
        </div>
      </div>
    </section>
  );
}
