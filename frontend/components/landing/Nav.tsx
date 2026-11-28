"use client";

import Link from "next/link";
import { useEffect, useRef, useState } from "react";
import { LANGS, useI18n } from "@/lib/i18n";
import { gsap, useGSAP, MOTION_OK } from "@/lib/gsap";

export function Mark() {
  return (
    <span className="logo-mark" aria-hidden>
      <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="#fff" strokeWidth="2.4" strokeLinecap="round">
        <path d="M3 12h3M9 7v10M14 4v16M19 8v8" />
      </svg>
    </span>
  );
}

export function LangSwitcher() {
  const { lang, setLang, t } = useI18n();
  const [open, setOpen] = useState(false);
  const list = useRef<HTMLUListElement>(null);
  const root = useRef<HTMLDivElement>(null);
  const current = LANGS.find((l) => l.code === lang)!;

  useGSAP(() => {
    gsap.to(list.current, {
      autoAlpha: open ? 1 : 0,
      y: open ? 0 : -8,
      duration: 0.25,
      ease: "power2.out",
    });
  }, [open]);

  useEffect(() => {
    if (!open) return;
    const close = (e: MouseEvent) => !root.current?.contains(e.target as Node) && setOpen(false);
    const esc = (e: KeyboardEvent) => e.key === "Escape" && setOpen(false);
    document.addEventListener("mousedown", close);
    document.addEventListener("keydown", esc);
    return () => {
      document.removeEventListener("mousedown", close);
      document.removeEventListener("keydown", esc);
    };
  }, [open]);

  return (
    <div className="lang" ref={root}>
      <button className="lang-btn" aria-haspopup="listbox" aria-expanded={open} aria-label={t.a11y.language} onClick={() => setOpen((o) => !o)}>
        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" aria-hidden>
          <circle cx="12" cy="12" r="9" />
          <path d="M3 12h18M12 3c3 3 3 15 0 18M12 3c-3 3-3 15 0 18" />
        </svg>
        {current.native}
      </button>
      <ul className="lang-list" role="listbox" ref={list} aria-label={t.a11y.language}>
        {LANGS.map((l) => (
          <li key={l.code}>
            <button
              role="option"
              aria-selected={l.code === lang}
              tabIndex={open ? 0 : -1}
              onClick={() => {
                setLang(l.code);
                setOpen(false);
              }}
            >
              {l.native}
              <small>{l.english}</small>
            </button>
          </li>
        ))}
      </ul>
    </div>
  );
}

export default function Nav() {
  const { t } = useI18n();
  const [open, setOpen] = useState(false);
  const panel = useRef<HTMLDivElement>(null);
  const first = useRef(true);

  useGSAP(() => {
    if (first.current) {
      first.current = false;
      return;
    }
    const links = panel.current!.querySelectorAll("a");
    const mm = gsap.matchMedia();
    mm.add(MOTION_OK, () => {
      if (open) {
        gsap.set(panel.current, { visibility: "visible" });
        gsap.to(panel.current, { clipPath: "inset(0 0 0% 0 round 22px)", duration: 0.7, ease: "expo.out" });
        gsap.fromTo(links, { y: 40, opacity: 0 }, { y: 0, opacity: 1, stagger: 0.06, duration: 0.6, delay: 0.15, ease: "power3.out" });
      } else {
        gsap.to(panel.current, { clipPath: "inset(0 0 100% 0 round 22px)", duration: 0.5, ease: "expo.inOut", onComplete: () => gsap.set(panel.current, { visibility: "hidden" }) });
      }
    });
    mm.add("(prefers-reduced-motion: reduce)", () => {
      gsap.set(panel.current, { visibility: open ? "visible" : "hidden", clipPath: open ? "inset(0 0 0% 0 round 22px)" : "inset(0 0 100% 0 round 22px)" });
    });
  }, [open]);

  useEffect(() => {
    if (!open) return;
    const esc = (e: KeyboardEvent) => e.key === "Escape" && setOpen(false);
    document.addEventListener("keydown", esc);
    return () => document.removeEventListener("keydown", esc);
  }, [open]);

  const items = [
    ["#features", t.nav.features],
    ["#how", t.nav.how],
    ["#languages", t.nav.languages],
  ];

  return (
    <>
      <header className="nav">
        <div className="nav-left">
          <Link href="/" className="logo" aria-label="VyaparFlow">
            <Mark />
            VyaparFlow
          </Link>
          <button className="icon-btn" aria-label={t.nav.menu} aria-expanded={open} aria-controls="menu-panel" onClick={() => setOpen(true)}>
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" aria-hidden>
              <path d="M4 8h16M4 16h16" />
            </svg>
          </button>
        </div>
        <div className="nav-right">
          <LangSwitcher />
          <Link href="/login" className="btn btn-primary btn-sm" data-magnetic>
            {t.nav.login}
          </Link>
          <Link href="/login" className="btn btn-light btn-sm nav-hide-sm" data-magnetic>
            {t.nav.signup}
          </Link>
        </div>
      </header>
      <div className="menu-panel" data-lenis-prevent id="menu-panel" ref={panel} role="dialog" aria-label={t.nav.menu} aria-hidden={!open}>
        <button className="icon-btn menu-close" aria-label="Close" tabIndex={open ? 0 : -1} onClick={() => setOpen(false)}>
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" aria-hidden>
            <path d="M6 6l12 12M18 6L6 18" />
          </svg>
        </button>
        {items.map(([href, label]) => (
          <a key={href} href={href} tabIndex={open ? 0 : -1} onClick={() => setOpen(false)}>
            {label}
          </a>
        ))}
      </div>
    </>
  );
}
