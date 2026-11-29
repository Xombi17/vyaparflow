"use client";

import Link from "next/link";
import { useCallback, useEffect, useRef, useState } from "react";
import { LANGS, useI18n } from "@/lib/i18n";
import { usePathname } from "next/navigation";
import { SITE } from "@/lib/dict/site";
import { EXTRA } from "@/lib/dict/extra";
import { useAuth } from "@/lib/auth";
import { Menu, X } from "lucide-react";
import * as NavigationMenu from "@radix-ui/react-navigation-menu";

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
  const [active, setActive] = useState("");
  const disclosure = useRef<HTMLDetailsElement>(null);
  const trigger = useRef<HTMLElement>(null);

  const closeMenu = () => { if (disclosure.current) disclosure.current.open = false; };

  // Active section indicator
  useEffect(() => {
    const els = SECTIONS.map((id) => document.getElementById(id)).filter(Boolean) as HTMLElement[];
    if (!els.length || !("IntersectionObserver" in window)) return;
    const visible = new Set<string>();
    const io = new IntersectionObserver(
      (entries) => {
        entries.forEach(({ target, isIntersecting }) => {
          if (isIntersecting) visible.add(target.id);
          else visible.delete(target.id);
        });
        setActive(SECTIONS.find((id) => visible.has(id)) ?? "");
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

  const sectionLinks = items.map(([id, label]) => (
    <a key={id} href={`${home}#${id}`} aria-current={active === id ? "location" : undefined} onClick={closeMenu}>{label}</a>
  ));
  const pricing = <Link href="/pricing" aria-current={pathname === "/pricing" ? "page" : undefined} onClick={closeMenu}>{x.pricing}</Link>;

  return (
    <header className="nav">
      <div className="nav-inner">
        <div className="nav-left">
          <Link href="/" className="logo" aria-label="VyaparFlow"><Mark />VyaparFlow</Link>
        </div>
        <NavigationMenu.Root className="public-menu" aria-label={n.main}>
          <NavigationMenu.List className="public-menu-list">
            {sectionLinks.map((link) => (
              <NavigationMenu.Item key={link.key}>
                <NavigationMenu.Link asChild>{link}</NavigationMenu.Link>
              </NavigationMenu.Item>
            ))}
            <NavigationMenu.Item><NavigationMenu.Link asChild active={pathname === "/pricing"}>{pricing}</NavigationMenu.Link></NavigationMenu.Item>
          </NavigationMenu.List>
        </NavigationMenu.Root>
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
          <details
            className="nav-disclosure"
            ref={disclosure}
            onBlur={(event) => { if (!event.currentTarget.contains(event.relatedTarget)) closeMenu(); }}
            onKeyDown={(event) => {
              if (event.key === "Escape" && event.currentTarget.open) {
                closeMenu();
                trigger.current?.focus();
              }
            }}
          >
            <summary className="icon-btn nav-burger" ref={trigger} aria-label={n.menu}>
              <Menu size={19} aria-hidden="true" /><X size={19} aria-hidden="true" />
            </summary>
            <nav className="nav-sheet" aria-label={n.main}>
              {sectionLinks}
              {pricing}
              {signedIn ? (
                <Link href="/dashboard" className="btn btn-primary" onClick={closeMenu}>{x.dashboard}</Link>
              ) : (
                <>
                  <a href={`${home}#demo`} className="btn btn-primary" onClick={closeMenu}>{n.demo}</a>
                  <Link href="/login" className="btn btn-light" onClick={closeMenu}>{n.login}</Link>
                </>
              )}
            </nav>
          </details>
        </div>
      </div>
    </header>
  );
}
