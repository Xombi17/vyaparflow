"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useMemo, useRef, useState } from "react";
import { LANGS, useI18n, type Lang } from "@/lib/i18n";
import { DASH, fmt, type DashDict } from "@/lib/dict/dash";
import { gsap, useGSAP, MOTION_OK } from "@/lib/gsap";
import { ApiError, type Locale } from "@/lib/api";
import { LOW_STOCK_AT, useMerchant, type Product, type ProductDraft, type Profile, type SyncStatus } from "@/lib/merchant";
import { useAuth } from "@/lib/auth";
import { LangSwitcher, Mark } from "../landing/Nav";

const inr = (n: number) => "₹" + n.toLocaleString("en-IN");
const isLow = (i: Product) => i.stockQty <= LOW_STOCK_AT;

function unitLabel(u: string, d: DashDict) {
  if (/^(pc|pcs|piece|pieces)$/i.test(u)) return d.pcs;
  if (/^(m|meter|meters|metre|metres)$/i.test(u)) return d.meters;
  return u;
}
function catLabel(c: string, d: DashDict) {
  const k = c.toLowerCase() as keyof DashDict["f"];
  return k in d.f && k !== "all" && k !== "low" ? d.f[k] : c;
}
const localeForSite = (l: Lang): Locale => (l === "en" ? "en-IN" : l === "mr" ? "mr-IN" : l === "ta" ? "ta-IN" : "hi-IN");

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
};

function CountUp({ value, money }: { value: number; money?: boolean }) {
  const ref = useRef<HTMLSpanElement>(null);
  const shown = useRef(0);
  useGSAP(
    () => {
      const o = { v: shown.current };
      const write = () => {
        shown.current = o.v;
        if (ref.current) ref.current.textContent = money ? inr(Math.round(o.v)) : String(Math.round(o.v));
      };
      const mm = gsap.matchMedia();
      mm.add(MOTION_OK, () => {
        gsap.to(o, { v: value, duration: 1, ease: "power3.out", onUpdate: write });
      });
      mm.add("(prefers-reduced-motion: reduce)", () => {
        o.v = value;
        write();
      });
    },
    { dependencies: [value] },
  );
  return <span ref={ref}>{money ? inr(value) : value}</span>;
}

function Modal({ children, label, onClose }: { children: React.ReactNode; label: string; onClose: () => void }) {
  const box = useRef<HTMLDivElement>(null);
  useGSAP(() => {
    gsap.matchMedia().add(MOTION_OK, () => {
      gsap.from(".d-scrim", { opacity: 0, duration: 0.3 });
      gsap.from(box.current, { y: 40, scale: 0.96, opacity: 0, duration: 0.5, ease: "power3.out" });
    });
  });
  useEffect(() => {
    const esc = (e: KeyboardEvent) => e.key === "Escape" && onClose();
    document.addEventListener("keydown", esc);
    return () => document.removeEventListener("keydown", esc);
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
  const root = useRef<HTMLDivElement>(null);
  const [done, setDone] = useState(false);

  useGSAP(
    () => {
      if (live) return;
      const chars = graphemes(d.v.phrase);
      const text = root.current!.querySelector(".v-text") as HTMLElement;
      const mm = gsap.matchMedia();
      mm.add(MOTION_OK, () => {
        const o = { n: 0 };
        gsap.to(o, { n: chars.length, duration: Math.max(1.4, chars.length * 0.07), ease: "none", delay: 0.5, onUpdate: () => (text.textContent = chars.slice(0, Math.round(o.n)).join("")), onComplete: () => setDone(true) });
        gsap.fromTo(".v-ring", { scale: 1, opacity: 0.6 }, { scale: 2.2, opacity: 0, duration: 1.6, repeat: -1, stagger: 0.5 });
      });
      mm.add("(prefers-reduced-motion: reduce)", () => {
        text.textContent = d.v.phrase;
        setDone(true);
      });
    },
    { scope: root, dependencies: [lang, live] },
  );
  useGSAP(() => { if (done) gsap.from(".v-draft", { y: 20, opacity: 0, duration: 0.6, ease: "power3.out" }); }, { scope: root, dependencies: [done] });

  return (
    <Modal label={d.v.title} onClose={onClose}>
      <div ref={root} className="v-body">
        <h2>{d.v.title}</h2>
        {live ? (
          <>
            <p className="d-hint">{d.liveHint}</p>
            <div className="d-actions"><button className="btn btn-primary btn-sm" onClick={onClose}>{d.v.close}</button></div>
          </>
        ) : (
          <>
            <p className="d-hint">{d.v.hint}</p>
            <div className="v-orb"><i className="v-ring" /><i className="v-ring" /><b /></div>
            <p className="v-status">{done ? d.v.draft : d.v.listening}</p>
            <p className="v-quote">“<span className="v-text" />”</p>
            {done && <div className="v-draft"><strong>Mysore Silk Saree — Royal Blue</strong><span>₹5,200 · 3 {d.pcs}</span></div>}
            <div className="d-actions">
              <button className="btn btn-light btn-sm" onClick={onClose}>{d.v.close}</button>
              <button className="btn btn-primary btn-sm" disabled={!done} onClick={onConfirm} style={{ opacity: done ? 1 : 0.5 }}>{d.v.confirm}</button>
            </div>
          </>
        )}
      </div>
    </Modal>
  );
}

function ItemForm({ item, onSave, onClose }: { item: Product | null; onSave: (d: ProductDraft) => Promise<void>; onClose: () => void }) {
  const { lang } = useI18n();
  const d = DASH[lang];
  const [busy, setBusy] = useState(false);
  const [f, setF] = useState({
    nameEnglish: item?.nameEnglish ?? "",
    nameRegional: item?.nameRegional ?? "",
    priceInr: String(item?.priceInr ?? ""),
    stockQty: String(item?.stockQty ?? ""),
    unit: item?.unit ?? "piece",
    category: item?.category ?? "General",
  });
  const valid = f.nameEnglish.trim().length > 0 && f.nameEnglish.length <= 120 && f.priceInr !== "" && f.stockQty !== "" && f.category.trim().length > 0;
  return (
    <Modal label={item ? d.m.editTitle : d.m.addTitle} onClose={onClose}>
      <form
        className="d-form"
        onSubmit={async (e) => {
          e.preventDefault();
          if (!valid || busy) return;
          setBusy(true);
          await onSave({ nameEnglish: f.nameEnglish.trim(), nameRegional: f.nameRegional.trim(), priceInr: Number(f.priceInr), stockQty: Number(f.stockQty), unit: f.unit, category: f.category.trim() });
          setBusy(false);
        }}
      >
        <h2>{item ? d.m.editTitle : d.m.addTitle}</h2>
        <label>{d.m.name}<input autoFocus maxLength={120} value={f.nameEnglish} onChange={(e) => setF({ ...f, nameEnglish: e.target.value })} /></label>
        <label>{d.m.regional}<input lang="hi" maxLength={120} value={f.nameRegional} onChange={(e) => setF({ ...f, nameRegional: e.target.value })} /></label>
        <div className="d-two">
          <label>{d.m.price}<input inputMode="numeric" value={f.priceInr} onChange={(e) => setF({ ...f, priceInr: e.target.value.replace(/\D/g, "").slice(0, 8) })} /></label>
          <label>{d.m.stock}<input inputMode="numeric" value={f.stockQty} onChange={(e) => setF({ ...f, stockQty: e.target.value.replace(/\D/g, "").slice(0, 7) })} /></label>
        </div>
        <div className="d-two">
          <label>{d.m.unit}<input maxLength={24} value={f.unit} onChange={(e) => setF({ ...f, unit: e.target.value })} /></label>
          <label>{d.m.category}<input maxLength={50} value={f.category} onChange={(e) => setF({ ...f, category: e.target.value })} /></label>
        </div>
        <div className="d-actions">
          <button type="button" className="btn btn-light btn-sm" onClick={onClose}>{d.m.cancel}</button>
          <button type="submit" className="btn btn-primary btn-sm" disabled={!valid || busy} style={{ opacity: valid && !busy ? 1 : 0.5 }}>{d.m.save}</button>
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
      <div className="d-actions"><button className="btn btn-primary btn-sm" type="submit" disabled={busy} style={{ opacity: busy ? 0.6 : 1 }}>{d.sd.save}</button></div>
    </form>
  );
}

function Toast({ msg }: { msg: string }) {
  const ref = useRef<HTMLDivElement>(null);
  useGSAP(() => { gsap.matchMedia().add(MOTION_OK, () => { gsap.from(ref.current, { y: 30, opacity: 0, scale: 0.95, duration: 0.45, ease: "back.out(2)" }); }); });
  return <div className="d-toast" role="status" ref={ref}>{msg}</div>;
}

function StatusPill({ status, d }: { status: SyncStatus; d: DashDict }) {
  const map: Record<SyncStatus, [string, string]> = {
    loading: [d.st.loading, "idle"],
    synced: [d.synced, "ok"],
    pending: [d.st.pending, "wait"],
    stale: [d.st.stale, "wait"],
    error: [d.st.error, "bad"],
    sample: [d.st.sample, "idle"],
  };
  const [label, tone] = map[status];
  return <span className={`pill ${tone}`} role="status">{label}</span>;
}

export default function Dashboard() {
  const { lang } = useI18n();
  const d = DASH[lang];
  const router = useRouter();
  const auth = useAuth();
  const m = useMerchant();
  const root = useRef<HTMLDivElement>(null);

  const [tab, setTab] = useState<"catalog" | "shop">("catalog");
  const [filter, setFilter] = useState<string>("all"); // all | low | cat:<name>
  const [q, setQ] = useState("");
  const [modal, setModal] = useState<null | { item: Product | null } | "voice">(null);
  const [toast, setToast] = useState<{ id: number; msg: string } | null>(null);

  const say = (msg: string) => setToast({ id: Date.now(), msg });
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
    const id = window.setTimeout(() => setToast(null), 2800);
    return () => window.clearTimeout(id);
  }, [toast]);
  // Switching account or mode clears local view state
  useEffect(() => {
    setFilter("all");
    setQ("");
    setTab("catalog");
    setModal(null);
  }, [auth.user?.uid, auth.mode]);

  const { items, profile, status, actions, live } = m;
  const lowItems = items.filter(isLow);
  const totalPieces = items.reduce((a, i) => a + i.stockQty, 0);
  const value = items.reduce((a, i) => a + i.priceInr * i.stockQty, 0);
  const categories = useMemo(() => Array.from(new Set(items.map((i) => i.category))).slice(0, 8), [items]);

  const visible = useMemo(() => {
    const needle = q.trim().toLowerCase();
    return items.filter((i) => {
      if (filter === "low" && !isLow(i)) return false;
      if (filter.startsWith("cat:") && i.category !== filter.slice(4)) return false;
      return !needle || i.nameEnglish.toLowerCase().includes(needle) || i.nameRegional.toLowerCase().includes(needle);
    });
  }, [items, filter, q]);

  useGSAP(
    () => {
      gsap.matchMedia().add(MOTION_OK, () => {
        gsap.from(".d-side > *", { x: -20, opacity: 0, stagger: 0.07, duration: 0.7, ease: "power3.out" });
        gsap.from(".d-head > *, .d-stat", { y: 18, opacity: 0, stagger: 0.07, duration: 0.7, ease: "power3.out", delay: 0.1 });
      });
    },
    { scope: root, dependencies: [auth.mode === "loading" || auth.mode === "signedOut"] },
  );
  useGSAP(
    () => {
      gsap.matchMedia().add(MOTION_OK, () => {
        gsap.from(".d-row:not(.d-th)", { y: 16, opacity: 0, stagger: 0.05, duration: 0.5, ease: "power3.out", clearProps: "transform,opacity" });
      });
    },
    { scope: root, dependencies: [filter, tab, lang, status === "loading"] },
  );

  if (auth.mode === "loading" || auth.mode === "signedOut") return <div className="soon"><p className="d-hint">{d.st.loading}</p></div>;

  const needsSetup = live && profile !== undefined && (profile === null || !profile.onboardingCompleted);
  const shopName = profile?.shopName || "—";

  const bump = (el: HTMLElement) => {
    gsap.matchMedia().add(MOTION_OK, () => {
      const n = el.closest(".d-stock")?.querySelector(".d-qty");
      if (n) gsap.fromTo(n, { scale: 1.35 }, { scale: 1, duration: 0.45, ease: "back.out(3)" });
    });
  };

  const share = async (i: Product) => {
    const text = `${i.nameEnglish}\n${i.nameRegional}\n${inr(i.priceInr)} · ${i.stockQty} ${unitLabel(i.unit, d)}`;
    try { await navigator.clipboard.writeText(text); } catch {}
    say(d.copied);
  };
  const ask = () => {
    setTab("catalog");
    setFilter("low");
    say(fmt(d.askAnswer, { n: lowItems.length, names: lowItems.map((i) => i.nameEnglish.split(" — ")[0]).join(", ") }));
  };

  return (
    <div className="dash" ref={root}>
      <aside className="d-side">
        <div className="d-brand">
          <Link href="/" className="logo" aria-label="VyaparFlow"><Mark />VyaparFlow</Link>
          <Link href="/" className="d-home"><Icon d={I.back} size={14} /> {d.home}</Link>
        </div>
        <div className="d-shopcard">
          <small>{live ? (auth.user?.name ?? "") : d.practice}</small>
          <strong>{shopName}</strong>
          <span>{live ? profile?.city ?? "" : d.city}</span>
        </div>
        <nav className="d-nav" aria-label="Dashboard">
          <button aria-current={tab === "catalog"} onClick={() => setTab("catalog")}>{d.tabCatalog}</button>
          <button aria-current={tab === "shop"} onClick={() => setTab("shop")}>{d.tabShop}</button>
        </nav>
        <button className="d-voice" onClick={() => setModal("voice")}>{d.voiceSpeed} <Icon d={I.timer} /></button>
        <div className="d-foot">
          <small>{live ? auth.user?.email ?? "" : d.email}</small>
          {live ? (
            <button className="btn btn-light btn-sm" onClick={async () => { await auth.signOut(); router.replace("/login"); }}><Icon d={I.user} /> {d.signOut}</button>
          ) : (
            <Link href="/login" className="btn btn-light btn-sm"><Icon d={I.user} /> {d.switchShop}</Link>
          )}
        </div>
      </aside>

      <section className="d-main">
        <header className="d-head">
          <div>
            <h1>{shopName}</h1>
            <p><StatusPill status={status} d={d} /></p>
          </div>
          <div className="d-head-actions">
            <LangSwitcher />
            {!needsSetup && (
              <>
                <button className="btn btn-light btn-sm" onClick={() => setModal("voice")}><Icon d={I.mic} /> {d.phoneVoice}</button>
                <button className="btn btn-primary btn-sm" onClick={() => setModal({ item: null })}><Icon d={I.plus} /> {d.addItem}</button>
              </>
            )}
          </div>
        </header>

        {needsSetup ? (
          <ShopForm initial={profile ?? null} setup onToast={say} onSubmit={(p) => actions.saveProfile(p)} />
        ) : tab === "catalog" ? (
          <>
            <div className="d-stats">
              <div className="d-stat"><small>{d.s1}</small><strong><CountUp value={items.length} /></strong><span>{fmt(d.s1n, { n: totalPieces })}</span></div>
              <div className="d-stat"><small>{d.s2}</small><strong><CountUp value={lowItems.length} /></strong>
                <button className="d-link" onClick={() => setFilter("low")}>{fmt(d.s2n, { n: lowItems.length })}</button></div>
              <div className="d-stat"><small>{d.s3}</small><strong><CountUp value={value} money /></strong><span>{d.s3n}</span></div>
            </div>

            <div className="d-tools">
              <label className="d-search">
                <Icon d={I.search} />
                <input value={q} onChange={(e) => setQ(e.target.value)} placeholder={d.search} aria-label={d.search} />
              </label>
              <button className="btn btn-light" onClick={ask}><Icon d={I.mic} /> {d.ask}</button>
            </div>

            <div className="d-chips" role="tablist">
              <button role="tab" aria-selected={filter === "all"} onClick={() => setFilter("all")}>{d.f.all}</button>
              {categories.map((c) => (
                <button key={c} role="tab" aria-selected={filter === "cat:" + c} onClick={() => setFilter("cat:" + c)}>{catLabel(c, d)}</button>
              ))}
              <button role="tab" aria-selected={filter === "low"} onClick={() => setFilter("low")}>{d.f.low}</button>
            </div>

            <div className="d-table" aria-busy={status === "loading"}>
              <div className="d-row d-th" aria-hidden>
                <span>{d.th.item}</span><span>{d.th.price}</span><span>{d.th.stock}</span><span>{d.th.manage}</span>
              </div>
              {status === "loading" && <p className="d-empty">{d.st.loading}</p>}
              {status !== "loading" && visible.length === 0 && <p className="d-empty">{d.empty}</p>}
              {visible.map((i) => (
                <div className="d-row" key={i.id}>
                  <div className="d-name">
                    <strong>{i.nameEnglish}</strong>
                    <span lang="hi">{[i.nameRegional, catLabel(i.category, d), i.source ? d.src[i.source] : ""].filter(Boolean).join(" · ")}</span>
                  </div>
                  <div className="d-price">{inr(i.priceInr)}</div>
                  <div className="d-stock">
                    <div className="d-step">
                      <button aria-label="−" disabled={i.stockQty <= 0} onClick={(e) => { bump(e.currentTarget); guard(() => actions.setStock(i.id, i.stockQty - 1)); }}><Icon d={I.minus} size={14} /></button>
                      <span className="d-qty">{i.stockQty} {unitLabel(i.unit, d)}</span>
                      <button aria-label="+" onClick={(e) => { bump(e.currentTarget); guard(() => actions.setStock(i.id, i.stockQty + 1)); }}><Icon d={I.plus} size={14} /></button>
                    </div>
                    {isLow(i) && <em>{fmt(d.low, { n: i.stockQty })}</em>}
                  </div>
                  <div className="d-manage">
                    <button className="btn btn-light btn-sm" onClick={() => share(i)}><Icon d={I.share} size={14} /> {d.share}</button>
                    <button className="d-ico" aria-label={d.edit} onClick={() => setModal({ item: i })}><Icon d={I.edit} /></button>
                    <button className="d-ico" aria-label={d.del} onClick={() => guard(() => actions.deleteProduct(i.id), d.deleted)}><Icon d={I.trash} /></button>
                  </div>
                </div>
              ))}
            </div>
          </>
        ) : (
          <ShopForm initial={profile ?? null} setup={false} onToast={say} onSubmit={(p) => actions.saveProfile(p)} />
        )}
      </section>

      {modal === "voice" && (
        <VoiceModal
          live={live}
          onClose={() => setModal(null)}
          onConfirm={() => {
            actions.addSimulatedVoice({ nameEnglish: "Mysore Silk Saree — Royal Blue", nameRegional: "मैसूर सिल्क साड़ी — रॉयल ब्लू", priceInr: 5200, stockQty: 3, unit: "piece", category: "Sarees" });
            setModal(null);
            setTab("catalog");
            setFilter("all");
            say(d.added);
          }}
        />
      )}
      {modal && modal !== "voice" && (
        <ItemForm
          item={modal.item}
          onClose={() => setModal(null)}
          onSave={async (draft) => {
            const ok = await guard(() => (modal.item ? actions.updateProduct(modal.item.id, draft) : actions.createProduct(draft)), modal.item ? d.updated : d.added);
            if (ok) setModal(null);
          }}
        />
      )}
      {toast && <Toast key={toast.id} msg={toast.msg} />}
    </div>
  );
}
