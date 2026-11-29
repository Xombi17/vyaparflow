"use client";

import { ArrowRight, AudioLines, BatteryFull, Check, CheckCheck, Mic, Monitor, Signal, Smartphone, Wifi } from "lucide-react";
import { useI18n } from "@/lib/i18n";

const BARS = [12, 20, 15, 30, 23, 40, 33, 56, 41, 64, 50, 79, 65, 96, 65, 79, 50, 64, 41, 56, 33, 40, 23, 30, 15, 20, 12];

export default function PhoneMock({ active, label }: { active: number; label: string }) {
  const { t } = useI18n();
  const [name, amount] = t.phone.entry.split(" · ");
  const receipt = (
    <div className="phone-receipt">
      <span>{name.charAt(0)}</span>
      <b>{name}</b>
      <strong>{amount}</strong>
    </div>
  );

  return (
    <div className="phone-box">
      <div className="phone">
        <div className="hw-screen">
          <div className="phone-status">
            <span>9:41</span>
            <span><Signal /><Wifi /><BatteryFull /></span>
          </div>
          <div className="phone-camera" />
          <div className="phone-brand"><AudioLines /> VyaparFlow</div>
          <div className="phone-body" key={active}>
            <div className="phone-heading"><i />{label}</div>
            <div className="phone-state">
              {active === 0 && (
                <>
                  <div className="phone-voice">
                    <span className="phone-mic"><Mic /></span>
                    <div className="phone-bars">{BARS.map((height, index) => <span key={index} style={{ height: `${height}%` }} />)}</div>
                    <small>{t.phone.listening}</small>
                  </div>
                  <div className="phone-transcript"><small>{t.features.ui.heard}</small><q>{t.phone.caption}</q></div>
                </>
              )}
              {active === 1 && (
                <>
                  <div className="phone-transcript"><small>{t.features.ui.heard}</small><q>{t.phone.caption}</q></div>
                  {receipt}
                  <div className="phone-confirm">{t.phone.confirm}<ArrowRight /></div>
                </>
              )}
              {active === 2 && (
                <div className="phone-ticket">
                  <span className="phone-check"><Check /></span>
                  <strong className="phone-saved-label">{t.phone.saved}</strong>
                  {receipt}
                </div>
              )}
              {active === 3 && (
                <div className="phone-ticket">
                  <div className="phone-sync"><Smartphone /><CheckCheck /><Monitor /></div>
                  <strong className="phone-saved-label">{t.features.ui.synced}</strong>
                  {receipt}
                </div>
              )}
            </div>
          </div>
          <div className="phone-home" />
        </div>
      </div>
    </div>
  );
}
