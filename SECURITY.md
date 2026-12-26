# ITACHI Android — Security & Privacy Policy

## 1. Secret Management
- **Never** hardcode API keys in source code, `BuildConfig`, `strings.xml`, or git history.
- API keys are stored only on-device via `ApiKeyStore` backed by Android Keystore / `EncryptedSharedPreferences`.
- Backup rules (`android:allowBackup="false"` / `data_extraction_rules.xml`) exclude secrets and sensitive memory from unencrypted cloud backups.

## 2. Permission-Controlled Autonomy (Guardian)
Every consequential action passes through `Guardian.evaluate(proposal, autonomyMode, emergencyStopped)`:
- **Emergency Stop Active:** All actions except `system.status` and reading local logs are **DENIED** immediately.
- **`paid == true`:** Always **DENIED** (INR 0 spending limit).
- **`destructive == true` or `external == true`:** Always **`APPROVAL_REQUIRED`** regardless of autonomy mode.
- **`observer` mode:** Read-only allowed; all writes/mutations require approval.
- **`balanced` mode:** Safe local memory/task creation allowed; external/destructive/screen-control actions require approval.
- **`autonomous` mode:** Local non-destructive actions and approved app operations allowed; destructive, external, or paid actions still blocked/require explicit confirmation.

## 3. Audit Trail
- Every AI routing attempt, fallback, permission decision, approval decision, and action execution is logged in the Room `audit_events` table with `correlationId`, `action`, `target`, `result`, `evidence`, and ISO-8601 timestamp.
- Secrets (API keys, auth headers, passwords) are **never** written to audit logs or chat transcripts.

## 4. Android OS & Privacy Boundaries
- Screen capture (`MediaProjection`) requires explicit Android system consent per session and runs inside a visible Foreground Service notification.
- `AccessibilityService` is opt-in by the owner in Android Settings, scoped transparently, and never enabled covertly.
- Password fields (`isPassword == true`) are excluded from UI-tree serialization before sending screen context to any AI provider.
- Local memory stays on-device by default. Only the relevant prompt/context needed for a user query is sent to the configured AI provider.
