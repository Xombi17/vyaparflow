"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { useI18n } from "@/lib/i18n";
import { LOGIN, loginErrorKey } from "@/lib/dict/login";
import { useAuth } from "@/lib/auth";
import { ArrowLeft, ArrowRight, AudioLines, Globe2, RefreshCw, Smartphone } from "lucide-react";
import { LangSwitcher } from "../landing/Nav";

export default function Login() {
  const { lang } = useI18n();
  const d = LOGIN[lang];
  const auth = useAuth();
  const router = useRouter();
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState<keyof typeof d.err | null>(null);

  useEffect(() => {
    if (auth.mode === "user") router.replace("/dashboard");
  }, [auth.mode, router]);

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
    <main className="login">
      <header className="login-top"><LangSwitcher /></header>
      <div className="login-layout">
        <aside className="login-story">
          <img src="/landing/login-shop-portrait.webp" alt="" />
          <div className="login-story-copy">
            <h2>{d.storyTitle}<br />{d.storyTitleSecond}</h2>
            <p>{d.storySub}</p>
            <ul>
              <li><AudioLines aria-hidden="true" />{d.features[0]}</li>
              <li><RefreshCw aria-hidden="true" />{d.features[1]}</li>
              <li><Globe2 aria-hidden="true" />{d.features[2]}</li>
            </ul>
          </div>
        </aside>
        <section className="login-card" aria-labelledby="login-title">
          <div className="login-intro">
            <Link href="/" className="login-wordmark" aria-label="VyaparFlow"><img src="/logo.svg" alt="" /></Link>
            <h1 id="login-title">{d.title}</h1>
            <p>{d.sub}</p>
          </div>
          <div className="login-actions">
            {auth.configured ? (
              <button className="login-google" onClick={google} disabled={busy} aria-busy={busy}>
                <svg aria-hidden="true" width="20" height="20" viewBox="0 0 48 48"><path fill="#4285F4" d="M43.6 24.5c0-1.4-.1-2.8-.4-4.1H24v7.8h11c-.5 2.5-1.9 4.6-4 6v5.1h6.6c3.9-3.6 6-8.8 6-14.8z"/><path fill="#34A853" d="M24 44c5.5 0 10.1-1.8 13.5-4.9l-6.6-5.1c-1.8 1.2-4.1 1.9-6.9 1.9-5.3 0-9.8-3.6-11.4-8.4H5.8v5.3C9.2 39.4 16.1 44 24 44z"/><path fill="#FBBC05" d="M12.6 27.5a12 12 0 0 1 0-7V15H5.8a20 20 0 0 0 0 18l6.8-5.5z"/><path fill="#EA4335" d="M24 12c3 0 5.7 1 7.8 3.1l5.9-5.9A19.2 19.2 0 0 0 24 4C16.1 4 9.2 8.6 5.8 15l6.8 5.5C14.2 15.6 18.7 12 24 12z"/></svg>
                {busy ? d.signingIn : d.google}
              </button>
            ) : <p className="login-unavailable" role="note">{d.notConfigured}</p>}
            {err && <p role="alert" className={err === "cancelled" ? "login-note" : "login-err"}>{d.err[err]}</p>}
            <div className="login-or" aria-hidden="true"><span>{d.or}</span></div>
            <Link className="login-demo" href="/#demo">{d.demo}<ArrowRight size={18} aria-hidden="true" /></Link>
            <p className="login-demo-note">{d.demoNote}</p>
          </div>
          <div className="login-sync"><Smartphone size={19} aria-hidden="true" /><p>{d.why[1]}</p></div>
          <Link href="/" className="login-back"><ArrowLeft size={16} aria-hidden="true" />{d.back}</Link>
        </section>
      </div>
    </main>
  );
}
