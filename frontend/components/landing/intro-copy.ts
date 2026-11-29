import type { Lang } from "@/lib/i18n";

export const HERO_TRANSITION: Record<Lang, string> = {
  en: "Voice billing ✦ Khata ✦ Inventory ✦ Offline-first",
  hi: "बोलकर बिलिंग ✦ खाता ✦ स्टॉक ✦ ऑफ़लाइन",
  hinglish: "Bolkar billing ✦ Khata ✦ Stock ✦ Offline",
  mr: "बोलून बिलिंग ✦ खाते ✦ साठा ✦ ऑफलाइन",
  ta: "குரல் பில்லிங் ✦ கணக்கு ✦ சரக்கு ✦ ஆஃப்லைன்",
};

type Feature = { title: [string, string]; description: string };
type IntroCopy = {
  headline: [string, string, string];
  summary: string;
  actions: [string, string];
  about: [string, string, string, string];
  stats: [[string, string], [string, string], [string, string]];
  features: [string, string, string, string, string];
  cards: [Feature, Feature, Feature, Feature];
};

export const INTRO: Record<Lang, IntroCopy> = {
  en: {
    headline: ["Smarter Business Flow,", "Powered", "by Voice."],
    summary: "The offline-first, on-device AI assistant for billing, inventory & Khata. Sync when you’re online.",
    actions: ["Try live demo", "Get Android app"],
    about: [
      "About Vyapar Flow",
      "Vyapar Flow",
      "helps Indian shopkeepers spend less time on manual bookkeeping and keep track of",
      "Khata, stock, and billing with on-device voice AI.",
    ],
    stats: [["5 languages", "Speak naturally"], ["On-device", "Voice processing on Android"], ["One catalog", "Sync when you’re online"]],
    features: ["Core Features", "Powerful Tools", "for Speed and", "Growth", "Voice, billing, and inventory tools for the shop counter, built to work even when the internet drops."],
    cards: [
      { title: ["Voice-First", "Khata & Billing"], description: "Speak in Hindi, Hinglish, or English to draft bills and update ledgers." },
      { title: ["GST Billing", "& Analytics"], description: "Preview CGST and SGST splits, export invoice PDFs, and review sales." },
      { title: ["Inventory &", "Bill Scanner"], description: "Scan supplier bills or update stock by voice. See which items are running low." },
      { title: ["Offline", "On-Device AI"], description: "Process voice on Android without internet and sync supported records when online." },
    ],
  },
  hi: {
    headline: ["दुकान का काम आसान,", "सिर्फ़", "बोलकर।"],
    summary: "बिल, स्टॉक और खाते के लिए ऑफ़लाइन वॉइस AI। इंटरनेट आने पर रिकॉर्ड सिंक करें।",
    actions: ["लाइव डेमो आज़माएँ", "Android ऐप लें"],
    about: ["Vyapar Flow के बारे में", "Vyapar Flow", "भारतीय दुकानदारों का लिखने-पढ़ने का काम कम करता है और दुकान का हाल दिखाता है।", "ऑफ़लाइन वॉइस AI से खाता, GST और स्टॉक संभालें।"],
    stats: [["हिंदी + हिंग्लिश", "ऑफ़लाइन वॉइस भाषाएँ"], ["ऑफ़लाइन-फ़र्स्ट", "फ़ोन पर Cactus AI"], ["लोकल AI", "फ़ोन पर आवाज़ की प्रोसेसिंग"]],
    features: ["मुख्य सुविधाएँ", "दमदार टूल", "तेज़ काम और", "तरक्की के लिए", "भारतीय दुकानदारों के लिए तेज़ वॉइस एंट्री और ऑफ़लाइन काम।"],
    cards: [
      { title: ["बोलकर", "खाता और बिलिंग"], description: "हिंदी, हिंग्लिश या अंग्रेज़ी में बोलकर बिल का ड्राफ़्ट बनाएँ और खाता अपडेट करें।" },
      { title: ["GST बिलिंग", "और रिपोर्ट"], description: "CGST और SGST का ब्योरा देखें, बिल की PDF निकालें और बिक्री जाँचें।" },
      { title: ["स्टॉक और", "बिल स्कैनर"], description: "सप्लायर के बिल स्कैन करें या बोलकर स्टॉक अपडेट करें। कम स्टॉक वाले आइटम देखें।" },
      { title: ["ऑफ़लाइन", "फ़ोन पर AI"], description: "बिना इंटरनेट Android पर आवाज़ प्रोसेस करें और ऑनलाइन होने पर उपलब्ध रिकॉर्ड सिंक करें।" },
    ],
  },
  hinglish: {
    headline: ["Dukaan ka kaam aasaan,", "Bas", "bolkar."],
    summary: "Billing, stock aur khata ke liye offline voice AI. Online hone par records sync karein.",
    actions: ["Live Demo Try Karein", "Android App Lein"],
    about: ["About Vyapar Flow", "Vyapar Flow", "Indian shopkeepers ka bookkeeping ka kaam kam karta hai aur dukaan ka haal dikhata hai.", "Offline voice AI se khata, GST aur stock sambhalein."],
    stats: [["Hindi + Hinglish", "Offline Voice Languages"], ["Offline-First", "Phone par Cactus AI"], ["Local AI", "Phone par Voice Processing"]],
    features: ["Core Features", "Powerful Tools", "Tez kaam aur", "growth ke liye", "Indian shopkeepers ke liye tez voice entry aur offline kaam."],
    cards: [
      { title: ["Bolkar", "Khata aur Billing"], description: "Hindi, Hinglish ya English mein bolkar bill draft banayein aur khata update karein." },
      { title: ["GST Billing", "aur Reports"], description: "CGST aur SGST ka breakdown dekhein, bill PDF export karein aur sales review karein." },
      { title: ["Stock aur", "Bill Scanner"], description: "Supplier bills scan karein ya bolkar stock update karein. Low-stock items dekhein." },
      { title: ["Offline", "On-Device AI"], description: "Android par bina internet voice process karein aur online hone par supported records sync karein." },
    ],
  },
  mr: {
    headline: ["दुकानाचे काम सोपे,", "फक्त", "बोलून."],
    summary: "बिल, साठा आणि खात्यासाठी ऑफलाइन वॉइस AI. इंटरनेट आल्यावर नोंदी सिंक करा.",
    actions: ["लाइव्ह डेमो पाहा", "Android अॅप मिळवा"],
    about: ["Vyapar Flow बद्दल", "Vyapar Flow", "भारतीय दुकानदारांचे हिशेब लिहिण्याचे काम कमी करते आणि दुकानाची स्थिती दाखवते.", "ऑफलाइन वॉइस AI ने खाते, GST आणि साठा सांभाळा."],
    stats: [["हिंदी + हिंग्लिश", "ऑफलाइन वॉइस भाषा"], ["ऑफलाइन-फर्स्ट", "फोनवरील Cactus AI"], ["लोकल AI", "फोनवर आवाजाची प्रक्रिया"]],
    features: ["मुख्य सुविधा", "सक्षम साधने", "वेग आणि", "वाढीसाठी", "भारतीय दुकानदारांसाठी जलद वॉइस नोंदी आणि ऑफलाइन काम."],
    cards: [
      { title: ["बोलून", "खाते आणि बिलिंग"], description: "हिंदी, हिंग्लिश किंवा इंग्रजीत बोलून बिलाचा मसुदा तयार करा आणि खाते अपडेट करा." },
      { title: ["GST बिलिंग", "आणि अहवाल"], description: "CGST आणि SGST तपशील पाहा, बिल PDF निर्यात करा आणि विक्री तपासा." },
      { title: ["साठा आणि", "बिल स्कॅनर"], description: "पुरवठादारांची बिले स्कॅन करा किंवा बोलून साठा अपडेट करा. कमी साठा असलेले पदार्थ पाहा." },
      { title: ["ऑफलाइन", "फोनवरील AI"], description: "इंटरनेटशिवाय Android वर आवाज प्रक्रिया करा आणि ऑनलाइन झाल्यावर समर्थित नोंदी सिंक करा." },
    ],
  },
  ta: {
    headline: ["கடை வேலை எளிதாகும்,", "பேசினாலே", "போதும்."],
    summary: "பில், சரக்கு மற்றும் கணக்குக்கான ஆஃப்லைன் குரல் AI. இணையம் கிடைக்கும்போது பதிவுகளை ஒத்திசைக்கவும்.",
    actions: ["செயல்விளக்கம்", "Android செயலி"],
    about: ["Vyapar Flow பற்றி", "Vyapar Flow", "இந்தியக் கடைக்காரர்களுக்குக் கணக்கு எழுதும் நேரத்தைக் குறைத்து, கடையின் நிலையைத் தெரிந்துகொள்ள உதவுகிறது.", "ஆஃப்லைன் குரல் AI மூலம் கணக்கு, GST மற்றும் சரக்கை நிர்வகிக்கவும்."],
    stats: [["இந்தி + ஹிங்லிஷ்", "ஆஃப்லைன் குரல் மொழிகள்"], ["ஆஃப்லைன் வசதி", "சாதனத்தில் Cactus AI"], ["உள்ளூர் AI", "சாதனத்திலேயே குரல் செயலாக்கம்"]],
    features: ["முக்கிய அம்சங்கள்", "பயனுள்ள கருவிகள்", "வேகத்திற்கும்", "வளர்ச்சிக்கும்", "இந்தியக் கடைக்காரர்களுக்கு விரைவான குரல் பதிவு மற்றும் ஆஃப்லைன் வசதி."],
    cards: [
      { title: ["குரல் வழி", "கணக்கு மற்றும் பில்"], description: "இந்தி, ஹிங்லிஷ் அல்லது ஆங்கிலத்தில் பேசி பில் வரைவு உருவாக்கி, கணக்கைப் புதுப்பிக்கவும்." },
      { title: ["GST பில்", "மற்றும் அறிக்கைகள்"], description: "CGST, SGST விவரங்களைப் பார்த்து, பில் PDF ஐ ஏற்றுமதி செய்து விற்பனையைச் சரிபார்க்கவும்." },
      { title: ["சரக்கு மற்றும்", "பில் ஸ்கேனர்"], description: "விநியோகஸ்தர் பில்களை ஸ்கேன் செய்யவும் அல்லது குரலால் சரக்கைப் புதுப்பிக்கவும். குறைந்த சரக்கைப் பார்க்கவும்." },
      { title: ["ஆஃப்லைன்", "சாதனத்தில் AI"], description: "இணையம் இல்லாமல் Android இல் குரலைச் செயலாக்கவும். இணையம் கிடைக்கும்போது ஆதரிக்கப்படும் பதிவுகளை ஒத்திசைக்கவும்." },
    ],
  },
};
