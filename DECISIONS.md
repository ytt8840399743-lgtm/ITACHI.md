# ITACHI Android — Architectural Decision Log

## D-001: Clean-room Android-native Kotlin + Jetpack Compose
- **Date:** 2026-12-26
- **Context:** The existing `projects/itachi` directory is a React/Vite web app. Reference repos are desktop JS/Electron (`opensky`, `Roamies`) and macOS SwiftUI (`OpenSkydive`).
- **Decision:** Create a new clean-room Android-native project at `projects/itachi-android` without deleting `projects/itachi`.
- **Consequence:** Full native access to `AccessibilityService`, `MediaProjection`, Android Keystore, Room, Foreground Services, and Compose Canvas animations.

## D-002: License Compliance (MIT vs AGPL-3.0)
- **Date:** 2026-12-26
- **Context:** `saadkamal/opensky` is MIT; `KenKaiii/Roamies` and `Open-Dev-Society/OpenSkydive` are AGPL-3.0.
- **Decision:** Do **not** copy any source code from AGPL-3.0 repositories. Use them solely for UX/architecture inspiration. Write all Kotlin/Android code from scratch.
- **Consequence:** Clean licensing posture with no copyleft contamination.

## D-003: INR 0 Free-Tier Guardrail
- **Date:** 2026-12-28
- **Context:** Strict INR 0 spending limit.
- **Decision:** Remote providers are disabled until an owner configures a key and explicitly attests to a no-cost account setup. Provider IDs are exact allowlists, including only `openrouter/free` for OpenRouter. Guardian denies app actions marked paid. The app cannot inspect provider billing or account tier and the attestation is not a charge limit.
- **Consequence:** No paid-model fallback or app-triggered upgrade is present. External provider charges cannot be guaranteed by the Android app; uncertain routes stay disabled.

## D-004: OkHttp + kotlinx.serialization over heavy SDKs
- **Date:** 2026-12-26
- **Context:** Termux/phone development constraints and APK size efficiency.
- **Decision:** Use direct REST calls via OkHttp + `kotlinx.serialization` for Gemini, Groq, and OpenRouter instead of bundling multiple heavy vendor SDKs.
- **Consequence:** Smaller APK, faster builds, full control over timeouts, headers, free-model allowlists, and fallback logic.

## D-005: Build Toolchain Note (Termux Environment)
- **Date:** 2026-12-26
- **Context:** Current Termux environment has `git`, `curl`, `python3`, `node`/`pnpm`, but does **not** have `java`/`javac`/`gradle`/Android SDK installed.
- **Decision:** Do not install phone-local toolchains without owner permission. GitHub Actions provisions JDK 17, Android command-line tools, SDK API 35/build tools, accepted licenses, and Gradle 8.10.2.
- **Consequence:** The CI build does not depend on a phone-local setup script. CI generates the Gradle wrapper if absent so the genuine generated wrapper can be committed.
