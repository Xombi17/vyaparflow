package com.example.voice

import org.json.JSONObject

internal class CactusShrutiNativeBridge {
    @Volatile
    private var loadAttempted = false

    @Volatile
    private var libraryLoaded = false

    private fun ensureLibraryLoaded(): Boolean {
        if (loadAttempted) return libraryLoaded
        synchronized(this) {
            if (!loadAttempted) {
                loadAttempted = true
                libraryLoaded = try {
                    System.loadLibrary(NATIVE_LIB_NAME)
                    true
                } catch (_: UnsatisfiedLinkError) {
                    false
                } catch (_: SecurityException) {
                    false
                }
            }
        }
        return libraryLoaded
    }

    fun isNativeLibraryAvailable(): Boolean = ensureLibraryLoaded()

    fun loadModel(modelPath: String, threads: Int): Result<Unit> {
        if (!ensureLibraryLoaded()) {
            return Result.failure(IllegalStateException("Cactus native runtime library is not bundled in this build."))
        }
        val rc = try {
            nativeLoadModelFromPath(modelPath, threads.coerceAtLeast(1))
        } catch (t: UnsatisfiedLinkError) {
            return Result.failure(IllegalStateException("Failed to load Shruti model via Cactus JNI.", t))
        }
        if (rc < 0) {
            val detail = runCatching { nativeLastError() }.getOrNull().orEmpty().ifBlank { "error code $rc" }
            return Result.failure(IllegalStateException("Cactus model load failed: $detail"))
        }
        val speechReady = runCatching { nativeHasSpeechModel() }.getOrDefault(false)
        return if (speechReady) {
            Result.success(Unit)
        } else {
            Result.failure(IllegalStateException("Loaded model does not expose Cactus speech weights."))
        }
    }

    fun hasSpeechModel(): Boolean {
        if (!libraryLoaded) return false
        return runCatching { nativeHasSpeechModel() }.getOrDefault(false)
    }

    fun transcribePcm16(
        pcm16: ShortArray,
        language: String?,
        keywords: String?
    ): Result<String> {
        if (!libraryLoaded || !hasSpeechModel()) {
            return Result.failure(IllegalStateException("Shruti offline engine is not initialized."))
        }
        if (pcm16.isEmpty()) {
            return Result.failure(IllegalArgumentException("Recorded audio is empty."))
        }
        val rawJson = try {
            nativeTranscribePcm16(pcm16, language, keywords)?.toString(Charsets.UTF_8)
        } catch (t: UnsatisfiedLinkError) {
            return Result.failure(IllegalStateException("Cactus transcription failed.", t))
        }
        if (rawJson.isNullOrBlank()) {
            val detail = runCatching { nativeLastError() }.getOrNull().orEmpty()
            return Result.failure(
                IllegalStateException(
                    if (detail.isNotBlank()) "Shruti transcription error: $detail"
                    else "Shruti returned no speech result."
                )
            )
        }
        val transcript = extractTranscriptFromCactusJson(rawJson)
        return if (transcript.isNotBlank()) {
            Result.success(transcript)
        } else {
            Result.failure(IllegalStateException("Could not detect clear speech in audio."))
        }
    }

    private external fun nativeLoadModelFromPath(modelPath: String, threads: Int): Int
    private external fun nativeHasSpeechModel(): Boolean
    private external fun nativeTranscribePcm16(pcm16: ShortArray, language: String?, keywords: String?): ByteArray?
    private external fun nativeLastError(): String

    companion object {
        const val NATIVE_LIB_NAME = "vyapar_cactus_shruti"

        /**
         * Parses Cactus Needle `cactus_transcribe` JSON output (e.g. `{"text":"..."}`) cleanly.
         * Never logs transcript text.
         */
        fun extractTranscriptFromCactusJson(rawJson: String): String {
            val trimmed = rawJson.trim()
            if (trimmed.isEmpty()) return ""
            return runCatching {
                val obj = JSONObject(trimmed)
                obj.optString("text", "")
                    .ifBlank { obj.optString("transcript", "") }
                    .trim()
            }.getOrDefault("")
        }
    }
}
