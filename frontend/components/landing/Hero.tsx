"use client";

import { useRef } from "react";
import { useI18n } from "@/lib/i18n";
import { gsap, useGSAP, ScrollTrigger, MOTION_OK } from "@/lib/gsap";
import PhoneMock from "./PhoneMock";

function Donut({ pct }: { pct: number }) {
  const r = 14;
  const c = 2 * Math.PI * r;
  return (
    <svg width="38" height="38" viewBox="0 0 38 38" aria-hidden>
      <circle cx="19" cy="19" r={r} fill="none" stroke="rgba(255,255,255,.15)" strokeWidth="5" />
      <circle className="donut-arc" cx="19" cy="19" r={r} fill="none" stroke="#e6a3a0" strokeWidth="5" strokeLinecap="round" strokeDasharray={c} strokeDashoffset={c * (1 - pct)} transform="rotate(-90 19 19)" />
    </svg>
  );
}

const words = (s: string) =>
  s.split(" ").map((w, i, a) => (
    <span className="line" key={i}>
      <span>{w}{i < a.length - 1 ? " " : ""}</span>
    </span>
  ));

export default function Hero() {
  const { t, lang } = useI18n();
  const root = useRef<HTMLElement>(null);
  const tilt = useRef<HTMLDivElement>(null);

  // Entrance sequence (once)
  useGSAP(
    () => {
      const mm = gsap.matchMedia();
      mm.add(MOTION_OK, () => {
        const tl = gsap.timeline({ defaults: { ease: "power4.out" } });
        tl.from(".hero-badge", { y: 16, opacity: 0, duration: 0.7 })
          .from(".hero-h1 .line > span", { yPercent: 115, duration: 1.1, stagger: 0.07 }, "-=0.4")
          .from(".hero-sub, .hero-cta", { y: 18, opacity: 0, duration: 0.8, stagger: 0.1 }, "-=0.7")
          .from(".hero-stage-tilt", { yPercent: 28, opacity: 0, duration: 1.4, ease: "expo.out" }, "-=1")
          .from(".hero-glow", { scale: 0.6, opacity: 0, duration: 1.6 }, "<")
          .from(".hero-side", { y: 24, opacity: 0, duration: 0.9 }, "-=0.8")
          .from(".widget", { y: 40, opacity: 0, duration: 0.9, stagger: 0.12 }, "<0.1")
          .from(".donut-arc", { strokeDashoffset: 88, duration: 1.4, ease: "power2.out" }, "<0.2");
        // Scroll parallax: hand drifts up, text drifts slower
        gsap.to(".hero-stage-wrap", { yPercent: -10, ease: "none", scrollTrigger: { trigger: root.current, start: "top top", end: "bottom top", scrub: true } });
        gsap.to(".hero-top", { yPercent: 14, opacity: 0.4, ease: "none", scrollTrigger: { trigger: root.current, start: "top top", end: "bottom top", scrub: true } });
      });
      return () => ScrollTrigger.refresh();
    },
    { scope: root },
  );

  // Pointer tilt (fine pointers only)
  useGSAP(
    () => {
      const mm = gsap.matchMedia();
      mm.add(`${MOTION_OK} and (hover: hover) and (pointer: fine)`, () => {
        const el = root.current!;
        const rx = gsap.quickTo(tilt.current, "rotationX", { duration: 0.8, ease: "power3" });
        const ry = gsap.quickTo(tilt.current, "rotationY", { duration: 0.8, ease: "power3" });
        const move = (e: PointerEvent) => {
          const b = el.getBoundingClientRect();
          ry(((e.clientX - b.left) / b.width - 0.5) * 10);
          rx(-((e.clientY - b.top) / b.height - 0.5) * 6);
        };
        const leave = () => (rx(0), ry(0));
        el.addEventListener("pointermove", move);
        el.addEventListener("pointerleave", leave);
        return () => {
          el.removeEventListener("pointermove", move);
          el.removeEventListener("pointerleave", leave);
        };
      });
    },
    { scope: root },
  );

  return (
    <section className="hero card card-cream" ref={root} id="top">
      <div className="hero-bg" aria-hidden />
      <div className="hero-glow" aria-hidden />
      <div className="hero-top">
        <p className="hero-badge">
          <b aria-hidden>
            <svg width="10" height="10" viewBox="0 0 24 24" fill="#fff"><path d="M12 2l2.4 7.6H22l-6.2 4.5 2.4 7.6L12 17.2 5.8 21.7l2.4-7.6L2 9.6h7.6z" /></svg>
          </b>
          {t.hero.badge}
        </p>
        <h1 className="h-display hero-h1" key={lang}>
          {words(t.hero.a)}
          <br />
          <span className="muted" style={{ display: "contents" }}>{words(t.hero.b)}</span>
        </h1>
        <p className="hero-sub">{t.hero.sub}</p>
        <div className="hero-cta">
          <a className="btn btn-primary" href="/dashboard?demo=1" data-magnetic>{t.hero.cta1}</a>
          <a className="btn btn-light" href="#features" data-magnetic>{t.hero.cta2}</a>
        </div>
        <p className="hero-side">
          <small>/ VyaparFlow</small>
          {t.hero.side}
        </p>
      </div>

      <div className="hero-stage-wrap">
        <div className="hero-stage-tilt" ref={tilt}>
          <PhoneMock />
        </div>
      <div className="hero-widgets">
        <div className="widget">
          <small>{t.widgets.w1}</small>
          <strong>₹1,240</strong>
          <Donut pct={0.62} />
          <em>{t.widgets.w1s}</em>
          <span className="sample">{t.widgets.sample}</span>
        </div>
        <div className="widget">
          <small>{t.widgets.w2}</small>
          <strong>128</strong>
          <Donut pct={0.88} />
          <em>{t.widgets.w2s}</em>
          <span className="sample">{t.widgets.sample}</span>
        </div>
      </div>
      </div>
    </section>
  );
}
