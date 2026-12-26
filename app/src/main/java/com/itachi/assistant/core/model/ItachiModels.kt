package com.itachi.assistant.core.model

enum class AssistantStatus {
    IDLE,
    THINKING,
    PROCESSING,
    ONLINE,
    OFFLINE,
    ERROR
}

enum class AssistantVisualState {
    IDLE,
    LISTENING,
    THINKING,
    PROCESSING,
    SPEAKING,
    OBSERVING,
    WAITING_APPROVAL,
    ONLINE,
    OFFLINE,
    ERROR,
    STOPPED
}

/** High-level assistant status shown in the UI header. Must reflect real app/provider state. */
enum class AssistantStatus {
    IDLE,
    THINKING,
    PROCESSING,
    ONLINE,
    OFFLINE,
    ERROR
}

enum class TaskState {
    QUEUED,
    PLANNED,
    WAITING_FOR_APPROVAL,
    RUNNING,
    VERIFYING,
    SUCCEEDED,
    BLOCKED,
    FAILED,
    CANCELLED
}

enum class TaskPriority {
    LOW, NORMAL, HIGH, URGENT
}

enum class AutonomyMode {
    OBSERVER,
    BALANCED,
    AUTONOMOUS
}

enum class MemoryCategory {
    NOTE, DECISION, PREFERENCE, COMMITMENT
}

enum class ActionKind {
    TASK_CREATE,
    TASK_COMPLETE,
    TASK_CANCEL,
    MEMORY_SAVE,
    MEMORY_DELETE,
    PROVIDER_CALL,
    CONNECTOR_WRITE,
    APP_LAUNCH,
    SCREEN_ACTION,
    SYSTEM_STATUS
}

enum class VoiceLanguage(val bcp47: String, val label: String) {
    EN_IN("en-IN", "English (India)"),
    HI_IN("hi-IN", "Hindi (India)"),
    HINGLISH("en-IN", "Hinglish")
}

enum class ProviderId(val displayName: String) {
    GEMINI("Google Gemini"),
    GROQ("Groq"),
    OPENROUTER("OpenRouter Free"),
    OFFLINE("Offline Local Engine")
}

/** Model IDs reviewed for the INR 0 policy. Keep this list synchronized with INTEGRATIONS.md. */
object ProviderDefaults {
    const val GEMINI_MODEL = "gemini-3.5-flash-lite"
    const val GROQ_MODEL = "openai/gpt-oss-20b"
    const val OPENROUTER_MODEL = "openrouter/free"
    const val OFFLINE_MODEL = "local-rule-engine"

    fun modelFor(providerId: ProviderId): String = when (providerId) {
        ProviderId.GEMINI -> GEMINI_MODEL
        ProviderId.GROQ -> GROQ_MODEL
        ProviderId.OPENROUTER -> OPENROUTER_MODEL
        ProviderId.OFFLINE -> OFFLINE_MODEL
    }

    fun isAllowed(providerId: ProviderId, model: String): Boolean {
        val normalized = model.trim()
        return when (providerId) {
            ProviderId.GEMINI -> normalized == GEMINI_MODEL
            ProviderId.GROQ -> normalized == GROQ_MODEL
            ProviderId.OPENROUTER -> normalized == OPENROUTER_MODEL || normalized.endsWith(":free")
            ProviderId.OFFLINE -> normalized == OFFLINE_MODEL
        }
    }
}

data class ActionProposal(
    val id: String,
    val action: ActionKind,
    val target: String,
    val scope: String,
    val external: Boolean = false,
    val destructive: Boolean = false,
    val paid: Boolean = false,
    val correlationId: String
)

sealed interface PermissionDecision {
    data class Allowed(val reason: String) : PermissionDecision
    data class ApprovalRequired(val reason: String) : PermissionDecision
    data class Denied(val reason: String) : PermissionDecision
}

enum class ApprovalStatus {
    PENDING, APPROVED, DENIED, CONSUMED, EXPIRED
}

enum class AuditResult {
    SUCCESS, BLOCKED, DENIED, FAILED, APPROVAL_REQUESTED
}

data class ChatMessageItem(
    val id: String,
    val role: String, // "user" | "assistant" | "system"
    val content: String,
    val provider: String,
    val createdAtIso: String
)

data class ProviderConfig(
    val providerId: ProviderId,
    val apiKey: String,
    val model: String,
    val enabled: Boolean,
    val freeTierConfirmed: Boolean
)
