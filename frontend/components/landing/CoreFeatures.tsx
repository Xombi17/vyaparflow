"use client";

import { useId } from "react";
import { AudioWaveform, ChevronLeft, Cpu, FileText, Mic, Package, ScanLine } from "lucide-react";
import { useI18n } from "@/lib/i18n";
import { INTRO } from "./intro-copy";
import SpecularButton from "./SpecularButton/SpecularButton";

const SECTION_LABEL = {
  className: "launch-label",
  size: "sm",
  radius: 18,
  tint: "#edbc8a",
  tintOpacity: 0.1,
  textColor: "#fff0dc",
  lineColor: "#f7d6a4",
  baseColor: "#ae805c",
  autoAnimate: true,
  speed: 0.8,
  proximity: 140,
} as const;

export function About() {
  const { lang } = useI18n();
  const { about, stats } = INTRO[lang];

  const words = `${about[2]} ${about[3]}`.split(/\s+/);

  return (
    <section className="launch-about on-dark" id="about" aria-labelledby="about-title">
      <div className="wrap">
        <h2 id="about-title">
          <SpecularButton as="span" {...SECTION_LABEL}>
            <AudioWaveform size={17} aria-hidden="true" />{about[0]}
          </SpecularButton>
        </h2>
        <p className="launch-statement">
          {about[1]}{" "}
          {words.map((word, index) => (
            <span className="launch-word" key={index}>{word}{index < words.length - 1 ? " " : ""}</span>
          ))}
        </p>
        <dl className="launch-stats">
          {stats.map(([value, label]) => (
            <div key={value}>
              <dt>{value}</dt>
              <dd>{label}</dd>
            </div>
          ))}
        </dl>
      </div>
    </section>
  );
}

const waveHeights = [4, 9, 6, 14, 23, 13, 29, 44, 31, 54, 35, 23, 38, 23, 15, 18, 9, 11, 5];

function VoicePreview() {
  const phrase = "Ramesh ka ₹500 ka bill banao";

  return (
    <div className="fc-device fc-voice" lang="en">
      <Mic className="fc-mic" size={17} />
      <p aria-label={`“${phrase}”`}>“{Array.from(phrase, (character, index) => <span key={index} aria-hidden="true">{character}</span>)}”</p>
      <div className="fc-orb">
        <svg viewBox="0 0 100 60" fill="none" focusable="false">
          {waveHeights.map((height, index) => (
            <line key={index} x1={5 + index * 5} x2={5 + index * 5} y1={30 - height / 2} y2={30 + height / 2} style={{ animationDelay: `${index * -0.08}s` }} />
          ))}
        </svg>
      </div>
      <span className="fc-mini-pill">Hindi / Hinglish</span>
    </div>
  );
}

function GstPreview() {
  const gradient = useId();
  return (
    <div className="fc-bill" lang="en">
      <div className="fc-sheet">
        <strong>Transactions</strong>
        <dl>
          <div><dt>Subtotal</dt><dd>₹500.00</dd></div>
          <div><dt>CGST</dt><dd>₹12.50</dd></div>
          <div><dt>SGST</dt><dd>₹12.50</dd></div>
          <div><dt>Total</dt><dd>₹525.00</dd></div>
        </dl>
      </div>
      <span className="fc-pdf"><FileText size={16} /> PDF</span>
      <div className="fc-graph">
        <span>Sales</span>
        <svg viewBox="0 0 120 54" fill="none" focusable="false">
          <defs><linearGradient id={gradient} x1="0" y1="0" x2="0" y2="1"><stop stopColor="#ba7268" stopOpacity=".8" /><stop offset="1" stopColor="#ba7268" stopOpacity="0" /></linearGradient></defs>
          <path d="M0 48L18 32L32 35L48 22L62 28L78 14L92 17L119 2V54H0Z" fill={`url(#${gradient})`} />
          <path d="M0 48L18 32L32 35L48 22L62 28L78 14L92 17L119 2" className="fc-trend" pathLength="1" stroke="#e8a598" strokeWidth="1.5" strokeLinejoin="round" />
        </svg>
      </div>
    </div>
  );
}

function InventoryPreview() {
  return (
    <div className="fc-device fc-inventory" lang="en">
      <div className="fc-device-head"><ChevronLeft size={12} /><span>Catalog</span><ScanLine size={12} /></div>
      <div className="fc-scan">
        <span className="fc-scan-frame" />
        <span className="fc-scan-beam" />
        <div className="fc-receipt">
          <b>Supplier bill</b><span>Rice <b>12 kg</b></span><span>Mustard oil <b>4 L</b></span>
        </div>
      </div>
      <div className="fc-stock"><Package size={14} /><span>Basmati rice</span><b>12 kg</b></div>
      <div className="fc-stock"><Package size={14} /><span>Mustard oil</span><b>4 L</b></div>
    </div>
  );
}

function OfflinePreview() {
  return (
    <div className="fc-device fc-offline" lang="en">
      <div className="fc-device-head">Diagnostic status</div>
      <div className="fc-chip-art"><Cpu size={54} strokeWidth={1.2} /></div>
      <p>Offline mode ready</p>
      <div className="fc-device-status"><span>On-device AI</span><i className="fc-toggle" /></div>
    </div>
  );
}

const PREVIEWS = [VoicePreview, GstPreview, InventoryPreview, OfflinePreview];

export function CoreFeatures() {
  const { lang } = useI18n();
  const { features, cards } = INTRO[lang];

  return (
    <section className="launch-features on-dark" id="product" aria-labelledby="features-title">
      <div className="wrap" id="features">
        <div className="launch-feature-heading">
          <SpecularButton as="span" {...SECTION_LABEL}>
            <AudioWaveform size={17} aria-hidden="true" />{features[0]}
          </SpecularButton>
          <h2 id="features-title">{features[1]} <br /><span>{features[2]}</span> {features[3]}</h2>
          <p>{features[4]}</p>
        </div>
        <div className="fc-grid">
          {cards.map(({ title, description }, index) => {
            const Preview = PREVIEWS[index];
            return (
              <article className="fc-card" data-feature-story={index} key={index}>
                <div className="fc-top" aria-hidden="true"><Preview /></div>
                <div className="fc-body">
                  <h3>{title[0]} <br />{title[1]}</h3>
                  <p>{description}</p>
                </div>
              </article>
            );
          })}
        </div>
      </div>
    </section>
  );
}
