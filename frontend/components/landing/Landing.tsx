"use client";

import Link from "next/link";
import { useRef } from "react";
import { gsap, useGSAP, MOTION_OK } from "@/lib/gsap";
import { useI18n } from "@/lib/i18n";
import { useAuth } from "@/lib/auth";
import { SITE } from "@/lib/dict/site";
import { EXTRA } from "@/lib/dict/extra";
import Nav from "./Nav";
import Hero from "./Hero";
import Demo from "./Demo";
import How from "./How";
import Languages from "./Languages";
import Footer from "./Footer";
import { Faq, Problems, ProductStory, Status, UseCases } from "./Sections";

function Cta() {
  const { lang } = useI18n();
  const { mode } = useAuth();
  const c = SITE[lang].cta;
  const d = SITE[lang].demo;
  const signedIn = mode === "user";
  return (
    <section className="cta card on-dark" aria-labelledby="cta-h">
      <h2 className="h-display" id="cta-h">
        {c.a} <span className="muted">{c.b}</span>
      </h2>
      <p>{c.sub}</p>
      <div className="row-btns">
        {signedIn ? (
          <Link href="/dashboard" className="btn btn-primary">{EXTRA[lang].cta.openDash}</Link>
        ) : (
          <a href="#demo" className="btn btn-primary">{c.b1}</a>
        )}
      </div>
      {!signedIn && (
        <div className="cta-alternatives">
          <Link href="/dashboard?demo=1">{d.openDash}</Link>
          <Link href="/login">{c.b2}</Link>
        </div>
      )}
    </section>
  );
}

export default function Landing() {
  const { lang } = useI18n();
  const root = useRef<HTMLDivElement>(null);

  useGSAP(() => {
    const mm = gsap.matchMedia();
    mm.add(MOTION_OK, () => {
      // Headings of the plain sections. The scroll-driven sections (problems, ring) run their own motion.
      gsap.utils.toArray<HTMLElement>("main > section:not(.hero) .sec-head > *, .cta > h2, .cta > p").forEach((element) => {
        gsap.from(element, {
          y: 54, opacity: 0.35, duration: 1, ease: "power4.out",
          scrollTrigger: { trigger: element, start: "top 88%", toggleActions: "play none none reverse" },
        });
      });
      gsap.utils.toArray<HTMLElement>(".dm-cmd, .dm-view, .dm-foot, .lg-stage, .lg-nodes, .fq-list details, .cta .row-btns, .cta-alternatives").forEach((element) => {
        gsap.from(element, {
          y: 64, duration: 1.1, ease: "power4.out",
          scrollTrigger: { trigger: element, start: "top 88%", toggleActions: "play none none reverse" },
        });
      });
    });
    return () => mm.revert();
  }, { scope: root });

  return (
    <div ref={root} className="uni">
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
