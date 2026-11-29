"use client";

import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from "react";
import en, { type Dict } from "./dict/en";
import hi from "./dict/hi";
import hinglish from "./dict/hinglish";
import mr from "./dict/mr";
import ta from "./dict/ta";
import { SITE } from "./dict/site";

export type Lang = "en" | "hi" | "hinglish" | "mr" | "ta";

export const LANGS: { code: Lang; native: string; english: string; html: string }[] = [
  { code: "en", native: "English", english: "English", html: "en" },
  { code: "hi", native: "हिन्दी", english: "Hindi", html: "hi" },
  { code: "hinglish", native: "Hinglish", english: "Hinglish", html: "hi-Latn" },
  { code: "mr", native: "मराठी", english: "Marathi", html: "mr" },
  { code: "ta", native: "தமிழ்", english: "Tamil", html: "ta" },
];

export const DICTS: Record<Lang, Dict> = { en, hi, hinglish, mr, ta };
const KEY = "vf-lang";

type Ctx = { lang: Lang; t: Dict; setLang: (l: Lang) => void };
const I18nContext = createContext<Ctx>({ lang: "en", t: en, setLang: () => {} });

export function I18nProvider({ children }: { children: ReactNode }) {
  const [lang, setLangState] = useState<Lang>("en");

  useEffect(() => {
    try {
      const saved = localStorage.getItem(KEY) as Lang | null;
      if (saved && saved in DICTS) setLangState(saved);
    } catch {}
  }, []);

  useEffect(() => {
    const meta = LANGS.find((l) => l.code === lang)!;
    document.documentElement.lang = meta.html;
    document.documentElement.dataset.lang = lang;
    document.title = SITE[lang].meta.title;
  }, [lang]);

  const setLang = useCallback((l: Lang) => {
    setLangState(l);
    try {
      localStorage.setItem(KEY, l);
    } catch {}
  }, []);

  const value = useMemo(() => ({ lang, t: DICTS[lang], setLang }), [lang, setLang]);
  return <I18nContext.Provider value={value}>{children}</I18nContext.Provider>;
}

export const useI18n = () => useContext(I18nContext);
