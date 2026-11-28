"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useMemo, useRef, useState } from "react";
import { LANGS, useI18n, type Lang } from "@/lib/i18n";
import { DASH, fmt, type DashDict } from "@/lib/dict/dash";
import { DASH2, type Dash2 } from "@/lib/dict/dash2";
import { SITE } from "@/lib/dict/site";
import { gsap, useGSAP, MOTION_OK } from "@/lib/gsap";
import { ApiError, type Locale } from "@/lib/api";
import { useMerchant, type Product, type ProductDraft, type Profile, type SyncStatus } from "@/lib/merchant";
import { useAuth } from "@/lib/auth";
import { canonicalUnit, checkPrice, checkQuantity, findDuplicate, formatInr, isLowStock, summarizeInventory } from "@/lib/inventory";
import { khaataBalances, totalOutstanding } from "@/lib/khaata";
import { LangSwitcher, Mark } from "../landing/Nav";

const localeForSite = (l: Lang): Locale => (l === "en" ? "en-IN" : l === "mr" ? "mr-IN" : l === "ta" ? "ta-IN" : "hi-IN");
const BCP47: Record<Lang, string> = { en: "en-IN", hi: "hi-IN", hinglish: "hi-IN", mr: "mr-IN", ta: "ta-IN" };
const COMMON_UNITS = ["piece", "kg", "g", "litre", "packet", "dozen", "meter"] as const;

/** Localised unit name; unknown units are shown as typed. */
function unitName(u: string, x: Dash2) {
  const c = canonicalUnit(u);
  return (x.units as Record<string, string>)[c] ?? u;
}
function catLabel(c: string, d: DashDict) {
  const k = c.toLowerCase() as keyof DashDict["f"];
  return k in d.f && k !== "all" && k !== "low" ? d.f[k] : c;
}
function relTime(ms: number, lang: Lang, x: Dash2) {
  const diff = Date.now() - ms;
  if (diff < 45_000) return x.justNow;
  const rtf = new Intl.RelativeTimeFormat(BCP47[lang], { numeric: "auto" });
  const mins = Math.round(diff / 60_000);
  if (mins < 60) return rtf.format(-mins, "minute");
  const hrs = Math.round(mins / 60);
  if (hrs < 24) return rtf.format(-hrs, "hour");
  return rtf.format(-Math.round(hrs / 24), "day");
}

function graphemes(s: string) {
  if (typeof Intl !== "undefined" && "Segmenter" in Intl) return Array.from(new Intl.Segmenter(undefined, { granularity: "grapheme" }).segment(s), (x) => x.segment);
  return Array.from(s);
}

const Icon = ({ d, size = 16 }: { d: string; size?: number }) => (
  <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden>
    <path d={d} />
  </svg>
);
const I = {
  mic: "M12 3a3 3 0 0 0-3 3v6a3 3 0 0 0 6 0V6a3 3 0 0 0-3-3zM5 11a7 7 0 0 0 14 0M12 18v3",
  plus: "M12 5v14M5 12h14",
  minus: "M5 12h14",
  search: "M11 4a7 7 0 1 0 0 14 7 7 0 0 0 0-14zM21 21l-4.3-4.3",
  share: "M18 8a3 3 0 1 0 0-6 3 3 0 0 0 0 6zM6 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6zM18 22a3 3 0 1 0 0-6 3 3 0 0 0 0 6zM8.6 13.5l6.8 4M15.4 6.5l-6.8 4",
  edit: "M4 20h4L19 9l-4-4L4 16v4zM13 7l4 4",
  trash: "M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13M10 11v6M14 11v6",
  back: "M19 12H5M11 6l-6 6 6 6",
  timer: "M12 8v5l3 2M9 2h6M12 21a8 8 0 1 0 0-16 8 8 0 0 0 0 16z",
  user: "M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8zM4 21a8 8 0 0 1 16 0",
  sort: "M7 4v16M7 20l-3-3M7 20l3-3M17 20V4M17 4l-3 3M17 4l3 3",
};

function CountUp({ value, money }: { value: number; money?: boolean }) {
  const ref = useRef<HTMLSpanElement>(null);
  const shown = useRef(0);
  const text = (n: number) => (money ? formatInr(Math.round(n)) : String(Math.round(n)));
  useGSAP(
    () => {
      const o = { v: shown.current };
      const write = () => {
        shown.current = o.v;
        if (ref.current) ref.current.textContent = text(o.v);
      };
      const mm = gsap.matchMedia();
      mm.add(MOTION_OK, () => { gsap.to(o, { v: value, duration: 0.8, ease: "power3.out", onUpdate: write }); });
      mm.add("(prefers-reduced-motion: reduce)", () => { o.v = value; write(); });
    },
    { dependencies: [value] },
  );
  return <span ref={ref} className="num">{text(value)}</span>;
}

/** Accessible modal: focus moves in, Tab is trapped, Escape closes, focus returns to the opener. */
function Modal({ children, label, onClose }: { children: React.ReactNode; label: string; onClose: () => void }) {
  const box = useRef<HTMLDivElement>(null);
  useGSAP(() => {
    gsap.matchMedia().add(MOTION_OK, () => {
      gsap.from(".d-scrim", { opacity: 0, duration: 0.2 });
      gsap.from(box.current, { y: 24, opacity: 0, duration: 0.3, ease: "power3.out" });
    });
  });
  useEffect(() => {
    const opener = document.activeElement as HTMLElement | null;
    const first = box.current?.querySelector<HTMLElement>("input, select, button, [href]");
    first?.focus();
    const key = (e: KeyboardEvent) => {
      if (e.key === "Escape") { onClose(); return; }
      if (e.key !== "Tab" || !box.current) return;
      const f = Array.from(box.current.querySelectorAll<HTMLElement>('a[href], button:not([disabled]), input:not([disabled]), select:not([disabled])'));
      if (!f.length) return;
      const [a, z] = [f[0], f[f.length - 1]];
      if (e.shiftKey && document.activeElement === a) { e.preventDefault(); z.focus(); }
      else if (!e.shiftKey && document.activeElement === z) { e.preventDefault(); a.focus(); }
    };
    document.addEventListener("keydown", key);
    return () => { document.removeEventListener("keydown", key); opener?.focus?.(); };
  }, [onClose]);
  return (
    <div className="d-modal" role="dialog" aria-modal="true" aria-label={label}>
      <div className="d-scrim" onClick={onClose} />
      <div className="d-sheet" ref={box} data-lenis-prevent>{children}</div>
    </div>
  );
}

function VoiceModal({ live, onClose, onConfirm }: { live: boolean; onClose: () => void; onConfirm: () => void }) {
  const { lang } = useI18n();
  const d = DASH[lang];
  const x = DASH2[lang];
  const root = useRef<HTMLDivElement>(null);
  const [done, setDone] = useState(false);

  useGSAP(
    () => {
      if (live) return;
      const chars = graphemes(x.voicePhrase);
      const text = root.current!.querySelector(".v-text") as HTMLElement;
      const mm = gsap.matchMedia();
      mm.add(MOTION_OK, () => {
        const o = { n: 0 };
        gsap.to(o, { n: chars.length, duration: Math.max(1.2, chars.length * 0.06), ease: "none", delay: 0.4, onUpdate: () => (text.textContent = chars.slice(0, Math.round(o.n)).join("")), onComplete: () => setDone(true) });
        gsap.fromTo(".v-ring", { scale: 1, opacity: 0.6 }, { scale: 2.2, opacity: 0, duration: 1.6, repeat: -1, stagger: 0.5 });
      });
      mm.add("(prefers-reduced-motion: reduce)", () => { text.textContent = x.voicePhrase; setDone(true); });
    },
    { scope: root, dependencies: [lang, live] },
  );

  return (
    <Modal label={x.voiceModal.title} onClose={onClose}>
      <div ref={root} className="v-body">
        <h2>{x.voiceModal.title}</h2>
        {live ? (
          <>
            <p className="d-hint">{x.voiceModal.liveBody}</p>
            <div className="d-actions"><button className="btn btn-primary btn-sm" onClick={onClose}>{d.v.close}</button></div>
          </>
        ) : (
          <>
            <p className="d-hint">{x.voiceModal.simNote}</p>
            <div className="v-orb" aria-hidden><i className="v-ring" /><i className="v-ring" /><b /></div>
            <p className="v-status" role="status">{done ? d.v.draft : d.v.listening}</p>
            <p className="v-quote">“<span className="v-text" />”</p>
            {done && <div className="v-draft"><strong>{x.voiceDraft}</strong><span className="num">{formatInr(60)} · 15 {unitName("kg", x)}</span></div>}
            <div className="d-actions">
              <button className="btn btn-light btn-sm" onClick={onClose}>{d.v.close}</button>
              <button className="btn btn-primary btn-sm" disabled={!done} onClick={onConfirm}>{d.v.confirm}</button>
            </div>
          </>
        )}
      </div>
    </Modal>
  );
}

function ConfirmRemove({ item, onCancel, onConfirm }: { item: Product; onCancel: () => void; onConfirm: () => Promise<void> }) {
  const { lang } = useI18n();
  const x = DASH2[lang];
  const [busy, setBusy] = useState(false);
  return (
    <Modal label={x.delTitle} onClose={onCancel}>
      <div className="d-form">
        <h2>{x.delTitle}</h2>
        <p className="d-hint">{fmt(x.delBody, { name: item.nameEnglish })}</p>
        <div className="d-actions">
          <button className="btn btn-light btn-sm" onClick={onCancel}>{x.delCancel}</button>
          <button className="btn btn-danger btn-sm" disabled={busy} onClick={async () => { setBusy(true); await onConfirm(); setBusy(false); }}>{x.delConfirm}</button>
        </div>
      </div>
    </Modal>
  );
}

function ItemForm({ item, items, onSave, onClose }: { item: Product | null; items: Product[]; onSave: (d: ProductDraft) => Promise<void>; onClose: () => void }) {
  const { lang } = useI18n();
  const d = DASH[lang];
  const x = DASH2[lang];
  const [busy, setBusy] = useState(false);
  const [touched, setTouched] = useState<Record<string, boolean>>({});
  const [f, setF] = useState({
    nameEnglish: item?.nameEnglish ?? "",
    nameRegional: item?.nameRegional ?? "",
    priceInr: item ? String(item.priceInr) : "",
    stockQty: item ? String(item.stockQty) : "",
    unit: item ? canonicalUnit(item.unit) : "piece",
    category: item?.category ?? "General",
    lowAt: item?.lowStockThreshold != null ? String(item.lowStockThreshold) : "",
  });
  const units = useMemo(() => (COMMON_UNITS as readonly string[]).includes(f.unit) ? [...COMMON_UNITS] : [...COMMON_UNITS, f.unit], [f.unit]);
  const cats = useMemo(() => Array.from(new Set(items.map((i) => i.category))), [items]);

  const errs = useMemo(() => {
    const e: Partial<Record<"name" | "price" | "stock" | "cat" | "low", string>> = {};
    const name = f.nameEnglish.trim();
    if (!name) e.name = x.form.errName;
    else if (findDuplicate(name, items, item?.id)) e.name = fmt(x.form.errDup, { name });
    const p = checkPrice(f.priceInr);
    if (!p.ok) e.price = p.reason === "too_large" ? x.form.errPriceMax : x.form.errPrice;
    const q = checkQuantity(f.stockQty);
    if (!q.ok) e.stock = q.reason === "negative" ? x.form.errQtyNeg : q.reason === "too_large" ? x.form.errQtyMax : x.form.errQty;
    if (!f.category.trim()) e.cat = x.form.errCat;
    if (f.lowAt.trim() !== "") {
      const l = checkQuantity(f.lowAt);
      if (!l.ok) e.low = x.form.errLow;
    }
    return e;
  }, [f, items, item?.id, x]);
  const valid = Object.keys(errs).length === 0;
  const show = (k: keyof typeof errs) => (touched[k] ? errs[k] : undefined);
  const touch = (k: string) => setTouched((t) => ({ ...t, [k]: true }));

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    setTouched({ name: true, price: true, stock: true, cat: true, low: true });
    if (!valid || busy) return;
    const p = checkPrice(f.priceInr) as { ok: true; value: number };
    const q = checkQuantity(f.stockQty) as { ok: true; value: number };
    setBusy(true);
    await onSave({
      nameEnglish: f.nameEnglish.trim(), nameRegional: f.nameRegional.trim(), priceInr: p.value, stockQty: q.value, unit: f.unit, category: f.category.trim(),
      lowStockThreshold: f.lowAt.trim() === "" ? undefined : Number(f.lowAt),
    });
    setBusy(false);
  };

  const err = (k: string, msg?: string) => msg && <em className="d-fe" id={`f-${k}-e`}>{msg}</em>;
  return (
    <Modal label={item ? d.m.editTitle : d.m.addTitle} onClose={onClose}>
      <form className="d-form" onSubmit={submit} noValidate>
        <h2>{item ? d.m.editTitle : d.m.addTitle}</h2>
        <label>{d.m.name}<input maxLength={120} value={f.nameEnglish} aria-invalid={!!show("name")} aria-describedby="f-name-e" onBlur={() => touch("name")} onChange={(e) => setF({ ...f, nameEnglish: e.target.value })} />{err("name", show("name"))}</label>
        <label>{d.m.regional}<input lang="hi" maxLength={120} value={f.nameRegional} onChange={(e) => setF({ ...f, nameRegional: e.target.value })} /></label>
        <div className="d-two">
          <label>{d.m.price}<input inputMode="decimal" value={f.priceInr} aria-invalid={!!show("price")} aria-describedby="f-price-e" onBlur={() => touch("price")} onChange={(e) => setF({ ...f, priceInr: e.target.value.replace(/[^\d.,]/g, "").slice(0, 11) })} />{err("price", show("price"))}</label>
          <label>{d.m.stock}<input inputMode="numeric" value={f.stockQty} aria-invalid={!!show("stock")} aria-describedby="f-stock-e" onBlur={() => touch("stock")} onChange={(e) => setF({ ...f, stockQty: e.target.value.replace(/[^\d.\-]/g, "").slice(0, 9) })} />{err("stock", show("stock"))}</label>
        </div>
        <div className="d-two">
          <label>{x.form.unit}
            <select value={f.unit} onChange={(e) => setF({ ...f, unit: e.target.value })}>
              {units.map((u) => <option key={u} value={u}>{unitName(u, x)}</option>)}
            </select>
          </label>
          <label>{d.m.category}
            <input list="d-cats" maxLength={50} value={f.category} aria-invalid={!!show("cat")} aria-describedby="f-cat-e" onBlur={() => touch("cat")} onChange={(e) => setF({ ...f, category: e.target.value })} />
            <datalist id="d-cats">{cats.map((c) => <option key={c} value={c} />)}</datalist>
            {err("cat", show("cat"))}
          </label>
        </div>
        <label>{x.form.lowAt}<input inputMode="numeric" placeholder="5" value={f.lowAt} aria-invalid={!!show("low")} aria-describedby="f-low-e" onBlur={() => touch("low")} onChange={(e) => setF({ ...f, lowAt: e.target.value.replace(/\D/g, "").slice(0, 6) })} />{err("low", show("low"))}</label>
        <div className="d-actions">
          <button type="button" className="btn btn-light btn-sm" onClick={onClose}>{d.m.cancel}</button>
          <button type="submit" className="btn btn-primary btn-sm" disabled={busy}>{busy ? x.form.saving : d.m.save}</button>
        </div>
      </form>
    </Modal>
  );
}

function ShopForm({ initial, setup, onSubmit, onToast }: { initial: Profile | null; setup: boolean; onSubmit: (p: { shopName: string; ownerName: string; city: string; preferredDialect: Locale }) => Promise<void>; onToast: (m: string) => void }) {
  const { lang } = useI18n();
  const d = DASH[lang];
  const [f, setF] = useState({ shopName: initial?.shopName ?? "", ownerName: initial?.ownerName ?? "", city: initial?.city ?? "", preferredDialect: (initial?.preferredDialect ?? localeForSite(lang)) as Locale });
  const [errs, setErrs] = useState<Record<string, string>>({});
  const [busy, setBusy] = useState(false);

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    const v = { ...f, shopName: f.shopName.trim(), ownerName: f.ownerName.trim(), city: f.city.trim() };
    const local: Record<string, string> = {};
    if (!v.shopName || v.shopName.length > 80) local.shopName = "!";
    if (!v.ownerName || v.ownerName.length > 80) local.ownerName = "!";
    if (!v.city || v.city.length > 60) local.city = "!";
    setErrs(local);
    if (Object.keys(local).length) return onToast(d.st.profileError);
    setBusy(true);
    try {
      await onSubmit(v);
      onToast(d.sd.saved);
    } catch (err) {
      if (err instanceof ApiError && err.status === 422 && err.fields) {
        setErrs(err.fields);
        onToast(d.st.profileError);
      } else onToast(d.st.writeError);
    }
    setBusy(false);
  };

  const field = (k: "shopName" | "ownerName" | "city", label: string, max: number) => (
    <label>{label}
      <input maxLength={max} aria-invalid={!!errs[k]} value={f[k]} onChange={(e) => setF({ ...f, [k]: e.target.value })} />
    </label>
  );

  return (
    <form className="d-form d-shopform" onSubmit={submit} noValidate>
      <h2>{setup ? d.setup.title : d.sd.title}</h2>
      <p className="d-hint">{setup ? d.setup.sub : d.sd.hint}</p>
      {field("shopName", d.sd.shopName, 80)}
      <div className="d-two">
        {field("ownerName", d.sd.owner, 80)}
        {field("city", d.sd.city, 60)}
      </div>
      <label>{d.sd.dialect}
        <select value={f.preferredDialect} onChange={(e) => setF({ ...f, preferredDialect: e.target.value as Locale })}>
          {(["en-IN", "hi-IN", "mr-IN", "ta-IN"] as Locale[]).map((l) => <option key={l} value={l}>{d.lang[l.slice(0, 2) as "en" | "hi" | "mr" | "ta"]}</option>)}
        </select>
      </label>
      <div className="d-actions"><button className="btn btn-primary btn-sm" type="submit" disabled={busy}>{d.sd.save}</button></div>
    </form>
  );
}

function Toast({ msg, action }: { msg: string; action?: { label: string; run: () => void } }) {
  const ref = useRef<HTMLDivElement>(null);
  useGSAP(() => { gsap.matchMedia().add(MOTION_OK, () => { gsap.from(ref.current, { y: 20, opacity: 0, duration: 0.3, ease: "power3.out" }); }); });
  return (
    <div className="d-toast" role="status" ref={ref}>
      {msg}
      {action && <button className="d-toast-act" onClick={action.run}>{action.label}</button>}
    </div>
  );
}

function StatusPill({ status, d, x }: { status: SyncStatus; d: DashDict; x: Dash2 }) {
  const map: Record<SyncStatus, [string, string]> = {
    loading: [d.st.loading, "idle"],
    synced: [d.synced, "ok"],
    pending: [d.st.pending, "wait"],
    stale: [d.st.stale, "wait"],
    offline: [d.st.stale, "wait"],
    error: [d.st.error, "bad"],
    sample: [d.st.sample, "idle"],
  };
  const [label, tone] = map[status];
  return <span className={`pill ${tone}`} role="status">{label}</span>;
}

type SortKey = "name" | "price" | "stock";

export default function Dashboard() {
  const { lang } = useI18n();
  const d = DASH[lang];
  const x = DASH2[lang];
  const router = useRouter();
  const auth = useAuth();
  const m = useMerchant();
  const root = useRef<HTMLDivElement>(null);

  const [tab, setTab] = useState<"inventory" | "khaata" | "settings">("inventory");
  const [filter, setFilter] = useState<string>("all"); // all | low | cat:<name>
  const [q, setQ] = useState("");
  const [sort, setSort] = useState<{ key: SortKey; dir: 1 | -1 }>({ key: "name", dir: 1 });
  const [modal, setModal] = useState<null | { item: Product | null } | "voice" | { remove: Product }>(null);
  const [toast, setToast] = useState<{ id: number; msg: string; action?: { label: string; run: () => void } } | null>(null);

  const say = (msg: string, action?: { label: string; run: () => void }) => setToast({ id: Date.now(), msg, action });
  const guard = async (fn: () => Promise<unknown>, ok?: string) => {
    try {
      await fn();
      if (ok) say(ok);
      return true;
    } catch {
      say(d.st.writeError);
      return false;
    }
  };

  // ?demo=1 from the landing page jumps straight into the sample shop
  useEffect(() => {
    if (auth.mode === "signedOut" && new URLSearchParams(window.location.search).has("demo")) auth.enterSample();
  }, [auth]);
  useEffect(() => {
    if (auth.mode === "signedOut" && !new URLSearchParams(window.location.search).has("demo")) router.replace("/login");
  }, [auth.mode, router]);
  useEffect(() => {
    if (!toast) return;
    const id = window.setTimeout(() => setToast(null), toast.action ? 6000 : 3200);
    return () => window.clearTimeout(id);
  }, [toast]);
  // Switching account or mode clears local view state
  useEffect(() => {
    setFilter("all");
    setQ("");
    setTab("inventory");
    setModal(null);
  }, [auth.user?.uid, auth.mode]);

  const { items, profile, status, actions, live, ledger, lastSyncedAt } = m;
  const summary = useMemo(() => summarizeInventory(items), [items]);
  const balances = useMemo(() => khaataBalances(ledger), [ledger]);
  const categories = useMemo(() => Array.from(new Set(items.map((i) => i.category))).slice(0, 8), [items]);

  const visible = useMemo(() => {
    const needle = q.trim().toLowerCase();
    const rows = items.filter((i) => {
      if (filter === "low" && !isLowStock(i)) return false;
      if (filter.startsWith("cat:") && i.category !== filter.slice(4)) return false;
      if (!needle) return true;
      return [i.nameEnglish, i.nameRegional, i.category, ...(i.aliases ?? [])].some((v) => v.toLowerCase().includes(needle));
    });
    const mul = sort.dir;
    return rows.sort((a, b) => {
      if (sort.key === "price") return (a.priceInr - b.priceInr) * mul;
      if (sort.key === "stock") return (a.stockQty - b.stockQty) * mul;
      return a.nameEnglish.localeCompare(b.nameEnglish) * mul;
    });
  }, [items, filter, q, sort]);

  if (auth.mode === "loading" || auth.mode === "signedOut") return <div className="soon"><p className="d-hint">{d.st.loading}</p></div>;

  const needsSetup = live && profile !== undefined && (profile === null || !profile.onboardingCompleted);
  const shopName = profile?.shopName || "—";
  const unitsText = summary.byUnit.map((u) => `${u.quantity} ${unitName(u.unit, x)}`).join(" · ");

  const toggleSort = (key: SortKey) => setSort((s) => (s.key === key ? { key, dir: s.dir === 1 ? -1 : 1 } : { key, dir: 1 }));
  const ariaSort = (key: SortKey) => (sort.key === key ? (sort.dir === 1 ? "ascending" : "descending") : "none");

  const share = async (i: Product) => {
    const text = `${i.nameEnglish}\n${i.nameRegional}\n${formatInr(i.priceInr)} · ${i.stockQty} ${unitName(i.unit, x)}`;
    try {
      await navigator.clipboard.writeText(text);
      say(d.copied);
    } catch {
      say(x.copyFail);
    }
  };
  const askLow = () => {
    setTab("inventory");
    setFilter("low");
    const low = items.filter(isLowStock);
    say(low.length ? fmt(d.askAnswer, { n: low.length, names: low.map((i) => i.nameEnglish.split(" — ")[0]).join(", ") }) : x.m2none);
  };

  const statusOf = (i: Product) => (i.stockQty <= 0 ? "out" : isLowStock(i) ? "low" : "ok");
  const th = (key: SortKey, label: string, cls = "") => (
    <th scope="col" className={cls} aria-sort={ariaSort(key)}>
      <button className="d-sortbtn" onClick={() => toggleSort(key)} aria-label={fmt(x.sort.by, { col: label })}>{label}<Icon d={I.sort} size={12} /></button>
    </th>
  );

  return (
    <div className="dash" ref={root}>
      <aside className="d-side">
        <div className="d-brand">
          <Link href="/" className="logo" aria-label="VyaparFlow"><Mark />VyaparFlow</Link>
          <Link href="/" className="d-home"><Icon d={I.back} size={14} /> {d.home}</Link>
        </div>
        <div className="d-shopcard">
          <small>{live ? (auth.user?.name ?? "") : d.st.sample}</small>
          <strong>{shopName}</strong>
          <span>{live ? profile?.city ?? "" : profile?.city}</span>
        </div>
        <nav className="d-nav" aria-label="Dashboard">
          <button aria-current={tab === "inventory" ? "page" : undefined} onClick={() => setTab("inventory")}>{x.tabInventory}</button>
          <button aria-current={tab === "khaata" ? "page" : undefined} onClick={() => setTab("khaata")}>{x.tabKhaata}</button>
          <button aria-current={tab === "settings" ? "page" : undefined} onClick={() => setTab("settings")}>{x.tabSettings}</button>
        </nav>
        <div className="d-foot">
          {live && <small>{auth.user?.email ?? ""}</small>}
          {live ? (
            <button className="btn btn-light btn-sm" onClick={async () => { await auth.signOut(); router.replace("/login"); }}><Icon d={I.user} /> {d.signOut}</button>
          ) : (
            <Link href="/login" className="btn btn-light btn-sm"><Icon d={I.user} /> {d.switchShop}</Link>
          )}
        </div>
      </aside>

      <section className="d-main">
        {!live && (
          <div className="d-banner" role="note">
            <span>{x.demoBanner}</span>
            <Link href="/login">{x.demoCta}</Link>
          </div>
        )}
        {status === "offline" && <div className="d-banner warn" role="status">{x.syncOffline}</div>}

        <header className="d-head">
          <div>
            <h1>{shopName}</h1>
            <p className="d-sub">
              <StatusPill status={status} d={d} x={x} />
              {live && <span className="d-synced">{lastSyncedAt ? fmt(x.lastSynced, { t: relTime(lastSyncedAt, lang, x) }) : x.neverSynced}</span>}
            </p>
          </div>
          <div className="d-head-actions">
            <LangSwitcher />
            {!needsSetup && (
              <>
                <button className="btn btn-light btn-sm" onClick={() => setModal("voice")}><Icon d={I.mic} /> {x.voiceButton}</button>
                <button className="btn btn-primary btn-sm" onClick={() => setModal({ item: null })}><Icon d={I.plus} /> {d.addItem}</button>
              </>
            )}
          </div>
        </header>

        {needsSetup ? (
          <ShopForm initial={profile ?? null} setup onToast={say} onSubmit={(p) => actions.saveProfile(p)} />
        ) : tab === "inventory" ? (
          <>
            <div className="d-stats">
              <div className="d-stat"><small>{x.m1}</small><strong><CountUp value={summary.distinct} /></strong><span>{fmt(x.m1n, { units: unitsText || "—" })}</span></div>
              <div className="d-stat"><small>{x.m2}</small><strong><CountUp value={summary.lowStock} /></strong>
                {summary.lowStock > 0 ? <button className="d-link" onClick={() => setFilter("low")}>{fmt(x.m2n, { n: summary.lowStock })}</button> : <span>{x.m2none}</span>}</div>
              <div className="d-stat"><small>{x.m3}</small><strong><CountUp value={summary.retailValueInr} money /></strong><span>{x.m3n}</span></div>
            </div>

            <div className="d-tools">
              <label className="d-search">
                <Icon d={I.search} />
                <input value={q} onChange={(e) => setQ(e.target.value)} placeholder={x.searchPh} aria-label={x.searchPh} />
              </label>
              <button className="btn btn-light" onClick={askLow}><Icon d={I.mic} /> {d.ask}</button>
            </div>

            <div className="d-chips" role="group" aria-label={x.tabInventory}>
              <button aria-pressed={filter === "all"} onClick={() => setFilter("all")}>{d.f.all}</button>
              {categories.map((c) => (
                <button key={c} aria-pressed={filter === "cat:" + c} onClick={() => setFilter("cat:" + c)}>{catLabel(c, d)}</button>
              ))}
              <button aria-pressed={filter === "low"} onClick={() => setFilter("low")}>{d.f.low}</button>
            </div>

            <p className="d-count" role="status">{status === "loading" ? d.st.loading : fmt(x.count, { n: visible.length, total: items.length })}</p>

            <div className="d-tablewrap" aria-busy={status === "loading"}>
              <table className="d-tbl">
                <caption className="sr-only">{x.tabInventory}</caption>
                <thead>
                  <tr>
                    {th("name", x.th.product)}
                    <th scope="col" className="hide-md">{x.th.category}</th>
                    {th("price", x.th.price, "r")}
                    {th("stock", x.th.stock)}
                    <th scope="col" className="hide-md">{x.th.status}</th>
                    <th scope="col" className="r">{x.th.actions}</th>
                  </tr>
                </thead>
                <tbody>
                  {visible.map((i) => {
                    const st = statusOf(i);
                    const un = unitName(i.unit, x);
                    return (
                      <tr key={i.id}>
                        <th scope="row" className="d-name" data-label={x.th.product}>
                          <strong>{i.nameEnglish}</strong>
                          <span lang="hi">{[i.nameRegional !== i.nameEnglish ? i.nameRegional : "", i.source === "voice" || i.source === "web" ? d.src[i.source] : ""].filter(Boolean).join(" · ")}</span>
                        </th>
                        <td className="hide-md" data-label={x.th.category}>{catLabel(i.category, d)}</td>
                        <td className="r num" data-label={x.th.price}>{formatInr(i.priceInr)}<small> / {un}</small></td>
                        <td data-label={x.th.stock}>
                          <div className="d-step">
                            <button aria-label={fmt(x.minusAria, { name: i.nameEnglish, unit: un })} disabled={i.stockQty <= 0} onClick={() => guard(() => actions.adjustStock(i.id, -1))}><Icon d={I.minus} size={14} /></button>
                            <span className="d-qty num">{i.stockQty} {un}</span>
                            <button aria-label={fmt(x.plusAria, { name: i.nameEnglish, unit: un })} onClick={() => guard(() => actions.adjustStock(i.id, 1))}><Icon d={I.plus} size={14} /></button>
                          </div>
                        </td>
                        <td className="hide-md" data-label={x.th.status}><span className={`d-st ${st}`}>{x.status[st]}</span></td>
                        <td className="r d-manage" data-label={x.th.actions}>
                          <button className="btn btn-light btn-sm" aria-label={fmt(x.shareAria, { name: i.nameEnglish })} onClick={() => share(i)}><Icon d={I.share} size={14} /> {x.share}</button>
                          <button className="d-ico" aria-label={fmt(x.editAria, { name: i.nameEnglish })} onClick={() => setModal({ item: i })}><Icon d={I.edit} /></button>
                          <button className="d-ico danger" aria-label={fmt(x.delAria, { name: i.nameEnglish })} onClick={() => setModal({ remove: i })}><Icon d={I.trash} /></button>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
              {status !== "loading" && visible.length === 0 && <p className="d-empty">{d.empty}</p>}
            </div>
          </>
        ) : tab === "khaata" ? (
          <div className="d-khaata">
            <h2 className="d-h2">{x.khTitle}</h2>
            <p className="d-hint">{x.khSub}</p>
            <p className="d-note">{x.khBeta}</p>
            <div className="d-stats d-stats2">
              <div className="d-stat"><small>{x.khTotal}</small><strong><CountUp value={totalOutstanding(balances)} money /></strong></div>
              <div className="d-stat"><small>{x.khCustomers}</small><strong><CountUp value={balances.length} /></strong></div>
            </div>
            {balances.length === 0 ? (
              <p className="d-empty">{x.khEmpty}</p>
            ) : (
              <div className="d-tablewrap">
                <table className="d-tbl d-tbl-k">
                  <caption className="sr-only">{x.khTitle}</caption>
                  <thead><tr><th scope="col">{SITE[lang].demo.f.party}</th><th scope="col" className="r">{x.khTotal}</th></tr></thead>
                  <tbody>
                    {balances.map((b) => (
                      <tr key={b.party}>
                        <th scope="row" className="d-name"><strong>{b.party}</strong><span>{fmt(x.khEntries, { n: b.entries })}{b.lastAtMs ? ` · ${fmt(x.khLast, { d: relTime(b.lastAtMs, lang, x) })}` : ""}</span></th>
                        <td className="r num">{formatInr(b.owedInr)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        ) : (
          <>
            <ShopForm initial={profile ?? null} setup={false} onToast={say} onSubmit={(p) => actions.saveProfile(p)} />
            <details className="d-dev">
              <summary>{x.settings.dev}</summary>
              <p className="d-hint">{x.settings.devHint}</p>
              <div className="d-devrow">
                <div><strong>{x.settings.voiceSpeed}</strong><p className="d-hint">{x.settings.voiceSpeedHint}</p></div>
                <button className="btn btn-light btn-sm" onClick={() => setModal("voice")}><Icon d={I.timer} /> {x.settings.open}</button>
              </div>
            </details>
          </>
        )}
      </section>

      {modal === "voice" && (
        <VoiceModal
          live={live}
          onClose={() => setModal(null)}
          onConfirm={() => {
            actions.addSimulatedVoice({ nameEnglish: "Poha", nameRegional: "पोहा", priceInr: 60, stockQty: 15, unit: "kg", category: "Staples" });
            setModal(null);
            setTab("inventory");
            setFilter("all");
            say(d.added);
          }}
        />
      )}
      {modal && typeof modal === "object" && "remove" in modal && (
        <ConfirmRemove
          item={modal.remove}
          onCancel={() => setModal(null)}
          onConfirm={async () => {
            const removed = modal.remove;
            const ok = await guard(() => actions.deleteProduct(removed.id));
            if (ok) {
              setModal(null);
              say(x.removed, { label: x.undo, run: () => { setToast(null); guard(() => actions.createProduct({ nameEnglish: removed.nameEnglish, nameRegional: removed.nameRegional, priceInr: removed.priceInr, stockQty: removed.stockQty, unit: removed.unit, category: removed.category, lowStockThreshold: removed.lowStockThreshold }), d.added); } });
            }
          }}
        />
      )}
      {modal && typeof modal === "object" && "item" in modal && (
        <ItemForm
          item={modal.item}
          items={items}
          onClose={() => setModal(null)}
          onSave={async (draft) => {
            const ok = await guard(() => (modal.item ? actions.updateProduct(modal.item.id, draft) : actions.createProduct(draft)), modal.item ? d.updated : d.added);
            if (ok) setModal(null);
          }}
        />
      )}
      {toast && <Toast key={toast.id} msg={toast.msg} action={toast.action} />}
    </div>
  );
}
