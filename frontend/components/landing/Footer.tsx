"use client";

import Link from "next/link";
import { ArrowDownRight, ArrowRight, ArrowUp } from "lucide-react";
import { useI18n } from "@/lib/i18n";
import { SITE } from "@/lib/dict/site";
import { EXTRA } from "@/lib/dict/extra";
import { useAuth } from "@/lib/auth";
import { Mark } from "./Nav";

export default function Footer() {
  const { lang } = useI18n();
  const { cta, footer, hero, nav } = SITE[lang];
  const extra = EXTRA[lang];
  const { mode } = useAuth();
  const signedIn = mode === "user";
  const linkGroups = [
    { title: footer.product, links: [
      { href: "#product", label: nav.product },
      { href: "#how", label: footer.how },
      { href: "#languages", label: nav.languages },
    ] },
    { title: extra.footer.resources, links: [
      { href: "#faq", label: footer.faq },
      { href: "https://github.com/Xombi17/vyaparflow#readme", label: extra.footer.docs },
    ] },
  ];

  return (
    <footer className="footer on-dark">
      <div className="wrap footer-inner">
        <section className="footer-cta" aria-labelledby="footer-heading">
          <div className="footer-pitch">
            <h2 id="footer-heading">{cta.a} <span>{cta.b}</span></h2>
            <p>{cta.sub}</p>
          </div>
          <div className="footer-actions">
            {signedIn ? (
              <Link href="/dashboard" className="btn btn-primary">{extra.cta.openDash}<ArrowRight size={17} aria-hidden="true" /></Link>
            ) : mode === "loading" ? (
              <span className="btn btn-primary" style={{ visibility: "hidden" }} tabIndex={-1} aria-hidden="true">{extra.cta.openDash}</span>
            ) : (
              <>
                <a href="#demo" className="btn btn-primary">{cta.b1}<ArrowDownRight size={17} aria-hidden="true" /></a>
                <Link href="/login" className="footer-sample">{footer.login}</Link>
              </>
            )}
          </div>
        </section>
        <div className="ft-top">
          <div className="ft-brand">
            <Link href="/" className="footer-logo" aria-label="Vyapar Flow"><Mark />Vyapar Flow</Link>
            <p>{hero.badge}</p>
          </div>
          <nav className="ft-links" aria-label={footer.product}>
            {linkGroups.map(({ title, links }) => (
              <div className="ft-group" key={title}>
                <h2>{title}</h2>
                <ul>
                  {links.map(({ href, label }) => (
                    <li key={href}><a href={href}>{label}</a></li>
                  ))}
                  {title === extra.footer.resources && (
                    <li><Link href={signedIn ? "/dashboard" : "/login"}>{signedIn ? extra.nav.dashboard : footer.login}</Link></li>
                  )}
                </ul>
              </div>
            ))}
          </nav>
        </div>
        <div className="ft-bot">
          <span>{footer.rights}</span>
          <p>{footer.note}</p>
          <a className="footer-top" href="#top">{extra.footer.top}<ArrowUp size={15} aria-hidden="true" /></a>
        </div>
      </div>
    </footer>
  );
}
