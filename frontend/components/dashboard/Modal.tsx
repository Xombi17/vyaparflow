"use client";

import { createPortal } from "react-dom";
import { useEffect, useRef, type ReactNode } from "react";
import { gsap, MOTION_OK, useGSAP } from "@/lib/gsap";

/** Accessible modal: focus moves in, Tab is trapped, Escape closes, focus returns to the opener. */
export default function Modal({ children, label, onClose, busy = false }: { children: ReactNode; label: string; onClose: () => void; busy?: boolean }) {
  const busyRef = useRef(busy);
  useEffect(() => { busyRef.current = busy; }, [busy]);
  const box = useRef<HTMLDivElement>(null);
  useGSAP(() => {
    gsap.matchMedia().add(MOTION_OK, () => {
      gsap.from(".d-scrim", { opacity: 0, duration: 0.2 });
      gsap.from(box.current, { y: 24, opacity: 0, duration: 0.3, ease: "power3.out" });
    });
  });
  useEffect(() => {
    const opener = document.activeElement as HTMLElement | null;
    const first = box.current?.querySelector<HTMLElement>("input, select, textarea, button, [href]");
    first?.focus();
    const key = (e: KeyboardEvent) => {
      if (e.key === "Escape") { if (!busyRef.current) onClose(); return; }
      if (e.key !== "Tab" || !box.current) return;
      const f = Array.from(box.current.querySelectorAll<HTMLElement>('a[href], button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled])'));
      if (!f.length) { e.preventDefault(); return; }
      const [a, z] = [f[0], f[f.length - 1]];
      if (e.shiftKey && document.activeElement === a) { e.preventDefault(); z.focus(); }
      else if (!e.shiftKey && document.activeElement === z) { e.preventDefault(); a.focus(); }
    };
    document.addEventListener("keydown", key);
    return () => {
      document.removeEventListener("keydown", key);
      const returnFocus = opener?.isConnected ? opener : document.querySelector<HTMLElement>("#workspace-content h1");
      returnFocus?.focus();
    };
  }, [onClose]);
  return createPortal(
    <div className="d-modal" role="dialog" aria-modal="true" aria-label={label} aria-busy={busy}>
      <div className="d-scrim" onClick={busy ? undefined : onClose} />
      <div className="d-sheet" ref={box} data-lenis-prevent>{children}</div>
    </div>, document.body,
  );
}
