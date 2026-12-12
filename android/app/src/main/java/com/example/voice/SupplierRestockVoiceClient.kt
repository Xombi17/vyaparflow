package com.example.voice

import com.example.BuildConfig
import java.net.URI
import java.net.HttpURLConnection
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.concurrent.Executors
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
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


/** Calls only the configured preview relay. Tokens and payloads live only for the request. */
internal class SupplierRestockVoiceClient(
    private val previewUrl: String = BuildConfig.SUPPLIER_RESTOCK_PREVIEW_URL
) {
    fun isConfigured(): Boolean = SupplierRestockVoiceContract.previewOrigin(previewUrl) != null

    suspend fun transcribe(samples: ShortArray, idToken: String, english: Boolean): String {
        val body = SupplierRestockVoiceContract.wav(samples)
        val bytes = request(transcribePath(english), "audio/wav", "application/json", body, idToken, 16 * 1024)
        val result = try { (JSONObject(String(bytes, Charsets.UTF_8)).get("transcript") as String).trim() }
            catch (_: Exception) { throw IOException("Invalid speech response") }
        if (result.isEmpty() || result.length > 2000) throw IOException("Invalid speech response")
        return result
    }

    suspend fun readback(text: String, idToken: String, language: String): ByteArray {
        val trimmed = text.trim()
        require(trimmed.length in 1..500 && language in setOf("hi-IN", "en-IN", "hi-en"))
        val body = JSONObject().put("text", trimmed).put("language", language)
            .toString().toByteArray(Charsets.UTF_8)
        val audio = request(SPEAK_PATH, "application/json", "audio/wav", body, idToken, 2 * 1024 * 1024)
        if (audio.size <= 44 || String(audio, 0, 4, Charsets.US_ASCII) != "RIFF" ||
            String(audio, 8, 4, Charsets.US_ASCII) != "WAVE" ||
            ByteBuffer.wrap(audio, 4, 4).order(ByteOrder.LITTLE_ENDIAN).int.toLong() + 8 != audio.size.toLong()) {
            throw IOException("Invalid speech response")
        }
        return audio
    }

    private suspend fun request(path: String, contentType: String, responseType: String, body: ByteArray, token: String, limit: Int): ByteArray {
        val origin = SupplierRestockVoiceContract.previewOrigin(previewUrl)
            ?: throw IOException("Speech unavailable")
        require(token.isNotBlank() && !token.contains('\n') && !token.contains('\r'))
        return withTimeoutOrNull(20_000) {
            suspendCancellableCoroutine { continuation ->
                val connection = (origin.resolve(path).toURL().openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = 10_000
                    readTimeout = 15_000
                    requestMethod = "POST"
                    doOutput = true
                    useCaches = false
                    setRequestProperty("Authorization", "Bearer $token")
                    setRequestProperty("Content-Type", contentType)
                    setFixedLengthStreamingMode(body.size)
                }
                continuation.invokeOnCancellation { connection.disconnect() }
                executor.execute {
                    try {
                        if (!continuation.isActive) return@execute
                        connection.outputStream.use { it.write(body) }
                        if (connection.responseCode != HttpURLConnection.HTTP_OK ||
                            !matchesMime(connection.contentType, responseType)) throw IOException("Speech unavailable")
                        val length = connection.contentLengthLong
                        if (length > limit) throw IOException("Invalid speech response")
                        val result = connection.inputStream.use { input ->
                            val output = ByteArrayOutputStream()
                            val buffer = ByteArray(8192)
                            while (true) {
                                val count = input.read(buffer)
                                if (count == -1) break
                                if (output.size() + count > limit) throw IOException("Invalid speech response")
                                output.write(buffer, 0, count)
                            }
                            output.toByteArray()
                        }
                        if (continuation.isActive) continuation.resume(result)
                    } catch (_: Exception) {
                        if (continuation.isActive) continuation.resumeWithException(IOException("Speech unavailable"))
                    } finally { connection.disconnect() }
                }
            }
        } ?: throw IOException("Speech unavailable")
    }

    internal companion object {
        fun matchesMime(actual: String?, expected: String): Boolean =
            actual?.substringBefore(';')?.trim()?.equals(expected, ignoreCase = true) == true
        const val SPEAK_PATH = "/v1/voice/gnani/speak"
        fun transcribePath(english: Boolean): String =
            "/v1/voice/gnani/transcribe?language=" + if (english) "en-IN" else "hi-IN"
        private val executor = Executors.newFixedThreadPool(2)
    }
}
