package com.example.data

import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Date
import kotlin.random.Random

interface VyaparDataSource {
    suspend fun applySupplierRestock(userId: String, product: Product, quantity: Long): Result<Unit> =
        Result.failure(IllegalStateException("Stock-only restock is unavailable in guest mode."))

    fun observeProfile(userId: String): Flow<MerchantProfile?>
    fun observeProducts(userId: String): Flow<List<Product>>
    fun observeOrders(userId: String): Flow<List<Order>>
    fun observeLedger(userId: String): Flow<List<LedgerEntry>>

    suspend fun ensureMerchantProfile(userId: String, defaultOwnerName: String): Result<Unit>

    suspend fun updateMerchantProfile(
        userId: String,
        shopName: String,
        ownerName: String,
        city: String,
        businessCategory: String,
        gstin: String,
        udyamNumber: String,
        upiId: String,
        preferredDialect: String,
        ondcSellerEnabled: Boolean,
        whatsappCatalogEnabled: Boolean
    ): Result<Unit>

    suspend fun completeOnboarding(
        userId: String,
        shopName: String,
        ownerName: String,
        city: String,
        businessCategory: String,
        preferredDialect: String,
        gstin: String,
        upiId: String,
        ondcSellerEnabled: Boolean,
        whatsappCatalogEnabled: Boolean
    ): Result<Unit>

    suspend fun markWalkthroughCompleted(userId: String): Result<Unit>

    suspend fun updatePreferredDialect(userId: String, dialect: VoiceDialect): Result<Unit>

    suspend fun addProduct(
        userId: String,
        draft: CatalogDraft,
        ondcPublished: Boolean,
        whatsappPublished: Boolean,
        photoThumbnailBase64: String?,
        documentId: String? = null
    ): Result<String>

    suspend fun updateProductStockAndChannels(
        userId: String,
        productId: String,
        newStockQty: Long,
        ondcPublished: Boolean,
        whatsappPublished: Boolean
    ): Result<Unit>

    suspend fun deleteProduct(userId: String, productId: String): Result<Unit>

    suspend fun createOrder(
        userId: String,
        buyerName: String,
        buyerCity: String,
        buyerPhone: String?,
        channel: String,
        productName: String,
        hsnCode: String,
        gstRatePercent: Int,
        quantity: Int,
        unitPriceInr: Double,
        paymentMode: String
    ): Result<Order>

    suspend fun scheduleOrderPickup(
        userId: String,
        orderId: String,
        courierPartner: String,
        pickupSlot: String
    ): Result<String>

    suspend fun advanceOrderStatus(
        userId: String,
        orderId: String,
        nextStatus: String
    ): Result<Unit>

    suspend fun addLedgerEntry(
        userId: String,
        entryType: String,
        partyName: String,
        description: String,
        amountInr: Double,
        gstRatePercent: Int,
        hsnCode: String?,
        paymentMode: String,
        settled: Boolean,
        invoiceNumber: String? = null
    ): Result<String>

    suspend fun settleLedgerEntry(
        userId: String,
        entryId: String,
        paymentMode: String = "UPI"
    ): Result<Unit>

    suspend fun deleteLedgerEntry(userId: String, entryId: String): Result<Unit>

    fun resetDemoData() {}
}

/**
 * Richly pre-seeded local in-memory Demo User store for live presentations & safe exploration.
 * Never performs Firestore network calls or unauthenticated database access.
 */
class GuestDemoRepository : VyaparDataSource {

    private val nowTs: Timestamp
        get() = Timestamp(Date())

    private fun hoursAgo(hours: Long): Timestamp =
        Timestamp(Date(System.currentTimeMillis() - hours * 3_600_000L))

    private fun daysAgo(days: Long): Timestamp =
        Timestamp(Date(System.currentTimeMillis() - days * 86_400_000L))

    private fun buildInitialProfile(): MerchantProfile = MerchantProfile(
        id = GUEST_UID,
        userId = GUEST_UID,
        shopName = "Ananya Handlooms & Crafts",
        ownerName = "Ananya Deshmukh",
        gstin = "27AAACA1234A1Z5",
        udyamNumber = "UDYAM-MH-26-0041921",
        city = "Pune, Maharashtra",
        businessCategory = BusinessCategory.APPAREL_HANDLOOM.displayName,
        preferredDialect = VoiceDialect.HINDI.localeTag,
        upiId = "ananya.handlooms@upi",
        ondcSellerEnabled = true,
        whatsappCatalogEnabled = true,
        onboardingCompleted = true,
        walkthroughCompleted = false,
        createdAt = daysAgo(30),
        updatedAt = nowTs
    )

    private fun buildInitialProducts(): List<Product> = listOf(
        Product(
            id = "demo_prod_1",
            userId = GUEST_UID,
            skuCode = "VF-KUR-101",
            nameEnglish = "Pure Cotton Handloom Kurta",
            nameRegional = "शुद्ध कॉटन हैंडलूम कुर्ता",
            category = "Handloom & Apparel",
            priceInr = 850.0,
            stockQty = 18L,
            unit = "piece",
            variants = listOf("M", "L", "XL"),
            hsnCode = "6205",
            gstRatePercent = 5L,
            seoDescriptionEn = "Breathable pure cotton handloom kurta woven by Pune artisans. Ideal for daily and festive wear.",
            seoDescriptionRegional = "पुणे के कारीगरों द्वारा बुना गया शुद्ध कॉटन हैंडलूम कुर्ता, रोज़ाना और त्योहारों के लिए बेहतरीन।",
            ondcPublished = true,
            whatsappPublished = true,
            createdAt = daysAgo(12),
            updatedAt = nowTs
        ),
        Product(
            id = "demo_prod_2",
            userId = GUEST_UID,
            skuCode = "VF-SAR-204",
            nameEnglish = "Paithani Silk Border Saree",
            nameRegional = "पैठणी सिल्क बॉर्डर साड़ी",
            category = "Handloom & Apparel",
            priceInr = 2400.0,
            stockQty = 3L, // Low stock alert
            unit = "piece",
            variants = listOf("Emerald Green", "Marigold Gold", "Crimson"),
            hsnCode = "5007",
            gstRatePercent = 5L,
            seoDescriptionEn = "Authentic handwoven silk border Paithani saree with traditional zari peacock pallu.",
            seoDescriptionRegional = "पारंपरिक ज़री पल्लू के साथ असली हैंडलूम पैठणी सिल्क बॉर्डर साड़ी।",
            ondcPublished = true,
            whatsappPublished = true,
            createdAt = daysAgo(11),
            updatedAt = nowTs
        ),
        Product(
            id = "demo_prod_3",
            userId = GUEST_UID,
            skuCode = "VF-DIY-309",
            nameEnglish = "Handcrafted Brass Diya Set (Pack of 4)",
            nameRegional = "हस्तनिर्मित पीतल दिया सेट (4 पीस)",
            category = "Handicrafts & Decor",
            priceInr = 650.0,
            stockQty = 25L,
            unit = "set",
            variants = listOf("Antique Matte", "Polished Gold"),
            hsnCode = "8306",
            gstRatePercent = 12L,
            seoDescriptionEn = "Solid handcrafted Moradabad-finish brass diyas for home decor and festive gifting.",
            seoDescriptionRegional = "घर की सजावट और त्योहारों के उपहार के लिए हस्तनिर्मित पीतल के दीये का सेट।",
            ondcPublished = true,
            whatsappPublished = true,
            createdAt = daysAgo(10),
            updatedAt = nowTs
        ),
        Product(
            id = "demo_prod_4",
            userId = GUEST_UID,
            skuCode = "VF-KOL-412",
            nameEnglish = "Kolhapuri Handcrafted Leather Chappal",
            nameRegional = "कोल्हापुरी हस्तनिर्मित चमड़े की चप्पल",
            category = "Footwear & Bags",
            priceInr = 1150.0,
            stockQty = 4L, // Low stock alert
            unit = "pair",
            variants = listOf("Size 7", "Size 8", "Size 9", "Tan Brown"),
            hsnCode = "6403",
            gstRatePercent = 12L,
            seoDescriptionEn = "GI-tagged hand-stitched Kolhapuri chappals made from vegetable-tanned leather.",
            seoDescriptionRegional = "असली हाथ से बनी कोल्हापुरी चप्पल, आरामदायक और टिकाऊ।",
            ondcPublished = true,
            whatsappPublished = true,
            createdAt = daysAgo(9),
            updatedAt = nowTs
        ),
        Product(
            id = "demo_prod_5",
            userId = GUEST_UID,
            skuCode = "VF-SAF-518",
            nameEnglish = "Organic Kashmiri Mongra Saffron (2g)",
            nameRegional = "ऑर्गेनिक कश्मीरी केसर (2 ग्राम)",
            category = "Kirana & Spices",
            priceInr = 780.0,
            stockQty = 14L,
            unit = "tin",
            variants = listOf("2g Gift Tin", "5g Family Pack"),
            hsnCode = "0910",
            gstRatePercent = 5L,
            seoDescriptionEn = "Pure Grade-A Pampore Mongra saffron strands sealed in airtight brass-finish tin.",
            seoDescriptionRegional = "पंपोर का शुद्ध ग्रेड-ए कश्मीरी केसर, मिठाई और सेहत के लिए सर्वोत्तम।",
            ondcPublished = true,
            whatsappPublished = true,
            createdAt = daysAgo(8),
            updatedAt = nowTs
        ),
        Product(
            id = "demo_prod_6",
            userId = GUEST_UID,
            skuCode = "VF-BED-622",
            nameEnglish = "Jaipur Block-Print Cotton Bedsheet",
            nameRegional = "जयपुरी ब्लॉक-प्रिंट कॉटन बेडशीट",
            category = "Home Furnishings",
            priceInr = 1450.0,
            stockQty = 11L,
            unit = "set",
            variants = listOf("King Size + 2 Covers", "Queen Size"),
            hsnCode = "6304",
            gstRatePercent = 5L,
            seoDescriptionEn = "100% cotton Sanganeri hand block-printed double bedsheet with matching pillow covers.",
            seoDescriptionRegional = "सांगानेरी हैंड ब्लॉक-प्रिंट 100% कॉटन डबल बेडशीट और 2 तकिये के कवर।",
            ondcPublished = true,
            whatsappPublished = true,
            createdAt = daysAgo(7),
            updatedAt = nowTs
        ),
        Product(
            id = "demo_prod_7",
            userId = GUEST_UID,
            skuCode = "VF-KUL-705",
            nameEnglish = "Terracotta Kulhad Tea Cup Set (6 pcs)",
            nameRegional = "टेराकोटा कुल्हड़ चाय कप सेट (6 पीस)",
            category = "Handicrafts & Decor",
            priceInr = 420.0,
            stockQty = 32L,
            unit = "set",
            variants = listOf("Natural Clay", "Warli Hand-Painted"),
            hsnCode = "6912",
            gstRatePercent = 12L,
            seoDescriptionEn = "Reusable kiln-fired earthy terracotta tea kulhads crafted by rural Maharashtra potters.",
            seoDescriptionRegional = "मिट्टी की सौंधी खुशबू वाले दोबारा इस्तेमाल होने वाले टेराकोटा कुल्हड़।",
            ondcPublished = true,
            whatsappPublished = true,
            createdAt = daysAgo(6),
            updatedAt = nowTs
        ),
        Product(
            id = "demo_prod_8",
            userId = GUEST_UID,
            skuCode = "VF-DUP-814",
            nameEnglish = "Banarasi Brocade Festive Dupatta",
            nameRegional = "बनारसी ब्रोकेड फेस्टिव दुपट्टा",
            category = "Handloom & Apparel",
            priceInr = 1680.0,
            stockQty = 2L, // Low stock alert
            unit = "piece",
            variants = listOf("Royal Maroon", "Peacock Teal"),
            hsnCode = "6214",
            gstRatePercent = 5L,
            seoDescriptionEn = "Rich zari-woven Banarasi festive dupatta with delicate tassel edging.",
            seoDescriptionRegional = "शादी और त्योहारों के लिए खूबसूरत ज़री बुनाई वाला बनारसी दुपट्टा।",
            ondcPublished = true,
            whatsappPublished = true,
            createdAt = daysAgo(5),
            updatedAt = nowTs
        ),
        Product(
            id = "demo_prod_9",
            userId = GUEST_UID,
            skuCode = "VF-OIL-903",
            nameEnglish = "Wooden Ghani Groundnut Oil (1L)",
            nameRegional = "लकड़ी घानी मूंगफली तेल (1 लीटर)",
            category = "Kirana & Grocery",
            priceInr = 340.0,
            stockQty = 28L,
            unit = "bottle",
            variants = listOf("1 Litre", "5 Litre Tin"),
            hsnCode = "1508",
            gstRatePercent = 5L,
            seoDescriptionEn = "Unrefined cold-pressed kachi ghani groundnut oil extracted in traditional wooden press.",
            seoDescriptionRegional = "पारंपरिक लकड़ी की घानी से निकाला गया शुद्ध कच्ची घानी मूंगफली का तेल।",
            ondcPublished = true,
            whatsappPublished = false,
            createdAt = daysAgo(4),
            updatedAt = nowTs
        ),
        Product(
            id = "demo_prod_10",
            userId = GUEST_UID,
            skuCode = "VF-JUT-950",
            nameEnglish = "Hand-Embroidered Jute Tote Bag",
            nameRegional = "हाथ की कढ़ाई वाला जूट टोट बैग",
            category = "Footwear & Bags",
            priceInr = 590.0,
            stockQty = 19L,
            unit = "piece",
            variants = listOf("Indigo Floral", "Saffron Geometric"),
            hsnCode = "4202",
            gstRatePercent = 18L,
            seoDescriptionEn = "Eco-friendly laminated jute shopping tote bag with zip closure and artisan embroidery.",
            seoDescriptionRegional = "मज़बूत और इको-फ्रेंडली जूट टोट बैग, ज़िप और सुंदर कढ़ाई के साथ।",
            ondcPublished = true,
            whatsappPublished = true,
            createdAt = daysAgo(3),
            updatedAt = nowTs
        )
    )

    private fun buildInitialOrders(): List<Order> = listOf(
        // 3 NEW orders ready for live voice or 1-tap pickup booking
        Order(
            id = "demo_ord_1",
            userId = GUEST_UID,
            orderNumber = "ONDC-2026-4812",
            buyerName = "Rohan Kulkarni",
            buyerCity = "Pune",
            channel = "ONDC",
            productName = "Pure Cotton Handloom Kurta (M)",
            hsnCode = "6205",
            gstRatePercent = 5L,
            quantity = 2L,
            unitPriceInr = 850.0,
            taxableAmountInr = 1619.05,
            gstAmountInr = 80.95,
            totalAmountInr = 1700.0,
            paymentMode = "UPI_PAID",
            upiRef = "UPI4829104921",
            status = "NEW",
            createdAt = hoursAgo(1),
            updatedAt = hoursAgo(1)
        ),
        Order(
            id = "demo_ord_2",
            userId = GUEST_UID,
            orderNumber = "WHAT-2026-4903",
            buyerName = "Divya Nair",
            buyerCity = "Bengaluru",
            channel = "WHATSAPP",
            productName = "Handcrafted Brass Diya Set (Pack of 4)",
            hsnCode = "8306",
            gstRatePercent = 12L,
            quantity = 3L,
            unitPriceInr = 650.0,
            taxableAmountInr = 1741.07,
            gstAmountInr = 208.93,
            totalAmountInr = 1950.0,
            paymentMode = "UPI_PAID",
            upiRef = "UPI6618309124",
            status = "NEW",
            createdAt = hoursAgo(3),
            updatedAt = hoursAgo(3)
        ),
        Order(
            id = "demo_ord_3",
            userId = GUEST_UID,
            orderNumber = "ONDC-2026-4790",
            buyerName = "Harsh Patel",
            buyerCity = "Ahmedabad",
            channel = "ONDC",
            productName = "Jaipur Block-Print Cotton Bedsheet",
            hsnCode = "6304",
            gstRatePercent = 5L,
            quantity = 2L,
            unitPriceInr = 1450.0,
            taxableAmountInr = 2761.90,
            gstAmountInr = 138.10,
            totalAmountInr = 2900.0,
            paymentMode = "UPI_PAID",
            upiRef = "UPI5519204480",
            status = "NEW",
            createdAt = hoursAgo(5),
            updatedAt = hoursAgo(5)
        ),
        // 2 PICKUP_SCHEDULED orders with live AWB tracking
        Order(
            id = "demo_ord_4",
            userId = GUEST_UID,
            orderNumber = "WHAT-2026-3109",
            buyerName = "Meera Joshi",
            buyerCity = "Mumbai",
            channel = "WHATSAPP",
            productName = "Paithani Silk Border Saree",
            hsnCode = "5007",
            gstRatePercent = 5L,
            quantity = 1L,
            unitPriceInr = 2400.0,
            taxableAmountInr = 2285.71,
            gstAmountInr = 114.29,
            totalAmountInr = 2400.0,
            paymentMode = "UPI_PAID",
            upiRef = "UPI7712049821",
            status = "PICKUP_SCHEDULED",
            courierPartner = "Shiprocket Express",
            pickupSlot = "Today 4:00 PM",
            trackingId = "SR84719204IN",
            createdAt = hoursAgo(14),
            updatedAt = hoursAgo(8)
        ),
        Order(
            id = "demo_ord_5",
            userId = GUEST_UID,
            orderNumber = "ONDC-2026-3055",
            buyerName = "Karthik Reddy",
            buyerCity = "Hyderabad",
            channel = "ONDC",
            productName = "Kolhapuri Handcrafted Leather Chappal",
            hsnCode = "6403",
            gstRatePercent = 12L,
            quantity = 2L,
            unitPriceInr = 1150.0,
            taxableAmountInr = 2053.57,
            gstAmountInr = 246.43,
            totalAmountInr = 2300.0,
            paymentMode = "UPI_PAID",
            upiRef = "UPI8810923412",
            status = "PICKUP_SCHEDULED",
            courierPartner = "Delhivery Surface",
            pickupSlot = "Tomorrow 10:00 AM",
            trackingId = "DL60291844IN",
            createdAt = daysAgo(1),
            updatedAt = hoursAgo(12)
        ),
        // 2 DISPATCHED orders in transit
        Order(
            id = "demo_ord_6",
            userId = GUEST_UID,
            orderNumber = "ONDC-2026-2910",
            buyerName = "Pooja Sharma",
            buyerCity = "Jaipur",
            channel = "ONDC",
            productName = "Banarasi Brocade Festive Dupatta",
            hsnCode = "6214",
            gstRatePercent = 5L,
            quantity = 2L,
            unitPriceInr = 1680.0,
            taxableAmountInr = 3200.00,
            gstAmountInr = 160.00,
            totalAmountInr = 3360.0,
            paymentMode = "UPI_PAID",
            upiRef = "UPI3310948271",
            status = "DISPATCHED",
            courierPartner = "Shiprocket Express",
            pickupSlot = "Yesterday 11:00 AM",
            trackingId = "SR55910283IN",
            createdAt = daysAgo(2),
            updatedAt = daysAgo(1)
        ),
        Order(
            id = "demo_ord_7",
            userId = GUEST_UID,
            orderNumber = "WHAT-2026-2844",
            buyerName = "Aarav Verma",
            buyerCity = "New Delhi",
            channel = "WHATSAPP",
            productName = "Organic Kashmiri Mongra Saffron (2g)",
            hsnCode = "0910",
            gstRatePercent = 5L,
            quantity = 3L,
            unitPriceInr = 780.0,
            taxableAmountInr = 2228.57,
            gstAmountInr = 111.43,
            totalAmountInr = 2340.0,
            paymentMode = "UPI_PAID",
            upiRef = "UPI9042187364",
            status = "DISPATCHED",
            courierPartner = "BlueDart Air",
            pickupSlot = "2 Days Ago 2:00 PM",
            trackingId = "BD77182930IN",
            createdAt = daysAgo(3),
            updatedAt = daysAgo(2)
        ),
        // 1 DELIVERED order
        Order(
            id = "demo_ord_8",
            userId = GUEST_UID,
            orderNumber = "ONDC-2026-2711",
            buyerName = "Snehal Deshpande",
            buyerCity = "Nagpur",
            channel = "ONDC",
            productName = "Hand-Embroidered Jute Tote Bag",
            hsnCode = "4202",
            gstRatePercent = 18L,
            quantity = 4L,
            unitPriceInr = 590.0,
            taxableAmountInr = 2000.00,
            gstAmountInr = 360.00,
            totalAmountInr = 2360.0,
            paymentMode = "UPI_PAID",
            upiRef = "UPI1192837465",
            status = "DELIVERED",
            courierPartner = "Shiprocket Express",
            pickupSlot = "4 Days Ago 10:00 AM",
            trackingId = "SR10293847IN",
            createdAt = daysAgo(5),
            updatedAt = daysAgo(2)
        )
    )

    private fun buildInitialLedger(): List<LedgerEntry> = listOf(
        // 7 GST Sales (ready for 1-tap GST Invoice PDF export)
        LedgerEntry(
            id = "demo_led_1",
            userId = GUEST_UID,
            entryType = "SALE",
            partyName = "Rohan Kulkarni (Pune)",
            description = "ONDC Order ONDC-2026-4812: 2x Pure Cotton Handloom Kurta",
            amountInr = 1700.0,
            gstAmountInr = 80.95,
            hsnCode = "6205",
            paymentMode = "UPI",
            settled = true,
            invoiceNumber = "ONDC-2026-4812",
            createdAt = hoursAgo(1),
            updatedAt = hoursAgo(1)
        ),
        LedgerEntry(
            id = "demo_led_2",
            userId = GUEST_UID,
            entryType = "SALE",
            partyName = "Divya Nair (Bengaluru)",
            description = "WhatsApp Order WHAT-2026-4903: 3x Handcrafted Brass Diya Set",
            amountInr = 1950.0,
            gstAmountInr = 208.93,
            hsnCode = "8306",
            paymentMode = "UPI",
            settled = true,
            invoiceNumber = "WHAT-2026-4903",
            createdAt = hoursAgo(3),
            updatedAt = hoursAgo(3)
        ),
        LedgerEntry(
            id = "demo_led_3",
            userId = GUEST_UID,
            entryType = "SALE",
            partyName = "Harsh Patel (Ahmedabad)",
            description = "ONDC Order ONDC-2026-4790: 2x Jaipur Block-Print Cotton Bedsheet",
            amountInr = 2900.0,
            gstAmountInr = 138.10,
            hsnCode = "6304",
            paymentMode = "UPI",
            settled = true,
            invoiceNumber = "ONDC-2026-4790",
            createdAt = hoursAgo(5),
            updatedAt = hoursAgo(5)
        ),
        LedgerEntry(
            id = "demo_led_4",
            userId = GUEST_UID,
            entryType = "SALE",
            partyName = "Meera Joshi (Mumbai)",
            description = "WhatsApp Order WHAT-2026-3109: 1x Paithani Silk Border Saree",
            amountInr = 2400.0,
            gstAmountInr = 114.29,
            hsnCode = "5007",
            paymentMode = "UPI",
            settled = true,
            invoiceNumber = "WHAT-2026-3109",
            createdAt = hoursAgo(14),
            updatedAt = hoursAgo(14)
        ),
        LedgerEntry(
            id = "demo_led_5",
            userId = GUEST_UID,
            entryType = "SALE",
            partyName = "Karthik Reddy (Hyderabad)",
            description = "ONDC Order ONDC-2026-3055: 2x Kolhapuri Leather Chappal",
            amountInr = 2300.0,
            gstAmountInr = 246.43,
            hsnCode = "6403",
            paymentMode = "UPI",
            settled = true,
            invoiceNumber = "ONDC-2026-3055",
            createdAt = daysAgo(1),
            updatedAt = daysAgo(1)
        ),
        LedgerEntry(
            id = "demo_led_6",
            userId = GUEST_UID,
            entryType = "SALE",
            partyName = "Pooja Sharma (Jaipur)",
            description = "ONDC Order ONDC-2026-2910: 2x Banarasi Brocade Dupatta",
            amountInr = 3360.0,
            gstAmountInr = 160.00,
            hsnCode = "6214",
            paymentMode = "UPI",
            settled = true,
            invoiceNumber = "ONDC-2026-2910",
            createdAt = daysAgo(2),
            updatedAt = daysAgo(2)
        ),
        LedgerEntry(
            id = "demo_led_7",
            userId = GUEST_UID,
            entryType = "SALE",
            partyName = "Walk-in Store Counter",
            description = "5x Terracotta Kulhad Sets & 4x Groundnut Oil 1L",
            amountInr = 3460.0,
            gstAmountInr = 289.76,
            hsnCode = "6912",
            paymentMode = "CASH",
            settled = true,
            invoiceNumber = "INV-2026-1984",
            createdAt = daysAgo(3),
            updatedAt = daysAgo(3)
        ),
        // 3 Pending Udhaar entries totaling ₹8,200 (ready to settle live on stage) + 1 Settled
        LedgerEntry(
            id = "demo_led_8",
            userId = GUEST_UID,
            entryType = "UDHAAR_GIVEN",
            partyName = "Suresh Textiles",
            description = "3 Pure Cotton Handloom Kurtas on 7-day credit",
            amountInr = 2550.0,
            gstAmountInr = 0.0,
            hsnCode = "6205",
            paymentMode = "UDHAAR",
            settled = false,
            invoiceNumber = null,
            createdAt = daysAgo(1),
            updatedAt = daysAgo(1)
        ),
        LedgerEntry(
            id = "demo_led_9",
            userId = GUEST_UID,
            entryType = "UDHAAR_GIVEN",
            partyName = "Kavita Boutique (Kothrud)",
            description = "2 Paithani Silk Sarees — promised UPI on Friday",
            amountInr = 4200.0,
            gstAmountInr = 0.0,
            hsnCode = "5007",
            paymentMode = "UDHAAR",
            settled = false,
            invoiceNumber = null,
            createdAt = daysAgo(2),
            updatedAt = daysAgo(2)
        ),
        LedgerEntry(
            id = "demo_led_10",
            userId = GUEST_UID,
            entryType = "UDHAAR_GIVEN",
            partyName = "Prakash Kirana Mart",
            description = "Jaipur Bedsheet sample set on credit",
            amountInr = 1450.0,
            gstAmountInr = 0.0,
            hsnCode = "6304",
            paymentMode = "UDHAAR",
            settled = false,
            invoiceNumber = null,
            createdAt = daysAgo(4),
            updatedAt = daysAgo(4)
        ),
        LedgerEntry(
            id = "demo_led_11",
            userId = GUEST_UID,
            entryType = "UDHAAR_GIVEN",
            partyName = "Deepak Gift Emporium",
            description = "4 Brass Diya Sets — settled via UPI",
            amountInr = 2600.0,
            gstAmountInr = 0.0,
            hsnCode = "8306",
            paymentMode = "UPI",
            settled = true,
            invoiceNumber = null,
            createdAt = daysAgo(6),
            updatedAt = daysAgo(3)
        ),
        // 3 Wholesale Purchases & Shop Expenses
        LedgerEntry(
            id = "demo_led_12",
            userId = GUEST_UID,
            entryType = "PURCHASE",
            partyName = "Solapur Cotton Handloom Mill",
            description = "Raw handloom cotton fabric bale (40m)",
            amountInr = 4850.0,
            gstAmountInr = 230.95,
            hsnCode = "5208",
            paymentMode = "BANK",
            settled = true,
            invoiceNumber = "SUP-9021",
            createdAt = daysAgo(3),
            updatedAt = daysAgo(3)
        ),
        LedgerEntry(
            id = "demo_led_13",
            userId = GUEST_UID,
            entryType = "EXPENSE",
            partyName = "Pune Packaging & Boxes",
            description = "100 corrugated ONDC shipping boxes & bubble wrap",
            amountInr = 1420.0,
            gstAmountInr = 216.61,
            hsnCode = "4819",
            paymentMode = "UPI",
            settled = true,
            invoiceNumber = "PKG-4412",
            createdAt = daysAgo(5),
            updatedAt = daysAgo(5)
        ),
        LedgerEntry(
            id = "demo_led_14",
            userId = GUEST_UID,
            entryType = "EXPENSE",
            partyName = "MSEDCL Shop Electricity",
            description = "Monthly shop electricity & studio lighting bill",
            amountInr = 1180.0,
            gstAmountInr = 0.0,
            hsnCode = null,
            paymentMode = "UPI",
            settled = true,
            invoiceNumber = null,
            createdAt = daysAgo(7),
            updatedAt = daysAgo(7)
        )
    )

    private val _profile = MutableStateFlow<MerchantProfile?>(buildInitialProfile())
    private val _products = MutableStateFlow(buildInitialProducts())
    private val _orders = MutableStateFlow(buildInitialOrders())
    private val _ledger = MutableStateFlow(buildInitialLedger())

    override fun resetDemoData() {
        _profile.value = buildInitialProfile().copy(walkthroughCompleted = true)
        _products.value = buildInitialProducts()
        _orders.value = buildInitialOrders()
        _ledger.value = buildInitialLedger()
    }

    override fun observeProfile(userId: String): Flow<MerchantProfile?> = _profile.asStateFlow()
    override fun observeProducts(userId: String): Flow<List<Product>> = _products.asStateFlow()
    override fun observeOrders(userId: String): Flow<List<Order>> = _orders.asStateFlow()
    override fun observeLedger(userId: String): Flow<List<LedgerEntry>> = _ledger.asStateFlow()

    override suspend fun ensureMerchantProfile(userId: String, defaultOwnerName: String): Result<Unit> =
        Result.success(Unit)

    override suspend fun updateMerchantProfile(
        userId: String,
        shopName: String,
        ownerName: String,
        city: String,
        businessCategory: String,
        gstin: String,
        udyamNumber: String,
        upiId: String,
        preferredDialect: String,
        ondcSellerEnabled: Boolean,
        whatsappCatalogEnabled: Boolean
    ): Result<Unit> {
        _profile.update { current ->
            (current ?: buildInitialProfile()).copy(
                shopName = shopName.trim().ifBlank { "Ananya Handlooms & Crafts" }.take(80),
                ownerName = ownerName.trim().ifBlank { "Ananya Deshmukh" }.take(80),
                city = city.trim().ifBlank { "Pune, Maharashtra" }.take(60),
                businessCategory = businessCategory.trim().ifBlank { BusinessCategory.APPAREL_HANDLOOM.displayName }.take(60),
                gstin = gstin.trim().uppercase().take(20),
                udyamNumber = udyamNumber.trim().uppercase().take(32),
                upiId = upiId.trim().take(64),
                preferredDialect = VoiceDialect.fromLocaleTag(preferredDialect).localeTag,
                ondcSellerEnabled = ondcSellerEnabled,
                whatsappCatalogEnabled = whatsappCatalogEnabled,
                updatedAt = nowTs
            )
        }
        return Result.success(Unit)
    }

    override suspend fun completeOnboarding(
        userId: String,
        shopName: String,
        ownerName: String,
        city: String,
        businessCategory: String,
        preferredDialect: String,
        gstin: String,
        upiId: String,
        ondcSellerEnabled: Boolean,
        whatsappCatalogEnabled: Boolean
    ): Result<Unit> {
        _profile.update { current ->
            (current ?: buildInitialProfile()).copy(
                shopName = shopName.trim().ifBlank { "Ananya Handlooms & Crafts" }.take(80),
                ownerName = ownerName.trim().ifBlank { "Ananya Deshmukh" }.take(80),
                city = city.trim().ifBlank { "Pune, Maharashtra" }.take(60),
                businessCategory = businessCategory.trim().ifBlank { BusinessCategory.APPAREL_HANDLOOM.displayName }.take(60),
                preferredDialect = VoiceDialect.fromLocaleTag(preferredDialect).localeTag,
                gstin = gstin.trim().uppercase().take(20),
                upiId = upiId.trim().take(64),
                ondcSellerEnabled = ondcSellerEnabled,
                whatsappCatalogEnabled = whatsappCatalogEnabled,
                onboardingCompleted = true,
                updatedAt = nowTs
            )
        }
        return Result.success(Unit)
    }

    override suspend fun markWalkthroughCompleted(userId: String): Result<Unit> {
        _profile.update { it?.copy(walkthroughCompleted = true, updatedAt = nowTs) }
        return Result.success(Unit)
    }

    override suspend fun updatePreferredDialect(userId: String, dialect: VoiceDialect): Result<Unit> {
        _profile.update { it?.copy(preferredDialect = dialect.localeTag, updatedAt = nowTs) }
        return Result.success(Unit)
    }

    override suspend fun addProduct(
        userId: String,
        draft: CatalogDraft,
        ondcPublished: Boolean,
        whatsappPublished: Boolean,
        photoThumbnailBase64: String?,
        documentId: String?
    ): Result<String> {
        val id = documentId?.trim()?.takeIf { it.isNotBlank() } ?: "demo_prod_${System.currentTimeMillis()}"
        val cleanNameEn = draft.nameEnglish.trim().ifBlank { "Untitled Product" }.take(120)
        val prefix = cleanNameEn.uppercase().filter { it.isLetter() }.take(3).ifBlank { "SKU" }
        val existingProduct = _products.value.firstOrNull { it.id == id }
        val skuCode = existingProduct?.skuCode ?: "VF-$prefix-${id.takeLast(3).uppercase().ifBlank { Random.nextInt(100, 999).toString() }}"
        val product = Product(
            id = id,
            userId = GUEST_UID,
            skuCode = skuCode,
            nameEnglish = cleanNameEn,
            nameRegional = draft.nameRegional.trim().ifBlank { cleanNameEn }.take(120),
            category = draft.category.trim().ifBlank { "General" }.take(50),
            priceInr = GstCalculator.round2(draft.priceInr.coerceAtLeast(0.0)),
            stockQty = draft.stockQty.coerceAtLeast(0).toLong(),
            lowStockThreshold = draft.lowStockThreshold.coerceIn(0, 100_000).toLong(),
            unit = draft.unit.trim().ifBlank { "piece" }.take(24),
            variants = draft.variants.take(12),
            hsnCode = draft.hsnCode.filter { it.isDigit() }.ifBlank { "6205" },
            gstRatePercent = GstCalculator.normalizeGstRate(draft.gstRatePercent).toLong(),
            seoDescriptionEn = draft.seoDescriptionEn.trim().ifBlank { cleanNameEn },
            seoDescriptionRegional = draft.seoDescriptionRegional.trim().ifBlank { cleanNameEn },
            ondcPublished = ondcPublished,
            whatsappPublished = whatsappPublished,
            photoThumbnailBase64 = photoThumbnailBase64,
            createdAt = existingProduct?.createdAt ?: nowTs,
            updatedAt = nowTs
        )
        _products.update { current ->
            if (current.any { it.id == id }) {
                current.map { if (it.id == id) product else it }
            } else {
                listOf(product) + current
            }
        }
        return Result.success(id)
    }

    override suspend fun updateProductStockAndChannels(
        userId: String,
        productId: String,
        newStockQty: Long,
        ondcPublished: Boolean,
        whatsappPublished: Boolean
    ): Result<Unit> {
        _products.update { list ->
            list.map { item ->
                if (item.id == productId) {
                    item.copy(
                        stockQty = newStockQty.coerceAtLeast(0L),
                        ondcPublished = ondcPublished,
                        whatsappPublished = whatsappPublished,
                        updatedAt = nowTs
                    )
                } else item
            }
        }
        return Result.success(Unit)
    }

    override suspend fun deleteProduct(userId: String, productId: String): Result<Unit> {
        _products.update { list -> list.filterNot { it.id == productId } }
        return Result.success(Unit)
    }

    override suspend fun createOrder(
        userId: String,
        buyerName: String,
        buyerCity: String,
        buyerPhone: String?,
        channel: String,
        productName: String,
        hsnCode: String,
        gstRatePercent: Int,
        quantity: Int,
        unitPriceInr: Double,
        paymentMode: String
    ): Result<Order> {
        val id = "demo_ord_${System.currentTimeMillis()}"
        val safeChannel = if (channel in listOf("ONDC", "WHATSAPP", "WALK_IN")) channel else "ONDC"
        val safePayment = if (paymentMode in listOf("UPI_PAID", "COD", "UDHAAR")) paymentMode else "UPI_PAID"
        val safeQty = quantity.coerceIn(1, 100_000)
        val total = GstCalculator.round2(unitPriceInr.coerceAtLeast(0.0) * safeQty)
        val normalizedGst = GstCalculator.normalizeGstRate(gstRatePercent)
        val (taxable, gstAmt) = GstCalculator.splitInclusiveGst(total, normalizedGst)
        val orderNum = "${safeChannel.take(4)}-2026-${Random.nextInt(1000, 9999)}"
        val order = Order(
            id = id,
            userId = GUEST_UID,
            orderNumber = orderNum,
            buyerName = buyerName.trim().ifBlank { "Customer" }.take(80),
            buyerCity = buyerCity.trim().ifBlank { "Pune" }.take(60),
            buyerPhone = buyerPhone,
            channel = safeChannel,
            productName = productName.trim().ifBlank { "Store Item" }.take(120),
            hsnCode = hsnCode.filter { it.isDigit() }.ifBlank { "6205" },
            gstRatePercent = normalizedGst.toLong(),
            quantity = safeQty.toLong(),
            unitPriceInr = GstCalculator.round2(unitPriceInr),
            taxableAmountInr = taxable,
            gstAmountInr = gstAmt,
            totalAmountInr = total,
            paymentMode = safePayment,
            upiRef = if (safePayment == "UPI_PAID") "UPI${Random.nextLong(1000000000L, 9999999999L)}" else null,
            status = "NEW",
            createdAt = nowTs,
            updatedAt = nowTs
        )
        _orders.update { listOf(order) + it }
        return Result.success(order)
    }

    override suspend fun scheduleOrderPickup(
        userId: String,
        orderId: String,
        courierPartner: String,
        pickupSlot: String
    ): Result<String> {
        val trackingId = "SR${Random.nextInt(10000000, 99999999)}IN"
        _orders.update { list ->
            list.map { order ->
                if (order.id == orderId) {
                    order.copy(
                        status = "PICKUP_SCHEDULED",
                        courierPartner = courierPartner.ifBlank { "Shiprocket Express" },
                        pickupSlot = pickupSlot.ifBlank { "Tomorrow 10:00 AM" },
                        trackingId = trackingId,
                        updatedAt = nowTs
                    )
                } else order
            }
        }
        return Result.success(trackingId)
    }

    override suspend fun advanceOrderStatus(
        userId: String,
        orderId: String,
        nextStatus: String
    ): Result<Unit> {
        _orders.update { list ->
            list.map { order ->
                if (order.id == orderId && order.status !in listOf("DELIVERED", "CANCELLED")) {
                    order.copy(status = nextStatus, updatedAt = nowTs)
                } else order
            }
        }
        return Result.success(Unit)
    }

    override suspend fun addLedgerEntry(
        userId: String,
        entryType: String,
        partyName: String,
        description: String,
        amountInr: Double,
        gstRatePercent: Int,
        hsnCode: String?,
        paymentMode: String,
        settled: Boolean,
        invoiceNumber: String?
    ): Result<String> {
        val id = "demo_led_${System.currentTimeMillis()}"
        val safeAmt = GstCalculator.round2(amountInr.coerceAtLeast(0.0))
        val (_, gstAmt) = if (entryType == "SALE" || entryType == "PURCHASE") {
            GstCalculator.splitInclusiveGst(safeAmt, GstCalculator.normalizeGstRate(gstRatePercent))
        } else Pair(safeAmt, 0.0)
        val generatedInvoice = invoiceNumber?.takeIf { it.isNotBlank() }
            ?: if (entryType == "SALE") "INV-2026-${Random.nextInt(1000, 9999)}" else null
        val entry = LedgerEntry(
            id = id,
            userId = GUEST_UID,
            entryType = entryType,
            partyName = partyName.trim().ifBlank { "Walk-in Customer" }.take(80),
            description = description.trim().ifBlank { entryType }.take(240),
            amountInr = safeAmt,
            gstAmountInr = gstAmt,
            hsnCode = hsnCode,
            paymentMode = paymentMode,
            settled = settled,
            invoiceNumber = generatedInvoice,
            createdAt = nowTs,
            updatedAt = nowTs
        )
        _ledger.update { listOf(entry) + it }
        return Result.success(generatedInvoice ?: id)
    }

    override suspend fun settleLedgerEntry(
        userId: String,
        entryId: String,
        paymentMode: String
    ): Result<Unit> {
        _ledger.update { list ->
            list.map { entry ->
                if (entry.id == entryId) {
                    entry.copy(settled = true, paymentMode = paymentMode, updatedAt = nowTs)
                } else entry
            }
        }
        return Result.success(Unit)
    }

    override suspend fun deleteLedgerEntry(userId: String, entryId: String): Result<Unit> {
        _ledger.update { list -> list.filterNot { it.id == entryId } }
        return Result.success(Unit)
    }

    companion object {
        const val GUEST_UID = "guest_demo_merchant"
    }
}
