# ITACHI Android — Project Status

- **Last Updated:** 2026-12-26
- **Current Phase:** Phase 1 code complete + hardening pass; **build/tests not executed in Termux** (no JDK/Gradle/Android SDK)
- **Overall Spending:** INR 0
- **APK Status:** Ready for a free GitHub Actions build (`.github/workflows/android-build.yml`). No installable APK has been produced/verified in this environment.

## Completed
- [x] **Phase 0 Audit (verified, not duplicated):** Confirmed repo metadata/licenses and mapped to Android:
  - `saadkamal/opensky` (MIT, JS/Electron desktop) — provider routing, overlay/pointer, voice, workflows, safety concepts.
  - `KenKaiii/Roamies` (AGPL-3.0, desktop companion docs/releases) — floating companion UX, reminders, privacy UX concepts only.
  - `Open-Dev-Society/OpenSkydive` (AGPL-3.0, Swift/SwiftUI macOS) — notch panel, approval, run inspector, memory, screen-guide concepts only.
  - Local `projects/itachi` React/TS reference (`src/core/contracts.ts`) — domain model reference.
- [x] **Phase 0 Docs:** `PROJECT_SPEC.md`, `ARCHITECTURE.md`, `ROADMAP.md`, `DECISIONS.md`, `INTEGRATIONS.md`, `SECURITY.md`, `STATUS.md`, `VERIFICATION_REPORT.md`.
- [x] **Phase 1 Foundation:** Gradle Kotlin DSL project, version catalog, manifest, secure backup rules, ProGuard, GitHub Actions APK workflow.
- [x] **Phase 1 Core/Safety:** `Guardian` (emergency stop, INR 0 paid-action deny, approval gates, autonomy modes), `LocalCommandParser` (English + Hinglish offline commands), domain models.
- [x] **Phase 1 Data/Secrets:** Room DB (`memories`, `tasks`, `audit_events`, `chat_messages`), `ItachiRepository`, Android Keystore-backed encrypted `ApiKeyStore`.
- [x] **Phase 1 AI Router (real, free-tier guarded):** `GeminiProvider` (`generateContent`, key via `x-goog-api-key` header), `OpenAiCompatProvider` (Groq + OpenRouter; OpenRouter **requires `:free` model suffix**), `OfflineFallbackProvider`, `AiProviderRouter` (auto-fallback on 401/403/429/503/network errors + 429/503 cooldown).
- [x] **Phase 1 UI:** Jetpack Compose dark UI with Sharingan-inspired optical orb, Chat/Memory/Tasks/Settings/Audit screens, Emergency Stop/Resume.
- [x] **Phase 1 Tests (authored):** `GuardianTest`, `LocalCommandParserTest`, `AiProviderRouterTest` (429 fallback, 503 fallback, cooldown, free-tier confirmation gate), `OpenAiCompatProviderTest` (OpenRouter `:free` guard).
- [x] **Build-readiness hardening (this pass):** added launcher icon resources + manifest icon refs, added `.gitignore`.

## Not Yet Verified (honest)
- [ ] `gradle testDebugUnitTest` / `gradle assembleDebug` **not run** here (missing JDK/Gradle/Android SDK in Termux).
- [ ] No real Gemini/Groq/OpenRouter call executed (no owner keys provided; INR 0 policy).
- [ ] No on-device APK install/runtime test yet.

## Next Step (owner action, INR 0)
1. **Recommended (easiest on phone):** create a free GitHub repo, upload/push the `itachi-android` folder, open Actions, run **Android CI Build**. Download `itachi-debug-apk` and install.
2. After install: open Settings, paste your **free-tier** Gemini key (and optional Groq/OpenRouter `:free` key), tick “free tier confirmed”, Save, then chat.
3. Only if you want local build on phone: I’ll need your explicit permission before installing JDK/Gradle/Android SDK (large storage use).
