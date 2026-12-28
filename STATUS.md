# ITACHI Android — Status

- **Updated:** 2026-12-28
- **Work branch:** `phase3/voice-intelligence-core` (based on verified `f0ce01785a08b02f2c2ea9d9f5440a21cbacfe07`; `main` untouched)
- **Phase 2 status:** Completed and verified on `main` (`22baf45`) and on the Phase 3 base commit (`f0ce017`, CI run `52315929124`).
- **Phase 3 status:** Implemented on `phase3/voice-intelligence-core` at `50f4907`; `testDebugUnitTest`, `assembleDebug`, and a fresh `itachi-debug-apk` passed in CI run `52356424955`. See [VERIFICATION_REPORT.md](VERIFICATION_REPORT.md).
- **Physical-device verification:** Phase 2 UI was manually installed and tested by the owner; Phase 3 microphone/TTS behavior on a physical phone has not been performed by the assistant.
- **Spending:** No paid service, speech API, subscription, or model fallback is configured by the app. External account billing cannot be inspected or locked by ITACHI.

## Phase 3 voice implementation

- Added `app/src/main/java/com/itachi/assistant/voice/`: `VoiceModels` (phase state machine, language policy, recognition error messages, Markdown/URL stripping), `SpeechInputManager` (`SpeechRecognizer` with `RECORD_AUDIO` check, per-error handling, cancel/destroy), and `SpeechOutputManager` (`TextToSpeech` with Hindi/English voice selection, utterance completion, stop, and shutdown).
- Added `RECORD_AUDIO` plus speech-service `<queries>` to `AndroidManifest.xml`, and `androidx.lifecycle.runtime.compose` for lifecycle-aware cleanup.
- Added a Sharingan-styled microphone button to the Chat composer with an owner-confirmation dialog before requesting microphone permission. It toggles to stop while listening; a stop control appears while speaking. A voice status row shows `LISTENING`, `PROCESSING`, `SPEAKING`, and `ERROR` states.
- Recognized text is sent through `ItachiViewModel.sendMessage(transcript, speakResponse = true)`. Text chat continues to call `sendMessage(text)` with `speakResponse = false`, so replies are spoken only for voice-initiated requests. `VoiceOutputEvent` delivery is one-shot, preventing duplicate speech on recompose or message reload.
- Speech input stops on `ON_STOP` and is released when Chat is disposed; emergency stop cancels listening and speaking; `CancellationException` is rethrown in `ItachiViewModel.sendMessage()`.
- Added `VoiceModelsTest.kt` covering language tags, all phase transitions, error recovery, speech sanitization, failure messages, and output events.

## Existing application functionality

Native Kotlin/Compose app with five tabs, Sharingan visual state, Room storage for chat/memories/tasks/audit, Keystore-backed encrypted provider key store, Guardian, emergency stop/resume, local commands, strict provider model allowlists, and provider fallback to the offline engine. No screen capture, `AccessibilityService`, or floating overlay is included in Phase 3.

## Known limits

- Hindi/English recognition and voice output depend on the speech services and voices installed on the device; some devices require network availability for recognition.
- The app discloses that Android's speech service may process audio using its network service and never saves recordings or transcripts to logs.
- Physical-device microphone permission, recognition, and TTS behavior require owner testing with the CI APK.
