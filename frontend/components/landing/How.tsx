"use client";

import { useState } from "react";
import { ArrowDown, ArrowRight, Check, ClipboardCheck, Mic, Monitor, Sparkles } from "lucide-react";
import { useI18n } from "@/lib/i18n";
import { SITE } from "@/lib/dict/site";
import "./How.css";

const ICONS = [Mic, ClipboardCheck, Check, Monitor];
const WAVE = [8, 16, 11, 23, 15, 32, 19, 43, 27, 52, 34, 45, 24, 38, 20, 30, 14, 23, 10, 16, 7];

export default function How() {
  const { lang } = useI18n();
  const { how, steps, demo } = SITE[lang];
  const [active, setActive] = useState(0);
  const Icon = ICONS[active];

  return (
    <section className="how card" id="how" aria-labelledby="how-h">
      <div className="wrap how-inner">
        <h2 className="h-display h-section" id="how-h">{how.title}</h2>
        <div className="how-layout">
          <ol className="how-steps">
            {steps.map((step, index) => {
              const StepIcon = ICONS[index];
              return <li key={step.t}>
                <button type="button" className="how-step-button" aria-pressed={active === index} onClick={() => setActive(index)}>
                  <span className="how-step-icon"><StepIcon size={20} strokeWidth={1.7} /></span>
                  <span className="how-step-text"><strong>{step.t}</strong><span>{step.d}</span></span>
                  <ArrowRight className="how-step-arrow" size={18} aria-hidden="true" />
                </button>
              </li>;
            })}
          </ol>
          <div className="how-scene" aria-live="polite">
            <div className="how-scene-top"><span><Sparkles size={15} /> VyaparFlow</span><span>{String(active + 1).padStart(2, "0")} / 04</span></div>
            <div className="how-scene-body">
              <div className="how-scene-label"><Icon size={16} /> {steps[active].t}</div>
              <div className="how-voice-card">
                <div className="how-voice-heading"><span><Mic size={16} /> {demo.heard}</span><span className="how-live-dot" /></div>
                <p>“{demo.examples[1]}”</p>
                <div className="how-sound" aria-hidden="true">{WAVE.map((height, i) => <i key={i} style={{ height }} />)}</div>
              </div>
              <div className="how-flow-arrow" aria-hidden="true"><ArrowDown size={16} /></div>
              <div className="how-record-card">
                <div className="how-record-head"><span>{active < 2 ? demo.steps.draft : active === 2 ? demo.steps.saved : demo.steps.synced}</span><span className="how-record-check"><Check size={15} /></span></div>
                <div className="how-record-row"><span className="how-avatar">S</span><span><small>{demo.f.party}</small><strong>Sharmaji</strong></span><span className="how-amount"><small>{demo.f.amount}</small><strong>₹200</strong></span></div>
                <div className="how-record-footer"><span>{active < 2 ? demo.confirm : demo.savedMsg}</span><ArrowRight size={16} /></div>
              </div>
            </div>
            <div className="how-scene-bottom"><span className="how-scene-dot" />{demo.shop}</div>
          </div>
        </div>
      </div>
    </section>
  );
}
