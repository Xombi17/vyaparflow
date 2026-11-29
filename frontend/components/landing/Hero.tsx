"use client";

import Image from "next/image";
import Link from "next/link";
import { Languages, MonitorSmartphone, ShieldCheck } from "lucide-react";
import { useAuth } from "@/lib/auth";
import { EXTRA } from "@/lib/dict/extra";
import { useI18n } from "@/lib/i18n";
import { INTRO } from "./intro-copy";

const CHIP_ICONS = [Languages, ShieldCheck, MonitorSmartphone];

/** Circuit traces behind the hero. One half is drawn and mirrored; the glowing lines pass under the phone. */
function Circuit() {
  const sideTrace = "M0 486H150l20-20h160l20-20h120";
  const half = (
    <>
      <path className="tr" pathLength={1} d="M0 238H186l14 14v126" />
      <path className="tr" pathLength={1} d="M0 292H296v178" />
      <path className="tr" pathLength={1} d="M0 402H112l22-22h166" />
      <path className="tr" d={sideTrace} />
      <path className="glow glow-trace" pathLength={1000} d={sideTrace} />
      <path className="tr" pathLength={1} d="M0 566H64l24 24h150" />
      <circle className="nd" cx="137" cy="290" r="9" />
      <circle className="nd" cx="296" cy="470" r="4" />
      <circle className="nd" cx="470" cy="446" r="4" />
      <rect className="nd" x="146" y="378" width="18" height="34" rx="6" />
    </>
  );
  return (
    <svg className="hero-circuit" viewBox="0 0 1440 900" preserveAspectRatio="none" aria-hidden focusable="false">
      <g>{half}</g>
      <g data-mirrored transform="translate(1440 0) scale(-1 1)">{half}</g>
      <path className="gbase" d="M0 742C300 742 520 656 760 646S1200 566 1440 546" />
      <path className="gbase" d="M0 812C300 800 600 706 900 696S1250 626 1440 616" />
      <path className="glow" pathLength={1000} d="M0 742C300 742 520 656 760 646S1200 566 1440 546" />
      <path className="glow g2" pathLength={1000} d="M0 812C300 800 600 706 900 696S1250 626 1440 616" />
    </svg>
  );
}

export default function Hero() {
  const { lang } = useI18n();
  const { mode } = useAuth();
  const { headline, summary, actions } = INTRO[lang];
  const { chips, openDash } = EXTRA[lang].hero;

  return (
    <section className="launch-hero" id="top" aria-labelledby="launch-heading">
      <Circuit />
      <div className="launch-copy">
        <h1 id="launch-heading">
          <span>{headline[0]}</span> {headline[1]} <em>{headline[2]}</em>
        </h1>
        <p className="launch-summary">{summary}</p>
        <div className="launch-actions">
          {mode === "user" ? (
            <Link className="btn btn-primary" href="/dashboard">{openDash}</Link>
          ) : mode === "loading" ? (
            <Link className="btn btn-primary" href="/dashboard" style={{ visibility: "hidden" }} tabIndex={-1} aria-hidden="true">{openDash}</Link>
          ) : (
            <a className="btn btn-primary" href="#demo">{actions[0]}</a>
          )}
          <a className="btn btn-light" href="https://github.com/Xombi17/vyaparflow/releases/latest">{actions[1]}</a>
        </div>
      </div>
      <div className="launch-stage">
        <Image
          className="launch-device"
          src="/landing/hero-phone-daylight.webp"
          alt="Hands holding a bronze-edged phone with Vyapar Flow’s voice interface open"
          width={1536}
          height={1024}
          sizes="(max-width: 680px) 95vw, 850px"
          loading="eager"
          fetchPriority="high"
        />
        <ul className="hero-chips">
          {chips.map(({ t, d }, index) => {
            const Icon = CHIP_ICONS[index];
            return (
              <li key={t} className="chip">
                <span className="chip-ico"><Icon size={17} aria-hidden="true" /></span>
                <span className="chip-tx"><b>{t}</b><small>{d}</small></span>
              </li>
            );
          })}
        </ul>
      </div>
    </section>
  );
}
