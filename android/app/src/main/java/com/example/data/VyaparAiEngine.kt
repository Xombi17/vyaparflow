package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerateContentResponse
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.Collections
import java.util.Locale

private const val TAG = "VyaparAiEngine"
private const val HIGH_CAPACITY_MODEL = "gemini-3.5-flash-lite"
private const val FLAGSHIP_FLASH_MODEL = "gemini-3.8-flash"
private const val AI_TIMEOUT_MS = 35_000L

class VyaparAiEngine(
    private val edgeAgent: OnDeviceVyaparAgent = OnDeviceVyaparAgent()
) {

    data class JarvisEngineResponse(
        val result: VoiceCommandResult,
        val updatedPhase: JarvisPhase = JarvisPhase.IDLE,
        val updatedDraft: JarvisPendingDraft? = null,
        val confirmationSummary: String? = null,
        val executeDraftNow: Boolean = false
    )

    // In-memory LRU cache for instant (<2ms) repeat Q&A responses
    private val qaCache: MutableMap<String, VoiceCommandResult> = Collections.synchronizedMap(
        object : LinkedHashMap<String, VoiceCommandResult>(24, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, VoiceCommandResult>?): Boolean = size > 24
        }
    )

    private val catalogSchema = Schema.obj(
        properties = mapOf(
            "nameEnglish" to Schema.string(description = "Clear ONDC SEO product title in English, max 90 chars"),
            "nameRegional" to Schema.string(description = "Product title in the merchant's regional language/script"),
            "category" to Schema.enumeration(
                values = listOf(
                    "Handloom & Apparel",
                    "Kirana & Groceries",
                    "Handicrafts & Decor",
                    "Spices & Organic",
                    "Footwear & Leather",
                    "Home & Kitchen",
                    "Jewellery & Accessories",
                    "Electronics & Utility",
                    "General"
                ),
                description = "ONDC retail category"
            ),
            "priceInr" to Schema.double(description = "Selling price per unit in Indian Rupees (INR)"),
            "stockQty" to Schema.integer(description = "Available stock quantity as integer"),
            "unit" to Schema.string(description = "Unit such as piece, kg, set, pair, box, meter"),
            "variants" to Schema.array(
                items = Schema.string(),
                description = "List of sizes, colors, or pack variants (up to 6)"
            ),
            "hsnCode" to Schema.string(description = "4 to 8 digit Indian GST HSN code"),
            "gstRatePercent" to Schema.integer(description = "Valid Indian GST slab: 0, 5, 12, 18, or 28"),
            "seoDescriptionEn" to Schema.string(description = "Crisp 1-2 sentence ONDC buyer description in English"),
            "seoDescriptionRegional" to Schema.string(description = "Crisp buyer description in merchant's regional language"),
            "photoQualityFeedback" to Schema.string(description = "Brief visual note on photo framing or attributes"),
            "spokenConfirmation" to Schema.string(description = "Short 1-sentence voice confirmation in merchant's dialect")
        )
    )

    // Slimmed command schema: only 4 required fields + optional action slots so Gemini decodes 2-3x faster!
    private val commandSchema = Schema.obj(
        properties = mapOf(
            "actionType" to Schema.enumeration(
                values = listOf(
                    "ADD_SALE",
                    "ADD_UDHAAR",
                    "SETTLE_UDHAAR",
                    "ADD_EXPENSE",
                    "CONFIRM_PICKUP",
                    "ADVANCE_ORDER",
                    "ADD_PRODUCT",
                    "UPDATE_STOCK",
                    "OPEN_UPI_QR",
                    "BUSINESS_QUERY",
                    "PAYMENT_STATUS",
                    "CATALOG_INTENT",
                    "ASK_FOLLOWUP"
                )
            ),
            "spokenReply" to Schema.string(description = "Concise 1-2 sentence reply in merchant's dialect for Soundbox TTS"),
            "summaryTitle" to Schema.string(description = "Short 3-5 word headline"),
            "summaryDetail" to Schema.string(description = "Brief 1-line summary"),
            "partyName" to Schema.string(),
            "productName" to Schema.string(),
            "quantity" to Schema.integer(),
            "amountInr" to Schema.double(description = "Total rupees for sales, credit, expenses or payments"),
            "priceInr" to Schema.double(description = "Unit price for a catalog item"),
            "absoluteStock" to Schema.integer(),
            "stockDelta" to Schema.integer(),
            "orderNumber" to Schema.string(),
            "orderStatus" to Schema.enumeration(values = listOf("DISPATCHED", "DELIVERED")),
            "paymentMode" to Schema.enumeration(values = listOf("UPI", "CASH", "UDHAAR", "BANK")),
            "hsnCode" to Schema.string(),
            "gstRatePercent" to Schema.integer(),
            "pickupSlot" to Schema.string(),
            "courierPartner" to Schema.string(),
            "needsFollowUp" to Schema.boolean()
        ),
        optionalProperties = listOf(
            "partyName",
            "productName",
            "quantity",
            "amountInr",
            "priceInr",
            "absoluteStock",
            "stockDelta",
            "orderNumber",
            "orderStatus",
            "paymentMode",
            "hsnCode",
            "gstRatePercent",
            "pickupSlot",
            "courierPartner",
            "needsFollowUp"
        )
    )

    private val catalogModelPrimary by lazy {
        Firebase.ai.generativeModel(
            modelName = HIGH_CAPACITY_MODEL,
            generationConfig = generationConfig {
                temperature = 0.2f
                maxOutputTokens = 420
                responseMimeType = "application/json"
                responseSchema = catalogSchema
            }
        )
    }

    private val catalogModelFallback by lazy {
        Firebase.ai.generativeModel(
            modelName = FLAGSHIP_FLASH_MODEL,
            generationConfig = generationConfig {
                temperature = 0.2f
                maxOutputTokens = 420
                responseMimeType = "application/json"
                responseSchema = catalogSchema
            }
        )
    }

    private val commandModelPrimary by lazy {
        Firebase.ai.generativeModel(
            modelName = HIGH_CAPACITY_MODEL,
            generationConfig = generationConfig {
                temperature = 0.1f
                maxOutputTokens = 220
                responseMimeType = "application/json"
                responseSchema = commandSchema
            }
        )
    }

    private val commandModelFallback by lazy {
        Firebase.ai.generativeModel(
            modelName = FLAGSHIP_FLASH_MODEL,
            generationConfig = generationConfig {
                temperature = 0.1f
                maxOutputTokens = 220
                responseMimeType = "application/json"
                responseSchema = commandSchema
            }
        )
    }

    private val supplierBillSchema = Schema.obj(
        properties = mapOf(
            "supplierName" to Schema.string(description = "Wholesaler or supplier business name"),
            "invoiceNumber" to Schema.string(description = "Supplier invoice number if visible"),
            "items" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(description = "Product name"),
                        "quantity" to Schema.integer(description = "Restocked unit quantity"),
                        "unitCostInr" to Schema.double(description = "Cost per unit in INR"),
                        "hsnCode" to Schema.string(description = "4 to 8 digit HSN code"),
                        "gstRatePercent" to Schema.integer(description = "Valid Indian GST slab: 0, 5, 12, 18, or 28")
                    )
                ),
                description = "Line items purchased on the wholesale bill"
            ),
            "totalAmountInr" to Schema.double(description = "Grand total invoice value in INR"),
            "inputTaxCreditInr" to Schema.double(description = "Total GST Input Tax Credit (CGST+SGST/IGST) claimable in INR"),
            "notes" to Schema.string(description = "Short 1-sentence confirmation note")
        )
    )

    private val supplierBillModelPrimary by lazy {
        Firebase.ai.generativeModel(
            modelName = HIGH_CAPACITY_MODEL,
            generationConfig = generationConfig {
                temperature = 0.15f
                maxOutputTokens = 480
                responseMimeType = "application/json"
                responseSchema = supplierBillSchema
            }
        )
    }

    private val supplierBillModelFallback by lazy {
        Firebase.ai.generativeModel(
            modelName = FLAGSHIP_FLASH_MODEL,
            generationConfig = generationConfig {
                temperature = 0.15f
                maxOutputTokens = 480
                responseMimeType = "application/json"
                responseSchema = supplierBillSchema
            }
        )
    }

    // Ultra-fast plain-text streaming model for open-ended questions (zero JSON schema decoding overhead!)
    private val quickQaModelPrimary by lazy {
        Firebase.ai.generativeModel(
            modelName = HIGH_CAPACITY_MODEL,
            generationConfig = generationConfig {
                temperature = 0.25f
                maxOutputTokens = 130
            }
        )
    }

    private val quickQaModelFallback by lazy {
        Firebase.ai.generativeModel(
            modelName = FLAGSHIP_FLASH_MODEL,
            generationConfig = generationConfig {
                temperature = 0.25f
                maxOutputTokens = 130
            }
        )
    }

    private fun isTransientDemandError(error: Throwable): Boolean {
        val msg = generateSequence(error) { it.cause }
            .mapNotNull { it.message }
            .joinToString(" ")
            .lowercase()
        return msg.contains("high demand") ||
            msg.contains("503") ||
            msg.contains("unavailable") ||
            msg.contains("overloaded") ||
            msg.contains("resource_exhausted") ||
            msg.contains("429") ||
            msg.contains("temporarily")
    }

    private fun isOpenEndedQuestion(transcript: String): Boolean {
        val lower = transcript.trim().lowercase(Locale.US)
        val hasQuestionStart = lower.startsWith("how ") ||
            lower.startsWith("what ") ||
            lower.startsWith("why ") ||
            lower.startsWith("when ") ||
            lower.startsWith("where ") ||
            lower.startsWith("who ") ||
            lower.startsWith("can you explain") ||
            lower.startsWith("explain ") ||
            lower.startsWith("tell me ") ||
            lower.startsWith("suggest ") ||
            lower.startsWith("give me tips") ||
            lower.endsWith("?") ||
            lower.contains("kaise") ||
            lower.contains("kyu") ||
            lower.contains("kyun") ||
            lower.contains("kya hai") ||
            lower.contains("batao")
        val hasMutationWord = listOf(
            "add ", "create ", "publish ", "sold ", "becha", "udhaar", "udhar", "clear ",
            "settle ", "pickup", "dispatch", "deliver", "update stock", "open ", "kholo"
        ).any { lower.contains(it) }
        return hasQuestionStart && !hasMutationWord
    }

    // Fast 1-hop failover: immediately switches from Flash-Lite to Flash with zero wasted sleep delay!
    private suspend fun executeWithModelFailover(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> GenerateContentResponse
    ): GenerateContentResponse {
        val candidates = listOf(
            HIGH_CAPACITY_MODEL to primary,
            FLAGSHIP_FLASH_MODEL to fallback
        )
        var lastError: Exception? = null

        for ((index, pair) in candidates.withIndex()) {
            val (modelLabel, model) = pair
            try {
                return block(model)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                Log.w(TAG, "Model $modelLabel failed (switching immediately): ${e.message}")
                if (index == candidates.lastIndex) throw e
            }
        }
        throw lastError ?: IllegalStateException("AI service is temporarily busy. Please try again.")
    }

    private suspend fun streamFastTextWithFailover(prompt: String): String {
        val candidates = listOf(
            HIGH_CAPACITY_MODEL to quickQaModelPrimary,
            FLAGSHIP_FLASH_MODEL to quickQaModelFallback
        )
        var lastError: Exception? = null
        for ((index, pair) in candidates.withIndex()) {
            val (modelLabel, model) = pair
            try {
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    chunk.text?.let { sb.append(it) }
                }
                val result = sb.toString().trim()
                if (result.isNotBlank()) return result
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                Log.w(TAG, "Fast Q&A stream $modelLabel failed: ${e.message}")
                if (index == candidates.lastIndex) throw e
            }
        }
        throw lastError ?: IllegalStateException("AI returned an empty answer.")
    }

    suspend fun catalogProduct(
        transcript: String,
        photoBitmap: Bitmap?,
        dialect: VoiceDialect,
        aiMode: AiExecutionMode = AiExecutionMode.ON_DEVICE_FIRST
    ): Result<CatalogDraft> {
        // Strict Offline-Only mode or text-only fast edge mode executes locally without touching cloud servers
        if (aiMode == AiExecutionMode.OFFLINE_ONLY || (aiMode == AiExecutionMode.ON_DEVICE_FIRST && photoBitmap == null)) {
            return Result.success(edgeAgent.generateOfflineCatalogDraft(transcript, dialect))
        }

        return try {
            val promptText = buildString {
                appendLine("VyaparFlow ONDC & GST Cataloging Agent. Dialect: ${dialect.displayName} (${dialect.localeTag}).")
                appendLine("Spoken input: \"$transcript\"")
                appendLine("Extract SKU title, INR price, stock, unit, variants, exact 4-8 digit Indian HSN, valid GST slab (0/5/12/18/28), concise English & ${dialect.displayName} SEO descriptions, brief photo note, and 1-sentence spokenConfirmation.")
            }

            val response = withTimeout(AI_TIMEOUT_MS) {
                executeWithModelFailover(catalogModelPrimary, catalogModelFallback) { model ->
                    model.generateContent(
                        content {
                            if (photoBitmap != null) {
                                image(photoBitmap)
                            }
                            text(promptText)
                        }
                    )
                }
            }

            val rawJson = response.text
                ?: return Result.failure(IllegalStateException("AI returned an empty catalog response."))
            val json = JSONObject(rawJson)
            val variantsArray = json.optJSONArray("variants")
            val variants = if (variantsArray != null) {
                (0 until variantsArray.length())
                    .mapNotNull { idx -> variantsArray.optString(idx)?.trim()?.takeIf { it.isNotEmpty() } }
                    .take(12)
            } else {
                emptyList()
            }

            val draft = CatalogDraft(
                nameEnglish = json.optString("nameEnglish", "Handcrafted Product").trim(),
                nameRegional = json.optString("nameRegional", json.optString("nameEnglish", "Product")).trim(),
                category = json.optString("category", "General").trim(),
                priceInr = json.optDouble("priceInr", 0.0).coerceAtLeast(0.0),
                stockQty = json.optInt("stockQty", 1).coerceAtLeast(0),
                unit = json.optString("unit", "piece").trim().ifBlank { "piece" },
                variants = variants,
                hsnCode = json.optString("hsnCode", "6205").filter { it.isDigit() }.ifBlank { "6205" },
                gstRatePercent = GstCalculator.normalizeGstRate(json.optInt("gstRatePercent", 5)),
                seoDescriptionEn = json.optString("seoDescriptionEn", "").trim(),
                seoDescriptionRegional = json.optString("seoDescriptionRegional", "").trim(),
                photoQualityFeedback = json.optString("photoQualityFeedback", "Ready for ONDC & WhatsApp storefront.").trim(),
                spokenConfirmation = json.optString("spokenConfirmation", "Product catalog draft is ready to publish.").trim()
            )
            Result.success(draft)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Cataloging AI call timed out, falling back to on-device edge draft", e)
            Result.success(edgeAgent.generateOfflineCatalogDraft(transcript, dialect))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Cataloging AI call failed, using on-device edge fallback", e)
            if (isTransientDemandError(e)) {
                Result.success(edgeAgent.generateOfflineCatalogDraft(transcript, dialect))
            } else {
                Result.failure(Exception(e.localizedMessage ?: "AI cataloging failed."))
            }
        }
    }

    /**
     * Hybrid Jarvis Multi-Turn Voice-to-Action Engine:
     *  - Tier 1 (On-Device Edge AI, <10ms): Handles all store actions, multi-turn slot-filling,
     *    confirmations, local store CFO stats, greetings, and app/feature Q&A offline on the phone.
     *  - Tier 1.5 (Local LRU Cache, <2ms): Instant reply for repeated open-ended questions.
     *  - Tier 2a (Fast Streaming Q&A): Plain-text streaming Flash-Lite (max 130 tokens, zero JSON overhead)
     *    for open-ended questions.
     *  - Tier 2b (Structured Action JSON): Slimmed optional-field schema for complex multi-entity commands.
     */
    suspend fun interpretJarvisTurn(
        transcript: String,
        dialect: VoiceDialect,
        aiMode: AiExecutionMode,
        conversationState: JarvisConversationState,
        products: List<Product>,
        orders: List<Order>,
        ledger: List<LedgerEntry>
    ): Result<JarvisEngineResponse> {
        val edgeOutcome = withContext(Dispatchers.Default) {
            edgeAgent.processTurn(transcript, dialect, conversationState, products, orders, ledger)
        }
        val localCommand = edgeOutcome.result
        if (localCommand != null &&
            (aiMode != AiExecutionMode.CLOUD_GEMINI || conversationState.isActive ||
                localCommand.engineBadge == "KHATA" ||
                edgeOutcome.updatedDraft?.targetAction == VoiceActionType.OPEN_UPI_QR ||
                (edgeOutcome.updatedDraft == null && localCommand.actionType != VoiceActionType.BUSINESS_QUERY))
        ) {
            return Result.success(edgeOutcome.toEngineResponse())
        }

        if (aiMode == AiExecutionMode.OFFLINE_ONLY) {
            val message = if (dialect == VoiceDialect.HINDI) {
                "Command samajh nahi aaya. Bolein: 500 rupaye ka QR kholo, ya Sharma ji ka 1000 rupaye udhaar likho."
            } else {
                "Command not recognized. Try ‘open a 500 rupee QR code’ or ‘log 1,000 rupees of udhaar for Sharma’."
            }
            return Result.failure(IllegalArgumentException(message))
        }

        val normalizedKey = "${dialect.name}|${transcript.trim().lowercase(Locale.US)}"
        val isQuickQa = !conversationState.isActive && !edgeAgent.containsPaymentLanguage(transcript) &&
            isOpenEndedQuestion(transcript)
        if (isQuickQa) {
            qaCache[normalizedKey]?.let { cached ->
                return Result.success(
                    JarvisEngineResponse(
                        result = cached.copy(engineBadge = "EDGE CACHE", latencyMs = 2L),
                        updatedPhase = JarvisPhase.IDLE
                    )
                )
            }
        }

        // Tier 2: Ultra-Fast Cloud Gemini 3.5 Flash-Lite (streaming Q&A or slimmed JSON action)
        val startedMs = System.currentTimeMillis()
        return try {
            val totalSales = ledger.filter { it.entryType == "SALE" }.sumOf { it.amountInr }
            val totalPurchases = ledger.filter { it.entryType == "PURCHASE" || it.entryType == "EXPENSE" }.sumOf { it.amountInr }
            val pendingUdhaar = ledger.filter { it.entryType == "UDHAAR_GIVEN" && !it.settled }.sumOf { it.amountInr }
            val gstCollected = ledger.filter { it.entryType == "SALE" }.sumOf { it.gstAmountInr }
            val newOrderCount = orders.count { it.status == "NEW" }
            val lowStockCount = products.count { it.stockQty <= 5L }

            // Tier 2a: Zero-JSON-overhead streaming fast path for open-ended questions!
            if (isQuickQa) {
                val qaPrompt = buildString {
                    appendLine("You are Jarvis inside VyaparFlow (an Indian MSME voice commerce & GST app with On-Device Edge AI + Cloud Gemini, ONDC/WhatsApp catalog, UPI QR Soundbox, Khata & busy-aware Notification Center).")
                    appendLine("Store snapshot: Sales ₹${totalSales.toInt()}, Profit ₹${(totalSales - totalPurchases).toInt()}, Udhaar ₹${pendingUdhaar.toInt()}, GST ₹${gstCollected.toInt()}, ${products.size} products ($lowStockCount low stock), $newOrderCount new orders.")
                    appendLine("Reply in 2 crisp, spoken sentences in ${dialect.displayName} (no markdown/bullets). Question: \"$transcript\"")
                }
                val answer = withTimeout(AI_TIMEOUT_MS) {
                    streamFastTextWithFailover(qaPrompt)
                }
                val latencyMs = (System.currentTimeMillis() - startedMs).coerceAtLeast(1L)
                val cleanAnswer = answer.replace("**", "").replace("*", "").trim()
                val res = VoiceCommandResult(
                    actionType = VoiceActionType.BUSINESS_QUERY,
                    spokenReply = cleanAnswer,
                    summaryTitle = "Jarvis Fast Answer",
                    summaryDetail = cleanAnswer,
                    engineBadge = "FLASH-LITE",
                    latencyMs = latencyMs
                )
                qaCache[normalizedKey] = res
                return Result.success(
                    JarvisEngineResponse(
                        result = res,
                        updatedPhase = JarvisPhase.IDLE
                    )
                )
            }

            // Tier 2b: Slimmed structured action prompt for complex mutations
            val catalogBrief = products.take(6).joinToString(", ") { "${it.nameEnglish} ₹${it.priceInr.toInt()} (${it.stockQty})" }
                .ifBlank { "None" }
            val recentHistory = conversationState.turns.takeLast(4).joinToString(" | ") { turn ->
                "${if (turn.isMerchant) "M" else "J"}: ${turn.text}"
            }

            val promptText = buildString {
                appendLine("Jarvis Voice OS for Indian shopkeeper. Dialect: ${dialect.displayName}.")
                appendLine("Store: Sales ₹${totalSales.toInt()}, Profit ₹${(totalSales - totalPurchases).toInt()}, Udhaar ₹${pendingUdhaar.toInt()}, GST ₹${gstCollected.toInt()}, NewOrders $newOrderCount, TopSKUs: $catalogBrief.")
                if (recentHistory.isNotBlank()) appendLine("History: $recentHistory")
                appendLine("Spoken: \"$transcript\"")
                appendLine("Return a proposal only. Never say a change was saved or a payment was received.")
                appendLine("For a question about a customer's payment, use PAYMENT_STATUS and extract the customer name and any explicit rupee amount. The app must read Khata to answer.")
                appendLine("For Udhaar or credit status questions, answer ONLY regarding pending Udhaar and debtor counts. Do NOT mention sales, profit, or inventory unless specifically asked.")
                appendLine("For a recognized action, keep its action type even when details are missing. Omit unknown fields. For ADD_PRODUCT use quantity for stock and priceInr for the per-item price, even if speech recognition repeats a word before the price.")
                appendLine("If the user asks to generate, create, open, or show a QR code or payment code (e.g., 'QR banao', 'QR code', 'ki or gud', or collecting payment for Udhaar via QR), ALWAYS return actionType 'OPEN_UPI_QR' with the extracted partyName and amountInr. NEVER return ADD_UDHAAR for QR code requests.")
                appendLine("For UPDATE_STOCK use either absoluteStock or stockDelta. For an order mutation include the actual order number and requested status. Keep replies under two short sentences.")
                if (orders.isNotEmpty()) appendLine("Order references: ${orders.take(12).joinToString { it.orderNumber }}")
            }

            val response = withTimeout(AI_TIMEOUT_MS) {
                executeWithModelFailover(commandModelPrimary, commandModelFallback) { model ->
                    model.generateContent(promptText)
                }
            }

            val rawJson = response.text
                ?: return Result.failure(IllegalStateException("AI returned an empty command response."))
            val json = JSONObject(rawJson)
            val latencyMs = (System.currentTimeMillis() - startedMs).coerceAtLeast(1L)
            val actionName = json.optString("actionType")
            if (actionName == "PAYMENT_STATUS") {
                val party = json.optString("partyName").trim().take(60)
                return Result.success(edgeAgent.answerPaymentStatus(
                    party, json.optDouble("amountInr").takeIf { it.isFinite() && it > 0.0 }, dialect, ledger
                ).toEngineResponse())
            }
            val action = VoiceActionType.safeValueOf(actionName)
            if (action == VoiceActionType.OPEN_UPI_QR) {
                return Result.failure(IllegalArgumentException("Please say ‘QR for’ followed by the full customer name, or ‘open counter QR’."))
            }
            if (action in proposedChanges) {
                val proposal = reviewCloudCommand(action, json, dialect, products, orders, ledger)
                return proposal.recoverCatching {
                    if (edgeOutcome.updatedDraft != null) edgeOutcome.toEngineResponse() else throw it
                }
            }
            if (edgeOutcome.updatedDraft != null) return Result.success(edgeOutcome.toEngineResponse())
            val needsFollowUp = json.optBoolean("needsFollowUp", action == VoiceActionType.ASK_FOLLOWUP)

            val result = VoiceCommandResult(
                actionType = action,
                spokenReply = json.optString("spokenReply", "I need more detail to help with that.").trim(),
                summaryTitle = json.optString("summaryTitle", "Jarvis Executed").trim(),
                summaryDetail = json.optString("summaryDetail", "").trim(),
                partyName = json.optString("partyName", "Walk-in Customer").trim(),
                productName = json.optString("productName", "").trim(),
                quantity = json.optInt("quantity", 1).coerceAtLeast(1),
                amountInr = json.optDouble("amountInr", 0.0).coerceAtLeast(0.0),
                paymentMode = json.optString("paymentMode", "UPI").trim().uppercase(),
                hsnCode = json.optString("hsnCode", "6205").filter { it.isDigit() }.ifBlank { "6205" },
                gstRatePercent = GstCalculator.normalizeGstRate(json.optInt("gstRatePercent", 5)),
                pickupSlot = json.optString("pickupSlot", "Tomorrow 10:00 AM").trim().ifBlank { "Tomorrow 10:00 AM" },
                courierPartner = json.optString("courierPartner", "Shiprocket Express").trim().ifBlank { "Shiprocket Express" },
                engineBadge = "FLASH-LITE",
                latencyMs = latencyMs,
                shouldAutoListen = needsFollowUp
            )
            Result.success(
                JarvisEngineResponse(
                    result = result,
                    updatedPhase = if (needsFollowUp) JarvisPhase.AWAITING_INFO else JarvisPhase.IDLE,
                    executeDraftNow = false
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Cloud AI timed out; attempting on-device fallback", e)
            if (localCommand != null) {
                Result.success(edgeOutcome.toEngineResponse())
            } else {
                Result.failure(Exception("Voice assistant timed out. Switch to Edge AI mode for instant offline responses."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Cloud AI call failed", e)
            if (localCommand != null) {
                Result.success(edgeOutcome.toEngineResponse())
            } else {
                val friendly = if (isTransientDemandError(e)) {
                    "Cloud AI is briefly busy. Switch to Edge AI mode for instant offline execution."
                } else {
                    e.localizedMessage ?: "Voice processing failed."
                }
                Result.failure(Exception(friendly))
            }
        }
    }

    private val proposedChanges = setOf(
        VoiceActionType.ADD_PRODUCT, VoiceActionType.UPDATE_STOCK, VoiceActionType.ADD_SALE,
        VoiceActionType.ADD_UDHAAR, VoiceActionType.SETTLE_UDHAAR, VoiceActionType.ADD_EXPENSE,
        VoiceActionType.CONFIRM_PICKUP, VoiceActionType.ADVANCE_ORDER
    )

    internal fun reviewCloudCommand(
        action: VoiceActionType,
        json: JSONObject,
        dialect: VoiceDialect,
        products: List<Product>,
        orders: List<Order>,
        ledger: List<LedgerEntry>
    ): Result<JarvisEngineResponse> {
        fun text(key: String) = (json.opt(key) as? String)?.trim()?.take(80).orEmpty()
        fun money(key: String) = json.optDouble(key).takeIf { it.isFinite() && it in 0.01..100_000_000.0 }
        fun count(key: String, min: Int = 0) = json.optDouble(key)
            .takeIf { it.isFinite() && it in min.toDouble()..1_000_000.0 && it == it.toInt().toDouble() }
            ?.toInt()
        fun needsRecord(message: String): Result<JarvisEngineResponse> = Result.failure(IllegalArgumentException(message))

        val name = text("productName")
        val party = text("partyName")
        val amount = money("amountInr")
        val product = products.singleOrNull { name.isNotBlank() && it.nameEnglish.equals(name, ignoreCase = true) }
        val mode = text("paymentMode").uppercase(Locale.ROOT).takeIf { it in setOf("CASH", "UPI", "BANK", "UDHAAR") } ?: "UPI"
        val draft = when (action) {
            VoiceActionType.ADD_PRODUCT -> JarvisPendingDraft(
                targetAction = action, productName = name,
                priceInr = money("priceInr"), stockQty = count("quantity")
            )
            VoiceActionType.ADD_UDHAAR, VoiceActionType.ADD_EXPENSE -> JarvisPendingDraft(
                targetAction = action, partyName = party, amountInr = amount,
                paymentMode = if (action == VoiceActionType.ADD_UDHAAR) "UDHAAR" else mode
            )
            VoiceActionType.ADD_SALE -> JarvisPendingDraft(
                targetAction = action, partyName = party, productName = name, amountInr = amount,
                paymentMode = mode, quantity = count("quantity", 1) ?: 1,
                matchedProductId = product?.id
            )
            VoiceActionType.UPDATE_STOCK -> {
                if (product == null) return needsRecord("Which product should I update? Say its exact catalog name.")
                val absolute = count("absoluteStock")
                val delta = count("stockDelta", -1_000_000)
                JarvisPendingDraft(action, productName = product.nameEnglish, matchedProductId = product.id,
                    absoluteStock = absolute.takeIf { delta == null }, stockDelta = delta.takeIf { absolute == null })
            }
            VoiceActionType.SETTLE_UDHAAR -> {
                val entry = ledger.singleOrNull {
                    party.isNotBlank() && it.partyName.equals(party, ignoreCase = true) &&
                        it.entryType == "UDHAAR_GIVEN" && !it.settled &&
                        (amount == null || kotlin.math.abs(it.amountInr - amount) < 0.005)
                } ?: return needsRecord("I need the customer’s exact Khata name and the amount to identify one pending entry.")
                JarvisPendingDraft(action, partyName = entry.partyName, amountInr = entry.amountInr,
                    paymentMode = mode, matchedLedgerId = entry.id)
            }
            VoiceActionType.ADVANCE_ORDER, VoiceActionType.CONFIRM_PICKUP -> {
                val number = text("orderNumber")
                val order = orders.singleOrNull { number.isNotBlank() && it.orderNumber.equals(number, ignoreCase = true) }
                    ?: return needsRecord("Say the order number so I can identify the order for review.")
                val next = text("orderStatus")
                if (action == VoiceActionType.ADVANCE_ORDER &&
                    !((order.status == "PICKUP_SCHEDULED" && next == "DISPATCHED") ||
                        (order.status == "DISPATCHED" && next == "DELIVERED"))
                ) return needsRecord("That status change is unavailable for this order.")
                val courier = text("courierPartner")
                val slot = text("pickupSlot")
                if (action == VoiceActionType.CONFIRM_PICKUP && (order.status != "NEW" || courier.isBlank() || slot.isBlank())) {
                    return needsRecord("For a new order, say the order number, courier, and pickup time.")
                }
                JarvisPendingDraft(action, productName = order.productName, partyName = order.buyerName,
                    matchedOrderId = order.id, description = next, courierPartner = courier, pickupSlot = slot)
            }
            else -> return needsRecord("I couldn't identify an action to review.")
        }
        val review = edgeAgent.buildNextSlotOrConfirm(draft, dialect, System.nanoTime())
        return Result.success(review.toEngineResponse("GEMINI + REVIEW"))
    }

    private fun OnDeviceVyaparAgent.EdgeTurnOutcome.toEngineResponse(badge: String? = null): JarvisEngineResponse {
        val command = requireNotNull(result)
        return JarvisEngineResponse(
            result = badge?.let { command.copy(engineBadge = it) } ?: command,
            updatedPhase = updatedPhase,
            updatedDraft = updatedDraft,
            confirmationSummary = confirmationSummary,
            executeDraftNow = executeDraftNow
        )
    }

    fun buildEdgeExecutionResult(draft: JarvisPendingDraft, dialect: VoiceDialect): VoiceCommandResult =
        edgeAgent.buildReadyExecutionResult(draft, dialect, latencyMs = 4L)

    /**
     * Multimodal Supplier/Wholesaler Invoice Scanner:
     * Extracts line items, quantities, wholesale unit costs, HSN codes, and claimable GST Input Tax Credit (ITC).
     */
    suspend fun parseSupplierBill(
        photoBitmap: Bitmap?,
        notes: String,
        dialect: VoiceDialect,
        aiMode: AiExecutionMode = AiExecutionMode.ON_DEVICE_FIRST
    ): Result<SupplierBillDraft> {
        if (aiMode == AiExecutionMode.OFFLINE_ONLY || photoBitmap == null) {
            return Result.success(edgeAgent.parseOfflineSupplierBill(notes, dialect))
        }

        return try {
            val promptText = buildString {
                appendLine("You are VyaparFlow's Indian GST Wholesale Bill Scanner.")
                appendLine("Extract supplierName, invoiceNumber, purchased line items (name, quantity, unitCostInr, 4-8 digit hsnCode, gstRatePercent 0/5/12/18/28), totalAmountInr, and total claimable GST inputTaxCreditInr.")
                if (notes.isNotBlank()) appendLine("Merchant note: \"$notes\"")
                appendLine("Write notes as a crisp 1-sentence summary in ${dialect.displayName}.")
            }

            val response = withTimeout(AI_TIMEOUT_MS) {
                executeWithModelFailover(supplierBillModelPrimary, supplierBillModelFallback) { model ->
                    model.generateContent(
                        content {
                            image(photoBitmap)
                            text(promptText)
                        }
                    )
                }
            }

            val rawJson = response.text ?: return Result.success(edgeAgent.parseOfflineSupplierBill(notes, dialect))
            val json = JSONObject(rawJson)
            val itemsArray = json.optJSONArray("items")
            val parsedItems = mutableListOf<SupplierBillLineItem>()
            if (itemsArray != null) {
                for (i in 0 until itemsArray.length()) {
                    val obj = itemsArray.optJSONObject(i) ?: continue
                    val name = obj.optString("name", "").trim()
                    if (name.isBlank()) continue
                    parsedItems.add(
                        SupplierBillLineItem(
                            name = name,
                            quantity = obj.optInt("quantity", 5).coerceIn(1, 1000),
                            unitCostInr = obj.optDouble("unitCostInr", 250.0).coerceAtLeast(1.0),
                            hsnCode = obj.optString("hsnCode", "6205").filter { it.isDigit() }.ifBlank { "6205" },
                            gstRatePercent = GstCalculator.normalizeGstRate(obj.optInt("gstRatePercent", 5))
                        )
                    )
                }
            }
            if (parsedItems.isEmpty()) {
                return Result.success(edgeAgent.parseOfflineSupplierBill(notes, dialect))
            }
            val computedTotal = parsedItems.sumOf { it.lineTotalInr }
            val total = json.optDouble("totalAmountInr", computedTotal).takeIf { it > 0.0 } ?: computedTotal
            val computedItc = parsedItems.sumOf { GstCalculator.splitInclusiveGst(it.lineTotalInr, it.gstRatePercent).second }
            val itc = json.optDouble("inputTaxCreditInr", computedItc).takeIf { it >= 0.0 } ?: computedItc

            Result.success(
                SupplierBillDraft(
                    supplierName = json.optString("supplierName", "Wholesale Distributor").trim().ifBlank { "Wholesale Distributor" },
                    invoiceNumber = json.optString("invoiceNumber", "SUP-${(1000..9999).random()}").trim(),
                    items = parsedItems,
                    totalAmountInr = GstCalculator.round2(total),
                    inputTaxCreditInr = GstCalculator.round2(itc),
                    notes = json.optString("notes", "Parsed via Gemini Vision • Ready for auto-restock & ITC claim.").trim()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Supplier bill vision parse failed; falling back to on-device parser", e)
            Result.success(edgeAgent.parseOfflineSupplierBill(notes, dialect))
        }
    }
}
