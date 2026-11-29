"use client";

import Link from "next/link";
import { useCallback, useEffect, useRef, useState } from "react";
import { LANGS, useI18n } from "@/lib/i18n";
import { usePathname } from "next/navigation";
import { SITE } from "@/lib/dict/site";
import { EXTRA } from "@/lib/dict/extra";
import { useAuth } from "@/lib/auth";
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

/** Language selector: listbox pattern with arrow keys, Escape to close and focus returned to the trigger. */
export function LangSwitcher() {
  const { lang, setLang, t } = useI18n();
  const [open, setOpen] = useState(false);
  const list = useRef<HTMLUListElement>(null);
  const root = useRef<HTMLDivElement>(null);
  const trigger = useRef<HTMLButtonElement>(null);
  const current = LANGS.find((l) => l.code === lang)!;

  useGSAP(() => {
    gsap.to(list.current, { autoAlpha: open ? 1 : 0, y: open ? 0 : -8, duration: 0.25, ease: "power2.out" });
  }, [open]);

  const close = useCallback((restore: boolean) => {
    setOpen(false);
    if (restore) trigger.current?.focus();
  }, []);

  useEffect(() => {
    if (!open) return;
    // Move focus into the list on open so keyboard users land on the selected language.
    const sel = list.current?.querySelector<HTMLButtonElement>('[aria-selected="true"]');
    sel?.focus();
    const away = (e: MouseEvent) => !root.current?.contains(e.target as Node) && setOpen(false);
    const esc = (e: KeyboardEvent) => { if (e.key === "Escape") close(true); };
    document.addEventListener("mousedown", away);
    document.addEventListener("keydown", esc);
    return () => { document.removeEventListener("mousedown", away); document.removeEventListener("keydown", esc); };
  }, [open, close]);

  const onListKey = (e: React.KeyboardEvent) => {
    const opts = Array.from(list.current?.querySelectorAll<HTMLButtonElement>("button") ?? []);
    const i = opts.indexOf(document.activeElement as HTMLButtonElement);
    if (e.key === "ArrowDown") { e.preventDefault(); opts[(i + 1) % opts.length]?.focus(); }
    else if (e.key === "ArrowUp") { e.preventDefault(); opts[(i - 1 + opts.length) % opts.length]?.focus(); }
    else if (e.key === "Home") { e.preventDefault(); opts[0]?.focus(); }
    else if (e.key === "End") { e.preventDefault(); opts[opts.length - 1]?.focus(); }
    else if (e.key === "Tab") setOpen(false);
  };

  return (
    <div className="lang" ref={root}>
      <button ref={trigger} className="lang-btn" aria-haspopup="listbox" aria-expanded={open} aria-label={`${t.a11y.language}: ${current.native}`} onClick={() => setOpen((o) => !o)}>
        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" aria-hidden>
          <circle cx="12" cy="12" r="9" />
          <path d="M3 12h18M12 3c3 3 3 15 0 18M12 3c-3 3-3 15 0 18" />
        </svg>
        {current.native}
      </button>
      <ul className="lang-list" role="listbox" ref={list} aria-label={t.a11y.language} onKeyDown={onListKey}>
        {LANGS.map((l) => (
          <li key={l.code} role="presentation">
            <button role="option" aria-selected={l.code === lang} lang={l.html} tabIndex={open ? 0 : -1} onClick={() => { setLang(l.code); close(true); }}>
              {l.native}
              <small>{l.english}</small>
            </button>
          </li>
        ))}
      </ul>
    </div>
  );
}

const SECTIONS = ["product", "how", "languages", "uses"] as const;

export default function Nav() {
  const { lang } = useI18n();
  const n = SITE[lang].nav;
  const x = EXTRA[lang].nav;
  const { mode } = useAuth();
  const signedIn = mode === "user";
  const pathname = usePathname();
  // On the landing page anchors scroll in place; from other pages they go back to the home page first.
  const home = pathname === "/" ? "" : "/";
  const [open, setOpen] = useState(false);
  const [active, setActive] = useState<string>("");
  const panel = useRef<HTMLDivElement>(null);
  const opener = useRef<HTMLButtonElement>(null);
  const closer = useRef<HTMLButtonElement>(null);
  const first = useRef(true);

  useGSAP(() => {
    if (first.current) { first.current = false; return; }
    const links = panel.current!.querySelectorAll("a");
    const mm = gsap.matchMedia();
    mm.add(MOTION_OK, () => {
      if (open) {
        gsap.set(panel.current, { visibility: "visible" });
        gsap.to(panel.current, { clipPath: "inset(0 0 0% 0 round 22px)", duration: 0.5, ease: "expo.out" });
        gsap.fromTo(links, { y: 24, opacity: 0 }, { y: 0, opacity: 1, stagger: 0.04, duration: 0.4, delay: 0.1, ease: "power3.out" });
      } else {
        gsap.to(panel.current, { clipPath: "inset(0 0 100% 0 round 22px)", duration: 0.35, ease: "expo.inOut", onComplete: () => gsap.set(panel.current, { visibility: "hidden" }) });
      }
    });
    mm.add("(prefers-reduced-motion: reduce)", () => {
      gsap.set(panel.current, { visibility: open ? "visible" : "hidden", clipPath: open ? "inset(0 0 0% 0 round 22px)" : "inset(0 0 100% 0 round 22px)" });
    });
  }, [open]);

  // Mobile menu: Escape closes, focus moves in on open and back to the menu button on close, Tab stays inside.
  useEffect(() => {
    if (!open) return;
    closer.current?.focus();
    const key = (e: KeyboardEvent) => {
      if (e.key === "Escape") { setOpen(false); opener.current?.focus(); return; }
      if (e.key !== "Tab") return;
      const f = panel.current?.querySelectorAll<HTMLElement>("a, button");
      if (!f?.length) return;
      const [a, z] = [f[0], f[f.length - 1]];
      if (e.shiftKey && document.activeElement === a) { e.preventDefault(); z.focus(); }
      else if (!e.shiftKey && document.activeElement === z) { e.preventDefault(); a.focus(); }
    };
    document.addEventListener("keydown", key);
    return () => document.removeEventListener("keydown", key);
  }, [open]);

  // Active section indicator
  useEffect(() => {
    const els = SECTIONS.map((id) => document.getElementById(id)).filter(Boolean) as HTMLElement[];
    if (!els.length || !("IntersectionObserver" in window)) return;
    const io = new IntersectionObserver(
      (entries) => {
        const vis = entries.filter((e) => e.isIntersecting).sort((a, b) => b.intersectionRatio - a.intersectionRatio)[0];
        if (vis) setActive(vis.target.id);
      },
      { rootMargin: "-35% 0px -55% 0px", threshold: [0, 0.1, 0.5] },
    );
    els.forEach((el) => io.observe(el));
    const top = () => { if (window.scrollY < 200) setActive(""); };
    window.addEventListener("scroll", top, { passive: true });
    return () => { io.disconnect(); window.removeEventListener("scroll", top); };
  }, []);

  const items: [string, string][] = [
    ["product", n.product],
    ["how", n.how],
    ["languages", n.languages],
    ["uses", n.useCases],
  ];

  return (
    <>
      <header className="nav">
        <div className="nav-left">
          <Link href="/" className="logo" aria-label="VyaparFlow"><Mark />VyaparFlow</Link>
        </div>
        <nav className="nav-center" aria-label={n.main}>
          {items.map(([id, label]) => (
            <a key={id} href={`${home}#${id}`} aria-current={active === id ? "location" : undefined}>{label}</a>
          ))}
          <Link href="/pricing" aria-current={pathname === "/pricing" ? "page" : undefined}>{x.pricing}</Link>
        </nav>
        <div className="nav-right">
          <LangSwitcher />
          {signedIn ? (
            <Link href="/dashboard" className="btn btn-primary btn-sm nav-demo">{x.dashboard}</Link>
          ) : (
            <>
              <Link href="/login" className="btn btn-light btn-sm nav-login">{n.login}</Link>
              <a href={`${home}#demo`} className="btn btn-primary btn-sm nav-demo">{n.demo}</a>
            </>
          )}
          <button ref={opener} className="icon-btn nav-burger" aria-label={n.menu} aria-expanded={open} aria-controls="menu-panel" onClick={() => setOpen(true)}>
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" aria-hidden><path d="M4 8h16M4 16h16" /></svg>
          </button>
        </div>
      </header>
      <div className="menu-panel" data-lenis-prevent id="menu-panel" ref={panel} role="dialog" aria-modal="true" aria-label={n.menu} aria-hidden={!open}>
        <button ref={closer} className="icon-btn menu-close" aria-label={n.close} tabIndex={open ? 0 : -1} onClick={() => { setOpen(false); opener.current?.focus(); }}>
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" aria-hidden><path d="M6 6l12 12M18 6L6 18" /></svg>
        </button>
        {items.map(([id, label]) => (
          <a key={id} href={`${home}#${id}`} tabIndex={open ? 0 : -1} onClick={() => setOpen(false)}>{label}</a>
        ))}
        <Link href="/pricing" tabIndex={open ? 0 : -1} onClick={() => setOpen(false)}>{x.pricing}</Link>
        {signedIn ? (
          <Link href="/dashboard" tabIndex={open ? 0 : -1} className="menu-cta">{x.dashboard}</Link>
        ) : (
          <>
            <a href={`${home}#demo`} tabIndex={open ? 0 : -1} className="menu-cta" onClick={() => setOpen(false)}>{n.demo}</a>
            <Link href="/login" tabIndex={open ? 0 : -1} className="menu-sub">{n.login}</Link>
          </>
        )}
      </div>
    </>
  );
}
