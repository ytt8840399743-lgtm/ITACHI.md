package com.itachi.assistant.ai.provider

import com.itachi.assistant.core.model.ProviderConfig
import com.itachi.assistant.core.model.ProviderDefaults
import com.itachi.assistant.core.model.ProviderId
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class OpenAiCompatProvider(
    override val providerId: ProviderId,
    private val endpointUrl: String,
    private val defaultModel: String,
    private val client: OkHttpClient,
    private val json: Json = Json { ignoreUnknownKeys = true }
) : AiProvider {

    override suspend fun generate(request: AiRequest, config: ProviderConfig): AiResponse {
            val expectedEndpoint = when (providerId) {
                ProviderId.GROQ -> "https://api.groq.com/openai/v1/chat/completions"
                ProviderId.OPENROUTER -> "https://openrouter.ai/api/v1/chat/completions"
                else -> throw ProviderException(providerId, message = "This provider does not support this API endpoint.")
            }
            if (endpointUrl != expectedEndpoint) {
                throw ProviderException(providerId, message = "Blocked untrusted provider endpoint.")
            }
            if (config.apiKey.isBlank()) {
                throw ProviderException(providerId, message = "${providerId.displayName} API key not configured.")
            }

            val model = config.model.ifBlank { defaultModel }.trim()
            if (!ProviderDefaults.isAllowed(providerId, model)) {
                throw ProviderException(
                    providerId = providerId,
                    message = "Blocked by INR 0 guard: ${providerId.displayName} model '$model' is not in the verified free-model allowlist."
                )
            }

            val messages = buildJsonArray {
                if (request.systemPrompt.isNotBlank()) {
                    addJsonObject {
                        put("role", "system")
                        put("content", request.systemPrompt)
                    }
                }
                request.history.forEach { turn ->
                    addJsonObject {
                        put("role", if (turn.role == "assistant") "assistant" else "user")
                        put("content", turn.content)
                    }
                }
                addJsonObject {
                    put("role", "user")
                    put("content", request.userMessage)
                }
            }

            val payload = buildJsonObject {
                put("model", model)
                put("messages", messages)
                put("temperature", 0.6)
                put("max_tokens", 1024)
            }

            val builder = Request.Builder()
                .url(endpointUrl)
                .header("Authorization", "Bearer ${config.apiKey}")
                .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))

            if (providerId == ProviderId.OPENROUTER) {
                builder.header("X-Title", "ITACHI Android")
            }

            return client.newCall(builder.build()).awaitResponse().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw ProviderException(
                        providerId = providerId,
                        httpCode = resp.code,
                        message = "${providerId.displayName} HTTP ${resp.code}: ${safeErrorSummary(resp.code)}"
                    )
                }

                val root = try {
                    json.parseToJsonElement(body).jsonObject
                } catch (_: SerializationException) {
                    throw ProviderException(providerId, httpCode = resp.code, message = "${providerId.displayName} returned an invalid response.")
                } catch (_: IllegalArgumentException) {
                    throw ProviderException(providerId, httpCode = resp.code, message = "${providerId.displayName} returned an invalid response.")
                }
                val text = root["choices"]
                    ?.jsonArray
                    ?.firstOrNull()
                    ?.jsonObject
                    ?.get("message")
                    ?.jsonObject
                    ?.get("content")
                    ?.jsonPrimitive
                    ?.content
                    ?.trim()

                if (text.isNullOrBlank()) {
                    throw ProviderException(providerId, message = "${providerId.displayName} returned empty response.")
                }

                AiResponse(providerId = providerId, model = model, text = text)
            }
    }

    private fun safeErrorSummary(code: Int): String {
        // Never expose raw provider bodies; they can contain echoed prompts or other sensitive data.
        return when {
            code == 400 -> "request rejected; check model and configuration"
            code == 401 -> "authentication failed"
            code == 403 -> "permission denied"
            code == 429 -> "rate limit reached"
            code in 500..599 -> "provider service unavailable"
            else -> "request rejected"
        }
    }
}
