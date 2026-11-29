"use client";

import Link from "next/link";
import { useRef } from "react";
import { gsap, useGSAP, MOTION_OK } from "@/lib/gsap";
import { useI18n } from "@/lib/i18n";
import { useAuth } from "@/lib/auth";
import { SITE } from "@/lib/dict/site";
import { EXTRA } from "@/lib/dict/extra";
import Nav from "./Nav";
import Footer from "./Footer";

/** Plans as one perforated bill: the plan that exists today is the dark stub, planned ones sit beside it. */
export default function PricingPage() {
  const { lang } = useI18n();
  const { mode } = useAuth();
  const p = EXTRA[lang].pricing;
  const root = useRef<HTMLDivElement>(null);

  useGSAP(
    () => {
      gsap.matchMedia().add(MOTION_OK, () => {
        gsap.from(".pricing .sec-head > *", { y: 28, opacity: 0, stagger: 0.08, duration: 0.8, ease: "power3.out" });
        gsap.from(".pr-plan", { y: 36, opacity: 0, stagger: 0.12, duration: 0.9, ease: "power3.out", delay: 0.25 });
      });
    },
    { scope: root, dependencies: [lang] },
  );

  return (
    <div ref={root} className="uni">
      <a className="skip" href="#main">{SITE[lang].a11y.skip}</a>
      <Nav />
      <main id="main" tabIndex={-1}>
        <section className="pricing card" aria-labelledby="pr-h">
          <div className="wrap">
            <div className="sec-head">
              <span className="tag"><i /> {p.tag}</span>
              <h1 className="h-display h-section" id="pr-h">{p.title}</h1>
              <p>{p.sub}</p>
            </div>

            <div className="pr-ticket">
              {p.plans.map((plan, i) => {
                const tba = plan.per === "";
                const signedIn = mode === "user";
                const isLogin = plan.href === "/login";
                return (
                  <article className={`pr-plan${i === 0 ? " is-now" : ""}`} key={plan.name}>
                    <h2 className="pr-name">{plan.name}<span className={`pr-state ${plan.tone}`}>{plan.state}</span></h2>
                    <p className={`pr-price num${tba ? " tba" : ""}`}>{plan.price}</p>
                    <p className="pr-per">{plan.per}</p>
                    <ul className="pr-items">
                      {plan.items.map((it) => <li key={it}>{it}</li>)}
                    </ul>
                    {isLogin && signedIn ? (
                      <Link className="btn btn-primary" href="/dashboard">{EXTRA[lang].nav.dashboard}</Link>
                    ) : isLogin && mode === "loading" ? (
                      <Link className="btn btn-primary" href="/dashboard" style={{ visibility: "hidden" }} tabIndex={-1} aria-hidden="true">{EXTRA[lang].nav.dashboard}</Link>
                    ) : (
                      <Link className={`btn ${i === 0 ? "btn-primary" : "btn-light"}`} href={plan.href}>{plan.cta}</Link>
                    )}
                  </article>
                );
              })}
            </div>
            <p className="pr-note">{p.note}</p>

            <div className="pr-faq">
              <div className="sec-head">
                <h2 className="h-display h-section" style={{ fontSize: "clamp(1.8rem, 3.4vw, 2.6rem)" }}>{p.faqTitle}</h2>
              </div>
              <div className="fq-list">
                {p.faq.map((it) => (
                  <details key={it.q}>
                    <summary>{it.q}</summary>
                    <p>{it.a}</p>
                  </details>
                ))}
              </div>
            </div>
          </div>
        </section>
      </main>
      <Footer />
    </div>
  );
}
