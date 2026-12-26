package com.itachi.assistant.ai.provider

import com.itachi.assistant.core.model.ProviderConfig
import com.itachi.assistant.core.model.ProviderId

data class AiTurn(
    val role: String, // "user" | "assistant"
    val content: String
)

data class AiRequest(
    val systemPrompt: String,
    val history: List<AiTurn>,
    val userMessage: String
)

data class AiResponse(
    val providerId: ProviderId,
    val model: String,
    val text: String,
    val fallbackNote: String? = null
)

class ProviderException(
    val providerId: ProviderId,
    val httpCode: Int? = null,
    override val message: String
) : RuntimeException(message)

interface AiProvider {
    val providerId: ProviderId
    suspend fun generate(request: AiRequest, config: ProviderConfig): AiResponse
}
