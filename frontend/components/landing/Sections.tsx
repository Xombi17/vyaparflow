"use client";

import { useEffect, useRef, useState } from "react";
import { Boxes, Languages, NotebookText, Palette, Repeat, Shirt, ShoppingBasket, Store } from "lucide-react";
import { gsap, ScrollTrigger, useGSAP, MOTION_OK } from "@/lib/gsap";
import { useI18n } from "@/lib/i18n";
import { SITE } from "@/lib/dict/site";
import { EXTRA } from "@/lib/dict/extra";
import { formatInr } from "@/lib/inventory";
import { SAMPLE_LEDGER, SAMPLE_PRODUCTS } from "@/lib/sample";
import { balanceOf } from "@/lib/demo/state";
import { scrollToY } from "@/lib/scroll";

const sugar = SAMPLE_PRODUCTS.find((p) => p.id === "s1")!;
const besan = SAMPLE_PRODUCTS.find((p) => p.id === "s5")!;
const salt = SAMPLE_PRODUCTS.find((p) => p.id === "s8")!;
const sharmaBefore = balanceOf(SAMPLE_LEDGER, "Sharmaji");

const PROBLEM_ICONS = [Boxes, NotebookText, Repeat, Languages];
const PROBLEM_ACCENTS = ["#6e2c33", "#a8681a", "#2f6b49", "#3c4f8a"];

/** The four problems as rounded accent cards that settle in as they scroll into view. */
export function Problems() {
  const { lang } = useI18n();
  const p = SITE[lang].problems;
  const root = useRef<HTMLElement>(null);

  useGSAP(
    () => {
      gsap.matchMedia().add(MOTION_OK, () => {
        gsap.from(".pb-card", {
          y: 48, autoAlpha: 0, duration: 0.9, ease: "power3.out", stagger: 0.12,
          scrollTrigger: { trigger: ".pb-slips", start: "top 85%", toggleActions: "play none none reverse" },
        });
      });
    },
    { scope: root, dependencies: [lang] },
  );

  return (
    <section className="problems card" id="problems" aria-labelledby="problems-h" ref={root}>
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

const chars = (t: string) =>
  typeof Intl !== "undefined" && "Segmenter" in Intl ? Array.from(new Intl.Segmenter(undefined, { granularity: "grapheme" }).segment(t), (x) => x.segment) : Array.from(t);

/** Core features: three cards on a dark panel. Their mini screens animate: the command types out, rows slide in, sync status cycles. */
export function ProductStory() {
  const { lang } = useI18n();
  const s = SITE[lang].product;
  const L = s.labels;
  const root = useRef<HTMLElement>(null);
  const [synced, setSynced] = useState(false);

  useEffect(() => {
    const el = root.current;
    if (!el || window.matchMedia("(prefers-reduced-motion: reduce)").matches) return;
    let visible = false;
    const io = new IntersectionObserver(([e]) => { visible = e.isIntersecting; }, { threshold: 0.3 });
    io.observe(el);
    const t = window.setInterval(() => { if (visible && !document.hidden) setSynced((v) => !v); }, 2400);
    return () => { clearInterval(t); io.disconnect(); };
  }, []);

  useGSAP(
    () => {
      gsap.matchMedia().add(MOTION_OK, () => {
        const cards = gsap.utils.toArray<HTMLElement>(".fc-card");
        const cmds = gsap.utils.toArray<HTMLElement>(".fc-card .st-cmd");
        const full = cmds.map((c) => c.textContent ?? "");
        cmds.forEach((c) => { c.textContent = ""; });
        const tl = gsap.timeline({ scrollTrigger: { trigger: ".fc-grid", start: "top 80%", toggleActions: "play none none none" }, defaults: { ease: "power3.out" } });
        tl.from(cards, { y: 70, opacity: 0, scale: 0.96, duration: 0.9, stagger: 0.15 })
          .from(".fc-card .st-r", { x: -22, opacity: 0, duration: 0.6, stagger: 0.09 }, 0.5);
        cmds.forEach((c, i) => {
          const g = chars(full[i]);
          const p = { n: 0 };
          tl.to(p, { n: g.length, duration: Math.max(0.8, g.length * 0.045), ease: "none", onUpdate: () => { c.textContent = g.slice(0, Math.round(p.n)).join(""); } }, 0.45 + i * 0.15);
        });
        return () => cmds.forEach((c, i) => { c.textContent = full[i]; });
      });
    },
    { scope: root, dependencies: [lang] },
  );

  return (
    <section ref={root} className="story card on-dark" id="product" aria-labelledby="story-h">
      <div className="wrap">
        <div className="sec-head">
          <span className="tag"><i /> {s.tag}</span>
          <h2 className="h-display h-section" id="story-h">{s.title}</h2>
        </div>

        <div className="fc-grid">
          <article className="fc-card">
            <div className="fc-top">
              <div className="st-ui" aria-hidden>
                <p className="st-cmd">{s.inventory.cmd}</p>
                <div className="st-tbl">
                  <div className="st-h"><span>{L.item}</span><span>{L.price}</span><span>{L.stock}</span></div>
                  <div className="st-r hl"><span>{sugar.nameEnglish}</span><span className="num">{formatInr(sugar.priceInr)}</span><span className="num">{sugar.stockQty} → {sugar.stockQty + 20} kg</span></div>
                  <div className="st-r"><span>{salt.nameEnglish}</span><span className="num">{formatInr(salt.priceInr)}</span><span className="num">{salt.stockQty} packet</span></div>
                </div>
              </div>
            </div>
            <div className="fc-body">
              <h3>{s.inventory.t}</h3>
              <p>{s.inventory.d}</p>
              <a className="d-link" href="#demo">{s.try}</a>
            </div>
          </article>

          <article className="fc-card">
            <div className="fc-top">
              <div className="st-ui" aria-hidden>
                <p className="st-cmd">{s.khaata.cmd}</p>
                <div className="st-tbl">
                  <div className="st-h"><span>{L.customer}</span><span /><span /></div>
                  <div className="st-r"><span>{L.before}</span><span /><span className="num">{formatInr(sharmaBefore)}</span></div>
                  <div className="st-r"><span>{L.added}</span><span /><span className="num">+ {formatInr(200)}</span></div>
                  <div className="st-r hl"><span>{L.after}</span><span /><span className="num">{formatInr(sharmaBefore + 200)}</span></div>
                </div>
              </div>
            </div>
            <div className="fc-body">
              <h3>{s.khaata.t}</h3>
              <p>{s.khaata.d}</p>
              <a className="d-link" href="#demo">{s.try}</a>
            </div>
          </article>

          <article className="fc-card">
            <div className="fc-top">
              <div className="st-ui" aria-hidden>
                <p className="st-cmd">{s.sync.cmd}</p>
                <div className="st-tbl">
                  <div className="st-r"><span>{sugar.nameEnglish}</span><span /><span className="pill ok">{L.synced}</span></div>
                  <div className="st-r"><span>{besan.nameEnglish}</span><span /><span className={`pill ${synced ? "ok" : "wait"}`}>{synced ? L.synced : L.saving}</span></div>
                  <div className="st-r"><span>{salt.nameEnglish}</span><span /><span className="pill idle">{L.offline}</span></div>
                </div>
              </div>
            </div>
            <div className="fc-body">
              <h3>{s.sync.t}</h3>
              <p>{s.sync.d}</p>
            </div>
          </article>
        </div>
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
      mm.add(MOTION_OK, () => {
        const ring = root.current!.querySelector<HTMLElement>(".ring")!;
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
        return () => { trigger.current = null; cards.forEach((c) => (c.style.opacity = "")); };
      });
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
          <div className="ring-dots" aria-hidden>
            {u.items.map((it, i) => (
              <button key={it.t} tabIndex={-1} aria-current={idx === i} onClick={() => go(i)} />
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
