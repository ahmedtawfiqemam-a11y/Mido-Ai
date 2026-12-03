package com.mido.ai.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

class TtsManager(context: Context) {

    private var tts: TextToSpeech? = null
    private var isReady = false

    private val _speakingMessageId = MutableStateFlow<Long?>(null)
    val speakingMessageId: StateFlow<Long?> = _speakingMessageId.asStateFlow()

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            isReady = status == TextToSpeech.SUCCESS
            if (isReady) {
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        _speakingMessageId.value = null
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _speakingMessageId.value = null
                    }
                })
            }
        }
    }

    fun speakOrToggle(messageId: Long, rawText: String) {
        if (_speakingMessageId.value == messageId) {
            stop()
            return
        }
        if (!isReady) return

        val cleaned = cleanMarkdownForSpeech(rawText)
        if (cleaned.isBlank()) return

        val hasArabic = cleaned.any { it in '\u0600'..'\u06FF' }
        val locale = if (hasArabic) Locale("ar") else Locale.US
        val langResult = tts?.setLanguage(locale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts?.language = Locale.getDefault()
        }

        _speakingMessageId.value = messageId
        tts?.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, "msg_$messageId")
    }

    fun stop() {
        _speakingMessageId.value = null
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
    }

    fun release() {
        stop()
        try {
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
    }

    private fun cleanMarkdownForSpeech(text: String): String {
        return text
            .replace(Regex("```[\\s\\S]*?```"), " كود برمجي ")
            .replace(Regex("[`*_#>]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(3800)
    }
}
