"use client";

import { useRef } from "react";
import { useI18n } from "@/lib/i18n";
import { gsap, useGSAP, MOTION_OK } from "@/lib/gsap";

function graphemes(s: string) {
  if (typeof Intl !== "undefined" && "Segmenter" in Intl) {
    return Array.from(new Intl.Segmenter(undefined, { granularity: "grapheme" }).segment(s), (x) => x.segment);
  }
  return Array.from(s);
}

const BARS = [38, 55, 46, 72, 60, 90, 66];

/**
 * Phone mockup with four screens (voice, draft, saved, synced).
 * `active` crossfades between them; screen 0 types out the spoken caption on a loop.
 */
export default function PhoneMock({ active = 0, float = true }: { active?: number; float?: boolean }) {
  const { t } = useI18n();
  const root = useRef<HTMLDivElement>(null);
  const prev = useRef(0);
  const caption = t.phone.caption;
  const name = t.phone.entry.split("·")[0].trim();

  // Ambient motion: waveform, rings, gentle float
  useGSAP(
    () => {
      const mm = gsap.matchMedia();
      mm.add(MOTION_OK, () => {
        gsap.utils.toArray<HTMLElement>(".bars span").forEach((bar, i) => {
          gsap.to(bar, { scaleY: () => gsap.utils.random(0.35, 1), duration: gsap.utils.random(0.25, 0.5), repeat: -1, yoyo: true, ease: "sine.inOut", delay: i * 0.04 });
        });
        gsap.fromTo(".ring", { scale: 1, opacity: 0.7 }, { scale: 1.9, opacity: 0, duration: 1.8, repeat: -1, stagger: 0.6, ease: "power1.out" });
        if (float) gsap.to(".phone", { y: -10, duration: 2.8, repeat: -1, yoyo: true, ease: "sine.inOut" });
      });
    },
    { scope: root },
  );

  // Voice screen script; restarts when the language changes
  useGSAP(
    () => {
      const q = gsap.utils.selector(root);
      const text = q(".cap-text")[0] as HTMLElement;
      const chars = graphemes(caption);
      const mm = gsap.matchMedia();

      mm.add("(prefers-reduced-motion: reduce)", () => {
        text.textContent = caption;
        gsap.set(q(".result"), { autoAlpha: 1, y: 0 });
        gsap.set(q(".caret, .bars, .scr-status"), { autoAlpha: 0 });
      });

      mm.add(MOTION_OK, () => {
        const typed = { n: 0 };
        text.textContent = "";
        const tl = gsap.timeline({ repeat: -1, repeatDelay: 0.4, delay: 0.9 });
        tl.set(q(".result"), { autoAlpha: 0, y: 30 })
          .set(q(".caret, .bars, .scr-status"), { autoAlpha: 1 })
          .set(q(".orb"), { scale: 1 })
          .to(q(".orb"), { scale: 1.18, duration: 0.35, ease: "back.out(3)" })
          .to(typed, {
            n: chars.length,
            duration: Math.max(1.4, chars.length * 0.075),
            ease: "none",
            onUpdate: () => {
              text.textContent = chars.slice(0, Math.round(typed.n)).join("");
            },
          }, "+=0.35")
          .to(q(".bars"), { scaleY: 0.15, duration: 0.3 }, "+=0.15")
          .to(q(".caret, .scr-status"), { autoAlpha: 0, duration: 0.2 }, "<")
          .to(q(".orb"), { scale: 1, duration: 0.3 }, "<")
          .to(q(".result"), { autoAlpha: 1, y: 0, duration: 0.6, ease: "back.out(1.6)" })
          .fromTo(q(".tick"), { strokeDashoffset: 24 }, { strokeDashoffset: 0, duration: 0.4, ease: "power2.out" }, "-=0.2")
          .to({}, { duration: 2.6 })
          .to(q(".result"), { autoAlpha: 0, y: -12, duration: 0.35 })
          .to(text, { autoAlpha: 0, duration: 0.3 }, "<")
          .set(text, { autoAlpha: 1 })
          .set(q(".bars"), { scaleY: 1 });
        return () => tl.kill();
      });

      return () => mm.revert();
    },
    { scope: root, dependencies: [caption], revertOnUpdate: true },
  );

  // Crossfade between screens
  useGSAP(
    () => {
      const q = gsap.utils.selector(root);
      const from = prev.current;
      if (from === active) return;
      prev.current = active;
      const dir = active > from ? 1 : -1;
      const out = q(`.layer[data-layer="${from}"]`);
      const inn = q(`.layer[data-layer="${active}"]`);
      const mm = gsap.matchMedia();
      mm.add(MOTION_OK, () => {
        gsap.killTweensOf([out, inn]);
        gsap.to(out, { autoAlpha: 0, yPercent: -4 * dir, filter: "blur(6px)", duration: 0.45, ease: "power2.in" });
        gsap.fromTo(inn, { autoAlpha: 0, yPercent: 6 * dir, filter: "blur(8px)" }, { autoAlpha: 1, yPercent: 0, filter: "blur(0px)", duration: 0.7, delay: 0.25, ease: "power3.out" });
        gsap.from(gsap.utils.toArray(inn[0]?.querySelectorAll("[data-in]") ?? []), { y: 22, opacity: 0, stagger: 0.08, duration: 0.6, delay: 0.4, ease: "power3.out" });
        if (active === 3) gsap.from(q(".sync-chart span"), { scaleY: 0, stagger: 0.05, duration: 0.7, delay: 0.5, ease: "back.out(1.5)" });
        gsap.fromTo(q(".phone"), { scale: 0.975 }, { scale: 1, duration: 0.8, ease: "elastic.out(1, 0.6)" });
      });
      mm.add("(prefers-reduced-motion: reduce)", () => {
        gsap.set(out, { autoAlpha: 0 });
        gsap.set(inn, { autoAlpha: 1 });
      });
    },
    { scope: root, dependencies: [active] },
  );

  return (
    <div className="phone-box" ref={root}>
      <div className="phone">
        <div className="notch" />
        <div className="screen">
          {/* iOS status bar and home indicator (decorative) */}
          <div className="ios-status" aria-hidden>
            <span className="ios-time">9:41</span>
            <span className="ios-icons">
              <svg viewBox="0 0 18 12" fill="currentColor"><rect x="0" y="8" width="3" height="4" rx="1" /><rect x="5" y="5.5" width="3" height="6.5" rx="1" /><rect x="10" y="3" width="3" height="9" rx="1" /><rect x="15" y="0" width="3" height="12" rx="1" /></svg>
              <svg viewBox="0 0 17 12" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round"><path d="M1.5 4.2a10 10 0 0 1 14 0M4 7a6.4 6.4 0 0 1 9 0" /><circle cx="8.5" cy="10" r="1.2" fill="currentColor" stroke="none" /></svg>
              <svg viewBox="0 0 27 12" fill="none"><rect x="0.6" y="0.6" width="22" height="10.8" rx="3.2" stroke="currentColor" strokeOpacity=".5" strokeWidth="1.1" /><rect x="2.2" y="2.2" width="17.5" height="7.6" rx="2" fill="currentColor" /><path d="M24.4 4v4c.9-.3 1.5-1.1 1.5-2s-.6-1.7-1.5-2z" fill="currentColor" fillOpacity=".5" /></svg>
            </span>
          </div>
          <div className="ios-home" aria-hidden />
          {/* 0 · voice */}
          <div className="layer" data-layer="0" aria-live="polite">
            <div className="scr-brand"><i /> Vyapar Flow</div>
            <div className="scr-status">
              <span>{t.phone.listening}</span>
            </div>
            <div className="orb-wrap">
              <span className="ring" />
              <span className="ring" />
              <span className="orb" />
            </div>
            <div className="bars" aria-hidden>
              {Array.from({ length: 15 }, (_, i) => (
                <span key={i} />
              ))}
            </div>
            <div className="bubble">
              <small>{t.features.ui.heard}</small>
              <p>
                <span className="cap-text">{caption}</span>
                <span className="caret" aria-hidden />
              </p>
            </div>
            <div className="result" style={{ opacity: 0 }}>
              <span className="av">{name.charAt(0)}</span>
              <div>
                <b>{t.phone.entry}</b>
                <span>
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="3" strokeLinecap="round" strokeLinejoin="round" style={{ width: "calc(2.4 * var(--u))", height: "calc(2.4 * var(--u))" }}>
                    <path className="tick" d="M4 12.5l5 5L20 6.5" strokeDasharray="24" />
                  </svg>
                  {t.phone.saved}
                </span>
              </div>
            </div>
            <div className="mic" aria-hidden>
              <svg viewBox="0 0 24 24" fill="none" stroke="#fff" strokeWidth="2" strokeLinecap="round">
                <rect x="9" y="3" width="6" height="12" rx="3" />
                <path d="M5 11a7 7 0 0 0 14 0M12 18v3" />
              </svg>
            </div>
          </div>

          {/* 1 · draft */}
          <div className="layer" data-layer="1" aria-hidden={active !== 1}>
            <div className="scr-brand"><i /> Vyapar Flow</div>
            <div className="draft">
              <small data-in>{t.features.ui.heard}</small>
              <p className="q" data-in>“{caption}”</p>
              <div className="draft-card" data-in>
                <span className="av">{name.charAt(0)}</span>
                <div>
                  <b>{name}</b>
                  <em>₹20</em>
                </div>
              </div>
              <div className="draft-btn" data-in>{t.phone.confirm}</div>
            </div>
          </div>

          <div className="layer" data-layer="2" aria-hidden={active !== 2}>
            <div className="scr-brand"><i /> Vyapar Flow</div>
            <div className="phone-saved">
              <span aria-hidden="true">✓</span>
              <strong data-in>{t.phone.saved}</strong>
              <p data-in>{t.phone.entry}</p>
            </div>
          </div>

          {/* 3 · synced */}
          <div className="layer" data-layer="3" aria-hidden={active !== 3}>
            <div className="scr-brand"><i /> Vyapar Flow</div>
            <div className="sync-head" data-in>
              <small>{t.widgets.w1}</small>
              <strong>₹1,240</strong>
            </div>
            <div className="sync-chart" aria-hidden>
              {BARS.map((h, i) => (
                <span key={i} style={{ height: `${h}%` }} />
              ))}
            </div>
            <div className="sync-list">
              <div className="sync-row new" data-in><span>{name}</span><span>+₹20</span><span className="pill ok">{t.features.ui.synced}</span></div>
              <div className="sync-row" data-in><span>Cheeni</span><span>₹45</span><span className="pill ok">{t.features.ui.synced}</span></div>
              <div className="sync-row" data-in><span>Besan</span><span>₹78</span><span className="pill wait">{t.features.ui.pending}</span></div>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
