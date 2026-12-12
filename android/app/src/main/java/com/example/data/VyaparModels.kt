package com.example.data

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class VoiceDialect(
    val localeTag: String,
    val displayName: String,
    val nativeLabel: String,
    val sampleCatalogPrompt: String,
    val sampleQueryPrompt: String
) {
    HINDI(
        localeTag = "hi-IN",
        displayName = "Hinglish / Hindi",
        nativeLabel = "हिन्दी",
        sampleCatalogPrompt = "Ye pure cotton handloom kurta hai, M, L, XL size mein, 850 rupaye ka, 20 piece stock mein hain",
        sampleQueryPrompt = "Is hafte kitna profit hua aur kaunsa item khatam ho raha hai?"
    ),
    MARATHI(
        localeTag = "mr-IN",
        displayName = "Marathi",
        nativeLabel = "मराठी",
        sampleCatalogPrompt = "Hi Paithani silk border saree aahe, 2400 rupaye, 8 piece stock madhe aahet",
        sampleQueryPrompt = "Ya athavdyat kiti vikri zali ani konta maal sampat aala aahe?"
    ),
    TAMIL(
        localeTag = "ta-IN",
        displayName = "Tamil",
        nativeLabel = "தமிழ்",
        sampleCatalogPrompt = "Idhu pure Chettinad cotton saree, 1250 roobai, 15 pieces stock irukku",
        sampleQueryPrompt = "Indha vaaram evvalavu labam, endha porul stock kammiya irukku?"
    ),
    ENGLISH_IN(
        localeTag = "en-IN",
        displayName = "English (IN)",
        nativeLabel = "English",
        sampleCatalogPrompt = "Handcrafted brass diya set of 4, 650 rupees, 25 sets in stock",
        sampleQueryPrompt = "What is my profit this week and which items are running low on stock?"
    );

    companion object {
        fun fromLocaleTag(tag: String?): VoiceDialect {
            val normalized = tag?.trim()?.lowercase().orEmpty()
            if (normalized == "hinglish" || normalized == "hindi" || normalized == "hi") {
                return HINDI
            }
            return entries.firstOrNull { it.localeTag.equals(normalized, ignoreCase = true) } ?: HINDI
        }
    }
}

enum class BusinessCategory(
    val displayName: String,
    val sampleSaleHinglish: String,
    val sampleSaleEnglish: String,
    val sampleCatalogHinglish: String
) {
    APPAREL_HANDLOOM(
        displayName = "Handloom & Apparel",
        sampleSaleHinglish = "Ramesh ko 2 cotton kurta becha 1700 rupaye UPI pe",
        sampleSaleEnglish = "Sold 2 cotton kurtas to Priya for 1700 rupees on UPI",
        sampleCatalogHinglish = "Ye pure cotton handloom kurta hai, M L XL size mein, 850 rupaye ka, 20 piece stock mein"
    ),
    KIRANA_GROCERY(
        displayName = "Kirana & Grocery",
        sampleSaleHinglish = "Anita ji ko 5 kilo basmati chawal aur tel becha 980 rupaye UPI pe",
        sampleSaleEnglish = "Sold 5 kg basmati rice and groundnut oil to Anita for 980 rupees UPI",
        sampleCatalogHinglish = "Ye cold pressed groundnut oil 1 litre bottle hai, 340 rupaye, 30 bottle stock mein"
    ),
    HANDICRAFTS_DECOR(
        displayName = "Handicrafts & Decor",
        sampleSaleHinglish = "Meera ko 3 brass diya set becha 1950 rupaye UPI pe",
        sampleSaleEnglish = "Sold 3 brass diya sets to Meera for 1950 rupees on UPI",
        sampleCatalogHinglish = "Ye handcrafted brass diya set of 4 hai, 650 rupaye ka, 25 set stock mein"
    ),
    FOOTWEAR_BAGS(
        displayName = "Footwear & Bags",
        sampleSaleHinglish = "Vikram ko 1 Kolhapuri chappal aur jute bag becha 1740 rupaye UPI pe",
        sampleSaleEnglish = "Sold 1 Kolhapuri chappal and jute tote to Vikram for 1740 rupees UPI",
        sampleCatalogHinglish = "Ye handmade Kolhapuri leather chappal hai, size 7 8 9, 1150 rupaye, 12 pair stock mein"
    ),
    ELECTRONICS_MOBILE(
        displayName = "Electronics & Mobile",
        sampleSaleHinglish = "Rahul ko 2 fast charger aur cable becha 1400 rupaye UPI pe",
        sampleSaleEnglish = "Sold 2 fast chargers and cables to Rahul for 1400 rupees on UPI",
        sampleCatalogHinglish = "Ye 65W Type-C fast charger hai, 1 year warranty, 899 rupaye, 15 piece stock mein"
    ),
    GENERAL_RETAIL(
        displayName = "General Retail",
        sampleSaleHinglish = "Walk-in customer ko 1250 rupaye ka saman becha UPI pe",
        sampleSaleEnglish = "Sold items worth 1250 rupees to walk-in customer on UPI",
        sampleCatalogHinglish = "Ye premium gift hamper pack hai, 750 rupaye ka, 15 pack stock mein"
    );

    companion object {
        fun fromDisplayName(name: String?): BusinessCategory =
            entries.firstOrNull { it.displayName.equals(name?.trim(), ignoreCase = true) }
                ?: APPAREL_HANDLOOM
    }
}

@Keep
@Immutable
@IgnoreExtraProperties
data class MerchantProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val shopName: String = "My Bharat Store",
    val ownerName: String = "Merchant",
    val gstin: String = "",
    val udyamNumber: String = "",
    val city: String = "Pune, Maharashtra",
    val businessCategory: String = BusinessCategory.APPAREL_HANDLOOM.displayName,
    val preferredDialect: String = VoiceDialect.HINDI.localeTag,
    val upiId: String = "",
    val ondcSellerEnabled: Boolean = true,
    val whatsappCatalogEnabled: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val walkthroughCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@Immutable
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val userId: String = "",
    val skuCode: String = "",
    val nameEnglish: String = "",
    val nameRegional: String = "",
    val category: String = "General",
    val priceInr: Double = 0.0,
    val stockQty: Long = 0L,
    val lowStockThreshold: Long = 5L,
    val unit: String = "piece",
    val variants: List<String> = emptyList(),
    val hsnCode: String = "9999",
    val gstRatePercent: Long = 5L,
    val seoDescriptionEn: String = "",
    val seoDescriptionRegional: String = "",
    val ondcPublished: Boolean = true,
    val whatsappPublished: Boolean = true,
    val photoThumbnailBase64: String? = null,
    val hasPendingWrites: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun Product.isLowStock(): Boolean = stockQty <= lowStockThreshold.coerceAtLeast(0L)

@Keep
@Immutable
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderNumber: String = "",
    val buyerName: String = "",
    val buyerCity: String = "",
    val buyerPhone: String? = null,
    val channel: String = "ONDC",
    val productName: String = "",
    val hsnCode: String = "6205",
    val gstRatePercent: Long = 5L,
    val quantity: Long = 1L,
    val unitPriceInr: Double = 0.0,
    val taxableAmountInr: Double = 0.0,
    val gstAmountInr: Double = 0.0,
    val totalAmountInr: Double = 0.0,
    val paymentMode: String = "UPI_PAID",
    val upiRef: String? = null,
    val status: String = "NEW",
    val courierPartner: String? = null,
    val pickupSlot: String? = null,
    val trackingId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@Immutable
@IgnoreExtraProperties
data class LedgerEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val entryType: String = "SALE",
    val partyName: String = "",
    val description: String = "",
    val amountInr: Double = 0.0,
    val gstAmountInr: Double = 0.0,
    val hsnCode: String? = null,
    val paymentMode: String = "UPI",
    val settled: Boolean = true,
    val invoiceNumber: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Immutable
data class CatalogDraft(
    val nameEnglish: String,
    val nameRegional: String,
    val category: String,
    val priceInr: Double,
    val stockQty: Int,
    val lowStockThreshold: Int = 5,
    val unit: String,
    val variants: List<String>,
    val hsnCode: String,
    val gstRatePercent: Int,
    val seoDescriptionEn: String,
    val seoDescriptionRegional: String,
    val photoQualityFeedback: String,
    val spokenConfirmation: String
)

enum class AiExecutionMode(
    val displayName: String,
    val shortBadge: String,
    val subtitle: String
) {
    ON_DEVICE_FIRST(
        displayName = "Edge AI First",
        shortBadge = "EDGE AI",
        subtitle = "On-device command parsing first • Gemini fallback when online"
    ),
    OFFLINE_ONLY(
        displayName = "On-Device AI Only",
        shortBadge = "OFFLINE",
        subtitle = "No Gemini fallback • Speech recognition and shop sync are separate"
    ),
    CLOUD_GEMINI(
        displayName = "Gemini 3 Cloud",
        shortBadge = "CLOUD AI",
        subtitle = "Full Gemini 3.5/3.8 multimodal & conversational reasoning"
    )
}

enum class VoiceActionType {
    ADD_SALE,
    ADD_UDHAAR,
    SETTLE_UDHAAR,
    ADD_EXPENSE,
    CONFIRM_PICKUP,
    ADVANCE_ORDER,
    ADD_PRODUCT,
    UPDATE_STOCK,
    OPEN_UPI_QR,
    OPEN_BILL_SCANNER,
    OPEN_CAMPAIGN,
    OPEN_OCEN,
    EOD_BRIEFING,
    NAVIGATE_TAB,
    BUSINESS_QUERY,
    CATALOG_INTENT,
    ASK_FOLLOWUP,
    AWAIT_CONFIRMATION,
    CANCELLED;

    companion object {
        fun safeValueOf(raw: String?): VoiceActionType =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: BUSINESS_QUERY
    }
}

@Immutable
data class VoiceCommandResult(
    val actionType: VoiceActionType,
    val spokenReply: String,
    val summaryTitle: String,
    val summaryDetail: String,
    val partyName: String = "",
    val productName: String = "",
    val quantity: Int = 1,
    val amountInr: Double = 0.0,
    val paymentMode: String = "UPI",
    val hsnCode: String = "6205",
    val gstRatePercent: Int = 5,
    val pickupSlot: String = "Tomorrow 10:00 AM",
    val courierPartner: String = "Shiprocket Express",
    val engineBadge: String = "ON-DEVICE",
    val latencyMs: Long = 0L,
    val targetTabIndex: Int? = null,
    val stockDelta: Int = 0,
    val absoluteStock: Int? = null,
    val productDraft: CatalogDraft? = null,
    val shouldAutoListen: Boolean = false
)

enum class JarvisPhase {
    IDLE,
    AWAITING_INFO,
    AWAITING_CONFIRMATION
}

@Immutable
data class JarvisChatTurn(
    val id: Long = System.nanoTime(),
    val isMerchant: Boolean,
    val text: String,
    val engineTag: String? = null
)

@Immutable
data class JarvisPendingDraft(
    val targetAction: VoiceActionType,
    val draftId: String = "",
    val productName: String = "",
    val nameRegional: String = "",
    val priceInr: Double? = null,
    val stockQty: Int? = null,
    val lowStockThreshold: Int = 5,
    val unit: String = "piece",
    val category: String = "",
    val hsnCode: String = "",
    val gstRatePercent: Int? = null,
    val partyName: String = "",
    val amountInr: Double? = null,
    val quantity: Int = 1,
    val paymentMode: String = "UPI",
    val description: String = "",
    val pickupSlot: String = "Tomorrow 10:00 AM",
    val courierPartner: String = "Shiprocket Express",
    val stockDelta: Int? = null,
    val absoluteStock: Int? = null,
    val matchedProductId: String? = null,
    val matchedLedgerId: String? = null,
    val matchedOrderId: String? = null,
    val missingSlot: String? = null
)

@Immutable
data class JarvisConversationState(
    val phase: JarvisPhase = JarvisPhase.IDLE,
    val turns: List<JarvisChatTurn> = emptyList(),
    val pendingDraft: JarvisPendingDraft? = null,
    val confirmationSummary: String? = null,
    val currentPrompt: String? = null,
    val engineBadge: String = "ON-DEVICE",
    val recentUdhaarParty: String? = null,
    val recentUdhaarAtNanos: Long = 0L
) {
    val isActive: Boolean
        get() = phase != JarvisPhase.IDLE
}

enum class NotificationCategory {
    PAYMENT,
    UDHAAR_CLEARED,
    ORDER,
    LOW_STOCK,
    SYSTEM
}

@Immutable
data class VyaparNotificationItem(
    val id: Long = System.currentTimeMillis(),
    val title: String,
    val subtitle: String,
    val category: NotificationCategory,
    val sourceLabel: String,
    val amountInr: Double? = null,
    val timestampMs: Long = System.currentTimeMillis(),
    val read: Boolean = false,
    val targetTabIndex: Int? = null,
    val voiceScript: String? = null,
    val routedQuietlyBecauseBusy: Boolean = false
)

@Immutable
data class ScheduledRemoteEvent(
    val id: Long,
    val label: String,
    val remainingSeconds: Int
)

@Immutable
data class SupplierBillLineItem(
    val name: String,
    val quantity: Int,
    val unitCostInr: Double,
    val hsnCode: String = "6205",
    val gstRatePercent: Int = 5
) {
    val lineTotalInr: Double
        get() = GstCalculator.round2(quantity * unitCostInr)
}

@Immutable
data class SupplierBillDraft(
    val supplierName: String,
    val invoiceNumber: String,
    val items: List<SupplierBillLineItem>,
    val totalAmountInr: Double,
    val inputTaxCreditInr: Double,
    val notes: String = ""
)

@Immutable
data class OfflineQueuedAction(
    val id: Long = System.nanoTime(),
    val dedupKey: String? = null,
    val label: String,
    val detail: String,
    val createdAtMs: Long = System.currentTimeMillis(),
    val execute: suspend () -> Unit
)

object GstCalculator {
    private val VALID_SLABS = setOf(0, 5, 12, 18, 28)

    fun normalizeGstRate(raw: Int): Int {
        if (raw in VALID_SLABS) return raw
        return VALID_SLABS.minByOrNull { kotlin.math.abs(it - raw) } ?: 5
    }

    /**
     * Given GST-inclusive total amount in INR and GST slab %, returns Pair(taxableValue, gstAmount).
     */
    fun splitInclusiveGst(totalInr: Double, gstRatePercent: Int): Pair<Double, Double> {
        val safeTotal = totalInr.coerceAtLeast(0.0)
        if (gstRatePercent <= 0) return Pair(round2(safeTotal), 0.0)
        val taxable = safeTotal / (1.0 + gstRatePercent / 100.0)
        val gst = safeTotal - taxable
        return Pair(round2(taxable), round2(gst))
    }

    fun round2(value: Double): Double = kotlin.math.round(value * 100.0) / 100.0
}

/** Validates a stock-only review before attempting any write. */
internal fun reviewedRestockTarget(stock: Long, quantity: Long): Long? =
    if (stock in 0..1_000_000 && quantity in 1..1_000_000 && quantity <= 1_000_000 - stock) stock + quantity else null

/** Returns the only permitted stock update for the exact server snapshot reviewed. */
internal fun supplierRestockSnapshotTarget(
    expectedOwner: String, product: Product, quantity: Long, exists: Boolean,
    actualOwner: String?, actualStock: Long?, actualTimestamp: com.google.firebase.Timestamp?
): Long? {
    if (product.id.isBlank() || product.id.contains('/') || product.userId != expectedOwner ||
        product.hasPendingWrites || !exists || actualOwner != expectedOwner ||
        actualStock != product.stockQty || actualTimestamp != product.updatedAt) return null
    return reviewedRestockTarget(product.stockQty, quantity)
}
