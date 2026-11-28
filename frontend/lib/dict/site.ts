import type { Lang } from "../i18n";
import en, { type Site } from "./site.en";
import hi from "./site.hi";
import hinglish from "./site.hinglish";
import mr from "./site.mr";
import ta from "./site.ta";

export type { Site };
/** Landing-page copy per site language. Marathi and Tamil need native-speaker review before launch (see AUDIT.md). */
export const SITE: Record<Lang, Site> = { en, hi, hinglish, mr, ta };
export const fmtS = (s: string, v: Record<string, string | number>) => s.replace(/\{(\w+)\}/g, (_, k) => String(v[k] ?? ""));
