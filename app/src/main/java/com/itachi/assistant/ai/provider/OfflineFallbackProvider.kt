package com.itachi.assistant.ai.provider

import com.itachi.assistant.core.model.ProviderConfig
import com.itachi.assistant.core.model.ProviderId

class OfflineFallbackProvider : AiProvider {
    override val providerId: ProviderId = ProviderId.OFFLINE

    override suspend fun generate(request: AiRequest, config: ProviderConfig): AiResponse {
        val text = buildString {
            append("No cloud AI provider is currently active (Offline Mode — INR 0).\n\n")
            append("You can still use local commands right now:\n")
            append("• `remember <note>` or `yaad rakho <note>` — save to local memory\n")
            append("• `what do you remember` — view saved memories\n")
            append("• `add task <title>` — add a task\n")
            append("• `list tasks` — view active tasks\n")
            append("• `status` — system & safety status\n")
            append("• `stop` / `resume` — emergency stop toggle\n\n")
            append("Remote chat is optional. In **Settings**, configure an exact allowlisted provider model and attest to a no-cost account setup only if you have verified it. ITACHI cannot check or cap provider charges; keep billing disabled and leave uncertain routes off.")
        }
        return AiResponse(
            providerId = ProviderId.OFFLINE,
            model = "local-rule-engine",
            text = text
        )
    }
}
