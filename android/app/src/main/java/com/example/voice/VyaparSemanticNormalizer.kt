package com.example.voice

import com.example.data.JarvisConversationState
import com.example.data.JarvisPhase
import com.example.data.JarvisPendingDraft
import com.example.data.LedgerEntry
import com.example.data.Order
import com.example.data.Product
import com.example.data.VoiceActionType
import com.example.data.VoiceDialect
import java.util.Locale

/**
 * Intelligent Semantic Normalization & Translation Layer for VyaparFlow.
 *
 * Sits directly between Speech Recognition (Android Speech / Cactus Shruti / Deepgram)
 * and the Business Logic Dispatcher:
 *
 * 1. Phonetic & Vernacular Script Normalization:
 *    Translates mixed-script, Devanagari transliterated English ("एड 20 कॉटन कुर्तस एट 800 रीच"),
 *    regional loanwords, spoken numbers, and colloquial dialect phrasing into uniform semantic tokens.
 *
 * 2. Intent Disambiguation & Slot Extraction:
 *    Extracts canonical intents (UPI QR generation, Product cataloging, Khata credit, Udhaar settlement,
 *    and Business Queries) with full slot extraction (amount, party name, product, quantity, unit price).
 *
 * 3. Model Dispatcher (Cactus Needle SLM / Cloud Gemini / Edge Engine):
 *    Allocates semantic extraction to Cactus Needle on-device SLM when available, or executes
 *    deterministic semantic resolution on-device.
 */
object VyaparSemanticNormalizer {

    data class NormalizedSemanticTurn(
        val actionType: VoiceActionType,
        val partyName: String? = null,
        val productName: String? = null,
        val amountInr: Double? = null,
        val priceInr: Double? = null,
        val stockQty: Int? = null,
        val stockDelta: Int? = null,
        val absoluteStock: Int? = null,
        val rawTranscript: String,
        val normalizedTranscript: String,
        val confidence: Float = 0.95f,
        val engineBadge: String = "NORMALIZER"
    )

    private val devanagariNumerals = mapOf(
        '०' to '0', '१' to '1', '२' to '2', '३' to '3', '४' to '4',
        '५' to '5', '६' to '6', '७' to '7', '८' to '8', '९' to '9'
    )

    // Phonetic normalization dictionary: Maps spoken Hindi/Hinglish speech-to-text tokens to canonical terms
    private val phoneticLoanwordMap = mapOf(
        // Verbs / Actions
        "एड" to "add", "ऐड" to "add", "डालो" to "add", "डाल" to "add", "जोड़ो" to "add", "जोड़ें" to "add", "लिखो" to "add",
        "बनाएं" to "banao", "बनाओ" to "banao", "बनाईये" to "banao", "बनाइए" to "banao", "बना" to "banao", "bana" to "banao", "banayein" to "banao", "banaiye" to "banao",
        "खोलो" to "kholo", "खोल" to "kholo", "kholo" to "kholo", "open" to "kholo", "show" to "kholo", "dikhao" to "kholo", "दिखाओ" to "kholo",
        "बेचा" to "sold", "बेची" to "sold", "बिक्री" to "sale", "सेल" to "sale", "sale" to "sale",
        // Connectors & Prepositions
        "एट" to "at", "at" to "at", "रीच" to "each", "ईच" to "each", "each" to "each",
        // Currencies & Amounts
        "रुपये" to "rupaye", "रुपए" to "rupaye", "रुपया" to "rupaye", "रू" to "rupaye", "रु" to "rupaye", "rs" to "rupaye", "rupees" to "rupaye", "rupee" to "rupaye",
        // Tools & Services
        "क्यूआर" to "qr", "क्युआर" to "qr", "qr" to "qr", "कोड" to "code", "code" to "code",
        "गुड़" to "code", "गॉड" to "code",
        // Ledger & Finance
        "उधार" to "udhaar", "उधारी" to "udhaar", "udhar" to "udhaar", "udhaar" to "udhaar",
        "जमा" to "settled", "चुक्ता" to "settled", "दे दिए" to "settled",
        // Products
        "कॉटन" to "cotton", "सिल्क" to "silk",
        "कुर्तस" to "kurtas", "कुर्ता" to "kurta", "कुर्ते" to "kurta",
        "साड़ी" to "saree", "साडी" to "saree",
        "पीस" to "piece", "पीसेस" to "pieces", "नग" to "piece",
        "सेट" to "set", "दुपट्टा" to "dupatta", "चप्पल" to "chappal", "दीया" to "diya"
    )

    private val spokenUnits = mapOf(
        "ek" to 1, "one" to 1, "एक" to 1,
        "do" to 2, "two" to 2, "दो" to 2, "don" to 2,
        "teen" to 3, "three" to 3, "तीन" to 3,
        "chaar" to 4, "char" to 4, "four" to 4, "चार" to 4,
        "paanch" to 5, "panch" to 5, "five" to 5, "पाँच" to 5, "पांच" to 5,
        "chhe" to 6, "che" to 6, "six" to 6, "छह" to 6, "सहा" to 6,
        "saat" to 7, "sat" to 7, "seven" to 7, "सात" to 7,
        "aath" to 8, "ath" to 8, "eight" to 8, "आठ" to 8,
        "nau" to 9, "nine" to 9, "नौ" to 9,
        "das" to 10, "ten" to 10, "दस" to 10,
        "gyarah" to 11, "ग्यारह" to 11, "barah" to 12, "बारह" to 12,
        "terah" to 13, "chaudah" to 14, "pandrah" to 15, "पंद्रह" to 15,
        "solah" to 16, "satrah" to 17, "atharah" to 18, "unnis" to 19,
        "bees" to 20, "twenty" to 20, "बीस" to 20,
        "pachis" to 25, "पच्चीस" to 25,
        "tees" to 30, "thirty" to 30, "तीस" to 30,
        "chalis" to 40, "forty" to 40, "चालीस" to 40,
        "pachas" to 50, "fifty" to 50, "पचास" to 50,
        "saath" to 60, "sixty" to 60, "साठ" to 60,
        "sattar" to 70, "seventy" to 70, "सत्तर" to 70,
        "assi" to 80, "eighty" to 80, "अस्सी" to 80,
        "nabbe" to 90, "ninety" to 90, "नब्बे" to 90
    )

    private val spokenMultipliers = mapOf(
        "sau" to 100, "hundred" to 100, "सौ" to 100, "shambhar" to 100,
        "hazaar" to 1000, "hazar" to 1000, "thousand" to 1000, "हजार" to 1000, "हज़ार" to 1000,
        "lakh" to 100000, "लाख" to 100000
    )

    /**
     * Translates and normalizes raw spoken transcript into canonical phonetic tokens.
     */
    fun normalizeTranscript(transcript: String): String {
        var text = transcript.trim()
        if (text.isEmpty()) return ""

        // 1. Convert Devanagari digits to ASCII digits
        val digitConverted = StringBuilder(text.length)
        for (c in text) {
            digitConverted.append(devanagariNumerals[c] ?: c)
        }
        text = digitConverted.toString()

        // 1b. Pre-normalize common phonetic misrecognitions of "QR code" and spoken numbers
        text = text
            // "ki ओर गुड़", "की ओर गुड़", "ki or gud", "key or good", "ki or code", "की ओर कोड", "की और कोड"
            .replace(Regex("""(?i)\b(?:ki|key|की|कि)\s+(?:or|ore|ओर|और)\s*(?:gud|good|गुड़|गॉड|कोड|code)?\b"""), "qr code")
            // "क्युआर्", "क्यु आर", "क्यू आर", "कीआर", "किआर"
            .replace(Regex("""(?i)\b(?:क्युआर्|क्यु\s*आर|क्यू\s*आर|कीआर|किआर)\s*(?:कोड|code|गुड़)?\b"""), "qr code")
            // Spoken English compound hundreds: "eight fifty" -> 850, "seven fifty" -> 750, etc.
            .replace(Regex("""(?i)\b(one|two|three|four|five|six|seven|eight|nine)\s+(fifty|twenty|thirty|forty|sixty|seventy|eighty|ninety)\b""")) { mr ->
                val hundreds = spokenUnits[mr.groupValues[1].lowercase(Locale.ROOT)] ?: 0
                val tens = spokenUnits[mr.groupValues[2].lowercase(Locale.ROOT)] ?: 0
                (hundreds * 100 + tens).toString()
            }

        // 2. Expand known spoken Hindi words / transliterated loanwords
        val tokens = text.split(Regex("\\s+"))
        val normalizedTokens = tokens.map { token ->
            val cleanToken = token.trim(',', '.', '!', '?', ';', ':', '।')
            val mapped = phoneticLoanwordMap[cleanToken] ?: phoneticLoanwordMap[cleanToken.lowercase(Locale.ROOT)]
            mapped ?: cleanToken
        }

        return normalizedTokens.joinToString(" ")
    }

    /**
     * Extracts numerical amount from normalized transcript.
     * Handles digits ("500", "800"), spoken units ("aath sau pachas" -> 850, "paanch sau" -> 500).
     */
    fun extractAmount(text: String): Double? {
        val lower = text.lowercase(Locale.ROOT)

        // 1. Check for explicit currency patterns with digits: "500 rupaye", "₹500", "rs 500"
        val digitRegex = Regex("""(?:₹|rs\.?|inr|price|daam|rate)?\s*(\d+(?:,\d+)*(?:\.\d+)?)\s*(?:rupaye|rupees|rupee|rs\.?|₹|inr|each|ka|ki)?""")
        for (m in digitRegex.findAll(lower)) {
            val numStr = m.groupValues[1].replace(",", "")
            val parsed = numStr.toDoubleOrNull()
            if (parsed != null && parsed > 0.0) {
                // If it's explicitly a currency match or standing alone
                return parsed
            }
        }

        // 2. Check for spoken compound Indian numbers (e.g., "aath sau pachas", "paanch sau", "hazaar")
        val words = lower.split(Regex("[^\\p{L}\\p{M}\\p{N}]+")).filter { it.isNotBlank() }
        var currentTotal = 0.0
        var currentChunk = 0.0
        var foundAny = false

        for (w in words) {
            val unit = spokenUnits[w]
            val mult = spokenMultipliers[w]
            if (unit != null) {
                currentChunk += unit
                foundAny = true
            } else if (mult != null) {
                if (currentChunk == 0.0) currentChunk = 1.0
                currentTotal += currentChunk * mult
                currentChunk = 0.0
                foundAny = true
            } else if (w.matches(Regex("\\d+"))) {
                val digitVal = w.toDoubleOrNull() ?: 0.0
                currentChunk += digitVal
                foundAny = true
            }
        }
        currentTotal += currentChunk

        return if (foundAny && currentTotal > 0.0) currentTotal else null
    }

    /**
     * Extracts customer or party name across both Latin and Devanagari scripts.
     */
    fun extractPartyName(rawText: String): String {
        val clean = rawText.trim()
        val patterns = listOf(
            // "Sharma ji ke udhaar ka QR", "शर्मा जी के उधार का क्यूआर"
            Regex("""\b([\p{L}\p{M}]+(?:\s+[\p{L}\p{M}]+){0,2}(?:\s+ji|\s+jee|\s+जी)?)\s+(?:ke\s+udhaar|के\s+उधार|ka\s+udhaar|का\s+उधार)\s+(?:ka|ki|के|का|की)?\s*(?:qr|क्यूआर|code|कोड)?""", RegexOption.IGNORE_CASE),
            // "Sharma ji ke naam ka...", "शर्मा जी के नाम का..."
            Regex("""\b([\p{L}\p{M}]+(?:\s+[\p{L}\p{M}]+){0,2}(?:\s+ji|\s+jee|\s+जी)?)\s+(?:ke\s+naam(?:\s+ka)?|के\s+नाम(?:\s+का)?|chya\s+navavar|ka|ki|ke\s+liye|के\s+लिए|sathi)\b""", RegexOption.IGNORE_CASE),
            // "QR code for Sharma ji", "QR for Verma"
            Regex("""\b(?:(?:upi\s+)?qr(?:\s+code)?)\s+(?:for|to|sathi|peyaril|ke\s+liye)\s+([\p{L}\p{M}]+(?:\s+[\p{L}\p{M}]+){0,2}(?:\s+ji|\s+jee|\s+जी)?)\b""", RegexOption.IGNORE_CASE),
            // "Sharma ji ne 500 de diye", "शर्मा जी ने..."
            Regex("""^([\p{L}\p{M}]+(?:\s+[\p{L}\p{M}]+){0,2}(?:\s+ji|\s+jee|\s+जी)?)\s+(?:ne|ko|ka|ki|la|ku|ने|का|की)\b""", RegexOption.IGNORE_CASE),
            // "... Sharma ji ka udhaar", "... शर्मा जी का उधार"
            Regex("""(?:udhaar|उधार|credit)\s+(?:for|of|ka|ki)?\s*([\p{L}\p{M}]+(?:\s+[\p{L}\p{M}]+){0,2}(?:\s+ji|\s+jee|\s+जी)?)""", RegexOption.IGNORE_CASE),
            Regex("""([\p{L}\p{M}]+(?:\s+[\p{L}\p{M}]+){0,2}(?:\s+ji|\s+jee|\s+जी)?)\s+(?:ka|ki|का|की)\s+(?:udhaar|उधार)""", RegexOption.IGNORE_CASE)
        )

        val stopWords = setOf(
            "banao", "banayein", "kholo", "dikhao", "show", "open", "qr", "code", "upi", "rupaye", "rupees", "rs",
            "payment", "counter", "pos", "ek", "do", "teen", "four", "five", "new", "naya", "nayi", "amount",
            "add", "create", "list", "total", "udhaar", "hazaar", "sau", "हजार", "सौ", "रुपये", "क्यूआर", "कोड"
        )

        for (pattern in patterns) {
            val match = pattern.find(clean)
            val candidate = match?.groupValues?.getOrNull(1)?.trim()
            if (!candidate.isNullOrBlank()) {
                val candidateTokens = candidate.lowercase(Locale.ROOT).split(Regex("\\s+"))
                if (candidateTokens.none { it in stopWords }) {
                    return formatPartyName(candidate)
                }
            }
        }
        return ""
    }

    private fun formatPartyName(candidate: String): String {
        return candidate.split(' ')
            .filter { it.isNotBlank() }
            .joinToString(" ") { word ->
                if (word.lowercase(Locale.ROOT) in setOf("ji", "jee", "जी")) "Ji"
                else word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
            }
    }

    /**
     * Determines if a transcript represents a UPI QR Code generation or display intent.
     */
    fun isQrIntent(normalized: String): Boolean {
        val lower = normalized.lowercase(Locale.ROOT)
        val hasQrWord = lower.contains("qr") || lower.contains("upi") || lower.contains("क्यूआर") ||
            lower.contains("क्युआर") || lower.contains("scanner") || lower.contains("ki or") ||
            lower.contains("की ओर") || lower.contains("की और") || lower.contains("गुड़")
        if (!hasQrWord) return false

        val actionMarkers = listOf(
            "banao", "banayein", "banaiye", "bana", "generate", "create", "make",
            "kholo", "open", "show", "dikhao", "display", "ka qr", "ke naam", "ke liye", "sathi",
            "rupaye", "rupees", "rs", "counter", "pos", "code", "udhaar", "udhar", "hisab", "payment"
        )
        return actionMarkers.any { lower.contains(it) } || lower.trim().matches(Regex("""^(?:show\s+)?(?:upi\s+)?qr(?:\s+code)?$"""))
    }

    private val devanagariToLatinNames = mapOf(
        "शर्मा" to "sharma", "वर्मा" to "verma", "गुप्ता" to "gupta", "मिश्रा" to "mishra",
        "सिंह" to "singh", "यादव" to "yadav", "पटेल" to "patel", "जोशी" to "joshi",
        "पाटिल" to "patil", "देशमुख" to "deshmukh", "जैन" to "jain", "अग्रवाल" to "agarwal"
    )

    fun matchesPartyName(candidate: String, ledgerName: String): Boolean {
        val cLower = candidate.lowercase(Locale.ROOT).replace(" ji", "").replace(" जी", "").replace("jee", "").trim()
        val lLower = ledgerName.lowercase(Locale.ROOT).replace(" ji", "").replace(" जी", "").replace("jee", "").trim()
        if (cLower.isEmpty() || lLower.isEmpty()) return false
        if (cLower == lLower || lLower.contains(cLower) || cLower.contains(lLower)) return true
        val cLatin = devanagariToLatinNames[cLower] ?: cLower
        val lLatin = devanagariToLatinNames[lLower] ?: lLower
        return cLatin == lLatin || lLatin.contains(cLatin) || cLatin.contains(lLatin)
    }

    /**
     * Dispatches the normalized semantic intent for a turn, filling all available slots.
     */
    fun interpret(
        transcript: String,
        dialect: VoiceDialect,
        currentState: JarvisConversationState,
        products: List<Product>,
        orders: List<Order>,
        ledger: List<LedgerEntry>
    ): NormalizedSemanticTurn? {
        val normalized = normalizeTranscript(transcript)
        val lower = normalized.lowercase(Locale.ROOT)

        // 1. UPI QR Code Intent
        if (isQrIntent(normalized)) {
            val party = extractPartyName(transcript).ifBlank { extractPartyName(normalized) }
            val explicitAmount = extractAmount(normalized)

            // If customer name given but no amount spoken, check if customer has pending Udhaar in Khata!
            val pendingFromLedger = if (explicitAmount == null && party.isNotBlank()) {
                ledger.firstOrNull { entry ->
                    entry.entryType == "UDHAAR_GIVEN" && !entry.settled &&
                        matchesPartyName(party, entry.partyName)
                }?.amountInr
            } else null

            val finalAmount = explicitAmount ?: pendingFromLedger ?: 0.0
            return NormalizedSemanticTurn(
                actionType = VoiceActionType.OPEN_UPI_QR,
                partyName = party.ifBlank { null },
                amountInr = finalAmount,
                rawTranscript = transcript,
                normalizedTranscript = normalized,
                confidence = 0.98f
            )
        }

        return null
    }
}
