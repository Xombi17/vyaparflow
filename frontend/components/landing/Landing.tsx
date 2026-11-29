"use client";

import Link from "next/link";
import { useRef } from "react";
import { useI18n } from "@/lib/i18n";
import { SITE } from "@/lib/dict/site";
import { gsap, useGSAP, MOTION_OK } from "@/lib/gsap";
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
        <a href="#demo" className="btn btn-primary" data-magnetic>{c.b1}</a>
        <Link href="/dashboard?demo=1" className="btn btn-ghost" data-magnetic>{d.openDash}</Link>
        <Link href="/login" className="btn btn-ghost" data-magnetic>{c.b2}</Link>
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

  // Magnetic buttons (fine pointers, motion allowed)
  useGSAP(
    () => {
      const mm = gsap.matchMedia();
      mm.add(`${MOTION_OK} and (hover: hover) and (pointer: fine)`, () => {
        const off: (() => void)[] = [];
        gsap.utils.toArray<HTMLElement>("[data-magnetic]").forEach((el) => {
          const x = gsap.quickTo(el, "x", { duration: 0.5, ease: "elastic.out(1, 0.5)" });
          const y = gsap.quickTo(el, "y", { duration: 0.5, ease: "elastic.out(1, 0.5)" });
          const move = (e: PointerEvent) => {
            const b = el.getBoundingClientRect();
            x((e.clientX - (b.left + b.width / 2)) * 0.2);
            y((e.clientY - (b.top + b.height / 2)) * 0.3);
          };
          const leave = () => (x(0), y(0));
          el.addEventListener("pointermove", move);
          el.addEventListener("pointerleave", leave);
          off.push(() => { el.removeEventListener("pointermove", move); el.removeEventListener("pointerleave", leave); });
        });
        return () => off.forEach((f) => f());
      });
    },
    { scope: root },
  );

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
