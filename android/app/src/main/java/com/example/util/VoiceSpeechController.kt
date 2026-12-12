package com.example.util

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import androidx.compose.runtime.Immutable
import com.example.data.VoiceDialect
import com.example.voice.BoundedPcmRecorder
import com.example.voice.ShrutiModelManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.abs

private const val TAG = "VoiceSpeechController"

enum class VoicePersona(
    val displayName: String,
    val subtitle: String,
    val pitch: Float,
    val speechRate: Float,
    val preferMale: Boolean
) {
    DIYA(
        displayName = "Diya",
        subtitle = "Warm & Friendly",
        pitch = 1.06f,
        speechRate = 0.98f,
        preferMale = false
    ),
    AARAV(
        displayName = "Aarav",
        subtitle = "Crisp & Calm",
        pitch = 0.88f,
        speechRate = 0.96f,
        preferMale = true
    ),
    RIYA(
        displayName = "Riya",
        subtitle = "Fast Counter Mode",
        pitch = 1.12f,
        speechRate = 1.18f,
        preferMale = false
    ),
    KABIR(
        displayName = "Kabir",
        subtitle = "Deep & Clear",
        pitch = 0.78f,
        speechRate = 0.92f,
        preferMale = true
    )
}

/**
 * Discrete voice UI state.
 * High-frequency microphone RMS audio levels live in [VoiceSpeechController.rmsDbFlow]
 * so 25-30Hz audio callbacks NEVER recompose VyaparApp or full screens.
 */
@Immutable
data class SpeechState(
    val listening: Boolean = false,
    val transcribing: Boolean = false,
    val partialText: String = "",
    val errorMessage: String? = null,
    val readbackError: String? = null,
    val soundboxEnabled: Boolean = true,
    val speaking: Boolean = false,
    val activePersona: VoicePersona = VoicePersona.DIYA,
    val wakeWordEnabled: Boolean = false,
    val wakeWordStandby: Boolean = false,
    val wakeWordTriggeredAt: Long = 0L,
    val captureStartSeq: Long = 0L,
    val capturePauseSeq: Long = 0L,
    val captureFinishSeq: Long = 0L,
    val captureErrorSeq: Long = 0L
)

class VoiceSpeechController(private val appContext: Context) {

    private val _state = MutableStateFlow(SpeechState())
    val state: StateFlow<SpeechState> = _state.asStateFlow()

    // Dedicated high-frequency audio level stream observed ONLY by isolated GPU equalizer/halo Canvas leaves.
    private val _rmsDb = MutableStateFlow(0f)
    val rmsDbFlow: StateFlow<Float> = _rmsDb.asStateFlow()

    private var speechRecognizer: SpeechRecognizer? = null
    private var wakeRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var ttsReady = false
    private var onFinalTranscriptCallback: ((String) -> Unit)? = null
    private var onFallbackDialogCallback: (() -> Unit)? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val voiceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val shruti by lazy { ShrutiModelManager(appContext, voiceScope) }
    val offlineSpeechSetup get() = shruti.state
    private var offlineCapture: Job? = null
    private var offlineRecorder: BoundedPcmRecorder? = null

    fun prepareOfflineSpeech(allowDownload: Boolean = false) = shruti.prepare(allowDownload)

    // Background executor for heavy TTS voice-list Binder IPC so it never stalls the Main Thread
    private val ttsWorker = Executors.newSingleThreadExecutor()
    @Volatile
    private var cachedTtsVoices: List<Voice> = emptyList()

    // Monotonic session guards prevent stale Binder IPC callbacks from destroyed recognizers
    // from clobbering a new capture session with delayed ERROR_NO_MATCH events.
    private var activeCaptureSessionId: Long = 0L
    private var activeWakeSessionId: Long = 0L
    private var pendingStartRunnable: Runnable? = null
    private var lastNonBlankPartial: String = ""
    private var currentSessionHeardSpeech: Boolean = false
    private var currentSessionSubmitted: Boolean = false
    private var currentSessionPausedNotified: Boolean = false
    private var sessionStartElapsedMs: Long = 0L
    private var maxRmsInSession: Float = 0f
    private var lastRmsEmitMs: Long = 0L
    private var lastRmsValue: Float = 0f

    @Volatile
    private var pendingUtteranceId: String? = null
    @Volatile
    private var onSpeechCompleteCallback: (() -> Unit)? = null
    private var lastAppliedDialect: VoiceDialect? = null
    private var lastAppliedPersona: VoicePersona? = null

    // "Hey Vyapar" hands-free wake-word state
    private var isAppInForeground: Boolean = true
    private var wakeDialect: VoiceDialect = VoiceDialect.HINDI
    private var onWakeCommandCallback: ((String) -> Unit)? = null
    private var onWakeOnlyCallback: (() -> Unit)? = null
    private var wakeRestartRunnable: Runnable? = null
    private var wakePartialFireRunnable: Runnable? = null
    private var wakeWordAlreadyHandledInSession: Boolean = false

    private val wakeRegex = Regex(
        pattern = "(?i)(?:\\b(?:hey|he|hi|hello|ok|okay|namaste|namaskar|vanakkam)\\s+(?:vyapar\\s*flow|vyaparflow|vyapar|vyapaar|viapar|byapar|biapar|wyapar|vapor|vaper|vyaper|vyaapar|bypaar)\\b|हे\\s*(?:व्यापार|व्यापर)|ओके\\s*(?:व्यापार|व्यापर)|हाय\\s*(?:व्यापार|व्यापर))"
    )

    init {
        initTts()
    }

    private fun initTts() {
        try {
            textToSpeech = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    ttsReady = true
                    textToSpeech?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) = Unit

                        override fun onDone(utteranceId: String?) {
                            mainHandler.post { finishReadback(utteranceId, failed = false) }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            mainHandler.post { finishReadback(utteranceId, failed = true) }
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            mainHandler.post { finishReadback(utteranceId, failed = true) }
                        }
                    })

                    // Query the 400+ TTS voices asynchronously on a worker thread (never block UI thread!)
                    ttsWorker.execute {
                        try {
                            val voices = textToSpeech?.voices?.toList().orEmpty()
                            cachedTtsVoices = voices
                            mainHandler.post {
                                lastAppliedDialect = null
                                applyVoiceSettings(VoiceDialect.HINDI, _state.value.activePersona)
                            }
                        } catch (e: Exception) {
                            Log.w(TAG, "Background TTS voice discovery skipped: ${e.message}")
                        }
                    }
                } else {
                    Log.w(TAG, "TTS initialization failed with status=$status")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create TextToSpeech", e)
        }
    }

    private fun finishReadback(utteranceId: String?, failed: Boolean) {
        if (utteranceId == null || utteranceId != pendingUtteranceId) return
        val callback = onSpeechCompleteCallback
        pendingUtteranceId = null
        onSpeechCompleteCallback = null
        _state.value = _state.value.copy(speaking = false)
        if (failed) {
            _state.value = _state.value.copy(readbackError = "Soundbox could not play the readback.")
        }
        if (callback != null) {
            val sessionId = activeCaptureSessionId
            mainHandler.postDelayed({
                if (isAppInForeground && activeCaptureSessionId == sessionId && pendingUtteranceId == null) callback()
            }, 320L)
        } else {
            scheduleWakeStandbyIfEligible(delayMs = 550L)
        }
    }

    private fun applyVoiceSettings(dialect: VoiceDialect, persona: VoicePersona): Boolean {
        val tts = textToSpeech ?: return false
        if (lastAppliedDialect == dialect && lastAppliedPersona == persona) return true

        val locale = Locale.forLanguageTag(dialect.localeTag)
        val localeVoices = cachedTtsVoices
            .filter { voice ->
                voice.locale.language == locale.language && !voice.isNetworkConnectionRequired &&
                    !voice.features.orEmpty().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)
            }
            .sortedByDescending { it.locale.country == locale.country }
        val matched = localeVoices.getOrNull(persona.ordinal % localeVoices.size.coerceAtLeast(1))
            ?: return false
        if (tts.setVoice(matched) != TextToSpeech.SUCCESS) return false
        tts.setPitch(persona.pitch)
        tts.setSpeechRate(persona.speechRate)
        lastAppliedDialect = dialect
        lastAppliedPersona = persona
        return true
    }

    fun selectPersona(persona: VoicePersona) {
        _state.value = _state.value.copy(activePersona = persona)
    }

    fun previewPersona(persona: VoicePersona, dialect: VoiceDialect) {
        _state.value = _state.value.copy(activePersona = persona, soundboxEnabled = true)
        val sampleLine = when (dialect) {
            VoiceDialect.MARATHI -> "Namaskar! Mi ${persona.displayName}, tumchi VyaparFlow Soundbox madatnis. 1,450 rupaye UPI payment aale aahe."
            VoiceDialect.TAMIL -> "Vanakkam! Naan ${persona.displayName}, ungal VyaparFlow Soundbox. 1,450 roobai UPI payment vandhulladhu."
            VoiceDialect.ENGLISH_IN -> "Hello! I am ${persona.displayName}, your VyaparFlow Soundbox assistant. Received 1,450 rupees via UPI."
            VoiceDialect.HINDI -> "Namaste! Main hoon ${persona.displayName}, aapki VyaparFlow Soundbox. 1,450 rupaye UPI payment prapt hua."
        }
        speak(sampleLine, dialect, forceSpeak = true)
    }

    fun toggleSoundbox(enabled: Boolean) {
        _state.value = _state.value.copy(soundboxEnabled = enabled)
        if (!enabled) {
            stopSpeaking()
        }
    }

    fun stopSpeaking() {
        pendingUtteranceId = null
        onSpeechCompleteCallback = null
        try {
            textToSpeech?.stop()
        } catch (_: Exception) {
        } finally {
            _state.value = _state.value.copy(speaking = false)
            scheduleWakeStandbyIfEligible(delayMs = 450L)
        }
    }

    fun speak(
        text: String,
        dialect: VoiceDialect,
        forceSpeak: Boolean = false,
        onComplete: (() -> Unit)? = null
    ) {
        if (supplierAudioActive || !isAppInForeground || _state.value.listening || _state.value.transcribing) return
        if ((!_state.value.soundboxEnabled && !forceSpeak) || text.isBlank()) {
            if (onComplete != null) onComplete() else scheduleWakeStandbyIfEligible(delayMs = 450L)
            return
        }
        if (!ttsReady || !applyVoiceSettings(dialect, _state.value.activePersona)) {
            _state.value = _state.value.copy(
                readbackError = "Soundbox needs an installed offline ${dialect.displayName} voice in Android settings."
            )
            if (onComplete != null) onComplete() else scheduleWakeStandbyIfEligible(delayMs = 450L)
            return
        }
        pauseWakeStandbyInternal()
        val utteranceId = java.util.UUID.randomUUID().toString()
        pendingUtteranceId = utteranceId
        onSpeechCompleteCallback = onComplete
        _state.value = _state.value.copy(speaking = true, readbackError = null)
        val result = runCatching {
            textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        }.getOrNull()
        if (result != TextToSpeech.SUCCESS) finishReadback(utteranceId, failed = true)
    }

    // --- "HEY VYAPAR" HANDS-FREE WAKE-WORD ENGINE ---

    fun setWakeWordEnabled(
        enabled: Boolean,
        dialect: VoiceDialect,
        onWakeCommand: (String) -> Unit,
        onWakeOnly: () -> Unit
    ) {
        wakeDialect = dialect
        onWakeCommandCallback = onWakeCommand
        onWakeOnlyCallback = onWakeOnly

        if (!enabled) {
            _state.value = _state.value.copy(wakeWordEnabled = false, wakeWordStandby = false)
            pauseWakeStandbyInternal()
            return
        }

        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            _state.value = _state.value.copy(
                wakeWordEnabled = false,
                wakeWordStandby = false,
                errorMessage = "Speech recognition is unavailable on this device for 'Hey Vyapar'."
            )
            return
        }

        _state.value = _state.value.copy(wakeWordEnabled = true, errorMessage = null)
        scheduleWakeStandbyIfEligible(delayMs = 200L)
    }

    fun updateWakeWordDialect(dialect: VoiceDialect) {
        if (wakeDialect == dialect) return
        wakeDialect = dialect
        if (_state.value.wakeWordEnabled && _state.value.wakeWordStandby) {
            pauseWakeStandbyInternal()
            scheduleWakeStandbyIfEligible(delayMs = 300L)
        }
    }

    fun setAppForeground(inForeground: Boolean) {
        isAppInForeground = inForeground
        if (!inForeground) {
            pauseWakeStandbyInternal()
            stopListening(resumeWake = false)
            stopSpeaking()
        } else if (_state.value.wakeWordEnabled) {
            scheduleWakeStandbyIfEligible(delayMs = 450L)
        }
    }

    private var supplierAudioActive = false

    fun setSupplierAudioActive(active: Boolean) {
        supplierAudioActive = active
        if (active) {
            stopListening(resumeWake = false)
            stopSpeaking()
            pauseWakeStandbyInternal()
        } else {
            scheduleWakeStandbyIfEligible(450L)
        }
    }

    private fun scheduleWakeStandbyIfEligible(delayMs: Long) {
        wakeRestartRunnable?.let { mainHandler.removeCallbacks(it) }
        wakeRestartRunnable = null
        if (supplierAudioActive || !_state.value.wakeWordEnabled || !isAppInForeground || _state.value.listening ||
            _state.value.transcribing || _state.value.speaking
        ) {
            return
        }
        val r = Runnable {
            if (!supplierAudioActive && _state.value.wakeWordEnabled && isAppInForeground && !_state.value.listening &&
                !_state.value.transcribing && !_state.value.speaking
            ) {
                startWakeStandbyInternal()
            }
        }
        wakeRestartRunnable = r
        mainHandler.postDelayed(r, delayMs)
    }

    private fun pauseWakeStandbyInternal(): Boolean {
        activeWakeSessionId++
        wakeRestartRunnable?.let { mainHandler.removeCallbacks(it) }
        wakeRestartRunnable = null
        wakePartialFireRunnable?.let { mainHandler.removeCallbacks(it) }
        wakePartialFireRunnable = null
        val hadActiveWake = wakeRecognizer != null
        try {
            wakeRecognizer?.cancel()
            wakeRecognizer?.destroy()
        } catch (_: Exception) {
        } finally {
            wakeRecognizer = null
            if (_state.value.wakeWordStandby) {
                _state.value = _state.value.copy(wakeWordStandby = false)
            }
        }
        return hadActiveWake
    }

    private fun startWakeStandbyInternal() {
        pauseWakeStandbyInternal()
        if (supplierAudioActive || !_state.value.wakeWordEnabled || !isAppInForeground || _state.value.listening || _state.value.speaking) {
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) return

        val myWakeSession = ++activeWakeSessionId
        wakeWordAlreadyHandledInSession = false
        try {
            val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
            wakeRecognizer = recognizer
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    if (myWakeSession != activeWakeSessionId) return
                    _state.value = _state.value.copy(wakeWordStandby = true)
                }

                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit

                override fun onPartialResults(partialResults: Bundle?) {
                    if (myWakeSession != activeWakeSessionId || wakeWordAlreadyHandledInSession) return
                    val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (partial.isBlank()) return

                    val match = extractWakeMatch(partial) ?: return
                    wakePartialFireRunnable?.let { mainHandler.removeCallbacks(it) }
                    if (match.trailingCommand.isBlank()) {
                        val fire = Runnable {
                            if (myWakeSession == activeWakeSessionId && !wakeWordAlreadyHandledInSession) {
                                handleWakeTrigger(trailingCommand = "")
                            }
                        }
                        wakePartialFireRunnable = fire
                        mainHandler.postDelayed(fire, 750L)
                    }
                }

                override fun onResults(results: Bundle?) {
                    if (myWakeSession != activeWakeSessionId) return
                    wakePartialFireRunnable?.let { mainHandler.removeCallbacks(it) }
                    wakePartialFireRunnable = null
                    if (wakeWordAlreadyHandledInSession) return

                    val candidates = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                    val matched = candidates.firstNotNullOfOrNull { extractWakeMatch(it) }
                    if (matched != null) {
                        handleWakeTrigger(trailingCommand = matched.trailingCommand)
                    } else {
                        scheduleWakeStandbyIfEligible(delayMs = 550L)
                    }
                }

                override fun onError(error: Int) {
                    if (myWakeSession != activeWakeSessionId) return
                    wakePartialFireRunnable?.let { mainHandler.removeCallbacks(it) }
                    wakePartialFireRunnable = null
                    if (wakeWordAlreadyHandledInSession) return

                    when (error) {
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                            _state.value = _state.value.copy(
                                wakeWordEnabled = false,
                                wakeWordStandby = false,
                                errorMessage = "Microphone permission is required for 'Hey Vyapar'."
                            )
                        }
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY,
                        SpeechRecognizer.ERROR_AUDIO,
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> {
                            scheduleWakeStandbyIfEligible(delayMs = 1800L)
                        }
                        else -> {
                            scheduleWakeStandbyIfEligible(delayMs = 750L)
                        }
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            // Clean minimal RecognizerIntent (no EXTRA_SPEECH_INPUT_* Long extras that break Android 14-16 VAD!)
            val intent = buildCleanSpeechIntent(wakeDialect.localeTag)
            _state.value = _state.value.copy(wakeWordStandby = true)
            recognizer.startListening(intent)
        } catch (e: Exception) {
            Log.w(TAG, "Hey Vyapar standby recognizer restart failed: ${e.message}")
            _state.value = _state.value.copy(wakeWordStandby = false)
            scheduleWakeStandbyIfEligible(delayMs = 1800L)
        }
    }

    private data class WakeMatch(val trailingCommand: String)

    private fun extractWakeMatch(text: String): WakeMatch? {
        val m = wakeRegex.find(text.trim()) ?: return null
        val trailing = text.trim()
            .substring(m.range.last + 1)
            .trimStart(',', '.', ':', '-', ' ')
            .trim()
        return WakeMatch(trailingCommand = trailing)
    }

    private fun handleWakeTrigger(trailingCommand: String) {
        wakeWordAlreadyHandledInSession = true
        pauseWakeStandbyInternal()
        _state.value = _state.value.copy(
            wakeWordStandby = false,
            wakeWordTriggeredAt = System.currentTimeMillis(),
            partialText = if (trailingCommand.isNotBlank()) "Hey Vyapar • $trailingCommand" else "Hey Vyapar!"
        )
        if (trailingCommand.isNotBlank()) {
            onWakeCommandCallback?.invoke(trailingCommand)
            scheduleWakeStandbyIfEligible(delayMs = 1000L)
        } else {
            onWakeOnlyCallback?.invoke()
        }
    }

    // --- ACTIVE FULL COMMAND VOICE CAPTURE ---

    /**
     * Builds the canonical, maximally compatible Android SpeechRecognizer Intent.
     * Deliberately omits EXTRA_SPEECH_INPUT_* millisecond extras which are known to trigger
     * premature ERROR_NO_MATCH (code 7) on Android 14-16 Google Speech Services.
     */
    fun buildCleanSpeechIntent(localeTag: String?, prompt: String? = null): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
            if (!localeTag.isNullOrBlank()) {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            }
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            if (!prompt.isNullOrBlank()) {
                putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
            }
        }
    }

    fun startListening(
        dialect: VoiceDialect,
        onFallbackToSystemDialog: (() -> Unit)? = null,
        onFinalTranscript: (String) -> Unit
    ) {
        if (supplierAudioActive || !isAppInForeground || offlineCapture != null) return
        val useShruti = (dialect == VoiceDialect.HINDI || dialect == VoiceDialect.ENGLISH_IN) &&
            offlineSpeechSetup.value.ready
        if (!useShruti && !SpeechRecognizer.isRecognitionAvailable(appContext)) {
            if (onFallbackToSystemDialog != null) {
                onFallbackToSystemDialog()
            } else {
                _state.value = _state.value.copy(
                    listening = false,
                    errorMessage = "On-device speech recognition is unavailable here. Use the text bar or quick voice chips below."
                )
            }
            return
        }

        pendingStartRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingStartRunnable = null

        val hadWakeActive = pauseWakeStandbyInternal()
        val hadActiveRecognizer = speechRecognizer != null
        val wasSpeaking = _state.value.speaking

        val mySessionId = ++activeCaptureSessionId
        destroyActiveCaptureRecognizer()

        if (wasSpeaking) {
            pendingUtteranceId = null
            onSpeechCompleteCallback = null
            try {
                textToSpeech?.stop()
            } catch (_: Exception) {
            }
        }

        onFinalTranscriptCallback = onFinalTranscript
        onFallbackDialogCallback = onFallbackToSystemDialog
        lastNonBlankPartial = ""
        currentSessionHeardSpeech = false
        currentSessionSubmitted = false
        currentSessionPausedNotified = false
        maxRmsInSession = 0f
        resetRms()

        _state.value = _state.value.copy(
            listening = true,
            speaking = false,
            partialText = "",
            errorMessage = null,
            captureStartSeq = _state.value.captureStartSeq + 1L
        )

        val audioHandoffDelayMs = when {
            wasSpeaking -> 320L
            hadWakeActive || hadActiveRecognizer -> 180L
            else -> 0L
        }
        if (useShruti) {
            val recorder = BoundedPcmRecorder()
            offlineRecorder = recorder
            offlineCapture = voiceScope.launch {
                try {
                    if (audioHandoffDelayMs > 0L) kotlinx.coroutines.delay(audioHandoffDelayMs)
                    val pcm = withContext(Dispatchers.IO) { recorder.record { _rmsDb.value = it } }
                    resetRms()
                    _state.value = _state.value.copy(listening = false, transcribing = true)
                    val transcript = withContext(Dispatchers.Default) {
                        val language = if (dialect == VoiceDialect.ENGLISH_IN) "en" else null
                        shruti.engine.transcribePcm16(pcm, language = language, keywords = null).getOrThrow()
                    }
                    _state.value = _state.value.copy(transcribing = false)
                    deliverTranscript(mySessionId, transcript)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (mySessionId == activeCaptureSessionId) {
                        _state.value = _state.value.copy(
                            errorMessage = if (e is IllegalArgumentException && e.message?.startsWith("No speech detected.") == true) {
                                e.message
                            } else {
                                "Offline speech could not transcribe this recording. Try again or type your command."
                            },
                            captureErrorSeq = _state.value.captureErrorSeq + 1L
                        )
                    }
                } finally {
                    resetRms()
                    offlineRecorder = null
                    offlineCapture = null
                    if (mySessionId == activeCaptureSessionId) {
                        _state.value = _state.value.copy(listening = false, transcribing = false)
                        onFinalTranscriptCallback = null
                        onFallbackDialogCallback = null
                        scheduleWakeStandbyIfEligible(delayMs = 550L)
                    }
                }
            }
        } else if (audioHandoffDelayMs > 0L) {
            val startTask = Runnable {
                if (mySessionId == activeCaptureSessionId) {
                    launchRecognizerSession(
                        sessionId = mySessionId,
                        localeTag = dialect.localeTag,
                        attemptIndex = 0,
                        preferOnDevice = false
                    )
                }
            }
            pendingStartRunnable = startTask
            mainHandler.postDelayed(startTask, audioHandoffDelayMs)
        } else {
            launchRecognizerSession(
                sessionId = mySessionId,
                localeTag = dialect.localeTag,
                attemptIndex = 0,
                preferOnDevice = false
            )
        }
    }

    private fun launchRecognizerSession(
        sessionId: Long,
        localeTag: String?,
        attemptIndex: Int,
        preferOnDevice: Boolean
    ) {
        if (sessionId != activeCaptureSessionId) return
        try {
            destroyActiveCaptureRecognizer()
            sessionStartElapsedMs = System.currentTimeMillis()
            val recognizer = if (
                preferOnDevice &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext)
            ) {
                SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext)
            } else {
                SpeechRecognizer.createSpeechRecognizer(appContext)
            }
            speechRecognizer = recognizer

            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    if (sessionId != activeCaptureSessionId) return
                    _state.value = _state.value.copy(listening = true, errorMessage = null)
                }

                override fun onBeginningOfSpeech() {
                    if (sessionId != activeCaptureSessionId) return
                    currentSessionHeardSpeech = true
                    _state.value = _state.value.copy(listening = true, errorMessage = null)
                }

                override fun onRmsChanged(rmsdB: Float) {
                    if (sessionId != activeCaptureSessionId) return
                    val clamped = rmsdB.coerceIn(0f, 12f)
                    if (clamped > maxRmsInSession) {
                        maxRmsInSession = clamped
                    }
                    val now = System.currentTimeMillis()
                    if (now - lastRmsEmitMs >= 40L && abs(clamped - lastRmsValue) >= 0.35f) {
                        lastRmsEmitMs = now
                        lastRmsValue = clamped
                        _rmsDb.value = clamped
                    }
                }

                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    if (sessionId != activeCaptureSessionId || currentSessionSubmitted) return
                    resetRms()
                    // Tactile pause confirmation when speaker finishes talking and recognizer transitions to transcription
                    if (currentSessionHeardSpeech && !currentSessionPausedNotified) {
                        currentSessionPausedNotified = true
                        _state.value = _state.value.copy(
                            capturePauseSeq = _state.value.capturePauseSeq + 1L
                        )
                    }
                }

                override fun onError(error: Int) {
                    if (sessionId != activeCaptureSessionId || currentSessionSubmitted) return
                    resetRms()

                    val elapsedMs = System.currentTimeMillis() - sessionStartElapsedMs

                    // 1. Rescue any already-recognized partial speech before reporting any error!
                    val rescuedPartial = lastNonBlankPartial.trim()
                    if (rescuedPartial.length >= 2 &&
                        (error == SpeechRecognizer.ERROR_NO_MATCH ||
                            error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT ||
                            error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT)
                    ) {
                        Log.i(TAG, "Rescued partial transcript on speech error=$error")
                        deliverTranscript(sessionId, rescuedPartial)
                        return
                    }

                    // 2. Seamless automatic locale / recognizer fallback on immediate or first-attempt failure!
                    // On Android 14-16 devices/emulators where hi-IN/mr-IN/ta-IN pack is missing or fails
                    // with ERROR_NO_MATCH (7) / ERROR_LANGUAGE_NOT_SUPPORTED (12), falling back to default
                    // locale fixes recognition transparently without kicking the user out.
                    val isRecoverableSpeechFailure = error == SpeechRecognizer.ERROR_NO_MATCH ||
                        error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT ||
                        error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY ||
                        error == SpeechRecognizer.ERROR_CLIENT ||
                        error == SpeechRecognizer.ERROR_NETWORK ||
                        error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT ||
                        error == 12 || // ERROR_LANGUAGE_NOT_SUPPORTED (API 31+)
                        error == 13    // ERROR_LANGUAGE_UNAVAILABLE (API 31+)

                    if (isRecoverableSpeechFailure && attemptIndex == 0) {
                        val defaultTag = Locale.getDefault().toLanguageTag().ifBlank { "en-US" }
                        val nextLocale = if (!localeTag.isNullOrBlank() && !localeTag.equals(defaultTag, ignoreCase = true)) {
                            // Try system default locale (handles missing hi-IN / mr-IN / ta-IN pack cleanly)
                            null
                        } else {
                            // Already on system default locale; retry once cleanly without locale filter
                            null
                        }
                        val isNetworkFailure = error == SpeechRecognizer.ERROR_NETWORK ||
                            error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT
                        val tryOnDevice = !preferOnDevice &&
                            isNetworkFailure &&
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                            SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext)

                        Log.w(
                            TAG,
                            "Speech attempt 0 failed (code=$error, elapsed=${elapsedMs}ms, locale=$localeTag). " +
                                "Retrying cleanly with locale=${nextLocale ?: "SYSTEM_DEFAULT"}, onDevice=$tryOnDevice"
                        )
                        destroyActiveCaptureRecognizer()
                        val retryTask = Runnable {
                            if (sessionId == activeCaptureSessionId) {
                                launchRecognizerSession(
                                    sessionId = sessionId,
                                    localeTag = nextLocale,
                                    attemptIndex = 1,
                                    preferOnDevice = tryOnDevice
                                )
                            }
                        }
                        pendingStartRunnable = retryTask
                        mainHandler.postDelayed(retryTask, 200L)
                        return
                    }

                    // 3. If headless SpeechRecognizer failed on BOTH attempts without hearing audio
                    // (rapid failure or zero mic RMS signal on emulator/OEM), seamlessly escalate
                    // to Android's native Google Voice Input dialog Activity!
                    val fallbackDialog = onFallbackDialogCallback
                    val isHeadlessPipelineFailure = (
                        error == SpeechRecognizer.ERROR_NO_MATCH ||
                            error == SpeechRecognizer.ERROR_CLIENT ||
                            error == SpeechRecognizer.ERROR_AUDIO ||
                            error == 12 ||
                            error == 13
                        ) && (elapsedMs < 2600L || maxRmsInSession <= 0.1f)
                    if (isHeadlessPipelineFailure &&
                        !currentSessionHeardSpeech &&
                        fallbackDialog != null
                    ) {
                        Log.w(
                            TAG,
                            "Headless SpeechRecognizer failed twice (code=$error, elapsed=${elapsedMs}ms, maxRms=$maxRmsInSession); opening system voice dialog."
                        )
                        destroyActiveCaptureRecognizer()
                        onFallbackDialogCallback = null
                        _state.value = _state.value.copy(listening = false, errorMessage = null)
                        mainHandler.post { fallbackDialog() }
                        return
                    }

                    val message = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Microphone audio issue. Tap System Mic or retry."
                        SpeechRecognizer.ERROR_NO_MATCH -> "Could not catch that clearly. Speak again, try System Mic, or type below."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech heard. Tap the mic or say 'Hey Vyapar'."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Voice recognition network issue. Try System Mic or type below."
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Microphone was busy. Please tap again."
                        else -> "Voice capture unavailable right now. Try System Mic or type below."
                    }
                    Log.w(TAG, "SpeechRecognizer final error code=$error (elapsed=${elapsedMs}ms, maxRms=$maxRmsInSession)")
                    destroyActiveCaptureRecognizer()
                    _state.value = _state.value.copy(
                        listening = false,
                        errorMessage = message,
                        captureErrorSeq = _state.value.captureErrorSeq + 1L
                    )
                    scheduleWakeStandbyIfEligible(delayMs = 700L)
                }

                override fun onResults(results: Bundle?) {
                    if (sessionId != activeCaptureSessionId || currentSessionSubmitted) return
                    resetRms()
                    val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull { !it.isNullOrBlank() }
                        ?.trim()
                        .orEmpty()
                        .ifBlank { lastNonBlankPartial.trim() }

                    if (spoken.isNotBlank()) {
                        deliverTranscript(sessionId, spoken)
                    } else {
                        destroyActiveCaptureRecognizer()
                        _state.value = _state.value.copy(
                            listening = false,
                            errorMessage = "Could not catch that clearly. Speak again, try System Mic, or type below.",
                            captureErrorSeq = _state.value.captureErrorSeq + 1L
                        )
                        scheduleWakeStandbyIfEligible(delayMs = 600L)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    if (sessionId != activeCaptureSessionId || currentSessionSubmitted) return
                    val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull { !it.isNullOrBlank() }
                        ?.trim()
                        .orEmpty()
                    if (partial.isNotBlank()) {
                        lastNonBlankPartial = partial
                        currentSessionHeardSpeech = true
                        if (_state.value.partialText != partial) {
                            _state.value = _state.value.copy(partialText = partial, errorMessage = null)
                        }
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            val intent = buildCleanSpeechIntent(localeTag)
            recognizer.startListening(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start SpeechRecognizer", e)
            destroyActiveCaptureRecognizer()
            resetRms()
            _state.value = _state.value.copy(
                listening = false,
                errorMessage = "Could not start microphone: ${e.localizedMessage ?: "unknown error"}",
                captureErrorSeq = _state.value.captureErrorSeq + 1L
            )
            scheduleWakeStandbyIfEligible(delayMs = 700L)
        }
    }

    private fun deliverTranscript(sessionId: Long, transcript: String) {
        if (sessionId != activeCaptureSessionId || currentSessionSubmitted) return
        currentSessionSubmitted = true
        lastNonBlankPartial = ""
        onFallbackDialogCallback = null
        resetRms()
        destroyActiveCaptureRecognizer()
        _state.value = _state.value.copy(
            listening = false,
            partialText = transcript,
            errorMessage = null,
            captureFinishSeq = _state.value.captureFinishSeq + 1L
        )
        val callback = onFinalTranscriptCallback
        onFinalTranscriptCallback = null
        callback?.invoke(transcript)
    }

    fun stopListening(resumeWake: Boolean = true) {
        offlineRecorder?.let {
            if (resumeWake) {
                it.stopRequested = true
                return
            }
            offlineCapture?.cancel()
        }
        pendingStartRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingStartRunnable = null

        val wasListening = _state.value.listening
        val rescuedPartial = lastNonBlankPartial.trim()
        val shouldRescue = wasListening && !currentSessionSubmitted && rescuedPartial.length >= 2 && resumeWake
        if (shouldRescue) {
            deliverTranscript(activeCaptureSessionId, rescuedPartial)
            return
        }

        val emitPauseHaptic = wasListening && !currentSessionSubmitted && !currentSessionPausedNotified && resumeWake
        activeCaptureSessionId++
        lastNonBlankPartial = ""
        currentSessionSubmitted = false
        currentSessionPausedNotified = false
        onFinalTranscriptCallback = null
        onFallbackDialogCallback = null
        destroyActiveCaptureRecognizer()
        resetRms()
        _state.value = _state.value.copy(
            listening = false,
            transcribing = false,
            capturePauseSeq = if (emitPauseHaptic) _state.value.capturePauseSeq + 1L else _state.value.capturePauseSeq
        )
        if (resumeWake) {
            scheduleWakeStandbyIfEligible(delayMs = 550L)
        }
    }

    private fun destroyActiveCaptureRecognizer() {
        try {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        } finally {
            speechRecognizer = null
        }
    }

    private fun resetRms() {
        lastRmsValue = 0f
        if (_rmsDb.value != 0f) {
            _rmsDb.value = 0f
        }
    }

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }

    fun release() {
        isAppInForeground = false
        pendingStartRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingStartRunnable = null
        pauseWakeStandbyInternal()
        stopListening(resumeWake = false)
        voiceScope.cancel()
        stopSpeaking()
        try {
            textToSpeech?.shutdown()
        } catch (_: Exception) {
        } finally {
            textToSpeech = null
        }
        try {
            ttsWorker.shutdownNow()
        } catch (_: Exception) {
        }
    }
}
