package com.itachi.assistant.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import com.itachi.assistant.core.model.VoiceLanguage

/** Tap-triggered speech input. All SpeechRecognizer calls are made on the main thread. */
class SpeechInputManager(
    context: Context,
    private val onSignal: (VoiceSignal) -> Unit,
    private val onResult: (String) -> Unit
) {
    private val appContext = context.applicationContext
    private var recognizer: SpeechRecognizer? = null
    private var active = false
    private var released = false

    fun start(language: VoiceLanguage) {
        if (released || active) return
        // Cancel any stale session before starting a fresh tap-to-speak request.
        cancel()
        if (ContextCompat.checkSelfPermission(appContext, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            onSignal(VoiceSignal.Error(RecognitionErrorMessages.messageFor(RecognitionFailure.PERMISSION)))
            return
        }
        try {
            if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
                onSignal(VoiceSignal.Error(RecognitionErrorMessages.messageFor(RecognitionFailure.SERVICE)))
                return
            }
            val speechRecognizer = recognizer ?: createRecognizer().also { recognizer = it }
            active = true
            onSignal(VoiceSignal.Listening)
            speechRecognizer.startListening(
                Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, VoiceLanguagePolicy.recognitionTag(language))
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, VoiceLanguagePolicy.recognitionTag(language))
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                    putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                }
            )
        } catch (_: SecurityException) {
            active = false
            onSignal(VoiceSignal.Error(RecognitionErrorMessages.messageFor(RecognitionFailure.PERMISSION)))
        } catch (_: IllegalStateException) {
            active = false
            onSignal(VoiceSignal.Error(RecognitionErrorMessages.messageFor(RecognitionFailure.BUSY)))
        } catch (_: RuntimeException) {
            active = false
            onSignal(VoiceSignal.Error(RecognitionErrorMessages.messageFor(RecognitionFailure.SERVICE)))
        }
    }

    fun cancel() {
        val wasActive = active
        active = false
        if (wasActive) {
            try {
                recognizer?.cancel()
            } catch (_: RuntimeException) {
                // The service may have disconnected while cancellation was requested.
            }
            onSignal(VoiceSignal.Stopped)
        }
    }

    fun release() {
        if (released) return
        released = true
        active = false
        val current = recognizer
        recognizer = null
        try {
            current?.cancel()
        } catch (_: RuntimeException) {
            // Continue destroying even if the recognition service disappeared.
        }
        try {
            current?.destroy()
        } catch (_: RuntimeException) {
            // The recognizer reference has still been released locally.
        }
    }

    private fun createRecognizer(): SpeechRecognizer {
        val created = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext)
        ) {
            SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext)
        } else {
            SpeechRecognizer.createSpeechRecognizer(appContext)
        }
        created.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                if (active) onSignal(VoiceSignal.Listening)
            }

            override fun onBeginningOfSpeech() {
                if (active) onSignal(VoiceSignal.Listening)
            }

            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                if (active) onSignal(VoiceSignal.Processing)
            }

            override fun onError(error: Int) {
                if (!active) return
                active = false
                onSignal(VoiceSignal.Error(RecognitionErrorMessages.messageFor(failureFor(error))))
            }

            override fun onResults(results: Bundle?) {
                if (!active) return
                active = false
                val transcript = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()?.trim().orEmpty()
                if (transcript.isBlank()) {
                    onSignal(VoiceSignal.Error(RecognitionErrorMessages.messageFor(RecognitionFailure.NO_MATCH)))
                } else {
                    onSignal(VoiceSignal.Processing)
                    onResult(transcript)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })
        return created
    }

    private fun failureFor(error: Int): RecognitionFailure = when (error) {
        SpeechRecognizer.ERROR_AUDIO -> RecognitionFailure.AUDIO
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> RecognitionFailure.PERMISSION
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> RecognitionFailure.NETWORK
        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> RecognitionFailure.NO_MATCH
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> RecognitionFailure.BUSY
        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED, SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> RecognitionFailure.LANGUAGE
        SpeechRecognizer.ERROR_SERVER, SpeechRecognizer.ERROR_SERVER_DISCONNECTED -> RecognitionFailure.SERVICE
        else -> RecognitionFailure.UNKNOWN
    }
}
