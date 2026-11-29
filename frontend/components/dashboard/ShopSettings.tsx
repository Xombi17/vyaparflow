"use client";

import { Building2, SlidersHorizontal } from "lucide-react";
import { useState, type FormEvent, type ReactNode } from "react";
import type { Locale } from "@/lib/api";
import type { Period } from "@/lib/dashboard";
import { DASH, fmt } from "@/lib/dict/dash";
import { WORKSPACE } from "@/lib/dict/workspace";
import { useI18n } from "@/lib/i18n";
import { checkStockThreshold, REPORT_PERIODS, SHOP_CATEGORIES, shopChanges, type DashboardPrefs, type ShopDetails } from "@/lib/shop-settings";

function SettingsPanel({ title, icon, children }: { title: string; icon: ReactNode; children: ReactNode }) {
  return <section className="w-panel w-settings-card"><header><span className="w-glyph">{icon}</span><h2>{title}</h2></header>{children}</section>;
}

export default function ShopSettings({ profile, prefs, updateShop, savePrefs, onToast }: {
  profile: ShopDetails; prefs: DashboardPrefs; updateShop: (patch: Partial<ShopDetails>) => Promise<void>;
  savePrefs: (prefs: DashboardPrefs) => void; onToast: (message: string) => void;
}) {
  const { lang } = useI18n();
  const d = DASH[lang];
  const w = WORKSPACE[lang];
  const [draft, setDraft] = useState<Partial<ShopDetails>>({});
  const [errors, setErrors] = useState<(keyof ShopDetails)[]>([]);
  const [busy, setBusy] = useState(false);
  const [preferenceDraft, setPreferenceDraft] = useState(prefs);
  const [threshold, setThreshold] = useState(String(prefs.lowStock));
  const [invalidThreshold, setInvalidThreshold] = useState(false);
  const values = { ...profile, ...draft };
  const categories = [...new Set([...SHOP_CATEGORIES, values.businessCategory].filter(Boolean))];

  const update = <K extends keyof ShopDetails>(key: K, value: ShopDetails[K]) => {
    // Removing an override lets untouched fields follow live phone updates.
    setDraft((previous) => {
      const next = { ...previous, [key]: value };
      if (value === profile[key]) delete next[key];
      return next;
    });
    setErrors((previous) => previous.filter((field) => field !== key));
  };
  const submit = async (e: FormEvent) => {
    e.preventDefault();
    if (busy) return;
    const { changes, errors: invalid } = shopChanges(profile, values);
    setErrors(invalid);
    if (invalid.length) { onToast(d.st.profileError); return; }
    if (!Object.keys(changes).length) { setDraft({}); return; }
    setBusy(true);
    try {
      await updateShop(changes);
      onToast(d.sd.saved);
      setDraft({});
    } catch { onToast(d.st.writeError); }
    finally { setBusy(false); }
  };
  const submitPrefs = (e: FormEvent) => {
    e.preventDefault();
    const lowStock = checkStockThreshold(threshold);
    setInvalidThreshold(lowStock === undefined);
    if (lowStock !== undefined) {
      try {
        savePrefs({ ...preferenceDraft, lowStock });
        setThreshold(String(lowStock));
        onToast(d.sd.saved);
      } catch { onToast(d.st.writeError); }
    }
  };
  const input = (key: Exclude<keyof ShopDetails, "preferredDialect" | "businessCategory">, label: string, maxLength: number) => (
    <label>{label}<input value={values[key]} maxLength={maxLength} spellCheck={key !== "upiId" && key !== "gstin" && key !== "udyamNumber"}
      disabled={busy} aria-invalid={errors.includes(key)} onChange={(e) => update(key, e.target.value)} /></label>
  );

  return <div className="w-settings">
    <SettingsPanel title={d.sd.title} icon={<Building2 size={18} />}>
      <form className="d-form" onSubmit={submit}>
        <p className="d-hint">{d.sd.hint}</p>
        {input("shopName", d.sd.shopName, 80)}
        <div className="d-two">{input("ownerName", d.sd.owner, 80)}{input("city", d.sd.city, 60)}</div>
        <div className="d-two">
          <label>{w.businessCategory}<select disabled={busy} value={values.businessCategory} onChange={(e) => update("businessCategory", e.target.value)}>
            <option value="">—</option>{categories.map((name) => <option key={name} value={name}>{name}</option>)}
          </select></label>
          <label>{d.sd.dialect}<select disabled={busy} value={values.preferredDialect} onChange={(e) => update("preferredDialect", e.target.value as Locale)}>
            {(["en-IN", "hi-IN", "mr-IN", "ta-IN"] as Locale[]).map((locale) => <option key={locale} value={locale}>{d.lang[locale.slice(0, 2) as "en" | "hi" | "mr" | "ta"]}</option>)}
          </select></label>
        </div>
        <fieldset className="w-settings-fields">
          <legend>{w.registration}</legend>
          <p className="d-hint">{w.registrationHint}</p>
          <div className="d-two">{input("gstin", "GSTIN", 20)}{input("udyamNumber", "Udyam", 32)}</div>
          {input("upiId", "UPI ID", 64)}
        </fieldset>
        <div className="d-actions"><button className="btn btn-primary btn-sm" type="submit" disabled={busy || !Object.keys(draft).length}>{d.sd.save}</button></div>
      </form>
    </SettingsPanel>
    <SettingsPanel title={w.preferences} icon={<SlidersHorizontal size={18} />}>
      <form className="d-form" onSubmit={submitPrefs} noValidate>
        <p className="d-hint">{w.preferencesHint}</p>
        <label>{w.defaultPeriod}<select value={preferenceDraft.period} onChange={(e) => setPreferenceDraft({ ...preferenceDraft, period: Number(e.target.value) as Period })}>
          {REPORT_PERIODS.map((days) => <option key={days} value={days}>{fmt(w.lastDays, { n: days })}</option>)}
        </select></label>
        <label>{w.defaultLow}<input inputMode="numeric" maxLength={6} value={threshold} onChange={(e) => { setThreshold(e.target.value); setInvalidThreshold(false); }}
          aria-invalid={invalidThreshold} aria-describedby="w-threshold-hint" />
          <span id="w-threshold-hint" className={invalidThreshold ? "d-fe" : "d-hint"}>{invalidThreshold ? w.thresholdError : w.defaultLowHint}</span>
        </label>
        <label className="w-check"><input type="checkbox" checked={preferenceDraft.compact} onChange={(e) => setPreferenceDraft({ ...preferenceDraft, compact: e.target.checked })} />{w.compactRows}</label>
        <div className="d-actions"><button className="btn btn-primary btn-sm" type="submit">{d.sd.save}</button></div>
      </form>
    </SettingsPanel>
  </div>;
}
