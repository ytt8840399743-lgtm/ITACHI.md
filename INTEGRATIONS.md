# ITACHI Android — Integrations & Free-Tier Matrix

> All remote integrations are **disabled by default** until the owner supplies an API key and confirms free-tier usage. Never enable billing or paid overage.

## 1. AI Providers

| Provider | Priority | Endpoint | Default Model | Free-Tier Constraint | Notes |
|---|---|---|---|---|---|
| **Google Gemini** | 1 (Primary) | `https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent` | `gemini-3.5-flash-lite` (locked) | Listed with free-tier standard text input/output. Free-tier access and RPM/TPM/RPD are project-specific; verify the AI Studio rate-limit dashboard. Keep billing disabled on the key's project for the INR 0 cap. | Live audio uses a separate Live API and is not implemented in Phase 1. |
| **Groq** | 2 (Fallback) | `https://api.groq.com/openai/v1/chat/completions` | `openai/gpt-oss-20b` (locked) | Current Groq Free Plan Limits list this model. Published base limits: 10 RPM, 100 RPD, 8K TPM and 200K TPD; actual account/model limits can change. | OpenAI-compatible chat completions; key and explicit no-cost confirmation required. |
| **OpenRouter** | 3 (Fallback) | `https://openrouter.ai/api/v1/chat/completions` | `openrouter/free` (locked) | The free router chooses a free model. Direct model IDs are accepted only when they end in `:free`. Current no-credit cap: 20 RPM and 50 requests/day. | No paid fallback array is sent. Never purchase credits or retry with a paid model. Free-model availability can vary. |
| **Offline Rule Engine** | 4 (Local) | In-process Kotlin | Deterministic parser | **INR 0, zero network, always available.** | Handles the implemented local memory save/list, task create/list, emergency stop/resume, status and help commands. It is not an offline LLM. |

## 2. Android System Integrations (Phased)
- **Phase 1:** Room (SQLite), Android Keystore / EncryptedSharedPreferences, OkHttp.
- **Phase 3:** `android.speech.SpeechRecognizer` (`en-IN`, `hi-IN`), `android.speech.tts.TextToSpeech`.
- **Phase 4:** `MediaProjectionManager` (screen capture with per-session consent), `AccessibilityService` (UI tree inspection & gestures), `SYSTEM_ALERT_WINDOW` (floating overlay).
- **Phase 5:** `PackageManager` app launcher, Android Intents, optional Calendar/Contacts (runtime permission gated).
- **Phase 6:** `WorkManager` + Notification Channels (`POST_NOTIFICATIONS`).

## 3. Quota & Error Handling
- HTTP `429` (rate limit): mark provider temporarily on cooldown (e.g., 60s), log `AuditEvent`, automatically route to next eligible provider.
- HTTP `401` / `403` (auth/quota error): record error status, never retry loop, route to next provider.
- Timeout / IO error: fail fast (15s connect / 30s read), route to next provider.
- Never silently swallow errors; surface the active provider name and fallback reason in UI/audit log.
