package com.example.voice

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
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
import com.example.ai.LanguageMode
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "VoiceController"

class VoiceController(context: Context) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val speechScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var cloudSpeechJob: Job? = null
    private var cloudMediaPlayer: MediaPlayer? = null
    private var cloudAudioFile: File? = null
    private var ttsReady = false

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isWakeMode = MutableStateFlow(false)
    val isWakeMode: StateFlow<Boolean> = _isWakeMode.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _partialText = MutableStateFlow("")
    val partialText: StateFlow<String> = _partialText.asStateFlow()

    private val _voiceStatusError = MutableStateFlow<String?>(null)
    val voiceStatusError: StateFlow<String?> = _voiceStatusError.asStateFlow()

    private val _missingVoiceData = MutableStateFlow(false)
    val missingVoiceData: StateFlow<Boolean> = _missingVoiceData.asStateFlow()

    private val _missingSpeechService = MutableStateFlow(false)
    val missingSpeechService: StateFlow<Boolean> = _missingSpeechService.asStateFlow()

    private val _activeVoiceProfile = MutableStateFlow("Female Neural Voice")
    val activeVoiceProfile: StateFlow<String> = _activeVoiceProfile.asStateFlow()

    private var activeLanguageMode: LanguageMode = LanguageMode.AUTO
    private var speechRate: Float = 1.0f
    private var voicePitch: Float = 1.12f
    private var elevenLabsVoiceEnabled: Boolean = true
    private var continuousLoop: Boolean = true
    private var wakePhraseArmed: Boolean = false
    private var awaitingCommandAfterWake: Boolean = false
    private var liveConversationActive: Boolean = false
    private var silenceRetryCount: Int = 0
    private var pendingSpeechText: String? = null
    private var autoInstallerLaunchedOnce: Boolean = false

    private var onCommandCaptured: ((String) -> Unit)? = null
    private var onWakeTriggered: (() -> Unit)? = null
    private var onTtsFinished: (() -> Unit)? = null

    init {
        _missingSpeechService.value = !SpeechRecognizer.isRecognitionAvailable(appContext)
        initTts()
    }

    fun isTtsHealthy(): Boolean = tts != null && ttsReady

    fun reinitializeTts() {
        mainHandler.post {
            runCatching {
                tts?.stop()
                tts?.shutdown()
            }
            tts = null
            ttsReady = false
            _isSpeaking.value = false
            initTts()
        }
    }

    fun recoverStalledState() {
        mainHandler.post {
            _isSpeaking.value = false
            _isListening.value = false
            runCatching { speechRecognizer?.cancel() }
            runCatching { speechRecognizer?.destroy() }
            speechRecognizer = null
            if (!isTtsHealthy()) {
                initTts()
            }
        }
    }

    private fun initTts() {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
                tts?.setSpeechRate(speechRate)
                tts?.setPitch(voicePitch)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _isSpeaking.value = true
                    }

                    override fun onDone(utteranceId: String?) {
                        _isSpeaking.value = false
                        // Brief delay so speaker audio decays before microphone re-opens
                        mainHandler.postDelayed({ onTtsFinished?.invoke() }, 380L)
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _isSpeaking.value = false
                    }
                })
                val hiAvail = tts?.isLanguageAvailable(Locale("hi", "IN")) ?: TextToSpeech.LANG_MISSING_DATA
                val enInAvail = tts?.isLanguageAvailable(Locale("en", "IN")) ?: TextToSpeech.LANG_MISSING_DATA
                val enUsAvail = tts?.isLanguageAvailable(Locale.US) ?: TextToSpeech.LANG_MISSING_DATA
                _missingVoiceData.value = hiAvail == TextToSpeech.LANG_MISSING_DATA ||
                    (enInAvail == TextToSpeech.LANG_MISSING_DATA && enUsAvail == TextToSpeech.LANG_MISSING_DATA)

                applyBestFemaleVoice(Locale("en", "IN"))

                val queued = pendingSpeechText
                pendingSpeechText = null
                if (!queued.isNullOrBlank()) {
                    speak(queued)
                }
            } else {
                Log.e(TAG, "TextToSpeech initialization failed with status $status")
                _missingVoiceData.value = true
            }
        }
    }

    private fun applyBestFemaleVoice(targetLocale: Locale): Boolean {
        val engine = tts ?: return false
        val availableVoices = runCatching { engine.voices }.getOrNull().orEmpty()

        if (availableVoices.isEmpty()) {
            val availability = engine.isLanguageAvailable(targetLocale)
            engine.language = if (availability >= TextToSpeech.LANG_AVAILABLE) targetLocale else Locale.US
            engine.setPitch((voicePitch + 0.04f).coerceIn(1.04f, 1.32f))
            _activeVoiceProfile.value = "Female Pitch Calibrated"
            return availability >= TextToSpeech.LANG_AVAILABLE
        }

        val matchingLanguageVoices = availableVoices.filter { v ->
            v.locale.language.equals(targetLocale.language, ignoreCase = true)
        }.ifEmpty {
            availableVoices.filter { it.locale.language.equals("en", ignoreCase = true) }
        }.ifEmpty {
            availableVoices.toList()
        }

        var bestVoice: Voice? = null
        var bestScore = Int.MIN_VALUE

        matchingLanguageVoices.forEach { voice ->
            val score = scoreFemaleVoice(voice, targetLocale)
            if (score > bestScore) {
                bestScore = score
                bestVoice = voice
            }
        }

        val chosen = bestVoice
        if (chosen != null) {
            engine.voice = chosen
            val explicitFemale = bestScore >= 60
            // Keep natural female warmth; boost pitch slightly if device only exposes a neutral/generic voice
            val tunedPitch = if (explicitFemale) {
                voicePitch.coerceIn(0.98f, 1.28f)
            } else {
                (voicePitch + 0.06f).coerceIn(1.12f, 1.35f)
            }
            engine.setPitch(tunedPitch)
            val offlineTag = if (!chosen.isNetworkConnectionRequired) "Offline" else "Online"
            val localeTag = chosen.locale.toLanguageTag()
            _activeVoiceProfile.value = if (explicitFemale) {
                "Female Voice ($localeTag • $offlineTag)"
            } else {
                "Female Tuned ($localeTag • $offlineTag)"
            }
            return true
        }

        engine.language = Locale.US
        engine.setPitch((voicePitch + 0.05f).coerceIn(1.08f, 1.32f))
        _activeVoiceProfile.value = "Female Pitch Tuned"
        return false
    }

    private fun scoreFemaleVoice(voice: Voice, targetLocale: Locale): Int {
        val nameLower = voice.name.lowercase(Locale.ROOT)
        val featuresLower = runCatching { voice.features.joinToString(" ").lowercase(Locale.ROOT) }.getOrDefault("")
        val combined = "$nameLower $featuresLower"

        var score = 0

        val femaleMarkers = listOf(
            "female", "woman", "girl", "-f-", "_f_", "#female",
            // Known Indian & English female voice IDs (Google TTS, Samsung, Ivona, Microsoft)
            "hi-in-x-hie", "hi-in-x-cfn", "hi-in-x-hid-local", "hi-in-x-hia",
            "en-in-x-ena", "en-in-x-enc", "en-in-x-ene", "en-in-x-ahp",
            "en-us-x-sfg", "en-us-x-tpc", "en-us-x-iog", "en-us-x-iol",
            "en-gb-x-fis", "en-gb-x-gba", "en-gb-x-gbb", "en-gb-x-gbc",
            "sangeeta", "lekha", "veena", "heera", "kalpana", "priya", "neerja",
            "aditi", "raveena", "kajal", "swara", "ananya", "shruti",
            "samantha", "karen", "serena", "aria", "jenny", "zira", "eva", "natasha", "allison"
        )
        val maleMarkers = listOf(
            "male", "man", "boy", "-m-", "_m_", "#male",
            "hi-in-x-hib", "hi-in-x-hic", "en-in-x-end", "en-in-x-enb",
            "en-us-x-iom", "en-us-x-tpd", "en-us-x-iol-male", "en-gb-x-gbd",
            "rishi", "prabhat", "madhur", "neel", "arjun", "david", "mark", "guy", "daniel", "oliver"
        )

        // Check male first so "female" isn't confused with "male" substring
        val hasFemale = femaleMarkers.any { marker ->
            combined.contains(marker)
        }
        val hasMaleOnly = !hasFemale && maleMarkers.any { marker ->
            combined.contains(marker)
        }

        if (hasFemale) score += 100
        if (hasMaleOnly) score -= 180

        if (!voice.isNetworkConnectionRequired) score += 25
        if (voice.locale.language.equals(targetLocale.language, ignoreCase = true)) score += 20
        if (voice.locale.country.equals(targetLocale.country, ignoreCase = true)) score += 15
        if (voice.quality >= Voice.QUALITY_HIGH) score += 10

        return score
    }

    fun autoInstallMissingComponentsIfNeeded(context: Context) {
        if (autoInstallerLaunchedOnce) return
        val engine = tts
        val missingAllTts = if (engine != null && ttsReady) {
            val hi = engine.isLanguageAvailable(Locale("hi", "IN"))
            val en = engine.isLanguageAvailable(Locale.US)
            hi == TextToSpeech.LANG_MISSING_DATA && en == TextToSpeech.LANG_MISSING_DATA
        } else {
            false
        }
        if (missingAllTts) {
            autoInstallerLaunchedOnce = true
            launchTtsVoiceInstaller(context)
        }
    }

    fun launchTtsVoiceInstaller(context: Context) {
        val pm = context.packageManager
        val systemInstaller = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (systemInstaller.resolveActivity(pm) != null) {
            runCatching {
                context.startActivity(systemInstaller)
                return
            }
        }
        // Fallback: open Google Speech Recognition & Synthesis directly on Play Store
        openPlayStorePackage(context, "com.google.android.tts")
    }

    fun launchSpeechServiceInstaller(context: Context) {
        openPlayStorePackage(context, "com.google.android.tts")
    }

    private fun openPlayStorePackage(context: Context, packageName: String) {
        runCatching {
            val intent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }.onFailure {
            _voiceStatusError.value = "Voice pack installer is unavailable on this device."
        }
    }

    fun configure(
        languageMode: LanguageMode,
        speechRate: Float,
        voicePitch: Float,
        elevenLabsVoiceEnabled: Boolean,
        continuous: Boolean,
        onCommand: (String) -> Unit,
        onWake: () -> Unit,
        onDoneSpeaking: () -> Unit
    ) {
        this.activeLanguageMode = languageMode
        this.speechRate = speechRate
        this.voicePitch = voicePitch
        this.elevenLabsVoiceEnabled = elevenLabsVoiceEnabled
        this.continuousLoop = continuous
        this.onCommandCaptured = onCommand
        this.onWakeTriggered = onWake
        this.onTtsFinished = onDoneSpeaking
        if (ttsReady) {
            tts?.setSpeechRate(speechRate)
            tts?.setPitch(voicePitch)
        }
    }

    fun startActiveCommandListening(keepLiveConversation: Boolean = true) {
        mainHandler.post {
            stopSpeakingInternal()
            wakePhraseArmed = false
            awaitingCommandAfterWake = true
            liveConversationActive = keepLiveConversation
            silenceRetryCount = 0
            _isWakeMode.value = false
            beginRecognizerSession()
        }
    }

    fun armWakeWordListening() {
        mainHandler.post {
            if (_isSpeaking.value) return@post
            awaitingCommandAfterWake = false
            liveConversationActive = false
            wakePhraseArmed = true
            silenceRetryCount = 0
            _isWakeMode.value = true
            beginRecognizerSession()
        }
    }

    fun stopAllListening() {
        mainHandler.post {
            wakePhraseArmed = false
            awaitingCommandAfterWake = false
            liveConversationActive = false
            silenceRetryCount = 0
            _isWakeMode.value = false
            _isListening.value = false
            _rmsLevel.value = 0f
            _partialText.value = ""
            runCatching {
                speechRecognizer?.cancel()
                speechRecognizer?.destroy()
            }
            speechRecognizer = null
        }
    }

    fun speak(text: String) {
        val cleanText = text
            .replace(Regex("[*#`_]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleanText.isEmpty()) return
        if (!ttsReady && !elevenLabsVoiceEnabled) {
            pendingSpeechText = cleanText
            return
        }

        mainHandler.post {
            stopSpeakingInternal()
            if (_isListening.value) {
                runCatching { speechRecognizer?.cancel() }
                _isListening.value = false
            }

            if (elevenLabsVoiceEnabled) {
                speakWithElevenLabs(cleanText)
                return@post
            }
            speakWithAndroidTts(cleanText)
        }
    }

    private fun speakWithAndroidTts(cleanText: String) {
        if (!ttsReady) {
            pendingSpeechText = cleanText
            return
        }
        val hasDevanagari = cleanText.any { it in '\u0900'..'\u097F' }
        val targetLocale = when {
            hasDevanagari || activeLanguageMode == LanguageMode.HINDI -> Locale("hi", "IN")
            else -> Locale("en", "IN")
        }

        applyBestFemaleVoice(targetLocale)
        tts?.setSpeechRate(speechRate)
        val utteranceId = UUID.randomUUID().toString()
        _isSpeaking.value = true
        tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    private fun speakWithElevenLabs(cleanText: String) {
        _isSpeaking.value = true
        cloudSpeechJob = speechScope.launch {
            try {
                val response = FirebaseFunctions.getInstance("us-central1")
                    .getHttpsCallable("speakWithElevenLabs")
                    .call(
                        mapOf(
                            "text" to cleanText,
                            "speed" to speechRate.coerceIn(0.7f, 1.2f)
                        )
                    )
                    .await()
                val encodedAudio = (response.data as? Map<*, *>)?.get("audioContent") as? String
                    ?: error("Voice service returned no audio.")
                val audioBytes = android.util.Base64.decode(encodedAudio, android.util.Base64.DEFAULT)
                check(audioBytes.isNotEmpty()) { "Voice service returned empty audio." }
                val audioFile = withContext(Dispatchers.IO) {
                    File.createTempFile("maim-voice-", ".mp3", appContext.cacheDir).apply {
                        writeBytes(audioBytes)
                    }
                }
                cloudAudioFile = audioFile
                if (!isActive) {
                    audioFile.delete()
                    return@launch
                }

                val player = MediaPlayer()
                cloudMediaPlayer = player
                player.setDataSource(audioFile.absolutePath)
                player.setOnPreparedListener { prepared ->
                    _voiceStatusError.value = null
                    _activeVoiceProfile.value = "ElevenLabs Voice (Online)"
                    _isSpeaking.value = true
                    prepared.start()
                }
                player.setOnCompletionListener {
                    if (cloudMediaPlayer === it) {
                        cloudMediaPlayer = null
                        cloudAudioFile?.delete()
                        cloudAudioFile = null
                        it.release()
                        _isSpeaking.value = false
                        mainHandler.postDelayed({ onTtsFinished?.invoke() }, 380L)
                    }
                }
                player.setOnErrorListener { failedPlayer, _, _ ->
                    if (cloudMediaPlayer === failedPlayer) {
                        cloudMediaPlayer = null
                        cloudAudioFile?.delete()
                        cloudAudioFile = null
                        failedPlayer.release()
                        _voiceStatusError.value =
                            "ElevenLabs playback failed; using the device's offline voice."
                        speakWithAndroidTts(cleanText)
                    }
                    true
                }
                player.prepareAsync()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "ElevenLabs speech failed; falling back to Android TTS.", e)
                cloudAudioFile?.delete()
                cloudAudioFile = null
                cloudMediaPlayer?.release()
                cloudMediaPlayer = null
                _voiceStatusError.value =
                    "ElevenLabs voice unavailable; using the device's offline voice."
                speakWithAndroidTts(cleanText)
            }
        }
    }

    fun interruptSpeakingAndListen() {
        mainHandler.post {
            stopSpeakingInternal()
            startActiveCommandListening()
        }
    }

    fun stopSpeakingOnly() {
        mainHandler.post {
            stopSpeakingInternal()
        }
    }

    private fun stopSpeakingInternal() {
        cloudSpeechJob?.cancel()
        cloudSpeechJob = null
        cloudMediaPlayer?.let { player ->
            runCatching { player.stop() }
            player.release()
        }
        cloudMediaPlayer = null
        cloudAudioFile?.delete()
        cloudAudioFile = null
        runCatching { tts?.stop() }
        _isSpeaking.value = false
    }

    private fun beginRecognizerSession() {
        val available = SpeechRecognizer.isRecognitionAvailable(appContext)
        _missingSpeechService.value = !available
        if (!available) {
            _voiceStatusError.value = "Speech recognition engine missing. Tap Install Voice/Speech Pack."
            _isListening.value = false
            _isWakeMode.value = false
            return
        }
        _voiceStatusError.value = null

        runCatching {
            speechRecognizer?.destroy()
        }

        val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
        speechRecognizer = recognizer

        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _isListening.value = true
                _partialText.value = ""
            }

            override fun onBeginningOfSpeech() {}

            override fun onRmsChanged(rmsdB: Float) {
                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                _rmsLevel.value = normalized
            }

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                _isListening.value = false
                _rmsLevel.value = 0f
            }

            override fun onError(error: Int) {
                _isListening.value = false
                _rmsLevel.value = 0f

                val recoverable = error == SpeechRecognizer.ERROR_NO_MATCH ||
                    error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT ||
                    error == SpeechRecognizer.ERROR_CLIENT

                if (wakePhraseArmed && recoverable) {
                    mainHandler.postDelayed({
                        if (wakePhraseArmed && !_isSpeaking.value) {
                            beginRecognizerSession()
                        }
                    }, 350L)
                    return
                }

                if (liveConversationActive && continuousLoop && recoverable && silenceRetryCount < 4) {
                    silenceRetryCount++
                    mainHandler.postDelayed({
                        if (liveConversationActive && !_isSpeaking.value) {
                            beginRecognizerSession()
                        }
                    }, 420L)
                    return
                }

                if (!recoverable) {
                    _voiceStatusError.value = mapSpeechError(error)
                }
                awaitingCommandAfterWake = false
                if (liveConversationActive && recoverable) {
                    liveConversationActive = false
                    wakePhraseArmed = true
                    _isWakeMode.value = true
                    mainHandler.postDelayed({
                        if (wakePhraseArmed && !_isSpeaking.value) beginRecognizerSession()
                    }, 500L)
                }
            }

            override fun onResults(results: Bundle?) {
                _isListening.value = false
                _rmsLevel.value = 0f
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val transcript = matches?.firstOrNull()?.trim().orEmpty()
                _partialText.value = ""

                if (transcript.isEmpty()) {
                    if (wakePhraseArmed) {
                        mainHandler.postDelayed({
                            if (wakePhraseArmed && !_isSpeaking.value) beginRecognizerSession()
                        }, 300L)
                    } else if (liveConversationActive && continuousLoop && silenceRetryCount < 4) {
                        silenceRetryCount++
                        mainHandler.postDelayed({
                            if (liveConversationActive && !_isSpeaking.value) beginRecognizerSession()
                        }, 350L)
                    }
                    return
                }

                silenceRetryCount = 0
                handleTranscript(transcript)
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (partial.isNotEmpty()) {
                    _partialText.value = partial
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val langTag = when (activeLanguageMode) {
            LanguageMode.HINDI -> "hi-IN"
            LanguageMode.ENGLISH, LanguageMode.HINGLISH -> "en-IN"
            LanguageMode.AUTO -> "en-IN"
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }

        runCatching {
            recognizer.startListening(intent)
        }.onFailure { e ->
            Log.e(TAG, "Failed to start SpeechRecognizer", e)
            _voiceStatusError.value = e.localizedMessage ?: "Failed to start microphone listener."
        }
    }

    private fun handleTranscript(transcript: String) {
        if (wakePhraseArmed && !awaitingCommandAfterWake) {
            val wakeMatch = extractAfterWakePhrase(transcript)
            if (wakeMatch == null) {
                mainHandler.postDelayed({
                    if (wakePhraseArmed && !_isSpeaking.value) {
                        beginRecognizerSession()
                    }
                }, 250L)
                return
            }

            if (wakeMatch.isBlank()) {
                awaitingCommandAfterWake = true
                _isWakeMode.value = false
                onWakeTriggered?.invoke()
                mainHandler.postDelayed({
                    beginRecognizerSession()
                }, 700L)
                return
            } else {
                awaitingCommandAfterWake = false
                onCommandCaptured?.invoke(wakeMatch)
                return
            }
        }

        awaitingCommandAfterWake = false
        onCommandCaptured?.invoke(transcript)
    }

    private fun extractAfterWakePhrase(input: String): String? {
        val wakePatterns = listOf(
            "hey jarvis",
            "ok jarvis",
            "hi jarvis",
            "jarvis",
            "हे जार्विस",
            "जार्विस"
        )
        val lower = input.lowercase(Locale.ROOT)
        for (pattern in wakePatterns) {
            val idx = lower.indexOf(pattern)
            if (idx >= 0) {
                return input.substring(idx + pattern.length)
                    .trimStart(',', '.', ' ', ':', '-')
                    .trim()
            }
        }
        return null
    }

    private fun mapSpeechError(error: Int): String = when (error) {
        SpeechRecognizer.ERROR_AUDIO -> "Microphone audio recording error."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
            "Offline voice model missing — tap Install Voice Pack for offline speech."
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer is busy; try again."
        else -> "Voice capture encountered error code $error."
    }

    fun release() {
        stopAllListening()
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }
}
