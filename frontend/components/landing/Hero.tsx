"use client";

import Link from "next/link";
import { useRef } from "react";
import { Languages, MonitorSmartphone, ShieldCheck } from "lucide-react";
import { useI18n } from "@/lib/i18n";
import { SITE } from "@/lib/dict/site";
import { EXTRA } from "@/lib/dict/extra";
import { useAuth } from "@/lib/auth";
import { gsap, useGSAP, MOTION_OK } from "@/lib/gsap";
import PhoneMock from "./PhoneMock";

const words = (s: string) =>
  s.split(" ").map((w, i, a) => (
    <span className="line" key={i}>
      <span>{w}{i < a.length - 1 ? " " : ""}</span>
    </span>
  ));

const CHIP_ICONS = [Languages, ShieldCheck, MonitorSmartphone];

/** Circuit traces behind the hero. One half is drawn and mirrored; the glowing lines pass under the phone. */
function Circuit() {
  const half = (
    <>
      <path className="tr" pathLength={1} d="M0 238H186l14 14v126" />
      <path className="tr" pathLength={1} d="M0 292H296v178" />
      <path className="tr" pathLength={1} d="M0 402H112l22-22h166" />
      <path className="tr" pathLength={1} d="M0 486H150l20-20h160l20-20h120" />
      <path className="tr" pathLength={1} d="M0 566H64l24 24h150" />
      <circle className="nd" cx="137" cy="290" r="9" />
      <circle className="nd" cx="296" cy="470" r="4" />
      <circle className="nd" cx="470" cy="446" r="4" />
      <rect className="nd" x="146" y="378" width="18" height="34" rx="6" />
    </>
  );
  return (
    <svg className="hero-circuit" viewBox="0 0 1440 900" preserveAspectRatio="xMidYMid slice" aria-hidden focusable="false">
      <g>{half}</g>
      <g transform="translate(1440 0) scale(-1 1)">{half}</g>
      <path className="gbase" d="M0 742C300 742 520 656 760 646S1200 566 1440 546" />
      <path className="gbase" d="M0 812C300 800 600 706 900 696S1250 626 1440 616" />
      <path className="glow" pathLength={1000} d="M0 742C300 742 520 656 760 646S1200 566 1440 546" />
      <path className="glow g2" pathLength={1000} d="M0 812C300 800 600 706 900 696S1250 626 1440 616" />
    </svg>
  );
}

export default function Hero() {
  const { lang } = useI18n();
  const h = SITE[lang].hero;
  const x = EXTRA[lang].hero;
  const { mode } = useAuth();
  const signedIn = mode === "user";
  const root = useRef<HTMLElement>(null);

  useGSAP(
    () => {
      const mm = gsap.matchMedia();
      mm.add(MOTION_OK, () => {
        const tl = gsap.timeline({ defaults: { ease: "power4.out" } });
        tl.fromTo(".hero-circuit .tr", { strokeDashoffset: 1 }, { strokeDashoffset: 0, duration: 2.2, stagger: 0.08, ease: "power2.out" })
          .from(".hero-badge", { y: 16, opacity: 0, duration: 0.7 }, 0.1)
          .from(".hero-h1 .line > span", { yPercent: 115, duration: 1.1, stagger: 0.07 }, 0.3)
          .from(".hero-sub, .hero-cta", { y: 18, opacity: 0, duration: 0.8, stagger: 0.1 }, 0.9)
          .from(".hero-stage-tilt", { yPercent: 14, opacity: 0, duration: 1.3, ease: "expo.out" }, 1)
          .from(".hero-chips li", { y: 30, opacity: 0, scale: 0.92, duration: 0.8, stagger: 0.12 }, 1.5);
        // Chips drift gently. The phone is not moved on scroll, so nothing can slide over the text.
        gsap.utils.toArray<HTMLElement>(".hero-chips li > div").forEach((el, i) => {
          gsap.to(el, { y: i % 2 ? 7 : -7, duration: 2.6 + i * 0.4, repeat: -1, yoyo: true, ease: "sine.inOut" });
        });
      });
    },
    { scope: root, dependencies: [lang] },
  );

  return (
    <section className="hero card" ref={root} id="top">
      <Circuit />
      <div className="hero-top">
        <p className="hero-badge">{h.badge}</p>
        <h1 className="h-display hero-h1" key={lang}>
          {words(h.a)}
          <br />
          <span className="muted" style={{ display: "contents" }}>{words(h.b)}</span>
        </h1>
        <p className="hero-sub">{h.sub}</p>
        <div className="hero-cta">
          {signedIn ? (
            <Link className="btn btn-primary" href="/dashboard">{x.openDash}</Link>
          ) : (
            <a className="btn btn-primary" href="#demo">{h.cta1}</a>
          )}
          <a className="btn btn-light" href="#how">{h.cta2}</a>
        </div>
      </div>

      <div className="hero-stage-wrap">
        <div className="hero-crop">
          <div className="hero-stage-tilt">
            <div className="hero-tilt3d">
              <PhoneMock />
            </div>
          </div>
        </div>
        <ul className="hero-chips" aria-label={h.badge}>
          {x.chips.map((c, i) => {
            const Icon = CHIP_ICONS[i];
            return (
              <li key={c.t}>
                <div className="chip">
                  <span className="chip-ico" aria-hidden><Icon size={18} strokeWidth={1.8} /></span>
                  <span className="chip-tx"><b>{c.t}</b><small>{c.d}</small></span>
                </div>
              </li>
            );
          })}
        </ul>
      </div>
    </section>
  );
}
