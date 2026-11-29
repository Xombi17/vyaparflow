"use client";

import { DICTS, LANGS, useI18n } from "@/lib/i18n";
import { scrollToTarget } from "@/lib/scroll";
import { SITE } from "@/lib/dict/site";

export default function Languages() {
  const { lang, setLang } = useI18n();
  const L = SITE[lang].langs;
  const choose = (code: (typeof LANGS)[number]["code"]) => {
    setLang(code);
    scrollToTarget("#top");
  };

  return (
    <section className="langs card card-dark on-dark" id="languages">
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
