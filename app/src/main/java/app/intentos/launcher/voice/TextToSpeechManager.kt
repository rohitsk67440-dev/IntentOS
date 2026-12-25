package app.intentos.launcher.voice

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import java.util.UUID

data class DeviceVoiceOption(
    val name: String,
    val displayLabel: String,
    val languageCode: String,
    val isNetworkRequired: Boolean
)

class TextToSpeechManager(
    context: Context,
    private val onInitialized: (Boolean, List<DeviceVoiceOption>) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var isReady = false
    private var activeUtteranceId: String? = null
    private var onSpeechDoneCallback: (() -> Unit)? = null
    private var onSpeechErrorCallback: ((String) -> Unit)? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            isReady = status == TextToSpeech.SUCCESS
            if (isReady) {
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}

                    override fun onDone(utteranceId: String?) {
                        if (utteranceId == activeUtteranceId) {
                            mainHandler.post {
                                val cb = onSpeechDoneCallback
                                onSpeechDoneCallback = null
                                onSpeechErrorCallback = null
                                cb?.invoke()
                            }
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        if (utteranceId == activeUtteranceId) {
                            mainHandler.post {
                                val cb = onSpeechErrorCallback
                                onSpeechDoneCallback = null
                                onSpeechErrorCallback = null
                                cb?.invoke("Text-to-speech playback failed.")
                            }
                        }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        if (utteranceId == activeUtteranceId) {
                            mainHandler.post {
                                val cb = onSpeechErrorCallback
                                onSpeechDoneCallback = null
                                onSpeechErrorCallback = null
                                cb?.invoke("Text-to-speech error ($errorCode).")
                            }
                        }
                    }
                })
            }
            val voices = if (isReady) loadSupportedVoices() else emptyList()
            mainHandler.post {
                onInitialized(isReady, voices)
            }
        }
    }

    fun speak(
        text: String,
        language: VoiceLanguage,
        selectedVoiceName: String?,
        onDone: () -> Unit,
        onError: (String) -> Unit
    ) {
        val engine = tts
        if (!isReady || engine == null) {
            onError("Text-to-speech engine is not ready yet.")
            return
        }

        val utteranceId = UUID.randomUUID().toString()
        activeUtteranceId = utteranceId
        onSpeechDoneCallback = onDone
        onSpeechErrorCallback = onError

        val chosenVoice: Voice? = if (!selectedVoiceName.isNullOrBlank()) {
            runCatching { engine.voices?.firstOrNull { it.name == selectedVoiceName } }.getOrNull()
        } else {
            null
        }

        if (chosenVoice != null) {
            engine.voice = chosenVoice
        } else {
            val result = engine.setLanguage(language.locale)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.setLanguage(VoiceLanguage.ENGLISH.locale)
            }
        }

        val speakResult = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        if (speakResult == TextToSpeech.ERROR) {
            activeUtteranceId = null
            onSpeechDoneCallback = null
            onSpeechErrorCallback = null
            onError("Unable to speak response.")
        }
    }

    fun stop() {
        activeUtteranceId = null
        onSpeechDoneCallback = null
        onSpeechErrorCallback = null
        runCatching { tts?.stop() }
    }

    fun shutdown() {
        stop()
        runCatching { tts?.shutdown() }
        tts = null
        isReady = false
    }

    private fun loadSupportedVoices(): List<DeviceVoiceOption> {
        val engine = tts ?: return emptyList()
        val voices = runCatching { engine.voices }.getOrNull() ?: return emptyList()
        val supportedLangs = setOf("en", "hi", "bn")

        return voices
            .asSequence()
            .filter { it.locale != null && it.locale.language in supportedLangs }
            .sortedWith(compareBy<Voice> { it.locale.language }.thenBy { it.isNetworkConnectionRequired }.thenBy { it.name })
            .map { voice ->
                val langName = voice.locale.displayLanguage.ifBlank { voice.locale.language }
                val country = voice.locale.country.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""
                val mode = if (voice.isNetworkConnectionRequired) "Online" else "Offline"
                val shortId = voice.name.takeLast(8)
                DeviceVoiceOption(
                    name = voice.name,
                    displayLabel = "$langName$country • $mode • $shortId",
                    languageCode = voice.locale.language,
                    isNetworkRequired = voice.isNetworkConnectionRequired
                )
            }
            .distinctBy { it.name }
            .toList()
    }
}
