"use client";

import Link from "next/link";
import { ArrowRight, ArrowUp, ArrowUpRight } from "lucide-react";
import { useI18n } from "@/lib/i18n";
import { SITE } from "@/lib/dict/site";
import { EXTRA } from "@/lib/dict/extra";
import { isSignedInUi, useAuth } from "@/lib/auth";
import { Mark } from "./Nav";
import { BRASS_SPECULAR } from "./SectionHeading";
import SpecularButton from "./SpecularButton/SpecularButton";

export default function Footer() {
  const { lang } = useI18n();
  const { cta, footer, hero, nav } = SITE[lang];
  const extra = EXTRA[lang];
  const { mode, sessionHint } = useAuth();
  const signedIn = isSignedInUi(mode, sessionHint);
  const ActionIcon = signedIn ? ArrowRight : ArrowUpRight;
  const primary = (
    <SpecularButton as="span" {...BRASS_SPECULAR} className="footer-primary" size="md" radius={99} textColor="#3b1d1a" lineColor="#fff9e4">
      {signedIn ? extra.cta.openDash : cta.b1}<ActionIcon size={17} aria-hidden="true" />
    </SpecularButton>
  );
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
              <Link href="/dashboard">{primary}</Link>
            ) : (
              <>
                <a href="#demo">{primary}</a>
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
