import type { Lang } from "../i18n";

/**
 * Copy added by the landing redesign (hero chips, language picker, status tabs).
 * Claims must match FEATURES.md.
 * Marathi and Tamil need native-speaker review before launch, like the rest of the site copy (see AUDIT.md).
 */
export type Extra = {
  nav: { dashboard: string };
  hero: { openDash: string; chips: { t: string; d: string }[] };
  langs: { use: string; inUse: string; pick: string };
  status: { tabs: string };
  cta: { openDash: string };
  footer: { resources: string; docs: string; top: string };
};

const en: Extra = {
  nav: { dashboard: "Open dashboard" },
  hero: {
    openDash: "Open dashboard",
    chips: [
      { t: "Five languages", d: "Hindi, Marathi, Tamil and more" },
      { t: "Confirm first", d: "Nothing saves until you say so" },
      { t: "Phone to laptop", d: "One catalog, kept in sync" },
    ],
  },
  langs: { use: "Use this language", inUse: "Site language", pick: "Choose a language" },
  status: { tabs: "Feature status" },
  cta: { openDash: "Open dashboard" },
  footer: { resources: "Resources", docs: "Project docs", top: "Back to top" },
};

const hi: Extra = {
  nav: { dashboard: "डैशबोर्ड खोलें" },
  hero: {
    openDash: "डैशबोर्ड खोलें",
    chips: [
      { t: "पाँच भाषाएँ", d: "हिन्दी, मराठी, तमिल और अन्य" },
      { t: "पहले पुष्टि", d: "आपके कहे बिना कुछ सेव नहीं होता" },
      { t: "फ़ोन से लैपटॉप", d: "एक कैटलॉग, हमेशा सिंक" },
    ],
  },
  langs: { use: "यह भाषा चुनें", inUse: "साइट की भाषा", pick: "भाषा चुनें" },
  status: { tabs: "फ़ीचर की स्थिति" },
  cta: { openDash: "डैशबोर्ड खोलें" },
  footer: { resources: "संसाधन", docs: "प्रोजेक्ट दस्तावेज़", top: "ऊपर जाएँ" },
};

const hinglish: Extra = {
  nav: { dashboard: "Dashboard kholein" },
  hero: {
    openDash: "Dashboard kholein",
    chips: [
      { t: "Paanch bhashayein", d: "Hindi, Marathi, Tamil aur aur" },
      { t: "Pehle confirm", d: "Aapke bole bina kuch save nahi hota" },
      { t: "Phone se laptop", d: "Ek catalog, hamesha sync" },
    ],
  },
  langs: { use: "Yeh bhasha chunein", inUse: "Site ki bhasha", pick: "Bhasha chunein" },
  status: { tabs: "Feature ki sthiti" },
  cta: { openDash: "Dashboard kholein" },
  footer: { resources: "Resources", docs: "Project docs", top: "Upar jaayein" },
};

const mr: Extra = {
  nav: { dashboard: "डॅशबोर्ड उघडा" },
  hero: {
    openDash: "डॅशबोर्ड उघडा",
    chips: [
      { t: "पाच भाषा", d: "हिंदी, मराठी, तमिळ आणि इतर" },
      { t: "आधी खात्री", d: "तुम्ही सांगितल्याशिवाय काही सेव्ह होत नाही" },
      { t: "फोनवरून लॅपटॉपवर", d: "एक कॅटलॉग, नेहमी सिंक" },
    ],
  },
  langs: { use: "ही भाषा निवडा", inUse: "साइटची भाषा", pick: "भाषा निवडा" },
  status: { tabs: "फीचरची स्थिती" },
  cta: { openDash: "डॅशबोर्ड उघडा" },
  footer: { resources: "संसाधने", docs: "प्रकल्प दस्तऐवज", top: "वर जा" },
};

const ta: Extra = {
  nav: { dashboard: "டாஷ்போர்டு திற" },
  hero: {
    openDash: "டாஷ்போர்டு திற",
    chips: [
      { t: "ஐந்து மொழிகள்", d: "ஹிந்தி, மராத்தி, தமிழ் மற்றும் பல" },
      { t: "முதலில் உறுதி", d: "நீங்கள் சொல்லும் வரை எதுவும் சேமிக்கப்படாது" },
      { t: "போனிலிருந்து லேப்டாப்புக்கு", d: "ஒரே பட்டியல், எப்போதும் ஒத்திசைவு" },
    ],
  },
  langs: { use: "இந்த மொழியைத் தேர்வு செய்", inUse: "தளத்தின் மொழி", pick: "மொழியைத் தேர்வு செய்" },
  status: { tabs: "வசதிகளின் நிலை" },
  cta: { openDash: "டாஷ்போர்டு திற" },
  footer: { resources: "வளங்கள்", docs: "திட்ட ஆவணங்கள்", top: "மேலே செல்லவும்" },
};

export const EXTRA: Record<Lang, Extra> = { en, hi, hinglish, mr, ta };
