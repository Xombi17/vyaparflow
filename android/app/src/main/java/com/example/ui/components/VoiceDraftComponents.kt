package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SyncProblem
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.JarvisPendingDraft
import com.example.ui.VoiceDraftSaveState
import com.example.ui.VoiceDraftSyncStatus
import com.example.ui.screens.VoicePreviewMode
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.LocalVyaparGlass
import com.example.ui.theme.SaffronBright
import com.example.ui.theme.SaffronPrimary
import com.example.util.GstInvoicePdfGenerator

enum class VoiceCaptureStage {
    IDLE,
    LISTENING,
    TRANSCRIBING,
    REVIEW_DRAFT,
    SAVED,
    WAITING_TO_SYNC,
    RETRY
}

@Composable
fun VoiceStageStatusPill(
    stage: VoiceCaptureStage,
    modifier: Modifier = Modifier
) {
    val (label, bgColor, fgColor, showSpinner) = when (stage) {
        VoiceCaptureStage.LISTENING -> Quadruple(
            stringResource(R.string.voice_stage_listening),
            SaffronPrimary.copy(alpha = 0.28f),
            Color(0xFFFFD8B0),
            false
        )
        VoiceCaptureStage.TRANSCRIBING -> Quadruple(
            stringResource(R.string.voice_stage_transcribing),
            Color(0xFFFFC107).copy(alpha = 0.24f),
            Color(0xFFFFE58F),
            true
        )
        VoiceCaptureStage.REVIEW_DRAFT -> Quadruple(
            stringResource(R.string.voice_stage_review_draft),
            Color(0xFF2EA075).copy(alpha = 0.30f),
            Color(0xFF9AF0C7),
            false
        )
        VoiceCaptureStage.SAVED -> Quadruple(
            stringResource(R.string.voice_stage_saved),
            Color(0xFF2EA075).copy(alpha = 0.34f),
            Color(0xFF9AF0C7),
            false
        )
        VoiceCaptureStage.WAITING_TO_SYNC -> Quadruple(
            stringResource(R.string.voice_stage_waiting_sync),
            SaffronPrimary.copy(alpha = 0.30f),
            Color(0xFFFFD8B0),
            false
        )
        VoiceCaptureStage.RETRY -> Quadruple(
            stringResource(R.string.voice_stage_retry),
            Color(0xFFE53935).copy(alpha = 0.32f),
            Color(0xFFFFCDD2),
            false
        )
        VoiceCaptureStage.IDLE -> Quadruple(
            stringResource(R.string.voice_stage_ready),
            Color.White.copy(alpha = 0.14f),
            Color(0xFFCDE9DD),
            false
        )
    }

    Surface(
        color = bgColor,
        shape = CircleShape,
        modifier = modifier
            .border(1.dp, fgColor.copy(alpha = 0.40f), CircleShape)
            .testTag("voice_stage_pill_${stage.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (showSpinner) {
                CircularProgressIndicator(
                    color = fgColor,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(12.dp)
                )
            } else {
                val dotColor = if (stage == VoiceCaptureStage.LISTENING) SaffronBright else fgColor
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fgColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

/**
 * Editable Voice Draft Card: lets a merchant inspect and correct Item Name, Price (₹),
 * and Quantity directly after speaking (e.g., "Add 20 cotton kurtas at ₹800 each.") before confirming.
 */
@Composable
fun VoiceEditableDraftCard(
    draft: JarvisPendingDraft,
    capturedTranscript: String,
    engineBadge: String,
    isPreviewFixture: Boolean = false,
    saving: Boolean = false,
    onConfirm: (itemName: String, regionalName: String, priceInr: Double, quantity: Int) -> Unit,
    onRespeak: () -> Unit,
    onDiscard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalVyaparGlass.current
    val initialName = draft.productName.ifBlank { draft.partyName }
    val initialRegional = draft.nameRegional.ifBlank { initialName }
    val initialPrice = draft.priceInr ?: draft.amountInr ?: 0.0
    val initialQty = (draft.stockQty ?: draft.quantity).coerceAtLeast(1)

    var itemNameText by remember(draft.productName, draft.partyName) {
        mutableStateOf(initialName)
    }
    var regionalNameText by remember(draft.nameRegional, draft.productName) {
        mutableStateOf(initialRegional)
    }
    var priceText by remember(draft.priceInr, draft.amountInr) {
        mutableStateOf(
            if (initialPrice > 0.0) {
                if (initialPrice % 1.0 == 0.0) initialPrice.toInt().toString() else initialPrice.toString()
            } else ""
        )
    }
    var quantityText by remember(draft.stockQty, draft.quantity) {
        mutableStateOf(initialQty.toString())
    }

    val parsedPrice = priceText.replace(",", "").trim().toDoubleOrNull()
    val parsedQty = quantityText.trim().toIntOrNull()
    val nameError = itemNameText.trim().isEmpty()
    val priceError = parsedPrice == null || parsedPrice <= 0.0
    val qtyError = parsedQty == null || parsedQty <= 0
    val isValid = !nameError && !priceError && !qtyError

    val isNameEdited = itemNameText.trim() != initialName.trim()
    val isRegionalEdited = regionalNameText.trim() != initialRegional.trim()
    val isPriceEdited = parsedPrice != null && parsedPrice != initialPrice
    val isQtyEdited = parsedQty != null && parsedQty != initialQty
    val anyEdited = isNameEdited || isRegionalEdited || isPriceEdited || isQtyEdited

    val totalValue = (parsedPrice ?: 0.0) * (parsedQty ?: 0)
    val hsn = draft.hsnCode.ifBlank { "6205" }
    val gst = draft.gstRatePercent ?: 5

    GlassCard(
        shape = RoundedCornerShape(22.dp),
        borderAccent = EmeraldVerified,
        contentPadding = 16.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("voice_editable_draft_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = null,
                        tint = glass.positiveText,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.voice_draft_header),
                        style = MaterialTheme.typography.labelMedium,
                        color = glass.positiveText,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (anyEdited) {
                        Surface(color = glass.saffronBadgeBg, shape = CircleShape) {
                            Text(
                                text = stringResource(R.string.voice_draft_edited_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.saffronBadgeFg,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Surface(color = glass.emeraldBadgeBg, shape = CircleShape) {
                        Text(
                            text = if (isPreviewFixture) "PREVIEW FIXTURE" else engineBadge.ifBlank { "VOICE DRAFT" },
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.emeraldBadgeFg,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (capturedTranscript.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = null,
                            tint = glass.accentSaffron,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "“$capturedTranscript”",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 1. Editable Item Name (English / Display)
            OutlinedTextField(
                value = itemNameText,
                onValueChange = { itemNameText = it },
                label = { Text(stringResource(R.string.voice_draft_item_name_label)) },
                placeholder = { Text("e.g. Lal Sambalpuri Saree") },
                singleLine = true,
                isError = nameError,
                supportingText = if (nameError) {
                    { Text(stringResource(R.string.voice_draft_error_item_name)) }
                } else null,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("draft_item_name_input")
            )

            // 1b. Editable Vernacular / Regional Name
            OutlinedTextField(
                value = regionalNameText,
                onValueChange = { regionalNameText = it },
                label = { Text(stringResource(R.string.voice_draft_regional_name_label)) },
                placeholder = { Text("e.g. लाल संबलपुरी साड़ी") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("draft_regional_name_input")
            )

            // 2. Editable Unit Price (₹) + Editable Quantity with tactile steppers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1.1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { raw ->
                            priceText = raw.filter { it.isDigit() || it == '.' }.take(10)
                        },
                        label = { Text(stringResource(R.string.voice_draft_price_label)) },
                        prefix = {
                            Text(
                                text = "₹",
                                fontWeight = FontWeight.Bold,
                                color = glass.accentEmerald
                            )
                        },
                        singleLine = true,
                        isError = priceError,
                        supportingText = if (priceError) {
                            { Text(stringResource(R.string.voice_draft_error_price)) }
                        } else null,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Next
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("draft_price_input")
                    )
                    // Quick price correction nudges
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        QuickNudgeChip(
                            label = "-₹50",
                            testTag = "draft_price_minus_50",
                            onClick = {
                                val next = ((parsedPrice ?: 0.0) - 50.0).coerceAtLeast(10.0)
                                priceText = if (next % 1.0 == 0.0) next.toInt().toString() else next.toString()
                            }
                        )
                        QuickNudgeChip(
                            label = "+₹50",
                            testTag = "draft_price_plus_50",
                            onClick = {
                                val next = (parsedPrice ?: 0.0) + 50.0
                                priceText = if (next % 1.0 == 0.0) next.toInt().toString() else next.toString()
                            }
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = quantityText,
                        onValueChange = { raw ->
                            quantityText = raw.filter { it.isDigit() }.take(5)
                        },
                        label = { Text(stringResource(R.string.voice_draft_quantity_label)) },
                        singleLine = true,
                        isError = qtyError,
                        supportingText = if (qtyError) {
                            { Text(stringResource(R.string.voice_draft_error_quantity)) }
                        } else null,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("draft_quantity_input")
                    )
                    // Tactile 48dp min-touch stepper buttons for counter speed
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = glass.saffronBadgeBg,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    val next = ((parsedQty ?: 1) - 1).coerceAtLeast(1)
                                    quantityText = next.toString()
                                }
                                .testTag("draft_qty_minus")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Remove,
                                    contentDescription = stringResource(R.string.cd_decrease_quantity),
                                    tint = glass.saffronBadgeFg,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Surface(
                            color = glass.emeraldBadgeBg,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    val next = ((parsedQty ?: 0) + 1).coerceAtMost(9999)
                                    quantityText = next.toString()
                                }
                                .testTag("draft_qty_plus")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = stringResource(R.string.cd_increase_quantity),
                                    tint = glass.emeraldBadgeFg,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Live Total Stock Value + GST Preview Strip
            Surface(
                color = glass.emeraldBadgeBg,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Stock Value: ${GstInvoicePdfGenerator.formatInr(totalValue)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = glass.emeraldBadgeFg,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "HSN $hsn • $gst% GST",
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.emeraldBadgeFg,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Text(
                text = stringResource(R.string.voice_draft_voice_edit_hint),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Primary Confirm & Save + Voice Correct / Discard Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        if (isValid && parsedPrice != null && parsedQty != null) {
                            onConfirm(
                                itemNameText.trim(),
                                regionalNameText.trim().ifBlank { itemNameText.trim() },
                                parsedPrice,
                                parsedQty
                            )
                        }
                    },
                    enabled = isValid && !saving,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("draft_confirm_save_button")
                ) {
                    if (saving) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.voice_draft_confirm_save),
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onRespeak,
                    enabled = !saving,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("draft_respeak_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = stringResource(R.string.cd_respeak_draft),
                        modifier = Modifier.size(18.dp)
                    )
                }

                TextButton(
                    onClick = onDiscard,
                    enabled = !saving,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("draft_discard_button")
                ) {
                    Text(
                        text = stringResource(R.string.voice_draft_discard),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickNudgeChip(
    label: String,
    testTag: String,
    onClick: () -> Unit
) {
    val glass = LocalVyaparGlass.current
    Surface(
        color = glass.marigoldBadgeBg,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = glass.marigoldBadgeFg,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Distinct Save / Sync Status Card showing unmistakable visual states for:
 * - SAVED (Emerald • synced to catalog)
 * - WAITING_TO_SYNC (Amber/Saffron • stored locally in offline queue)
 * - RETRY (Coral/Error • sync/save failed, edits preserved for 1-tap retry)
 */
@Composable
fun VoiceSaveStatusCard(
    saveState: VoiceDraftSaveState,
    onViewCatalog: () -> Unit,
    onAddAnother: () -> Unit,
    onSyncNow: () -> Unit,
    onRetrySave: () -> Unit,
    onEditDraft: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalVyaparGlass.current
    val totalInr = saveState.priceInr * saveState.quantity

    val (borderAccent, badgeBg, badgeFg, badgeLabel, headline, icon) = when (saveState.status) {
        VoiceDraftSyncStatus.SAVED -> StatusVisualStyle(
            borderAccent = EmeraldVerified,
            badgeBg = glass.emeraldBadgeBg,
            badgeFg = glass.emeraldBadgeFg,
            badgeLabel = stringResource(R.string.voice_status_badge_saved),
            headline = stringResource(R.string.voice_status_title_saved),
            icon = Icons.Filled.CloudDone
        )
        VoiceDraftSyncStatus.WAITING_TO_SYNC -> StatusVisualStyle(
            borderAccent = SaffronPrimary,
            badgeBg = glass.saffronBadgeBg,
            badgeFg = glass.saffronBadgeFg,
            badgeLabel = stringResource(R.string.voice_status_badge_waiting_sync),
            headline = stringResource(R.string.voice_status_title_waiting_sync),
            icon = Icons.Filled.Schedule
        )
        VoiceDraftSyncStatus.RETRY -> StatusVisualStyle(
            borderAccent = MaterialTheme.colorScheme.error,
            badgeBg = MaterialTheme.colorScheme.errorContainer,
            badgeFg = MaterialTheme.colorScheme.onErrorContainer,
            badgeLabel = stringResource(R.string.voice_status_badge_retry),
            headline = stringResource(R.string.voice_status_title_retry),
            icon = Icons.Filled.SyncProblem
        )
    }

    GlassCard(
        shape = RoundedCornerShape(20.dp),
        borderAccent = borderAccent,
        contentPadding = 16.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("voice_save_status_card_${saveState.status.name.lowercase()}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(badgeBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = badgeFg,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Surface(color = badgeBg, shape = CircleShape) {
                            Text(
                                text = badgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeFg,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = headline,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Done")
                }
            }

            // Item breakdown strip
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = saveState.itemName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${saveState.quantity} ${saveState.unit}s × ${GstInvoicePdfGenerator.formatInr(saveState.priceInr)} • HSN ${saveState.hsnCode} (${saveState.gstRatePercent}% GST)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = GstInvoicePdfGenerator.formatInr(totalInr),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = badgeFg
                    )
                }
            }

            Text(
                text = saveState.detailMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!saveState.errorReason.isNullOrBlank() && saveState.status == VoiceDraftSyncStatus.RETRY) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = saveState.errorReason,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (saveState.status) {
                    VoiceDraftSyncStatus.SAVED -> {
                        Button(
                            onClick = onViewCatalog,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("voice_status_view_catalog_button")
                        ) {
                            Text("View in Catalog")
                        }
                        OutlinedButton(
                            onClick = onAddAnother,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("voice_status_add_another_button")
                        ) {
                            Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Speak Next")
                        }
                    }

                    VoiceDraftSyncStatus.WAITING_TO_SYNC -> {
                        Button(
                            onClick = onSyncNow,
                            colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = Color(0xFF281608)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("voice_status_sync_now_button")
                        ) {
                            Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sync Now")
                        }
                        OutlinedButton(
                            onClick = onAddAnother,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Add Another")
                        }
                    }

                    VoiceDraftSyncStatus.RETRY -> {
                        Button(
                            onClick = onRetrySave,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("voice_status_retry_save_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Retry Save")
                        }
                        if (saveState.recoverableDraft != null) {
                            OutlinedButton(
                                onClick = onEditDraft,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("voice_status_edit_draft_button")
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Edit Draft")
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class StatusVisualStyle(
    val borderAccent: Color,
    val badgeBg: Color,
    val badgeFg: Color,
    val badgeLabel: String,
    val headline: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

/**
 * Easy-to-recover Microphone Permission Card with 1-tap Allow / Open Settings / System Mic / Type options.
 */
@Composable
fun MicPermissionRecoveryCard(
    permanentlyDenied: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onUseSystemMic: () -> Unit,
    onTypeInstead: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalVyaparGlass.current
    GlassCard(
        shape = RoundedCornerShape(18.dp),
        borderAccent = SaffronPrimary,
        contentPadding = 14.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("mic_permission_recovery_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(glass.saffronBadgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.MicOff,
                        contentDescription = null,
                        tint = glass.saffronBadgeFg,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.mic_permission_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (permanentlyDenied) {
                            stringResource(R.string.mic_permission_settings_body)
                        } else {
                            stringResource(R.string.mic_permission_rationale_body)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = if (permanentlyDenied) onOpenSettings else onRequestPermission,
                    colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = Color(0xFF281608)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("mic_permission_primary_cta")
                ) {
                    Icon(
                        imageVector = if (permanentlyDenied) Icons.Filled.Settings else Icons.Filled.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (permanentlyDenied) {
                            stringResource(R.string.mic_permission_open_settings)
                        } else {
                            stringResource(R.string.mic_permission_allow_cta)
                        }
                    )
                }
                OutlinedButton(
                    onClick = onTypeInstead,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("mic_permission_type_cta")
                ) {
                    Icon(Icons.Filled.Keyboard, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Type")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onUseSystemMic,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Try System Voice Dialog", color = glass.accentEmerald, fontWeight = FontWeight.SemiBold)
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Dismiss")
                }
            }
        }
    }
}

/**
 * Clear, easy-to-recover Speech & AI Error Card with Speak Again, System Mic, and Type Instead options.
 */
@Composable
fun VoiceErrorRecoveryCard(
    message: String,
    isSpeechError: Boolean,
    canRetryTranscript: Boolean,
    processingVoice: Boolean,
    onSpeakAgain: () -> Unit,
    onRetryCommand: () -> Unit,
    onUseSystemMic: () -> Unit,
    onTypeInstead: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("voice_error_recovery_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isSpeechError) {
                            stringResource(R.string.voice_error_speech_title)
                        } else {
                            stringResource(R.string.voice_error_command_title)
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isSpeechError) {
                    Button(
                        onClick = onSpeakAgain,
                        enabled = !processingVoice,
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = Color(0xFF281608)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("retry_mic_capture_button")
                    ) {
                        Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Speak Again")
                    }
                    OutlinedButton(
                        onClick = onUseSystemMic,
                        enabled = !processingVoice,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("system_voice_fallback_button")
                    ) {
                        Text("System Mic")
                    }
                } else if (canRetryTranscript) {
                    Button(
                        onClick = onRetryCommand,
                        enabled = !processingVoice,
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = Color(0xFF281608)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("retry_voice_command_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Retry")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onTypeInstead,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("error_type_instead_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Keyboard,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Type Instead",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = "Dismiss",
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }
    }
}

/**
 * Interactive Fixture State Strip for previewing any voice workflow state
 * (Listening, Transcribing, Editable Draft, Saved, Waiting to Sync, Retry, Mic Permission, Error)
 * using fictional data without requiring live backend/speech servers.
 */
@Composable
fun VoiceFixturePreviewStrip(
    activeMode: VoicePreviewMode,
    onSelectMode: (VoicePreviewMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalVyaparGlass.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("voice_fixture_preview_strip"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = if (activeMode == VoicePreviewMode.LIVE) {
                "PREVIEW STATES (FICTIONAL FIXTURES)"
            } else {
                "PREVIEWING: ${activeMode.label.uppercase()} • TAP LIVE TO EXIT"
            },
            style = MaterialTheme.typography.labelSmall,
            color = if (activeMode == VoicePreviewMode.LIVE) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                glass.accentSaffron
            },
            fontWeight = FontWeight.Bold
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(VoicePreviewMode.entries, key = { it.name }) { mode ->
                val selected = mode == activeMode
                Surface(
                    color = if (selected) {
                        if (mode == VoicePreviewMode.LIVE) EmeraldDeep else SaffronPrimary
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clip(CircleShape)
                        .clickable { onSelectMode(mode) }
                        .testTag("preview_mode_${mode.name.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
