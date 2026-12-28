package com.itachi.assistant

import com.itachi.assistant.core.model.VoiceLanguage
import com.itachi.assistant.voice.RecognitionErrorMessages
import com.itachi.assistant.voice.RecognitionFailure
import com.itachi.assistant.voice.SpeechTextSanitizer
import com.itachi.assistant.voice.VoicePhase
import com.itachi.assistant.voice.VoiceSignal
import com.itachi.assistant.voice.VoiceStateMachine
import com.itachi.assistant.voice.VoiceUiState
import com.itachi.assistant.voice.VoiceOutputEvent
import com.itachi.assistant.voice.VoiceLanguagePolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceModelsTest {
    @Test
    fun languageSelectionUsesExistingSettingsForRecognitionAndSpeech() {
        assertEquals("en-IN", VoiceLanguagePolicy.recognitionTag(VoiceLanguage.EN_IN))
        assertEquals("hi-IN", VoiceLanguagePolicy.recognitionTag(VoiceLanguage.HI_IN))
        assertEquals("en-IN", VoiceLanguagePolicy.recognitionTag(VoiceLanguage.HINGLISH))
        assertEquals(listOf("hi-IN", "en-IN", "mr-IN"), VoiceLanguagePolicy.textToSpeechCandidates(VoiceLanguage.HI_IN, "mr-IN"))
        assertEquals(listOf("en-IN"), VoiceLanguagePolicy.textToSpeechCandidates(VoiceLanguage.HINGLISH, "en-IN"))
    }

    @Test
    fun speechTransitionsCoverListeningProcessingSpeakingCompletionAndStop() {
        val listening = VoiceStateMachine.reduce(VoiceUiState(), VoiceSignal.Listening)
        assertEquals(VoicePhase.LISTENING, listening.phase)
        val processing = VoiceStateMachine.reduce(listening, VoiceSignal.Processing)
        assertEquals(VoicePhase.PROCESSING, processing.phase)
        val speaking = VoiceStateMachine.reduce(processing, VoiceSignal.Speaking)
        assertEquals(VoicePhase.SPEAKING, speaking.phase)
        assertEquals(VoicePhase.IDLE, VoiceStateMachine.reduce(speaking, VoiceSignal.Completed).phase)
        assertEquals(VoicePhase.IDLE, VoiceStateMachine.reduce(speaking, VoiceSignal.Stopped).phase)
    }

    @Test
    fun errorsAreVisibleAndRecoverOnTheNextListeningSession() {
        val failed = VoiceStateMachine.reduce(
            VoiceUiState(VoicePhase.LISTENING),
            VoiceSignal.Error(RecognitionErrorMessages.messageFor(RecognitionFailure.NO_MATCH))
        )
        assertEquals(VoicePhase.ERROR, failed.phase)
        assertTrue(failed.message.orEmpty().contains("didn't catch"))
        assertEquals(VoicePhase.LISTENING, VoiceStateMachine.reduce(failed, VoiceSignal.Listening).phase)
        assertTrue(RecognitionErrorMessages.messageFor(RecognitionFailure.PERMISSION).contains("Text chat still works"))
        assertTrue(RecognitionErrorMessages.messageFor(RecognitionFailure.NETWORK).contains("speech service"))
    }

    @Test
    fun speechSanitizerRemovesMarkdownAndUrlsWithoutRemovingReadableText() {
        val clean = SpeechTextSanitizer.clean("## **Hello** [owner](https://example.com)\n- `remember this`")
        assertEquals("Hello owner remember this", clean)
        assertEquals("", SpeechTextSanitizer.clean("***  "))
    }

    @Test
    fun everyRecognitionFailureHasAnActionableMessage() {
        RecognitionFailure.entries.forEach { failure ->
            assertTrue(RecognitionErrorMessages.messageFor(failure).isNotBlank())
        }
    }

    @Test
    fun voiceOutputEventsCarryAssistantReplyAndRequestCompletion() {
        val speak = VoiceOutputEvent.Speak("Hello owner")
        assertEquals("Hello owner", speak.text)
        assertEquals(VoiceOutputEvent.RequestFinished, VoiceOutputEvent.RequestFinished)
    }
}
