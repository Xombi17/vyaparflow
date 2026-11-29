"use client";

import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { LANGS, useI18n, type Lang } from "@/lib/i18n";
import { SITE, fmtS } from "@/lib/dict/site";
import { parseCommand, type DemoProduct, type Intent, type ParseFailure } from "@/lib/demo/parse";
import { applyIntent, cloneState, lowStockProducts, previewIntent, type Change, type DemoState } from "@/lib/demo/state";
import { SAMPLE_LEDGER, SAMPLE_PARTIES, SAMPLE_PRODUCTS } from "@/lib/sample";
import { canonicalUnit, checkPrice, checkQuantity, formatInr, isLowStock, summarizeInventory } from "@/lib/inventory";
import { khaataBalances, totalOutstanding } from "@/lib/khaata";
import { DASH2 } from "@/lib/dict/dash2";
import Link from "next/link";
import { EXTRA } from "@/lib/dict/extra";
import { ArrowRight, Mic, Store, Terminal } from "lucide-react";
import "./Demo.css";

type Phase = "idle" | "listening" | "processing" | "draft" | "saved" | "synced";
type Outcome =
  | null
  | { type: "draft"; intent: Intent }
  | { type: "error"; failure: ParseFailure }
  | { type: "answer"; low: DemoProduct[] };

const SPEECH_LOCALE: Record<Lang, string> = { en: "en-IN", hi: "hi-IN", hinglish: "hi-IN", mr: "mr-IN", ta: "ta-IN" };
const WAVE = [6, 13, 8, 22, 12, 32, 18, 28, 15, 41, 23, 51, 32, 62, 48, 79, 96, 57, 84, 67, 36, 54, 28, 42, 21, 34, 13, 26, 9, 19, 7, 12, 5];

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
  const [title, emphasis] = s.title.split("\n");
  const x = DASH2[lang];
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
  const commandInput = useRef<HTMLInputElement>(null);
  const draftTitle = useRef<HTMLElement>(null);
  const rec = useRef<SpeechRec | null>(null);
  const timers = useRef<number[]>([]);

  useEffect(() => setCmdLang(lang), [lang]);
  useEffect(() => setMicOk(getSpeech() !== null), []);
  useEffect(() => {
    if (outcome?.type === "draft" && document.activeElement === document.body) {
      draftTitle.current?.focus({ preventScroll: true });
    }
  }, [outcome]);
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
    commandInput.current?.focus({ preventScroll: true });
  };

  const cancel = () => { setOutcome(null); setPhase("idle"); setLive(""); commandInput.current?.focus({ preventScroll: true }); };
  const reset = () => { stopMic(); timers.current.forEach(clearTimeout); setState(freshState()); setOutcome(null); setPhase("idle"); setText(""); setFlash(null); setHighlightLow(false); setLive(""); setMicError(""); setView("inventory"); };

  const sum = summarizeInventory(state.products);
  const balances = khaataBalances(state.ledger);
  const lowIds = new Set(lowStockProducts(state).map((p) => p.id));

  const ctrlHtml = LANGS.find((l) => l.code === cmdLang)!.html;
  const statusText = phase === "idle" ? s.inputLabel : phase === "synced" ? s.syncedMsg : s.steps[phase];
  const micButton = micOk && (
    <button type="button" className="dm-micbtn" onClick={toggleMic} aria-pressed={phase === "listening"} aria-label={phase === "listening" ? s.micStop : s.mic} title={phase === "listening" ? s.micStop : s.mic} disabled={phase === "processing"}>
      <Mic size={20} aria-hidden />
    </button>
  );
  const unitLabel = (u: string) => (x.units as Record<string, string>)[u] ?? u;

  return (
    <section className="demo card" id="demo" aria-labelledby="demo-h">
      <div className="dm-aurora" aria-hidden="true" />
      <div className="wrap">
        <div className="sec-head dm-heading">
          <h2 className="h-display h-section" id="demo-h">
            {title}{emphasis && <> <em>{emphasis}</em></>}
          </h2>
          <p>{s.sub}</p>
        </div>

        <div className="dm-stage" data-phase={phase}>
          <div className="dm-console">
            <div className="dm-seg" role="group" aria-label={s.langLabel}>
              {LANGS.map((l) => (
                <button key={l.code} aria-pressed={cmdLang === l.code} onClick={() => setCmdLang(l.code)} lang={l.html}>{l.native}</button>
              ))}
            </div>

            {!outcome && (
              <div className="dm-voice" data-phase={phase}>
                <div className="dm-wave" aria-hidden="true">
                  {WAVE.map((height, index) => (
                    <span key={index} style={{ height: `${height}%`, animationDelay: `${index * -0.04}s` }} />
                  ))}
                </div>
                {micButton || <span className="dm-mic-icon" aria-hidden="true"><Mic size={20} /></span>}
                <p className="dm-status" aria-hidden><i />{statusText}</p>
              </div>
            )}

            <form className="dm-input" onSubmit={(e) => { e.preventDefault(); submit(); }}>
              <label className="sr-only" htmlFor="dm-cmd">{s.inputLabel}</label>
              <div className="dm-field">
                <Terminal size={17} aria-hidden="true" />
                <input ref={commandInput} id="dm-cmd" value={text} onChange={(e) => setText(e.target.value)} placeholder={ex[0]} lang={ctrlHtml} maxLength={200} autoComplete="off" />
                {outcome && micButton}
                <button type="submit" className="btn btn-primary btn-sm" disabled={phase === "processing"}>{s.run}<ArrowRight size={15} aria-hidden="true" /></button>
              </div>
              {micError && <p className="dm-err" role="alert">{micError === "denied" ? s.micDenied : s.micUnsupported}</p>}
            </form>

            <div className="dm-out" aria-live="polite">
              {outcome?.type === "error" && <ErrorCard failure={outcome.failure} s={s} onPick={(p) => { const t = `${text} ${p.nameEnglish}`; setText(t); setOutcome(null); run(t, state); }} />}
              {outcome?.type === "answer" && (
                <div className="dm-card">
                  <strong>{s.lowTitle}</strong>
                  <p>{outcome.low.length ? fmtS(s.lowAnswer, { n: outcome.low.length, names: outcome.low.map((p) => p.nameEnglish).join(", ") }) : s.lowNone}</p>
                </div>
              )}
              {outcome?.type === "draft" && effective && (
                <div className="dm-card dm-draft">
                  <strong ref={draftTitle} tabIndex={-1}>{s.steps.draft}</strong>
                  <p className="dm-meta"><span>{s.heard}</span> “{text}”</p>
                  <p className="dm-meta"><span>{s.action}</span> <b>{actionLabel(outcome.intent, s)}</b></p>
                  <DraftFields intent={outcome.intent} change={effective.change} s={s} edit={edit} setEdit={setEdit} errs={effective.errs} />
                  <div className="dm-actions">
                    <button className="btn btn-light btn-sm" onClick={cancel}>{s.cancel}</button>
                    <button className="btn btn-primary btn-sm" onClick={confirm} disabled={!effective.valid}>{s.confirm}</button>
                  </div>
                </div>
              )}
            </div>

            {outcome?.type !== "draft" && (
              <div className="dm-try">
                <h3>{s.tryThese}</h3>
                <div>
                  {ex.map((e) => (
                    <button key={e} className="dm-chip" lang={ctrlHtml} onClick={() => { setText(e); setOutcome(null); run(e, state); }}>{e}<ArrowRight size={14} aria-hidden="true" /></button>
                  ))}
                </div>
              </div>
            )}
            <p className="sr-only" role="status">{live}</p>
          </div>

          <div className="dm-view" role="group" aria-label={s.shop}>
            <h3 className="dm-shop"><Store size={18} aria-hidden="true" />{s.shop}</h3>

            <div className="dm-viewbar">
              <div className="dm-seg" role="tablist" aria-label={s.shop} onKeyDown={(event) => {
                if (!["ArrowLeft", "ArrowRight", "Home", "End"].includes(event.key)) return;
                event.preventDefault();
                const inventory = event.key === "Home" || (event.key !== "End" && view === "khaata");
                setView(inventory ? "inventory" : "khaata");
                event.currentTarget.querySelector<HTMLButtonElement>(inventory ? "#dm-tab-inv" : "#dm-tab-kh")?.focus();
              }}>
                <button role="tab" id="dm-tab-inv" aria-selected={view === "inventory"} aria-controls="dm-panel" tabIndex={view === "inventory" ? 0 : -1} onClick={() => setView("inventory")}>{x.tabInventory}</button>
                <button role="tab" id="dm-tab-kh" aria-selected={view === "khaata"} aria-controls="dm-panel" tabIndex={view === "khaata" ? 0 : -1} onClick={() => setView("khaata")}>{x.tabKhaata}</button>
              </div>
              <button className="dm-reset2" onClick={reset}>{s.reset}</button>
            </div>

            <div id="dm-panel" className="dm-records" role="tabpanel" aria-labelledby={view === "inventory" ? "dm-tab-inv" : "dm-tab-kh"}>
              {view === "inventory" ? (
                <>
                  <dl className="dm-m3">
                    <div className="dm-m"><dt>{x.m1}</dt><dd className="num">{sum.distinct}</dd></div>
                    <div className="dm-m"><dt>{x.m2}</dt><dd className="num">{sum.lowStock}</dd></div>
                    <div className="dm-m"><dt>{x.m3}</dt><dd className="num">{formatInr(sum.retailValueInr)}</dd></div>
                  </dl>
                  <ul className="dm-list" data-lenis-prevent tabIndex={0} aria-label={s.dash.inventory}>
                    {state.products.map((p) => {
                      const st = p.stockQty <= 0 ? "out" : isLowStock(p) ? "low" : "ok";
                      const un = unitLabel(canonicalUnit(p.unit));
                      return (
                        <li key={p.id} data-flash={flash === p.id || undefined} data-low={(highlightLow && lowIds.has(p.id)) || undefined}>
                          <div className="dm-li-n">
                            <strong>{p.nameEnglish}</strong>
                            {p.nameRegional !== p.nameEnglish && <span lang="hi">{p.nameRegional}</span>}
                          </div>
                          <div className="dm-li-r">
                            <b className="num">{formatInr(p.priceInr)}<span className="dm-unit"> / {un}</span></b>
                            <small data-s={st} className="num">{p.stockQty} {un} · {x.status[st]}</small>
                          </div>
                        </li>
                      );
                    })}
                  </ul>
                </>
              ) : (
                <>
                  <dl className="dm-m3 two">
                    <div className="dm-m"><dt>{x.khTotal}</dt><dd className="num">{formatInr(totalOutstanding(balances))}</dd></div>
                    <div className="dm-m"><dt>{x.khCustomers}</dt><dd className="num">{balances.length}</dd></div>
                  </dl>
                  <ul className="dm-list" data-lenis-prevent tabIndex={0} aria-label={s.dash.khaata}>
                    {balances.map((b) => (
                      <li key={b.party} data-flash={flash === b.party || undefined}>
                        <div className="dm-li-n">
                          <strong>{b.party}</strong>
                          <span>{fmtS(x.khEntries, { n: b.entries })}</span>
                        </div>
                        <div className="dm-li-r"><b className="num">{formatInr(b.owedInr)}</b></div>
                      </li>
                    ))}
                  </ul>
                </>
              )}
            </div>
          </div>
        </div>

        <div className="dm-foot">
          <div>
            <p role="note"><b>{lead(s.sim)}</b> {rest(s.sim)}</p>
            <p>{micOk ? s.micNote : s.micUnsupported}</p>
          </div>
          <Link href="/dashboard">{EXTRA[lang].hero.openDash}<ArrowRight size={16} aria-hidden="true" /></Link>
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
