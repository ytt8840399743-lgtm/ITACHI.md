# ITACHI Android — Roadmap

| Phase | Name | Status |
|---|---|---|
| 0 | Research, source audit, Android architecture | Completed; project documentation is in the repository. |
| 1 | Functional AI brain, provider routing, memory | Implemented; Android CI has passed on the current `main` history. Live provider calls and physical-device behavior are not verified by CI. |
| 2 | Android interface and optical animations | Completed on `main` at `22baf45` with verified CI, and stabilized on base commit `f0ce017` with verified CI (`52315929124`). |
| 3 | Voice intelligence | Implemented on `phase3/voice-intelligence-core` and verified by CI run `52356424955`: foreground tap-to-speak `SpeechRecognizer`, runtime microphone permission, and assistant-reply `TextToSpeech`. No always-on wake word or paid real-time API. Physical-device verification remains with the owner. |
| 4 | Screen understanding and computer use | Not started; requires explicit Android system permissions and a separate safety review. The floating overlay belongs here, not in Phase 2 or Phase 3. |
| 5 | Memory and integrations | Planned. |
| 6 | Proactive and autonomous intelligence | Planned. |
| 7 | Cloud and mobile continuity | Planned; no paid backend. |
| 8 | Testing, optimization, and final APK | Planned after feature phases. |

## Phase 2 exit evidence

Phase 2 is verified by passing `testDebugUnitTest` and `assembleDebug` in GitHub Actions on commit `f0ce01785a08b02f2c2ea9d9f5440a21cbacfe07` (run `52315929124`), with a fresh `itachi-debug-apk` artifact. Live provider calls and physical-device checks are outside CI.

## Phase 3 scope and boundaries

- Tap-to-speak Android `SpeechRecognizer`, runtime `RECORD_AUDIO`, Hindi/English/Hinglish via the existing `VoiceLanguage` setting, transcript sent through `ItachiViewModel.sendMessage()`, and `TextToSpeech` for voice-initiated assistant replies only.
- Five explicit voice phases (`IDLE`, `LISTENING`, `PROCESSING`, `SPEAKING`, `ERROR`), stop-listening and stop-speaking controls, lifecycle cleanup, emergency-stop cancellation, and no duplicate speech on recompose or message reload.
- Text chat and all Phase 2 features work without microphone permission. No paid API, subscription, key, logged recordings, background microphone, always-on wake word, screen capture, `AccessibilityService`, or floating overlay.
- Voice quality, installed Hindi/English voices, and microphone behavior require owner verification on a physical Android device; see [VERIFICATION_REPORT.md](VERIFICATION_REPORT.md).
