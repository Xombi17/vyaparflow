package com.example.voice

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.SystemClock
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.math.log10
import kotlin.math.sqrt

private const val SAMPLE_RATE = 16_000
private const val CAPTURE_MS = 20_000L

internal class SpeechEndpoint {
    private var voicedSamples = 0
    private var quietSamples = 0

    val hasSpeech get() = voicedSamples >= SAMPLE_RATE / 5

    fun observe(samples: Int, voiced: Boolean): Boolean {
        if (voiced) {
            voicedSamples += samples
            quietSamples = 0
        } else {
            quietSamples += samples
        }
        return quietSamples >= if (hasSpeech) SAMPLE_RATE else SAMPLE_RATE * 5
    }
}

internal class BoundedPcmRecorder {
    @Volatile
    var stopRequested = false

    @SuppressLint("MissingPermission")
    suspend fun record(onLevel: (Float) -> Unit): ShortArray {
        val channel = AudioFormat.CHANNEL_IN_MONO
        val encoding = AudioFormat.ENCODING_PCM_16BIT
        val minimum = AudioRecord.getMinBufferSize(SAMPLE_RATE, channel, encoding)
        check(minimum > 0) { "This microphone does not support offline recording." }
        val recorder = AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, SAMPLE_RATE, channel, encoding, minimum * 2)
        try {
            check(recorder.state == AudioRecord.STATE_INITIALIZED) { "Could not open the microphone." }
            val samples = ShortArray(SAMPLE_RATE * (CAPTURE_MS / 1_000).toInt())
            var size = 0
            val endpoint = SpeechEndpoint()
            val deadline = SystemClock.elapsedRealtime() + CAPTURE_MS
            recorder.startRecording()
            while (!stopRequested && size < samples.size && SystemClock.elapsedRealtime() < deadline) {
                currentCoroutineContext().ensureActive()
                val count = recorder.read(samples, size, minOf(1_600, samples.size - size))
                check(count >= 0) { "Microphone recording was interrupted." }
                if (count == 0) continue
                var sumSquares = 0.0
                for (i in size until size + count) {
                    val sample = samples[i] / 32768.0
                    sumSquares += sample * sample
                }
                val rms = sqrt(sumSquares / count).coerceAtLeast(1e-6)
                val decibels = 20 * log10(rms)
                onLevel(((decibels + 50) / 4).toFloat().coerceIn(0f, 12f))
                size += count
                // shortcut: fixed RMS threshold, recalibrate if shop noise holds the mic open
                if (endpoint.observe(count, voiced = decibels > -48)) break
            }
            require(endpoint.hasSpeech) { "No speech detected. Tap the mic and try again." }
            return samples.copyOf(size)
        } finally {
            runCatching { recorder.stop() }
            recorder.release()
        }
    }
}
