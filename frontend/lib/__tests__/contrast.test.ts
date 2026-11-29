import { readFileSync } from "node:fs";
import { describe, expect, it } from "vitest";

// WCAG 2.x contrast for text/background pairs, using the values actually defined in app/globals.css.
type RGB = [number, number, number];
const css = readFileSync(new URL("../../app/globals.css", import.meta.url), "utf8");
const tokens: Record<string, string> = {};
for (const m of css.matchAll(/--([\w-]+):\s*([^;]+);/g)) tokens[m[1]] = m[2].trim(); // later definitions win

const hex = (h: string): RGB => [1, 3, 5].map((i) => parseInt(h.slice(i, i + 2), 16)) as RGB;
const lin = (c: number) => { const s = c / 255; return s <= 0.03928 ? s / 12.92 : ((s + 0.055) / 1.055) ** 2.4; };
const lum = ([r, g, b]: RGB) => 0.2126 * lin(r) + 0.7152 * lin(g) + 0.0722 * lin(b);
const blend = (fg: RGB, a: number, bg: RGB): RGB => fg.map((c, i) => Math.round(c * a + bg[i] * (1 - a))) as RGB;
const ratio = (a: RGB, b: RGB) => { const [x, y] = [lum(a), lum(b)].sort((p, q) => q - p); return (x + 0.05) / (y + 0.05); };
const tok = (name: string): RGB => {
  const v = tokens[name];
  if (!v) throw new Error("missing token --" + name);
  if (v.startsWith("var(")) return tok(v.slice(6, -1));
  if (!v.startsWith("#")) throw new Error("--" + name + " is not a hex colour: " + v);
  return hex(v);
};
const tint = (name: string, base: RGB): RGB => {
  const m = tokens[name].match(/rgba\((\d+),\s*(\d+),\s*(\d+),\s*([\d.]+)\)/);
  if (!m) throw new Error("--" + name + " is not rgba");
  return blend([+m[1], +m[2], +m[3]], +m[4], base);
};

const WHITE = hex("#ffffff");
const paper = tok("paper"), cream = tok("cream"), maroon = tok("maroon"), frame = tok("frame");
const AA = 4.5;

describe("text contrast (WCAG AA, 4.5:1), from app/globals.css tokens", () => {
  const pairs: [string, RGB, RGB][] = [
    ["body text on cream", tok("text"), cream],
    ["body text on paper", tok("text"), paper],
    ["secondary text on paper", tok("text-soft"), paper],
    ["secondary text on cream", tok("text-soft"), cream],
    ["muted text on paper", tok("muted"), paper],
    ["muted text on cream", tok("muted"), cream],
    ["muted text on white", tok("muted"), WHITE],
    ["text-muted on cream", tok("text-muted"), cream],
    ["white on burgundy (primary button, active nav)", WHITE, tok("burgundy")],
    ["on-dark text on maroon", tok("on-dark"), maroon],
    ["on-dark dim text on maroon", tok("on-dark-dim"), maroon],
    ["on-dark dim text on frame", tok("on-dark-dim"), frame],
    ["success text on its tint", tok("success-text"), tint("success-bg", paper)],
    ["warning text on its tint", tok("warning-text"), tint("warning-bg", paper)],
    ["danger text on its tint", tok("danger-text"), tint("danger-bg", paper)],
    ["danger text on paper (form errors)", tok("danger-text"), paper],
    ["success text on paper", tok("success-text"), paper],
  ];
  for (const [name, fg, bg] of pairs) {
    it(name + " is at least " + AA + ":1", () => {
      const r = ratio(fg, bg);
      expect(r, name + " measured " + r.toFixed(2) + ":1").toBeGreaterThanOrEqual(AA);
    });
  }
});

describe("non-text contrast (3:1)", () => {
  it("burgundy controls stand out from paper", () => {
    expect(ratio(tok("burgundy"), paper)).toBeGreaterThanOrEqual(3);
  });
});
