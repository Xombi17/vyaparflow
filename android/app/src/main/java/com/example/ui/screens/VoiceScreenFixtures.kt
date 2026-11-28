package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.data.JarvisChatTurn
import com.example.data.JarvisConversationState
import com.example.data.JarvisPendingDraft
import com.example.data.JarvisPhase
import com.example.data.VoiceActionType
import com.example.ui.VoiceDraftSaveState
import com.example.ui.VoiceDraftSyncStatus
import com.example.ui.components.MicPermissionRecoveryCard
import com.example.ui.components.VoiceEditableDraftCard
import com.example.ui.components.VoiceErrorRecoveryCard
import com.example.ui.components.VoiceSaveStatusCard
import com.example.ui.theme.ThemePreference
import com.example.ui.theme.VyaparFlowTheme
import com.example.util.SpeechState

/**
 * Interactive preview modes for the Voice screen so every workflow state can be inspected
 * with deterministic fictional fixtures without requiring live microphone or network sync.
 */
enum class VoicePreviewMode(val label: String) {
    LIVE("Live"),
    LISTENING("Listening"),
    TRANSCRIBING("Transcribing"),
    EDITABLE_DRAFT("Draft (₹800)"),
    SAVED("Saved"),
    WAITING_TO_SYNC("Waiting Sync"),
    RETRY("Retry"),
    MIC_PERMISSION("Mic Perm"),
    MIC_ERROR("Mic Error")
}

object VoiceScreenFixtureData {
    const val SAMPLE_UTTERANCE = "Add 20 cotton kurtas at ₹800 each."
    const val PARTIAL_UTTERANCE = "Add 20 cotton kurtas at…"

    fun listeningSpeechState(base: SpeechState = SpeechState()): SpeechState =
        base.copy(
            listening = true,
            partialText = PARTIAL_UTTERANCE,
            errorMessage = null
        )

    fun transcribingSpeechState(base: SpeechState = SpeechState()): SpeechState =
        base.copy(
            listening = false,
            partialText = SAMPLE_UTTERANCE,
            errorMessage = null
        )

    fun micErrorSpeechState(base: SpeechState = SpeechState()): SpeechState =
        base.copy(
            listening = false,
            partialText = "",
            errorMessage = "Could not catch that clearly over shop noise. Tap Speak Again, use System Mic, or type below."
        )

    fun editableKurtaDraft(): JarvisPendingDraft = JarvisPendingDraft(
        targetAction = VoiceActionType.ADD_PRODUCT,
        productName = "Cotton Kurtas",
        nameRegional = "कॉटन कुर्ता",
        priceInr = 800.0,
        stockQty = 20,
        quantity = 20,
        unit = "piece",
        category = "Handloom & Apparel",
        hsnCode = "6205",
        gstRatePercent = 5
    )

    fun editableDraftConversation(): JarvisConversationState = JarvisConversationState(
        phase = JarvisPhase.AWAITING_CONFIRMATION,
        turns = listOf(
            JarvisChatTurn(id = 1L, isMerchant = true, text = SAMPLE_UTTERANCE),
            JarvisChatTurn(
                id = 2L,
                isMerchant = false,
                text = "Draft ready: 20 Cotton Kurtas at ₹800 each (HSN 6205 • 5% GST). Edit any field or tap Confirm & Save.",
                engineTag = "ON-DEVICE • 8ms"
            )
        ),
        pendingDraft = editableKurtaDraft(),
        confirmationSummary = "Publish \"Cotton Kurtas\" • ₹800 / piece • Stock: 20 • HSN 6205 (5% GST)",
        currentPrompt = "Review or edit the item name, price, and quantity, then confirm.",
        engineBadge = "ON-DEVICE • 8ms"
    )

    fun savedFixture(
        itemName: String = "Cotton Kurtas",
        priceInr: Double = 800.0,
        quantity: Int = 20
    ): VoiceDraftSaveState = VoiceDraftSaveState(
        id = 101L,
        status = VoiceDraftSyncStatus.SAVED,
        itemName = itemName,
        priceInr = priceInr,
        quantity = quantity,
        unit = "piece",
        hsnCode = "6205",
        gstRatePercent = 5,
        detailMessage = "Saved to your live catalog • Published to ONDC & WhatsApp storefront."
    )

    fun waitingToSyncFixture(
        itemName: String = "Cotton Kurtas",
        priceInr: Double = 800.0,
        quantity: Int = 20
    ): VoiceDraftSaveState = VoiceDraftSaveState(
        id = 102L,
        status = VoiceDraftSyncStatus.WAITING_TO_SYNC,
        itemName = itemName,
        priceInr = priceInr,
        quantity = quantity,
        unit = "piece",
        hsnCode = "6205",
        gstRatePercent = 5,
        detailMessage = "Saved locally while offline. Queued to auto-sync as soon as internet returns.",
        recoverableDraft = editableKurtaDraft().copy(
            productName = itemName,
            priceInr = priceInr,
            stockQty = quantity,
            quantity = quantity
        )
    )

    fun retryFixture(
        itemName: String = "Cotton Kurtas",
        priceInr: Double = 800.0,
        quantity: Int = 20
    ): VoiceDraftSaveState = VoiceDraftSaveState(
        id = 103L,
        status = VoiceDraftSyncStatus.RETRY,
        itemName = itemName,
        priceInr = priceInr,
        quantity = quantity,
        unit = "piece",
        hsnCode = "6205",
        gstRatePercent = 5,
        detailMessage = "Could not sync to cloud yet. All your edits are preserved safely.",
        errorReason = "Sync timed out waiting for server response. Tap Retry Save or Edit Draft.",
        recoverableDraft = editableKurtaDraft().copy(
            productName = itemName,
            priceInr = priceInr,
            stockQty = quantity,
            quantity = quantity
        )
    )
}

@Preview(showBackground = true, name = "Editable Voice Draft (Cotton Kurtas)")
@Composable
private fun VoiceEditableDraftCardPreview() {
    VyaparFlowTheme(themePreference = ThemePreference.LIGHT) {
        Column(modifier = Modifier.padding(16.dp)) {
            VoiceEditableDraftCard(
                draft = VoiceScreenFixtureData.editableKurtaDraft(),
                capturedTranscript = VoiceScreenFixtureData.SAMPLE_UTTERANCE,
                engineBadge = "ON-DEVICE • 8ms",
                isPreviewFixture = true,
                onConfirm = { _, _, _, _ -> },
                onRespeak = {},
                onDiscard = {}
            )
        }
    }
}

@Preview(showBackground = true, name = "Saved, Waiting to Sync & Retry States")
@Composable
private fun VoiceSaveStatusStatesPreview() {
    VyaparFlowTheme(themePreference = ThemePreference.LIGHT) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            VoiceSaveStatusCard(
                saveState = VoiceScreenFixtureData.savedFixture(),
                onViewCatalog = {},
                onAddAnother = {},
                onSyncNow = {},
                onRetrySave = {},
                onEditDraft = {},
                onDismiss = {}
            )
            VoiceSaveStatusCard(
                saveState = VoiceScreenFixtureData.waitingToSyncFixture(),
                onViewCatalog = {},
                onAddAnother = {},
                onSyncNow = {},
                onRetrySave = {},
                onEditDraft = {},
                onDismiss = {}
            )
            VoiceSaveStatusCard(
                saveState = VoiceScreenFixtureData.retryFixture(),
                onViewCatalog = {},
                onAddAnother = {},
                onSyncNow = {},
                onRetrySave = {},
                onEditDraft = {},
                onDismiss = {}
            )
        }
    }
}

@Preview(showBackground = true, name = "Mic Permission & Error Recovery")
@Composable
private fun VoiceRecoveryStatesPreview() {
    VyaparFlowTheme(themePreference = ThemePreference.LIGHT) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MicPermissionRecoveryCard(
                permanentlyDenied = false,
                onRequestPermission = {},
                onOpenSettings = {},
                onUseSystemMic = {},
                onTypeInstead = {},
                onDismiss = {}
            )
            VoiceErrorRecoveryCard(
                message = VoiceScreenFixtureData.micErrorSpeechState().errorMessage.orEmpty(),
                isSpeechError = true,
                canRetryTranscript = false,
                processingVoice = false,
                onSpeakAgain = {},
                onRetryCommand = {},
                onUseSystemMic = {},
                onTypeInstead = {},
                onDismiss = {}
            )
        }
    }
}
