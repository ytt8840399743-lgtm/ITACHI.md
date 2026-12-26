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
- **Date:** 2026-12-26
- **Context:** Strict INR 0 spending limit.
- **Decision:** Every remote provider requires (1) a user-supplied API key stored locally in Android Keystore-backed preferences, and (2) an explicit `freeTierConfirmed` toggle. OpenRouter requests are filtered to `:free` models only. `Guardian` denies any proposal marked `paid = true`.
- **Consequence:** Zero accidental billing or paid overage.

## D-004: OkHttp + kotlinx.serialization over heavy SDKs
- **Date:** 2026-12-26
- **Context:** Termux/phone development constraints and APK size efficiency.
- **Decision:** Use direct REST calls via OkHttp + `kotlinx.serialization` for Gemini, Groq, and OpenRouter instead of bundling multiple heavy vendor SDKs.
- **Consequence:** Smaller APK, faster builds, full control over timeouts, headers, free-model allowlists, and fallback logic.

## D-005: Build Toolchain Note (Termux Environment)
- **Date:** 2026-12-26
- **Context:** Current Termux environment has `git`, `curl`, `python3`, `node`/`pnpm`, but does **not** have `java`/`javac`/`gradle`/Android SDK installed.
- **Decision:** Do not auto-install system packages without owner permission (per Termux rule). Author complete, valid Gradle Kotlin DSL + Kotlin source files and clearly document the exact JDK/Android SDK setup options (local Termux vs GitHub Actions free CI build) when ready to compile an APK.
- **Consequence:** Zero unapproved installs; project stays ready for free CI APK builds or local builds.
