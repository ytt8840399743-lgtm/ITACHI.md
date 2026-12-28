# ITACHI Android — Status

- **Updated:** 2026-12-28
- **Work branch:** `phase3/voice-intelligence` (working copy)
- **Phase 2 status:** Source stabilization edits are in progress. Automated tests and APK build are pending the branch GitHub Actions run.
- **Phase 3 status:** Not started.
- **Physical-device verification:** Not performed.
- **Spending:** No paid service or model fallback is configured by the app. External account billing cannot be inspected or locked by ITACHI.

## Phase 2 changes in the current working copy

- Removed Room destructive migration fallback and enabled schema export at Room version 1. No database schema migration has been made.
- Replaced OpenRouter suffix matching with an exact allowlist and locked Settings model display to the approved ID.
- Added request-layer allowlists for Gemini, Groq, and OpenRouter; remote routes still require explicit enabling and owner attestation.
- Removed raw provider response bodies from provider error messages and made router network errors generic.
- Added cancellable OkHttp request awaiting, cancellation propagation in routing, transient failure cooldowns, and emergency-stop cancellation of the active provider request.
- Added mocked provider and router unit tests for request authentication, model rejection, sanitized HTTP errors, authentication/network fallback, cooldown recovery, and cancellation.
- Rewrote the Android workflow to provision JDK 17, Android SDK API 35/build tools, SDK licenses, and Gradle 8.10.2. It generates a real Gradle wrapper if absent and uploads the wrapper and exported Room schema for committing.

These are source-level changes only until the branch CI run passes. No test or build result is claimed here yet.

## Existing application functionality

The repository remains a native Kotlin/Compose app with five tabs, Room storage for chat/memories/tasks/audit, a Keystore-backed encrypted provider key store, Guardian, emergency stop/resume, local commands, and provider fallback to the offline engine. No voice, wake-word, screen capture, or accessibility phone-control code has been added in this pass.

## Remaining verification

1. Run `testDebugUnitTest` in GitHub Actions and fix any failures.
2. Run `assembleDebug` in GitHub Actions and confirm the APK artifact.
3. Commit the generated Gradle wrapper and Room schema artifacts, then verify the new commit with Actions.
4. Record the final commit and CI run in `VERIFICATION_REPORT.md`.
5. Physical-device installation and runtime behavior remain unverified.
