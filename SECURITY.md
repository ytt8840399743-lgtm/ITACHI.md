# ITACHI Android — Security and Privacy

## Provider keys and requests

- Keys are stored through `EncryptedSharedPreferences` using an Android Keystore-backed AES-256-GCM master key. There is no plaintext fallback.
- Gemini sends its key in `x-goog-api-key`; Groq and OpenRouter use the `Authorization` header. Endpoints are pinned and redirects are disabled for the shared provider client.
- Model IDs are enforced by an exact request-layer allowlist. Unknown models and arbitrary OpenRouter `:free` IDs are rejected.
- Provider response bodies are not included in errors, chat, or audit messages. Router network errors are mapped to generic messages.
- No API key is intentionally written to source, logs, chat, or audit events. This is a source-level design review, not a claim of a live-secret scan or device test.

## INR 0 limits

Remote providers start disabled and require explicit owner attestation. ITACHI cannot verify external provider account tier, billing, credits, or current pricing and cannot lock or cap provider charges. The owner must keep billing disabled and leave a route off if its no-cost status is uncertain. The app enforces its local paid-action denial, exact model IDs, and absence of paid-model fallback, but these controls are not an absolute external billing guarantee.

## Guardian and cancellation

Guardian blocks paid proposals and gates destructive/external actions. The emergency stop is explicit and cancels the active local provider coroutine; OkHttp cancels the corresponding local HTTP call. A remote server may already have received a request before cancellation, so this cannot retract work already delivered to a provider. Resume requires an explicit owner action.

## Local data and migrations

Memory, tasks, chat, and audit are stored in the Room database. Room schema export is enabled. The destructive migration fallback is removed; schema upgrades require explicit migrations so an unknown upgrade fails instead of silently deleting user data. No schema version change is part of the current Phase 2 stabilization.

Backups are disabled and the manifest backup rules exclude local app data. The actual behavior should still be verified on Android versions and devices before making stronger device-level claims.

## Voice permissions and audio privacy

- `RECORD_AUDIO` is requested only after the owner taps the microphone and confirms an in-app explanation dialog. Denying it leaves text chat fully functional and shows an actionable error message.
- Recording is a single foreground `SpeechRecognizer` session initiated by a tap; there is no always-on wake word, background microphone service, or automatic speech capture. The recognizer is cancelled on `ON_STOP` and destroyed when the Chat screen is disposed, and the emergency stop cancels listening and TTS immediately.
- ITACHI does not record audio to storage, log transcripts, or send audio to a paid speech API. Android's installed speech service handles recognition and may use its network service; this is disclosed in the UI.
- Assistant replies are spoken only for voice-initiated requests. Markdown and URLs are stripped before TTS, and `TextToSpeech` is shut down with the Chat composition.
- Screen capture, `AccessibilityService`, and floating overlays are not implemented and require separate explicit permissions and safety review.
