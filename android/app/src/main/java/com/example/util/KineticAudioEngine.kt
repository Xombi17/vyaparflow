package com.example.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh

private const val AUDIO_TAG = "KineticAudioEngine"
private const val SAMPLE_RATE = 22050
private const val BPM = 124.0 // Snappy viral Instagram Reel / SaaS launch tempo
private const val SECONDS_PER_BEAT = 60.0 / BPM

enum class DemoSfx {
    WHOOSH,
    POP,
    CLICK,
    CHIME,
    RISER,
    IMPACT
}

private class ActiveSfx(
    val type: DemoSfx,
    val startSample: Long
)

/**
 * High-energy 124 BPM procedural motion-design soundtrack & UI SFX synthesizer.
 * Features punchy four-on-the-floor sub-kick, crisp off-beat clap/snare, driving synth bass,
 * sparkling major-9th arpeggio plucks, tactile UI tap clicks, risers, whooshes, and
 * automatic broadcast sidechain ducking when Voiceover speaks.
 */
class KineticAudioEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var renderJob: Job? = null
    private var audioTrack: AudioTrack? = null

    @Volatile
    private var bgmEnabled: Boolean = true

    @Volatile
    private var paused: Boolean = false

    @Volatile
    private var voiceoverActive: Boolean = false

    @Volatile
    private var totalSampleCursor: Long = 0L

    private val sfxLock = Any()
    private val activeSfx = mutableListOf<ActiveSfx>()

    private val _beatPulse = MutableStateFlow(0f)
    val beatPulse: StateFlow<Float> = _beatPulse.asStateFlow()

    // Energetic modern tech-launch progression: Fmaj9 -> G13 -> Em9 -> Am9
    private val chords = arrayOf(
        doubleArrayOf(174.61, 220.00, 261.63, 329.63),
        doubleArrayOf(196.00, 246.94, 293.66, 329.63),
        doubleArrayOf(164.81, 196.00, 246.94, 293.66),
        doubleArrayOf(220.00, 261.63, 329.63, 392.00)
    )

    // Driving octave bassline roots per bar (Hz)
    private val bassRoots = doubleArrayOf(87.31, 98.00, 82.41, 110.00)

    // Syncopated bright glass plucks (16th-note grid per bar)
    private val arpTable = arrayOf(
        doubleArrayOf(523.25, 659.25, 783.99, 1046.50, 880.00, 783.99, 659.25, 783.99),
        doubleArrayOf(587.33, 659.25, 783.99, 987.77, 880.00, 783.99, 659.25, 783.99),
        doubleArrayOf(493.88, 659.25, 783.99, 987.77, 880.00, 783.99, 659.25, 587.33),
        doubleArrayOf(523.25, 659.25, 880.00, 1046.50, 987.77, 880.00, 783.99, 659.25)
    )

    fun start() {
        if (renderJob != null) return
        renderJob = scope.launch {
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.onFailure { err ->
                Log.w(AUDIO_TAG, "AudioTrack unavailable on this device", err)
            }.getOrNull()

            if (track == null || track.state != AudioTrack.STATE_INITIALIZED) {
                track?.release()
                return@launch
            }

            audioTrack = track
            runCatching { track.play() }

            val chunkFrames = 512
            val pcmBuffer = ShortArray(chunkFrames)
            var currentGain = 0.0
            var noiseSeed = 9001L

            while (isActive) {
                val targetGain = when {
                    paused -> 0.0
                    !bgmEnabled -> 0.0
                    voiceoverActive -> 0.16 // Crisp ducking under narration
                    else -> 0.42
                }

                val sfxSnapshot = synchronized(sfxLock) {
                    activeSfx.removeAll { totalSampleCursor - it.startSample > SAMPLE_RATE * 2L }
                    activeSfx.toList()
                }

                var chunkBeatMax = 0f

                for (i in 0 until chunkFrames) {
                    currentGain += (targetGain - currentGain) * 0.0022
                    val sampleIdx = totalSampleCursor++
                    val t = sampleIdx.toDouble() / SAMPLE_RATE.toDouble()
                    val beatPos = t / SECONDS_PER_BEAT
                    val beatInBar = beatPos % 4.0
                    val barIdx = (beatPos / 4.0).toInt() % chords.size
                    val beatFrac = beatPos - beatPos.toLong()
                    val eighthIdx = (beatInBar * 2.0).toInt() % 8
                    val eighthFrac = (beatPos * 2.0) - (beatPos * 2.0).toLong()

                    noiseSeed = (noiseSeed * 1664525L + 1013904223L) and 0xFFFFFFFFL
                    val noise = ((noiseSeed.toDouble() / 0xFFFFFFFFL.toDouble()) * 2.0) - 1.0

                    // 1. Punchy 4-on-the-floor kinetic kick (every beat!)
                    val kickEnv = exp(-beatFrac * 15.5)
                    val kickFreq = 50.0 + 115.0 * exp(-beatFrac * 28.0)
                    val kick = sin(2.0 * PI * kickFreq * (beatFrac * SECONDS_PER_BEAT)) * kickEnv * 0.62

                    // 2. Crisp snappy clap/snare on beats 2 and 4
                    val isClapBeat = (beatInBar >= 1.0 && beatInBar < 2.0) || (beatInBar >= 3.0 && beatInBar < 4.0)
                    val clap = if (isClapBeat) {
                        val clapEnv = exp(-beatFrac * 24.0) + 0.45 * exp(-((beatFrac - 0.03).coerceAtLeast(0.0)) * 32.0)
                        (noise * 0.34 + sin(2.0 * PI * 210.0 * (beatFrac * SECONDS_PER_BEAT)) * 0.12) * clapEnv
                    } else 0.0

                    // 3. Driving off-beat sidechained synth bass
                    val bassFreq = bassRoots[barIdx] * if (eighthIdx % 2 == 1) 2.0 else 1.0
                    val bassEnv = exp(-eighthFrac * 7.5) * (0.28 + 0.72 * (1.0 - exp(-beatFrac * 9.0)))
                    val bass = (sin(2.0 * PI * bassFreq * t) + 0.35 * sin(4.0 * PI * bassFreq * t)) * bassEnv * 0.34

                    // 4. Shimmering sidechained tech-house chord pad
                    val chord = chords[barIdx]
                    var pad = 0.0
                    for (c in chord.indices) {
                        pad += sin(2.0 * PI * chord[c] * t) * 0.18
                    }
                    val sidechain = 0.35 + 0.65 * (1.0 - exp(-beatFrac * 6.5))
                    pad *= sidechain

                    // 5. Crisp off-beat hi-hat & kinetic glass pluck
                    val hatAccent = if (eighthIdx % 2 == 1) 0.18 else 0.05
                    val hat = noise * exp(-eighthFrac * 36.0) * hatAccent

                    val arpFreq = arpTable[barIdx][eighthIdx]
                    val arpEnv = exp(-eighthFrac * 11.0)
                    val arp = (sin(2.0 * PI * arpFreq * t) + 0.32 * sin(4.0 * PI * arpFreq * t)) * arpEnv * 0.17

                    var mix = (kick + clap + bass + pad + hat + arp) * currentGain

                    // 6. Layer tactile motion-design SFX
                    if (!paused && sfxSnapshot.isNotEmpty()) {
                        for (sfx in sfxSnapshot) {
                            val ageSamples = sampleIdx - sfx.startSample
                            if (ageSamples >= 0L) {
                                val st = ageSamples.toDouble() / SAMPLE_RATE.toDouble()
                                mix += renderSfxSample(sfx.type, st, noise)
                            }
                        }
                    }

                    val pulse = exp(-beatFrac * 6.5).toFloat()
                    if (pulse > chunkBeatMax) chunkBeatMax = pulse

                    val limited = tanh(mix * 1.18)
                    pcmBuffer[i] = (limited * Short.MAX_VALUE * 0.93).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                }

                _beatPulse.value = if (paused) 0f else chunkBeatMax

                val written = runCatching {
                    track.write(pcmBuffer, 0, chunkFrames, AudioTrack.WRITE_BLOCKING)
                }.getOrDefault(-1)
                if (written < 0) break
            }

            runCatching {
                track.pause()
                track.flush()
                track.release()
            }
            audioTrack = null
        }
    }

    private fun renderSfxSample(type: DemoSfx, st: Double, noise: Double): Double {
        return when (type) {
            DemoSfx.WHOOSH -> {
                if (st > 0.34) return 0.0
                val env = sin((st / 0.34) * PI)
                val sweepFreq = 260.0 + 1300.0 * (st / 0.34)
                (noise * 0.28 + sin(2.0 * PI * sweepFreq * st) * 0.22) * env * 0.58
            }

            DemoSfx.POP -> {
                if (st > 0.12) return 0.0
                val env = exp(-st * 38.0)
                val freq = 580.0 + 480.0 * exp(-st * 50.0)
                sin(2.0 * PI * freq * st) * env * 0.52
            }

            DemoSfx.CLICK -> {
                if (st > 0.065) return 0.0
                val env = exp(-st * 68.0)
                (sin(2.0 * PI * 1450.0 * st) * 0.38 + noise * 0.24) * env * 0.72
            }

            DemoSfx.RISER -> {
                if (st > 0.55) return 0.0
                val ratio = st / 0.55
                val freq = 240.0 + 1400.0 * ratio * ratio
                (sin(2.0 * PI * freq * st) * 0.20 + noise * 0.16) * ratio * 0.55
            }

            DemoSfx.CHIME -> {
                if (st > 0.80) return 0.0
                val notes = doubleArrayOf(523.25, 659.25, 783.99, 1046.50, 1318.51)
                var sum = 0.0
                for (n in notes.indices) {
                    val delay = n * 0.052
                    if (st >= delay) {
                        val nt = st - delay
                        sum += sin(2.0 * PI * notes[n] * nt) * exp(-nt * 7.2) * 0.22
                    }
                }
                sum * 0.96
            }

            DemoSfx.IMPACT -> {
                if (st > 0.68) return 0.0
                val subFreq = 125.0 * exp(-st * 6.0) + 40.0
                val sub = sin(2.0 * PI * subFreq * st) * exp(-st * 4.8) * 0.64
                val shimmer = sin(2.0 * PI * 987.77 * st) * exp(-st * 8.5) * 0.20
                sub + shimmer
            }
        }
    }

    fun playSfx(type: DemoSfx) {
        synchronized(sfxLock) {
            activeSfx.add(ActiveSfx(type, totalSampleCursor))
        }
    }

    fun setBgmEnabled(enabled: Boolean) {
        bgmEnabled = enabled
    }

    fun setPaused(isPaused: Boolean) {
        paused = isPaused
    }

    fun setVoiceoverActive(active: Boolean) {
        voiceoverActive = active
    }

    fun release() {
        renderJob?.cancel()
        renderJob = null
        runCatching {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.release()
        }
        audioTrack = null
        scope.cancel()
    }
}
