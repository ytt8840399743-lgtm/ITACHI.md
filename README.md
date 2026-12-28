# ITACHI Android

ITACHI is a native Android personal assistant built with Kotlin, Jetpack Compose, Room, Android Keystore-backed encrypted preferences, OkHttp, and a modular provider router. It keeps the existing five-tab Sharingan-inspired interface: Chat, Memory, Tasks, Settings, and Audit.

## Current scope

The app includes offline command handling, persistent chat/memory/tasks/audit storage, Guardian safety checks, an emergency stop, and opt-in Gemini, Groq, and OpenRouter provider routes with an offline fallback. Remote providers are disabled by default. Provider model IDs are restricted in the request layer; invalid and unreviewed IDs are rejected.

The app cannot inspect or control an external provider account's tier, billing, credits, or pricing changes. The Settings attestation is an owner confirmation, not a billing lock or guarantee of INR 0 charges. Keep external billing disabled and verify provider account settings yourself. No paid-model fallback or automatic upgrade is implemented. The offline command engine does not use a remote service.

Phase 3 adds optional, user-initiated Android speech input and output using the built-in `SpeechRecognizer` and `TextToSpeech` APIs. Tapping the microphone in Chat requests `RECORD_AUDIO` only after the owner confirms a dialog, starts a single listening session, sends the recognized transcript through the normal `ItachiViewModel.sendMessage()` pipeline, and speaks assistant replies generated for that voice request. The microphone button doubles as a stop control while listening, and a stop control interrupts speech output. Hindi, English (India), and Hinglish follow the existing Settings language preference; available voices depend on the speech services installed on the device. Audio is handled by Android's speech service, may be processed by its network service, and is not saved by ITACHI. Text chat works without microphone permission. There is no always-on wake word, background microphone capture, paid speech API, screen capture, or accessibility phone control.

## Build and test

Requirements: JDK 17, Android SDK platform 35 and build tools 35.0.0. The GitHub Actions workflow installs these dependencies, accepts Android SDK licenses, runs unit tests, builds a debug APK, and uploads it. The workflow can generate a Gradle 8.10.2 wrapper when it is absent; the generated wrapper is uploaded so it can be committed and used directly.

Once the wrapper is present, run:

```sh
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

The APK output is `app/build/outputs/apk/debug/app-debug.apk`.

## Download the CI APK

Open the repository's [Android CI Build workflow](https://github.com/ytt8840399743-lgtm/ITACHI.md/actions/workflows/android-build.yml), select a successful run for the desired branch and commit, and download the `itachi-debug-apk` artifact. The artifact is a debug build and must be installed through Android's package installer.

## Project structure

- `app/src/main/java/com/itachi/assistant/ai/` — providers and routing
- `app/src/main/java/com/itachi/assistant/core/` — domain models, commands, and Guardian
- `app/src/main/java/com/itachi/assistant/data/` — Room persistence and encrypted key store
- `app/src/main/java/com/itachi/assistant/ui/` — Compose screens and view model
- `app/src/test/` — JVM unit tests
- `.github/workflows/android-build.yml` — self-contained Android CI build

See [ARCHITECTURE.md](ARCHITECTURE.md), [SECURITY.md](SECURITY.md), [INTEGRATIONS.md](INTEGRATIONS.md), [ROADMAP.md](ROADMAP.md), and [VERIFICATION_REPORT.md](VERIFICATION_REPORT.md) for implementation detail and verification status.
