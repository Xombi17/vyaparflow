"use client";

import { useEffect, useRef } from "react";
import { useI18n } from "@/lib/i18n";
import { SITE } from "@/lib/dict/site";
import Nav from "./Nav";
import Hero from "./Hero";
import TextLoop from "./TextLoop/TextLoop";
import { HERO_TRANSITION } from "./intro-copy";
import { About, CoreFeatures } from "./CoreFeatures";
import Demo from "./Demo";
import How from "./How";
import Languages from "./Languages";
import Footer from "./Footer";
import { useLandingMotion } from "./useLandingMotion";
import { Faq, UseCases } from "./Sections";

export default function Landing() {
  const { lang } = useI18n();
  const root = useRef<HTMLDivElement>(null);

  useLandingMotion(root, lang);

  useEffect(() => {
    // The walkthrough adds scroll space after hydration, so resolve incoming anchors against the new layout.
    const target = document.getElementById(window.location.hash.slice(1));
    if (target && root.current?.contains(target)) target.scrollIntoView({ behavior: "instant" });
  }, []);

  return (
    <div ref={root} className="uni landing">
      <a className="skip" href="#main">{SITE[lang].a11y.skip}</a>
      <Nav />
      <main id="main" tabIndex={-1}>
        <Hero />
        <TextLoop
          id="hero-transition"
          className="landing-text-loop"
          text={HERO_TRANSITION[lang]}
          shape="wave"
          speed={62}
          pauseOnHover={false}
          curviness={13}
          tilt={-1}
          fontSize={32}
          fontWeight={650}
          letterSpacing={0}
          uppercase={false}
          ribbonWidth={55}
          ribbonColor="var(--launch-wine)"
          lowerFill="var(--launch-about-edge)"
          color="#fff0dc"
        />
        <About />
        <CoreFeatures />
        <How />
        <Demo />
        <UseCases />
        <Languages />
        <Faq />
      </main>
      <Footer />
    </div>
  );
}
