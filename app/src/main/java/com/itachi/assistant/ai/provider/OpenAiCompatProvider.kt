package com.itachi.assistant.ai.provider

import com.itachi.assistant.core.model.ProviderConfig
import com.itachi.assistant.core.model.ProviderDefaults
import com.itachi.assistant.core.model.ProviderId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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

    override suspend fun generate(request: AiRequest, config: ProviderConfig): AiResponse =
        withContext(Dispatchers.IO) {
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

            client.newCall(builder.build()).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw ProviderException(
                        providerId = providerId,
                        httpCode = resp.code,
                        message = "${providerId.displayName} HTTP ${resp.code}: ${body.take(240)}"
                    )
                }

                val root = json.parseToJsonElement(body).jsonObject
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
}
