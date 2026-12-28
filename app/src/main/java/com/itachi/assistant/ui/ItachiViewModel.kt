package com.itachi.assistant.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.itachi.assistant.ai.provider.AiRequest
import com.itachi.assistant.ai.provider.AiTurn
import com.itachi.assistant.ai.router.AiProviderRouter
import com.itachi.assistant.core.commands.LocalCommand
import com.itachi.assistant.core.commands.LocalCommandParser
import com.itachi.assistant.core.guardian.Guardian
import com.itachi.assistant.core.model.ActionKind
import com.itachi.assistant.core.model.ActionProposal
import com.itachi.assistant.core.model.AssistantStatus
import com.itachi.assistant.core.model.AssistantVisualState
import com.itachi.assistant.core.model.AuditResult
import com.itachi.assistant.core.model.AutonomyMode
import com.itachi.assistant.core.model.MemoryCategory
import com.itachi.assistant.core.model.PermissionDecision
import com.itachi.assistant.core.model.ProviderConfig
import com.itachi.assistant.core.model.ProviderId
import com.itachi.assistant.core.model.TaskState
import com.itachi.assistant.core.model.VoiceLanguage
import com.itachi.assistant.data.db.AuditEventEntity
import com.itachi.assistant.data.db.ChatMessageEntity
import com.itachi.assistant.data.db.MemoryEntity
import com.itachi.assistant.data.db.TaskEntity
import com.itachi.assistant.data.repo.ItachiRepository
import com.itachi.assistant.data.security.ApiKeyStore
import com.itachi.assistant.voice.VoiceOutputEvent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ItachiViewModel(
    private val repository: ItachiRepository,
    private val keyStore: ApiKeyStore,
    private val guardian: Guardian,
    private val router: AiProviderRouter
) : ViewModel() {

    val messages: StateFlow<List<ChatMessageEntity>> =
        repository.messages.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val memories: StateFlow<List<MemoryEntity>> =
        repository.memories.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasks: StateFlow<List<TaskEntity>> =
        repository.tasks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditEvents: StateFlow<List<AuditEventEntity>> =
        repository.auditEvents.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _visualState = MutableStateFlow(AssistantVisualState.IDLE)
    val visualState: StateFlow<AssistantVisualState> = _visualState.asStateFlow()

    private val _assistantStatus = MutableStateFlow(AssistantStatus.IDLE)
    val assistantStatus: StateFlow<AssistantStatus> = _assistantStatus.asStateFlow()

    private val _statusMessage = MutableStateFlow("Ready (offline local mode)")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    private val _emergencyStopped = MutableStateFlow(guardian.isEmergencyStopped())
    val emergencyStopped: StateFlow<Boolean> = _emergencyStopped.asStateFlow()

    private val _autonomyMode = MutableStateFlow(keyStore.getAutonomyMode())
    val autonomyMode: StateFlow<AutonomyMode> = _autonomyMode.asStateFlow()

    private val _voiceLanguage = MutableStateFlow(keyStore.getVoiceLanguage())
    val voiceLanguage: StateFlow<VoiceLanguage> = _voiceLanguage.asStateFlow()

    private val _voiceOutputEvents = MutableSharedFlow<VoiceOutputEvent>(extraBufferCapacity = 16)
    val voiceOutputEvents: SharedFlow<VoiceOutputEvent> = _voiceOutputEvents

    private val _activeProviderLabel = MutableStateFlow("Offline Local Engine")
    val activeProviderLabel: StateFlow<String> = _activeProviderLabel.asStateFlow()

    private val _providerConfigs = MutableStateFlow(loadProviderConfigs())
    val providerConfigs: StateFlow<Map<ProviderId, ProviderConfig>> = _providerConfigs.asStateFlow()
    private var activeProviderRequest: Job? = null

    init {
        viewModelScope.launch {
            if (repository.getRecentMessages(1).isEmpty()) {
                repository.addMessage(
                    role = "assistant",
                    content = "ITACHI is ready. Local commands work offline. Remote providers stay disabled until you enable one and confirm your account is on an eligible free tier; this app cannot inspect or lock provider billing.",
                    provider = ProviderId.OFFLINE.displayName
                )
            }
        }
    }

    private fun loadProviderConfigs(): Map<ProviderId, ProviderConfig> =
        ProviderId.entries.associateWith { keyStore.getProviderConfig(it) }

    private fun hasConfiguredCloudProvider(): Boolean =
        _providerConfigs.value.values.any {
            it.providerId != ProviderId.OFFLINE && it.enabled && it.freeTierConfirmed && it.apiKey.isNotBlank()
        }

    private fun refreshStatusAfterIdle(lastError: String? = null) {
        if (guardian.isEmergencyStopped()) {
            _assistantStatus.value = AssistantStatus.OFFLINE
            _statusMessage.value = "Emergency stop active"
            _visualState.value = AssistantVisualState.STOPPED
            return
        }
        if (lastError != null) {
            _assistantStatus.value = AssistantStatus.ERROR
            _statusMessage.value = lastError
            _visualState.value = AssistantVisualState.IDLE
            return
        }
        if (hasConfiguredCloudProvider()) {
            _assistantStatus.value = AssistantStatus.IDLE
            _statusMessage.value = "App running · local engine ready · cloud configured (reachability not checked)"
        } else {
            // Honest state: no cloud provider available/configured; local offline engine still works.
            _assistantStatus.value = AssistantStatus.OFFLINE
            _statusMessage.value = "Offline local mode (no cloud provider configured)"
        }
        _visualState.value = AssistantVisualState.IDLE
    }

    fun sendMessage(rawText: String, speakResponse: Boolean = false) {
        val text = rawText.trim()
        if (text.isEmpty()) return

        viewModelScope.launch {
            try {
                val command = LocalCommandParser.parse(text)
                if (guardian.isEmergencyStopped() && command !is LocalCommand.Resume) {
                    _statusMessage.value = "Emergency stop active · resume explicitly to send or run commands"
                    return@launch
                }
                val correlationId = ItachiRepository.newId("corr")
                repository.addMessage(role = "user", content = text, provider = "Owner")

                when (command) {
                    is LocalCommand.EmergencyStop -> {
                        triggerEmergencyStop()
                        addAssistantMessage("Emergency stop activated. All actions halted.", "Guardian", speakResponse)
                        return@launch
                    }
                    is LocalCommand.Resume -> {
                        resetEmergencyStop()
                        addAssistantMessage("Emergency stop cleared. ITACHI resumed.", "Guardian", speakResponse)
                        return@launch
                    }
                    is LocalCommand.Status -> {
                        _assistantStatus.value = AssistantStatus.PROCESSING
                        _statusMessage.value = "Collecting local status"
                        val memCount = repository.getRecentMemories(100).size
                        val activeTasks = repository.getActiveTasks().size
                        val configured = _providerConfigs.value.values
                            .filter { it.providerId != ProviderId.OFFLINE && it.enabled && it.freeTierConfirmed && it.apiKey.isNotBlank() }
                            .joinToString(", ") { it.providerId.displayName }
                            .ifBlank { "None (Offline Local Engine only)" }
                        val reply = buildString {
                            append("**ITACHI Status**\n")
                            append("• Emergency Stop: ${if (guardian.isEmergencyStopped()) "ACTIVE" else "OFF"}\n")
                            append("• Autonomy Mode: ${_autonomyMode.value.name}\n")
                            append("• Language: ${_voiceLanguage.value.label}\n")
                            append("• Paid-model routing: blocked by app policy; provider billing is not visible or controlled here\n")
                            append("• Memories Stored: $memCount\n")
                            append("• Active Tasks: $activeTasks\n")
                            append("• Active Cloud Providers: $configured")
                        }
                        addAssistantMessage(reply, "Guardian", speakResponse)
                        refreshStatusAfterIdle()
                        return@launch
                    }
                    is LocalCommand.Help -> {
                        val helpText = buildString {
                            append("**Offline Commands (INR 0)**\n")
                            append("• `remember <note>` / `yaad rakho <note>`\n")
                            append("• `what do you remember` / `kya yaad hai`\n")
                            append("• `add task <title>`\n")
                            append("• `list tasks`\n")
                            append("• `status`\n")
                            append("• `stop` / `resume`\n\n")
                            append("Other messages can route to enabled, owner-attested free-tier providers (Gemini → Groq → OpenRouter Free Models Router → Offline). The app cannot verify external billing.")
                        }
                        addAssistantMessage(helpText, ProviderId.OFFLINE.displayName, speakResponse)
                        refreshStatusAfterIdle()
                        return@launch
                    }
                    is LocalCommand.ListMemories -> {
                        val list = repository.getRecentMemories(20)
                        val reply = if (list.isEmpty()) {
                            "No memories saved yet. Try: `remember my preferred language is Hinglish`"
                        } else {
                            "Saved memories (${list.size}):\n" + list.joinToString("\n") { "• [${it.category}] ${it.text}" }
                        }
                        addAssistantMessage(reply, "Room Memory", speakResponse)
                        refreshStatusAfterIdle()
                        return@launch
                    }
                    is LocalCommand.ListTasks -> {
                        val list = repository.getActiveTasks()
                        val reply = if (list.isEmpty()) {
                            "No active tasks. Try: `add task Test Gemini free API key`"
                        } else {
                            "Active tasks (${list.size}):\n" + list.joinToString("\n") { "• [${it.state}] ${it.title}" }
                        }
                        addAssistantMessage(reply, "Room Tasks", speakResponse)
                        refreshStatusAfterIdle()
                        return@launch
                    }
                    is LocalCommand.Remember -> {
                        val decision = guardian.evaluate(
                            ActionProposal(
                                id = ItachiRepository.newId("prop"),
                                action = ActionKind.MEMORY_SAVE,
                                target = "memories",
                                scope = "local_db",
                                correlationId = correlationId
                            ),
                            _autonomyMode.value
                        )
                        when (decision) {
                            is PermissionDecision.Allowed -> {
                                repository.saveMemory(command.text, command.category, correlationId)
                                addAssistantMessage("Saved to memory (${command.category.name}): \"${command.text}\"", "Room Memory", speakResponse)
                            }
                            is PermissionDecision.Denied -> {
                                repository.logAudit(correlationId, "memory.save", "memories", AuditResult.DENIED, decision.reason)
                                addAssistantMessage("Blocked: ${decision.reason}", "Guardian", speakResponse)
                            }
                            is PermissionDecision.ApprovalRequired -> {
                                repository.logAudit(correlationId, "memory.save", "memories", AuditResult.APPROVAL_REQUESTED, decision.reason)
                                addAssistantMessage("Approval needed (${_autonomyMode.value.name} mode): ${decision.reason}", "Guardian", speakResponse)
                            }
                        }
                        refreshStatusAfterIdle()
                        return@launch
                    }
                    is LocalCommand.AddTask -> {
                        val decision = guardian.evaluate(
                            ActionProposal(
                                id = ItachiRepository.newId("prop"),
                                action = ActionKind.TASK_CREATE,
                                target = "tasks",
                                scope = "local_db",
                                correlationId = correlationId
                            ),
                            _autonomyMode.value
                        )
                        when (decision) {
                            is PermissionDecision.Allowed -> {
                                repository.createTask(command.title, correlationId = correlationId)
                                addAssistantMessage("Task added: \"${command.title}\"", "Room Tasks", speakResponse)
                            }
                            is PermissionDecision.Denied -> {
                                repository.logAudit(correlationId, "task.create", "tasks", AuditResult.DENIED, decision.reason)
                                addAssistantMessage("Blocked: ${decision.reason}", "Guardian", speakResponse)
                            }
                            is PermissionDecision.ApprovalRequired -> {
                                repository.logAudit(correlationId, "task.create", "tasks", AuditResult.APPROVAL_REQUESTED, decision.reason)
                                addAssistantMessage("Approval needed (${_autonomyMode.value.name} mode): ${decision.reason}", "Guardian", speakResponse)
                            }
                        }
                        refreshStatusAfterIdle()
                        return@launch
                    }
                    LocalCommand.None -> Unit
                }

                // Route to AI providers (guarded by Guardian)
                val decision = guardian.evaluate(
                    ActionProposal(
                        id = ItachiRepository.newId("prop"),
                        action = ActionKind.PROVIDER_CALL,
                        target = "ai_router",
                        scope = "free_tier_chat",
                        correlationId = correlationId
                    ),
                    _autonomyMode.value
                )
                if (decision is PermissionDecision.Denied) {
                    repository.logAudit(correlationId, "provider.call", "ai_router", AuditResult.DENIED, decision.reason)
                    addAssistantMessage(decision.reason, "Guardian", speakResponse)
                    refreshStatusAfterIdle(lastError = decision.reason)
                    return@launch
                }

                _visualState.value = AssistantVisualState.THINKING
                _assistantStatus.value = AssistantStatus.THINKING
                _statusMessage.value = "Routing request"
                try {
                    val recentMemories = repository.getRecentMemories(8)
                    val recentHistory = repository.getRecentMessages(8)
                        .filter { it.role == "user" || it.role == "assistant" }
                        .dropLast(1) // Exclude current user message
                        .map { AiTurn(it.role, it.content) }

                    val systemPrompt = buildString {
                        append("You are ITACHI, a concise, helpful Android-native personal AI assistant. ")
                        append("Preferred user language: ${_voiceLanguage.value.label}. ")
                        append("Respond naturally in English, Hindi, or Hinglish matching the user's style. ")
                        append("Never invent actions you did not perform. ITACHI blocks paid-model routing but cannot verify or cap external provider charges.")
                        if (recentMemories.isNotEmpty()) {
                            append("\n\nOwner's saved memories:\n")
                            recentMemories.forEach { append("- [${it.category}] ${it.text}\n") }
                        }
                    }

                    _assistantStatus.value = AssistantStatus.PROCESSING
                    _statusMessage.value = "Waiting for provider response"

                    currentCoroutineContext().ensureActive()
                    if (guardian.isEmergencyStopped()) throw CancellationException("Emergency stop active")
                    val requestJob = currentCoroutineContext()[Job]
                    activeProviderRequest = requestJob
                    val response = try {
                        router.route(
                            request = AiRequest(
                                systemPrompt = systemPrompt,
                                history = recentHistory,
                                userMessage = text
                            ),
                            configLookup = { keyStore.getProviderConfig(it) },
                            onAttemptFailed = { providerId, msg ->
                                repository.logAudit(
                                    correlationId = correlationId,
                                    action = "provider.fallback",
                                    target = providerId.name,
                                    result = AuditResult.FAILED,
                                    evidence = msg.take(220)
                                )
                            }
                        )
                    } finally {
                        if (activeProviderRequest === requestJob) activeProviderRequest = null
                    }

                    _activeProviderLabel.value = "${response.providerId.displayName} (${response.model})"
                    val content = if (response.fallbackNote != null && response.providerId != ProviderId.OFFLINE) {
                        "${response.text}\n\n_(${response.fallbackNote})_"
                    } else {
                        response.text
                    }
                    addAssistantMessage(content, "${response.providerId.displayName} · ${response.model}", speakResponse)
                    repository.logAudit(
                        correlationId = correlationId,
                        action = "provider.call",
                        target = response.providerId.name,
                        result = AuditResult.SUCCESS,
                        evidence = "Responded using ${response.model}"
                    )

                    // Reflect real outcome: offline fallback means no cloud provider was actually used.
                    if (response.providerId == ProviderId.OFFLINE) {
                        val hadCloudConfigured = hasConfiguredCloudProvider()
                        if (hadCloudConfigured) {
                            refreshStatusAfterIdle(lastError = "Cloud providers failed; offline fallback used")
                        } else {
                            _assistantStatus.value = AssistantStatus.OFFLINE
                            _statusMessage.value = "Offline local mode (no cloud provider configured)"
                            _visualState.value = AssistantVisualState.IDLE
                        }
                    } else {
                        _assistantStatus.value = AssistantStatus.ONLINE
                        _statusMessage.value = "Last response: ${response.providerId.displayName}"
                        _visualState.value = AssistantVisualState.IDLE
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    repository.logAudit(
                        correlationId = correlationId,
                        action = "provider.call",
                        target = "ai_router",
                        result = AuditResult.FAILED,
                        evidence = "Request failed after provider fallback."
                    )
                    addAssistantMessage(
                        "I couldn't complete that request. The configured providers may be unavailable; try again later or use an offline command.",
                        "System",
                        speakResponse
                    )
                    refreshStatusAfterIdle(lastError = "Request failed · offline commands remain available")
                } finally {
                    if (guardian.isEmergencyStopped()) {
                        _assistantStatus.value = AssistantStatus.OFFLINE
                        _statusMessage.value = "Emergency stop active"
                        _visualState.value = AssistantVisualState.STOPPED
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } finally {
                if (speakResponse) _voiceOutputEvents.tryEmit(VoiceOutputEvent.RequestFinished)
            }
        }
    }

    private suspend fun addAssistantMessage(content: String, provider: String, speakResponse: Boolean) {
        repository.addMessage("assistant", content, provider)
        if (speakResponse) _voiceOutputEvents.tryEmit(VoiceOutputEvent.Speak(content))
    }

    fun addMemory(text: String, category: MemoryCategory = MemoryCategory.NOTE) {
        if (text.isBlank()) return
        viewModelScope.launch { repository.saveMemory(text, category) }
    }

    fun deleteMemory(id: String) {
        viewModelScope.launch { repository.deleteMemory(id) }
    }

    fun addTask(title: String) {
        if (title.isBlank()) return
        viewModelScope.launch { repository.createTask(title) }
    }

    fun toggleTaskDone(task: TaskEntity) {
        val next = if (task.state == TaskState.SUCCEEDED.name) TaskState.QUEUED else TaskState.SUCCEEDED
        viewModelScope.launch { repository.updateTaskState(task.id, next) }
    }

    fun deleteTask(id: String) {
        viewModelScope.launch { repository.deleteTask(id) }
    }

    fun saveProviderConfig(config: ProviderConfig) {
        keyStore.saveProviderConfig(config)
        _providerConfigs.value = loadProviderConfigs()
        router.clearCooldowns()
        refreshStatusAfterIdle()
        viewModelScope.launch {
            repository.logAudit(
                correlationId = ItachiRepository.newId("corr"),
                action = "provider.config",
                target = config.providerId.name,
                result = AuditResult.SUCCESS,
                evidence = "Updated config (enabled=${config.enabled}, freeConfirmed=${config.freeTierConfirmed}, hasKey=${config.apiKey.isNotBlank()}, model=${config.model})"
            )
        }
    }

    fun setAutonomyMode(mode: AutonomyMode) {
        keyStore.setAutonomyMode(mode)
        _autonomyMode.value = mode
    }

    fun setVoiceLanguage(language: VoiceLanguage) {
        keyStore.setVoiceLanguage(language)
        _voiceLanguage.value = language
    }

    fun triggerEmergencyStop() {
        guardian.triggerEmergencyStop()
        activeProviderRequest?.cancel(CancellationException("Emergency stop activated by owner"))
        activeProviderRequest = null
        _emergencyStopped.value = true
        _visualState.value = AssistantVisualState.STOPPED
        viewModelScope.launch {
            repository.logAudit(
                correlationId = ItachiRepository.newId("corr"),
                action = "guardian.stop",
                target = "system",
                result = AuditResult.BLOCKED,
                evidence = "Emergency stop triggered by owner."
            )
        }
    }

    fun resetEmergencyStop() {
        guardian.resetEmergencyStop()
        _emergencyStopped.value = false
        _visualState.value = AssistantVisualState.IDLE
        viewModelScope.launch {
            repository.logAudit(
                correlationId = ItachiRepository.newId("corr"),
                action = "guardian.resume",
                target = "system",
                result = AuditResult.SUCCESS,
                evidence = "Emergency stop cleared by owner."
            )
        }
    }

    class Factory(
        private val repository: ItachiRepository,
        private val keyStore: ApiKeyStore,
        private val guardian: Guardian,
        private val router: AiProviderRouter
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ItachiViewModel(repository, keyStore, guardian, router) as T
        }
    }
}
