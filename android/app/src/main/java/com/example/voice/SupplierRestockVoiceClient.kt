package com.example.voice

import java.net.URI
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Pure boundaries shared by the restock speech transport and its tests. */
internal object SupplierRestockVoiceContract {
    const val MAX_SAMPLES = 320_000

    fun previewOrigin(value: String): URI? = runCatching {
        val uri = URI(value)
        if (uri.scheme != "https" || uri.host.isNullOrBlank() || uri.userInfo != null ||
            uri.query != null || uri.fragment != null || (uri.path != "" && uri.path != "/") ||
            uri.port !in -1..65535) null else uri
    }.getOrNull()

    fun canUseCloud(origin: String, cloudMode: Boolean, online: Boolean, uid: String?, anonymous: Boolean): Boolean =
        previewOrigin(origin) != null && cloudMode && online && !uid.isNullOrBlank() && !anonymous

    fun wav(samples: ShortArray): ByteArray {
        require(samples.isNotEmpty() && samples.size <= MAX_SAMPLES)
        val bytes = samples.size * 2
        return ByteBuffer.allocate(44 + bytes).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII)); putInt(36 + bytes)
            put("WAVEfmt ".toByteArray(Charsets.US_ASCII)); putInt(16)
            putShort(1); putShort(1); putInt(16_000); putInt(32_000)
            putShort(2); putShort(16); put("data".toByteArray(Charsets.US_ASCII)); putInt(bytes)
            samples.forEach { putShort(it) }
        }.array()
    }
}

/** A callback is valid only for the exact open draft, account and review revision. */
internal data class RestockVoiceRevision(val draftId: String, val uid: String, val revision: Long) {
    fun accepts(current: RestockVoiceRevision?, open: Boolean): Boolean = open && this == current
}
