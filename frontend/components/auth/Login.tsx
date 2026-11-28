"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useRef, useState } from "react";
import { useI18n } from "@/lib/i18n";
import { DASH } from "@/lib/dict/dash";
import { useAuth } from "@/lib/auth";
import { gsap, useGSAP, MOTION_OK } from "@/lib/gsap";
import { LangSwitcher, Mark } from "../landing/Nav";

export default function Login() {
  const { lang } = useI18n();
  const d = DASH[lang].login;
  const auth = useAuth();
  const router = useRouter();
  const root = useRef<HTMLElement>(null);
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState(false);

  useEffect(() => {
    if (auth.mode === "user") router.replace("/dashboard");
  }, [auth.mode, router]);

  useGSAP(
    () => {
      gsap.matchMedia().add(MOTION_OK, () => {
        gsap.from(".login-card > *", { y: 22, opacity: 0, stagger: 0.08, duration: 0.7, ease: "power3.out" });
      });
    },
    { scope: root },
  );

  const google = async () => {
    setBusy(true);
    setErr(false);
    try {
      await auth.signIn();
    } catch {
      setErr(true);
    }
    setBusy(false);
  };

  return (
    <main className="soon login" ref={root}>
      <div className="login-lang"><LangSwitcher /></div>
      <div className="soon-card login-card">
        <Link href="/" className="logo" aria-label="VyaparFlow"><Mark />VyaparFlow</Link>
        <h1 className="h-display" style={{ fontSize: "clamp(2rem, 5vw, 3rem)" }}>{d.title}</h1>
        <p>{d.sub}</p>
        {auth.configured ? (
          <button className="btn btn-primary" onClick={google} disabled={busy} style={{ opacity: busy ? 0.7 : 1, width: "100%" }}>
            <b aria-hidden style={{ fontSize: 17 }}>G</b>
            {d.google}
          </button>
        ) : (
          <p className="d-hint" role="note">{d.notConfigured}</p>
        )}
        {err && <p role="alert" className="login-err">{d.error}</p>}
        <button
          className="btn btn-light"
          style={{ width: "100%" }}
          onClick={() => {
            auth.enterSample();
            router.push("/dashboard");
          }}
        >
          {d.sample}
        </button>
        <Link href="/" className="d-hint">{d.back}</Link>
      </div>
    </main>
  );
}
