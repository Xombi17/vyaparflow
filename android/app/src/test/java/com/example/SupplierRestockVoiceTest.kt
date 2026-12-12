package com.example

import com.example.voice.RestockVoiceRevision
import com.example.voice.SupplierRestockVoiceContract
import com.example.voice.SupplierRestockVoiceClient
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

    @Test fun relayDestinationsAndConfigurationAreFixed() {
        assertEquals("/v1/voice/gnani/transcribe?language=hi-IN", SupplierRestockVoiceClient.transcribePath(false))
        assertEquals("/v1/voice/gnani/transcribe?language=en-IN", SupplierRestockVoiceClient.transcribePath(true))
        assertEquals("/v1/voice/gnani/speak", SupplierRestockVoiceClient.SPEAK_PATH)
        assertTrue(SupplierRestockVoiceClient("https://preview.example:8443/").isConfigured())
        assertFalse(SupplierRestockVoiceClient("https://preview.example/path").isConfigured())
        assertFalse(SupplierRestockVoiceClient("https://user@preview.example").isConfigured())
        assertFalse(SupplierRestockVoiceClient("").isConfigured())
    }

    @Test fun relayResponseMimeMustMatchExpectedType() {
        assertTrue(SupplierRestockVoiceClient.matchesMime("Application/JSON; charset=utf-8", "application/json"))
        assertTrue(SupplierRestockVoiceClient.matchesMime("audio/wav", "audio/wav"))
        assertFalse(SupplierRestockVoiceClient.matchesMime("audio/wav", "application/json"))
        assertFalse(SupplierRestockVoiceClient.matchesMime("audio/wav-extra", "audio/wav"))
        assertFalse(SupplierRestockVoiceClient.matchesMime(null, "audio/wav"))
    }

    @Test fun wavRejectsEmptyAndOversizedClips() {
        assertThrows(IllegalArgumentException::class.java) { SupplierRestockVoiceContract.wav(shortArrayOf()) }
        assertThrows(IllegalArgumentException::class.java) {
            SupplierRestockVoiceContract.wav(ShortArray(SupplierRestockVoiceContract.MAX_SAMPLES + 1))
        }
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
