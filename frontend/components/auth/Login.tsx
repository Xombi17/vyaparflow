"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useRef, useState } from "react";
import { useI18n } from "@/lib/i18n";
import { LOGIN, loginErrorKey } from "@/lib/dict/login";
import { useAuth } from "@/lib/auth";
import { gsap, useGSAP, MOTION_OK } from "@/lib/gsap";
import { Package, RefreshCw, ShieldCheck, Smartphone } from "lucide-react";
import { LangSwitcher } from "../landing/Nav";

export default function Login() {
  const { lang } = useI18n();
  const d = LOGIN[lang];
  const auth = useAuth();
  const router = useRouter();
  const root = useRef<HTMLElement>(null);
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState<keyof typeof d.err | null>(null);

  useEffect(() => {
    if (auth.mode === "user") router.replace("/dashboard");
  }, [auth.mode, router]);

  useGSAP(
    () => {
      gsap.matchMedia().add(MOTION_OK, () => {
        gsap.from(".login-card > *", { y: 16, opacity: 0, stagger: 0.05, duration: 0.5, ease: "power3.out", clearProps: "all" });
      });
    },
    { scope: root },
  );

  const google = async () => {
    setBusy(true);
    setErr(null);
    try {
      await auth.signIn();
    } catch (e) {
      setErr(loginErrorKey(e));
    }
    setBusy(false);
  };

  return (
    <main className="login" ref={root}>
      <header className="login-top">
        <div className="login-lang"><LangSwitcher /></div>
      </header>
      <div className="login-layout">
        <aside className="login-story" aria-hidden="true">
          <img src="/landing/login-shop-portrait.webp" alt="" />
          <div className="login-story-copy"><h2>Run your business,<br />the smarter way.</h2><ul><li><Smartphone />Voice first</li><li><Package />GST ready</li><li><RefreshCw />Always in sync</li></ul></div>
        </aside>
        <section className="login-card" aria-labelledby="login-title">
          <div className="login-intro">
            <Link href="/" className="login-wordmark" aria-label="Vyapar Flow"><img src="/logo.svg" alt="" /></Link>
            <h1 id="login-title" className="h-display">{d.title}</h1>
            <p>{d.sub}</p>
          </div>
          <ul className="login-benefits">
            {d.why.map((w, i) => { const BenefitIcon = [Package, RefreshCw, ShieldCheck][i]; return <li key={w}><BenefitIcon size={20} aria-hidden="true" /><span>{w}</span></li>; })}
          </ul>
          {auth.configured ? (
            <button className="btn btn-primary" onClick={google} disabled={busy} aria-busy={busy}>
              <b aria-hidden style={{ fontSize: 17 }}>G</b>
              {busy ? d.signingIn : d.google}
            </button>
          ) : (
            <p className="d-hint" role="note">{d.notConfigured}</p>
          )}
          {err && <p role="alert" className={err === "cancelled" ? "login-note" : "login-err"}>{d.err[err]}</p>}
          <div className="login-or" aria-hidden><span>{d.or}</span></div>
          <Link className="btn btn-light login-demo" href="/#demo">{d.demo}</Link>
          <p className="d-hint">{d.demoNote}</p>
          <Link href="/" className="d-hint login-back">{d.back}</Link>
        </section>
      </div>
    </main>
  );
}
