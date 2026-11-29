"use client";

import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { LANGS, useI18n, type Lang } from "@/lib/i18n";
import { SITE, fmtS } from "@/lib/dict/site";
import { parseCommand, type DemoProduct, type Intent, type ParseFailure } from "@/lib/demo/parse";
import { applyIntent, cloneState, lowStockProducts, previewIntent, type Change, type DemoState } from "@/lib/demo/state";
import { SAMPLE_LEDGER, SAMPLE_PARTIES, SAMPLE_PRODUCTS, SAMPLE_PROFILE } from "@/lib/sample";
import { canonicalUnit, checkPrice, checkQuantity, formatInr, isLowStock, summarizeInventory } from "@/lib/inventory";
import { khaataBalances, totalOutstanding } from "@/lib/khaata";
import { DASH } from "@/lib/dict/dash";
import { DASH2 } from "@/lib/dict/dash2";
import { Mark } from "./Nav";

type Phase = "idle" | "listening" | "processing" | "draft" | "saved" | "synced";
type Outcome =
  | null
  | { type: "draft"; intent: Intent }
  | { type: "error"; failure: ParseFailure }
  | { type: "answer"; low: DemoProduct[] };

const SPEECH_LOCALE: Record<Lang, string> = { en: "en-IN", hi: "hi-IN", hinglish: "hi-IN", mr: "mr-IN", ta: "ta-IN" };
const STEP_ORDER: Phase[] = ["idle", "listening", "processing", "draft", "saved", "synced"];

type SpeechRec = { lang: string; interimResults: boolean; continuous: boolean; start(): void; stop(): void; abort(): void; onresult: ((e: any) => void) | null; onerror: ((e: any) => void) | null; onend: (() => void) | null };
const getSpeech = (): (new () => SpeechRec) | null => {
  if (typeof window === "undefined") return null;
  const w = window as unknown as { SpeechRecognition?: new () => SpeechRec; webkitSpeechRecognition?: new () => SpeechRec };
  return w.SpeechRecognition ?? w.webkitSpeechRecognition ?? null;
};

/** First sentence (ends at ".", "।" or "!") for bold lead-in text; works for every supported script. */
const SENT = /^(.+?[.।!?])(?:\s+|$)([\s\S]*)$/;
const lead = (t: string) => t.match(SENT)?.[1] ?? t;
const rest = (t: string) => t.match(SENT)?.[2] ?? "";

const freshState = (): DemoState => cloneState({ products: SAMPLE_PRODUCTS, ledger: SAMPLE_LEDGER });

export default function Demo() {
  const { lang } = useI18n();
  const s = SITE[lang].demo;
  const x = DASH2[lang];
  const dd = DASH[lang];
  const profileCity = SAMPLE_PROFILE.city;
  const [cmdLang, setCmdLang] = useState<Lang>(lang);
  const ex = SITE[cmdLang].demo.examples;
  const [text, setText] = useState("");
  const [phase, setPhase] = useState<Phase>("idle");
  const [outcome, setOutcome] = useState<Outcome>(null);
  const [state, setState] = useState<DemoState>(freshState);
  const [edit, setEdit] = useState({ qty: "", price: "", amount: "" });
  const [flash, setFlash] = useState<string | null>(null);
  const [highlightLow, setHighlightLow] = useState(false);
  const [view, setView] = useState<"inventory" | "khaata">("inventory");
  const [micOk, setMicOk] = useState(false);
  const [micError, setMicError] = useState<"" | "denied" | "other">("");
  const [live, setLive] = useState("");
  const rec = useRef<SpeechRec | null>(null);
  const timers = useRef<number[]>([]);
  const textRef = useRef(text);
  textRef.current = text;

  useEffect(() => setCmdLang(lang), [lang]);
  useEffect(() => setMicOk(getSpeech() !== null), []);
  useEffect(() => () => { timers.current.forEach(clearTimeout); rec.current?.abort(); }, []);

  const later = (fn: () => void, ms: number) => { timers.current.push(window.setTimeout(fn, ms)); };

  const stopMic = useCallback(() => { rec.current?.abort(); rec.current = null; }, []);

  const run = useCallback((input: string, base: DemoState) => {
    stopMic();
    timers.current.forEach(clearTimeout);
    timers.current = [];
    setMicError("");
    setHighlightLow(false);
    setFlash(null);
    setPhase("processing");
    setLive(s.steps.processing);
    later(() => {
      const r = parseCommand(input, base.products, SAMPLE_PARTIES);
      if (!r.ok) {
        setOutcome({ type: "error", failure: r });
        setPhase("idle");
        setLive(errorText(r, s));
        return;
      }
      if (r.intent.kind === "low_stock") {
        const low = lowStockProducts(base);
        setOutcome({ type: "answer", low });
        setView("inventory");
        setHighlightLow(true);
        setPhase("idle");
        setLive(low.length ? fmtS(s.lowAnswer, { n: low.length, names: low.map((p) => p.nameEnglish).join(", ") }) : s.lowNone);
        return;
      }
      const i = r.intent;
      setEdit({ qty: i.kind === "add_item" ? String(i.qty) : "", price: i.kind === "add_item" || i.kind === "update_price" ? String(i.priceInr) : "", amount: i.kind === "khaata_add" ? String(i.amountInr) : "" });
      setOutcome({ type: "draft", intent: i });
      setPhase("draft");
      setLive(s.steps.draft);
    }, 450);
  }, [s, stopMic]);

  const submit = () => { setOutcome(null); run(text, state); };

  const startMic = () => {
    const Ctor = getSpeech();
    if (!Ctor) return;
    setMicError("");
    setOutcome(null);
    const r = new Ctor();
    r.lang = SPEECH_LOCALE[cmdLang];
    r.interimResults = true;
    r.continuous = false;
    r.onresult = (e: any) => {
      const res = e.results[e.results.length - 1];
      const t = String(res[0].transcript).trim();
      setText(t);
      if (res.isFinal && t) { rec.current = null; run(t, state); }
    };
    r.onerror = (e: any) => {
      rec.current = null;
      setPhase("idle");
      setMicError(e?.error === "not-allowed" || e?.error === "service-not-allowed" ? "denied" : "other");
    };
    r.onend = () => setPhase((p) => (p === "listening" ? "idle" : p));
    rec.current = r;
    setPhase("listening");
    setLive(s.steps.listening);
    try { r.start(); } catch { setPhase("idle"); }
  };

  const toggleMic = () => (phase === "listening" ? (stopMic(), setPhase("idle")) : startMic());

  // Effective intent after the user edits quantity / price / amount, validated like real input.
  const effective = useMemo(() => {
    if (outcome?.type !== "draft") return null;
    const i = outcome.intent;
    const errs: Partial<Record<"quantity" | "price" | "amount", string>> = {};
    let next: Intent = i;
    if (i.kind === "add_item") {
      const q = checkQuantity(edit.qty); const p = checkPrice(edit.price);
      if (!q.ok || q.value === 0) errs.quantity = s.err.invalid.quantity;
      if (!p.ok || p.value === 0) errs.price = s.err.invalid.price;
      if (q.ok && p.ok && q.value > 0 && p.value > 0) next = { ...i, qty: q.value, priceInr: p.value };
    } else if (i.kind === "update_price") {
      const p = checkPrice(edit.price);
      if (!p.ok || p.value === 0) errs.price = s.err.invalid.price; else next = { ...i, priceInr: p.value };
    } else if (i.kind === "khaata_add") {
      const a = checkPrice(edit.amount);
      if (!a.ok || a.value === 0) errs.amount = s.err.invalid.amount; else next = { ...i, amountInr: a.value };
    }
    return { intent: next, errs, valid: Object.keys(errs).length === 0, change: previewIntent(state, next) };
  }, [outcome, edit, state, s]);

  const confirm = () => {
    if (!effective?.valid) return;
    const { state: ns, change } = applyIntent(state, effective.intent);
    setState(ns);
    setOutcome(null);
    setPhase("saved");
    setLive(s.savedMsg);
    setFlash(change.kind === "khaata" ? change.party : "productId" in change ? change.productId : null);
    setView(change.kind === "khaata" ? "khaata" : "inventory");
    later(() => { setPhase("synced"); setLive(s.syncedMsg); }, 600);
    setText("");
  };

  const cancel = () => { setOutcome(null); setPhase("idle"); setLive(""); };
  const reset = () => { stopMic(); timers.current.forEach(clearTimeout); setState(freshState()); setOutcome(null); setPhase("idle"); setText(""); setFlash(null); setHighlightLow(false); setLive(""); setMicError(""); setView("inventory"); };

  const sum = summarizeInventory(state.products);
  const balances = khaataBalances(state.ledger);
  const stepIndex = STEP_ORDER.indexOf(phase);
  const lowIds = new Set(lowStockProducts(state).map((p) => p.id));

  return (
    <section className="demo card" id="demo" aria-labelledby="demo-h">
      <div className="wrap">
        <div className="sec-head">
          <span className="tag"><i /> {s.tag}</span>
          <h2 className="h-display h-section" id="demo-h">{s.title}</h2>
          <p>{s.sub}</p>
        </div>

        <p className="dm-sim" role="note"><b>{lead(s.sim)}</b> {rest(s.sim)}</p>

        <div className="dm-grid">
          <div className="dm-panel">
            <div className="dm-langs" role="group" aria-label={s.langLabel}>
              {LANGS.map((l) => (
                <button key={l.code} aria-pressed={cmdLang === l.code} onClick={() => setCmdLang(l.code)} lang={l.html}>{l.native}</button>
              ))}
            </div>

            {phase !== "idle" && (
            <ol className="dm-steps" aria-label={s.tag}>
              {(["listening", "processing", "draft", "saved", "synced"] as const).map((k) => (
                <li key={k} aria-current={phase === k ? "step" : undefined} data-done={stepIndex > STEP_ORDER.indexOf(k) || undefined}>{s.steps[k]}</li>
              ))}
            </ol>
            )}

            <form className="dm-input" onSubmit={(e) => { e.preventDefault(); submit(); }}>
              <label htmlFor="dm-cmd">{s.inputLabel}</label>
              <div className="dm-row">
                <input id="dm-cmd" value={text} onChange={(e) => setText(e.target.value)} placeholder={ex[0]} lang={LANGS.find((l) => l.code === cmdLang)!.html} maxLength={200} autoComplete="off" />
                {micOk && (
                  <button type="button" className={`btn btn-light btn-sm dm-mic${phase === "listening" ? " on" : ""}`} onClick={toggleMic} aria-pressed={phase === "listening"}>
                    <span className="dm-dot" aria-hidden /> {phase === "listening" ? s.micStop : s.mic}
                  </button>
                )}
                <button type="submit" className="btn btn-primary btn-sm" disabled={phase === "processing"}>{s.run}</button>
              </div>
              <p className="dm-hint">{micOk ? s.micNote : s.micUnsupported}</p>
              {micError && <p className="dm-err" role="alert">{micError === "denied" ? s.micDenied : s.micUnsupported}</p>}
            </form>

            <div className="dm-try">
              <small>{s.tryThese}</small>
              <div>
                {ex.map((e) => (
                  <button key={e} className="dm-chip" lang={LANGS.find((l) => l.code === cmdLang)!.html} onClick={() => { setText(e); setOutcome(null); run(e, state); }}>{e}</button>
                ))}
              </div>
            </div>

            <div className="dm-out" aria-live="polite">
              {phase === "processing" && <p className="dm-muted">{s.steps.processing}…</p>}
              {outcome?.type === "error" && <ErrorCard failure={outcome.failure} s={s} onPick={(p) => { const t = `${text} ${p.nameEnglish}`; setText(t); setOutcome(null); run(t, state); }} />}
              {outcome?.type === "answer" && (
                <div className="dm-card">
                  <strong>{s.lowTitle}</strong>
                  <p>{outcome.low.length ? fmtS(s.lowAnswer, { n: outcome.low.length, names: outcome.low.map((p) => p.nameEnglish).join(", ") }) : s.lowNone}</p>
                </div>
              )}
              {outcome?.type === "draft" && effective && (
                <div className="dm-card">
                  <p className="dm-meta"><span>{s.heard}</span> “{text}”</p>
                  <p className="dm-meta"><span>{s.action}</span> <b>{actionLabel(outcome.intent, s)}</b></p>
                  <DraftFields intent={outcome.intent} change={effective.change} s={s} edit={edit} setEdit={setEdit} errs={effective.errs} />
                  <div className="dm-actions">
                    <button className="btn btn-light btn-sm" onClick={cancel}>{s.cancel}</button>
                    <button className="btn btn-primary btn-sm" onClick={confirm} disabled={!effective.valid}>{s.confirm}</button>
                  </div>
                </div>
              )}
              {(phase === "saved" || phase === "synced") && <p className="dm-ok" role="status">✓ {phase === "saved" ? s.savedMsg : `${s.savedMsg} ${s.syncedMsg}.`}</p>}
            </div>
            <p className="sr-only" role="status">{live}</p>
          </div>

          {/* Replica of the real dashboard (same classes as components/dashboard/Dashboard.tsx) */}
          <div className="dash dm-dash" role="group" aria-label={s.shop}>
            <aside className="d-side">
              <div className="d-brand"><span className="logo"><Mark />VyaparFlow</span></div>
              <div className="d-shopcard">
                <small>{dd.st.sample}</small>
                <strong>{s.shop}</strong>
                <span>{profileCity}</span>
              </div>
              <nav className="d-nav" aria-label={x.tabInventory}>
                <button aria-current={view === "inventory" ? "page" : undefined} onClick={() => setView("inventory")}>{x.tabInventory}</button>
                <button aria-current={view === "khaata" ? "page" : undefined} onClick={() => setView("khaata")}>{x.tabKhaata}</button>
              </nav>
              <div className="d-foot">
                <button className="btn btn-light btn-sm" onClick={reset}>{s.reset}</button>
              </div>
            </aside>

            <section className="d-main">
              <header className="d-head">
                <div>
                  <h1>{s.shop}</h1>
                  <p className="d-sub"><span className="pill idle" role="status">{dd.st.sample}</span></p>
                </div>
              </header>

              {view === "inventory" ? (
                <>
                  <div className="d-stats">
                    <div className="d-stat"><small>{x.m1}</small><strong className="num">{sum.distinct}</strong><span>{sum.byUnit.map((u) => `${u.quantity} ${(x.units as Record<string, string>)[u.unit] ?? u.unit}`).join(" · ")}</span></div>
                    <div className="d-stat"><small>{x.m2}</small><strong className="num">{sum.lowStock}</strong><span>{sum.lowStock ? fmtS(x.m2n, { n: sum.lowStock }) : x.m2none}</span></div>
                    <div className="d-stat"><small>{x.m3}</small><strong className="num">{formatInr(sum.retailValueInr)}</strong><span>{x.m3n}</span></div>
                  </div>
                  <div className="d-tablewrap">
                    <table className="d-tbl">
                      <caption className="sr-only">{s.dash.inventory}</caption>
                      <thead>
                        <tr>
                          <th scope="col">{x.th.product}</th>
                          <th scope="col" className="r">{x.th.price}</th>
                          <th scope="col">{x.th.stock}</th>
                          <th scope="col" className="hide-md">{x.th.status}</th>
                        </tr>
                      </thead>
                      <tbody>
                        {state.products.map((p) => {
                          const st = p.stockQty <= 0 ? "out" : isLowStock(p) ? "low" : "ok";
                          const un = (x.units as Record<string, string>)[canonicalUnit(p.unit)] ?? p.unit;
                          return (
                            <tr key={p.id} data-flash={flash === p.id || undefined} data-low={(highlightLow && lowIds.has(p.id)) || undefined}>
                              <th scope="row" className="d-name" data-label={x.th.product}>
                                <strong>{p.nameEnglish}</strong>
                                <span lang="hi">{p.nameRegional !== p.nameEnglish ? p.nameRegional : ""}</span>
                              </th>
                              <td className="r num" data-label={x.th.price}>{formatInr(p.priceInr)}<small> / {un}</small></td>
                              <td data-label={x.th.stock}><span className="d-qty num">{p.stockQty} {un}</span></td>
                              <td className="hide-md" data-label={x.th.status}><span className={`d-st ${st}`}>{x.status[st]}</span></td>
                            </tr>
                          );
                        })}
                      </tbody>
                    </table>
                  </div>
                </>
              ) : (
                <>
                  <div className="d-stats d-stats2">
                    <div className="d-stat"><small>{x.khTotal}</small><strong className="num">{formatInr(totalOutstanding(balances))}</strong></div>
                    <div className="d-stat"><small>{x.khCustomers}</small><strong className="num">{balances.length}</strong></div>
                  </div>
                  <div className="d-tablewrap">
                    <table className="d-tbl d-tbl-k">
                      <caption className="sr-only">{s.dash.khaata}</caption>
                      <thead><tr><th scope="col">{s.f.party}</th><th scope="col" className="r">{x.khTotal}</th></tr></thead>
                      <tbody>
                        {balances.map((b) => (
                          <tr key={b.party} data-flash={flash === b.party || undefined}>
                            <th scope="row" className="d-name"><strong>{b.party}</strong><span>{fmtS(x.khEntries, { n: b.entries })}</span></th>
                            <td className="r num">{formatInr(b.owedInr)}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                </>
              )}
            </section>
          </div>
        </div>
      </div>
    </section>
  );
}

function actionLabel(i: Intent, s: ReturnType<typeof getS>) {
  if (i.kind === "add_item") return i.existing ? s.actions.restock : s.actions.add_item;
  return s.actions[i.kind];
}
const getS = () => SITE.en.demo;

function errorText(f: ParseFailure, s: ReturnType<typeof getS>): string {
  switch (f.reason) {
    case "empty": return s.err.empty;
    case "unsupported": return s.err.unsupported;
    case "missing": return f.missing.map((m) => s.err.missing[m]).join(" ");
    case "invalid": return s.err.invalid[f.field];
    case "ambiguous": return s.pickOne;
  }
}

function ErrorCard({ failure, s, onPick }: { failure: ParseFailure; s: ReturnType<typeof getS>; onPick: (p: DemoProduct) => void }) {
  return (
    <div className="dm-card dm-card-warn" role="alert">
      <p>{errorText(failure, s)}</p>
      {failure.reason === "ambiguous" && (
        <div className="dm-opts">
          {failure.options.map((o) => <button key={o.id} className="dm-chip" onClick={() => onPick(o)}>{o.nameEnglish}</button>)}
        </div>
      )}
    </div>
  );
}

function DraftFields({ intent, change, s, edit, setEdit, errs }: {
  intent: Intent; change: Change; s: ReturnType<typeof getS>;
  edit: { qty: string; price: string; amount: string }; setEdit: (e: { qty: string; price: string; amount: string }) => void;
  errs: Partial<Record<"quantity" | "price" | "amount", string>>;
}) {
  const field = (id: string, label: string, value: string, on: (v: string) => void, err?: string, mode: "numeric" | "decimal" = "numeric") => (
    <label className="dm-f" htmlFor={id}>
      <span>{label}</span>
      <input id={id} inputMode={mode} value={value} onChange={(e) => on(e.target.value)} aria-invalid={!!err} aria-describedby={err ? `${id}-e` : undefined} />
      {err && <em id={`${id}-e`} className="dm-err">{err}</em>}
    </label>
  );
  if (intent.kind === "add_item") {
    return (
      <div className="dm-fields">
        <div className="dm-f"><span>{s.f.item}</span><b>{intent.name}</b></div>
        {field("dm-qty", `${s.f.quantity} (${canonicalUnit(intent.unit)})`, edit.qty, (v) => setEdit({ ...edit, qty: v }), errs.quantity)}
        {field("dm-price", `${s.f.price} (₹)`, edit.price, (v) => setEdit({ ...edit, price: v }), errs.price, "decimal")}
        {change.kind === "restock" && <p className="dm-diff">{s.f.stock}: {change.before} → <b>{change.after}</b> {change.unit}</p>}
        {change.kind === "new_item" && <p className="dm-diff">{s.actions.add_item}: <b>{change.qty} {change.unit}</b></p>}
      </div>
    );
  }
  if (intent.kind === "khaata_add") {
    return (
      <div className="dm-fields">
        <div className="dm-f"><span>{s.f.party}</span><b>{intent.party}{intent.isNewParty ? ` · ${s.f.newCustomer}` : ""}</b></div>
        {field("dm-amt", `${s.f.amount} (₹)`, edit.amount, (v) => setEdit({ ...edit, amount: v }), errs.amount, "decimal")}
        {change.kind === "khaata" && <p className="dm-diff">{s.f.balance}: {formatInr(change.before)} → <b>{formatInr(change.after)}</b></p>}
      </div>
    );
  }
  if (intent.kind === "update_price") {
    return (
      <div className="dm-fields">
        <div className="dm-f"><span>{s.f.item}</span><b>{intent.product.nameEnglish}</b></div>
        {field("dm-price", `${s.f.price} (₹)`, edit.price, (v) => setEdit({ ...edit, price: v }), errs.price, "decimal")}
        {change.kind === "price" && <p className="dm-diff">{s.f.price}: {formatInr(change.before)} → <b>{formatInr(change.after)}</b></p>}
      </div>
    );
  }
  return null;
}
