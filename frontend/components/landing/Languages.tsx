"use client";

import { useRef } from "react";
import { DICTS, LANGS, useI18n } from "@/lib/i18n";
import { gsap, useGSAP, MOTION_OK } from "@/lib/gsap";
import { scrollToTarget } from "@/lib/scroll";
import { SITE } from "@/lib/dict/site";

export default function Languages() {
  const { lang, setLang } = useI18n();
  const L = SITE[lang].langs;
  const root = useRef<HTMLElement>(null);

  useGSAP(
    () => {
      const mm = gsap.matchMedia();
      mm.add(MOTION_OK, () => {
        gsap.from(".langs .sec-head > *", { y: 28, opacity: 0, stagger: 0.1, duration: 0.9, ease: "power3.out", scrollTrigger: { trigger: ".langs .sec-head", start: "top 85%", once: true } });
        gsap.from(".lang-card", { y: 50, opacity: 0, stagger: 0.09, duration: 0.8, ease: "power3.out", scrollTrigger: { trigger: ".lang-grid", start: "top 88%", once: true } });
      });
      mm.add(`${MOTION_OK} and (hover: hover)`, () => {
        gsap.utils.toArray<HTMLElement>(".lang-card").forEach((c) => {
          c.addEventListener("pointerenter", () => gsap.to(c, { y: -6, duration: 0.3, ease: "power2.out" }));
          c.addEventListener("pointerleave", () => gsap.to(c, { y: 0, duration: 0.4, ease: "power2.out" }));
        });
      });
    },
    { scope: root },
  );

  const choose = (code: (typeof LANGS)[number]["code"]) => {
    setLang(code);
    scrollToTarget("#top");
  };

  return (
    <section className="langs card card-dark on-dark" id="languages" ref={root}>
      <div className="wrap">
        <div className="sec-head">
          <span className="tag"><i /> {L.tag}</span>
          <h2 className="h-display h-section">{L.title}</h2>
          <p>{L.sub}</p>
        </div>
        <div className="lang-grid">
          {LANGS.map((l) => (
            <button key={l.code} className="lang-card" aria-pressed={l.code === lang} onClick={() => choose(l.code)} lang={l.html}>
              <small>{l.english}</small>
              <span className="nm">{l.native}</span>
              <q>{DICTS[l.code].phone.caption}</q>
            </button>
          ))}
        </div>
        <p className="langs-note">{L.note}</p>
      </div>
    </section>
  );
}
