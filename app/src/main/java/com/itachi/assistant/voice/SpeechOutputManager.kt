package com.itachi.assistant.voice

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.itachi.assistant.core.model.VoiceLanguage
import java.util.Locale
import java.util.UUID

/** Text-to-speech wrapper scoped to the visible Chat composition. */
class SpeechOutputManager(
    context: Context,
    private val onSignal: (VoiceSignal) -> Unit
) {
    private data class PendingSpeech(val text: String, val language: VoiceLanguage)

    private val appContext = context.applicationContext
    private var engine: TextToSpeech? = null
    private var initialized = false
    private var initializationFailed = false
    private var released = false
    private var pending: PendingSpeech? = null
    private var activeUtteranceId: String? = null

    init {
        try {
            engine = TextToSpeech(appContext) { status ->
                if (released) return@TextToSpeech
                val tts = engine ?: return@TextToSpeech
                if (status != TextToSpeech.SUCCESS) {
                    initializationFailed = true
                    pending = null
                    onSignal(VoiceSignal.Error("Text-to-speech is unavailable on this device."))
                    return@TextToSpeech
                }
                initialized = true
                tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        if (!released && utteranceId != null && utteranceId == activeUtteranceId) {
                            onSignal(VoiceSignal.Speaking)
                        }
                    }

                    override fun onDone(utteranceId: String?) {
                        if (!released && utteranceId != null && utteranceId == activeUtteranceId) {
                            activeUtteranceId = null
                            onSignal(VoiceSignal.Completed)
                        }
                    }

                    @Deprecated("Deprecated in Android API")
                    override fun onError(utteranceId: String?) = failUtterance(utteranceId)

                    override fun onError(utteranceId: String?, errorCode: Int) = failUtterance(utteranceId)

                    override fun onStop(utteranceId: String?, interrupted: Boolean) {
                        if (!released && utteranceId != null && utteranceId == activeUtteranceId) {
                            activeUtteranceId = null
                            onSignal(VoiceSignal.Completed)
                        }
                    }
                })
                pending?.also {
                    pending = null
                    speakNow(it)
                }
            }
        } catch (_: RuntimeException) {
            initializationFailed = true
            onSignal(VoiceSignal.Error("Text-to-speech is unavailable on this device."))
        }
    }

    /** Returns true when a non-empty reply is accepted or queued while TTS initializes. */
    fun speak(text: String, language: VoiceLanguage): Boolean {
        if (released) return false
        if (activeUtteranceId != null || pending != null) {
            stop()
        }
        val cleaned = SpeechTextSanitizer.clean(text)
        if (cleaned.isBlank()) return false
        val request = PendingSpeech(cleaned, language)
        if (initializationFailed) {
            onSignal(VoiceSignal.Error("Text-to-speech is unavailable on this device."))
            return false
        }
        if (!initialized) {
            pending = request
            return true
        }
        return speakNow(request)
    }

    fun stop() {
        val hadPendingSpeech = pending != null
        pending = null
        val hadActiveUtterance = activeUtteranceId != null
        activeUtteranceId = null
        try {
            engine?.stop()
        } catch (_: RuntimeException) {
            // TTS may already have disconnected.
        }
        if (hadActiveUtterance || hadPendingSpeech) onSignal(VoiceSignal.Stopped)
    }

    fun shutdown() {
        if (released) return
        released = true
        pending = null
        activeUtteranceId = null
        try {
            engine?.stop()
            engine?.shutdown()
        } catch (_: RuntimeException) {
            // Release the reference even when the engine service is gone.
        } finally {
            engine = null
        }
    }

    private fun speakNow(request: PendingSpeech): Boolean {
        val tts = engine ?: return false
        applyLanguage(tts, request.language)
        val id = UUID.randomUUID().toString()
        activeUtteranceId = id
        val result = try {
            tts.speak(request.text, TextToSpeech.QUEUE_FLUSH, Bundle(), id)
        } catch (_: RuntimeException) {
            TextToSpeech.ERROR
        }
        if (result == TextToSpeech.ERROR) {
            activeUtteranceId = null
            onSignal(VoiceSignal.Error("Text-to-speech could not speak this reply."))
            return false
        }
        return true
    }

    private fun applyLanguage(tts: TextToSpeech, language: VoiceLanguage) {
        val candidates = VoiceLanguagePolicy.textToSpeechCandidates(language)
        for (tag in candidates) {
            val result = try {
                tts.setLanguage(Locale.forLanguageTag(tag))
            } catch (_: RuntimeException) {
                TextToSpeech.LANG_NOT_SUPPORTED
            }
            if (result >= TextToSpeech.LANG_AVAILABLE) return
        }
        // Keep the engine's default voice if no requested or device-default locale is installed.
    }

    private fun failUtterance(utteranceId: String?) {
        if (!released && utteranceId != null && utteranceId == activeUtteranceId) {
            activeUtteranceId = null
            onSignal(VoiceSignal.Error("Text-to-speech could not finish this reply."))
        }
    }
}
