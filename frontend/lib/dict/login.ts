import type { Lang } from "../i18n";

// Login page copy. Marathi and Tamil need native-speaker review (see AUDIT.md).
const en = {
  storyTitle: "Your shop.",
  storyTitleSecond: "Always connected.",
  storySub: "Manage your inventory and khaata, wherever you are.",
  features: ["Voice-first", "Live sync", "Built for Bharat"],
  title: "Welcome to VyaparFlow.",
  sub: "Sign in or create your shop with Google.",
  why: [
    "See your shop's catalog and customer khaata on a laptop, live.",
    "Use the same Google account as the VyaparFlow Android app, so the phone and dashboard show the same shop.",
    "Your data is visible only to your account.",
  ],
  google: "Continue with Google",
  signingIn: "Opening Google…",
  or: "or",
  demo: "Explore the demo shop",
  demoNote: "No account required.",
  notConfigured: "Google sign-in is unavailable in this build.",
  back: "Back to home",
  err: {
    cancelled: "Sign-in was cancelled. You can try again whenever you're ready.",
    blocked: "Your browser blocked the Google sign-in window. Allow pop-ups for this site, then try again.",
    network: "Couldn't reach Google. Check your connection and try again.",
    domain: "This web address isn't authorised for sign-in yet. Please use the official VyaparFlow link.",
    generic: "Sign-in didn't complete. Please try again.",
  },
};
export type LoginDict = typeof en;

const hi: LoginDict = {
  storyTitle: "आपकी दुकान।",
  storyTitleSecond: "हमेशा जुड़ी हुई।",
  storySub: "कहीं से भी अपनी इन्वेंटरी और खाता संभालें।",
  features: ["आवाज़ से काम", "लाइव सिंक", "भारत के लिए"],
  title: "VyaparFlow में स्वागत है।",
  sub: "Google से साइन इन करें या अपनी दुकान बनाएँ।",
  why: [
    "लैपटॉप पर अपनी दुकान का कैटलॉग और ग्राहकों का खाता लाइव देखें।",
    "VyaparFlow Android ऐप वाला ही Google अकाउंट इस्तेमाल करें, ताकि फ़ोन और डैशबोर्ड पर एक ही दुकान दिखे।",
    "आपका डेटा सिर्फ़ आपके अकाउंट को दिखता है।",
  ],
  google: "Google से जारी रखें",
  signingIn: "Google खुल रहा है…",
  or: "या",
  demo: "डेमो दुकान देखें",
  demoNote: "अकाउंट की ज़रूरत नहीं।",
  notConfigured: "इस बिल्ड में Google साइन-इन उपलब्ध नहीं है।",
  back: "होम पर वापस",
  err: {
    cancelled: "साइन-इन रद्द हुआ। जब चाहें दोबारा कोशिश करें।",
    blocked: "आपके ब्राउज़र ने Google साइन-इन विंडो रोक दी। इस साइट के लिए पॉप-अप की अनुमति दें और फिर कोशिश करें।",
    network: "Google तक नहीं पहुँच सके। कनेक्शन जाँचकर दोबारा कोशिश करें।",
    domain: "यह वेब पता अभी साइन-इन के लिए अधिकृत नहीं है। कृपया VyaparFlow का आधिकारिक लिंक इस्तेमाल करें।",
    generic: "साइन-इन पूरा नहीं हुआ। कृपया दोबारा कोशिश करें।",
  },
};

const hinglish: LoginDict = {
  storyTitle: "Aapki dukaan.",
  storyTitleSecond: "Hamesha judi hui.",
  storySub: "Apni inventory aur khaata kahin se bhi sambhalein.",
  features: ["Voice-first", "Live sync", "Bharat ke liye"],
  title: "VyaparFlow mein swagat hai.",
  sub: "Google se sign in karein ya apni dukaan banayein.",
  why: [
    "Laptop par apni dukaan ka catalog aur customers ka khaata live dekho.",
    "VyaparFlow Android app wala hi Google account use karo, taaki phone aur dashboard par ek hi dukaan dikhe.",
    "Aapka data sirf aapke account ko dikhta hai.",
  ],
  google: "Google se continue karo",
  signingIn: "Google khul raha hai…",
  or: "ya",
  demo: "Demo dukaan dekhein",
  demoNote: "Account ki zaroorat nahi.",
  notConfigured: "Is build mein Google sign-in available nahi hai.",
  back: "Home par wapas",
  err: {
    cancelled: "Sign-in cancel hua. Jab chaho dobara try karo.",
    blocked: "Aapke browser ne Google sign-in window rok di. Is site ke liye pop-ups allow karo aur phir try karo.",
    network: "Google tak nahi pahunch sake. Connection check karke dobara try karo.",
    domain: "Yeh web address abhi sign-in ke liye authorised nahi hai. Kripya VyaparFlow ka official link use karo.",
    generic: "Sign-in poora nahi hua. Kripya dobara try karo.",
  },
};

const mr: LoginDict = {
  storyTitle: "तुमचे दुकान.",
  storyTitleSecond: "नेहमी जोडलेले.",
  storySub: "कुठूनही तुमची इन्व्हेंटरी आणि खाते सांभाळा.",
  features: ["आवाजाने काम", "लाइव्ह सिंक", "भारतासाठी"],
  title: "VyaparFlow मध्ये स्वागत आहे.",
  sub: "Google ने साइन इन करा किंवा तुमचे दुकान तयार करा.",
  why: [
    "लॅपटॉपवर तुमच्या दुकानाचा कॅटलॉग आणि ग्राहकांचे खाते लाइव्ह पाहा.",
    "VyaparFlow Android अ‍ॅपचेच Google खाते वापरा, म्हणजे फोन आणि डॅशबोर्डवर एकच दुकान दिसेल.",
    "तुमचा डेटा फक्त तुमच्या खात्याला दिसतो.",
  ],
  google: "Google ने पुढे जा",
  signingIn: "Google उघडत आहे…",
  or: "किंवा",
  demo: "डेमो दुकान पाहा",
  demoNote: "खात्याची गरज नाही.",
  notConfigured: "या बिल्डमध्ये Google साइन-इन उपलब्ध नाही.",
  back: "मुख्यपृष्ठावर परत",
  err: {
    cancelled: "साइन-इन रद्द झाले. तयार असाल तेव्हा पुन्हा प्रयत्न करा.",
    blocked: "तुमच्या ब्राउझरने Google साइन-इन विंडो रोखली. या साइटसाठी पॉप-अप परवानगी द्या आणि पुन्हा प्रयत्न करा.",
    network: "Google पर्यंत पोहोचता आले नाही. कनेक्शन तपासून पुन्हा प्रयत्न करा.",
    domain: "हा वेब पत्ता अजून साइन-इनसाठी अधिकृत नाही. कृपया VyaparFlow ची अधिकृत लिंक वापरा.",
    generic: "साइन-इन पूर्ण झाले नाही. कृपया पुन्हा प्रयत्न करा.",
  },
};

const ta: LoginDict = {
  storyTitle: "உங்கள் கடை.",
  storyTitleSecond: "எப்போதும் இணைந்திருக்கும்.",
  storySub: "எங்கிருந்தும் உங்கள் சரக்கு மற்றும் கணக்கை நிர்வகிக்கவும்.",
  features: ["குரல் வழி", "நேரடி ஒத்திசைவு", "பாரதத்திற்காக"],
  title: "VyaparFlow-க்கு வரவேற்கிறோம்.",
  sub: "Google மூலம் உள்நுழையுங்கள் அல்லது உங்கள் கடையை உருவாக்குங்கள்.",
  why: [
    "லேப்டாப்பில் உங்கள் கடைப் பட்டியலையும் வாடிக்கையாளர் கணக்கையும் நேரடியாகப் பாருங்கள்.",
    "VyaparFlow Android செயலியில் பயன்படுத்தும் அதே Google கணக்கையே பயன்படுத்துங்கள், அப்போது தொலைபேசியிலும் டாஷ்போர்டிலும் ஒரே கடை தெரியும்.",
    "உங்கள் தரவு உங்கள் கணக்குக்கு மட்டுமே தெரியும்.",
  ],
  google: "Google மூலம் தொடருங்கள்",
  signingIn: "Google திறக்கிறது…",
  or: "அல்லது",
  demo: "டெமோ கடையைப் பாருங்கள்",
  demoNote: "கணக்கு தேவையில்லை.",
  notConfigured: "இந்தப் பதிப்பில் Google உள்நுழைவு கிடைக்கவில்லை.",
  back: "முகப்புக்குத் திரும்பு",
  err: {
    cancelled: "உள்நுழைவு ரத்து செய்யப்பட்டது. தயாரானதும் மீண்டும் முயலுங்கள்.",
    blocked: "உங்கள் உலாவி Google உள்நுழைவு சாளரத்தைத் தடுத்தது. இந்தத் தளத்துக்குப் பாப்-அப்களை அனுமதித்து மீண்டும் முயலுங்கள்.",
    network: "Google-ஐ அடைய முடியவில்லை. இணைப்பைச் சரிபார்த்து மீண்டும் முயலுங்கள்.",
    domain: "இந்த வலை முகவரி உள்நுழைவுக்கு இன்னும் அங்கீகரிக்கப்படவில்லை. VyaparFlow-இன் அதிகாரப்பூர்வ இணைப்பைப் பயன்படுத்துங்கள்.",
    generic: "உள்நுழைவு முடியவில்லை. மீண்டும் முயலுங்கள்.",
  },
};

export const LOGIN: Record<Lang, LoginDict> = { en, hi, hinglish, mr, ta };

/** Maps a Firebase Auth error code to a message key. Cancelling is not an error to alarm the user about. */
export function loginErrorKey(e: unknown): keyof LoginDict["err"] {
  const code = (e as { code?: string })?.code ?? "";
  if (code === "auth/popup-closed-by-user" || code === "auth/cancelled-popup-request" || code === "auth/user-cancelled") return "cancelled";
  if (code === "auth/popup-blocked") return "blocked";
  if (code === "auth/network-request-failed") return "network";
  if (code === "auth/unauthorized-domain") return "domain";
  return "generic";
}
