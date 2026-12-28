# ITACHI Android — Integrations

## Remote AI providers

Remote providers are disabled by default. Each route requires the owner to enable it, configure a key, and attest that the account is being used on an eligible no-cost tier. The application cannot inspect a provider account, billing state, balance, rate-limit plan, or pricing change. The attestation is not a billing lock. Keep provider billing disabled; when account cost cannot be established, leave the route disabled. No paid fallback, automatic upgrade, credit purchase, or top-up is implemented.

| Order | Provider | Pinned request endpoint | Exact model allowlist | Authentication |
|---|---|---|---|---|
| 1 | Gemini | `https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent` | `gemini-3.5-flash-lite` | `x-goog-api-key` header |
| 2 | Groq | `https://api.groq.com/openai/v1/chat/completions` | `openai/gpt-oss-20b` | Bearer authorization header |
| 3 | OpenRouter | `https://openrouter.ai/api/v1/chat/completions` | `openrouter/free` only | Bearer authorization header |
| 4 | Offline engine | In-process Kotlin | `local-rule-engine` | No network |

Model IDs are checked in the provider request layer. OpenRouter does not accept arbitrary IDs merely because they end in `:free`. The OpenRouter Free Models Router chooses among its currently available free variants; free availability and limits can change. The app will not substitute a paid model. Provider source references reviewed on 2026-12-28: [Gemini models](https://ai.google.dev/gemini-api/docs/models), [Groq rate limits](https://console.groq.com/docs/rate-limits), and [OpenRouter Free Models Router](https://openrouter.ai/openrouter/free/). Provider account-level charges cannot be ruled out by this Android app.

## Request safety and failures

- Endpoints are fixed in the app. The OpenAI-compatible provider rejects other endpoint strings, and the shared OkHttp client does not follow redirects.
- Gemini authentication is sent in a request header, not in a URL query parameter.
- Non-success response bodies are discarded from user-facing errors and audit text.
- HTTP 401/403, 429, 5xx, timeout, and network failures move to the next eligible provider. A 429, 5xx, or network error applies a bounded per-provider cooldown. Cancellation propagates and must not fall through to another provider.
- Fallback is one pass through the configured provider list; no retry loop is performed. Offline fallback stays available.

## Android integrations by phase

- Phase 1/2: Room, Android Keystore-backed encrypted preferences, and OkHttp.
- Phase 3 (implemented on `phase3/voice-intelligence-core`): Android `SpeechRecognizer` and `TextToSpeech`, with runtime `RECORD_AUDIO` requested only after an owner tap and confirmation dialog. Uses installed Android speech services at INR 0 app cost; no paid real-time speech API. Voice availability and language quality depend on the device's installed services and voices.
- Phase 4 (not started): MediaProjection, AccessibilityService, and floating overlay, each requiring explicit Android permissions.
- Later phases: Android intents, reminders, and optional export/restore.
