# ITACHI Android — Phase 1 Verification Report

- **Audit Date:** 2026-12-26
- **Project Path:** `/data/user/0/ai.antigem/files/home/projects/itachi-android`
- **Overall Phase 1 Status:** **Implemented (Code Complete) — NOT Build/Runtime Verified**
- **Spending Cap:** INR 0 (no paid dependencies or services introduced)

---

## 1. Area-by-Area Audit

### Area 1: Gemini API (`GeminiProvider.kt`, `ApiKeyStore.kt`)
- **Endpoint & Model:** `POST https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent` with default `gemini-2.0-flash` (configurable).
- **Request/Response Handling:** Uses OkHttp + `kotlinx.serialization` (`Json { ignoreUnknownKeys = true }`), maps `history` (`model`/`user` roles), `systemInstruction`, `temperature = 0.6`, `maxOutputTokens = 1024`, parses `candidates[0].content.parts[0].text`. Rejects empty responses with `ProviderException`.
- **Error Handling:** Non-2xx HTTP responses throw `ProviderException(providerId, httpCode, message.take(240))`. Blank API keys throw immediately before making a network call.
- **API Key Storage:** Retrieved via `ApiKeyStore.getProviderConfig(ProviderId.GEMINI)` backed by Android Keystore (`MasterKey.KeyScheme.AES256_GCM`) + `EncryptedSharedPreferences`. No keys are hardcoded or logged.
- **Hardening Verified (Static):** API key is sent via the `x-goog-api-key` HTTP header (`GeminiProvider.kt:72`), not in the URL query string.
- **Connectivity Tested?** **No — code only.** No live API call has been executed from this environment.

### Area 2: Automatic AI Provider Fallback (`AiProviderRouter.kt`, `OpenAiCompatProvider.kt`, `OfflineFallbackProvider.kt`)
- **Fallback Chain:** Configured in `ItachiApplication.kt` in exact order:
  `GeminiProvider` → `OpenAiCompatProvider (GROQ)` → `OpenAiCompatProvider (OPENROUTER)` → `OfflineFallbackProvider`.
- **Free-Tier / INR 0 Guardrails:**
  - Every remote provider is **skipped** unless `enabled == true`, `freeTierConfirmed == true`, and `apiKey.isNotBlank()`.
  - `OpenAiCompatProvider` for OpenRouter sets `requireFreeSuffix = true` and **rejects any model ID that does not end with `:free`**.
  - `Guardian.evaluate()` unconditionally denies any `ActionProposal` with `paid == true`.
  - No automatic billing or paid API fallback is possible.
- **Error & Cooldown Handling:**
  - HTTP `429` and `503` trigger a 60-second per-provider cooldown (`cooldownUntil[providerId] = clock() + cooldownMs`) (`AiProviderRouter.kt:55-57`) and automatically fall back to the next eligible provider.
  - Other `ProviderException`s (including `401`, `403`), timeouts, and generic network `Exception`s are caught, logged via `onAttemptFailed` to Room `audit_events`, and trigger immediate fallback.
  - Cooldowns clear automatically when `saveProviderConfig()` is called in Settings.
- **Runtime Tested?** **No — code and unit tests authored, not executed.**

### Area 3: Android Build & GitHub Actions
- **Toolchain Configuration:**
  - AGP `8.7.3`, Kotlin `2.1.0`, KSP `2.1.0-1.0.29`, Compose BOM `2024.12.01`, Room `2.6.1`, OkHttp `4.12.0`, `kotlinx-serialization-json 1.7.3`, `security-crypto 1.1.0-alpha06`.
  - `compileSdk = 35`, `targetSdk = 35`, `minSdk = 26`, Java/Kotlin target `17`.
  - Permissions in `AndroidManifest.xml`: `INTERNET`, `ACCESS_NETWORK_STATE`. `allowBackup="false"` with explicit `backup_rules.xml` and `data_extraction_rules.xml` excluding `itachi_secure_keys.xml` and `itachi.db`.
- **GitHub Actions Workflow (`.github/workflows/android-build.yml`):**
  - Uses `actions/checkout@v4`, `actions/setup-java@v4` (Temurin JDK 17), `gradle/actions/setup-gradle@v4` (`gradle-version: '8.10.2'`), runs `gradle testDebugUnitTest --stacktrace`, then `gradle assembleDebug --stacktrace`, and uploads `itachi-debug-apk`.
  - **Can it run as-is?** Yes, the workflow is valid for `ubuntu-latest` (which includes the Android SDK).
  - **Minor gaps:**
    - No `gradlew` / `gradle/wrapper/` committed (CI works because `setup-gradle` supplies Gradle `8.10.2`, but local builds expect a wrapper).
    - Project directory is not yet initialized as a `git` repository (`.git` missing).
    - `app/src/main/res/mipmap-*` launcher icon assets are not yet added (Android builds cleanly with default/missing icon only in some templates — adding a launcher icon before release is recommended).
- **Build Executed?** **No.** `java`, `javac`, `gradle`, `kotlinc`, and Android SDK are not installed in this Termux environment.

### Area 4: Tests & Functionality
- **Existing Unit Tests (authored, not executed):**
  - `GuardianTest.kt` — tests emergency stop blocking, `paid = true` denial, destructive/external/screen approval gating, and `OBSERVER` vs `BALANCED` modes.
  - `LocalCommandParserTest.kt` — tests English and Hinglish `remember`/`yaad rakho`, `add task`, `ruk jao`/`resume`, and `kya yaad hai`.
  - `AiProviderRouterTest.kt` — tests HTTP `429` fallback from Gemini → Groq with `fallbackNote`, and skipping providers without `freeTierConfirmed`.
- **Missing Test Coverage (to add after first CI run):**
  - OpenRouter `:free` suffix rejection test.
  - HTTP `503` and network timeout fallback test.
  - Cooldown expiry/recovery test using a controllable `clock`.
  - Room DAO / `ItachiRepository` instrumentation or Robolectric tests.

---

## 2. Summary Classification

### Verified Working (Static Inspection Only — No JVM/Android Runtime Here)
- File layout, Gradle version catalog alignment, and clean separation of pure Kotlin domain logic from Android framework code.
- `AndroidManifest.xml` permissions and encrypted backup exclusion rules.
- GitHub Actions workflow syntax and artifact upload configuration.

### Implemented but Untested (Needs Build/CI Execution)
- `GeminiProvider`, `OpenAiCompatProvider`, `OfflineFallbackProvider`, `AiProviderRouter`
- `Guardian`, `LocalCommandParser`
- `ItachiDatabase`, `MemoryDao`, `TaskDao`, `AuditDao`, `ChatDao`, `ItachiRepository`
- `ApiKeyStore` (`EncryptedSharedPreferences` + Android Keystore)
- `ItachiViewModel`, `ItachiApp`, `SharinganOrb`
- All 3 JUnit test files

### Failed Tests & Build Errors
- **None recorded** because Gradle/JDK/Android SDK are unavailable in Termux, so no build or test run could execute.

### Missing Requirements / Small Gaps
1. Initialize git repo (`git init`) and push to GitHub to trigger `.github/workflows/android-build.yml`.
2. Add optional `503` cooldown handling in `AiProviderRouter.kt`.
3. Optionally move Gemini API key from query param `?key=` to `x-goog-api-key` header in `GeminiProvider.kt`.
4. Add unit tests for OpenRouter `:free` enforcement, `503`/timeout fallback, and cooldown recovery.
5. Add launcher icon mipmap assets before final release.

---

## 3. Exact Next Actions to Get the First Installable APK (INR 0)
1. Initialize git inside `projects/itachi-android` and push it to a new free GitHub repository.
2. Open the repository's **Actions** tab on GitHub and run **Android CI Build**.
3. Wait for `testDebugUnitTest` and `assembleDebug` to pass.
4. Download the **`itachi-debug-apk`** artifact from the completed workflow run and install it on your Android phone.
5. In the installed app, open **Settings**, add your free-tier Gemini (and optional Groq / OpenRouter `:free`) API key, tick the free-tier confirmation checkbox, and tap **Save**.
