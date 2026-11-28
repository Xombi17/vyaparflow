"use client";

import { useRef } from "react";
import { useI18n } from "@/lib/i18n";
import { gsap, useGSAP, MOTION_OK } from "@/lib/gsap";

export default function Features() {
  const { t, lang } = useI18n();
  const root = useRef<HTMLElement>(null);
  const u = t.features.ui;

  useGSAP(
    () => {
      const mm = gsap.matchMedia();
      mm.add(MOTION_OK, () => {
        gsap.from(".features .sec-head > *", { y: 28, opacity: 0, stagger: 0.1, duration: 0.9, ease: "power3.out", scrollTrigger: { trigger: ".features .sec-head", start: "top 85%", once: true } });
        gsap.from(".lead .w", { opacity: 0.15, y: 10, stagger: 0.035, duration: 0.6, ease: "power2.out", scrollTrigger: { trigger: ".lead", start: "top 85%", once: true } });
        gsap.from(".stat", { y: 30, opacity: 0, stagger: 0.12, duration: 0.9, ease: "power3.out", scrollTrigger: { trigger: ".stats", start: "top 92%", once: true } });
        gsap.from(".stat .num span", { yPercent: 110, stagger: 0.12, duration: 1.1, ease: "expo.out", scrollTrigger: { trigger: ".stats", start: "top 92%", once: true } });
        gsap.from(".feat", { y: 70, opacity: 0, stagger: 0.14, duration: 1, ease: "power3.out", scrollTrigger: { trigger: ".feat-grid", start: "top 85%", once: true } });
        gsap.from(".chart span", { scaleY: 0, stagger: 0.06, duration: 0.9, ease: "back.out(1.4)", scrollTrigger: { trigger: ".chart", start: "top 90%", once: true } });
        gsap.from(".row.new", { backgroundColor: "rgba(230,163,160,0.55)", duration: 1.6, repeat: -1, yoyo: true, ease: "sine.inOut" });
      });
      // 3D tilt on cards (fine pointers)
      mm.add(`${MOTION_OK} and (hover: hover) and (pointer: fine)`, () => {
        const cleanups: (() => void)[] = [];
        gsap.utils.toArray<HTMLElement>(".feat").forEach((card) => {
          const rx = gsap.quickTo(card, "rotationX", { duration: 0.5, ease: "power3" });
          const ry = gsap.quickTo(card, "rotationY", { duration: 0.5, ease: "power3" });
          gsap.set(card, { transformPerspective: 900 });
          const move = (e: PointerEvent) => {
            const b = card.getBoundingClientRect();
            ry(((e.clientX - b.left) / b.width - 0.5) * 8);
            rx(-((e.clientY - b.top) / b.height - 0.5) * 8);
          };
          const leave = () => (rx(0), ry(0));
          card.addEventListener("pointermove", move);
          card.addEventListener("pointerleave", leave);
          cleanups.push(() => {
            card.removeEventListener("pointermove", move);
            card.removeEventListener("pointerleave", leave);
          });
        });
        return () => cleanups.forEach((c) => c());
      });
    },
    { scope: root, dependencies: [lang], revertOnUpdate: true },
  );

  const bars = [34, 52, 41, 70, 58, 88, 64];

  return (
    <section className="features card" id="features" ref={root}>
      <div className="wrap">
        <div className="sec-head">
          <span className="tag on-dark"><i /> {t.features.tag}</span>
          <h2 className="h-display h-section">
            {t.features.a} <span className="muted" style={{ color: "#f3d9c8", opacity: 0.7 }}>{t.features.b}</span>
          </h2>
          <p className="lead">
            {t.about.text.split(" ").map((w, i, a) => (
              <span className="w" key={i}>{w}{i < a.length - 1 ? " " : ""}</span>
            ))}
          </p>
        </div>
        <div className="feat-grid">
          <article className="feat">
            <div className="feat-ui" aria-hidden>
              <span className="heard"><i /> {u.heard}: “cheeni 45 rupaye, 20 kilo”</span>
              <div className="row head"><span>{u.item}</span><span>{u.price}</span><span>{u.stock}</span></div>
              <div className="row new"><span>Cheeni</span><span>₹45</span><span>20 kg</span></div>
              <div className="row"><span>Chai patti</span><span>₹120</span><span>8 pkt</span></div>
              <div className="row"><span>Atta</span><span>₹52</span><span>35 kg</span></div>
            </div>
            <h3>{t.features.items[0].t}</h3>
            <p>{t.features.items[0].d}</p>
          </article>
          <article className="feat">
            <div className="feat-ui" aria-hidden>
              <div className="row head row2"><span>Khaata</span><span>{u.owes}</span></div>
              <div className="row row2 new"><span>Sharmaji</span><span>₹20 <span className="pill ok" style={{ marginLeft: 6 }}>+</span></span></div>
              <div className="row row2"><span>Verma Stores</span><span>₹340</span></div>
              <div className="row row2"><span>Mrs. Iyer</span><span>₹120</span></div>
              <div className="bigfig" style={{ marginTop: 18 }}>₹480</div>
            </div>
            <h3>{t.features.items[1].t}</h3>
            <p>{t.features.items[1].d}</p>
          </article>
          <article className="feat">
            <div className="feat-ui" aria-hidden>
              <div className="chart">{bars.map((h, i) => <span key={i} style={{ height: `${h}%` }} />)}</div>
              <div className="row"><span>Cheeni</span><span className="pill ok">{u.synced}</span><span>₹45</span></div>
              <div className="row"><span>Besan</span><span className="pill wait">{u.pending}</span><span>₹78</span></div>
            </div>
            <h3>{t.features.items[2].t}</h3>
            <p>{t.features.items[2].d}</p>
          </article>
        </div>
        <div className="stats">
          {t.stats.map((st, i) => (
            <div className="stat" key={i}>
              <span className="num"><span>{st.n}</span></span>
              <p>{st.l}</p>
            </div>
          ))}
        </div>
      </div>
    </section>
  );
}
