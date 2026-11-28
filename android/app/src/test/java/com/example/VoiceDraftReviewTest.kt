package com.example

import com.example.data.JarvisConversationState
import com.example.data.JarvisPhase
import com.example.data.OnDeviceVyaparAgent
import com.example.data.VoiceDialect
import org.junit.Assert.assertEquals
import org.junit.Test

class VoiceDraftReviewTest {
    @Test
    fun sampleUtteranceBecomesEditableDraft() {
        val outcome = OnDeviceVyaparAgent().processTurn(
            transcript = "Add 20 cotton kurtas at ₹800 each.",
            dialect = VoiceDialect.ENGLISH_IN,
            currentState = JarvisConversationState(),
            products = emptyList(),
            orders = emptyList(),
            ledger = emptyList(),
            strictOffline = true
        )
        val draft = requireNotNull(outcome.updatedDraft)
        assertEquals(JarvisPhase.AWAITING_CONFIRMATION, outcome.updatedPhase)
        assertEquals("cotton kurtas", draft.productName.lowercase())
        assertEquals(800.0, requireNotNull(draft.priceInr), 0.0)
        assertEquals(20, draft.stockQty)
    }
}
