package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.ui.platform.LocalView
import com.example.R
import com.example.data.MerchantProfile
import com.example.data.Product
import com.example.data.isLowStock
import com.example.data.UiState
import com.example.data.VoiceDialect
import com.example.ui.CatalogStudioState
import com.example.ui.components.GlassCard
import com.example.ui.components.VyaparHaptics
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.LocalVyaparGlass
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.TabularMonoCodeStyle
import com.example.util.GstInvoicePdfGenerator
import com.example.util.SpeechState
import com.example.util.rememberAsyncProductBitmap

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(
    profile: MerchantProfile,
    productsState: UiState<List<Product>>,
    studioState: CatalogStudioState,
    selectedDialect: VoiceDialect,
    speechState: SpeechState,
    listState: LazyListState = rememberLazyListState(),
    latestAddedProductId: String? = null,
    onOpenStudio: () -> Unit,
    onCloseStudio: () -> Unit,
    onUpdateStudioTranscript: (String) -> Unit,
    onUpdateStudioPhoto: (Bitmap?) -> Unit,
    onUpdateStudioChannels: (Boolean, Boolean) -> Unit,
    onAnalyzeCatalog: () -> Unit,
    onUpdateDraftFields: (String, Double, Int, String, Int) -> Unit,
    onPublishDraft: () -> Unit,
    onStartStudioSpeech: () -> Unit,
    onStopStudioSpeech: () -> Unit,
    onAdjustStock: (Product, Long) -> Unit,
    onToggleChannels: (Product, Boolean, Boolean) -> Unit,
    onDeleteProduct: (Product) -> Unit,
    onPlaceBuyerOrder: (Product, String, String, Int, String) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val glass = LocalVyaparGlass.current
    var buyerPreviewMode by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var lowStockOnly by remember { mutableStateOf(false) }
    var orderProductDialog by remember { mutableStateOf<Product?>(null) }

    // Whenever a new SKU is added (via Studio or Jarvis Voice), reset filters & scroll to top so it is immediately visible!
    LaunchedEffect(latestAddedProductId) {
        if (!latestAddedProductId.isNullOrBlank()) {
            searchQuery = ""
            lowStockOnly = false
            buyerPreviewMode = false
            runCatching { listState.animateScrollToItem(0) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        // Header + Mode Switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (buyerPreviewMode) "Live ONDC Storefront" else "Voice + Vision Catalog",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = if (buyerPreviewMode) {
                        "Preview what ONDC & WhatsApp buyers see right now"
                    } else {
                        "Auto HSN, GST slab & bilingual SEO in 15 seconds"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    VyaparHaptics.tap(view)
                    onOpenStudio()
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .height(44.dp)
                    .testTag("catalog_add_sku_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.AddAPhoto,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("New SKU")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = !buyerPreviewMode,
                onClick = {
                    VyaparHaptics.tap(view)
                    buyerPreviewMode = false
                },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                modifier = Modifier.testTag("catalog_tab_seller")
            ) {
                Text("Merchant Catalog")
            }
            SegmentedButton(
                selected = buyerPreviewMode,
                onClick = {
                    VyaparHaptics.tap(view)
                    buyerPreviewMode = true
                },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                modifier = Modifier.testTag("catalog_tab_ondc_preview")
            ) {
                Text("ONDC Buyer Preview")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (productsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }

            is UiState.Error -> {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = productsState.message,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            is UiState.Success -> {
                val allProducts = productsState.data
                val lowStockCount = remember(allProducts) {
                    allProducts.count { it.isLowStock() }
                }

                if (allProducts.isEmpty()) {
                    EmptyCatalogCard(onOpenStudio = onOpenStudio)
                } else {
                    // Search Bar + Low Stock Filter Pill
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = "Search SKU, product name, or HSN…",
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = stringResource(R.string.cd_search_catalog),
                                modifier = Modifier.size(19.dp)
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = stringResource(R.string.cd_clear_search),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("catalog_search_input")
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = lowStockOnly,
                            onClick = {
                                VyaparHaptics.tap(view)
                                lowStockOnly = !lowStockOnly
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.WarningAmber,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = "Low Stock Only ($lowStockCount)",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            modifier = Modifier.testTag("catalog_low_stock_filter")
                        )
                        Text(
                            text = "${allProducts.size} SKUs",
                            style = TabularMonoCodeStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val filteredProducts = remember(allProducts, searchQuery, lowStockOnly) {
                        val queryTrimmed = searchQuery.trim()
                        allProducts.filter { product ->
                            val matchesStock = !lowStockOnly || product.isLowStock()
                            val matchesQuery = queryTrimmed.isBlank() ||
                                product.nameEnglish.contains(queryTrimmed, ignoreCase = true) ||
                                product.nameRegional.contains(queryTrimmed, ignoreCase = true) ||
                                product.skuCode.contains(queryTrimmed, ignoreCase = true) ||
                                product.hsnCode.contains(queryTrimmed, ignoreCase = true) ||
                                product.category.contains(queryTrimmed, ignoreCase = true)
                            matchesStock && matchesQuery
                        }
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 104.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (buyerPreviewMode) {
                            item(key = "buyer_preview_guide") {
                                GlassCard(
                                    borderAccent = EmeraldVerified,
                                    shape = RoundedCornerShape(18.dp),
                                    contentPadding = 14.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Verified,
                                                contentDescription = null,
                                                tint = glass.positiveText,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = "Interactive Buyer Storefront Demo",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = glass.emeraldBadgeFg
                                            )
                                        }
                                        Text(
                                            text = "This preview shows what ONDC & WhatsApp shoppers see for ${profile.shopName}. Tap \"Test Customer Order (Demo)\" on any product to act as a buyer paying via UPI — your shop will instantly receive the live order, stock deduction, GST invoice & Soundbox alert.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            listOf("1. Pick Item", "2. Buyer Pays UPI", "3. Shop Alert Fires").forEach { step ->
                                                Surface(
                                                    color = glass.emeraldBadgeBg,
                                                    shape = CircleShape,
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text(
                                                        text = step,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = glass.emeraldBadgeFg,
                                                        fontWeight = FontWeight.Bold,
                                                        textAlign = TextAlign.Center,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (filteredProducts.isEmpty()) {
                            item {
                                GlassCard(
                                    contentPadding = 20.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "No matching SKUs found for your filter.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        } else {
                            items(filteredProducts, key = { it.id }, contentType = { "product_sku" }) { product ->
                                ProductSkuCard(
                                    product = product,
                                    buyerPreviewMode = buyerPreviewMode,
                                    isJustAdded = product.id == latestAddedProductId,
                                    onAdjustStock = { delta ->
                                        VyaparHaptics.tap(view)
                                        onAdjustStock(product, delta)
                                    },
                                    onToggleChannels = { ondc, wa ->
                                        VyaparHaptics.tap(view)
                                        onToggleChannels(product, ondc, wa)
                                    },
                                    onShareWhatsApp = {
                                        VyaparHaptics.tap(view)
                                        GstInvoicePdfGenerator.shareProductOnWhatsApp(
                                            context = context,
                                            shopName = profile.shopName,
                                            product = product
                                        )
                                    },
                                    onDelete = {
                                        VyaparHaptics.tap(view)
                                        onDeleteProduct(product)
                                    },
                                    onBuyNow = {
                                        VyaparHaptics.tap(view)
                                        orderProductDialog = product
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Voice + Vision Cataloging Studio Sheet
    if (studioState.open) {
        BackHandler { onCloseStudio() }
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onCloseStudio,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.background
        ) {
            CatalogStudioSheetContent(
                state = studioState,
                dialect = selectedDialect,
                speechState = speechState,
                onUpdateTranscript = onUpdateStudioTranscript,
                onUpdatePhoto = onUpdateStudioPhoto,
                onUpdateChannels = onUpdateStudioChannels,
                onStartSpeech = onStartStudioSpeech,
                onStopSpeech = onStopStudioSpeech,
                onAnalyze = onAnalyzeCatalog,
                onUpdateDraftFields = onUpdateDraftFields,
                onPublish = onPublishDraft,
                onCancel = onCloseStudio
            )
        }
    }

    // Simulated Buyer Checkout Dialog (triggers real Step 3 Order + Soundbox Alert!)
    val checkoutProduct = orderProductDialog
    if (checkoutProduct != null) {
        BuyerCheckoutDialog(
            product = checkoutProduct,
            onDismiss = { orderProductDialog = null },
            onConfirmOrder = { buyerName, city, qty, channel ->
                orderProductDialog = null
                onPlaceBuyerOrder(checkoutProduct, buyerName, city, qty, channel)
            }
        )
    }
}

@Composable
private fun EmptyCatalogCard(onOpenStudio: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_catalog_empty_1795530564437),
                contentDescription = stringResource(R.string.cd_catalog_empty),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
            Text(
                text = stringResource(R.string.catalog_empty_title),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.catalog_empty_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onOpenStudio,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("empty_catalog_cta_button")
            ) {
                Icon(imageVector = Icons.Filled.AddAPhoto, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.catalog_new_sku))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProductSkuCard(
    product: Product,
    buyerPreviewMode: Boolean,
    isJustAdded: Boolean = false,
    onAdjustStock: (Long) -> Unit,
    onToggleChannels: (Boolean, Boolean) -> Unit,
    onShareWhatsApp: () -> Unit,
    onDelete: () -> Unit,
    onBuyNow: () -> Unit
) {
    val glass = LocalVyaparGlass.current
    val thumbImageBitmap = rememberAsyncProductBitmap(
        productId = product.id,
        base64 = product.photoThumbnailBase64
    )
    val lowStock = product.isLowStock()
    val criticalStock = product.stockQty <= 2L

    GlassCard(
        shape = RoundedCornerShape(20.dp),
        borderAccent = when {
            isJustAdded -> EmeraldVerified
            criticalStock -> MaterialTheme.colorScheme.error
            lowStock -> SaffronPrimary
            else -> null
        },
        contentPadding = 14.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (isJustAdded || lowStock || product.hasPendingWrites) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (product.hasPendingWrites) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = CircleShape,
                            modifier = Modifier.testTag("catalog_pending_sync_badge_${product.id}")
                        ) {
                            Text(
                                text = "Pending Sync",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (isJustAdded) {
                        Surface(color = EmeraldVerified, shape = CircleShape) {
                            Text(
                                text = "JUST ADDED • LIVE IN CATALOG",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (lowStock) {
                        val badgeBg = if (criticalStock) MaterialTheme.colorScheme.errorContainer else glass.saffronBadgeBg
                        val badgeFg = if (criticalStock) MaterialTheme.colorScheme.onErrorContainer else glass.saffronBadgeFg
                        Surface(
                            color = badgeBg,
                            shape = CircleShape,
                            modifier = Modifier.testTag("catalog_low_stock_badge_${product.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.WarningAmber,
                                    contentDescription = stringResource(R.string.cd_low_stock_warning),
                                    tint = badgeFg,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (product.stockQty == 0L) {
                                        "OUT OF STOCK • RESTOCK NOW"
                                    } else {
                                        "LOW STOCK • ${product.stockQty} left"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = badgeFg,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(74.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(glass.emeraldBadgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    if (thumbImageBitmap != null) {
                        Image(
                            bitmap = thumbImageBitmap,
                            contentDescription = product.nameEnglish,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Storefront,
                            contentDescription = null,
                            tint = glass.emeraldBadgeFg,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = product.skuCode,
                            style = TabularMonoCodeStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            color = glass.marigoldBadgeBg,
                            shape = CircleShape
                        ) {
                            Text(
                                text = "HSN ${product.hsnCode} • ${product.gstRatePercent}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.marigoldBadgeFg,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = product.nameEnglish,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (product.nameRegional.isNotBlank() && product.nameRegional != product.nameEnglish) {
                        Text(
                            text = product.nameRegional,
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.accentSaffron,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${GstInvoicePdfGenerator.formatInr(product.priceInr)} / ${product.unit}",
                            style = MaterialTheme.typography.titleMedium,
                            color = glass.accentEmerald,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            color = if (lowStock) glass.saffronBadgeBg else glass.emeraldBadgeBg,
                            shape = CircleShape
                        ) {
                            Text(
                                text = "${product.stockQty} left",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (lowStock) glass.saffronBadgeFg else glass.emeraldBadgeFg,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            if (product.variants.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    product.variants.forEach { variant ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = variant,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            if (product.seoDescriptionEn.isNotBlank()) {
                Text(
                    text = product.seoDescriptionEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (buyerPreviewMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onBuyNow,
                        enabled = product.stockQty > 0L,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("buyer_order_button_${product.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ShoppingBag,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Test Customer Order (Demo)")
                    }
                    OutlinedButton(
                        onClick = onShareWhatsApp,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = stringResource(R.string.cd_share_whatsapp),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            } else {
                // Responsive Row 1: Channel publish toggles
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = product.ondcPublished,
                        onClick = { onToggleChannels(!product.ondcPublished, product.whatsappPublished) },
                        label = { Text("ONDC Live", style = MaterialTheme.typography.labelSmall) }
                    )
                    FilterChip(
                        selected = product.whatsappPublished,
                        onClick = { onToggleChannels(product.ondcPublished, !product.whatsappPublished) },
                        label = { Text("WhatsApp", style = MaterialTheme.typography.labelSmall) }
                    )
                }

                // Responsive Row 2: Pill Stock Stepper (- 18 +) + 48dp Share & Delete Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f),
                        shape = CircleShape
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            IconButton(
                                onClick = { onAdjustStock(-1L) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("catalog_stock_minus_${product.id}")
                            ) {
                                Icon(
                                    Icons.Filled.Remove,
                                    contentDescription = "Decrease stock",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = "${product.stockQty}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            IconButton(
                                onClick = { onAdjustStock(1L) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("catalog_stock_plus_${product.id}")
                            ) {
                                Icon(
                                    Icons.Filled.Add,
                                    contentDescription = "Increase stock",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(onClick = onShareWhatsApp, modifier = Modifier.size(48.dp)) {
                            Icon(
                                Icons.Filled.Share,
                                contentDescription = stringResource(R.string.cd_share_whatsapp),
                                tint = glass.positiveText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                            Icon(
                                Icons.Filled.DeleteOutline,
                                contentDescription = "Delete product",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CatalogStudioSheetContent(
    state: CatalogStudioState,
    dialect: VoiceDialect,
    speechState: SpeechState,
    onUpdateTranscript: (String) -> Unit,
    onUpdatePhoto: (Bitmap?) -> Unit,
    onUpdateChannels: (Boolean, Boolean) -> Unit,
    onStartSpeech: () -> Unit,
    onStopSpeech: () -> Unit,
    onAnalyze: () -> Unit,
    onUpdateDraftFields: (String, Double, Int, String, Int) -> Unit,
    onPublish: () -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            onUpdatePhoto(bitmap)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraLauncher.launch(null)
        }
    }

    // Play-Policy compliant zero-permission Android Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val src = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(src) { decoder, _, _ ->
                        decoder.isMutableRequired = true
                    }
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                onUpdatePhoto(bitmap)
            } catch (_: Exception) {
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onStartSpeech()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "15-Second Voice + Vision Studio",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Snap or pick a product photo, then speak its price, sizes, and stock in ${dialect.displayName}.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Photo Capture / Picker Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (state.photoBitmap != null) {
                    Image(
                        bitmap = state.photoBitmap.asImageBitmap(),
                        contentDescription = "Captured product photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.CameraAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val hasCam = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.CAMERA
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasCam) cameraLauncher.launch(null)
                        else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("studio_camera_button")
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Capture Product Photo")
                }
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("studio_gallery_button")
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pick from Gallery")
                }
            }
        }

        // Speech Input + Transcript Field
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    if (speechState.listening) {
                        onStopSpeech()
                    } else {
                        val hasMic = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasMic) onStartSpeech()
                        else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (speechState.listening) MaterialTheme.colorScheme.error else SaffronPrimary
                ),
                shape = CircleShape,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .size(52.dp)
                    .testTag("studio_mic_button")
            ) {
                Icon(
                    imageVector = if (speechState.listening) Icons.Filled.Stop else Icons.Filled.Mic,
                    contentDescription = "Speak product details"
                )
            }

            OutlinedTextField(
                value = state.transcript,
                onValueChange = onUpdateTranscript,
                label = { Text("Spoken Product Description (${dialect.nativeLabel})") },
                placeholder = { Text(dialect.sampleCatalogPrompt, maxLines = 2) },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("studio_transcript_input")
            )
        }

        // One-tap sample prompt helper for quick testing
        TextButton(
            onClick = { onUpdateTranscript(dialect.sampleCatalogPrompt) },
            modifier = Modifier.align(Alignment.End)
        ) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Use sample ${dialect.nativeLabel} voice note")
        }

        if (state.error != null) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = state.error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Button(
            onClick = onAnalyze,
            enabled = !state.analyzing && !state.saving,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("studio_analyze_button")
        ) {
            if (state.analyzing) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("Extracting SKU, HSN & GST Slab…")
            } else {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Generate ONDC SKU & HSN with AI")
            }
        }

        // Structured Draft Preview
        val draft = state.draft
        if (draft != null) {
            var editName by remember(state.draftVersion) { mutableStateOf(draft.nameEnglish) }
            var editPrice by remember(state.draftVersion) { mutableStateOf(draft.priceInr.toInt().toString()) }
            var editStock by remember(state.draftVersion) { mutableStateOf(draft.stockQty.toString()) }
            var editHsn by remember(state.draftVersion) { mutableStateOf(draft.hsnCode) }
            var editGst by remember(state.draftVersion) { mutableStateOf(draft.gstRatePercent.toString()) }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, EmeraldVerified, RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val studioGlass = LocalVyaparGlass.current
                        Text(
                            text = "AI CATALOG DRAFT READY",
                            style = MaterialTheme.typography.labelMedium,
                            color = studioGlass.positiveText,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(color = studioGlass.marigoldBadgeBg, shape = CircleShape) {
                            Text(
                                text = draft.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = studioGlass.marigoldBadgeFg,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = editName,
                        onValueChange = {
                            editName = it
                            onUpdateDraftFields(
                                it,
                                editPrice.toDoubleOrNull() ?: draft.priceInr,
                                editStock.toIntOrNull() ?: draft.stockQty,
                                editHsn,
                                editGst.toIntOrNull() ?: draft.gstRatePercent
                            )
                        },
                        label = { Text("English SEO Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "Regional Title: ${draft.nameRegional}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SaffronPrimary
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = editPrice,
                            onValueChange = {
                                editPrice = it
                                onUpdateDraftFields(
                                    editName,
                                    it.toDoubleOrNull() ?: draft.priceInr,
                                    editStock.toIntOrNull() ?: draft.stockQty,
                                    editHsn,
                                    editGst.toIntOrNull() ?: draft.gstRatePercent
                                )
                            },
                            label = { Text("Price (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = editStock,
                            onValueChange = {
                                editStock = it
                                onUpdateDraftFields(
                                    editName,
                                    editPrice.toDoubleOrNull() ?: draft.priceInr,
                                    it.toIntOrNull() ?: draft.stockQty,
                                    editHsn,
                                    editGst.toIntOrNull() ?: draft.gstRatePercent
                                )
                            },
                            label = { Text("Stock (${draft.unit})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = editHsn,
                            onValueChange = {
                                editHsn = it
                                onUpdateDraftFields(
                                    editName,
                                    editPrice.toDoubleOrNull() ?: draft.priceInr,
                                    editStock.toIntOrNull() ?: draft.stockQty,
                                    it,
                                    editGst.toIntOrNull() ?: draft.gstRatePercent
                                )
                            },
                            label = { Text("Auto HSN Code") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = editGst,
                            onValueChange = {
                                editGst = it
                                onUpdateDraftFields(
                                    editName,
                                    editPrice.toDoubleOrNull() ?: draft.priceInr,
                                    editStock.toIntOrNull() ?: draft.stockQty,
                                    editHsn,
                                    it.toIntOrNull() ?: draft.gstRatePercent
                                )
                            },
                            label = { Text("GST Slab %") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (draft.photoQualityFeedback.isNotBlank()) {
                        val fbGlass = LocalVyaparGlass.current
                        Surface(
                            color = fbGlass.emeraldBadgeBg,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Vision Check: ${draft.photoQualityFeedback}",
                                style = MaterialTheme.typography.labelSmall,
                                color = fbGlass.emeraldBadgeFg,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    // Multi-channel publishing switches
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Publish live to ONDC Storefront", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = state.publishOndc,
                            onCheckedChange = { onUpdateChannels(it, state.publishWhatsapp) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Publish to WhatsApp Business", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = state.publishWhatsapp,
                            onCheckedChange = { onUpdateChannels(state.publishOndc, it) }
                        )
                    }

                    Button(
                        onClick = onPublish,
                        enabled = !state.saving,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("studio_publish_sku_button")
                    ) {
                        if (state.saving) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Text("Publish SKU Live Now")
                        }
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onCancel,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Close Studio")
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun BuyerCheckoutDialog(
    product: Product,
    onDismiss: () -> Unit,
    onConfirmOrder: (String, String, Int, String) -> Unit
) {
    var buyerName by remember { mutableStateOf("Priya Kulkarni") }
    var buyerCity by remember { mutableStateOf("Pune") }
    var qtyText by remember { mutableStateOf("2") }
    var channel by remember { mutableStateOf("ONDC") }

    val qty = (qtyText.toIntOrNull() ?: 1).coerceIn(1, product.stockQty.toInt().coerceAtLeast(1))
    val total = product.priceInr * qty

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Demo: Act as a Customer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    color = LocalVyaparGlass.current.emeraldBadgeBg,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Pick a sample buyer below and tap \"Send Order to My Shop\" to test how an incoming UPI order alerts your store, deducts stock, and logs GST.",
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalVyaparGlass.current.emeraldBadgeFg,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Text(
                    text = "${product.nameEnglish} (${GstInvoicePdfGenerator.formatInr(product.priceInr)} each)",
                    style = MaterialTheme.typography.titleSmall,
                    color = LocalVyaparGlass.current.accentEmerald
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        Triple("Priya Kulkarni", "Pune", "ONDC"),
                        Triple("Rohan Shah", "Mumbai", "WHATSAPP"),
                        Triple("Divya Nair", "Bengaluru", "ONDC")
                    ).forEach { (presetName, presetCity, presetCh) ->
                        FilterChip(
                            selected = buyerName == presetName,
                            onClick = {
                                buyerName = presetName
                                buyerCity = presetCity
                                channel = presetCh
                            },
                            label = { Text(presetName.substringBefore(" "), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = buyerName,
                    onValueChange = { buyerName = it },
                    label = { Text("Buyer Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = buyerCity,
                        onValueChange = { buyerCity = it },
                        label = { Text("Buyer City") },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it },
                        label = { Text("Qty") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ONDC", "WHATSAPP").forEach { ch ->
                        FilterChip(
                            selected = channel == ch,
                            onClick = { channel = ch },
                            label = { Text(ch) }
                        )
                    }
                }
                Text(
                    text = "UPI Paid Total: ${GstInvoicePdfGenerator.formatInr(total)} (incl. ${product.gstRatePercent}% GST)",
                    style = MaterialTheme.typography.titleSmall,
                    color = SaffronPrimary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmOrder(buyerName, buyerCity, qty, channel) },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                modifier = Modifier.testTag("confirm_buyer_order_button")
            ) {
                Text("Send Order to My Shop")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
