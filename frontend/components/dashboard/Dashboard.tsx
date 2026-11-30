"use client";

import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { ArrowLeft, BookOpen, CalendarDays, ChartNoAxesCombined, ChevronRight, CircleAlert, IndianRupee, LayoutDashboard, LogOut, Package, PackageX, ReceiptText, Settings, ShoppingBag, Store } from "lucide-react";
import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { useI18n, type Lang } from "@/lib/i18n";
import { DASH, fmt, type DashDict } from "@/lib/dict/dash";
import { DASH2, type Dash2 } from "@/lib/dict/dash2";
import { summarizePeriod, type Period } from "@/lib/dashboard";
import { WORKSPACE } from "@/lib/dict/workspace";
import { gsap, useGSAP, MOTION_OK } from "@/lib/gsap";
import { ApiError, type Locale } from "@/lib/api";
import { useMerchant, type Product, type ProductDraft, type Profile, type SyncStatus } from "@/lib/merchant";
import { useAuth } from "@/lib/auth";
import { canonicalUnit, checkPrice, checkQuantity, findDuplicate, formatInr, isLowStock, summarizeInventory } from "@/lib/inventory";
import { Gst, Khaata, Metrics, Orders, Overview, Sales } from "./WorkspaceViews";
import Modal from "./Modal";
import ShopSettings from "./ShopSettings";
import { checkStockThreshold, DEFAULT_PREFS, readDashboardPrefs, REPORT_PERIODS, type DashboardPrefs } from "@/lib/shop-settings";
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
  return Object.hasOwn(d.f, k) && k !== "all" && k !== "low" ? d.f[k] : c;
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
  sort: "M7 4v16M7 20l-3-3M7 20l3-3M17 20V4M17 4l-3 3M17 4l3 3",
};

function VoiceModal({ onClose }: { onClose: () => void }) {
  const { lang } = useI18n();
  const { title, liveBody } = DASH2[lang].voiceModal;
  return (
    <Modal label={title} onClose={onClose}>
      <div className="v-body">
        <h2>{title}</h2>
        <p className="d-hint">{liveBody}</p>
        <div className="d-actions"><button className="btn btn-primary btn-sm" onClick={onClose}>{DASH[lang].v.close}</button></div>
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

function ItemForm({ item, items, lowStockAt, onSave, onClose }: { item: Product | null; items: Product[]; lowStockAt: number; onSave: (d: ProductDraft) => Promise<void>; onClose: () => void }) {
  const { lang } = useI18n();
  const d = DASH[lang];
  const x = DASH2[lang];
  const w = WORKSPACE[lang];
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
    else if (name !== item?.nameEnglish.trim() && findDuplicate(name, items, item?.id)) e.name = fmt(x.form.errDup, { name });
    const p = checkPrice(f.priceInr);
    if (!p.ok) e.price = p.reason === "too_large" ? x.form.errPriceMax : x.form.errPrice;
    const q = checkQuantity(f.stockQty);
    if (!q.ok) e.stock = q.reason === "negative" ? x.form.errQtyNeg : q.reason === "too_large" ? x.form.errQtyMax : x.form.errQty;
    if (!f.category.trim()) e.cat = x.form.errCat;
    if (f.lowAt.trim() && checkStockThreshold(f.lowAt) === undefined) e.low = w.thresholdError;
    return e;
  }, [f, items, item?.id, item?.nameEnglish, w.thresholdError, x]);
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
      lowStockThreshold: f.lowAt.trim() === "" ? item ? undefined : lowStockAt : Number(f.lowAt),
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
        <label>{x.form.lowAt}<input inputMode="numeric" placeholder={String(lowStockAt)} value={f.lowAt} aria-invalid={!!show("low")} aria-describedby="f-low-e" onBlur={() => touch("low")} onChange={(e) => setF({ ...f, lowAt: e.target.value.replace(/\D/g, "").slice(0, 6) })} />{err("low", show("low"))}</label>
        <div className="d-actions">
          <button type="button" className="btn btn-light btn-sm" onClick={onClose}>{d.m.cancel}</button>
          <button type="submit" className="btn btn-primary btn-sm" disabled={busy}>{busy ? x.form.saving : d.m.save}</button>
        </div>
      </form>
    </Modal>
  );
}

function ShopForm({ initial, onSubmit, onToast }: { initial: Profile | null; onSubmit: (p: { shopName: string; ownerName: string; city: string; preferredDialect: Locale }) => Promise<void>; onToast: (m: string) => void }) {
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
      <h2>{d.setup.title}</h2>
      <p className="d-hint">{d.setup.sub}</p>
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
  };
  const [label, tone] = map[status];
  return <span className={`pill ${tone}`} role="status">{label}</span>;
}

type SortKey = "name" | "price" | "stock";
const TABS = ["overview", "inventory", "sales", "khaata", "orders", "gst", "settings"] as const;
type Tab = (typeof TABS)[number];
const NAV_ICONS = { overview: LayoutDashboard, inventory: Package, sales: ChartNoAxesCombined, khaata: BookOpen, orders: ShoppingBag, gst: ReceiptText, settings: Settings };
const VIEW_FEEDS = {
  overview: ["products", "ledger", "orders"],
  inventory: ["products"], sales: ["ledger"], khaata: ["ledger"], orders: ["orders"], gst: ["ledger"], settings: [],
} as const;

export default function Dashboard() {
  const auth = useAuth();
  return <Workspace key={`${auth.mode}:${auth.user?.uid ?? ""}`} />;
}

function Workspace() {
  const { lang } = useI18n();
  const d = DASH[lang];
  const x = DASH2[lang];
  const w = WORKSPACE[lang];
  const router = useRouter();
  const params = useSearchParams();
  const auth = useAuth();
  const m = useMerchant();
  const scroll = useRef<HTMLElement>(null);
  const heading = useRef<HTMLHeadingElement>(null);

  const requested = params.get("view") as Tab | null;
  const tab = requested && TABS.includes(requested) ? requested : "overview";
  const preferencesKey = auth.user?.uid ? `vf-dashboard-preferences:${auth.user.uid}` : null;
  const [prefs, setPrefs] = useState(DEFAULT_PREFS);
  const [periodOverride, setPeriod] = useState<Period>();
  const period = periodOverride ?? prefs.period;
  useEffect(() => {
    if (!preferencesKey) return;
    try { setPrefs(readDashboardPrefs(localStorage.getItem(preferencesKey))); } catch {}
  }, [preferencesKey]);
  const savePrefs = (next: DashboardPrefs) => {
    if (!preferencesKey) return;
    try { localStorage.setItem(preferencesKey, JSON.stringify(next)); } catch { /* Keep preferences for this session if storage is unavailable. */ }
    setPrefs(next);
    setPeriod(undefined);
  };
  const [filter, setFilter] = useState("all");
  const [category, setCategory] = useState("");
  const lowStockView = params.get("stock") === "low";
  const stockFilter = lowStockView ? "low" : filter;
  const href = (next: Tab, low = false) => {
    const query = new URLSearchParams(params.toString());
    if (next === "overview") query.delete("view");
    else query.set("view", next);
    if (low) query.set("stock", "low");
    else query.delete("stock");
    return `/dashboard${query.size ? "?" + query : ""}`;
  };
  const changeFilter = (next: string) => {
    setFilter(next);
    if (lowStockView) window.history.replaceState(null, "", href("inventory"));
  };
  const [q, setQ] = useState("");
  useEffect(() => { if (tab === "inventory" && lowStockView) { setQ(""); setCategory(""); } }, [tab, lowStockView]);
  const [sort, setSort] = useState<{ key: SortKey; dir: 1 | -1 }>({ key: "name", dir: 1 });
  const [modal, setModal] = useState<null | { item: Product | null } | "voice" | { remove: Product }>(null);
  const closeModal = useCallback(() => setModal(null), []);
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

  useEffect(() => {
    if (auth.mode === "signedOut") router.replace("/login");
  }, [auth.mode, router]);
  useEffect(() => {
    if (!toast) return;
    const id = window.setTimeout(() => setToast(null), toast.action ? 6000 : 3200);
    return () => window.clearTimeout(id);
  }, [toast]);
  const lastTab = useRef(tab);
  useEffect(() => {
    if (lastTab.current === tab) return;
    lastTab.current = tab;
    scroll.current?.scrollTo?.({ top: 0, behavior: "instant" });
    window.scrollTo({ top: 0, behavior: "instant" });
    heading.current?.focus();
  }, [tab]);

  const { items, profile, status, actions, ledger, orders, feeds, lastSyncedAt } = m;
  const summary = useMemo(() => summarizeInventory(items, prefs.lowStock), [items, prefs.lowStock]);
  const categories = useMemo(() => Array.from(new Set(items.map((i) => i.category))).sort(), [items]);
  const report = useMemo(() => summarizePeriod(ledger, period, Date.now()), [ledger, period, tab]);
  const undated = ledger.some((row) => (row.entryType === "SALE" || row.entryType === "PURCHASE" || row.entryType === "EXPENSE") && !Number.isFinite(row.createdAtMs));

  const visible = useMemo(() => {
    const needle = q.trim().toLowerCase();
    const rows = items.filter((i) => {
      if (stockFilter === "low" && !isLowStock(i, prefs.lowStock)) return false;
      if (stockFilter === "out" && i.stockQty > 0) return false;
      if (category && i.category !== category) return false;
      if (!needle) return true;
      return [i.nameEnglish, i.nameRegional, i.category, i.skuCode, i.hsnCode, ...(i.aliases ?? [])].some((v) => v?.toLowerCase().includes(needle));
    });
    const mul = sort.dir;
    return rows.sort((a, b) => {
      if (sort.key === "price") return (a.priceInr - b.priceInr) * mul;
      if (sort.key === "stock") return (a.stockQty - b.stockQty) * mul;
      return a.nameEnglish.localeCompare(b.nameEnglish) * mul;
    });
  }, [items, stockFilter, category, prefs.lowStock, q, sort]);

  if (auth.mode === "loading" || auth.mode === "signedOut" || (auth.mode === "user" && !auth.user)) {
    return <main className="w-loading" aria-busy="true"><p role="status">{d.st.loading}</p></main>;
  }

  const needsSetup = profile !== undefined && (profile === null || !profile.onboardingCompleted);
  const shopName = profile?.shopName || w.workspace;
  const labels = { overview: w.overview, inventory: x.tabInventory, sales: w.sales, khaata: x.tabKhaata, orders: w.orders, gst: w.gst, settings: x.tabSettings };
  const subtitles = { overview: w.overviewHint, inventory: w.inventoryHint, sales: w.salesHint, khaata: "", orders: w.ordersHint, gst: w.gstHint, settings: "" };
  const sources = [feeds.profile, ...VIEW_FEEDS[tab].map((feed) => feeds[feed])];
  const unavailable = feeds.profile === "error" || (!needsSetup && sources.includes("error"));
  const waiting = feeds.profile === "waiting" || (!needsSetup && sources.includes("waiting"));
  const hasPeriod = tab === "overview" || tab === "sales" || tab === "gst";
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
  const outOfStock = items.filter((item) => item.stockQty <= 0).length;
  const statusOf = (item: Product) => item.stockQty <= 0 ? "out" : isLowStock(item, prefs.lowStock) ? "low" : "ok";
  const th = (key: SortKey, label: string, cls = "") => (
    <th scope="col" className={cls} aria-sort={ariaSort(key)}>
      <button className="d-sortbtn" onClick={() => toggleSort(key)} aria-label={fmt(x.sort.by, { col: label })}>{label}<Icon d={I.sort} size={12} /></button>
    </th>
  );

  return (
    <div className="dash w-shell">
      <a href="#workspace-content" className="skip">{w.skip}</a>
      <aside className="d-side w-sidebar" data-lenis-prevent>
        <div className="w-brand">
          <Link href="/" className="logo" aria-label="Vyapar Flow"><img className="brand-wordmark" src="/logo.svg" alt="" /></Link>
        </div>
        <div className="w-shop">
          <span className="w-glyph"><Store size={19} /></span>
          <div><strong>{shopName}</strong>{profile?.city && <small>{profile.city}</small>}{profile?.businessCategory && <small>{profile.businessCategory}</small>}</div>
        </div>
        {!needsSetup && <nav className="w-nav" aria-label={w.workspace}>
          {TABS.map((view) => {
            const Glyph = NAV_ICONS[view];
            return <Link key={view} href={href(view)} scroll={false} aria-current={tab === view ? "page" : undefined}>
              <Glyph size={18} /><span>{labels[view]}</span>
            </Link>;
          })}
        </nav>}
        <div className="w-sidebar-foot">
          <Link href="/" className="w-inline"><ArrowLeft size={16} />{d.home}</Link>
          <button className="w-inline" onClick={async () => { await auth.signOut(); router.replace("/login"); }}><LogOut size={16} />{d.signOut}</button>
        </div>
      </aside>

      <main className="d-main w-main" ref={scroll} data-lenis-prevent>
        <div className="w-topbar">
          <div className="w-breadcrumb"><span>{w.workspace}</span><ChevronRight size={14} /><strong>{needsSetup ? x.tabSettings : labels[tab]}</strong></div>
          <div className="w-topbar-tools">
            <StatusPill status={status} d={d} x={x} />
            {lastSyncedAt !== null && status === "synced" && <span className="w-sync-time">{fmt(x.lastSynced, { t: relTime(lastSyncedAt, lang, x) })}</span>}
            <LangSwitcher />
          </div>
        </div>

        <div className="w-body" id="workspace-content" tabIndex={-1}>
          {status === "offline" && <div className="w-banner w-warn" role="status">{x.syncOffline}</div>}
          <header className="w-title">
            <div>
              <h1 tabIndex={-1} ref={heading}>{needsSetup ? x.tabSettings : labels[tab]}</h1>
              {!needsSetup && subtitles[tab] && <p>{subtitles[tab]}</p>}
            </div>
            {!needsSetup && !waiting && !unavailable && <div className="w-title-tools">
              {hasPeriod && <label className="w-period"><CalendarDays size={17} /><select aria-label={w.reportingPeriod} value={period} onChange={(e) => setPeriod(Number(e.target.value) as Period)}>
                {REPORT_PERIODS.map((days) => <option key={days} value={days}>{fmt(w.lastDays, { n: days })}</option>)}
              </select></label>}
              {tab === "inventory" && <button className="btn btn-light btn-sm" onClick={() => setModal("voice")}><Icon d={I.mic} />{x.voiceButton}</button>}
              {(tab === "inventory" || tab === "overview") && <button className="btn btn-primary btn-sm" onClick={() => setModal({ item: null })}><Icon d={I.plus} />{d.addItem}</button>}
            </div>}
          </header>

          <div className="w-view" key={tab} aria-busy={waiting && !unavailable}>
            {unavailable ? <div className="w-panel w-empty" role="alert"><p>{w.unavailable}</p><button type="button" className="btn btn-light btn-sm" onClick={m.retry}>{x.retry}</button></div>
            : waiting ? <p className="w-panel w-empty" role="status">{w.waiting}</p>
            : needsSetup ? <ShopForm initial={profile ?? null} onToast={say} onSubmit={(p) => actions.saveProfile(p)} />
            : tab === "overview" ? <Overview report={report} items={items} ledger={ledger} orders={orders} href={href} lowStockAt={prefs.lowStock} />
            : tab === "sales" ? <Sales report={report} />
            : tab === "orders" ? <Orders orders={orders} />
            : tab === "gst" ? <Gst report={report} />
            : tab === "khaata" ? <Khaata ledger={ledger} changeCredit={actions.changeCredit} onToast={say} offline={status === "offline"} />
            : tab === "inventory" ? (
              <>
                <Metrics values={[
                  { label: x.m1, value: summary.distinct, icon: <Package size={18} />, hint: fmt(x.m1n, { units: unitsText || "—" }) },
                  { label: x.m2, value: summary.lowStock, icon: <CircleAlert size={18} /> },
                  { label: x.status.out, value: outOfStock, icon: <PackageX size={18} /> },
                  { label: x.m3, value: formatInr(summary.retailValueInr), icon: <IndianRupee size={18} />, hint: x.m3n },
                ]} />

                <section className="w-panel w-inventory" data-compact={prefs.compact}>
                  <header className="w-panel-head"><h2>{w.catalog}</h2><p className="num" role="status">{fmt(x.count, { n: visible.length, total: items.length })}</p></header>
                  <div className="w-catalog-tools">
                    <div className="w-stock-filters" role="group" aria-label={w.stockFilter}>
                      {[["all", w.allProducts], ["low", x.m2], ["out", x.status.out]].map(([value, text]) => (
                        <button key={value} type="button" aria-pressed={stockFilter === value} onClick={() => changeFilter(value)}>{text}</button>
                      ))}
                    </div>
                    <div className="w-table-tools">
                      <label className="d-search">
                        <Icon d={I.search} />
                        <input type="search" value={q} onChange={(e) => setQ(e.target.value)} placeholder={w.inventorySearch} aria-label={w.inventorySearch} />
                      </label>
                      <select className="w-select" aria-label={x.th.category} value={category} onChange={(e) => setCategory(e.target.value)}>
                        <option value="">{d.f.all} · {x.th.category}</option>
                        {categories.map((name) => <option key={name} value={name}>{catLabel(name, d)}</option>)}
                      </select>
                    </div>
                  </div>

                  <div className="d-tablewrap w-inventory-table" role="region" aria-label={w.catalog} tabIndex={0}>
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
                                <span lang="hi">{[i.nameRegional !== i.nameEnglish ? i.nameRegional : "", i.skuCode].filter(Boolean).join(" · ")}</span>
                              </th>
                              <td className="hide-md" data-label={x.th.category}>{catLabel(i.category, d)}
                                {(i.hsnCode || Number.isFinite(i.gstRatePercent)) && <small className="w-item-tax">{[i.hsnCode && `HSN ${i.hsnCode}`, Number.isFinite(i.gstRatePercent) && `GST ${i.gstRatePercent}%`].filter(Boolean).join(" · ")}</small>}
                              </td>
                              <td className="r num w-unit-price" data-label={x.th.price}>{formatInr(i.priceInr)}<small> / {un}</small></td>
                              <td data-label={x.th.stock}>
                                <div className="d-step">
                                  <button aria-label={fmt(x.minusAria, { name: i.nameEnglish, unit: un })} disabled={i.stockQty <= 0 || status === "offline"} onClick={() => guard(() => actions.adjustStock(i.id, -1))}><Icon d={I.minus} size={14} /></button>
                                  <span className="d-qty num">{i.stockQty} {un}</span>
                                  <button aria-label={fmt(x.plusAria, { name: i.nameEnglish, unit: un })} disabled={i.stockQty >= 1_000_000 || status === "offline"} onClick={() => guard(() => actions.adjustStock(i.id, 1))}><Icon d={I.plus} size={14} /></button>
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
                    {visible.length === 0 && <p className="d-empty">{d.empty}</p>}
                  </div>
                </section>
              </>
            ) : (
              profile && <ShopSettings profile={profile} prefs={prefs} updateShop={actions.updateShop} savePrefs={savePrefs} onToast={say} />
            )}
            {!unavailable && !waiting && !needsSetup && hasPeriod && undated && <p className="d-hint">{w.withoutDates}</p>}
          </div>
        </div>
      </main>

      {modal === "voice" && <VoiceModal onClose={closeModal} />}
      {modal && typeof modal === "object" && "remove" in modal && (
        <ConfirmRemove
          item={modal.remove}
          onCancel={closeModal}
          onConfirm={async () => {
            const removed = modal.remove;
            const ok = await guard(() => actions.deleteProduct(removed.id));
            if (ok) {
              setModal(null);
              say(x.removed);
            }
          }}
        />
      )}
      {modal && typeof modal === "object" && "item" in modal && (
        <ItemForm
          item={modal.item}
          items={items}
          lowStockAt={prefs.lowStock}
          onClose={closeModal}
          onSave={async (draft) => {
            const ok = await guard(() => (modal.item ? actions.updateProduct(modal.item, draft) : actions.createProduct(draft)), modal.item ? d.updated : d.added);
            if (ok) setModal(null);
          }}
        />
      )}
      {toast && <Toast key={toast.id} msg={toast.msg} action={toast.action} />}
    </div>
  );
}
