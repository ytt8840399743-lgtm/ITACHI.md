# ITACHI Android — Phase 2 Verification Report

## Current status

The Phase 2 stabilization source changes on `phase3/voice-intelligence` are not yet verified by the branch workflow. This file will be updated with the final workflow run after tests and APK build complete.

| Gate | Status | Evidence |
|---|---|---|
| Latest remote `main` inspected | Pass | `main` and the local work branch were both at `22baf45b03ba330f8b4e40722f848607f69fd7f3` during this pass. |
| Branch isolation | Pass | Work is on local `phase3/voice-intelligence`; no direct-main push has been made. |
| Unit tests on current changes | Pending | No local Gradle/JDK/Android SDK is available; branch GitHub Actions has not yet run. |
| `assembleDebug` on current changes | Pending | Branch GitHub Actions has not yet run. |
| APK artifact for current changes | Pending | No branch artifact exists yet. |
| Physical Android device | Not tested | No device test was performed. |

## Source review performed

- Room remains schema version 1, exports its schema, and no longer has a destructive migration fallback.
- Gemini, Groq, and OpenRouter requests use exact model allowlists. OpenRouter accepts `openrouter/free` only.
- Gemini authentication is in `x-goog-api-key`; OpenAI-compatible authentication is in the Bearer header. Provider URLs are pinned and redirects are disabled.
- Provider HTTP response bodies are excluded from displayed and audited errors.
- HTTP failures, network failures, cooldown recovery, fallback, and cancellation have unit-test coverage added or expanded in source. Results remain pending CI.
- The workflow now provisions JDK 17, Android command-line tools, Android API 35/build tools 35.0.0, SDK licenses, and Gradle 8.10.2. It generates and uploads an official Gradle wrapper if the repository does not contain one.
- Settings describes the provider checkbox as owner attestation and states that account billing cannot be inspected or locked by the app.

## Known verification limits

- No live provider request was made and no API key was used.
- No Room instrumentation or migration test has yet been run. There is no schema migration in this change; export is enabled for version 1.
- No phone installation, UI, keyboard, microphone, or TTS test was performed.
- Provider account billing and free-tier eligibility cannot be verified by this app.
