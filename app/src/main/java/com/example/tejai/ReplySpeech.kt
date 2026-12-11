package com.example.tejai

import android.content.Context
import android.media.AudioAttributes
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

internal class ReplySpeech(context: Context) {
    private val context = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private var engine: TextToSpeech? = null
    private var ready = false
    private var failed = false
    private var sequence = 0
    private var finalUtteranceId: String? = null
    private var pendingText: String? = null

    var activeMessageId by mutableStateOf<Long?>(null)
        private set

    fun connect() {
        engine = TextToSpeech(context) { status ->
            main.post {
                val tts = engine ?: return@post
                ready = status == TextToSpeech.SUCCESS
                failed = !ready
                if (ready) {
                    tts.setAudioAttributes(
                        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
                    )
                    tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String) = Unit

                        override fun onDone(utteranceId: String) {
                            main.post { if (utteranceId == finalUtteranceId) stop() }
                        }

                        @Deprecated("Called by some Android speech engines.")
                        override fun onError(utteranceId: String) {
                            main.post {
                                if (utteranceId.startsWith("reply-$sequence-")) {
                                    stop()
                                    reportUnavailable()
                                }
                            }
                        }
                    })
                    startQueuedSpeech()
                } else if (activeMessageId != null) {
                    stop()
                    reportUnavailable()
                }
            }
        }
    }

    fun speak(message: ChatMessage) {
        val text = spokenReplyText(message.text).trim()
        if (text.isEmpty()) return
        if (failed) {
            reportUnavailable()
            return
        }
        stop()
        activeMessageId = message.id
        pendingText = text
        if (ready) startQueuedSpeech()
    }

    fun stop() {
        sequence++
        finalUtteranceId = null
        pendingText = null
        activeMessageId = null
        if (ready) engine?.stop()
    }

    fun close() {
        stop()
        engine?.shutdown()
        engine = null
        main.removeCallbacksAndMessages(null)
    }

    private fun startQueuedSpeech() {
        val text = pendingText ?: return
        pendingText = null
        val tts = engine ?: return
        val max = TextToSpeech.getMaxSpeechInputLength()
        val sections = splitSpeech(text, max)
        finalUtteranceId = "reply-$sequence-${sections.lastIndex}"
        for ((index, section) in sections.withIndex()) {
            val queue = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            if (tts.speak(section, queue, null, "reply-$sequence-$index") == TextToSpeech.ERROR) {
                stop()
                reportUnavailable()
                break
            }
        }
    }

    private fun reportUnavailable() {
        Toast.makeText(context, "Android couldn't read this reply aloud.", Toast.LENGTH_SHORT).show()
    }
}

private fun splitSpeech(text: String, limit: Int): List<String> = buildList {
    var start = 0
    while (start < text.length) {
        var end = (start + limit).coerceAtMost(text.length)
        if (end < text.length) {
            val boundary = (end - 1 downTo start + limit / 2).firstOrNull { text[it].isWhitespace() }
            if (boundary != null) end = boundary + 1
            else if (text[end - 1].isHighSurrogate() && text[end].isLowSurrogate()) end--
        }
        val part = text.substring(start, end).trim()
        if (part.isNotEmpty()) add(part)
        start = end
    }
}
