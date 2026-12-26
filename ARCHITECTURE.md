# ITACHI Android — Architecture

## 1. High-Level Stack
- **Language:** Kotlin 2.x
- **UI:** Jetpack Compose + Material 3 + custom `Canvas` optical animations
- **Min / Target SDK:** `minSdk = 26` (Android 8.0), `targetSdk = 35` (Android 15)
- **Persistence:** Room (SQLite) for structured memory, tasks, approvals, audit logs, conversations
- **Secrets:** Android Keystore + EncryptedSharedPreferences (`androidx.security:security-crypto`) or Tink-backed Keystore cipher
- **Networking:** OkHttp + `kotlinx.serialization` (lightweight, zero reflection bloat)
- **Background Work:** Foreground Service (voice/overlay/capture) + WorkManager (reminders, scheduled checks)
- **Concurrency:** Kotlin Coroutines + `StateFlow` / `SharedFlow`
- **Build System:** Gradle Kotlin DSL (`.gradle.kts`) with version catalog (`gradle/libs.versions.toml`)

## 2. Package / Module Layout
```
com.itachi.assistant/
├── core/
│   ├── model/        # Domain models (TaskState, AutonomyMode, ActionProposal, MemoryRecord, AuditEvent, etc.)
│   ├── guardian/     # Safety gatekeeper, emergency stop, permission evaluator
│   └── commands/     # Local deterministic command parser (works offline, INR 0)
├── data/
│   ├── db/           # Room Database, DAOs, Entities
│   ├── repo/         # Repositories (Memory, Task, Approval, Audit, Chat)
│   └── security/     # Android Keystore-backed ApiKeyStore
├── ai/
│   ├── provider/     # AiProvider interface + Gemini, Groq, OpenRouter, OfflineRule providers
│   └── router/       # AiProviderRouter (fallback chain, free-tier guard, rate-limit backoff)
├── voice/            # Phase 3: SpeechRecognizer, TextToSpeech, PronunciationDictionary, Gemini Live WS
├── screen/           # Phase 4: MediaProjection manager, AccessibilityService, UI-tree serializer
├── automation/       # Phase 4: ActionExecutor (launch, tap, scroll, type, back, home) + verification
├── service/          # Foreground services, OverlayWindowService, WorkManager workers
├── ui/
│   ├── theme/        # Dark optical theme tokens
│   ├── components/   # SharinganOpticalOrb, state badges, approval sheet
│   └── screens/      # Home/Chat, Memory, Tasks/Reminders, Providers/Settings, Safety/Audit
├── ItachiApplication.kt
└── MainActivity.kt
```

## 3. Desktop-to-Android Capability Mapping

| Reference Capability | Desktop Mechanism | Android-Native Equivalent |
|---|---|---|
| Global hotkey / notch bar | Electron global shortcut / macOS NotchPanel | Floating bubble (`SYSTEM_ALERT_WINDOW`) + Quick Settings Tile + optional Digital Assistant role |
| Screen capture | macOS ScreenCaptureKit / X11 / Wayland portal | `MediaProjection` API with foreground service (`mediaProjection` type) |
| UI inspection & pointing | macOS AXUIElement / Windows UIA / overlay.js | `AccessibilityService` (`AccessibilityNodeInfo` tree) + Compose/View overlay highlight |
| Mouse / keyboard control | SendInput / CGEvent / xdotool | `AccessibilityService.dispatchGesture` + `performAction(ACTION_CLICK / ACTION_SET_TEXT / ACTION_SCROLL_FORWARD)` |
| App launching | Shell / LaunchServices | `PackageManager.getLaunchIntentForPackage` + Android Intents |
| Voice STT/TTS | Whisper / system speech | Android `SpeechRecognizer` (`en-IN`, `hi-IN`) + `TextToSpeech` + Gemini Live WebSocket (optional) |
| Local persistent memory | JSON / SQLite files | Room (SQLite) + FTS search + Keystore-encrypted API keys |
| Background reminders | LaunchAgent / cron | `WorkManager` + `AlarmManager` (exact alarm with permission) + notification channels |
| Emergency stop | Tray quit / hotkey | Persistent notification action + floating stop button + Guardian `AtomicBoolean` halt flag |

## 4. Phase 1 AI Routing Flow
1. User sends text (or voice transcript in Phase 3).
2. `Guardian` checks emergency-stop flag.
3. `LocalCommandParser` attempts deterministic offline actions first (e.g., remember note, list memories, add task, open app) — **0 API cost**.
4. Otherwise `AiProviderRouter` executes the configured fallback chain:
   - `GeminiProvider` (if key set & `freeTierConfirmed == true`)
   - `GroqProvider` (if key set & `freeTierConfirmed == true`)
   - `OpenRouterProvider` (free `:free` models only, if key set & `freeTierConfirmed == true`)
   - `OfflineFallbackProvider` (always available, honest capability response)
5. Provider errors (401/403/429/timeout/network) trigger automatic fallback to the next eligible provider and log an `AuditEvent`.
6. Every mutating action emits an `ActionProposal` evaluated by `Guardian.evaluate()` before execution.
