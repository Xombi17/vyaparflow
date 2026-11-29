"use client";

import { useRef } from "react";
import { gsap, useGSAP, MOTION_OK } from "@/lib/gsap";
import { useI18n } from "@/lib/i18n";
import { SITE } from "@/lib/dict/site";
import { formatInr } from "@/lib/inventory";
import { SAMPLE_LEDGER, SAMPLE_PRODUCTS } from "@/lib/sample";
import { balanceOf } from "@/lib/demo/state";

const sugar = SAMPLE_PRODUCTS.find((p) => p.id === "s1")!;
const besan = SAMPLE_PRODUCTS.find((p) => p.id === "s5")!;
const salt = SAMPLE_PRODUCTS.find((p) => p.id === "s8")!;
const sharmaBefore = balanceOf(SAMPLE_LEDGER, "Sharmaji");

export function Problems() {
  const { lang } = useI18n();
  const p = SITE[lang].problems;
  return (
    <section className="problems card card-cream" id="problems" aria-labelledby="problems-h">
      <div className="wrap">
        <div className="sec-head">
          <span className="tag"><i /> {p.tag}</span>
          <h2 className="h-display h-section" id="problems-h">{p.title}</h2>
        </div>
        <ul className="pb-list">
          {p.items.map((it, i) => (
            <li key={i}>
              <span className="pb-n" aria-hidden>{String(i + 1).padStart(2, "0")}</span>
              <h3>{it.t}</h3>
              <p>{it.d}</p>
            </li>
          ))}
        </ul>
      </div>
    </section>
  );
}

export function ProductStory() {
  const { lang } = useI18n();
  const s = SITE[lang].product;
  const L = s.labels;
  const root = useRef<HTMLElement>(null);
  useGSAP(() => {
    const mm = gsap.matchMedia();
    mm.add(MOTION_OK, () => {
      gsap.utils.toArray<HTMLElement>(".st-row").forEach((row) => {
        const timeline = gsap.timeline({
          scrollTrigger: { trigger: row, start: "top 85%", toggleActions: "play none none reverse" },
          defaults: { ease: "power4.out" },
        });
        timeline.from(row.querySelector(".st-ui"), { y: 55, scale: 0.94, opacity: 0.45, duration: 1 })
          .from(row.querySelector(".st-cmd"), { x: -30, opacity: 0.35, duration: 0.7 }, 0.15)
          .from(row.querySelectorAll(".st-r"), { y: 22, opacity: 0.35, stagger: 0.15, duration: 0.7 }, 0.55);
      });
    });
  }, { scope: root });
  return (
    <section ref={root} className="story card" id="product" aria-labelledby="story-h">
      <div className="wrap">
        <div className="sec-head">
          <span className="tag"><i /> {s.tag}</span>
          <h2 className="h-display h-section" id="story-h">{s.title}</h2>
        </div>

        <article className="st-row">
          <div className="st-copy">
            <h3>{s.inventory.t}</h3>
            <p>{s.inventory.d}</p>
            <a className="d-link" href="#demo">{s.try}</a>
          </div>
          <div className="st-ui" aria-hidden>
            <p className="st-cmd">{s.inventory.cmd}</p>
            <div className="st-tbl">
              <div className="st-h"><span>{L.item}</span><span>{L.price}</span><span>{L.stock}</span></div>
              <div className="st-r hl"><span>{sugar.nameEnglish}</span><span className="num">{formatInr(sugar.priceInr)}</span><span className="num">{sugar.stockQty} → {sugar.stockQty + 20} kg</span></div>
              <div className="st-r"><span>{salt.nameEnglish}</span><span className="num">{formatInr(salt.priceInr)}</span><span className="num">{salt.stockQty} packet</span></div>
            </div>
          </div>
        </article>

        <article className="st-row rev">
          <div className="st-copy">
            <h3>{s.khaata.t}</h3>
            <p>{s.khaata.d}</p>
            <a className="d-link" href="#demo">{s.try}</a>
          </div>
          <div className="st-ui" aria-hidden>
            <p className="st-cmd">{s.khaata.cmd}</p>
            <div className="st-tbl">
              <div className="st-h"><span>{L.customer}</span><span /><span /></div>
              <div className="st-r"><span>{L.before}</span><span /><span className="num">{formatInr(sharmaBefore)}</span></div>
              <div className="st-r"><span>{L.added}</span><span /><span className="num">+ {formatInr(200)}</span></div>
              <div className="st-r hl"><span>{L.after}</span><span /><span className="num">{formatInr(sharmaBefore + 200)}</span></div>
            </div>
          </div>
        </article>

        <article className="st-row">
          <div className="st-copy">
            <h3>{s.sync.t}</h3>
            <p>{s.sync.d}</p>
          </div>
          <div className="st-ui" aria-hidden>
            <p className="st-cmd">{s.sync.cmd}</p>
            <div className="st-tbl">
              <div className="st-r"><span>{sugar.nameEnglish}</span><span /><span className="pill ok">{L.synced}</span></div>
              <div className="st-r"><span>{besan.nameEnglish}</span><span /><span className="pill wait">{L.saving}</span></div>
              <div className="st-r"><span>{salt.nameEnglish}</span><span /><span className="pill idle">{L.offline}</span></div>
            </div>
          </div>
        </article>
      </div>
    </section>
  );
}

export function UseCases() {
  const { lang } = useI18n();
  const u = SITE[lang].uses;
  return (
    <section className="uses card card-cream" id="uses" aria-labelledby="uses-h">
      <div className="wrap">
        <div className="sec-head">
          <span className="tag"><i /> {u.tag}</span>
          <h2 className="h-display h-section" id="uses-h">{u.title}</h2>
        </div>
        <ul className="us-grid">
          {u.items.map((it) => (
            <li key={it.t}><h3>{it.t}</h3><p>{it.d}</p></li>
          ))}
        </ul>
      </div>
    </section>
  );
}

export function Status() {
  const { lang } = useI18n();
  const s = SITE[lang].status;
  return (
    <section className="status card card-dark on-dark" id="status" aria-labelledby="status-h">
      <div className="wrap">
        <div className="sec-head">
          <span className="tag"><i /> {s.tag}</span>
          <h2 className="h-display h-section" id="status-h">{s.title}</h2>
          <p>{s.sub}</p>
        </div>
        <div className="sx-grid">
          {s.cols.map((c) => (
            <div key={c.h} className={`sx-col ${c.tone}`}>
              <h3><i aria-hidden /> {c.h}</h3>
              <ul>{c.items.map((it) => <li key={it}>{it}</li>)}</ul>
            </div>
          ))}
        </div>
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
