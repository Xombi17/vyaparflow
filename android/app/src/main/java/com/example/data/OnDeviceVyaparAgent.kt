package com.example.data

import com.example.util.GstInvoicePdfGenerator
import com.example.voice.VyaparSemanticNormalizer
import java.util.Locale

/**
 * Ultra-fast On-Device Bharat Edge AI Engine (<20ms latency, 100% offline & private).
 *
 * Sits directly between Android SpeechRecognizer/TTS and Cloud Gemini:
 *  - Executes multilingual (Hindi/Hinglish, Marathi, Tamil, English) voice-to-action intents locally.
 *  - Runs Jarvis-style multi-turn conversational slot-filling (e.g. adding products step-by-step)
 *    with automatic confirmation prompts ("Say Yes / Haan to confirm").
 *  - Performs automatic Indian GST HSN/slab classification and live local store CFO analytics
 *    with zero data leaving the phone.
 */
class OnDeviceVyaparAgent {

    data class EdgeTurnOutcome(
        val handled: Boolean,
        val result: VoiceCommandResult? = null,
        val updatedPhase: JarvisPhase = JarvisPhase.IDLE,
        val updatedDraft: JarvisPendingDraft? = null,
        val confirmationSummary: String? = null,
        val executeDraftNow: Boolean = false
    )

    private data class HsnRule(
        val keywords: List<String>,
        val category: String,
        val hsn: String,
        val gstLowPrice: Int,
        val gstHighPrice: Int = gstLowPrice,
        val priceThreshold: Double = 1000.0,
        val defaultUnit: String = "piece"
    )

    private val hsnRules = listOf(
        HsnRule(listOf("kurta", "kurti", "shirt", "tshirt", "t-shirt", "top", "dress", "lehenga", "suit", "salwar", "apparel", "kapda"), "Handloom & Apparel", "6205", 5, 12, 1000.0, "piece"),
        HsnRule(listOf("saree", "sari", "paithani", "banarasi", "silk", "dupatta", "shawl", "stole", "handloom"), "Handloom & Apparel", "5007", 5, 5, 1000.0, "piece"),
        HsnRule(listOf("bedsheet", "curtain", "pillow", "towel", "quilt", "blanket", "chadar"), "Home & Kitchen", "6304", 5, 12, 1000.0, "set"),
        HsnRule(listOf("diya", "brass", "idol", "murti", "lamp", "decor", "handicraft", "pot", "terracotta", "kulhad", "clay", "statue"), "Handicrafts & Decor", "8306", 12, 12, 1000.0, "set"),
        HsnRule(listOf("chappal", "sandal", "shoe", "kolhapuri", "footwear", "slipper", "juti", "mojari"), "Footwear & Leather", "6403", 12, 18, 1000.0, "pair"),
        HsnRule(listOf("bag", "tote", "jute", "purse", "wallet", "backpack", "handbag"), "Footwear & Leather", "4202", 18, 18, 1000.0, "piece"),
        HsnRule(listOf("saffron", "kesar", "masala", "spice", "haldi", "turmeric", "chilli", "mirchi", "jeera", "cardamom", "elaichi", "pepper", "tea", "chai", "coffee"), "Spices & Organic", "0910", 5, 5, 1000.0, "pack"),
        HsnRule(listOf("oil", "tel", "ghee", "rice", "chawal", "atta", "flour", "dal", "sugar", "honey", "shahad", "kirana", "grocery", "soap", "detergent"), "Kirana & Groceries", "1508", 5, 5, 1000.0, "bottle"),
        HsnRule(listOf("charger", "cable", "earphone", "earbud", "phone", "mobile", "powerbank", "adapter", "speaker", "watch", "bulb", "led", "electronics"), "Electronics & Utility", "8504", 18, 18, 1000.0, "piece"),
        HsnRule(listOf("bangle", "necklace", "earring", "jewellery", "jewelry", "ring", "bracelet", "chain", "anklet"), "Jewellery & Accessories", "7117", 12, 12, 1000.0, "set")
    )

    private val affirmativeWords = setOf(
        "yes", "yeah", "yep", "yup", "ok", "okay", "sure", "confirm", "confirmed", "approve",
        "proceed", "do it", "go ahead", "publish", "save", "done", "correct", "right", "alright",
        "haan", "han", "ha", "hanji", "haanji", "ji", "theek", "thik", "theek hai", "thik hai",
        "kar do", "kardo", "karo", "pakka", "bilkul", "sahi", "sahi hai", "chalo", "daal do",
        "ho", "hoy", "kara", "barobar", "thik aahe", "chale",
        "aama", "ama", "seri", "sari", "pannunga", "pannu", "ok pannunga"
    )

    private val negativeWords = setOf(
        "no", "nope", "nah", "cancel", "stop", "abort", "nevermind", "never mind", "discard",
        "dont", "don't", "exit", "quit", "back",
        "nahi", "nahin", "na", "mat", "mat karo", "ruko", "cancel karo", "band karo", "chhodo",
        "nako", "nahi kara", "thamba",
        "illa", "illai", "vendam", "venda", "niruthu"
    )

    private val spokenWordNumbers = mapOf(
        "ek" to 1, "one" to 1, "onnu" to 1,
        "do" to 2, "two" to 2, "don" to 2, "rendu" to 2,
        "teen" to 3, "three" to 3, "moonu" to 3,
        "char" to 4, "chaar" to 4, "four" to 4, "naalu" to 4,
        "panch" to 5, "paanch" to 5, "five" to 5, "anju" to 5,
        "chhe" to 6, "che" to 6, "six" to 6, "saha" to 6, "aaru" to 6,
        "saat" to 7, "sat" to 7, "seven" to 7, "ezhu" to 7,
        "aath" to 8, "ath" to 8, "eight" to 8, "ettu" to 8,
        "nau" to 9, "nine" to 9, "ombadhu" to 9,
        "das" to 10, "ten" to 10, "daha" to 10, "pathu" to 10,
        "gyarah" to 11, "gyara" to 11, "eleven" to 11,
        "barah" to 12, "bara" to 12, "twelve" to 12,
        "terah" to 13, "tera" to 13, "thirteen" to 13,
        "chaudah" to 14, "chauda" to 14, "fourteen" to 14,
        "pandra" to 15, "pandrah" to 15, "fifteen" to 15,
        "solah" to 16, "sola" to 16, "sixteen" to 16,
        "satrah" to 17, "satra" to 17, "seventeen" to 17,
        "atharah" to 18, "athara" to 18, "eighteen" to 18,
        "unnis" to 19, "unees" to 19, "nineteen" to 19,
        "bees" to 20, "bis" to 20, "twenty" to 20, "vees" to 20,
        "pachis" to 25, "pachees" to 25,
        "tees" to 30, "tis" to 30, "thirty" to 30,
        "paitis" to 35, "paintis" to 35,
        "chalis" to 40, "chalees" to 40, "forty" to 40,
        "paitalis" to 45, "paintalis" to 45,
        "pachas" to 50, "pachaas" to 50, "fifty" to 50,
        "saath" to 60, "sath" to 60, "sixty" to 60,
        "sattar" to 70, "seventy" to 70,
        "assi" to 80, "assee" to 80, "eighty" to 80,
        "nabbe" to 90, "ninety" to 90,
        "sau" to 100, "hundred" to 100, "shambhar" to 100, "nooru" to 100,
        "hazaar" to 1000, "hazar" to 1000, "thousand" to 1000, "aayiram" to 1000
    )

    private val doVerbPrefixes = setOf("kar", "likh", "daal", "dal", "bhej", "bata", "rakh", "de", "bana", "banao", "set", "update")

    private val currencyAnchors = setOf("rupaye", "rupees", "rupee", "rupaya", "rs", "roobai", "inr", "each", "apiece")
    private val pricePrefixes = setOf("price", "daam", "dam", "kimmat", "keemat", "vilai", "rate", "at", "for", "rs", "inr")
    private val stockUnitAnchors = setOf(
        "piece", "pieces", "pcs", "pc", "unit", "units", "set", "sets", "pair", "pairs",
        "bottle", "bottles", "box", "boxes", "kg", "kilo", "pack", "packs", "nag", "pic", "pics", "stock"
    )
    private val stockPrefixes = setOf("stock", "qty", "quantity", "add", "increase", "badha", "set", "list", "create")

    private val vernacularDevanagariMap = mapOf(
        "lal" to "लाल", "red" to "लाल",
        "hara" to "हरा", "green" to "हरा",
        "neela" to "नीला", "nila" to "नीला", "blue" to "नीला",
        "peela" to "पीला", "pila" to "पीला", "yellow" to "पीला",
        "safed" to "सफेद", "white" to "सफेद",
        "kala" to "काला", "black" to "काला",
        "sambalpuri" to "संबलपुरी",
        "banarasi" to "बनारसी",
        "paithani" to "पैठणी",
        "jaipuri" to "जयपुरी",
        "kolhapuri" to "कोल्हापुरी",
        "saree" to "साड़ी", "sari" to "साड़ी",
        "kurta" to "कुर्ता", "kurtas" to "कुर्ता", "kurti" to "कुर्ती",
        "cotton" to "कॉटन", "silk" to "सिल्क", "pure" to "शुद्ध", "handloom" to "हैंडलूम",
        "dupatta" to "दुपट्टा", "shawl" to "शॉल", "bedsheet" to "बेडशीट",
        "chappal" to "चप्पल", "brass" to "पीतल", "diya" to "दिया", "set" to "सेट"
    )

    private val wakePrefixRegex = Regex(
        pattern = "^(?i)(?:(?:hey|he|hi|hello|ok|okay|namaste|namaskar|vanakkam)\\s+(?:vyapar\\s*flow|vyaparflow|vyapar|vyapaar|viapar|byapar|wyapar|vapor|vaper)|हे\\s*(?:व्यापार|व्यापर)|ओके\\s*(?:व्यापार|व्यापर))[,.:\\-\\s]*"
    )

    private val spokenQr = Regex("""(?i)\bq[\s.]+r\b\.?|(?<![\p{L}\p{M}])क्यू\s+आर(?![\p{L}\p{M}])""")
    private val creditParty = Regex(
        """^([\p{L}\p{M}]+(?:\s+[\p{L}\p{M}]+){0,4}?)\s+(?:(?:ke\s+naam|के\s+नाम)\s+)?(?:का|की|के|ka|ki|ke)\s+udha+r\b""",
        RegexOption.IGNORE_CASE
    )
    private val creditAmountPrefix = Regex("""(?i)^\s*(?:₹?\s*\d[\d,.]*\s*(?:rs\.?|inr|rupees?|rupaye|rupaya)?|.*?\b(?:rs\.?|inr|rupees?|rupaye|rupaya))\s+(?:(?:ka|ki|ke|का|की|के)\s+)?""")
    private val creditAddVerb = Regex("""\b(?:add|likh|likho|dal|dalo|daal|daalo|chadao|record|give|log|enter)\b""")
    private val creditName = Regex("""[\p{L}\p{M}]+(?:[ '’-][\p{L}\p{M}]+){0,4}""")
    private val unclearCreditNames = setOf("din mei", "din mein", "दिन में")

    private val hindiSpeechWords = mapOf(
        "जोड़ो" to "add", "जोड़ें" to "add", "डालो" to "add", "एड" to "add",
        "उधार" to "udhaar", "उधारी" to "udhaar",
        "बेचा" to "becha", "बेची" to "bechi", "बिक्री" to "sale", "सेल" to "sale",
        "प्रोडक्ट" to "product", "कैटलॉग" to "catalog", "खोलो" to "kholo",
        "क्यूआर" to "qr", "कोड" to "code",
        "दाम" to "daam", "कीमत" to "keemat", "स्टॉक" to "stock",
        "रुपये" to "rupaye", "रुपए" to "rupaye", "रुपया" to "rupaya",
        "पीस" to "piece", "नग" to "piece", "एट" to "at", "रीच" to "each", "ईच" to "each",
        "कॉटन" to "cotton", "कुर्तस" to "kurta", "कुर्ता" to "kurta", "कुर्ते" to "kurta",
        "एक" to "ek", "दो" to "two", "तीन" to "teen", "चार" to "chaar",
        "पाँच" to "paanch", "पांच" to "paanch", "छह" to "chhe", "सात" to "saat",
        "आठ" to "aath", "नौ" to "nau", "दस" to "das", "पंद्रह" to "pandrah",
        "बीस" to "bees", "पच्चीस" to "pachis", "तीस" to "tees", "चालीस" to "chalis",
        "पचास" to "pachas", "सत्तर" to "sattar", "अस्सी" to "assi",
        "नब्बे" to "nabbe", "सौ" to "sau", "हजार" to "hazaar", "हज़ार" to "hazaar"
    )
    private val hindiSpeechPattern = Regex(
        "(?<![\\p{L}\\p{M}])(?:${hindiSpeechWords.keys.joinToString("|")})(?![\\p{L}\\p{M}])|[०-९]"
    )

    fun processTurn(
        transcript: String,
        dialect: VoiceDialect,
        currentState: JarvisConversationState,
        products: List<Product>,
        orders: List<Order>,
        ledger: List<LedgerEntry>
    ): EdgeTurnOutcome {
        val startedNs = System.nanoTime()
        val originalTrimmed = transcript.trim()
        val hasWakePrefix = wakePrefixRegex.containsMatchIn(originalTrimmed)
        val withoutWake = if (hasWakePrefix) originalTrimmed.replaceFirst(wakePrefixRegex, "").trim() else originalTrimmed
        val normalized = VyaparSemanticNormalizer.normalizeTranscript(withoutWake)
        val raw = hindiSpeechPattern.replace(normalized) { match ->
            hindiSpeechWords[match.value] ?: (match.value.single() - '०').toString()
        }

        // Standalone "Hey Vyapar" -> greet crisply and immediately open mic for their command!
        if (hasWakePrefix && raw.isBlank()) {
            val ms = elapsedMs(startedNs)
            val reply = localized(
                dialect = dialect,
                hi = "Ji, main sun raha hoon! Boliye kya kaam karna hai?",
                mr = "Ho, mi aiktoy! Sanga kay madat karu?",
                ta = "Sollungal, naan ketkiren! Enna seiya vendum?",
                en = "Yes, I'm listening! What can I do for your shop?"
            )
            return EdgeTurnOutcome(
                handled = true,
                updatedPhase = currentState.phase,
                updatedDraft = currentState.pendingDraft,
                confirmationSummary = currentState.confirmationSummary,
                result = VoiceCommandResult(
                    actionType = VoiceActionType.ASK_FOLLOWUP,
                    spokenReply = reply,
                    summaryTitle = "Hey Vyapar Awake",
                    summaryDetail = "Listening for your next store command…",
                    engineBadge = "ON-DEVICE",
                    latencyMs = ms,
                    shouldAutoListen = true
                )
            )
        }

        val lower = spokenQr.replace(raw.lowercase(Locale.US), "qr").let {
            if (udhaarAmountQuestion.containsMatchIn(it)) misheardUdhaar.replace(it, "udhaar") else it
        }

        // 1. Always allow instant cancellation during an active multi-turn session
        if (currentState.isActive && isNegative(withoutWake.lowercase(Locale.US))) {
            val ms = elapsedMs(startedNs)
            val reply = localized(
                dialect = dialect,
                hi = "Theek hai, maine ye action cancel kar diya hai. Aur kya madad karun?",
                mr = "Thik aahe, hi kriya radd keli aahe. Ajun kay madat karu?",
                ta = "Seri, indha seyalai rathu seidhu vitten. Veru enna udhavi vendum?",
                en = "Alright, cancelled that action. What else can I help you with?"
            )
            return EdgeTurnOutcome(
                handled = true,
                updatedPhase = JarvisPhase.IDLE,
                updatedDraft = null,
                result = VoiceCommandResult(
                    actionType = VoiceActionType.CANCELLED,
                    spokenReply = reply,
                    summaryTitle = "Action Cancelled",
                    summaryDetail = "Cancelled pending voice task safely.",
                    engineBadge = "ON-DEVICE",
                    latencyMs = ms
                )
            )
        }

        val pending = currentState.pendingDraft
        if ((pending?.targetAction == VoiceActionType.ADD_PRODUCT || pending?.targetAction == VoiceActionType.UPDATE_STOCK) &&
            creditAddVerb.containsMatchIn(lower) && isAddUdhaarIntent(lower)) {
            return buildNextSlotOrConfirm(extractUdhaarDraft(raw, lower), dialect, startedNs)
        }

        // 2. If awaiting confirmation -> check Yes/Haan/Confirm OR allow inline edits!
        if (currentState.phase == JarvisPhase.AWAITING_CONFIRMATION && currentState.pendingDraft != null) {
            if (isAffirmative(withoutWake.lowercase(Locale.US))) {
                val ms = elapsedMs(startedNs)
                val draft = currentState.pendingDraft
                return EdgeTurnOutcome(
                    handled = true,
                    updatedPhase = JarvisPhase.IDLE,
                    updatedDraft = draft,
                    executeDraftNow = true,
                    result = buildReadyExecutionResult(draft, dialect, ms)
                )
            }
            // Allow user to correct a field mid-confirmation (e.g. "price 950 kar do" or "stock 30")
            val draft = currentState.pendingDraft
            val updated = if (draft.targetAction == VoiceActionType.OPEN_UPI_QR) {
                if (isQrCodeIntent(lower)) return reviewQr(raw, lower, currentState.recentUdhaarParty, draft, dialect, ledger, startedNs)
                readQrAmount(lower)?.let { draft.copy(amountInr = it) } ?: draft
            } else applyCorrectionToDraft(draft, raw, lower)
            if (updated != draft) {
                return buildNextSlotOrConfirm(updated, dialect, startedNs)
            }
            // Otherwise politely remind to confirm or cancel
            val ms = elapsedMs(startedNs)
            val prompt = localized(
                dialect = dialect,
                hi = "Confirm karne ke liye 'Haan' bolein, ya 'Nahi' bolkar cancel karein.",
                mr = "Confirm karnyasathi 'Ho' mhana, kinva radd karnyasathi 'Nako' mhana.",
                ta = "Urudhi seiya 'Aama' sollungal, alladhu rathu seiya 'Vendam' sollungal.",
                en = "Say 'Yes' to confirm and execute, or 'No' to cancel."
            )
            return EdgeTurnOutcome(
                handled = true,
                updatedPhase = JarvisPhase.AWAITING_CONFIRMATION,
                updatedDraft = currentState.pendingDraft,
                confirmationSummary = currentState.confirmationSummary,
                result = VoiceCommandResult(
                    actionType = VoiceActionType.AWAIT_CONFIRMATION,
                    spokenReply = prompt,
                    summaryTitle = "Awaiting Confirmation",
                    summaryDetail = currentState.confirmationSummary.orEmpty(),
                    engineBadge = "ON-DEVICE",
                    latencyMs = ms,
                    shouldAutoListen = true
                )
            )
        }

        val qrDraft = currentState.pendingDraft?.takeIf { it.targetAction == VoiceActionType.OPEN_UPI_QR }
        if (qrDraft != null && currentState.phase == JarvisPhase.AWAITING_INFO && isPaymentStatusQuestion(withoutWake)) {
            val amount = extractPriceInr(lower)?.takeIf { it > 0 }
            return answerPaymentStatus(withoutWake, amount, dialect, ledger, startedNs).copy(
                updatedPhase = currentState.phase, updatedDraft = qrDraft, confirmationSummary = currentState.confirmationSummary
            )
        }
        if (isQrCodeIntent(lower) || (currentState.phase == JarvisPhase.AWAITING_INFO && qrDraft != null)) {
            return reviewQr(raw, lower, currentState.recentUdhaarParty, qrDraft, dialect, ledger, startedNs)
        }

        // Direct Payment Status Question (e.g., "has Sharma ji paid my udhar back or not?")
        if (isPaymentStatusQuestion(withoutWake)) {
            val amount = extractPriceInr(lower)?.takeIf { it > 0 }
            return answerPaymentStatus(withoutWake, amount, dialect, ledger, startedNs)
        }

        if (isUdhaarStatusQuery(lower)) {
            val accounts = udhaarAccounts(ledger)
            val explicit = namedUdhaarBalance.find(lower)?.groupValues?.get(1)
                ?: englishUdhaarBalance.find(lower)?.groupValues?.get(1)
            if (explicit != null) {
                val party = resolveUdhaarParty(explicit.trim(), accounts.keys)
                return answerPaymentStatus(explicit.trim(), null, dialect, ledger, startedNs, scopedParty = party.orEmpty())
            }
            val question = " ${partyWords(withoutWake)} "
            if (accounts.keys.any { name -> partyWords(name).let { it.isNotBlank() && question.contains(" $it ") } }) {
                return answerPaymentStatus(withoutWake, null, dialect, ledger, startedNs)
            }
            return answerLocalBusinessQuery(lower, dialect, products, orders, ledger, startedNs)
        }

        if (pending == null && isAddUdhaarIntent(lower)) {
            return buildNextSlotOrConfirm(extractUdhaarDraft(raw, lower), dialect, startedNs)
        }

        // 3. If awaiting a follow-up slot -> fill the requested slot & advance!
        if (currentState.phase == JarvisPhase.AWAITING_INFO && pending != null) {
            val filled = fillMissingSlot(pending, raw, lower, products, ledger)
            return buildNextSlotOrConfirm(filled, dialect, startedNs)
        }

        // 4. Fresh command classification on-device!

        // 4a. Navigation & Tool Launchers (Instant execution, no confirmation needed)
        detectDirectNavigationOrTool(raw, lower, dialect, ledger, startedNs)?.let { return it }

        // 4b. Open Photo + Vision Studio explicitly
        if (containsAny(lower, listOf("photo se", "camera se", "open studio", "catalog studio", "scan product", "photo catalog", "photo khich"))) {
            val ms = elapsedMs(startedNs)
            val reply = localized(
                dialect,
                hi = "Voice aur Vision Catalog Studio khol raha hoon. Product ki photo lein ya detail bolein.",
                mr = "Voice aani Vision Catalog Studio ughadat aahe.",
                ta = "Voice matrum Vision Catalog Studio thiraikiren.",
                en = "Opening Voice and Vision Catalog Studio so you can snap a photo."
            )
            return EdgeTurnOutcome(
                handled = true,
                updatedPhase = JarvisPhase.IDLE,
                result = VoiceCommandResult(
                    actionType = VoiceActionType.CATALOG_INTENT,
                    spokenReply = reply,
                    summaryTitle = "Opened Photo Catalog Studio",
                    summaryDetail = "Ready for camera photo + voice SKU extraction.",
                    engineBadge = "ON-DEVICE",
                    latencyMs = ms,
                    targetTabIndex = 1
                )
            )
        }

        // 4c. Add Product to Catalog (Full Jarvis Multi-Turn & Vernacular/Hinglish single-shot!)
        if (isAddProductIntent(lower)) {
            val draft = extractProductDraftFromUtterance(raw, lower, dialect)
            return buildNextSlotOrConfirm(draft, dialect, startedNs)
        }

        // 4d. Update Stock for an existing product
        if (isUpdateStockIntent(lower)) {
            val draft = extractStockUpdateDraft(raw, lower, products)
            return buildNextSlotOrConfirm(draft, dialect, startedNs)
        }

        // 4e. Settle / Clear Udhaar
        if (isSettleUdhaarIntent(lower)) {
            val draft = extractSettleUdhaarDraft(raw, lower, ledger)
            if (draft != null) {
                return buildNextSlotOrConfirm(draft, dialect, startedNs)
            } else {
                val ms = elapsedMs(startedNs)
                val reply = localized(
                    dialect,
                    hi = "Abhi koi pending udhaar baaki nahi hai. Sabhi khate clear hain!",
                    mr = "Sadhyachi kontihi udhaar baki nahi. Sarva khate clear aahet!",
                    ta = "Ippodhu endha kadan baakiyum illai. Ellam clear aagivittadhu!",
                    en = "You have no pending Udhaar entries left. All accounts are settled!"
                )
                return EdgeTurnOutcome(
                    handled = true,
                    result = VoiceCommandResult(
                        actionType = VoiceActionType.BUSINESS_QUERY,
                        spokenReply = reply,
                        summaryTitle = "All Udhaar Clear",
                        summaryDetail = "Zero pending Udhaar entries in Khata.",
                        engineBadge = "ON-DEVICE",
                        latencyMs = ms
                    )
                )
            }
        }

        // 4f. Add Sale
        if (isAddSaleIntent(lower)) {
            val draft = extractSaleDraft(raw, lower, products)
            return buildNextSlotOrConfirm(draft, dialect, startedNs)
        }

        // 4h. Add Expense / Purchase
        if (isAddExpenseIntent(lower)) {
            val draft = extractExpenseDraft(raw, lower)
            return buildNextSlotOrConfirm(draft, dialect, startedNs)
        }

        // 4i. Confirm Courier Pickup / Advance Order
        if (isPickupOrOrderActionIntent(lower)) {
            val isAdvance = containsAny(lower, listOf("dispatch", "dispatched", "deliver", "delivered", "bhej diya"))
            if (isAdvance) {
                val activeOrder = orders.firstOrNull { it.status == "PICKUP_SCHEDULED" || it.status == "DISPATCHED" || it.status == "NEW" }
                if (activeOrder != null) {
                    val nextStatus = if (containsAny(lower, listOf("deliver", "delivered")) || activeOrder.status == "DISPATCHED") "DELIVERED" else "DISPATCHED"
                    val draft = JarvisPendingDraft(
                        targetAction = VoiceActionType.ADVANCE_ORDER,
                        matchedOrderId = activeOrder.id,
                        productName = activeOrder.productName,
                        partyName = activeOrder.buyerName,
                        description = nextStatus
                    )
                    return buildNextSlotOrConfirm(draft, dialect, startedNs)
                }
            } else {
                val pendingOrder = orders.firstOrNull { it.status == "NEW" }
                if (pendingOrder != null) {
                    val slot = extractPickupSlot(lower)
                    val courier = if (lower.contains("delhivery")) "Delhivery Surface"
                    else if (lower.contains("bluedart")) "BlueDart Air"
                    else "Shiprocket Express"
                    val draft = JarvisPendingDraft(
                        targetAction = VoiceActionType.CONFIRM_PICKUP,
                        matchedOrderId = pendingOrder.id,
                        productName = pendingOrder.productName,
                        partyName = "${pendingOrder.buyerName} (${pendingOrder.buyerCity})",
                        amountInr = pendingOrder.totalAmountInr,
                        pickupSlot = slot,
                        courierPartner = courier
                    )
                    return buildNextSlotOrConfirm(draft, dialect, startedNs)
                } else {
                    val ms = elapsedMs(startedNs)
                    val reply = localized(
                        dialect,
                        hi = "Abhi pickup ke liye koi naya order pending nahi hai.",
                        mr = "Sadhya pickup sathi kontahi navin order pending nahi.",
                        ta = "Pickup book seiya pudhiya order edhuvum illai.",
                        en = "There are no new pending orders awaiting courier pickup right now."
                    )
                    return EdgeTurnOutcome(
                        handled = true,
                        result = VoiceCommandResult(
                            actionType = VoiceActionType.BUSINESS_QUERY,
                            spokenReply = reply,
                            summaryTitle = "No Pending Pickups",
                            summaryDetail = "All current orders already have pickup or delivery status.",
                            engineBadge = "ON-DEVICE",
                            latencyMs = ms
                        )
                    )
                }
            }
        }

        // 4j. Instant Conversational Help, Architecture ("how is this working?"), Feature Q&A & Greetings (<5ms on-device!)
        answerLocalHelpOrMetaQuery(lower, dialect, products, orders, ledger, startedNs)?.let { return it }

        // 4k. Live Store Business Intelligence Queries (Profit, Sales, Udhaar, Stock, Orders, GST, OCEN, Catalog)
        if (isBusinessQueryIntent(lower)) {
            return answerLocalBusinessQuery(lower, dialect, products, orders, ledger, startedNs)
        }

        return EdgeTurnOutcome(handled = false)
    }

    /**
     * Generates a complete GST-ready CatalogDraft 100% offline on-device (for Offline-Only mode or cloud failover).
     */
    fun generateOfflineCatalogDraft(
        transcript: String,
        dialect: VoiceDialect
    ): CatalogDraft {
        val raw = transcript.trim().ifBlank { "Handcrafted Store Item" }
        val lower = raw.lowercase(Locale.US)
        val price = extractPriceInr(lower) ?: 599.0
        val stock = extractStockQty(lower) ?: 10
        val rule = matchHsnRule(lower)
        val gst = if (price > rule.priceThreshold) rule.gstHighPrice else rule.gstLowPrice
        val cleanTitle = extractCleanProductTitle(raw)
        val variants = extractVariants(raw)
        val reply = localized(
            dialect,
            hi = "$cleanTitle taiyaar hai — daam ${price.toInt()} rupaye, stock $stock ${rule.defaultUnit}, HSN ${rule.hsn} (${gst}% GST). Publish kar sakte hain.",
            mr = "$cleanTitle tayar aahe — kimmat ${price.toInt()} rupaye, stock $stock ${rule.defaultUnit}, HSN ${rule.hsn} (${gst}% GST).",
            ta = "$cleanTitle thayaar — vilai ${price.toInt()} roobai, stock $stock ${rule.defaultUnit}, HSN ${rule.hsn} (${gst}% GST).",
            en = "$cleanTitle draft ready at ₹${price.toInt()}, stock $stock ${rule.defaultUnit}, HSN ${rule.hsn} at $gst% GST."
        )
        return CatalogDraft(
            nameEnglish = cleanTitle,
            nameRegional = cleanTitle,
            category = rule.category,
            priceInr = price,
            stockQty = stock,
            unit = rule.defaultUnit,
            variants = variants,
            hsnCode = rule.hsn,
            gstRatePercent = gst,
            seoDescriptionEn = "Quality $cleanTitle available now for ONDC and WhatsApp direct ordering with verified GST billing.",
            seoDescriptionRegional = "$cleanTitle — ONDC & WhatsApp direct order available.",
            photoQualityFeedback = "Generated instantly on-device (offline edge engine • zero server transfer).",
            spokenConfirmation = reply
        )
    }

    /**
     * Parses a supplier/wholesaler invoice text locally (<10ms offline fallback) to auto-restock SKUs & claim ITC.
     */
    fun parseOfflineSupplierBill(
        notes: String,
        dialect: VoiceDialect
    ): SupplierBillDraft {
        val raw = notes.trim()
        if (raw.isBlank()) {
            val defaultItems = listOf(
                SupplierBillLineItem("Jaipur Handblock Cotton Kurta", 12, 480.0, "6205", 5),
                SupplierBillLineItem("Brass Diya Set (Pack of 4)", 10, 360.0, "8306", 12)
            )
            val total = defaultItems.sumOf { it.lineTotalInr }
            val itc = defaultItems.sumOf { GstCalculator.splitInclusiveGst(it.lineTotalInr, it.gstRatePercent).second }
            return SupplierBillDraft(
                supplierName = "Jaipur Looms Wholesale Co.",
                invoiceNumber = "SUP-${(1000..9999).random()}",
                items = defaultItems,
                totalAmountInr = GstCalculator.round2(total),
                inputTaxCreditInr = GstCalculator.round2(itc),
                notes = "Parsed on-device (offline edge engine) • GST ITC auto-calculated"
            )
        }

        val lines = raw.split("\n", ";", ",").map { it.trim() }.filter { it.isNotBlank() }
        val items = mutableListOf<SupplierBillLineItem>()
        var supplier = "Wholesale Distributor"

        for (line in lines) {
            val lowerLine = line.lowercase(Locale.US)
            if (lowerLine.startsWith("supplier") || lowerLine.startsWith("from ")) {
                supplier = line.substringAfter(":").substringAfter("from ").trim().ifBlank { supplier }
                continue
            }
            val qty = extractStockQty(lowerLine) ?: Regex("(\\d+)\\s*x", RegexOption.IGNORE_CASE).find(lowerLine)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 10
            val price = extractPriceInr(lowerLine) ?: extractLargestNumber(lowerLine) ?: 450.0
            val unitCost = if (price > 2500.0 && qty > 1) GstCalculator.round2(price / qty) else price
            val rule = matchHsnRule(lowerLine)
            val gst = if (unitCost > rule.priceThreshold) rule.gstHighPrice else rule.gstLowPrice
            val title = extractCleanProductTitle(line).ifBlank { "Wholesale Stock Item" }
            items.add(
                SupplierBillLineItem(
                    name = title,
                    quantity = qty.coerceIn(1, 500),
                    unitCostInr = unitCost.coerceAtLeast(10.0),
                    hsnCode = rule.hsn,
                    gstRatePercent = gst
                )
            )
        }

        val finalItems = items.ifEmpty {
            listOf(SupplierBillLineItem("Wholesale Inventory Restock", 10, 450.0, "6205", 5))
        }
        val total = GstCalculator.round2(finalItems.sumOf { it.lineTotalInr })
        val itc = GstCalculator.round2(finalItems.sumOf { GstCalculator.splitInclusiveGst(it.lineTotalInr, it.gstRatePercent).second })
        return SupplierBillDraft(
            supplierName = supplier,
            invoiceNumber = "SUP-${(1000..9999).random()}",
            items = finalItems,
            totalAmountInr = total,
            inputTaxCreditInr = itc,
            notes = localized(
                dialect,
                hi = "On-device bill scan complete • ₹${itc.toInt()} GST ITC claim ready.",
                mr = "Bill scan purna • ₹${itc.toInt()} GST ITC ready.",
                ta = "Bill scan mudindhadhu • ₹${itc.toInt()} GST ITC ready.",
                en = "Parsed on-device • ₹${itc.toInt()} GST Input Tax Credit ready to claim."
            )
        )
    }

    // --- MULTI-TURN SLOT-FILLING ENGINE ---

    internal fun buildNextSlotOrConfirm(
        draft: JarvisPendingDraft,
        dialect: VoiceDialect,
        startedNs: Long
    ): EdgeTurnOutcome {
        val ms = elapsedMs(startedNs)
        when (draft.targetAction) {
            VoiceActionType.OPEN_UPI_QR -> {
                val amount = draft.amountInr
                if (draft.partyName.isBlank()) return askSlot(draft.copy(missingSlot = "partyName"), localized(
                    dialect, "Kis customer ke liye QR chahiye? Poora naam bolein.",
                    "कोणत्या ग्राहकासाठी QR हवा आहे? पूर्ण नाव सांगा.",
                    "Yaarukku QR vendum? Muzhu peyarai sollungal.", "Which customer? Say the full name in Khata."
                ), "Customer Needed", ms)
                if (amount == null || amount !in 1.0..100000.0) return askSlot(draft.copy(missingSlot = "amountInr"), localized(
                    dialect, "${draft.partyName} ke liye 1 se 100000 rupaye tak ki rakam bolein.",
                    "${draft.partyName} यांच्यासाठी 1 ते 100000 रुपयांची रक्कम सांगा.",
                    "${draft.partyName} ku 1 mudhal 100000 roobai varai thogai sollungal.",
                    "Say an amount from ₹1 to ₹100,000 for ${draft.partyName}."
                ), "QR Amount Needed", ms)
                val formatted = GstInvoicePdfGenerator.formatInr(amount)
                val summary = "UPI QR • ${draft.partyName} • $formatted"
                return askConfirm(draft.copy(missingSlot = null), summary, localized(
                    dialect, "${draft.partyName} ke liye $formatted ka QR bana doon? Haan bolein.",
                    "${draft.partyName} यांच्यासाठी $formatted चा QR बनवू का? हो म्हणा.",
                    "${draft.partyName} ku $formatted QR uruvaakkalama? Aama sollungal.",
                    "Create a $formatted QR for ${draft.partyName}? Say yes to confirm."
                ), ms)
            }

            VoiceActionType.ADD_PRODUCT -> {
                if (draft.productName.isBlank()) {
                    val q = localized(
                        dialect,
                        hi = "Bilkul! Kaunsa product catalog mein add karna hai? Product ka naam batayein.",
                        mr = "Nakki! Konte product catalog madhe add karayche aahe? Product che naav sanga.",
                        ta = "Nichayam! Endha porulai catalog il serkka vendum? Porulin peyarai sollungal.",
                        en = "Sure! What is the name of the product you want to add to your catalog?"
                    )
                    return askSlot(draft.copy(missingSlot = "productName"), q, "Product Name Needed", ms)
                }
                if (draft.priceInr == null || draft.priceInr <= 0.0) {
                    val q = localized(
                        dialect,
                        hi = "${draft.productName} ka price kitne rupaye rakhna hai?",
                        mr = "${draft.productName} chi kimmat kiti rupaye thevaychi aahe?",
                        ta = "${draft.productName} vilai evvalavu roobai vaikkalam?",
                        en = "Got it — ${draft.productName}. What is the selling price in rupees?"
                    )
                    return askSlot(draft.copy(missingSlot = "priceInr"), q, "Price Needed for ${draft.productName}", ms)
                }
                if (draft.stockQty == null) {
                    val q = localized(
                        dialect,
                        hi = "₹${draft.priceInr.toInt()} set kar diya. Abhi kitne ${draft.unit} stock mein hain?",
                        mr = "₹${draft.priceInr.toInt()} set kele. Sadhya kiti ${draft.unit} stock madhe aahet?",
                        ta = "₹${draft.priceInr.toInt()} set seidhen. Ippodhu etthanai ${draft.unit} stock irukku?",
                        en = "Price ₹${draft.priceInr.toInt()} noted. How many ${draft.unit}s do you have in stock?"
                    )
                    return askSlot(draft.copy(missingSlot = "stockQty"), q, "Stock Quantity Needed", ms)
                }
                val rule = matchHsnRule(draft.productName.lowercase(Locale.US))
                val hsn = draft.hsnCode.ifBlank { rule.hsn }
                val gst = draft.gstRatePercent ?: if (draft.priceInr > rule.priceThreshold) rule.gstHighPrice else rule.gstLowPrice
                val enriched = draft.copy(
                    category = draft.category.ifBlank { rule.category },
                    hsnCode = hsn,
                    gstRatePercent = gst,
                    unit = draft.unit.ifBlank { rule.defaultUnit },
                    missingSlot = null
                )
                val summary = "Publish \"${enriched.productName}\" • ${GstInvoicePdfGenerator.formatInr(enriched.priceInr ?: 0.0)} / ${enriched.unit} • Stock: ${enriched.stockQty} • HSN $hsn ($gst% GST)"
                val confirmSpeech = localized(
                    dialect,
                    hi = "${enriched.productName}, daam ${enriched.priceInr?.toInt()} rupaye, stock ${enriched.stockQty} ${enriched.unit}, HSN $hsn aur $gst percent GST. Kya main ise catalog mein publish kar doon? 'Haan' bolein.",
                    mr = "${enriched.productName}, kimmat ${enriched.priceInr?.toInt()} rupaye, stock ${enriched.stockQty} ${enriched.unit}, HSN $hsn ($gst% GST). Catalog madhe publish karu ka? 'Ho' mhana.",
                    ta = "${enriched.productName}, vilai ${enriched.priceInr?.toInt()} roobai, stock ${enriched.stockQty} ${enriched.unit}, HSN $hsn ($gst% GST). Catalog il publish pannalama? 'Aama' sollungal.",
                    en = "Ready to add ${enriched.productName} at ₹${enriched.priceInr?.toInt()}, stock ${enriched.stockQty} ${enriched.unit}s, HSN $hsn ($gst% GST). Shall I publish it now? Say Yes to confirm."
                )
                return askConfirm(enriched, summary, confirmSpeech, ms)
            }

            VoiceActionType.UPDATE_STOCK -> {
                if (draft.productName.isBlank()) {
                    val q = localized(
                        dialect,
                        hi = "Kis product ka stock update karna hai? Naam batayein.",
                        mr = "Kontya product cha stock update karaycha aahe?",
                        ta = "Endha porulin stock update seiya vendum?",
                        en = "Which product's stock would you like to update?"
                    )
                    return askSlot(draft.copy(missingSlot = "productName"), q, "Select Product", ms)
                }
                if (draft.stockDelta == null && draft.absoluteStock == null) {
                    val q = localized(
                        dialect,
                        hi = "${draft.productName} ka kitna stock badhana ya set karna hai?",
                        mr = "${draft.productName} cha kiti stock vadhvaycha kinva set karaycha?",
                        ta = "${draft.productName} stock evvalavu maatra vendum?",
                        en = "By how much should I increase or set the stock for ${draft.productName}?"
                    )
                    return askSlot(draft.copy(missingSlot = "stockQty"), q, "Stock Amount Needed", ms)
                }
                val actionDesc = if (draft.absoluteStock != null) "Set stock to ${draft.absoluteStock}" else "Adjust stock by ${if ((draft.stockDelta ?: 0) >= 0) "+" else ""}${draft.stockDelta}"
                val summary = "$actionDesc for ${draft.productName}"
                val confirmSpeech = localized(
                    dialect,
                    hi = "${draft.productName} ka $actionDesc kar doon? Confirm karne ke liye 'Haan' bolein.",
                    mr = "${draft.productName} cha $actionDesc karu ka? 'Ho' mhana.",
                    ta = "${draft.productName} ku $actionDesc pannalama? 'Aama' sollungal.",
                    en = "Confirm: $summary. Say Yes to update."
                )
                return askConfirm(draft.copy(missingSlot = null), summary, confirmSpeech, ms)
            }

            VoiceActionType.ADD_SALE -> {
                if (draft.amountInr == null || draft.amountInr <= 0.0) {
                    val q = localized(
                        dialect,
                        hi = "Is sale ka total amount kitne rupaye hai?",
                        mr = "Ya vikrichi ekun rakkam kiti rupaye aahe?",
                        ta = "Indha virpanaiyin mottha thogai evvalavu roobai?",
                        en = "What was the total sale amount in rupees?"
                    )
                    return askSlot(draft.copy(missingSlot = "amountInr"), q, "Sale Amount Needed", ms)
                }
                val party = draft.partyName.ifBlank { "Walk-in Customer" }
                val item = draft.productName.ifBlank { "Store Counter Sale" }
                val enriched = draft.copy(partyName = party, productName = item, missingSlot = null)
                val summary = "Log ${enriched.paymentMode} Sale • ${GstInvoicePdfGenerator.formatInr(enriched.amountInr ?: 0.0)} • ${enriched.quantity}x $item ($party)"
                val confirmSpeech = localized(
                    dialect,
                    hi = "$party ke naam ${enriched.amountInr?.toInt()} rupaye ki ${enriched.paymentMode} sale ($item) GST Khata mein likh doon? 'Haan' bolein.",
                    mr = "$party sathi ${enriched.amountInr?.toInt()} rupayanchi ${enriched.paymentMode} vikri nondavu ka? 'Ho' mhana.",
                    ta = "$party ku ${enriched.amountInr?.toInt()} roobai ${enriched.paymentMode} virpanai padhivu seiyalama? 'Aama' sollungal.",
                    en = "Log ₹${enriched.amountInr?.toInt()} ${enriched.paymentMode} sale for $party ($item)? Say Yes to confirm."
                )
                return askConfirm(enriched, summary, confirmSpeech, ms)
            }

            VoiceActionType.ADD_UDHAAR -> {
                if (draft.partyName.isBlank()) {
                    val q = localized(
                        dialect,
                        hi = "Kis customer ke naam udhaar likhna hai?",
                        mr = "Kontya grahakachya navavar udhaar lihayche aahe?",
                        ta = "Endha vaadikkaiyaalar peyaril kadan ezhudha vendum?",
                        en = "Which customer's name should I record this Udhaar under?"
                    )
                    return askSlot(draft.copy(missingSlot = "partyName"), q, "Customer Name Needed", ms)
                }
                if (draft.amountInr == null || draft.amountInr <= 0.0) {
                    val q = localized(
                        dialect,
                        hi = "${draft.partyName} ke naam kitne rupaye ka udhaar likhna hai?",
                        mr = "${draft.partyName} chya navavar kiti rupaye udhaar lihayche?",
                        ta = "${draft.partyName} kanakkil evvalavu roobai kadan ezhudha vendum?",
                        en = "How many rupees of Udhaar should I log for ${draft.partyName}?"
                    )
                    return askSlot(draft.copy(missingSlot = "amountInr"), q, "Udhaar Amount Needed", ms)
                }
                val summary = "Record Udhaar • ${GstInvoicePdfGenerator.formatInr(draft.amountInr)} for ${draft.partyName}"
                val confirmSpeech = localized(
                    dialect,
                    hi = "${draft.partyName} ke naam ${draft.amountInr.toInt()} rupaye udhaar Khata mein likh doon? 'Haan' bolein.",
                    mr = "${draft.partyName} chya navavar ${draft.amountInr.toInt()} rupaye udhaar lihu ka? 'Ho' mhana.",
                    ta = "${draft.partyName} peyaril ${draft.amountInr.toInt()} roobai kadan ezhudhalama? 'Aama' sollungal.",
                    en = "Record ₹${draft.amountInr.toInt()} Udhaar for ${draft.partyName}? Say Yes to confirm."
                )
                return askConfirm(draft.copy(missingSlot = null), summary, confirmSpeech, ms)
            }

            VoiceActionType.SETTLE_UDHAAR -> {
                val summary = "Clear Udhaar • ${GstInvoicePdfGenerator.formatInr(draft.amountInr ?: 0.0)} from ${draft.partyName} via ${draft.paymentMode}"
                val confirmSpeech = localized(
                    dialect,
                    hi = "${draft.partyName} ka ${draft.amountInr?.toInt()} rupaye pending udhaar ${draft.paymentMode} se clear mark kar doon? 'Haan' bolein.",
                    mr = "${draft.partyName} che ${draft.amountInr?.toInt()} rupaye udhaar ${draft.paymentMode} ne clear karu ka? 'Ho' mhana.",
                    ta = "${draft.partyName} in ${draft.amountInr?.toInt()} roobai kadanai ${draft.paymentMode} il clear pannalama? 'Aama' sollungal.",
                    en = "Mark ${draft.partyName}'s ₹${draft.amountInr?.toInt()} Udhaar as cleared via ${draft.paymentMode}? Say Yes to confirm."
                )
                return askConfirm(draft.copy(missingSlot = null), summary, confirmSpeech, ms)
            }

            VoiceActionType.ADD_EXPENSE -> {
                if (draft.amountInr == null || draft.amountInr <= 0.0) {
                    val q = localized(
                        dialect,
                        hi = "Ye kharch ya purchase kitne rupaye ka tha?",
                        mr = "Ha kharch kiti rupayancha hota?",
                        ta = "Indha selavu evvalavu roobai?",
                        en = "How much was this expense or wholesale purchase in rupees?"
                    )
                    return askSlot(draft.copy(missingSlot = "amountInr"), q, "Expense Amount Needed", ms)
                }
                val party = draft.partyName.ifBlank { "Shop Supplier" }
                val summary = "Log Expense • ${GstInvoicePdfGenerator.formatInr(draft.amountInr)} ($party)"
                val confirmSpeech = localized(
                    dialect,
                    hi = "${draft.amountInr.toInt()} rupaye ka kharch ($party) Khata mein save kar doon? 'Haan' bolein.",
                    mr = "${draft.amountInr.toInt()} rupayancha kharch ($party) save karu ka? 'Ho' mhana.",
                    ta = "${draft.amountInr.toInt()} roobai selavai ($party) save pannalama? 'Aama' sollungal.",
                    en = "Log ₹${draft.amountInr.toInt()} expense for $party? Say Yes to confirm."
                )
                return askConfirm(draft.copy(partyName = party, missingSlot = null), summary, confirmSpeech, ms)
            }

            VoiceActionType.CONFIRM_PICKUP -> {
                val summary = "Book ${draft.courierPartner} • ${draft.pickupSlot} for ${draft.partyName} (${draft.productName})"
                val confirmSpeech = localized(
                    dialect,
                    hi = "${draft.partyName} ke order (${draft.productName}) ke liye ${draft.courierPartner} pickup ${draft.pickupSlot} ko book kar doon? 'Haan' bolein.",
                    mr = "${draft.partyName} chya order sathi ${draft.courierPartner} pickup ${draft.pickupSlot} book karu ka? 'Ho' mhana.",
                    ta = "${draft.partyName} order ku ${draft.courierPartner} pickup ${draft.pickupSlot} book pannalama? 'Aama' sollungal.",
                    en = "Book ${draft.courierPartner} pickup (${draft.pickupSlot}) for ${draft.partyName}'s order? Say Yes to confirm."
                )
                return askConfirm(draft.copy(missingSlot = null), summary, confirmSpeech, ms)
            }

            VoiceActionType.ADVANCE_ORDER -> {
                val nextStatus = draft.description.ifBlank { "DISPATCHED" }
                val summary = "Mark order for ${draft.partyName} (${draft.productName}) as $nextStatus"
                val confirmSpeech = localized(
                    dialect,
                    hi = "${draft.partyName} ka order $nextStatus mark kar doon? 'Haan' bolein.",
                    mr = "${draft.partyName} chi order $nextStatus mark karu ka? 'Ho' mhana.",
                    ta = "${draft.partyName} order ai $nextStatus ena maatralama? 'Aama' sollungal.",
                    en = "Mark ${draft.partyName}'s order as $nextStatus? Say Yes to confirm."
                )
                return askConfirm(draft.copy(missingSlot = null), summary, confirmSpeech, ms)
            }

            else -> return EdgeTurnOutcome(handled = false)
        }
    }

    private fun askSlot(
        draft: JarvisPendingDraft,
        question: String,
        title: String,
        latencyMs: Long
    ): EdgeTurnOutcome = EdgeTurnOutcome(
        handled = true,
        updatedPhase = JarvisPhase.AWAITING_INFO,
        updatedDraft = draft,
        result = VoiceCommandResult(
            actionType = VoiceActionType.ASK_FOLLOWUP,
            spokenReply = question,
            summaryTitle = title,
            summaryDetail = question,
            engineBadge = "ON-DEVICE",
            latencyMs = latencyMs,
            shouldAutoListen = true
        )
    )

    private fun askConfirm(
        draft: JarvisPendingDraft,
        summary: String,
        confirmSpeech: String,
        latencyMs: Long
    ): EdgeTurnOutcome = EdgeTurnOutcome(
        handled = true,
        updatedPhase = JarvisPhase.AWAITING_CONFIRMATION,
        updatedDraft = draft,
        confirmationSummary = summary,
        result = VoiceCommandResult(
            actionType = VoiceActionType.AWAIT_CONFIRMATION,
            spokenReply = confirmSpeech,
            summaryTitle = "Confirm Action",
            summaryDetail = summary,
            engineBadge = "ON-DEVICE",
            latencyMs = latencyMs,
            shouldAutoListen = true
        )
    )

    private fun fillMissingSlot(
        draft: JarvisPendingDraft,
        raw: String,
        lower: String,
        products: List<Product>,
        ledger: List<LedgerEntry>
    ): JarvisPendingDraft {
        return when (draft.missingSlot) {
            "productName" -> {
                val matched = products.firstOrNull {
                    lower.contains(it.nameEnglish.lowercase(Locale.US)) ||
                        it.nameEnglish.lowercase(Locale.US).split(" ").any { token -> token.length >= 4 && lower.contains(token) }
                }
                val title = matched?.nameEnglish ?: extractCleanProductTitle(raw)
                // Also grab price or stock if the merchant spoke them together!
                val maybePrice = extractPriceInr(lower) ?: draft.priceInr
                val maybeStock = extractStockQty(lower) ?: draft.stockQty
                draft.copy(
                    productName = title,
                    matchedProductId = matched?.id ?: draft.matchedProductId,
                    priceInr = maybePrice,
                    stockQty = maybeStock
                )
            }

            "priceInr" -> {
                val parsedPrice = extractPriceInr(lower) ?: extractFirstNumber(lower)
                val maybeStock = if (containsAny(lower, listOf("piece", "pieces", "pcs", "stock", "qty", "set", "pair", "bottle", "kg"))) {
                    extractStockQty(lower)
                } else null
                draft.copy(
                    priceInr = parsedPrice ?: draft.priceInr,
                    stockQty = maybeStock ?: draft.stockQty
                )
            }

            "stockQty" -> {
                val parsedNum = extractStockQty(lower) ?: extractFirstNumber(lower)?.toInt()
                if (draft.targetAction == VoiceActionType.UPDATE_STOCK) {
                    val isSet = containsAny(lower, listOf("set", "total", "kar do", "to "))
                    val isDecrease = containsAny(lower, listOf("kam", "minus", "reduce", "decrease", "ghata"))
                    if (isSet && parsedNum != null) {
                        draft.copy(absoluteStock = parsedNum)
                    } else if (parsedNum != null) {
                        draft.copy(stockDelta = if (isDecrease) -parsedNum else parsedNum)
                    } else draft
                } else {
                    draft.copy(stockQty = parsedNum ?: draft.stockQty)
                }
            }

            "amountInr" -> {
                val amt = extractPriceInr(lower) ?: extractFirstNumber(lower)
                draft.copy(amountInr = amt ?: draft.amountInr)
            }

            "partyName" -> {
                if (draft.targetAction == VoiceActionType.ADD_UDHAAR) {
                    val name = creditCustomerName(raw)
                    return draft.copy(partyName = name)
                }
                val cleanName = raw.replace(Regex("(?i)(for|to|ke naam|ka|ki|chya navavar|peyaril)"), "")
                    .trim()
                    .split(" ")
                    .filter { it.isNotBlank() && it.none { ch -> ch.isDigit() } }
                    .joinToString(" ") { w -> w.replaceFirstChar { it.uppercaseChar() } }
                    .take(60)
                val maybeAmt = extractPriceInr(lower) ?: draft.amountInr
                val matchedLedger = ledger.firstOrNull {
                    it.entryType == "UDHAAR_GIVEN" && !it.settled &&
                        cleanName.isNotBlank() && it.partyName.contains(cleanName, ignoreCase = true)
                }
                draft.copy(
                    partyName = matchedLedger?.partyName ?: cleanName.ifBlank { draft.partyName },
                    matchedLedgerId = matchedLedger?.id ?: draft.matchedLedgerId,
                    amountInr = maybeAmt
                )
            }

            else -> draft
        }
    }

    private fun applyCorrectionToDraft(
        draft: JarvisPendingDraft,
        raw: String,
        lower: String
    ): JarvisPendingDraft {
        var updated = draft
        val asksNameEdit = containsAny(lower, listOf("name ", "naam ", "rename ", "call it "))
        if (asksNameEdit) {
            val extractedName = raw
                .replace(Regex("(?i)^.*\\b(?:regional\\s+name|hindi\\s+naam|vernacular\\s+name|name|naam|rename|call\\s+it)\\b\\s*(?:to|as|is|ko|ka)?\\s*"), "")
                .replace(Regex("(?i)\\b(kar do|kardo|karo|rakh do|set|please)\\b"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
            if (extractedName.length >= 2) {
                val formatted = extractedName.split(" ")
                    .joinToString(" ") { w -> w.replaceFirstChar { it.uppercaseChar() } }
                    .take(80)
                updated = if (containsAny(lower, listOf("regional", "vernacular", "hindi naam"))) {
                    updated.copy(nameRegional = extractedName.take(80))
                } else {
                    updated.copy(
                        productName = formatted,
                        nameRegional = buildVernacularName(formatted, extractedName)
                    )
                }
            }
        }
        if (containsAny(lower, listOf("price", "daam", "dam", "kimmat", "keemat", "vilai", "rate", "rupaye", "rupees", "rs", "₹"))) {
            (extractPriceInr(lower) ?: extractFirstNumber(lower))?.let {
                updated = if (draft.targetAction == VoiceActionType.ADD_PRODUCT) {
                    updated.copy(priceInr = it)
                } else {
                    updated.copy(amountInr = it)
                }
            }
        }
        if (containsAny(lower, listOf("stock", "piece", "pieces", "qty", "quantity", "pcs", "units", "sets", "pairs"))) {
            (extractStockQty(lower) ?: extractFirstNumber(lower)?.toInt())?.let {
                updated = updated.copy(stockQty = it, quantity = it.coerceAtLeast(1))
            }
        }
        return updated
    }

    fun buildReadyExecutionResult(
        draft: JarvisPendingDraft,
        dialect: VoiceDialect,
        latencyMs: Long
    ): VoiceCommandResult {
        return when (draft.targetAction) {
            VoiceActionType.OPEN_UPI_QR -> qrResult(draft.partyName, draft.amountInr ?: 0.0, dialect, latencyMs)

            VoiceActionType.ADD_PRODUCT -> {
                val rule = matchHsnRule(draft.productName.lowercase(Locale.US))
                val price = draft.priceInr ?: 500.0
                val stock = draft.stockQty ?: 10
                val hsn = draft.hsnCode.ifBlank { rule.hsn }
                val gst = draft.gstRatePercent ?: if (price > rule.priceThreshold) rule.gstHighPrice else rule.gstLowPrice
                val regionalTitle = draft.nameRegional.trim().ifBlank { draft.productName }
                val catDraft = CatalogDraft(
                    nameEnglish = draft.productName,
                    nameRegional = regionalTitle,
                    category = draft.category.ifBlank { rule.category },
                    priceInr = price,
                    stockQty = stock,
                    lowStockThreshold = draft.lowStockThreshold,
                    unit = draft.unit.ifBlank { rule.defaultUnit },
                    variants = emptyList(),
                    hsnCode = hsn,
                    gstRatePercent = gst,
                    seoDescriptionEn = "${draft.productName} available now on ONDC & WhatsApp storefront with GST billing.",
                    seoDescriptionRegional = "$regionalTitle — ONDC & WhatsApp par uplabdh.",
                    photoQualityFeedback = "Published via Jarvis Voice OS",
                    spokenConfirmation = ""
                )
                val spoken = localized(
                    dialect,
                    hi = "Done! ${draft.productName} ₹${price.toInt()} mein (${stock} ${catDraft.unit} stock) catalog aur ONDC par live ho gaya hai.",
                    mr = "Zale! ${draft.productName} ₹${price.toInt()} madhe catalog var live zale aahe.",
                    ta = "Mudindhadhu! ${draft.productName} ₹${price.toInt()} il catalog il live aagivittadhu.",
                    en = "Done! ${draft.productName} is now live in your catalog at ₹${price.toInt()} with $stock ${catDraft.unit}s in stock."
                )
                VoiceCommandResult(
                    actionType = VoiceActionType.ADD_PRODUCT,
                    spokenReply = spoken,
                    summaryTitle = "Product Published Live",
                    summaryDetail = "${draft.productName} • ${GstInvoicePdfGenerator.formatInr(price)} • Stock $stock • HSN $hsn ($gst% GST)",
                    productName = draft.productName,
                    quantity = stock,
                    amountInr = price,
                    hsnCode = hsn,
                    gstRatePercent = gst,
                    productDraft = catDraft,
                    engineBadge = "ON-DEVICE",
                    latencyMs = latencyMs,
                    targetTabIndex = 1
                )
            }

            VoiceActionType.UPDATE_STOCK -> {
                val delta = draft.stockDelta ?: 0
                val spoken = localized(
                    dialect,
                    hi = "${draft.productName} ka stock update kar diya gaya hai.",
                    mr = "${draft.productName} cha stock update zala aahe.",
                    ta = "${draft.productName} stock update aagivittadhu.",
                    en = "Updated stock for ${draft.productName} right away."
                )
                VoiceCommandResult(
                    actionType = VoiceActionType.UPDATE_STOCK,
                    spokenReply = spoken,
                    summaryTitle = "Inventory Stock Updated",
                    summaryDetail = if (draft.absoluteStock != null) "${draft.productName} set to ${draft.absoluteStock}" else "${draft.productName} adjusted by ${if (delta >= 0) "+" else ""}$delta",
                    productName = draft.productName,
                    stockDelta = delta,
                    absoluteStock = draft.absoluteStock,
                    engineBadge = "ON-DEVICE",
                    latencyMs = latencyMs,
                    targetTabIndex = 1
                )
            }

            VoiceActionType.ADD_SALE -> {
                val amt = draft.amountInr ?: 500.0
                val spoken = localized(
                    dialect,
                    hi = "${draft.partyName} ke naam ${amt.toInt()} rupaye ki ${draft.paymentMode} sale GST Khata mein darj ho gayi hai.",
                    mr = "${draft.partyName} sathi ${amt.toInt()} rupayanchi ${draft.paymentMode} vikri save zali.",
                    ta = "${draft.partyName} ku ${amt.toInt()} roobai ${draft.paymentMode} virpanai padhivu aagivittadhu.",
                    en = "Logged ₹${amt.toInt()} ${draft.paymentMode} sale for ${draft.partyName} in GST Khata."
                )
                VoiceCommandResult(
                    actionType = VoiceActionType.ADD_SALE,
                    spokenReply = spoken,
                    summaryTitle = "GST Sale Logged",
                    summaryDetail = "${GstInvoicePdfGenerator.formatInr(amt)} (${draft.paymentMode}) • ${draft.quantity}x ${draft.productName} • ${draft.partyName}",
                    partyName = draft.partyName,
                    productName = draft.productName,
                    quantity = draft.quantity,
                    amountInr = amt,
                    paymentMode = draft.paymentMode,
                    hsnCode = draft.hsnCode.ifBlank { "6205" },
                    gstRatePercent = draft.gstRatePercent ?: 5,
                    engineBadge = "ON-DEVICE",
                    latencyMs = latencyMs
                )
            }

            VoiceActionType.ADD_UDHAAR -> {
                val amt = draft.amountInr ?: 500.0
                val spoken = localized(
                    dialect,
                    hi = "${draft.partyName} ke naam ${amt.toInt()} rupaye udhaar Khata mein likh diya hai.",
                    mr = "${draft.partyName} chya navavar ${amt.toInt()} rupaye udhaar nondavle.",
                    ta = "${draft.partyName} kanakkil ${amt.toInt()} roobai kadan ezhudhi vitten.",
                    en = "Recorded ₹${amt.toInt()} Udhaar for ${draft.partyName} in Khata."
                )
                VoiceCommandResult(
                    actionType = VoiceActionType.ADD_UDHAAR,
                    spokenReply = spoken,
                    summaryTitle = "Udhaar Recorded",
                    summaryDetail = "${GstInvoicePdfGenerator.formatInr(amt)} pending from ${draft.partyName}",
                    partyName = draft.partyName,
                    amountInr = amt,
                    paymentMode = "UDHAAR",
                    engineBadge = "ON-DEVICE",
                    latencyMs = latencyMs
                )
            }

            VoiceActionType.SETTLE_UDHAAR -> {
                val amt = draft.amountInr ?: 0.0
                val spoken = localized(
                    dialect,
                    hi = "${draft.partyName} ka ${amt.toInt()} rupaye udhaar ${draft.paymentMode} se clear ho gaya hai.",
                    mr = "${draft.partyName} che ${amt.toInt()} rupaye udhaar clear zale aahe.",
                    ta = "${draft.partyName} in ${amt.toInt()} roobai kadan clear aagivittadhu.",
                    en = "Cleared ${draft.partyName}'s ₹${amt.toInt()} Udhaar via ${draft.paymentMode}."
                )
                VoiceCommandResult(
                    actionType = VoiceActionType.SETTLE_UDHAAR,
                    spokenReply = spoken,
                    summaryTitle = "Udhaar Cleared",
                    summaryDetail = "${draft.partyName} • ${GstInvoicePdfGenerator.formatInr(amt)} settled via ${draft.paymentMode}",
                    partyName = draft.partyName,
                    amountInr = amt,
                    paymentMode = draft.paymentMode,
                    engineBadge = "ON-DEVICE",
                    latencyMs = latencyMs
                )
            }

            VoiceActionType.ADD_EXPENSE -> {
                val amt = draft.amountInr ?: 500.0
                val spoken = localized(
                    dialect,
                    hi = "${amt.toInt()} rupaye ka kharch (${draft.partyName}) save kar diya gaya hai.",
                    mr = "${amt.toInt()} rupayancha kharch (${draft.partyName}) save zala.",
                    ta = "${amt.toInt()} roobai selavu (${draft.partyName}) save aagivittadhu.",
                    en = "Saved ₹${amt.toInt()} expense for ${draft.partyName}."
                )
                VoiceCommandResult(
                    actionType = VoiceActionType.ADD_EXPENSE,
                    spokenReply = spoken,
                    summaryTitle = "Expense Logged",
                    summaryDetail = "${GstInvoicePdfGenerator.formatInr(amt)} • ${draft.partyName}",
                    partyName = draft.partyName,
                    productName = draft.description.ifBlank { draft.productName },
                    amountInr = amt,
                    paymentMode = draft.paymentMode,
                    engineBadge = "ON-DEVICE",
                    latencyMs = latencyMs
                )
            }

            VoiceActionType.CONFIRM_PICKUP -> {
                val spoken = localized(
                    dialect,
                    hi = "${draft.courierPartner} pickup ${draft.pickupSlot} ke liye confirm ho gaya hai.",
                    mr = "${draft.courierPartner} pickup ${draft.pickupSlot} sathi confirm zale.",
                    ta = "${draft.courierPartner} pickup ${draft.pickupSlot} ku confirm aagivittadhu.",
                    en = "Booked ${draft.courierPartner} pickup for ${draft.pickupSlot}."
                )
                VoiceCommandResult(
                    actionType = VoiceActionType.CONFIRM_PICKUP,
                    spokenReply = spoken,
                    summaryTitle = "Courier Pickup Booked",
                    summaryDetail = "${draft.courierPartner} • ${draft.pickupSlot} • ${draft.partyName}",
                    partyName = draft.partyName,
                    productName = draft.productName,
                    pickupSlot = draft.pickupSlot,
                    courierPartner = draft.courierPartner,
                    engineBadge = "ON-DEVICE",
                    latencyMs = latencyMs
                )
            }

            VoiceActionType.ADVANCE_ORDER -> {
                val nextStatus = draft.description.ifBlank { "DISPATCHED" }
                val spoken = localized(
                    dialect,
                    hi = "${draft.partyName} ka order $nextStatus mark kar diya hai.",
                    mr = "${draft.partyName} chi order $nextStatus mark keli.",
                    ta = "${draft.partyName} order $nextStatus ena maatrapattadhu.",
                    en = "Marked ${draft.partyName}'s order as $nextStatus."
                )
                VoiceCommandResult(
                    actionType = VoiceActionType.ADVANCE_ORDER,
                    spokenReply = spoken,
                    summaryTitle = "Order Status Updated",
                    summaryDetail = "${draft.partyName} • ${draft.productName} → $nextStatus",
                    partyName = draft.partyName,
                    productName = nextStatus,
                    engineBadge = "ON-DEVICE",
                    latencyMs = latencyMs
                )
            }

            else -> VoiceCommandResult(
                actionType = draft.targetAction,
                spokenReply = "Done!",
                summaryTitle = "Executed",
                summaryDetail = draft.description,
                engineBadge = "ON-DEVICE",
                latencyMs = latencyMs
            )
        }
    }

    // --- INTENT DETECTORS & EXTRACTORS ---

    private fun detectDirectNavigationOrTool(
        raw: String,
        lower: String,
        dialect: VoiceDialect,
        ledger: List<LedgerEntry> = emptyList(),
        startedNs: Long
    ): EdgeTurnOutcome? {
        // End-of-Day "Dukaan Close" Briefing ("close shop", "aaj ka hisaab band karo", "eod briefing")
        if (containsAny(lower, listOf("close shop", "dukaan band", "dukan band", "hisaab band", "hisab band", "end of day", "eod", "closing report", "daily briefing", "aaj ka hisaab", "aaj ka hisab"))) {
            val ms = elapsedMs(startedNs)
            val reply = localized(
                dialect,
                hi = "Aaj ki dukaan closing report khol raha hoon — Cash, UPI, GST ITC aur kal ke pickups ready hain.",
                mr = "Aajchi dukan closing report ughadat aahe.",
                ta = "Indraiya kadai closing report thiraikiren.",
                en = "Opening your End-of-Day Dukaan Close briefing with cash, UPI, profit, and tomorrow's pickups."
            )
            return EdgeTurnOutcome(
                handled = true,
                result = VoiceCommandResult(
                    actionType = VoiceActionType.EOD_BRIEFING,
                    spokenReply = reply,
                    summaryTitle = "End-of-Day Dukaan Briefing",
                    summaryDetail = "Opening full closing report & WhatsApp summary.",
                    engineBadge = "ON-DEVICE",
                    latencyMs = ms
                )
            )
        }

        // Supplier Bill Scanner ("scan supplier bill", "wholesaler bill", "restock bill", "claim itc")
        if (containsAny(lower, listOf("supplier bill", "wholesaler bill", "scan bill", "purchase bill", "purchase invoice", "bill scanner", "restock bill", "input tax credit", "claim itc"))) {
            val ms = elapsedMs(startedNs)
            val reply = localized(
                dialect,
                hi = "Supplier Bill Scanner khol raha hoon. Wholesaler ke bill ki photo lein, stock auto-add aur GST ITC calculate ho jayega.",
                mr = "Supplier Bill Scanner ughadat aahe. Bill cha photo ghya.",
                ta = "Supplier Bill Scanner thiraikiren.",
                en = "Opening Supplier Bill Scanner to auto-restock inventory and claim GST Input Tax Credit."
            )
            return EdgeTurnOutcome(
                handled = true,
                result = VoiceCommandResult(
                    actionType = VoiceActionType.OPEN_BILL_SCANNER,
                    spokenReply = reply,
                    summaryTitle = "Opened Supplier Bill Scanner",
                    summaryDetail = "Snap wholesaler invoice for auto-restock & GST ITC.",
                    engineBadge = "ON-DEVICE",
                    latencyMs = ms
                )
            )
        }

        // WhatsApp Festive Campaigns & Smart Low-Stock Restock
        if (containsAny(lower, listOf("festive offer", "diwali offer", "whatsapp campaign", "send offer", "discount broadcast", "promo message", "reorder low stock", "restock supplier", "growth campaign"))) {
            val ms = elapsedMs(startedNs)
            val reply = localized(
                dialect,
                hi = "WhatsApp Campaign aur Smart Restock Studio khol raha hoon. Ek tap mein offer ya reorder message bhej sakte hain.",
                mr = "WhatsApp Campaign aani Smart Restock Studio ughadat aahe.",
                ta = "WhatsApp Campaign matrum Smart Restock Studio thiraikiren.",
                en = "Opening WhatsApp Campaigns & Smart Supplier Restock Studio."
            )
            return EdgeTurnOutcome(
                handled = true,
                result = VoiceCommandResult(
                    actionType = VoiceActionType.OPEN_CAMPAIGN,
                    spokenReply = reply,
                    summaryTitle = "Opened Growth & Restock Studio",
                    summaryDetail = "Create festive WhatsApp offers or reorder low-stock SKUs.",
                    engineBadge = "ON-DEVICE",
                    latencyMs = ms
                )
            )
        }

        // Interactive OCEN Working-Capital Simulator
        if (containsAny(lower, listOf("ocen", "working capital", "business loan", "credit simulator", "loan limit", "credit line"))) {
            val ms = elapsedMs(startedNs)
            val reply = localized(
                dialect,
                hi = "OCEN Working Capital Simulator khol raha hoon. Aap apni UPI aur GST score ke hisaab se instant loan EMI dekh sakte hain.",
                mr = "OCEN Working Capital Simulator ughadat aahe.",
                ta = "OCEN Working Capital Simulator thiraikiren.",
                en = "Opening your OCEN Working Capital Credit Simulator based on live UPI and GST history."
            )
            return EdgeTurnOutcome(
                handled = true,
                result = VoiceCommandResult(
                    actionType = VoiceActionType.OPEN_OCEN,
                    spokenReply = reply,
                    summaryTitle = "Opened OCEN Credit Simulator",
                    summaryDetail = "Preview score breakdown and instant working-capital EMI.",
                    engineBadge = "ON-DEVICE",
                    latencyMs = ms
                )
            )
        }

        // Direct Tab Navigation ("open catalog", "khata kholo", "orders dikhao")
        val wantsOpen = containsAny(lower, listOf("open ", "go to ", "show ", "kholo", "dikhao", "chalo", "ughada", "thira"))
        if (wantsOpen && !isAddProductIntent(lower)) {
            val tabTarget = when {
                containsAny(lower, listOf("catalog", "catalogue", "inventory", "products", "sku")) -> 1 to "Catalog"
                containsAny(lower, listOf("orders", "order list", "delivery", "shipping")) -> 2 to "Orders"
                containsAny(lower, listOf("khata", "ledger", "gst", "invoice", "bills")) -> 3 to "Khata & GST"
                else -> null
            }
            if (tabTarget != null) {
                val ms = elapsedMs(startedNs)
                val reply = localized(
                    dialect,
                    hi = "${tabTarget.second} khol diya hai.",
                    mr = "${tabTarget.second} ughadle aahe.",
                    ta = "${tabTarget.second} thirandhu vitten.",
                    en = "Opening ${tabTarget.second} now."
                )
                return EdgeTurnOutcome(
                    handled = true,
                    result = VoiceCommandResult(
                        actionType = VoiceActionType.NAVIGATE_TAB,
                        spokenReply = reply,
                        summaryTitle = "Opened ${tabTarget.second}",
                        summaryDetail = "Navigated directly to ${tabTarget.second} tab.",
                        engineBadge = "ON-DEVICE",
                        latencyMs = ms,
                        targetTabIndex = tabTarget.first
                    )
                )
            }
        }
        return null
    }

    internal fun isQrCodeIntent(lower: String): Boolean =
        !containsAny(lower, listOf("supplier bill", "wholesaler bill", "scan bill", "purchase bill", "purchase invoice", "bill scanner", "restock bill", "input tax credit", "claim itc")) &&
        Regex("""\b(?:qr|scanner)\b|क्यूआर|क्युआर|कीआर|किआर|ki or|की ओर|की और""").containsMatchIn(lower) &&
            (VyaparSemanticNormalizer.isQrIntent(lower) || qrEnglishPayee.containsMatchIn(lower))

    private val qrPayeeSuffix = Regex("""(?iu)\s+(?:ke\s+(?:liye|naam|udhaar)|ka\s+udhaar|sathi|peyaril|के\s+(?:लिए|नाम|उधार)|का\s+उधार)(?=\s|$)""")
    private val qrAfterVerb = Regex("""(?iu)^.*\b(?:qr(?:\s+code)?|banao(?:\s+do)?|kholo|dikhao)\s+""")
    private val qrEnglishPayee = Regex("""(?iu)\bqr(?:\s+code)?\s+(?:for|to)\s+(.+)$""")
    private val qrLeadingAmount = Regex("""(?iu)^₹?\s*[+-]?\d[\d,.]*\s*(?:rupaye|rupaya|rupees?|rs|रुपये|रुपए)?\s+(?:(?:ke|ka|की|के|का)\s+)?""")
    private val qrPayeeEnd = Regex("""(?iu)\s+(?:(?:for\s+)?[₹+\-\d]|(?:banao|kholo|please|now|ka\s+qr)\b)""")
    private val qrCredit = Regex("""(?iu)\b(?:udhaar|udhar|credit)\b|उधार|उधारी""")
    private val qrPronoun = Regex("""(?iu)\b(?:unke|uske|inke|unko|usko|inko)\b|उनके|उसके|इनके|उनको|उसको|इनको""")
    private val qrReference = Regex("""(?iu)^(?:him|her|them|that customer|this customer|same customer|same party|unke|uske|inke|unko|usko|inko|un|us|in|उनके|उसके|इनके|उनको|उसको|इनको|उन|उस|इन)$""")
    private val qrAmountDigits = Regex("""(?<![\p{L}\p{N}.,])[+-]?\d+(?:,\d+)*(?:\.\d+)?(?![\p{L}\p{N}.,])""")

    private fun readQrAmount(text: String): Double? = qrAmountDigits.findAll(text)
        .mapNotNull { it.value.replace(",", "").toDoubleOrNull() }.toList().let { amounts ->
            when (amounts.size) {
                0 -> extractPriceInr(text)
                1 -> amounts.single()
                else -> Double.NaN // Ask rather than select one of several spoken amounts.
            }
        }

    private fun reviewQr(
        raw: String, lower: String, recentParty: String?, pending: JarvisPendingDraft?,
        dialect: VoiceDialect, ledger: List<LedgerEntry>, startedNs: Long
    ): EdgeTurnOutcome {
        val fresh = isQrCodeIntent(lower)
        val draft = if (fresh || pending == null) JarvisPendingDraft(VoiceActionType.OPEN_UPI_QR) else pending
        val amount = if (fresh || draft.missingSlot == "amountInr") readQrAmount(lower) else draft.amountInr
        val suffix = qrPayeeSuffix.find(lower)
        val englishPayee = qrEnglishPayee.find(lower)?.groupValues?.get(1)
            ?.takeUnless { amount != null && (it.firstOrNull()?.let { c -> c.isDigit() || c in "₹+-" } == true || readQrAmount(it) == amount && it.contains("rupaye")) }
        val candidate = when {
            !fresh && draft.missingSlot == "partyName" -> raw.trim()
            !fresh -> draft.partyName
            suffix != null -> lower.substring(0, suffix.range.first).replace(qrAfterVerb, "").replace(qrLeadingAmount, "").trim()
            englishPayee != null -> englishPayee.split(qrPayeeEnd, limit = 2).first().trim()
            else -> VyaparSemanticNormalizer.extractPartyName(raw)
        }
        val contextual = qrCredit.containsMatchIn(lower) || qrPronoun.containsMatchIn(lower)
        val generic = if (fresh) candidate.isBlank() && suffix == null && !contextual else
            draft.partyName.isBlank() && draft.missingSlot == "amountInr"
        if (generic) {
            if ((fresh && amount == null) || amount != null && amount in 1.0..100000.0) {
                return EdgeTurnOutcome(handled = true, result = qrResult("", amount ?: 0.0, dialect, elapsedMs(startedNs)))
            }
            return askSlot(draft.copy(missingSlot = "amountInr"), localized(dialect,
                "QR ke liye 1 se 100000 rupaye tak ki rakam bolein.", "QR साठी 1 ते 100000 रुपयांची रक्कम सांगा.",
                "QR ku 1 mudhal 100000 roobai varai thogai sollungal.", "Say one QR amount from ₹1 to ₹100,000."
            ), "QR Amount Needed", elapsedMs(startedNs))
        }
        val accounts = udhaarAccounts(ledger)
        val requested = when {
            qrReference.matches(candidate) || candidate.isBlank() && contextual && suffix == null -> recentParty.orEmpty()
            else -> candidate
        }
        val party = resolveUdhaarParty(requested, accounts.keys)
        val balance = accounts[party]?.filterNot { it.settled }?.sumOf { it.amountInr }
        val reviewedAmount = amount ?: balance?.let(GstCalculator::round2).takeUnless { draft.missingSlot == "amountInr" }
        return buildNextSlotOrConfirm(draft.copy(partyName = party.orEmpty(), amountInr = if (party == null) amount else reviewedAmount), dialect, startedNs)
    }

    private fun udhaarAccounts(ledger: List<LedgerEntry>): Map<String, List<LedgerEntry>> = ledger
        .filter { it.entryType == "UDHAAR_GIVEN" && it.partyName.isNotBlank() }
        .groupBy { it.partyName.trim().lowercase(Locale.ROOT).replace(Regex("""\s+"""), " ") }
        .values.associateBy { it.first().partyName.trim() }

    private fun resolveUdhaarParty(candidate: String, parties: Set<String>): String? {
        parties.singleOrNull { it.equals(candidate, ignoreCase = true) }?.let { return it }
        val needle = partyWords(candidate).replace(" ", "").replace(Regex("j+$"), "")
        if (needle.isBlank()) return null
        val named = parties.map { it to partyWords(it).replace(" ", "").replace(Regex("j+$"), "") }
        val exact = named.filter { it.second == needle }
        if (exact.isNotEmpty()) return exact.singleOrNull()?.first
        // ponytail: one edit, unique match only; use stable customer IDs before loosening this.
        if (needle.length < 5) return null
        return named.singleOrNull { (_, name) ->
            if (kotlin.math.abs(needle.length - name.length) > 1) false
            else if (needle.length == name.length) needle.indices.count { needle[it] != name[it] } == 1
            else {
                val (short, long) = if (needle.length < name.length) needle to name else name to needle
                val mismatch = short.indices.firstOrNull { short[it] != long[it] } ?: short.length
                long.removeRange(mismatch, mismatch + 1) == short
            }
        }?.first
    }

    private fun qrResult(party: String, amount: Double, dialect: VoiceDialect, ms: Long): VoiceCommandResult {
        val label = if (party.isBlank()) "UPI QR" else "UPI QR for $party"
        val detail = if (amount > 0.0) "$label • ${GstInvoicePdfGenerator.formatInr(amount)}" else label
        return VoiceCommandResult(
            actionType = VoiceActionType.OPEN_UPI_QR,
            spokenReply = localized(dialect, "$detail khol raha hoon.", "$detail उघडत आहे.", "$detail thiraikiren.", "Opening $detail."),
            summaryTitle = label, summaryDetail = detail, partyName = party, amountInr = amount,
            engineBadge = "ON-DEVICE", latencyMs = ms, targetTabIndex = 0
        )
    }

    private fun isAddProductIntent(lower: String): Boolean {
        val hasAddVerb = containsAny(lower, listOf("add", "create", "list", "publish", "new ", "naya", "nayi", "daal", "dal", "jod", "navin", "pudhiya", "serkka"))
        val hasProductNoun = containsAny(lower, listOf("product", "catalog", "catalogue", "sku", "item", "maal", "porul", "storefront", "ondc"))
        val hasCurrencyAnchor = containsAny(lower, listOf("₹", "rs", "rupee", "rupaye", "rupaya", "roobai", "each", "per piece", "per unit", " at ", " @ "))
        val hasUnitAnchor = containsAny(lower, listOf("piece", "pieces", "pcs", "pc", "unit", "units", "set", "sets", "pair", "pairs", "bottle", "bottles", "box", "boxes", "kg", "kilo", "pack", "packs", "stock", "nag"))
        val hasExtractedPrice = extractPriceInr(lower) != null
        val hasExtractedStock = extractStockQty(lower) != null
        val hasQtyAndPrice = (Regex("\\b\\d+\\b").containsMatchIn(lower) && hasCurrencyAnchor) ||
            (hasExtractedPrice && hasCurrencyAnchor)
        val isVernacularProductListing = hasExtractedPrice && hasCurrencyAnchor && hasExtractedStock && hasUnitAnchor
        val isExcludedFinanceAction = containsAny(lower, listOf("udhaar", "udhar", "credit", "kadan", "expense", "kharch", "sale", "becha", "bechi", "sold", "vikle", "vitren", "bought", "kharida"))
        return !isExcludedFinanceAction &&
            !isBusinessQueryIntent(lower) &&
            ((hasAddVerb && (hasProductNoun || hasQtyAndPrice)) || isVernacularProductListing)
    }

    private fun isUpdateStockIntent(lower: String): Boolean {
        val hasStockWord = containsAny(lower, listOf("stock", "inventory", "quantity", "qty", "restock"))
        val hasMutation = containsAny(lower, listOf("update", "increase", "add", "set", "reduce", "decrease", "badha", "kam", "vadhav", "maatra", "change"))
        return hasStockWord && hasMutation && !isAddProductIntent(lower)
    }

    private fun isSettleUdhaarIntent(lower: String): Boolean {
        if (isPaymentStatusQuestion(lower)) return false
        val hasUdhaar = containsAny(lower, listOf("udhaar", "udhar", "credit", "kadan", "baki", "baaki", "due"))
        val hasClear = containsAny(lower, listOf("clear", "settle", "settled", "paid", "received", "mil gaya", "aaya", "chukta", "jama", "vasool", "bhar diya"))
        return hasUdhaar && hasClear && !isUdhaarStatusQuery(lower)
    }

    private val udhaarAmountQuestion = Regex("""\bkitn[ai]\b.*\b(?:baki|baaki|pending)\b""")
    private val misheardUdhaar = Regex("""(?<![\p{L}\p{M}])(?:udhar|udher|uddhar|उधर)(?![\p{L}\p{M}])""")
    private val namedUdhaarBalance = Regex("""^(.+?)\s*(?:\b(?:ka|ki|ke)\b|का|की|के)\s+(?=(?:kitn[ai]\s+)?(?:udhaar|udhar|credit|baaki|baki)\b)""")
    private val englishUdhaarBalance = Regex("""\b(?:udhaar|udhar|credit|balance)\s+(?:for|of)\s+(.+?)(?:\s+(?:is|still|pending|left|due)\b.*)?$""")

    internal fun isUdhaarStatusQuery(lower: String): Boolean {
        val hasUdhaarWord = containsAny(lower, listOf("udhaar", "udhar", "kadan", "khata", "baki", "baaki", "credit"))
        val isQuery = containsAny(
            lower,
            listOf(
                "status", "summary", "report", "hisab", "hisaab", "kitna", "kitni", "kiti", "evvalavu",
                "how much", "how many", "total", "pending", "balance", "kya hai", "kya status",
                "check", "show", "tell me", "batao", "bataiye", "list", "dekh", "dekho", "know", "due"
            )
        ) || lower.endsWith("?")
        val readRequest = Regex("""\bgive\s+me\b""").containsMatchIn(lower)
        return hasUdhaarWord && isQuery && (!creditAddVerb.containsMatchIn(lower) || readRequest)
    }

    private fun isAddUdhaarIntent(lower: String): Boolean {
        if (isQrCodeIntent(lower) || isPaymentStatusQuestion(lower) || isSettleUdhaarIntent(lower) || isUdhaarStatusQuery(lower)) {
            return false
        }
        val hasUdhaarWord = containsAny(lower, listOf("udhaar", "udhar", "kadan", "on credit", "credit note", "baaki likh", "baki likh"))
        val hasAddAction = creditAddVerb.containsMatchIn(lower) || containsAny(lower, listOf("chadh", "on credit"))
        val hasAmount = extractPriceInr(lower) != null || extractFirstNumber(lower) != null
        return hasUdhaarWord && (hasAddAction || hasAmount || containsAny(lower, listOf("on credit", "credit note", "baaki likh", "baki likh")))
    }

    private fun isAddSaleIntent(lower: String): Boolean {
        return containsAny(lower, listOf("sold", "becha", "bechi", "vikle", "vikri", "vitren", "sale", "bill bana", "log sale", "counter sale"))
    }

    private fun isAddExpenseIntent(lower: String): Boolean {
        return containsAny(lower, listOf("expense", "kharch", "kharcha", "bought", "kharida", "purchase", "supplier", "selavu", "electricity", "rent", "packaging bill"))
    }

    private fun isPickupOrOrderActionIntent(lower: String): Boolean {
        return containsAny(lower, listOf("pickup", "pick up", "courier", "shiprocket", "delhivery", "dispatch", "delivered", "book courier"))
    }

    private fun isBusinessQueryIntent(lower: String): Boolean {
        return containsAny(
            lower,
            listOf(
                "profit", "munafa", "nafa", "labam", "sales", "bikri", "revenue", "earning", "kamai",
                "kitna", "kiti", "evvalavu", "summary", "report", "status", "low stock", "khatam",
                "sampat", "kammi", "gst", "tax", "ocen", "credit score", "pending", "how much",
                "how many", "udhaar", "udhar", "orders", "total products", "catalog count", "my products",
                "list products", "top product", "best product", "expensive", "cheapest", "balance"
            )
        )
    }

    /**
     * Handles conversational, "how does this work?", feature explanation, and greeting queries
     * locally in <5ms so users never wait for a cloud round-trip for instant app & Edge AI answers.
     */
    private fun answerLocalHelpOrMetaQuery(
        lower: String,
        dialect: VoiceDialect,
        products: List<Product>,
        orders: List<Order>,
        ledger: List<LedgerEntry>,
        startedNs: Long
    ): EdgeTurnOutcome? {
        val ms = elapsedMs(startedNs)
        val newOrders = orders.count { it.status == "NEW" }
        val pendingUdhaarCount = ledger.count { it.entryType == "UDHAAR_GIVEN" && !it.settled }

        // 1. "How is this working?" / "How does Edge AI / Jarvis / VyaparFlow work?"
        val asksHowItWorks = containsAny(
            lower,
            listOf(
                "how is this working", "how does this work", "how it works", "how do you work",
                "how does edge", "how edge ai", "how jarvis works", "how this app works",
                "kaise kaam", "kaise chalta", "kasa chalto", "eppadi velai", "explain this",
                "tell me about this app", "what is vyaparflow", "what is edge ai", "h-ai", "edge ai"
            )
        )
        if (asksHowItWorks) {
            val spoken = localized(
                dialect,
                hi = "VyaparFlow mein do-layer hybrid AI hai. Pehla on-device Edge AI aapke phone par bina internet ke 5 millisecond mein commands, product add, udhaar, aur profit handle karta hai — aur sirf mushkil sawaalon ya photo scan ke liye Cloud Gemini use hota hai.",
                mr = "VyaparFlow madhe hybrid AI aahe. On-device Edge AI tumchya phone var 5 millisecond madhe offline kaam karte, aani phakta avghad prashnansathi Cloud Gemini vaparte.",
                ta = "VyaparFlow il hybrid AI ulladhu. On-device Edge AI ungal phone il 5 millisecond il offline aga seyalpadum; periya kelvigalukku mattum Cloud Gemini payanpadum.",
                en = "VyaparFlow runs a two-tier hybrid AI. First, our on-device Edge AI runs right on your phone in under 10 milliseconds with zero internet for store actions, multi-turn product setup, GST math, and live queries — and only escalates complex questions or camera scans to Cloud Gemini."
            )
            return EdgeTurnOutcome(
                handled = true,
                result = VoiceCommandResult(
                    actionType = VoiceActionType.BUSINESS_QUERY,
                    spokenReply = spoken,
                    summaryTitle = "How Hybrid Edge AI Works",
                    summaryDetail = "Tier 1: On-Device Edge AI (<10ms, 100% private & offline) handles voice commands, multi-turn Jarvis flows, GST HSN & store stats. Tier 2: Cloud Gemini 3.5 Flash-Lite handles photo vision & open-ended advice.",
                    engineBadge = "ON-DEVICE",
                    latencyMs = ms
                )
            )
        }

        // 2. Feature-specific explanations (Notification Center / Busy Mode / Buyer Preview / ONDC / OCEN)
        if (containsAny(lower, listOf("notification", "busy mode", "quiet", "bell", "payment clearance"))) {
            val spoken = localized(
                dialect,
                hi = "Jab aap free hote hain toh payment clear hone par turant pop-up, notification aur Soundbox bolta hai. Par jab aap kisi kaam ya Jarvis call mein busy hote hain, toh alert chupchaap Notification Center bell mein save ho jaata hai.",
                mr = "Tumhi free astana payment alert pop-up aani Soundbox bolto. Busy astana toh shantpane Notification Center madhe save hoto.",
                ta = "Neengal free aga irukkum podhu payment pop-up matrum Soundbox pesum. Busy aga irundhaal Notification Center il amaithiyaga save aagum.",
                en = "When you're idle, cleared payments trigger a pop-up banner, push alert, and Soundbox speech. If you're busy talking to Jarvis or adding a product, alerts route quietly into your Notification Center bell so nothing interrupts you."
            )
            return EdgeTurnOutcome(
                handled = true,
                result = VoiceCommandResult(
                    actionType = VoiceActionType.BUSINESS_QUERY,
                    spokenReply = spoken,
                    summaryTitle = "Smart Busy-Aware Alerts",
                    summaryDetail = "Idle -> Pop-up + Push + Soundbox. Busy (Mic/Jarvis/Studio/QR POS) -> Quietly saved in Notification Center bell.",
                    engineBadge = "ON-DEVICE",
                    latencyMs = ms
                )
            )
        }

        if (containsAny(lower, listOf("buyer preview", "green button", "ondc", "storefront"))) {
            val spoken = localized(
                dialect,
                hi = "Buyer Preview dikhata hai ki aapki dukaan ONDC aur WhatsApp buyers ko kaisi dikhegi. Green button se aap customer bankar demo UPI order bhej sakte hain jo turant Orders aur Khata mein dikhta hai.",
                mr = "Buyer Preview madhe tumche dukan grahakanna kase disate te diste. Green button varun demo UPI order pathavta yete.",
                ta = "Buyer Preview ungal kadai vaadikkaiyaalargalukku eppadi theriyum enbadhai kaattum. Green button vazhiyaga demo UPI order anuppalam.",
                en = "Buyer Preview shows how customers see your shop on ONDC and WhatsApp. Tapping the green Test Customer Order button lets you act as a buyer and send a live demo UPI order straight into your Orders and Khata tabs."
            )
            return EdgeTurnOutcome(
                handled = true,
                result = VoiceCommandResult(
                    actionType = VoiceActionType.BUSINESS_QUERY,
                    spokenReply = spoken,
                    summaryTitle = "Buyer Preview & ONDC Demo",
                    summaryDetail = "Preview your live storefront and use the green 'Test Customer Order (Demo)' button to simulate a customer paying via UPI.",
                    engineBadge = "ON-DEVICE",
                    latencyMs = ms
                )
            )
        }

        // 3. "What can you do?" / Capabilities / Help
        if (containsAny(lower, listOf("what can you do", "kya kar sakte", "help", "madad", "commands", "who are you", "kaun ho", "tu kon", "neenga yaar"))) {
            val spoken = localized(
                dialect,
                hi = "Main Jarvis hoon, aapka voice store manager! Mujhse bolein: naya product catalog mein add karo, sale ya udhaar likho, udhaar clear karo, stock update karo, UPI QR kholo, pickup book karo, ya profit aur GST poochho.",
                mr = "Mi Jarvis aahe! Navin product add kara, vikri kinva udhaar liha, udhaar clear kara, stock update kara, UPI QR ughada kinva nafa vichara.",
                ta = "Naan Jarvis! Pudhiya porul serkka, virpanai, kadan, stock update, UPI QR, courier pickup alladhu labam ketkalam.",
                en = "I'm Jarvis, your hands-free store manager. Tell me to add a product step-by-step, log a sale or Udhaar, clear Udhaar, update stock, open UPI QR, book courier pickup, or check live profit and GST."
            )
            return EdgeTurnOutcome(
                handled = true,
                result = VoiceCommandResult(
                    actionType = VoiceActionType.BUSINESS_QUERY,
                    spokenReply = spoken,
                    summaryTitle = "Jarvis Capabilities",
                    summaryDetail = "Add Product (multi-turn) • Update Stock • Log Sale/Udhaar/Expense • Clear Udhaar • Book Pickup • Open UPI QR • Live CFO & GST Q&A",
                    engineBadge = "ON-DEVICE",
                    latencyMs = ms
                )
            )
        }

        // 4. Instant Greetings ("Hi", "Hello", "Hey Jarvis", "Namaste")
        val clean = lower.replace(Regex("[^a-z\\s]"), " ").trim()
        val greetingSet = setOf("hi", "hello", "hey", "hey jarvis", "hi jarvis", "hello jarvis", "namaste", "namaskar", "vanakkam", "good morning", "good evening", "good afternoon")
        if (clean in greetingSet) {
            val spoken = localized(
                dialect,
                hi = "Namaste! Aapke store mein ${products.size} products, $newOrders naye orders aur $pendingUdhaarCount pending udhaar hain. Boliye, aaj kya kaam karna hai?",
                mr = "Namaskar! Tumchya dukanat ${products.size} products aani $newOrders navin orders aahet. Aaj kay madat karu?",
                ta = "Vanakkam! Ungal kadaiyil ${products.size} porutkal matrum $newOrders pudhiya ordergal ullana. Enna udhavi vendum?",
                en = "Hello! Your store has ${products.size} products, $newOrders new orders, and $pendingUdhaarCount pending Udhaar accounts. What would you like to do?"
            )
            return EdgeTurnOutcome(
                handled = true,
                result = VoiceCommandResult(
                    actionType = VoiceActionType.BUSINESS_QUERY,
                    spokenReply = spoken,
                    summaryTitle = "Jarvis Ready",
                    summaryDetail = "${products.size} SKUs • $newOrders New Orders • $pendingUdhaarCount Pending Udhaar — Ready for voice commands.",
                    engineBadge = "ON-DEVICE",
                    latencyMs = ms
                )
            )
        }

        return null
    }

    private fun extractProductDraftFromUtterance(
        raw: String,
        lower: String,
        dialect: VoiceDialect = VoiceDialect.HINDI
    ): JarvisPendingDraft {
        val price = extractPriceInr(lower)
        val leadingAdd = lower.takeIf { Regex("""^(?:please\s+)?(?:add|create|list)\b""").containsMatchIn(it) }
            ?.replaceFirst(Regex("""^(?:please\s+)?(?:add|create|list)\s+"""), "")
        val leadingCount = leadingAdd?.let { text ->
            val numeric = Regex("""^(\d+)\s+(?!rupees?\b|rupaye\b|inr\b)\p{L}""")
                .find(text)?.groupValues?.get(1)?.toIntOrNull()
            val tokens = tokenizeForSpokenNumbers(text)
            val words = tokens.takeWhile { it in spokenWordNumbers }
            val spoken = if (tokens.getOrNull(words.size) !in currencyAnchors) {
                parseSpokenNumberTokens(words)?.toInt()
            } else null
            numeric ?: spoken
        }
        val stock = leadingCount ?: extractStockQty(lower.replace(
            Regex("""\b(?:add|create|list|stock|qty|quantity)\s+\d+(?=\s+(?:rupees?|rupaye|inr)\b)"""), " "
        ))
        val spokenNumPattern = spokenWordNumbers.keys.joinToString("|")
        // Strip boilerplate phrases, currency/unit anchors, and spoken number words to isolate the product title
        val stripped = raw
            .replace(Regex("(?i)\\b(please|jarvis|vyaparflow|can you|i want to|want to|add|my|a|new|create|list|publish|product|item|sku|to|in|into|the|catalog|catalogue|store|ondc|karo|kar do|kardo|daalo|dalo|daal do|naya|nayi|mera|meri|mein|me|for|at|as|of|each|per|apiece|rate|price|daam|dam|kimmat|keemat|vilai|rs|inr|rupees|rupaye|rupaya|roobai|stock|qty|quantity|pieces|piece|pcs|pc|units|unit|sets|set|pairs|pair|kg|kilo|bottles|bottle|boxes|box|packs|pack|nag|hai|hain|ka|ki|ke|ye|yeh|hi|idhu)\\b"), " ")
            .replace(Regex("(?i)\\b($spokenNumPattern)\\b"), " ")
            .replace(Regex("[₹@0-9,./+-]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        val productName = if (stripped.length >= 2) {
            stripped.split(" ").joinToString(" ") { w -> w.replaceFirstChar { it.uppercaseChar() } }.take(80)
        } else ""
        val regionalName = if (productName.isNotBlank()) {
            buildVernacularName(productName, raw, dialect)
        } else ""
        val rule = matchHsnRule(if (productName.isNotBlank()) productName.lowercase(Locale.US) else lower)
        return JarvisPendingDraft(
            targetAction = VoiceActionType.ADD_PRODUCT,
            productName = productName,
            nameRegional = regionalName,
            priceInr = price,
            stockQty = stock,
            quantity = stock ?: 1,
            lowStockThreshold = 5,
            unit = rule.defaultUnit,
            category = rule.category,
            hsnCode = rule.hsn
        )
    }

    private fun buildVernacularName(
        productName: String,
        raw: String,
        dialect: VoiceDialect = VoiceDialect.HINDI
    ): String {
        val hasIndicScript = raw.any { ch -> ch.code in 0x0900..0x0D7F }
        if (hasIndicScript) return productName
        if (dialect == VoiceDialect.HINDI || dialect == VoiceDialect.MARATHI) {
            val words = productName.split(Regex("\\s+")).filter { it.isNotBlank() }
            if (words.isNotEmpty() && words.all { vernacularDevanagariMap.containsKey(it.lowercase(Locale.US)) }) {
                return words.joinToString(" ") { vernacularDevanagariMap[it.lowercase(Locale.US)] ?: it }
            }
        }
        return productName
    }

    private fun extractStockUpdateDraft(raw: String, lower: String, products: List<Product>): JarvisPendingDraft {
        val matched = products.firstOrNull { p ->
            val words = p.nameEnglish.lowercase(Locale.US).split(" ").filter { it.length >= 4 }
            lower.contains(p.nameEnglish.lowercase(Locale.US)) || words.any { lower.contains(it) }
        }
        val num = extractStockQty(lower) ?: extractFirstNumber(lower)?.toInt()
        val isSet = containsAny(lower, listOf("set ", " to ", "kar do")) && !containsAny(lower, listOf("add", "increase", "badha", "by ", "plus", "reduce", "kam"))
        val isDecrease = containsAny(lower, listOf("kam", "minus", "reduce", "decrease", "ghata"))
        return JarvisPendingDraft(
            targetAction = VoiceActionType.UPDATE_STOCK,
            productName = matched?.nameEnglish.orEmpty(),
            matchedProductId = matched?.id,
            stockDelta = if (!isSet && num != null) (if (isDecrease) -num else num) else null,
            absoluteStock = if (isSet) num else null
        )
    }

    internal fun isPaymentStatusQuestion(text: String): Boolean {
        val lower = text.lowercase(Locale.ROOT)
        val questionCues = lower.endsWith("?") ||
            Regex("""\b(did|has|have|had|is|was|whether|check\s+if|tell\s+me\s+if|kya|status)\b|कि\s*नहीं|या\s*नहीं|के\s*नहीं|का\s*क्या\s*हुआ|diya\s+kya|aaya\s+kya|hua\s+kya|ka\s*[?।]?$""").containsMatchIn(lower) ||
            Regex("""\b(or\s+not|back\s+or\s+not|paid\s+back)\b""").containsMatchIn(lower)
        val paymentWords = Regex("""(?i)\b(paid|repay|repaid|pay\s*back|send|sent|payment|settled|settle|cleared|clear|bhej|bheja|chukaya|chukta|diya|wapas|jama)\b|भेज|चुका|फेड|पाठव|जमा|परत\s*दिल""")
        val mentionsKhataOrPerson = containsAny(lower, listOf("udhaar", "udhar", "khata", "kadan", "credit", "paise", "rupaye", "rupees")) ||
            Regex("""\b(sharma|verma|gupta|singh|kumar|patel|bhai|ji|jee|grahak|customer)\b""").containsMatchIn(lower)
        return (questionCues && paymentWords.containsMatchIn(lower)) ||
            (paymentWords.containsMatchIn(lower) && mentionsKhataOrPerson && containsAny(lower, listOf("back", "wapas", "status", "or not", "check", "kya", "diya")))
    }

    private val paymentStatusWords =
        Regex("""(?i)\b(paid|repay|repaid|pay\s*back|send|sent|payment|settled|settle|cleared|clear|bhej|bheja|chukaya|chukta|diya|wapas|jama)\b|भेज|चुका|फेड|पाठव|जमा|परत\s*दिल""")

    internal fun containsPaymentLanguage(text: String): Boolean =
        paymentStatusWords.containsMatchIn(text) || Regex("""(?i)\b(udhaar|udhar|khata)\b|उधार|उधारी""").containsMatchIn(text)

    internal fun answerPaymentStatus(
        customerOrQuestion: String,
        amount: Double?,
        dialect: VoiceDialect,
        ledger: List<LedgerEntry>,
        startedNs: Long = System.nanoTime(),
        scopedParty: String? = null
    ): EdgeTurnOutcome {
        val question = partyWords(customerOrQuestion)
        val entries = ledger.filter { it.entryType == "UDHAAR_GIVEN" }
        val byCustomer = if (scopedParty != null) udhaarAccounts(entries)[scopedParty].orEmpty() else entries.filter { entry ->
            val name = partyWords(entry.partyName)
            name.isNotEmpty() && " $question ".contains(" $name ")
        }
        val matched = byCustomer.filter { amount == null || kotlin.math.abs(it.amountInr - amount) < 0.005 }
        val names = udhaarAccounts(matched).keys
        val pending = matched.filterNot { it.settled }
        val mentionedParty = if (scopedParty == null) extractPartyNameFromQuestion(customerOrQuestion) else ""
        val summary = when {
            scopedParty == "" -> localized(dialect, "Khata mein yeh naam pakka nahi mila. Customer ka poora naam bolein.", "खात्यात हे नाव निश्चित सापडले नाही. ग्राहकाचे पूर्ण नाव सांगा.", "Peyarai urudhi seiya mudiyavillai. Muzhu peyarai sollungal.", "I couldn't match that customer in Khata. Say the full name.")
            names.size > 1 -> localized(dialect, "Kaunse customer ka udhaar? Poora naam bolein.", "कोणत्या ग्राहकाचे उधार? पूर्ण नाव सांगा.", "Endha vaadikkaiyaalar? Muzhu peyarai sollungal.", "Which customer? Say the full name.")
            matched.isEmpty() -> {
                if (mentionedParty.isNotBlank()) {
                    localized(
                        dialect,
                        hi = "$mentionedParty ke naam ka koi pending udhaar Khata mein nahi mila.",
                        mr = "$mentionedParty यांच्या नावाचे कोणतेही उधार खात्यात सापडले नाही.",
                        ta = "$mentionedParty peyaril endha kadan kanakkum kidaikkavillai.",
                        en = "I found no matching Udhaar record in Khata for $mentionedParty."
                    )
                } else {
                    localized(dialect, "Is naam aur rakam ka udhaar Khata mein nahi mila.", "या नावाची आणि रकमेची उधारी खात्यात सापडली नाही.", "Indha peyar matrum thogai kanakkil kidaikkavillai.", "I found no matching Udhaar entry in Khata.")
                }
            }
            pending.isNotEmpty() -> {
                val balance = GstInvoicePdfGenerator.formatInr(pending.sumOf { it.amountInr })
                val party = pending.first().partyName
                localized(dialect, "$party ka $balance Khata mein abhi baaki hai.", "$party यांचे $balance अजून बाकी आहेत.", "$party kanakkil $balance innum niluvaiyil ullathu.", "$party still has $balance pending in Khata.")
            }
            else -> {
                val party = matched.first().partyName
                localized(dialect, "$party ka yeh udhaar Khata mein cleared hai.", "$party यांची ही उधारी खात्यात फेडलेली आहे.", "$party in indha kadan kanakkil theerkkappattathu.", "$party’s matching Udhaar is marked settled in Khata.")
            }
        }
        return EdgeTurnOutcome(
            handled = true,
            result = VoiceCommandResult(
                actionType = VoiceActionType.BUSINESS_QUERY, spokenReply = summary,
                summaryTitle = "Udhaar Payment Status", summaryDetail = summary,
                partyName = names.singleOrNull().orEmpty(), engineBadge = "KHATA", latencyMs = elapsedMs(startedNs)
            )
        )
    }

    private fun extractPartyNameFromQuestion(text: String): String {
        val patterns = listOf(
            Regex("""\b([A-Za-z]+(?:\s+ji|\s+jee)?)\s+(?:has|paid|ne|ka|ki|ke)\b""", RegexOption.IGNORE_CASE),
            Regex("""\b(?:has|did|is|check|about)\s+([A-Za-z]+(?:\s+ji|\s+jee)?)\b""", RegexOption.IGNORE_CASE)
        )
        val stopWords = setOf("has", "did", "is", "whether", "tell", "check", "my", "your", "the", "udhar", "udhaar", "paid", "back", "status", "about", "khata")
        for (p in patterns) {
            val m = p.find(text)?.groupValues?.getOrNull(1)?.trim()
            if (!m.isNullOrBlank() && m.lowercase(Locale.ROOT) !in stopWords && m.length >= 3) {
                return m.split(" ").joinToString(" ") { it.replaceFirstChar { c -> c.uppercaseChar() } }
            }
        }
        return ""
    }

    private val devanagariToLatinNames = mapOf(
        "शर्मा" to "sharma", "वर्मा" to "verma", "गुप्ता" to "gupta", "मिश्रा" to "mishra",
        "सिंह" to "singh", "यादव" to "yadav", "पटेल" to "patel", "जोशी" to "joshi",
        "पाटिल" to "patil", "देशमुख" to "deshmukh", "जैन" to "jain", "अग्रवाल" to "agarwal"
    )

    private fun partyWords(value: String): String = value.lowercase(Locale.ROOT)
        .replace(Regex("""(?<=[\p{L}\p{M}])(?:ji|jee|जी)(?![\p{L}\p{M}\p{N}])"""), "")
        .replace(Regex("""[^\p{L}\p{M}\p{N}]+"""), " ")
        .split(' ').filter { it.isNotBlank() && it !in setOf("ji", "jee", "जी") }
        .joinToString(" ") { token ->
            devanagariToLatinNames[token] ?: if (android.os.Build.VERSION.SDK_INT >= 29 && token.any { it in 'ऀ'..'ॿ' }) {
                android.icu.text.Transliterator.getInstance("Devanagari-Latin").transliterate(token)
                    .replace("ś", "sh").replace("ṣ", "sh").let {
                        android.icu.text.Transliterator.getInstance("Latin-ASCII").transliterate(it)
                    }
            } else token
        }

    private fun extractSettleUdhaarDraft(raw: String, lower: String, ledger: List<LedgerEntry>): JarvisPendingDraft? {
        val pendingList = ledger.filter { it.entryType == "UDHAAR_GIVEN" && !it.settled }
        if (pendingList.isEmpty()) return null
        val matched = pendingList.firstOrNull { entry ->
            val tokens = entry.partyName.lowercase(Locale.US).split(" ", "(", ")").filter { it.length >= 3 }
            tokens.any { lower.contains(it) }
        } ?: pendingList.first()
        val mode = detectPaymentMode(lower, defaultMode = "UPI")
        return JarvisPendingDraft(
            targetAction = VoiceActionType.SETTLE_UDHAAR,
            partyName = matched.partyName,
            amountInr = matched.amountInr,
            paymentMode = mode,
            matchedLedgerId = matched.id
        )
    }

    private fun creditCustomerName(name: String): String = name.trim().replace(Regex("""\s+"""), " ")
        .takeIf { it.length <= 60 && it.any(Char::isLetter) && creditName.matches(it) && it.lowercase(Locale.ROOT) !in unclearCreditNames }
        .orEmpty().split(' ').joinToString(" ") { it.replaceFirstChar(Char::titlecase) }

    private fun extractUdhaarDraft(raw: String, lower: String): JarvisPendingDraft {
        val amount = extractPriceInr(lower) ?: extractFirstNumber(lower)
        val afterCurrency = raw.replace(creditAmountPrefix, "").trim()
        val ambiguous = Regex("""(?i)^(?:dal|daal)\s+""").containsMatchIn(afterCurrency)
        val clean = afterCurrency.replace(Regex("""(?i)^(?:add|likh|likho|dalo|daalo|record|log|enter|give)\s+"""), "")
        val party = if (ambiguous) "" else creditParty.find(clean)?.groupValues?.get(1) ?: extractPartyName(clean)
        return JarvisPendingDraft(
            targetAction = VoiceActionType.ADD_UDHAAR,
            partyName = creditCustomerName(party),
            amountInr = amount,
            paymentMode = "UDHAAR",
            description = raw.take(120)
        )
    }

    private fun extractSaleDraft(raw: String, lower: String, products: List<Product>): JarvisPendingDraft {
        val amount = extractPriceInr(lower) ?: extractLargestNumber(lower)
        val qty = extractQuantity(lower)
        val mode = detectPaymentMode(lower, defaultMode = "UPI")
        val matchedProduct = products.firstOrNull { p ->
            val tokens = p.nameEnglish.lowercase(Locale.US).split(" ").filter { it.length >= 4 }
            lower.contains(p.nameEnglish.lowercase(Locale.US)) || tokens.any { lower.contains(it) }
        }
        val party = extractPartyName(raw)
        return JarvisPendingDraft(
            targetAction = VoiceActionType.ADD_SALE,
            partyName = party.ifBlank { "Walk-in Customer" },
            productName = matchedProduct?.nameEnglish ?: "",
            matchedProductId = matchedProduct?.id,
            quantity = qty,
            amountInr = amount ?: matchedProduct?.let { it.priceInr * qty },
            paymentMode = mode,
            hsnCode = matchedProduct?.hsnCode ?: "6205",
            gstRatePercent = matchedProduct?.gstRatePercent?.toInt() ?: 5
        )
    }

    private fun extractExpenseDraft(raw: String, lower: String): JarvisPendingDraft {
        val amount = extractPriceInr(lower) ?: extractFirstNumber(lower)
        val mode = detectPaymentMode(lower, defaultMode = "UPI")
        val party = extractPartyName(raw).ifBlank {
            when {
                lower.contains("electric") || lower.contains("bijli") -> "Electricity Bill"
                lower.contains("rent") || lower.contains("kiraya") -> "Shop Rent"
                lower.contains("pack") || lower.contains("box") -> "Packaging Supplier"
                else -> "Shop Supplier"
            }
        }
        return JarvisPendingDraft(
            targetAction = VoiceActionType.ADD_EXPENSE,
            partyName = party,
            amountInr = amount,
            paymentMode = mode,
            description = raw.take(120)
        )
    }

    private fun answerLocalBusinessQuery(
        lower: String,
        dialect: VoiceDialect,
        products: List<Product>,
        orders: List<Order>,
        ledger: List<LedgerEntry>,
        startedNs: Long
    ): EdgeTurnOutcome {
        val ms = elapsedMs(startedNs)
        val sales = ledger.filter { it.entryType == "SALE" }.sumOf { it.amountInr }
        val expenses = ledger.filter { it.entryType == "PURCHASE" || it.entryType == "EXPENSE" }.sumOf { it.amountInr }
        val profit = GstCalculator.round2(sales - expenses)
        val pendingUdhaar = ledger.filter { it.entryType == "UDHAAR_GIVEN" && !it.settled }
        val totalUdhaar = pendingUdhaar.sumOf { it.amountInr }
        val gst = ledger.filter { it.entryType == "SALE" }.sumOf { it.gstAmountInr }
        val lowStock = products.filter { it.isLowStock() }
        val newOrders = orders.filter { it.status == "NEW" }

        val lowStockText = if (lowStock.isEmpty()) "none" else lowStock.take(3).joinToString(", ") { "${it.nameEnglish} (${it.stockQty} left)" }
        val openAccounts = udhaarAccounts(pendingUdhaar)
        val udhaarTop = openAccounts.entries.take(2).joinToString(", ") { (party, rows) ->
            "$party ${GstInvoicePdfGenerator.formatInr(rows.sumOf { it.amountInr })}"
        }

        val (title, detail, spoken) = when {
            containsAny(lower, listOf("udhaar", "udhar", "kadan", "baki", "baaki", "due")) && !containsAny(lower, listOf("profit", "sales")) -> {
                val total = GstInvoicePdfGenerator.formatInr(totalUdhaar)
                val count = openAccounts.size
                val sp = localized(
                    dialect,
                    hi = "Kul pending udhaar $total hai ($count khate). ${if (udhaarTop.isNotBlank()) "Mukhya: $udhaarTop." else "Sab clear hai!"}",
                    mr = "Ekun udhaar $total aahe ($count khate). $udhaarTop.",
                    ta = "Mottha kadan baaki $total ($count kanakkugal).",
                    en = "Total pending Udhaar is $total across $count accounts${if (udhaarTop.isNotBlank()) ": $udhaarTop" else ""}."
                )
                Triple("Pending Udhaar Summary", "Total: $total ($count accounts) • $udhaarTop", sp)
            }

            containsAny(lower, listOf("low stock", "khatam", "sampat", "kammi")) && !containsAny(lower, listOf("profit", "sales", "labam", "nafa")) -> {
                val sp = localized(
                    dialect,
                    hi = "${lowStock.size} items low stock mein hain: $lowStockText.",
                    mr = "${lowStock.size} vastu low stock madhe aahet: $lowStockText.",
                    ta = "${lowStock.size} porutkal stock kammiya irukku: $lowStockText.",
                    en = "${lowStock.size} products are running low on stock: $lowStockText."
                )
                Triple("Low Stock Watchlist", "${lowStock.size} SKUs <= 5 units: $lowStockText", sp)
            }

            containsAny(lower, listOf("gst", "tax")) -> {
                val sp = localized(
                    dialect,
                    hi = "Abhi tak kul ${gst.toInt()} rupaye GST collect hua hai (CGST ${(gst / 2).toInt()} aur SGST ${(gst / 2).toInt()} rupaye).",
                    mr = "Aata paryant ekun ${gst.toInt()} rupaye GST jama zale aahe.",
                    ta = "Idhuvarai mottham ${gst.toInt()} roobai GST vasool aagiyulladhu.",
                    en = "Total GST collected so far is ${GstInvoicePdfGenerator.formatInr(gst)} (CGST ${GstInvoicePdfGenerator.formatInr(gst / 2)} + SGST ${GstInvoicePdfGenerator.formatInr(gst / 2)})."
                )
                Triple("Live GST Summary", "Output GST: ${GstInvoicePdfGenerator.formatInr(gst)} on ${GstInvoicePdfGenerator.formatInr(sales)} sales", sp)
            }

            containsAny(lower, listOf("total products", "how many products", "how many items", "my products", "list products", "catalog count")) -> {
                val topNames = products.take(4).joinToString(", ") { "${it.nameEnglish} (₹${it.priceInr.toInt()})" }
                val sp = localized(
                    dialect,
                    hi = "Aapke catalog mein kul ${products.size} products hain${if (topNames.isNotBlank()) ": $topNames" else ""}.",
                    mr = "Tumchya catalog madhe ekun ${products.size} products aahet: $topNames.",
                    ta = "Ungal catalog il mottham ${products.size} porutkal ullana: $topNames.",
                    en = "You have ${products.size} products in your catalog${if (topNames.isNotBlank()) ", including $topNames" else ""}."
                )
                Triple("Catalog Overview", "${products.size} total SKUs • ${lowStock.size} low stock", sp)
            }

            containsAny(lower, listOf("how many orders", "new orders", "pending orders")) -> {
                val sp = localized(
                    dialect,
                    hi = "Abhi kul ${orders.size} orders hain, jinmein se ${newOrders.size} naye orders pickup ke liye pending hain.",
                    mr = "Ekun ${orders.size} orders aahet, tyapaiki ${newOrders.size} navin orders pending aahet.",
                    ta = "Mottham ${orders.size} ordergal ullana, adhil ${newOrders.size} pudhiya ordergal pickup ku kaathirukkindrana.",
                    en = "You have ${orders.size} total orders, with ${newOrders.size} new orders awaiting courier pickup."
                )
                Triple("Live Orders Count", "${newOrders.size} New • ${orders.size} Total Orders", sp)
            }

            else -> {
                val sp = localized(
                    dialect,
                    hi = "Aapki kul bikri ${sales.toInt()} rupaye, net profit ${profit.toInt()} rupaye, pending udhaar ${totalUdhaar.toInt()} rupaye aur ${newOrders.size} naye orders hain. Low stock: $lowStockText.",
                    mr = "Tumchi ekun vikri ${sales.toInt()} rupaye, nafa ${profit.toInt()} rupaye aani udhaar ${totalUdhaar.toInt()} rupaye aahe. Low stock: $lowStockText.",
                    ta = "Mottha virpanai ${sales.toInt()} roobai, labam ${profit.toInt()} roobai, kadan ${totalUdhaar.toInt()} roobai. Low stock: $lowStockText.",
                    en = "Sales: ${GstInvoicePdfGenerator.formatInr(sales)}, Net Profit: ${GstInvoicePdfGenerator.formatInr(profit)}, Pending Udhaar: ${GstInvoicePdfGenerator.formatInr(totalUdhaar)}, ${newOrders.size} new orders. Low stock: $lowStockText."
                )
                Triple(
                    "Live Store CFO Snapshot",
                    "Sales ${GstInvoicePdfGenerator.formatInr(sales)} • Profit ${GstInvoicePdfGenerator.formatInr(profit)} • Udhaar ${GstInvoicePdfGenerator.formatInr(totalUdhaar)} • Low Stock: ${lowStock.size}",
                    sp
                )
            }
        }

        return EdgeTurnOutcome(
            handled = true,
            result = VoiceCommandResult(
                actionType = VoiceActionType.BUSINESS_QUERY,
                spokenReply = spoken,
                summaryTitle = title,
                summaryDetail = detail,
                partyName = if (title == "Pending Udhaar Summary") openAccounts.keys.singleOrNull().orEmpty() else "",
                engineBadge = if (title == "Pending Udhaar Summary") "KHATA" else "ON-DEVICE",
                latencyMs = ms
            )
        )
    }

    // --- LOW-LEVEL PARSING UTILITIES ---

    private fun isAffirmative(lower: String): Boolean {
        val clean = lower.replace(Regex("""[^\p{L}\p{M}\p{N}]+"""), " ").trim()
        return clean in affirmativeWords || clean in setOf(
            "ha", "ha likto", "haan likho", "haan likh do", "ha likh do",
            "हाँ", "हां", "हाँ जी", "हां जी", "हाँ लिख दो", "हाँ लिखो", "हां लिख दो",
            "हो", "होय", "हो करा", "ஆம்", "ஆமாம்"
        )
    }

    private fun isNegative(lower: String): Boolean {
        if (lower.trimEnd(' ', '.', '!', '।') in setOf("नहीं", "नही", "नहीं जी", "नको", "नको करा", "வேண்டாம்", "இல்லை")) return true
        val clean = lower.replace(Regex("[^a-z0-9\\s]"), " ").trim()
        if (clean in negativeWords) return true
        val words = clean.split(Regex("\\s+"))
        return words.size <= 4 && words.any { it in negativeWords }
    }

    private fun matchHsnRule(lower: String): HsnRule {
        return hsnRules.firstOrNull { rule -> rule.keywords.any { kw -> lower.contains(kw) } }
            ?: HsnRule(emptyList(), "General", "9997", 12, 12, 1000.0, "piece")
    }

    private fun extractPriceInr(lower: String): Double? {
        // 1. Numeric currency-anchored numbers first: "₹800", "rs 800", "800 rupaye", "price 1200", "at 800 each"
        val currencyPatterns = listOf(
            Regex("(?:₹|rs\\.?|inr|price|daam|dam|kimmat|keemat|vilai|rate)\\s*(\\d+(?:,\\d+)*(?:\\.\\d+)?)"),
            Regex("(\\d+(?:,\\d+)*(?:\\.\\d+)?)\\s*(?:rupaye|rupees|rupee|rupaya|rs\\.?|roobai|inr|each|apiece|ka|ki)"),
            Regex("(?:at|@|for)\\s*(?:₹|rs\\.?|inr)?\\s*(\\d+(?:,\\d+)*(?:\\.\\d+)?)")
        )
        for (pattern in currencyPatterns) {
            pattern.find(lower)?.groupValues?.getOrNull(1)?.replace(",", "")?.toDoubleOrNull()?.let {
                if (it > 0.0) return it
            }
        }
        // 2. Spoken Indian number anchored to currency words (e.g., "aath sau pachas rupaye" -> 850.0)
        extractSpokenNumberBeforeAnchors(lower, currencyAnchors)?.let { if (it > 0.0) return it }
        // 3. Spoken Indian number following price prefixes (e.g., "daam aath sau", "price paanch sau")
        extractSpokenNumberAfterPrefixes(lower, pricePrefixes)?.let { if (it > 0.0) return it }
        // 4. Fallback: only if there's no stock anchor swallowing the single spoken number
        if (extractSpokenNumberBeforeAnchors(lower, stockUnitAnchors) != null) return null
        return parseSpokenNumber(lower)
    }

    private fun extractStockQty(lower: String): Int? {
        val stockPatterns = listOf(
            Regex("(\\d+)\\s*(?:pieces|piece|pcs|pc|units|unit|sets|set|pairs|pair|bottles|bottle|boxes|box|kg|kilo|stock|packs|pack|nag)"),
            Regex("(?:stock|qty|quantity|add|increase|badha|set|list|create)\\s*(?:of|to|by|mein|me)?\\s*(\\d+)")
        )
        for (pattern in stockPatterns) {
            pattern.find(lower)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let {
                if (it >= 0) return it
            }
        }
        // Spoken vernacular quantity immediately before unit (e.g., "bees piece" -> 20, "pandrah set" -> 15)
        extractSpokenNumberBeforeAnchors(lower, stockUnitAnchors)?.toInt()?.let {
            if (it >= 0) return it
        }
        // Spoken vernacular quantity after stock prefix (e.g., "stock pachis", "quantity bees")
        extractSpokenNumberAfterPrefixes(lower, stockPrefixes)?.toInt()?.let {
            if (it >= 0) return it
        }
        return null
    }

    private fun extractQuantity(lower: String): Int {
        val m = Regex("(\\d+)\\s*(?:x|piece|pieces|pcs|kurta|saree|set|pair|bottle|kg|kilo|bag|diya|chappal)").find(lower)
        m?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { return it.coerceIn(1, 500) }
        extractSpokenNumberBeforeAnchors(lower, stockUnitAnchors)?.toInt()?.let { return it.coerceIn(1, 500) }
        return 1
    }

    private fun extractFirstNumber(lower: String): Double? {
        Regex("(\\d+(?:,\\d+)*(?:\\.\\d+)?)").find(lower)?.groupValues?.getOrNull(1)
            ?.replace(",", "")?.toDoubleOrNull()?.let { return it }
        return parseSpokenNumber(lower)
    }

    private fun extractLargestNumber(lower: String): Double? {
        val nums = Regex("(\\d+(?:,\\d+)*(?:\\.\\d+)?)").findAll(lower)
            .mapNotNull { it.groupValues[1].replace(",", "").toDoubleOrNull() }
            .toList()
        return nums.maxOrNull() ?: parseSpokenNumber(lower)
    }

    private fun tokenizeForSpokenNumbers(lower: String): List<String> =
        lower.replace(Regex("[^a-z0-9\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }

    private fun isSpokenNumberTokenAt(tokens: List<String>, index: Int): Boolean {
        val token = tokens.getOrNull(index) ?: return false
        if (!spokenWordNumbers.containsKey(token)) return false
        if (token == "do" && index > 0 && tokens[index - 1] in doVerbPrefixes) return false
        return true
    }

    private fun extractSpokenNumberBeforeAnchors(lower: String, anchors: Set<String>): Double? {
        val tokens = tokenizeForSpokenNumbers(lower)
        for (i in tokens.indices) {
            if (tokens[i] !in anchors) continue
            val collected = mutableListOf<String>()
            var j = i - 1
            while (j >= 0 && isSpokenNumberTokenAt(tokens, j)) {
                collected.add(tokens[j])
                j--
            }
            if (collected.isNotEmpty()) {
                parseSpokenNumberTokens(collected.asReversed())?.let { return it }
            }
        }
        return null
    }

    private fun extractSpokenNumberAfterPrefixes(lower: String, prefixes: Set<String>): Double? {
        val tokens = tokenizeForSpokenNumbers(lower)
        val connectors = setOf("is", "of", "to", "by", "ko", "ka", "ki", "mein", "me", "rs", "inr")
        for (i in tokens.indices) {
            if (tokens[i] !in prefixes) continue
            var j = i + 1
            while (j < tokens.size && tokens[j] in connectors) j++
            val collected = mutableListOf<String>()
            while (j < tokens.size && isSpokenNumberTokenAt(tokens, j)) {
                collected.add(tokens[j])
                j++
            }
            if (collected.isNotEmpty()) {
                parseSpokenNumberTokens(collected)?.let { return it }
            }
        }
        return null
    }

    private fun parseSpokenNumber(lower: String): Double? {
        val tokens = tokenizeForSpokenNumbers(lower)
        val firstRun = mutableListOf<String>()
        for (i in tokens.indices) {
            if (isSpokenNumberTokenAt(tokens, i)) {
                firstRun.add(tokens[i])
            } else if (firstRun.isNotEmpty()) {
                break
            }
        }
        return parseSpokenNumberTokens(firstRun)
    }

    private fun parseSpokenNumberTokens(tokens: List<String>): Double? {
        var total = 0
        var current = 0
        var found = false
        for (t in tokens) {
            val v = spokenWordNumbers[t] ?: continue
            found = true
            when {
                v == 1000 -> {
                    current = if (current == 0) 1000 else current * 1000
                    total += current
                    current = 0
                }
                v == 100 -> {
                    current = if (current == 0) 100 else current * 100
                }
                else -> current += v
            }
        }
        val res = total + current
        return if (found && res > 0) res.toDouble() else null
    }

    private fun extractPartyName(raw: String): String {
        val patterns = listOf(
            Regex("^([A-Za-z][A-Za-z\\s]{1,28})\\s+(?:ko|ke naam|ka|ki|la|ku|chya navavar|peyaril|kanakkil)\\b", RegexOption.IGNORE_CASE),
            Regex("\\b(?:to|for|from)\\s+([A-Za-z][A-Za-z\\s]{1,28}?)(?:\\s+(?:for|on|via|worth|rupees|rupaye|upi|cash|udhaar|\\d)|$)", RegexOption.IGNORE_CASE)
        )
        for (p in patterns) {
            val found = p.find(raw)?.groupValues?.getOrNull(1)?.trim()
            if (!found.isNullOrBlank() && !containsAny(found.lowercase(Locale.US), listOf("add", "sold", "log", "record", "new", "clear", "settle"))) {
                return found.split(" ").joinToString(" ") { w -> w.replaceFirstChar { it.uppercaseChar() } }.take(50)
            }
        }
        return ""
    }

    private fun extractCleanProductTitle(raw: String): String {
        val cleaned = raw
            .replace(Regex("(?i)\\b(ye|yeh|hi|idhu|this is|name is|naam|product|hai|aahe|irukku|price|rs|inr|rupaye|rupees|roobai|stock|pieces|piece|pcs|mein|madhe|ka|ki)\\b"), " ")
            .replace(Regex("[₹0-9,]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        return cleaned.ifBlank { raw.trim() }
            .split(" ")
            .take(6)
            .joinToString(" ") { w -> w.replaceFirstChar { it.uppercaseChar() } }
            .take(80)
    }

    private fun extractVariants(raw: String): List<String> {
        val found = mutableListOf<String>()
        listOf("XS", "S", "M", "L", "XL", "XXL").forEach { sz ->
            if (Regex("\\b$sz\\b", RegexOption.IGNORE_CASE).containsMatchIn(raw)) found.add(sz)
        }
        listOf("Red", "Green", "Blue", "Gold", "Maroon", "White", "Black", "Yellow", "Saffron").forEach { col ->
            if (raw.contains(col, ignoreCase = true)) found.add(col)
        }
        return found.distinct().take(6)
    }

    private fun detectPaymentMode(lower: String, defaultMode: String): String = when {
        containsAny(lower, listOf("upi", "gpay", "phonepe", "paytm", "qr", "online")) -> "UPI"
        containsAny(lower, listOf("cash", "nakad", "rokh")) -> "CASH"
        containsAny(lower, listOf("bank", "neft", "imps", "card")) -> "BANK"
        containsAny(lower, listOf("udhaar", "udhar", "credit", "kadan")) -> "UDHAAR"
        else -> defaultMode
    }

    private fun extractPickupSlot(lower: String): String = when {
        containsAny(lower, listOf("aaj", "today", "shaam", "evening", "4")) -> "Today 4:00 PM"
        containsAny(lower, listOf("2 pm", "afternoon", "dopahar")) -> "Tomorrow 2:00 PM"
        else -> "Tomorrow 10:00 AM"
    }

    private fun containsAny(text: String, keywords: List<String>): Boolean =
        keywords.any { text.contains(it) }

    private fun elapsedMs(startNs: Long): Long =
        ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)

    private fun localized(
        dialect: VoiceDialect,
        hi: String,
        mr: String,
        ta: String,
        en: String
    ): String = when (dialect) {
        VoiceDialect.HINDI -> hi
        VoiceDialect.MARATHI -> mr
        VoiceDialect.TAMIL -> ta
        VoiceDialect.ENGLISH_IN -> en
    }
}
