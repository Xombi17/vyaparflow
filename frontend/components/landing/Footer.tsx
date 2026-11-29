"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { useI18n } from "@/lib/i18n";
import { SITE } from "@/lib/dict/site";
import { EXTRA } from "@/lib/dict/extra";
import { useAuth } from "@/lib/auth";

export default function Footer() {
  const { lang } = useI18n();
  const f = SITE[lang].footer;
  const signedIn = useAuth().mode === "user";
  const home = usePathname() === "/" ? "" : "/";
  return (
    <footer className="footer">
      <div className="ft-top">
        <div className="ft-brand">
          <Link href="/" className="logo" aria-label="VyaparFlow">VyaparFlow</Link>
          <p>{f.note}</p>
        </div>
        <nav aria-label={f.product}>
          <a href={`${home}#demo`}>{f.demo}</a>
          <a href={`${home}#how`}>{f.how}</a>
          <Link href="/pricing">{EXTRA[lang].nav.pricing}</Link>
          <a href={`${home}#status`}>{f.status}</a>
          <a href={`${home}#faq`}>{f.faq}</a>
          {signedIn ? <Link href="/dashboard">{EXTRA[lang].nav.dashboard}</Link> : <Link href="/login">{f.login}</Link>}
        </nav>
      </div>
      <div className="ft-bot">
        <span>{f.rights}</span>
      </div>
    </footer>
  );
}
