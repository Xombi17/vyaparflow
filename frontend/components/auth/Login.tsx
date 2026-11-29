"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useRef, useState } from "react";
import { useI18n } from "@/lib/i18n";
import { LOGIN, loginErrorKey } from "@/lib/dict/login";
import { useAuth } from "@/lib/auth";
import { gsap, useGSAP, MOTION_OK } from "@/lib/gsap";
import { LangSwitcher, Mark } from "../landing/Nav";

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
        gsap.from(".login-card > *", { y: 16, opacity: 0, stagger: 0.05, duration: 0.5, ease: "power3.out" });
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
    <main className="soon login" ref={root}>
      <div className="login-lang"><LangSwitcher /></div>
      <div className="soon-card login-card">
        <Link href="/" className="logo" aria-label="Vyapar Flow"><Mark />Vyapar Flow</Link>
        <h1 className="h-display" style={{ fontSize: "clamp(1.9rem, 4.5vw, 2.7rem)" }}>{d.title}</h1>
        <p>{d.sub}</p>
        <ul className="login-why">
          {d.why.map((w) => <li key={w}>{w}</li>)}
        </ul>
        {auth.configured ? (
          <button className="btn btn-primary" onClick={google} disabled={busy} aria-busy={busy} style={{ width: "100%" }}>
            <b aria-hidden style={{ fontSize: 17 }}>G</b>
            {busy ? d.signingIn : d.google}
          </button>
        ) : (
          <p className="d-hint" role="note">{d.notConfigured}</p>
        )}
        {err && <p role="alert" className={err === "cancelled" ? "login-note" : "login-err"}>{d.err[err]}</p>}
        <div className="login-or" aria-hidden><span>{d.or}</span></div>
        <button
          className="btn btn-light"
          style={{ width: "100%" }}
          onClick={() => {
            auth.enterSample();
            router.push("/dashboard");
          }}
        >
          {d.demo}
        </button>
        <p className="d-hint">{d.demoNote}</p>
        <Link href="/" className="d-hint login-back">{d.back}</Link>
      </div>
    </main>
  );
}
