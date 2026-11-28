package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.util.Base64
import androidx.core.content.FileProvider
import com.example.data.GstCalculator
import com.example.data.LedgerEntry
import com.example.data.MerchantProfile
import com.example.data.Order
import com.example.data.Product
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object GstInvoicePdfGenerator {

    fun generateAndShareOrderInvoice(
        context: Context,
        profile: MerchantProfile,
        order: Order
    ): Result<File> {
        return try {
            val file = renderInvoicePdf(
                context = context,
                invoiceNo = order.orderNumber,
                dateText = formatDate(order.createdAt?.toDate() ?: Date()),
                sellerShop = profile.shopName.ifBlank { "VyaparFlow Merchant" },
                sellerOwner = profile.ownerName,
                sellerCity = profile.city,
                sellerGstin = profile.gstin.ifBlank { "UNREGISTERED / COMPOSITION" },
                sellerUdyam = profile.udyamNumber.ifBlank { "TEAM-ONDC-MSE" },
                buyerName = order.buyerName,
                buyerCity = order.buyerCity,
                itemTitle = order.productName,
                hsnCode = order.hsnCode,
                quantity = order.quantity.toInt(),
                unitPrice = order.unitPriceInr,
                gstRatePercent = order.gstRatePercent.toInt(),
                taxableAmount = order.taxableAmountInr,
                gstAmount = order.gstAmountInr,
                totalAmount = order.totalAmountInr,
                paymentMode = order.paymentMode,
                paymentRef = order.upiRef ?: order.trackingId ?: "VERIFIED"
            )
            sharePdfFile(context, file, "GST Tax Invoice ${order.orderNumber}")
            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun generateAndShareLedgerInvoice(
        context: Context,
        profile: MerchantProfile,
        entry: LedgerEntry
    ): Result<File> {
        return try {
            val total = entry.amountInr
            val gst = entry.gstAmountInr
            val taxable = GstCalculator.round2((total - gst).coerceAtLeast(0.0))
            val rate = if (taxable > 0 && gst > 0) {
                GstCalculator.normalizeGstRate(((gst / taxable) * 100.0).toInt())
            } else 0
            val invoiceNo = entry.invoiceNumber ?: "VF-${entry.id.take(6).uppercase()}"
            val file = renderInvoicePdf(
                context = context,
                invoiceNo = invoiceNo,
                dateText = formatDate(entry.createdAt?.toDate() ?: Date()),
                sellerShop = profile.shopName.ifBlank { "VyaparFlow Merchant" },
                sellerOwner = profile.ownerName,
                sellerCity = profile.city,
                sellerGstin = profile.gstin.ifBlank { "UNREGISTERED / COMPOSITION" },
                sellerUdyam = profile.udyamNumber.ifBlank { "TEAM-ONDC-MSE" },
                buyerName = entry.partyName,
                buyerCity = profile.city,
                itemTitle = entry.description,
                hsnCode = entry.hsnCode ?: "6205",
                quantity = 1,
                unitPrice = total,
                gstRatePercent = rate,
                taxableAmount = taxable,
                gstAmount = gst,
                totalAmount = total,
                paymentMode = entry.paymentMode,
                paymentRef = if (entry.settled) "SETTLED" else "UDHAAR PENDING"
            )
            sharePdfFile(context, file, "GST Tax Invoice $invoiceNo")
            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun renderInvoicePdf(
        context: Context,
        invoiceNo: String,
        dateText: String,
        sellerShop: String,
        sellerOwner: String,
        sellerCity: String,
        sellerGstin: String,
        sellerUdyam: String,
        buyerName: String,
        buyerCity: String,
        itemTitle: String,
        hsnCode: String,
        quantity: Int,
        unitPrice: Double,
        gstRatePercent: Int,
        taxableAmount: Double,
        gstAmount: Double,
        totalAmount: Double,
        paymentMode: String,
        paymentRef: String
    ): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val tealColor = Color.rgb(20, 54, 46)
        val saffronColor = Color.rgb(224, 90, 30)
        val slateColor = Color.rgb(30, 38, 35)
        val mutedColor = Color.rgb(100, 112, 108)
        val creamBg = Color.rgb(250, 246, 240)

        val bgPaint = Paint().apply { color = Color.WHITE }
        canvas.drawRect(0f, 0f, 595f, 842f, bgPaint)

        // Header banner
        val headerPaint = Paint().apply { color = tealColor }
        canvas.drawRect(0f, 0f, 595f, 126f, headerPaint)

        val accentBar = Paint().apply { color = saffronColor }
        canvas.drawRect(0f, 126f, 595f, 132f, accentBar)

        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.rgb(226, 238, 232)
            textSize = 11f
            isAntiAlias = true
        }
        canvas.drawText("TAX INVOICE (GST COMPLIANT)", 36f, 44f, titlePaint)
        canvas.drawText("$sellerShop  •  $sellerCity", 36f, 68f, subtitlePaint)
        canvas.drawText("GSTIN: $sellerGstin   |   Udyam: $sellerUdyam", 36f, 88f, subtitlePaint)
        canvas.drawText("Powered by VyaparFlow Voice OS (ONDC + GSTN Ready)", 36f, 108f, subtitlePaint)

        // Invoice metadata box
        val cardPaint = Paint().apply { color = creamBg }
        canvas.drawRoundRect(RectF(36f, 152f, 559f, 238f), 10f, 10f, cardPaint)

        val labelPaint = Paint().apply {
            color = mutedColor
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val valuePaint = Paint().apply {
            color = slateColor
            textSize = 12.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = slateColor
            textSize = 11.5f
            isAntiAlias = true
        }

        canvas.drawText("BILLED TO", 52f, 174f, labelPaint)
        canvas.drawText(buyerName.take(36), 52f, 194f, valuePaint)
        canvas.drawText(buyerCity.take(36), 52f, 212f, bodyPaint)
        canvas.drawText("Proprietor: $sellerOwner", 52f, 228f, labelPaint)

        canvas.drawText("INVOICE NO.", 355f, 174f, labelPaint)
        canvas.drawText(invoiceNo, 355f, 192f, valuePaint)
        canvas.drawText("DATE: $dateText", 355f, 210f, bodyPaint)
        canvas.drawText("PAYMENT: $paymentMode ($paymentRef)", 355f, 226f, labelPaint)

        // Table Header
        val tableTop = 264f
        canvas.drawRect(36f, tableTop, 559f, tableTop + 30f, headerPaint)
        val thPaint = Paint().apply {
            color = Color.WHITE
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        canvas.drawText("DESCRIPTION", 46f, tableTop + 19f, thPaint)
        canvas.drawText("HSN", 275f, tableTop + 19f, thPaint)
        canvas.drawText("QTY", 335f, tableTop + 19f, thPaint)
        canvas.drawText("RATE (₹)", 385f, tableTop + 19f, thPaint)
        canvas.drawText("GST %", 452f, tableTop + 19f, thPaint)
        canvas.drawText("TOTAL (₹)", 498f, tableTop + 19f, thPaint)

        // Item row
        val rowY = tableTop + 54f
        canvas.drawText(itemTitle.take(34), 46f, rowY, bodyPaint)
        canvas.drawText(hsnCode, 275f, rowY, bodyPaint)
        canvas.drawText(quantity.toString(), 338f, rowY, bodyPaint)
        canvas.drawText(formatInrPlain(unitPrice), 385f, rowY, bodyPaint)
        canvas.drawText("$gstRatePercent%", 455f, rowY, bodyPaint)
        canvas.drawText(formatInrPlain(totalAmount), 498f, rowY, valuePaint)

        val linePaint = Paint().apply {
            color = Color.rgb(215, 220, 217)
            strokeWidth = 1f
        }
        canvas.drawLine(36f, rowY + 18f, 559f, rowY + 18f, linePaint)

        // CGST / SGST Breakdown Box
        val halfGst = GstCalculator.round2(gstAmount / 2.0)
        val halfRate = gstRatePercent / 2.0
        val sumTop = rowY + 42f
        canvas.drawRoundRect(RectF(310f, sumTop, 559f, sumTop + 132f), 10f, 10f, cardPaint)

        canvas.drawText("Taxable Value:", 326f, sumTop + 26f, bodyPaint)
        canvas.drawText("₹ ${formatInrPlain(taxableAmount)}", 455f, sumTop + 26f, bodyPaint)

        canvas.drawText("CGST (${halfRate}%):", 326f, sumTop + 50f, bodyPaint)
        canvas.drawText("₹ ${formatInrPlain(halfGst)}", 455f, sumTop + 50f, bodyPaint)

        canvas.drawText("SGST (${halfRate}%):", 326f, sumTop + 74f, bodyPaint)
        canvas.drawText("₹ ${formatInrPlain(halfGst)}", 455f, sumTop + 74f, bodyPaint)

        canvas.drawLine(326f, sumTop + 90f, 543f, sumTop + 90f, linePaint)

        val grandPaint = Paint().apply {
            color = tealColor
            textSize = 15f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        canvas.drawText("GRAND TOTAL:", 326f, sumTop + 116f, grandPaint)
        canvas.drawText("₹ ${formatInrPlain(totalAmount)}", 445f, sumTop + 116f, grandPaint)

        // e-Invoice / NIC IRP Verification stamp
        val stampRect = RectF(36f, sumTop, 286f, sumTop + 132f)
        val borderPaint = Paint().apply {
            color = tealColor
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        canvas.drawRoundRect(stampRect, 10f, 10f, borderPaint)
        canvas.drawText("GSTN / NIC IRP SUMMARY", 50f, sumTop + 26f, labelPaint)
        canvas.drawText("HSN Summary: $hsnCode ($gstRatePercent% Slab)", 50f, sumTop + 50f, bodyPaint)
        canvas.drawText("UPI Ref: ${paymentRef.take(22)}", 50f, sumTop + 72f, bodyPaint)
        canvas.drawText("Auto-generated via Voice OS", 50f, sumTop + 94f, labelPaint)
        canvas.drawText("No physical signature required.", 50f, sumTop + 114f, labelPaint)

        // Footer
        canvas.drawText(
            "Thank you for supporting Bharat's MSMEs! Generated by VyaparFlow.",
            36f,
            804f,
            labelPaint
        )

        doc.finishPage(page)

        val invoicesDir = File(context.cacheDir, "invoices").apply { mkdirs() }
        val safeName = invoiceNo.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val outFile = File(invoicesDir, "GST_Invoice_$safeName.pdf")
        FileOutputStream(outFile).use { stream ->
            doc.writeTo(stream)
        }
        doc.close()
        return outFile
    }

    private fun sharePdfFile(context: Context, file: File, subject: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, "Attached is your GST-compliant Tax Invoice ($subject) generated via VyaparFlow.")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Share GST Invoice PDF").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    fun shareProductOnWhatsApp(context: Context, shopName: String, product: Product) {
        val variantsText = if (product.variants.isNotEmpty()) {
            "\nSizes/Variants: ${product.variants.joinToString(", ")}"
        } else ""
        val message = buildString {
            appendLine("*${product.nameEnglish}*")
            if (product.nameRegional.isNotBlank() && product.nameRegional != product.nameEnglish) {
                appendLine(product.nameRegional)
            }
            appendLine("Price: ₹${product.priceInr.toInt()} / ${product.unit} (Incl. ${product.gstRatePercent}% GST • HSN ${product.hsnCode})")
            appendLine("In Stock: ${product.stockQty} ${product.unit}$variantsText")
            appendLine()
            appendLine(product.seoDescriptionEn)
            appendLine()
            appendLine("Order directly from *$shopName* via ONDC & UPI — SKU: ${product.skuCode}")
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share SKU to WhatsApp / Buyers").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    fun shareOrderTracking(context: Context, shopName: String, order: Order) {
        val message = buildString {
            appendLine("Namaste ${order.buyerName}!")
            appendLine("Your order *${order.orderNumber}* from *$shopName* is confirmed.")
            appendLine("Item: ${order.quantity}x ${order.productName} (₹${order.totalAmountInr.toInt()})")
            if (!order.courierPartner.isNullOrBlank()) {
                appendLine("Courier: ${order.courierPartner}")
            }
            if (!order.pickupSlot.isNullOrBlank()) {
                appendLine("Pickup Slot: ${order.pickupSlot}")
            }
            if (!order.trackingId.isNullOrBlank()) {
                appendLine("Tracking AWB: *${order.trackingId}*")
            }
            appendLine("Payment: ${order.paymentMode}")
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Send Tracking Update to Buyer").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    fun shareUdhaarReminder(
        context: Context,
        profile: MerchantProfile,
        entry: LedgerEntry,
        dialect: com.example.data.VoiceDialect
    ) {
        val shop = profile.shopName.ifBlank { "VyaparFlow Store" }
        val amount = formatInr(entry.amountInr)
        val upiLine = if (profile.upiId.isNotBlank()) {
            "\nUPI ID: *${profile.upiId}*"
        } else {
            ""
        }
        val message = when (dialect) {
            com.example.data.VoiceDialect.MARATHI ->
                "Namaskar ${entry.partyName} ji! *$shop* kadun vinamra aathvan — aaple *$amount* (${entry.description}) udhaar baki aahe. Krupaya soyinusar UPI dwara jama karave.$upiLine\nDhanyawad!"
            com.example.data.VoiceDialect.TAMIL ->
                "Vanakkam ${entry.partyName} avargale! *$shop* irundhu anbaana ninaivootal — ungal *$amount* (${entry.description}) kadan baakki ulladhu. Thayavu seidhu UPI vazhiyaga seluthavum.$upiLine\nNandri!"
            com.example.data.VoiceDialect.ENGLISH_IN ->
                "Namaste ${entry.partyName}! Friendly payment reminder from *$shop*: your balance of *$amount* (${entry.description}) is pending. You can pay directly via UPI.$upiLine\nThank you for your business!"
            com.example.data.VoiceDialect.HINDI ->
                "Namaste ${entry.partyName} ji! *$shop* ki taraf se namra yaad — aapka *$amount* (${entry.description}) udhaar baki hai. Kripaya suvidha anusar UPI se jama kar dein.$upiLine\nDhanyavaad!"
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Send Udhaar Reminder via WhatsApp").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    fun shareGstr1Summary(
        context: Context,
        profile: MerchantProfile,
        ledger: List<LedgerEntry>
    ) {
        val sales = ledger.filter { it.entryType == "SALE" }
        val totalGross = GstCalculator.round2(sales.sumOf { it.amountInr })
        val totalGst = GstCalculator.round2(sales.sumOf { it.gstAmountInr })
        val taxable = GstCalculator.round2((totalGross - totalGst).coerceAtLeast(0.0))
        val halfGst = GstCalculator.round2(totalGst / 2.0)

        val hsnGroups = sales.groupBy { it.hsnCode?.takeIf { c -> c.isNotBlank() } ?: "MISC" }
            .map { (hsn, items) ->
                val gross = GstCalculator.round2(items.sumOf { it.amountInr })
                val gst = GstCalculator.round2(items.sumOf { it.gstAmountInr })
                Triple(hsn, gross, gst)
            }
            .sortedByDescending { it.second }

        val monthLabel = SimpleDateFormat("MMMM yyyy", Locale.US).format(Date())
        val message = buildString {
            appendLine("*GSTR-1 MONTHLY TAX SUMMARY ($monthLabel)*")
            appendLine("Business: ${profile.shopName.ifBlank { "VyaparFlow Merchant" }} (${profile.city})")
            appendLine("GSTIN: ${profile.gstin.ifBlank { "Composition / Unregistered" }}")
            appendLine("Invoices Included: ${sales.size}")
            appendLine("--------------------------------")
            appendLine("Taxable Value: ${formatInr(taxable)}")
            appendLine("CGST Output:   ${formatInr(halfGst)}")
            appendLine("SGST Output:   ${formatInr(halfGst)}")
            appendLine("Total GST:     ${formatInr(totalGst)}")
            appendLine("Gross Sales:   ${formatInr(totalGross)}")
            if (hsnGroups.isNotEmpty()) {
                appendLine("--------------------------------")
                appendLine("*HSN-Wise Summary:*")
                hsnGroups.take(6).forEach { (hsn, gross, gst) ->
                    appendLine("• HSN $hsn: Sales ${formatInr(gross)} (GST ${formatInr(gst)})")
                }
            }
            appendLine("--------------------------------")
            appendLine("Generated by VyaparFlow Voice OS • Ready for CA / GSTN Portal")
        }

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "GSTR-1 Summary - ${profile.shopName} ($monthLabel)")
            putExtra(Intent.EXTRA_TEXT, message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share GSTR-1 Summary with CA").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    fun bitmapToThumbnailBase64(bitmap: Bitmap): String? {
        return try {
            val maxDim = 260
            val scale = minOf(maxDim.toFloat() / bitmap.width, maxDim.toFloat() / bitmap.height, 1f)
            val w = (bitmap.width * scale).toInt().coerceAtLeast(1)
            val h = (bitmap.height * scale).toInt().coerceAtLeast(1)
            val scaled = Bitmap.createScaledBitmap(bitmap, w, h, true)
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 70, out)
            val bytes = out.toByteArray()
            if (bytes.size > 85_000) return null
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }

    fun base64ToBitmap(base64: String?): Bitmap? {
        if (base64.isNullOrBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    fun formatInr(amount: Double): String {
        val rounded = GstCalculator.round2(amount)
        val inLocale = Locale.forLanguageTag("en-IN")
        return if (rounded % 1.0 == 0.0) {
            "₹%,.0f".format(inLocale, rounded)
        } else {
            "₹%,.2f".format(inLocale, rounded)
        }
    }

    private fun formatInrPlain(amount: Double): String =
        String.format(Locale.US, "%.2f", GstCalculator.round2(amount))

    private fun formatDate(date: Date): String =
        SimpleDateFormat("dd MMM yyyy", Locale.US).format(date)
}
