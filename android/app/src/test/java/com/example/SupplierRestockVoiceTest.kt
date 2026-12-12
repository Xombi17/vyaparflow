package com.example

import com.example.voice.RestockVoiceRevision
import com.example.voice.SupplierRestockVoiceContract
import org.junit.Assert.*
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class SupplierRestockVoiceTest {
    @Test fun wavHasCanonicalHeaderAndLittleEndianPcm() {
        val wav = SupplierRestockVoiceContract.wav(shortArrayOf(0x1234, -2))
        val buffer = ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals("RIFF", String(wav, 0, 4, Charsets.US_ASCII))
        assertEquals(40, buffer.getInt(4))
        assertEquals("WAVEfmt ", String(wav, 8, 8, Charsets.US_ASCII))
        assertEquals(16_000, buffer.getInt(24))
        assertEquals(4, buffer.getInt(40))
        assertEquals(0x1234.toShort(), buffer.getShort(44))
        assertEquals((-2).toShort(), buffer.getShort(46))
    }

    @Test fun cloudRequiresConfiguredHttpsAndSignedInCloudMode() {
        val gate = SupplierRestockVoiceContract
        assertTrue(gate.canUseCloud("https://preview.example", true, true, "uid", false))
        assertFalse(gate.canUseCloud("", true, true, "uid", false))
        assertFalse(gate.canUseCloud("http://preview.example", true, true, "uid", false))
        assertFalse(gate.canUseCloud("https://preview.example/path", true, true, "uid", false))
        assertFalse(gate.canUseCloud("https://preview.example", false, true, "uid", false))
        assertFalse(gate.canUseCloud("https://preview.example", true, true, "uid", true))
        assertFalse(gate.canUseCloud("https://preview.example", true, false, "uid", false))
    }

    @Test fun staleOrClosedReviewCannotAcceptVoiceCallback() {
        val token = RestockVoiceRevision("draft", "user", 1)
        assertTrue(token.accepts(token, true))
        assertFalse(token.accepts(token.copy(revision = 2), true))
        assertFalse(token.accepts(token.copy(uid = "other"), true))
        assertFalse(token.accepts(token.copy(draftId = "new"), true))
        assertFalse(token.accepts(token, false))
    }
}
