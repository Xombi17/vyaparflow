import type { Lang } from "../i18n";

/**
 * Copy added by the landing redesign (hero chips, pricing page, language picker, status tabs).
 * Claims must match FEATURES.md. Prices are intentionally not stated: none are decided yet (see STATUS.md).
 * Marathi and Tamil need native-speaker review before launch, like the rest of the site copy (see AUDIT.md).
 */
export type Extra = {
  nav: { pricing: string; dashboard: string };
  hero: { openDash: string; chips: { t: string; d: string }[] };
  langs: { use: string; inUse: string; pick: string };
  status: { tabs: string };
  cta: { openDash: string };
  footer: { resources: string; docs: string; top: string };
  pricing: {
    meta: string;
    tag: string;
    title: string;
    sub: string;
    plans: { name: string; price: string; per: string; state: string; tone: "ok" | "wait" | "idle"; items: string[]; cta: string; href: string }[];
    note: string;
    faqTitle: string;
    faq: { q: string; a: string }[];
  };
};

const en: Extra = {
  nav: { pricing: "Pricing", dashboard: "Open dashboard" },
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
  pricing: {
    meta: "Pricing — VyaparFlow",
    tag: "Pricing",
    title: "Free while we test with real shops",
    sub: "Paid plans have no prices yet. We will publish them in rupees before anything is billed. Today nothing is charged and no payment details are collected.",
    plans: [
      {
        name: "Pilot", price: "₹0", per: "while in testing", state: "Available now", tone: "ok",
        items: ["Voice item capture on Android in five languages", "Live catalog on the web, synced with your phone", "Counter UPI QR on Android", "One Google account across phone and web"],
        cta: "Log in", href: "/login",
      },
      {
        name: "Shop", price: "To be announced", per: "", state: "Planned", tone: "wait",
        items: ["Khaata and udhaar tracking", "GST invoice PDFs", "Photo cataloging and supplier bill scan"],
        cta: "Try the demo", href: "/#demo",
      },
      {
        name: "Multi-shop", price: "To be announced", per: "", state: "Planned", tone: "idle",
        items: ["Staff roles and audit history", "ONDC publishing and courier booking", "WhatsApp Business and GST filing"],
        cta: "See what works today", href: "/#status",
      },
    ],
    note: "Plan names and contents are a draft and can change. Features marked planned are not live.",
    faqTitle: "Pricing questions",
    faq: [
      { q: "Do I need a card to start?", a: "No. Nothing is billed today and the site does not take payment details." },
      { q: "Which features are live?", a: "Only those listed under Pilot. The status section on the home page lists what is being tested and what is planned." },
      { q: "Is the demo free?", a: "Yes. The demo runs on a fictional shop in your browser and needs no account." },
    ],
  },
};

const hi: Extra = {
  nav: { pricing: "कीमत", dashboard: "डैशबोर्ड खोलें" },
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
  pricing: {
    meta: "कीमत — VyaparFlow",
    tag: "कीमत",
    title: "असली दुकानों के साथ टेस्टिंग के दौरान मुफ़्त",
    sub: "पेड प्लान की अभी कोई कीमत तय नहीं है। कुछ भी बिल करने से पहले हम रुपयों में कीमतें प्रकाशित करेंगे। आज कोई शुल्क नहीं लगता और भुगतान की जानकारी नहीं ली जाती।",
    plans: [
      {
        name: "पायलट", price: "₹0", per: "टेस्टिंग के दौरान", state: "अभी उपलब्ध", tone: "ok",
        items: ["Android पर पाँच भाषाओं में आवाज़ से आइटम जोड़ना", "वेब पर लाइव कैटलॉग, फ़ोन के साथ सिंक", "Android पर काउंटर UPI QR", "फ़ोन और वेब पर एक ही Google खाता"],
        cta: "लॉग इन", href: "/login",
      },
      {
        name: "दुकान", price: "जल्द घोषित होगा", per: "", state: "योजना में", tone: "wait",
        items: ["खाता और उधार का हिसाब", "GST इनवॉइस PDF", "फ़ोटो से कैटलॉग और सप्लायर बिल स्कैन"],
        cta: "डेमो आज़माएँ", href: "/#demo",
      },
      {
        name: "कई दुकानें", price: "जल्द घोषित होगा", per: "", state: "योजना में", tone: "idle",
        items: ["स्टाफ़ की भूमिकाएँ और ऑडिट इतिहास", "ONDC पर प्रकाशन और कूरियर बुकिंग", "WhatsApp Business और GST फ़ाइलिंग"],
        cta: "आज क्या चलता है", href: "/#status",
      },
    ],
    note: "प्लान के नाम और सामग्री मसौदा हैं और बदल सकते हैं। योजना वाले फ़ीचर अभी लाइव नहीं हैं।",
    faqTitle: "कीमत के सवाल",
    faq: [
      { q: "शुरू करने के लिए कार्ड चाहिए?", a: "नहीं। आज कुछ बिल नहीं होता और साइट भुगतान की जानकारी नहीं लेती।" },
      { q: "कौन से फ़ीचर लाइव हैं?", a: "सिर्फ़ वही जो पायलट में लिखे हैं। होम पेज का स्थिति वाला हिस्सा बताता है कि क्या टेस्ट हो रहा है और क्या योजना में है।" },
      { q: "क्या डेमो मुफ़्त है?", a: "हाँ। डेमो आपके ब्राउज़र में एक काल्पनिक दुकान पर चलता है और इसके लिए खाता नहीं चाहिए।" },
    ],
  },
};

const hinglish: Extra = {
  nav: { pricing: "Pricing", dashboard: "Dashboard kholein" },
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
  pricing: {
    meta: "Pricing — VyaparFlow",
    tag: "Pricing",
    title: "Asli dukaano ke saath testing mein free",
    sub: "Paid plans ki abhi koi keemat tay nahi hai. Kuch bhi bill hone se pehle hum rupaye mein keemat publish karenge. Aaj koi charge nahi lagta aur payment details nahi li jaati.",
    plans: [
      {
        name: "Pilot", price: "₹0", per: "testing ke dauran", state: "Abhi available", tone: "ok",
        items: ["Android par paanch bhashaon mein voice se item add karna", "Web par live catalog, phone ke saath sync", "Android par counter UPI QR", "Phone aur web par ek hi Google account"],
        cta: "Log in", href: "/login",
      },
      {
        name: "Shop", price: "Jald batayenge", per: "", state: "Planned", tone: "wait",
        items: ["Khaata aur udhaar tracking", "GST invoice PDF", "Photo se catalog aur supplier bill scan"],
        cta: "Demo try karein", href: "/#demo",
      },
      {
        name: "Multi-shop", price: "Jald batayenge", per: "", state: "Planned", tone: "idle",
        items: ["Staff roles aur audit history", "ONDC publishing aur courier booking", "WhatsApp Business aur GST filing"],
        cta: "Aaj kya chalta hai", href: "/#status",
      },
    ],
    note: "Plan ke naam aur contents draft hain aur badal sakte hain. Planned features abhi live nahi hain.",
    faqTitle: "Pricing ke sawaal",
    faq: [
      { q: "Shuru karne ke liye card chahiye?", a: "Nahi. Aaj kuch bill nahi hota aur site payment details nahi leti." },
      { q: "Kaun se features live hain?", a: "Sirf wahi jo Pilot mein likhe hain. Home page ka status section batata hai kya test ho raha hai aur kya planned hai." },
      { q: "Kya demo free hai?", a: "Haan. Demo aapke browser mein ek fictional shop par chalta hai aur account nahi chahiye." },
    ],
  },
};

const mr: Extra = {
  nav: { pricing: "किंमत", dashboard: "डॅशबोर्ड उघडा" },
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
  pricing: {
    meta: "किंमत — VyaparFlow",
    tag: "किंमत",
    title: "खऱ्या दुकानांसोबत चाचणी सुरू असताना मोफत",
    sub: "सशुल्क प्लॅनच्या किमती अजून ठरलेल्या नाहीत. काहीही बिल करण्यापूर्वी आम्ही रुपयांत किमती जाहीर करू. आज कोणतेही शुल्क नाही आणि पेमेंट तपशील घेतले जात नाहीत.",
    plans: [
      {
        name: "पायलट", price: "₹0", per: "चाचणी सुरू असताना", state: "आता उपलब्ध", tone: "ok",
        items: ["Android वर पाच भाषांत आवाजाने वस्तू नोंदवणे", "वेबवर लाइव्ह कॅटलॉग, फोनसोबत सिंक", "Android वर काउंटर UPI QR", "फोन आणि वेबवर एकच Google खाते"],
        cta: "लॉग इन", href: "/login",
      },
      {
        name: "दुकान", price: "लवकरच जाहीर होईल", per: "", state: "नियोजित", tone: "wait",
        items: ["खाते आणि उधारीचा हिशोब", "GST इनव्हॉइस PDF", "फोटोवरून कॅटलॉग आणि पुरवठादार बिल स्कॅन"],
        cta: "डेमो वापरून पहा", href: "/#demo",
      },
      {
        name: "अनेक दुकाने", price: "लवकरच जाहीर होईल", per: "", state: "नियोजित", tone: "idle",
        items: ["कर्मचारी भूमिका आणि ऑडिट इतिहास", "ONDC वर प्रकाशन आणि कुरिअर बुकिंग", "WhatsApp Business आणि GST फाइलिंग"],
        cta: "आज काय चालते", href: "/#status",
      },
    ],
    note: "प्लॅनची नावे आणि तपशील मसुदा आहेत आणि बदलू शकतात. नियोजित फीचर अजून लाइव्ह नाहीत.",
    faqTitle: "किंमतीबद्दल प्रश्न",
    faq: [
      { q: "सुरू करण्यासाठी कार्ड हवे का?", a: "नाही. आज काहीही बिल होत नाही आणि साइट पेमेंट तपशील घेत नाही." },
      { q: "कोणती फीचर लाइव्ह आहेत?", a: "फक्त पायलटमध्ये लिहिलेली. मुख्य पानावरील स्थिती विभाग काय चाचणीत आहे आणि काय नियोजित आहे ते सांगतो." },
      { q: "डेमो मोफत आहे का?", a: "होय. डेमो तुमच्या ब्राउझरमध्ये काल्पनिक दुकानावर चालतो आणि खाते लागत नाही." },
    ],
  },
};

const ta: Extra = {
  nav: { pricing: "விலை", dashboard: "டாஷ்போர்டு திற" },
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
  pricing: {
    meta: "விலை — VyaparFlow",
    tag: "விலை",
    title: "உண்மையான கடைகளுடன் சோதனை நடக்கும் வரை இலவசம்",
    sub: "கட்டணத் திட்டங்களுக்கு இன்னும் விலை இல்லை. எதையும் பில் செய்வதற்கு முன் ரூபாயில் விலைகளை வெளியிடுவோம். இன்று கட்டணம் இல்லை, பணம் செலுத்தும் விவரங்களும் பெறப்படுவதில்லை.",
    plans: [
      {
        name: "பைலட்", price: "₹0", per: "சோதனை காலத்தில்", state: "இப்போது கிடைக்கிறது", tone: "ok",
        items: ["Android-ல் ஐந்து மொழிகளில் குரலால் பொருள் சேர்த்தல்", "வலையில் நேரடி பட்டியல், போனுடன் ஒத்திசைவு", "Android-ல் கவுண்டர் UPI QR", "போன் மற்றும் வலையில் ஒரே Google கணக்கு"],
        cta: "உள்நுழை", href: "/login",
      },
      {
        name: "கடை", price: "விரைவில் அறிவிக்கப்படும்", per: "", state: "திட்டத்தில்", tone: "wait",
        items: ["கணக்கு மற்றும் கடன் பதிவு", "GST இன்வாய்ஸ் PDF", "புகைப்படத்திலிருந்து பட்டியல் மற்றும் சப்ளையர் பில் ஸ்கேன்"],
        cta: "டெமோவை முயற்சி செய்", href: "/#demo",
      },
      {
        name: "பல கடைகள்", price: "விரைவில் அறிவிக்கப்படும்", per: "", state: "திட்டத்தில்", tone: "idle",
        items: ["ஊழியர் பாத்திரங்கள் மற்றும் தணிக்கை வரலாறு", "ONDC வெளியீடு மற்றும் கூரியர் முன்பதிவு", "WhatsApp Business மற்றும் GST தாக்கல்"],
        cta: "இன்று எது வேலை செய்கிறது", href: "/#status",
      },
    ],
    note: "திட்டங்களின் பெயர்களும் உள்ளடக்கமும் வரைவு, மாறலாம். திட்டத்தில் உள்ள வசதிகள் இன்னும் இயங்கவில்லை.",
    faqTitle: "விலை பற்றிய கேள்விகள்",
    faq: [
      { q: "தொடங்க கார்டு தேவையா?", a: "இல்லை. இன்று எதுவும் பில் செய்யப்படுவதில்லை, தளம் பணம் செலுத்தும் விவரங்களைப் பெறாது." },
      { q: "எந்த வசதிகள் இயங்குகின்றன?", a: "பைலட்டில் பட்டியலிடப்பட்டவை மட்டும். முகப்புப் பக்கத்தின் நிலை பகுதி எது சோதனையில் உள்ளது, எது திட்டத்தில் உள்ளது என்று கூறும்." },
      { q: "டெமோ இலவசமா?", a: "ஆம். டெமோ உங்கள் உலாவியில் ஒரு கற்பனைக் கடையில் இயங்குகிறது, கணக்கு தேவையில்லை." },
    ],
  },
};

export const EXTRA: Record<Lang, Extra> = { en, hi, hinglish, mr, ta };
