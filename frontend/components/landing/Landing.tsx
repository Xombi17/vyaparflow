"use client";

import Link from "next/link";
import { useRef } from "react";
import { gsap, useGSAP, MOTION_OK } from "@/lib/gsap";
import { useI18n } from "@/lib/i18n";
import { SITE } from "@/lib/dict/site";
import Nav from "./Nav";
import Hero from "./Hero";
import Demo from "./Demo";
import How from "./How";
import Languages from "./Languages";
import { Faq, Problems, ProductStory, Status, UseCases } from "./Sections";

function Cta() {
  const { lang } = useI18n();
  const c = SITE[lang].cta;
  const d = SITE[lang].demo;
  return (
    <section className="cta card on-dark" aria-labelledby="cta-h">
      <h2 className="h-display" id="cta-h">
        {c.a} <span className="muted">{c.b}</span>
      </h2>
      <p>{c.sub}</p>
      <div className="row-btns">
        <a href="#demo" className="btn btn-primary">{c.b1}</a>
      </div>
      <div className="cta-alternatives">
        <Link href="/dashboard?demo=1">{d.openDash}</Link>
        <Link href="/login">{c.b2}</Link>
      </div>
    </section>
  );
}

function Footer() {
  const { lang } = useI18n();
  const f = SITE[lang].footer;
  return (
    <footer className="footer">
      <div className="ft-top">
        <Link href="/" className="logo" aria-label="VyaparFlow">VyaparFlow</Link>
        <nav aria-label={f.product}>
          <a href="#demo">{f.demo}</a>
          <a href="#how">{f.how}</a>
          <a href="#status">{f.status}</a>
          <a href="#faq">{f.faq}</a>
          <Link href="/login">{f.login}</Link>
        </nav>
      </div>
      <div className="ft-bot">
        <span>{f.rights}</span>
        <span>{f.note}</span>
      </div>
    </footer>
  );
}

export default function Landing() {
  const { lang } = useI18n();
  const root = useRef<HTMLDivElement>(null);

  useGSAP(() => {
    const mm = gsap.matchMedia();
    mm.add(MOTION_OK, () => {
      gsap.utils.toArray<HTMLElement>("main > section:not(.hero) .sec-head > *, .cta > h2, .cta > p").forEach((element) => {
        gsap.from(element, {
          y: 54, opacity: 0.35, duration: 1, ease: "power4.out",
          scrollTrigger: { trigger: element, start: "top 88%", toggleActions: "play none none reverse" },
        });
      });
      gsap.utils.toArray<HTMLElement>(".dm-sim, .dm-panel, .dm-dash, .pb-list li, .us-grid li, .lang-card, .langs-note, .sx-col, .fq-list details, .cta .row-btns, .cta-alternatives, .footer > *").forEach((element) => {
        gsap.from(element, {
          y: 64, duration: 1.1, ease: "power4.out",
          scrollTrigger: { trigger: element, start: "top 88%", toggleActions: "play none none reverse" },
        });
      });
    });
    return () => mm.revert();
  }, { scope: root });

  return (
    <div ref={root}>
      <a className="skip" href="#main">{SITE[lang].a11y.skip}</a>
      <Nav />
      <main id="main">
        <Hero />
        <Demo />
        <Problems />
        <ProductStory />
        <How />
        <UseCases />
        <Languages />
        <Status />
        <Faq />
        <Cta />
      </main>
      <Footer />
    </div>
  );
}
