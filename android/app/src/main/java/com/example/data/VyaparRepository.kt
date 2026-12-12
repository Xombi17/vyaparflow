package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class VyaparRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) : VyaparDataSource {
    // Always initialize with provisioned named database ID from R.string.firestore_database_id
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user operation." }
        }
        return uid
    }

    override suspend fun applySupplierRestock(userId: String, product: Product, quantity: Long): Result<Unit> {
        val uid = try { requireUserId(userId) } catch (e: Exception) { return Result.failure(e) }
        if (product.id.isBlank() || product.id.contains('/') || product.userId != uid ||
            product.hasPendingWrites || quantity !in 1..1_000_000 ||
            reviewedRestockTarget(product.stockQty, quantity) == null) {
            return Result.failure(IllegalArgumentException("Invalid product, stock, timestamp or quantity. Review again."))
        }
        val ref = db.collection("users").document(uid).collection("products").document(product.id)
        return try {
            db.runTransaction { transaction ->
                requireUserId(uid)
                val snapshot = transaction.get(ref)
                val target = supplierRestockSnapshotTarget(uid, product, quantity, snapshot.exists(),
                    snapshot.getString("userId"), snapshot.getLong("stockQty"), snapshot.getTimestamp("updatedAt"))
                    ?: throw IllegalStateException("Product or reviewed stock changed; verify before starting again.")
                transaction.update(ref, mapOf("stockQty" to target, "updatedAt" to FieldValue.serverTimestamp()))
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Diagnostic only; even a matching server value cannot identify this operation.
            val observed = try {
                requireUserId(uid)
                val server = ref.get(Source.SERVER).await()
                if (server.exists()) server.getLong("stockQty") else null
            } catch (cancelled: CancellationException) { throw cancelled }
              catch (_: Exception) { null }
            val detail = if (observed == null) "Server stock unavailable." else "Server currently reports stock $observed."
            Result.failure(IllegalStateException("Outcome unresolved. $detail Verify stock before a new review; this reading cannot prove the draft applied.", e))
        }
    }

    override fun observeProfile(userId: String): Flow<MerchantProfile?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            MerchantProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    override fun observeProducts(userId: String): Flow<List<Product>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/products"
        emitAll(
            db.collection("users").document(uid).collection("products")
                .snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.toObject(
                            Product::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )?.copy(
                            hasPendingWrites = doc.metadata.hasPendingWrites()
                        )
                    }.sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeOrders(userId: String): Flow<List<Order>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/orders"
        emitAll(
            db.collection("users").document(uid).collection("orders")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Order::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeLedger(userId: String): Flow<List<LedgerEntry>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/ledger"
        emitAll(
            db.collection("users").document(uid).collection("ledger")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LedgerEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override suspend fun ensureMerchantProfile(
        userId: String,
        defaultOwnerName: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val cleanOwner = defaultOwnerName.trim().ifBlank { "Bharat Merchant" }.take(80)
                val defaultShop = "${cleanOwner.substringBefore(" ")}'s Vyapar Store".take(80)
                val payload = mapOf(
                    "userId" to uid,
                    "shopName" to defaultShop,
                    "ownerName" to cleanOwner,
                    "city" to "Pune, Maharashtra",
                    "businessCategory" to BusinessCategory.APPAREL_HANDLOOM.displayName,
                    "preferredDialect" to VoiceDialect.HINDI.localeTag,
                    "ondcSellerEnabled" to true,
                    "whatsappCatalogEnabled" to true,
                    "onboardingCompleted" to false,
                    "walkthroughCompleted" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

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
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val validDialect = VoiceDialect.fromLocaleTag(preferredDialect).localeTag
            val payload = mutableMapOf<String, Any>(
                "shopName" to shopName.trim().ifBlank { "My Vyapar Store" }.take(80),
                "ownerName" to ownerName.trim().ifBlank { "Merchant" }.take(80),
                "city" to city.trim().ifBlank { "India" }.take(60),
                "businessCategory" to businessCategory.trim().ifBlank { BusinessCategory.APPAREL_HANDLOOM.displayName }.take(60),
                "preferredDialect" to validDialect,
                "ondcSellerEnabled" to ondcSellerEnabled,
                "whatsappCatalogEnabled" to whatsappCatalogEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            payload["gstin"] = gstin.trim().uppercase().take(20)
            payload["udyamNumber"] = udyamNumber.trim().uppercase().take(32)
            payload["upiId"] = upiId.trim().take(64)

            db.collection("users").document(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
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
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val validDialect = VoiceDialect.fromLocaleTag(preferredDialect).localeTag
            val docRef = db.collection("users").document(uid)
            val existing = runCatching { docRef.get().await() }.getOrNull()
            val updatePayload = mutableMapOf<String, Any>(
                "shopName" to shopName.trim().ifBlank { "My Vyapar Store" }.take(80),
                "ownerName" to ownerName.trim().ifBlank { "Merchant" }.take(80),
                "city" to city.trim().ifBlank { "India" }.take(60),
                "businessCategory" to businessCategory.trim().ifBlank { BusinessCategory.APPAREL_HANDLOOM.displayName }.take(60),
                "preferredDialect" to validDialect,
                "gstin" to gstin.trim().uppercase().take(20),
                "upiId" to upiId.trim().take(64),
                "ondcSellerEnabled" to ondcSellerEnabled,
                "whatsappCatalogEnabled" to whatsappCatalogEnabled,
                "onboardingCompleted" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing != null && existing.exists()) {
                docRef.update(updatePayload).await()
            } else {
                updatePayload["userId"] = uid
                updatePayload["walkthroughCompleted"] = false
                updatePayload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun markWalkthroughCompleted(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).update(
                mapOf(
                    "walkthroughCompleted" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updatePreferredDialect(userId: String, dialect: VoiceDialect): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).update(
                mapOf(
                    "preferredDialect" to dialect.localeTag,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun addProduct(
        userId: String,
        draft: CatalogDraft,
        ondcPublished: Boolean,
        whatsappPublished: Boolean,
        photoThumbnailBase64: String?,
        documentId: String?
    ): Result<String> {
        var docPath = "users/$userId/products"
        return try {
            val uid = requireUserId(userId)
            val collection = db.collection("users").document(uid).collection("products")
            val sanitizedId = documentId?.trim()
                ?.filter { it.isLetterOrDigit() || it == '_' || it == '-' }
                ?.take(128)
                ?.takeIf { it.isNotEmpty() }
            val docRef = if (sanitizedId != null) collection.document(sanitizedId) else collection.document()
            docPath = docRef.path

            val cleanNameEn = draft.nameEnglish.trim().ifBlank { "Untitled Product" }.take(120)
            val cleanNameReg = draft.nameRegional.trim().ifBlank { cleanNameEn }.take(120)
            val prefix = cleanNameEn.uppercase().filter { it.isLetter() }.take(3).ifBlank { "SKU" }
            val skuSuffix = docRef.id.filter { it.isLetterOrDigit() }.takeLast(4).uppercase()
                .ifBlank { Random.nextInt(100, 999).toString() }
            val skuCode = "VF-$prefix-$skuSuffix".take(40)
            val normalizedGst = GstCalculator.normalizeGstRate(draft.gstRatePercent)
            val cleanVariants = draft.variants
                .map { it.trim().take(40) }
                .filter { it.isNotEmpty() }
                .take(12)
            val cleanHsn = draft.hsnCode.trim().filter { it.isDigit() }.ifBlank { "6205" }.take(12)
            val safeHsn = if (cleanHsn.length < 2) "6205" else cleanHsn
            val safeLowStockThreshold = draft.lowStockThreshold.coerceIn(0, 100_000).toLong()

            val mutableFields = mutableMapOf<String, Any?>(
                "nameEnglish" to cleanNameEn,
                "nameRegional" to cleanNameReg,
                "category" to draft.category.trim().ifBlank { "General" }.take(50),
                "priceInr" to GstCalculator.round2(draft.priceInr.coerceIn(0.0, 10_000_000.0)),
                "stockQty" to draft.stockQty.coerceIn(0, 1_000_000).toLong(),
                "lowStockThreshold" to safeLowStockThreshold,
                "unit" to draft.unit.trim().ifBlank { "piece" }.take(24),
                "variants" to cleanVariants,
                "hsnCode" to safeHsn,
                "gstRatePercent" to normalizedGst.toLong(),
                "seoDescriptionEn" to draft.seoDescriptionEn.trim().ifBlank { cleanNameEn }.take(600),
                "seoDescriptionRegional" to draft.seoDescriptionRegional.trim().ifBlank { cleanNameReg }.take(600),
                "ondcPublished" to ondcPublished,
                "whatsappPublished" to whatsappPublished,
                "photoThumbnailBase64" to photoThumbnailBase64?.takeIf { it.isNotBlank() && it.length <= 120_000 },
                "updatedAt" to FieldValue.serverTimestamp()
            )

            // Idempotency guard: if a retried write targets an already-synced deterministic ID, update mutable fields
            // cleanly instead of overwriting immutable createdAt/skuCode or creating a duplicate record.
            val existingSnap = if (sanitizedId != null) runCatching { docRef.get().await() }.getOrNull() else null
            if (existingSnap != null && existingSnap.exists()) {
                @Suppress("UNCHECKED_CAST")
                val updatePayload = mutableFields.filterValues { it != null } as Map<String, Any>
                docRef.update(updatePayload).await()
            } else {
                val createMap = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "skuCode" to skuCode,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                createMap.putAll(mutableFields)
                @Suppress("UNCHECKED_CAST")
                val createPayload = createMap.filterValues { it != null } as Map<String, Any>
                docRef.set(createPayload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateProductStockAndChannels(
        userId: String,
        productId: String,
        newStockQty: Long,
        ondcPublished: Boolean,
        whatsappPublished: Boolean
    ): Result<Unit> {
        val path = "users/$userId/products/$productId"
        return try {
            val uid = requireUserId(userId)
            require(productId.isNotBlank()) { "Product ID must not be blank." }
            db.collection("users").document(uid).collection("products").document(productId)
                .update(
                    mapOf(
                        "stockQty" to newStockQty.coerceIn(0L, 1_000_000L),
                        "ondcPublished" to ondcPublished,
                        "whatsappPublished" to whatsappPublished,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteProduct(userId: String, productId: String): Result<Unit> {
        val path = "users/$userId/products/$productId"
        return try {
            val uid = requireUserId(userId)
            require(productId.isNotBlank()) { "Product ID must not be blank." }
            db.collection("users").document(uid).collection("products").document(productId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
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
        var docPath = "users/$userId/orders"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("orders").document()
            docPath = docRef.path

            val safeChannel = if (channel in listOf("ONDC", "WHATSAPP", "WALK_IN")) channel else "ONDC"
            val safePayment = if (paymentMode in listOf("UPI_PAID", "COD", "UDHAAR")) paymentMode else "UPI_PAID"
            val safeQty = quantity.coerceIn(1, 100_000)
            val safeUnit = GstCalculator.round2(unitPriceInr.coerceIn(0.0, 10_000_000.0))
            val total = GstCalculator.round2(safeUnit * safeQty)
            val normalizedGst = GstCalculator.normalizeGstRate(gstRatePercent)
            val (taxable, gstAmt) = GstCalculator.splitInclusiveGst(total, normalizedGst)
            val orderNum = "${safeChannel.take(4)}-2026-${Random.nextInt(1000, 9999)}"
            val upiRef = if (safePayment == "UPI_PAID") "UPI${Random.nextLong(1000000000L, 9999999999L)}" else null
            val safeHsn = hsnCode.trim().filter { it.isDigit() }.take(12).let { if (it.length < 2) "6205" else it }

            val rawMap = mutableMapOf<String, Any?>(
                "userId" to uid,
                "orderNumber" to orderNum,
                "buyerName" to buyerName.trim().ifBlank { "Customer" }.take(80),
                "buyerCity" to buyerCity.trim().ifBlank { "Pune" }.take(60),
                "buyerPhone" to buyerPhone?.trim()?.takeIf { it.isNotEmpty() }?.take(20),
                "channel" to safeChannel,
                "productName" to productName.trim().ifBlank { "Store Item" }.take(120),
                "hsnCode" to safeHsn,
                "gstRatePercent" to normalizedGst.toLong(),
                "quantity" to safeQty.toLong(),
                "unitPriceInr" to safeUnit,
                "taxableAmountInr" to taxable,
                "gstAmountInr" to gstAmt,
                "totalAmountInr" to total,
                "paymentMode" to safePayment,
                "upiRef" to upiRef,
                "status" to "NEW",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            @Suppress("UNCHECKED_CAST")
            val payload = rawMap.filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()

            Result.success(
                Order(
                    id = docRef.id,
                    userId = uid,
                    orderNumber = orderNum,
                    buyerName = buyerName.trim().ifBlank { "Customer" }.take(80),
                    buyerCity = buyerCity.trim().ifBlank { "Pune" }.take(60),
                    buyerPhone = buyerPhone,
                    channel = safeChannel,
                    productName = productName.trim().ifBlank { "Store Item" }.take(120),
                    hsnCode = safeHsn,
                    gstRatePercent = normalizedGst.toLong(),
                    quantity = safeQty.toLong(),
                    unitPriceInr = safeUnit,
                    taxableAmountInr = taxable,
                    gstAmountInr = gstAmt,
                    totalAmountInr = total,
                    paymentMode = safePayment,
                    upiRef = upiRef,
                    status = "NEW"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun scheduleOrderPickup(
        userId: String,
        orderId: String,
        courierPartner: String,
        pickupSlot: String
    ): Result<String> {
        val path = "users/$userId/orders/$orderId"
        return try {
            val uid = requireUserId(userId)
            require(orderId.isNotBlank()) { "Order ID must not be blank." }
            val trackingId = "SR${Random.nextInt(10000000, 99999999)}IN"
            db.collection("users").document(uid).collection("orders").document(orderId)
                .update(
                    mapOf(
                        "status" to "PICKUP_SCHEDULED",
                        "courierPartner" to courierPartner.trim().ifBlank { "Shiprocket Express" }.take(50),
                        "pickupSlot" to pickupSlot.trim().ifBlank { "Tomorrow 10:00 AM" }.take(60),
                        "trackingId" to trackingId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(trackingId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun advanceOrderStatus(
        userId: String,
        orderId: String,
        nextStatus: String
    ): Result<Unit> {
        val path = "users/$userId/orders/$orderId"
        return try {
            val uid = requireUserId(userId)
            require(orderId.isNotBlank()) { "Order ID must not be blank." }
            require(nextStatus in listOf("DISPATCHED", "DELIVERED", "CANCELLED")) {
                "Unsupported status transition: $nextStatus"
            }
            db.collection("users").document(uid).collection("orders").document(orderId)
                .update(
                    mapOf(
                        "status" to nextStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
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
        var docPath = "users/$userId/ledger"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("ledger").document()
            docPath = docRef.path

            val safeType = if (entryType in listOf("SALE", "PURCHASE", "UDHAAR_GIVEN", "UDHAAR_RECEIVED", "EXPENSE")) {
                entryType
            } else "SALE"
            val safePay = if (paymentMode in listOf("UPI", "CASH", "UDHAAR", "BANK")) paymentMode else "UPI"
            val safeAmt = GstCalculator.round2(amountInr.coerceIn(0.0, 100_000_000.0))
            val (_, gstAmt) = if (safeType == "SALE" || safeType == "PURCHASE") {
                GstCalculator.splitInclusiveGst(safeAmt, GstCalculator.normalizeGstRate(gstRatePercent))
            } else Pair(safeAmt, 0.0)
            val generatedInvoice = invoiceNumber?.trim()?.takeIf { it.isNotEmpty() }
                ?: if (safeType == "SALE") "INV-2026-${Random.nextInt(1000, 9999)}" else null

            val rawMap = mutableMapOf<String, Any?>(
                "userId" to uid,
                "entryType" to safeType,
                "partyName" to partyName.trim().ifBlank { "Walk-in Customer" }.take(80),
                "description" to description.trim().ifBlank { safeType }.take(240),
                "amountInr" to safeAmt,
                "gstAmountInr" to gstAmt,
                "hsnCode" to hsnCode?.trim()?.filter { it.isDigit() }?.takeIf { it.length >= 2 }?.take(12),
                "paymentMode" to safePay,
                "settled" to settled,
                "invoiceNumber" to generatedInvoice?.take(40),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            @Suppress("UNCHECKED_CAST")
            val payload = rawMap.filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            Result.success(generatedInvoice ?: docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun settleLedgerEntry(
        userId: String,
        entryId: String,
        paymentMode: String
    ): Result<Unit> {
        val path = "users/$userId/ledger/$entryId"
        return try {
            val uid = requireUserId(userId)
            require(entryId.isNotBlank()) { "Ledger entry ID must not be blank." }
            val safePay = if (paymentMode in listOf("UPI", "CASH", "UDHAAR", "BANK")) paymentMode else "UPI"
            db.collection("users").document(uid).collection("ledger").document(entryId)
                .update(
                    mapOf(
                        "settled" to true,
                        "paymentMode" to safePay,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteLedgerEntry(userId: String, entryId: String): Result<Unit> {
        val path = "users/$userId/ledger/$entryId"
        return try {
            val uid = requireUserId(userId)
            require(entryId.isNotBlank()) { "Ledger entry ID must not be blank." }
            db.collection("users").document(uid).collection("ledger").document(entryId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
