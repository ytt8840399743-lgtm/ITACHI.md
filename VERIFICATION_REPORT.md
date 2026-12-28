# ITACHI Android — Phase 3 Verification Report

## Verification status

| Gate | Status | Evidence |
|---|---|---|
| Verified base commit | Pass | `f0ce01785a08b02f2c2ea9d9f5440a21cbacfe07` (`Commit Gradle wrapper and exported Room schema`), CI run `52315929124` succeeded: `testDebugUnitTest` and `assembleDebug`. |
| Branch isolation | Pass | Work is on `phase3/voice-intelligence-core`, created from `f0ce017`; `main` remains at `22baf45b03ba330f8b4e40722f848607f69fd7f3` and was not modified. |
| Phase 3 unit tests on branch commit | Pass | `./gradlew testDebugUnitTest --no-daemon --stacktrace` succeeded in run `52356424955` on `50f4907e1678321d66577eb92a8779166fb06a1d` ([workflow run](https://github.com/ytt8840399743-lgtm/ITACHI.md/actions/runs/52356424955)). |
| Phase 3 `assembleDebug` on branch commit | Pass | `./gradlew assembleDebug --no-daemon --stacktrace` succeeded in the same run `52356424955`. |
| Fresh `itachi-debug-apk` artifact | Pass | [`itachi-debug-apk`](https://api.github.com/repos/ytt8840399743-lgtm/ITACHI.md/actions/artifacts/18076645513/zip), 17,933,704 bytes, produced by run `52356424955` (distinct from the 17,903,202-byte base artifact `18057258907`). |
| Phase 2 physical device | Owner-tested | Owner reported installing and manually testing the Phase 2 APK; current interface works correctly. |
| Phase 3 physical device | Not tested by assistant | Microphone permission, Hindi/English/Hinglish recognition, TTS voice quality, and stop controls require owner testing on a phone. |

## Source review performed

- Native Kotlin + Jetpack Compose + Room + Keystore-backed `EncryptedSharedPreferences` architecture is retained, including the five navigation tabs and Sharingan visuals.
- `SpeechInputManager` checks `RECORD_AUDIO` before creating a recognizer, uses on-device recognition when available on API 31+, maps `SpeechRecognizer` errors to actionable messages, cancels stale sessions, and destroys the recognizer on disposal.
- `SpeechOutputManager` strips Markdown/URLs, chooses installed Hindi/English voices with a graceful fallback to the engine default, tracks utterance IDs to avoid stale callbacks, stops on demand, and shuts down with the UI.
- Chat composer requests microphone permission only after an owner tap and confirmation dialog. Text chat works when permission is denied. The mic button reflects `IDLE`/`LISTENING`/`PROCESSING`/`SPEAKING`/`ERROR`; stop controls are available while listening and speaking.
- Transcripts go through `ItachiViewModel.sendMessage()`; TTS is driven by one-shot `VoiceOutputEvent`s only for `speakResponse = true` requests. `ON_STOP` and disposal cancel speech; emergency stop cancels active voice and provider work. `CancellationException` is rethrown in `sendMessage()`.
- No recordings, transcripts, or audio are logged or saved by ITACHI. No paid speech API, subscription, background microphone, always-on wake word, screen capture, `AccessibilityService`, or floating overlay is present.

## Verification limits

- CI verifies compilation, JVM unit tests, and debug APK assembly; it does not exercise microphone permission dialogs, speech recognition, or device TTS voices.
- Live cloud provider calls and provider account billing were not tested; external billing cannot be inspected or locked by this app.
- Voice availability and Hindi/English voice quality depend on the Android speech services installed on the owner's device.
