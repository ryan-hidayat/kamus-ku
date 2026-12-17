package com.example.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.R
import com.example.domain.model.WordLanguage
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

class PronunciationPlayer(context: Context) : TextToSpeech.OnInitListener {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = TextToSpeech(appContext, this)
    private var isInitialized = false

    private val _activeSpeechId = MutableStateFlow<String?>(null)
    val activeSpeechId: StateFlow<String?> = _activeSpeechId.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    override fun onInit(status: Int) {
        isInitialized = (status == TextToSpeech.SUCCESS)
        if (isInitialized) {
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _activeSpeechId.value = utteranceId
                }

                override fun onDone(utteranceId: String?) {
                    if (_activeSpeechId.value == utteranceId) {
                        _activeSpeechId.value = null
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    if (_activeSpeechId.value == utteranceId) {
                        _activeSpeechId.value = null
                    }
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    if (_activeSpeechId.value == utteranceId) {
                        _activeSpeechId.value = null
                    }
                }
            })
        }
    }

    fun speak(speechId: String, text: String, language: WordLanguage) {
        val engine = tts
        if (!isInitialized || engine == null) {
            _messages.tryEmit(appContext.getString(R.string.tts_unavailable))
            return
        }

        if (_activeSpeechId.value == speechId) {
            engine.stop()
            _activeSpeechId.value = null
            return
        }

        val targetLocale = when (language) {
            WordLanguage.INDONESIAN -> Locale.forLanguageTag("id-ID")
            WordLanguage.ENGLISH -> Locale.US
        }

        val langAvailability = engine.isLanguageAvailable(targetLocale)
        if (langAvailability == TextToSpeech.LANG_MISSING_DATA ||
            langAvailability == TextToSpeech.LANG_NOT_SUPPORTED
        ) {
            if (language == WordLanguage.INDONESIAN) {
                val fallback = engine.isLanguageAvailable(Locale.forLanguageTag("id"))
                if (fallback < TextToSpeech.LANG_AVAILABLE) {
                    _messages.tryEmit(appContext.getString(R.string.tts_unavailable))
                    return
                }
            } else {
                _messages.tryEmit(appContext.getString(R.string.tts_unavailable))
                return
            }
        }

        engine.language = targetLocale
        engine.setSpeechRate(0.92f)
        val utteranceId = speechId.ifEmpty { UUID.randomUUID().toString() }
        _activeSpeechId.value = utteranceId
        val result = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        if (result == TextToSpeech.ERROR) {
            _activeSpeechId.value = null
            _messages.tryEmit(appContext.getString(R.string.tts_unavailable))
        }
    }

    fun stop() {
        tts?.stop()
        _activeSpeechId.value = null
    }

    fun release() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        isInitialized = false
        _activeSpeechId.value = null
    }
}
