"use client";

import { useRef } from "react";
import { useI18n } from "@/lib/i18n";
import { SITE } from "@/lib/dict/site";
import Nav from "./Nav";
import Hero from "./Hero";
import { About, CoreFeatures } from "./CoreFeatures";
import Demo from "./Demo";
import How from "./How";
import Languages from "./Languages";
import Footer from "./Footer";
import { useLandingMotion } from "./useLandingMotion";
import { Faq, Problems, Status, UseCases } from "./Sections";

export default function Landing() {
  const { lang } = useI18n();
  const root = useRef<HTMLDivElement>(null);

  useLandingMotion(root, lang);

  return (
    <div ref={root} className="uni landing">
      <a className="skip" href="#main">{SITE[lang].a11y.skip}</a>
      <Nav />
      <main id="main" tabIndex={-1}>
        <Hero />
        <About />
        <CoreFeatures />
        <Demo />
        <Problems />
        <How />
        <UseCases />
        <Languages />
        <Status />
        <Faq />
      </main>
      <Footer showCta />
    </div>
  );
}
