"use client";

import React, { useState, useEffect, useRef, useCallback } from "react";
import Link from "next/link";
import { motion, AnimatePresence } from "motion/react";
import {
  Menu,
  X,
  Github,
  Boxes,
  Workflow,
  Globe,
  Store,
  Mic,
  CircleHelp,
  ChevronRight,
  ArrowRight,
} from "lucide-react";
import { LANGS, useI18n } from "@/lib/i18n";
import { SITE } from "@/lib/dict/site";
import { EXTRA } from "@/lib/dict/extra";
import { useAuth } from "@/lib/auth";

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

  const close = useCallback((restore: boolean) => {
    setOpen(false);
    if (restore) trigger.current?.focus();
  }, []);

  useEffect(() => {
    if (!open) return;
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
      <button
        ref={trigger}
        className="lang-btn"
        aria-haspopup="listbox"
        aria-expanded={open}
        aria-label={`${t.a11y.language}: ${current.native}`}
        onClick={() => setOpen((o) => !o)}
      >
        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" aria-hidden>
          <circle cx="12" cy="12" r="9" />
          <path d="M3 12h18M12 3c3 3 3 15 0 18M12 3c-3 3-3 15 0 18" />
        </svg>
        <span>{current.native}</span>
      </button>
      <ul className="lang-list" data-open={open || undefined} inert={!open} role="listbox" ref={list} aria-label={t.a11y.language} onKeyDown={onListKey}>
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

export default function Navbar() {
  const { lang } = useI18n();
  const n = SITE[lang].nav;
  const x = EXTRA[lang].nav;
  const { mode } = useAuth();

  const [activeSection, setActiveSection] = useState("");
  const [isScrolled, setIsScrolled] = useState(false);
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);

  const navItems = [
    { id: "product", label: n.product, icon: Boxes },
    { id: "how", label: n.how, icon: Workflow },
    { id: "demo", label: SITE[lang].footer.demo, icon: Mic },
    { id: "uses", label: n.useCases, icon: Store },
    { id: "languages", label: n.languages, icon: Globe },
    { id: "faq", label: SITE[lang].footer.faq, icon: CircleHelp },
  ];

  useEffect(() => {
    const handleScroll = () => {
      setIsScrolled(window.scrollY > 30);

      if (window.scrollY < 180) {
        setActiveSection("");
        return;
      }

      const scrollPosition = window.scrollY + window.innerHeight / 3.5;

      let matched = "";
      for (let i = navItems.length - 1; i >= 0; i--) {
        const item = navItems[i];
        const section = document.getElementById(item.id);
        if (section) {
          const top = section.getBoundingClientRect().top + window.scrollY;
          if (scrollPosition >= top && scrollPosition < top + section.offsetHeight) {
            matched = item.id;
            break;
          }
        }
      }
      setActiveSection(matched);
    };

    window.addEventListener("scroll", handleScroll, { passive: true });
    handleScroll();
    return () => window.removeEventListener("scroll", handleScroll);
  }, []);

  return (
    <>
      <header
        role="banner"
        className={`vj-nav-header ${isScrolled ? "is-scrolled" : "not-scrolled"}`}
      >
        <div className="vj-nav-pill-wrapper">
          <div className="vj-nav-container">
            {/* Logo */}
            <a
              className="vj-nav-logo"
              href="#top"
              onClick={() => setMobileMenuOpen(false)}
              aria-label="VyaparFlow"
            >
              <Mark />
              <span className="vj-nav-brand">VyaparFlow</span>
            </a>

            {/* Desktop Navigation with spring animated pill */}
            <nav className="vj-nav-menu" aria-label={n.main}>
              {navItems.map((item) => {
                const isActive = activeSection === item.id;
                const Icon = item.icon;
                return (
                  <a
                    key={item.id}
                    href={`#${item.id}`}
                    className={`vj-nav-item ${isActive ? "is-active" : ""}`}
                    aria-current={isActive ? "location" : undefined}
                  >
                    {isActive && (
                      <motion.div
                        layoutId="vj-nav-pill"
                        className="vj-nav-pill-bg"
                        transition={{
                          type: "spring",
                          bounce: 0.18,
                          duration: 0.45,
                        }}
                      />
                    )}
                    <span className="vj-nav-item-content">
                      <Icon className="vj-nav-item-icon" />
                      <span>{item.label}</span>
                    </span>
                  </a>
                );
              })}
            </nav>

            {/* Actions: Socials, LangSwitcher, Auth & CTA */}
            <div className="vj-nav-actions">
              <div className="vj-nav-socials">
                <a
                  href="https://github.com/Xombi17/vyaparflow#readme"
                  target="_blank"
                  rel="noopener noreferrer"
                  aria-label="GitHub Repository"
                  className="vj-nav-icon-link"
                >
                  <Github className="w-4 h-4" />
                </a>
              </div>

              <LangSwitcher />

              {mode === "user" ? (
                <Link href="/dashboard" className="vj-nav-cta-btn">
                  <span>{x.dashboard}</span>
                  <ArrowRight className="w-3.5 h-3.5" />
                </Link>
              ) : mode === "loading" ? (
                <span className="vj-nav-cta-btn" style={{ visibility: "hidden" }} tabIndex={-1} aria-hidden="true">
                  {x.dashboard}
                </span>
              ) : (
                <>
                  <Link href="/login" className="vj-nav-ghost-btn">
                    {n.login}
                  </Link>
                  <a
                    href="#demo"
                    className="vj-nav-cta-btn"
                  >
                    <span>{n.demo}</span>
                    <ArrowRight className="w-3.5 h-3.5" />
                  </a>
                </>
              )}

              <button
                type="button"
                aria-label="Toggle Navigation Menu"
                aria-expanded={mobileMenuOpen}
                className="vj-nav-burger-btn"
                onClick={() => setMobileMenuOpen(!mobileMenuOpen)}
              >
                {mobileMenuOpen ? <X className="w-5 h-5" /> : <Menu className="w-5 h-5" />}
              </button>
            </div>
          </div>
        </div>
      </header>

      {/* Mobile Drawer with spring animation */}
      <AnimatePresence>
        {mobileMenuOpen && (
          <motion.div
            initial={{ opacity: 0, scale: 0.96, y: -16 }}
            animate={{ opacity: 1, scale: 1, y: 0 }}
            exit={{ opacity: 0, scale: 0.96, y: -16 }}
            transition={{ duration: 0.22, ease: [0.22, 1, 0.36, 1] }}
            className="vj-mobile-drawer"
          >
            <div className="vj-mobile-menu">
              {navItems.map((item) => {
                const Icon = item.icon;
                const isActive = activeSection === item.id;
                return (
                  <a
                    key={item.id}
                    href={`#${item.id}`}
                    onClick={() => setMobileMenuOpen(false)}
                    className={`vj-mobile-item ${isActive ? "is-active" : ""}`}
                    aria-current={isActive ? "location" : undefined}
                  >
                    <div className="vj-mobile-item-left">
                      <Icon className="vj-mobile-item-icon" />
                      <span>{item.label}</span>
                    </div>
                    {isActive && <ChevronRight className="vj-mobile-chevron" />}
                  </a>
                );
              })}

              <div className="vj-mobile-footer">
                <div className="vj-mobile-footer-left">
                  <a
                    href="https://github.com/Xombi17/vyaparflow#readme"
                    target="_blank"
                    rel="noopener noreferrer"
                    className="vj-nav-icon-link"
                    aria-label="GitHub Repository"
                  >
                    <Github className="w-4 h-4" />
                  </a>
                </div>

                {mode === "user" ? (
                  <Link href="/dashboard" className="vj-nav-cta-btn" onClick={() => setMobileMenuOpen(false)}>
                    <span>{x.dashboard}</span>
                    <ArrowRight className="w-3.5 h-3.5" />
                  </Link>
                ) : mode === "loading" ? null : (
                  <div className="vj-mobile-auth-group">
                    <Link href="/login" className="vj-nav-ghost-btn" onClick={() => setMobileMenuOpen(false)}>
                      {n.login}
                    </Link>
                    <a
                      href="#demo"
                      onClick={() => setMobileMenuOpen(false)}
                      className="vj-nav-cta-btn"
                    >
                      <span>{n.demo}</span>
                      <ArrowRight className="w-3.5 h-3.5" />
                    </a>
                  </div>
                )}
              </div>
            </div>
          </motion.div>
        )}
      </AnimatePresence>
    </>
  );
}
