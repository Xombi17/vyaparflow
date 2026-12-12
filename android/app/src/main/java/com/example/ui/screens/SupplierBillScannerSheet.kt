package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.SupplierBillDraft
import com.example.data.Product
import com.example.voice.SupplierSkuMatcher
import com.example.voice.SupplierSkuAliases
import com.example.voice.SkuCandidate
import com.example.voice.SkuMatch
import com.example.ui.SupplierBillScanState
import com.example.ui.components.GlassCard
import com.example.ui.components.VyaparHaptics
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.LocalVyaparGlass
import com.example.ui.theme.SaffronPrimary
import com.example.util.GstInvoicePdfGenerator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupplierBillScannerSheet(
    state: SupplierBillScanState,
    products: List<Product>,
    onConfirmRestock: (String, String, Bitmap?, Product, Long) -> Unit,
    onRestockPhoto: (String, Bitmap?) -> Unit,
    onUpdatePhoto: (Bitmap?) -> Unit,
    onUpdateNotes: (String) -> Unit,
    onScanBill: () -> Unit,
    onLoadSampleBill: () -> Unit,
    onApplyRestockAndItc: (SupplierBillDraft) -> Unit,
    onDismiss: () -> Unit
) {
    var legacy by remember { mutableStateOf(false) }
    if (!legacy) {
        SupplierRestockSheet(state, products, onRestockPhoto, onUpdateNotes, onConfirmRestock, onDismiss) { legacy = true }
        return
    }
    BackHandler { onDismiss() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val view = LocalView.current
    val glass = LocalVyaparGlass.current

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) onUpdatePhoto(bitmap)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) cameraLauncher.launch(null)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                onUpdatePhoto(bmp)
            } catch (_: Exception) {
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(glass.emeraldBadgeBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.ReceiptLong, contentDescription = null, tint = glass.emeraldBadgeFg)
                    }
                    Column {
                        Text(
                            text = "Supplier Bill Scanner & ITC",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Snap wholesaler invoice → Auto-restock SKUs & claim GST Input Tax Credit",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Supplier Bill Scanner")
                }
            }

            // Capture / Pick / Sample Bill Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        VyaparHaptics.tap(view)
                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                        if (granted) cameraLauncher.launch(null) else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("bill_snap_camera_button")
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Snap Bill")
                }
                OutlinedButton(
                    onClick = {
                        VyaparHaptics.tap(view)
                        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("bill_pick_gallery_button")
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Gallery")
                }
            }

            if (state.photoBitmap != null) {
                Image(
                    bitmap = state.photoBitmap.asImageBitmap(),
                    contentDescription = "Captured wholesaler invoice photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                )
            }

            OutlinedTextField(
                value = state.notes,
                onValueChange = onUpdateNotes,
                label = { Text("Optional Bill Text / Voice Notes") },
                placeholder = { Text("e.g. Supplier: Jaipur Looms\n15 Cotton Kurta at ₹480\n10 Brass Diya Set at ₹360") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("bill_notes_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        VyaparHaptics.confirm(view)
                        onScanBill()
                    },
                    enabled = !state.scanning && !state.applying,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary),
                    modifier = Modifier.weight(1.3f).height(48.dp).testTag("bill_extract_ai_button")
                ) {
                    if (state.scanning) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Extracting…")
                    } else {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Extract Items & ITC", fontWeight = FontWeight.Bold)
                    }
                }
                OutlinedButton(
                    onClick = {
                        VyaparHaptics.tap(view)
                        onLoadSampleBill()
                    },
                    enabled = !state.scanning && !state.applying,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier.weight(0.9f).height(48.dp).testTag("bill_load_sample_button")
                ) {
                    Text("Demo Bill", style = MaterialTheme.typography.labelLarge)
                }
            }

            if (state.draft != null) {
                val draft = state.draft
                GlassCard(
                    borderAccent = EmeraldVerified,
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = 14.dp
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = draft.supplierName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Invoice #${draft.invoiceNumber} • ${draft.items.size} line items",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(color = glass.emeraldBadgeBg, shape = CircleShape) {
                                Text(
                                    text = "ITC +${GstInvoicePdfGenerator.formatInr(draft.inputTaxCreditInr)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glass.emeraldBadgeFg,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        draft.items.forEach { line ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = line.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "+${line.quantity} units @ ${GstInvoicePdfGenerator.formatInr(line.unitCostInr)} • HSN ${line.hsnCode} (${line.gstRatePercent}% GST)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = GstInvoicePdfGenerator.formatInr(line.lineTotalInr),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Total Wholesale Cost: ${GstInvoicePdfGenerator.formatInr(draft.totalAmountInr)}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "GST Credit: ${GstInvoicePdfGenerator.formatInr(draft.inputTaxCreditInr)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = glass.positiveText,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = {
                                VyaparHaptics.confirm(view)
                                onApplyRestockAndItc(draft)
                            },
                            enabled = !state.applying,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("bill_apply_restock_button")
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Auto-Restock Catalog & Claim ITC", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SupplierRestockSheet(state: SupplierBillScanState, products: List<Product>, onPhoto: (String, Bitmap?) -> Unit, onNotes: (String) -> Unit, onConfirm: (String, String, Bitmap?, Product, Long) -> Unit, onDismiss: () -> Unit, onLegacy: () -> Unit) {
    val context = LocalContext.current
    var selected by remember(state.operationId) { mutableStateOf<Product?>(null) }
    var quantity by remember(state.operationId) { mutableStateOf("") }
    var reviewed by remember(state.operationId) { mutableStateOf(false) }
    var pendingPhotoId by remember { mutableStateOf<String?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        val id = pendingPhotoId; pendingPhotoId = null
        if (bitmap != null && id != null && id == state.operationId) { onPhoto(id, bitmap); selected = null; reviewed = false }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it && pendingPhotoId == state.operationId) camera.launch(null) else pendingPhotoId = null
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val id = pendingPhotoId; pendingPhotoId = null
        if (uri != null && id != null && id == state.operationId) try {
            // Decode at most approximately 2048px on the longest edge without loading full size.
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            require(bounds.outWidth > 0 && bounds.outHeight > 0)
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 2048) sample *= 2
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            val bitmap = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            if (bitmap != null) { onPhoto(id, bitmap); selected = null; reviewed = false }
        } catch (_: Exception) { }
    }
    val candidates = products.filter { it.id.isNotBlank() }.distinctBy { it.id }
    val suggestion = remember(state.notes, candidates) {
        if (candidates.isEmpty()) null else (SupplierSkuMatcher(candidates.map { SkuCandidate(it.id, it.nameEnglish) }, SupplierSkuAliases.baseline).match(state.notes) as? SkuMatch.Accept)?.skuId
    }
    ModalBottomSheet(onDismissRequest = { if (!state.applying) onDismiss() }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Supplier note · stock only", style = MaterialTheme.typography.headlineSmall)
            Text("Choose a photo, enter one line and explicitly review an existing product and quantity.")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { pendingPhotoId = state.operationId; if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) camera.launch(null) else permission.launch(Manifest.permission.CAMERA) }, enabled = !state.applying && !state.restockFinished) { Text("Camera") }
                OutlinedButton(onClick = { pendingPhotoId = state.operationId; picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, enabled = !state.applying && !state.restockFinished) { Text("Gallery") }
            }
            state.photoBitmap?.let { Image(it.asImageBitmap(), contentDescription = "Supplier note photo", modifier = Modifier.fillMaxWidth().height(220.dp), contentScale = ContentScale.Fit) }
            OutlinedTextField(value = state.notes, onValueChange = { onNotes(it); selected = null; reviewed = false }, label = { Text("Manual line entry") }, modifier = Modifier.fillMaxWidth(), enabled = !state.applying && !state.restockFinished)
            Text("Select existing SKU (suggestion requires confirmation)")
            candidates.forEach { product ->
                OutlinedButton(onClick = { selected = product; reviewed = false }, enabled = !state.applying && !state.restockFinished, modifier = Modifier.fillMaxWidth()) { Text("${product.nameEnglish} · ${product.id} · stock ${product.stockQty}${if (product.id == suggestion) " · suggested" else ""}") }
            }
            OutlinedTextField(value = quantity, onValueChange = { quantity = it; reviewed = false }, label = { Text("Quantity received") }, modifier = Modifier.fillMaxWidth(), enabled = !state.applying && !state.restockFinished)
            val product = selected
            val amount = quantity.toLongOrNull()
            if (product != null && amount != null && amount in 1..1_000_000 && product.stockQty in 0..1_000_000 && amount <= 1_000_000 - product.stockQty && state.notes.isNotBlank() && !state.notes.contains('\n') && !state.notes.contains('\r') && state.photoBitmap != null) {
                Text("Review: ${product.nameEnglish} · ${product.id}, ${product.stockQty} + $amount = ${product.stockQty + amount}")
                if (!reviewed) OutlinedButton(onClick = { reviewed = true }, enabled = !state.applying && !state.restockFinished) { Text("Review item and quantity") }
                else Button(onClick = { if (reviewed && selected == product && quantity.toLongOrNull() == amount) onConfirm(state.operationId, state.notes, state.photoBitmap, product, amount) }, enabled = !state.applying && !state.restockFinished) { Text("Confirm stock update") }
            }
            state.error?.let { Text(it) }
            if (state.restockFinished && !state.applying) Text("This draft is finished. Verify stock before starting a new review if the outcome is unresolved.")
            OutlinedButton(onClick = onLegacy, enabled = !state.applying && !state.restockFinished) { Text("Open legacy bill and GST scanner") }
            OutlinedButton(onClick = onDismiss, enabled = !state.applying) { Text("Close") }
        }
    }
}
