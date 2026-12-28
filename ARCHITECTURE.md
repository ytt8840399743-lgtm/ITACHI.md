# ITACHI Android — Architecture

## Stack

- Kotlin 2.1, Android Gradle Plugin 8.7.3, Gradle 8.10.2, JDK 17
- Native Android UI: Jetpack Compose and Material 3
- Android `minSdk 26`, `compileSdk/targetSdk 35`
- Room 2.6.1 for memory, tasks, chat, and audit
- `EncryptedSharedPreferences` with Android Keystore-backed key encryption
- OkHttp 4.12 and kotlinx.serialization for provider calls
- Kotlin coroutines for background request execution and cancellation

## Source layout

```text
com.itachi.assistant/
├── ai/provider/       Gemini, OpenAI-compatible Groq/OpenRouter, offline fallback
├── ai/router/         ordered provider selection, cooldowns, cancellation propagation
├── core/commands/     deterministic offline command parsing
├── core/guardian/     stop state, paid-action denial, approval policy
├── core/model/        provider, task, memory, and assistant state models
├── data/db/           Room entities, database, and DAOs
├── data/repo/         persistence and audit operations
├── data/security/     Android Keystore-backed provider key storage
├── ui/                Compose screens, Sharingan component, and view model
└── voice/             tap-to-speak SpeechRecognizer, TextToSpeech, and voice state policy
```

Voice is scoped to the visible Chat composition: `SpeechInputManager` and `SpeechOutputManager` are created with `remember`, cancel/stop on `ON_STOP`, and are released on composition disposal. Recognition results and TTS events flow through a pure `VoiceStateMachine` into `IDLE`, `LISTENING`, `PROCESSING`, `SPEAKING`, and `ERROR` phases. Assistant replies are spoken only for voice-initiated requests via one-shot `VoiceOutputEvent`s, so recomposition and message-list reloads do not replay speech. There is no screen-capture, accessibility-service, overlay, or cloud-sync module in the current source.

## Provider routing

The router attempts configured providers in this order: Gemini, Groq, OpenRouter Free Models Router, then offline. A remote route is skipped unless it is enabled, has a stored key, and the owner has checked the free-tier attestation. The attestation cannot verify external billing. Provider implementations enforce exact model IDs and fixed HTTPS endpoints. Errors do not include raw response bodies. HTTP 429, 5xx, and network failures receive a bounded cooldown; cancellation propagates and does not trigger fallback.

## Persistence and schema safety

`ItachiDatabase` is Room schema version 1. Schema export is enabled through KSP. No destructive fallback is configured. A future schema version must add a compatible Room migration before it can be shipped; an unknown migration is expected to fail without deleting the database.

## Current verification boundary

`main` at `22baf45` and the Phase 2/Phase 3 base commit `f0ce017` have successful GitHub Actions unit-test and debug-build runs. Changes on `phase3/voice-intelligence-core` require their own workflow run and APK artifact; see [VERIFICATION_REPORT.md](VERIFICATION_REPORT.md). The repository now contains a genuine Gradle-generated wrapper, and CI still verifies it before running `testDebugUnitTest` and `assembleDebug`. No physical-device validation of voice input or TTS is claimed by automated CI.
