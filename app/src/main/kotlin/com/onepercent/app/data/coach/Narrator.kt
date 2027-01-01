package com.onepercent.app.data.coach

import com.baniantree.lang.tr
import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

/**
 * Reads coaching lessons aloud with the phone's built-in text-to-speech engine (offline on
 * most devices, no audio files shipped, nothing sent anywhere by the app). One instance per
 * screen; call [shutdown] when the screen goes away.
 */
class Narrator(context: Context) {
    enum class Status { LOADING, READY, SPEAKING, UNAVAILABLE }

    private val _status = MutableStateFlow(Status.LOADING)
    val status: StateFlow<Status> = _status
    /** Index of the paragraph being read, or -1. */
    private val _paragraph = MutableStateFlow(-1)
    val paragraph: StateFlow<Int> = _paragraph

    private var parts: List<String> = emptyList()
    private var rate = 1f
    /** No voice for the app language on this phone: the English text is read instead. */
    private var english = false

    private val tts: TextToSpeech = TextToSpeech(context.applicationContext) { code ->
        if (code != TextToSpeech.SUCCESS) { _status.value = Status.UNAVAILABLE; return@TextToSpeech }
        val lang = engine().setLanguage(Locale.getDefault()).let { r ->
            if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) { english = true; engine().setLanguage(Locale.US) } else r
        }
        _status.value = if (lang == TextToSpeech.LANG_MISSING_DATA || lang == TextToSpeech.LANG_NOT_SUPPORTED) Status.UNAVAILABLE else Status.READY
    }

    private fun engine() = tts

    init {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) { id?.toIntOrNull()?.let { _paragraph.value = it }; _status.value = Status.SPEAKING }
            override fun onDone(id: String?) {
                if (id?.toIntOrNull() == parts.lastIndex) { _paragraph.value = -1; _status.value = Status.READY }
            }
            @Deprecated("Deprecated in Java")
            override fun onError(id: String?) { _paragraph.value = -1; _status.value = Status.READY }
            override fun onStop(id: String?, interrupted: Boolean) { _paragraph.value = -1; if (_status.value == Status.SPEAKING) _status.value = Status.READY }
        })
    }

    fun setRate(r: Float) { rate = r; tts.setSpeechRate(r) }

    /** Reads [paragraphs] from [from] onwards, replacing anything already playing. */
    fun speak(paragraphs: List<String>, from: Int = 0) {
        if (_status.value == Status.UNAVAILABLE || _status.value == Status.LOADING) return
        parts = paragraphs
        tts.setSpeechRate(rate)
        paragraphs.forEachIndexed { i, text ->
            if (i >= from) tts.speak(if (english) text else tr(text), if (i == from) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD, null, i.toString())
        }
    }

    fun stop() {
        tts.stop()
        _paragraph.value = -1
        if (_status.value == Status.SPEAKING) _status.value = Status.READY
    }

    fun shutdown() {
        runCatching { tts.stop(); tts.shutdown() }
    }
}
