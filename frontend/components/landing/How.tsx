"use client";

import { useRef, useState } from "react";
import { ArrowDown, ArrowRight, Check, ClipboardCheck, Mic, Monitor, Sparkles } from "lucide-react";
import { gsap, MOTION_OK, ScrollTrigger, useGSAP } from "@/lib/gsap";
import { useI18n } from "@/lib/i18n";
import { DASH2 } from "@/lib/dict/dash2";
import { SITE } from "@/lib/dict/site";
import SectionHeading from "./SectionHeading";
import "./How.css";

const ICONS = [Mic, ClipboardCheck, Check, Monitor];
const WAVE = [8, 16, 11, 23, 15, 32, 19, 43, 27, 52, 34, 45, 24, 38, 20, 30, 14, 23, 10, 16, 7];

export default function How() {
  const { lang } = useI18n();
  const { how, steps, demo, nav } = SITE[lang];
  const section = useRef<HTMLElement>(null);
  const [scrollStep, setScrollStep] = useState<number | null>(null);
  const [selectedStep, setSelectedStep] = useState<number | null>(null);
  const active = scrollStep ?? selectedStep ?? 0;
  const Icon = ICONS[active];

  useGSAP(() => {
    const root = section.current!;
    const inner = root.querySelector<HTMLElement>(".how-inner")!;
    const media = gsap.matchMedia();
    media.add({ motion: MOTION_OK, desktop: "(min-width: 901px) and (min-height: 700px)", mobile: "(min-width: 320px) and (max-width: 900px) and (min-height: 780px)" }, ({ conditions }) => {
      if (!conditions?.motion || (!conditions.desktop && !conditions.mobile)) return;
      root.dataset.howScroll = "";
      let previous = -1;
      const update = ({ progress }: ScrollTrigger) => {
        const next = Math.min(steps.length - 1, Math.floor(progress * steps.length));
        if (next === previous) return;
        previous = next;
        setScrollStep(next);
      };
      ScrollTrigger.create({
        trigger: root,
        start: () => `top ${getComputedStyle(root).getPropertyValue("--public-nav-height").trim()}`,
        end: () => `+=${root.clientHeight - inner.offsetHeight}`,
        onUpdate: update,
        onRefresh: update,
      });
      return () => {
        delete root.dataset.howScroll;
        setScrollStep(null);
      };
    });
    return () => media.revert();
  }, { scope: section });

  return (
    <section ref={section} className="how card" id="how" aria-labelledby="how-h">
      <div className="wrap how-inner">
        <SectionHeading id="how-h" label={nav.how} title={how.title} className="how-heading" />
        <div className="how-layout">
          <ol className="how-steps">
            {steps.map((step, index) => {
              const StepIcon = ICONS[index];
              return <li key={step.t}>
                <button type="button" className="how-step-button" aria-pressed={active === index} aria-controls="how-preview" onClick={() => {
                  setSelectedStep(index);
                  setScrollStep(null);
                }}>
                  <span className="how-step-icon"><StepIcon size={20} strokeWidth={1.7} /></span>
                  <span className="how-step-text"><strong>{step.t}</strong><span>{step.d}</span></span>
                  <ArrowRight className="how-step-arrow" size={18} aria-hidden="true" />
                </button>
              </li>;
            })}
          </ol>
          <div className="how-scene" id="how-preview" data-step={active} data-scroll-step={scrollStep !== null || undefined}>
            <div className="how-scene-top"><span><Sparkles size={15} /> VyaparFlow</span></div>
            <div className="how-scene-body">
              <div className="how-scene-label"><Icon size={16} /> {steps[active].t}</div>
              <div className="how-source">
                <div className="how-voice-card" aria-hidden={active === 3}>
                  <div className="how-voice-heading"><span><Mic size={16} /> {demo.heard}</span><span className="how-live-dot" /></div>
                  <p>“{demo.examples[1]}”</p>
                  <div className="how-sound" aria-hidden="true">{WAVE.map((height, i) => <i key={i} style={{ height }} />)}</div>
                </div>
                <div className="how-dashboard-card" aria-hidden={active !== 3}>
                  <Monitor size={18} />
                  <strong>{DASH2[lang].tabKhaata}</strong>
                </div>
              </div>
              <div className="how-flow-arrow" aria-hidden="true"><ArrowDown size={16} /></div>
              <div className="how-record-card" aria-hidden={active === 0}>
                <div className="how-record-head"><span>{active < 2 ? demo.steps.draft : active === 2 ? demo.steps.saved : demo.steps.synced}</span><span className="how-record-check" aria-hidden="true">{active < 2 ? <ClipboardCheck size={15} /> : <Check size={15} />}</span></div>
                <div className="how-record-row"><span className="how-avatar">S</span><span><small>{demo.f.party}</small><strong>Sharmaji</strong></span><span className="how-amount"><small>{demo.f.amount}</small><strong>₹200</strong></span></div>
                <div className="how-record-footer"><span>{active < 2 ? demo.confirm : demo.savedMsg}</span><ArrowRight size={16} /></div>
              </div>
            </div>
            <div className="how-scene-bottom"><span className="how-scene-dot" />{demo.shop}</div>
          </div>
        </div>
        <p className="sr-only" role="status">{selectedStep === null ? "" : steps[selectedStep].t}</p>
      </div>
    </section>
  );
}
