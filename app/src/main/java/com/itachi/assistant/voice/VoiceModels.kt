package com.itachi.assistant.voice

import com.itachi.assistant.core.model.VoiceLanguage
import java.util.Locale

enum class VoicePhase {
    IDLE,
    LISTENING,
    PROCESSING,
    SPEAKING,
    ERROR
}

data class VoiceUiState(
    val phase: VoicePhase = VoicePhase.IDLE,
    val message: String? = null
)

sealed interface VoiceSignal {
    data object Listening : VoiceSignal
    data object Processing : VoiceSignal
    data object Speaking : VoiceSignal
    data object Completed : VoiceSignal
    data object Stopped : VoiceSignal
    data class Error(val message: String) : VoiceSignal
}

sealed interface VoiceOutputEvent {
    data class Speak(val text: String) : VoiceOutputEvent
    data object RequestFinished : VoiceOutputEvent
}

/** Pure state transitions shared by Android speech callbacks and unit tests. */
object VoiceStateMachine {
    fun reduce(current: VoiceUiState, signal: VoiceSignal): VoiceUiState = when (signal) {
        VoiceSignal.Listening -> VoiceUiState(VoicePhase.LISTENING)
        VoiceSignal.Processing -> VoiceUiState(VoicePhase.PROCESSING)
        VoiceSignal.Speaking -> VoiceUiState(VoicePhase.SPEAKING)
        VoiceSignal.Completed, VoiceSignal.Stopped -> VoiceUiState(VoicePhase.IDLE)
        is VoiceSignal.Error -> VoiceUiState(VoicePhase.ERROR, signal.message)
    }
}

object VoiceLanguagePolicy {
    fun recognitionTag(language: VoiceLanguage): String = language.bcp47

    /** Hinglish uses the installed English (India) recognizer, which commonly accepts romanized Hindi. */
    fun textToSpeechCandidates(language: VoiceLanguage, deviceDefaultTag: String = Locale.getDefault().toLanguageTag()): List<String> {
        val preferred = when (language) {
            VoiceLanguage.HI_IN -> listOf("hi-IN", "en-IN")
            VoiceLanguage.EN_IN, VoiceLanguage.HINGLISH -> listOf("en-IN")
        }
        return (preferred + deviceDefaultTag).filter(String::isNotBlank).distinct()
    }
}

enum class RecognitionFailure {
    AUDIO,
    PERMISSION,
    NETWORK,
    NO_MATCH,
    BUSY,
    SERVICE,
    LANGUAGE,
    UNKNOWN
}

object RecognitionErrorMessages {
    fun messageFor(failure: RecognitionFailure): String = when (failure) {
        RecognitionFailure.AUDIO -> "The microphone could not capture audio. Check the microphone and try again."
        RecognitionFailure.PERMISSION -> "Microphone permission is needed to use voice input. Text chat still works."
        RecognitionFailure.NETWORK -> "The Android speech service could not connect. Check its availability and try again."
        RecognitionFailure.NO_MATCH -> "I didn't catch that. Try speaking again."
        RecognitionFailure.BUSY -> "The Android speech service is busy. Please try again shortly."
        RecognitionFailure.SERVICE -> "Speech recognition is unavailable right now. Text chat is still available."
        RecognitionFailure.LANGUAGE -> "That language is not available in the installed speech service."
        RecognitionFailure.UNKNOWN -> "Voice input failed. Please try again or use text chat."
    }
}

object SpeechTextSanitizer {
    private val markdownLink = Regex("\\[([^\\]]+)]\\([^)]*\\)")
    private val heading = Regex("(?m)^\\s{0,3}#{1,6}\\s*")
    private val listMarker = Regex("(?m)^\\s*[-+]\\s+")
    private val whitespace = Regex("\\s+")
    private val url = Regex("https?://\\S+", RegexOption.IGNORE_CASE)

    fun clean(text: String): String = text
        .replace(markdownLink, "$1")
        .replace(url, "")
        .replace(heading, "")
        .replace(listMarker, "")
        .replace(Regex("[*_~`]+"), "")
        .replace(whitespace, " ")
        .trim()
}
