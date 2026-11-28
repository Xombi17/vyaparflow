import { describe, expect, it } from "vitest";
import { SITE } from "../dict/site";
import { DASH2 } from "../dict/dash2";
import { LOGIN } from "../dict/login";
import type { Lang } from "../i18n";

const LANGS: Lang[] = ["en", "hi", "hinglish", "mr", "ta"];

type Leaf = { path: string; value: string };
function leaves(v: unknown, path = ""): Leaf[] {
  if (typeof v === "string") return [{ path, value: v }];
  if (Array.isArray(v)) return v.flatMap((x, i) => leaves(x, `${path}[${i}]`));
  if (v && typeof v === "object") return Object.entries(v).flatMap(([k, x]) => leaves(x, path ? `${path}.${k}` : k));
  return [];
}
const placeholders = (s: string) => [...s.matchAll(/\{(\w+)\}/g)].map((m) => m[1]).sort().join(",");

for (const [name, dict] of [["site", SITE], ["dash2", DASH2], ["login", LOGIN]] as const) {
  describe(`${name} dictionary`, () => {
    const base = leaves((dict as Record<Lang, unknown>).en);

    for (const lang of LANGS.filter((l) => l !== "en")) {
      const other = leaves((dict as Record<Lang, unknown>)[lang]);

      it(`${lang} has exactly the same keys and list lengths as English`, () => {
        expect(other.map((l) => l.path)).toEqual(base.map((l) => l.path));
      });

      it(`${lang} keeps the same {placeholders} in every string`, () => {
        for (const b of base) {
          const o = other.find((x) => x.path === b.path)!;
          expect(placeholders(o.value), `${lang} ${b.path}`).toBe(placeholders(b.value));
        }
      });

      it(`${lang} has no empty strings`, () => {
        for (const o of other) expect(o.value.trim().length, `${lang} ${o.path}`).toBeGreaterThan(0);
      });
    }
  });
}

describe("script checks", () => {
  const hasDevanagari = (s: string) => /[ऀ-ॿ]/.test(s);
  const hasTamil = (s: string) => /[஀-௿]/.test(s);
  it("Hindi and Marathi headings are in Devanagari, Tamil in Tamil script, Hinglish in Latin", () => {
    expect(hasDevanagari(SITE.hi.hero.a + SITE.hi.hero.b)).toBe(true);
    expect(hasDevanagari(SITE.mr.hero.a + SITE.mr.hero.b)).toBe(true);
    expect(hasTamil(SITE.ta.hero.a + SITE.ta.hero.b)).toBe(true);
    expect(/^[\x00-\x7F—.,'’ -]+$/.test(SITE.hinglish.hero.a + SITE.hinglish.hero.b)).toBe(true);
  });

  it("no stray scripts leak into a language (for example Devanagari inside Hinglish)", () => {
    for (const l of leaves(SITE.hinglish)) expect(/[ऀ-ॿ஀-௿]/.test(l.value), `hinglish ${l.path}`).toBe(false);
    for (const l of leaves(DASH2.hinglish)) expect(/[ऀ-ॿ஀-௿]/.test(l.value), `dash2 hinglish ${l.path}`).toBe(false);
  });

  it("claims stay honest: the English headline and status never say ONDC or GST filing is live", () => {
    const status = leaves(SITE.en.status.cols[0]).map((l) => l.value).join(" ").toLowerCase();
    expect(status).not.toMatch(/ondc|gst filing|courier|whatsapp business/);
  });
});
