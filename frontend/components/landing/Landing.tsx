"use client";

import Link from "next/link";
import { useRef } from "react";
import { useI18n } from "@/lib/i18n";
import { gsap, useGSAP, MOTION_OK } from "@/lib/gsap";
import Nav from "./Nav";
import Hero from "./Hero";
import Features from "./Features";
import How from "./How";
import Languages from "./Languages";

function Cta() {
  const { t } = useI18n();
  const root = useRef<HTMLElement>(null);
  useGSAP(
    () => {
      const mm = gsap.matchMedia();
      mm.add(MOTION_OK, () => {
        gsap.from(root.current!.children, { y: 36, opacity: 0, stagger: 0.12, duration: 0.9, ease: "power3.out", scrollTrigger: { trigger: root.current, start: "top 78%", once: true } });
      });
    },
    { scope: root },
  );
  return (
    <section className="cta card on-dark" ref={root}>
      <h2 className="h-display">
        {t.cta.a} <span className="muted">{t.cta.b}</span>
      </h2>
      <p>{t.cta.sub}</p>
      <div className="row-btns">
        <Link href="/dashboard?demo=1" className="btn btn-primary" data-magnetic>{t.cta.b1}</Link>
        <Link href="/login" className="btn btn-ghost" data-magnetic>{t.cta.b2}</Link>
      </div>
    </section>
  );
}

export default function Landing() {
  const { t } = useI18n();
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
            x((e.clientX - (b.left + b.width / 2)) * 0.25);
            y((e.clientY - (b.top + b.height / 2)) * 0.35);
          };
          const leave = () => (x(0), y(0));
          el.addEventListener("pointermove", move);
          el.addEventListener("pointerleave", leave);
          off.push(() => {
            el.removeEventListener("pointermove", move);
            el.removeEventListener("pointerleave", leave);
          });
        });
        return () => off.forEach((f) => f());
      });
    },
    { scope: root },
  );

  return (
    <div ref={root}>
      <a className="skip" href="#features">{t.a11y.skip}</a>
      <Nav />
      <main>
        <Hero />
        <Features />
        <How />
        <Languages />
        <Cta />
      </main>
      <footer className="footer">
        <span>{t.footer.rights}</span>
        <span>{t.footer.note}</span>
      </footer>
    </div>
  );
}
