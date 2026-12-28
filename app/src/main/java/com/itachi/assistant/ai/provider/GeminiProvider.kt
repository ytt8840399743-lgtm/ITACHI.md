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
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class GeminiProvider(
    private val client: OkHttpClient,
    private val json: Json = Json { ignoreUnknownKeys = true }
) : AiProvider {

    override val providerId: ProviderId = ProviderId.GEMINI

    override suspend fun generate(request: AiRequest, config: ProviderConfig): AiResponse {
            if (config.apiKey.isBlank()) {
                throw ProviderException(providerId, message = "Gemini API key not configured.")
            }

            val model = config.model.ifBlank { ProviderDefaults.GEMINI_MODEL }
            if (!ProviderDefaults.isAllowed(providerId, model)) {
                throw ProviderException(
                    providerId = providerId,
                    message = "Blocked by INR 0 guard: Gemini model '$model' is not in the verified free-model allowlist."
                )
            }
            val url =
                "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent"

            val contents = buildJsonArray {
                request.history.forEach { turn ->
                    addJsonObject {
                        put("role", if (turn.role == "assistant") "model" else "user")
                        put("parts", buildJsonArray {
                            addJsonObject { put("text", turn.content) }
                        })
                    }
                }
                addJsonObject {
                    put("role", "user")
                    put("parts", buildJsonArray {
                        addJsonObject { put("text", request.userMessage) }
                    })
                }
            }

            val payload = buildJsonObject {
                if (request.systemPrompt.isNotBlank()) {
                    putJsonObject("systemInstruction") {
                        put("parts", buildJsonArray {
                            addJsonObject { put("text", request.systemPrompt) }
                        })
                    }
                }
                put("contents", contents)
                putJsonObject("generationConfig") {
                    put("temperature", 0.6)
                    put("maxOutputTokens", 1024)
                }
            }

            val httpReq = Request.Builder()
                .url(url)
                .header("x-goog-api-key", config.apiKey) // keep key out of URL/query logs
                .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            return client.newCall(httpReq).awaitResponse().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw ProviderException(
                        providerId = providerId,
                        httpCode = resp.code,
                        message = "Gemini HTTP ${resp.code}: ${safeErrorSummary(resp.code)}"
                    )
                }

                val root = try {
                    json.parseToJsonElement(body).jsonObject
                } catch (_: SerializationException) {
                    throw ProviderException(providerId, httpCode = resp.code, message = "Gemini returned an invalid response.")
                } catch (_: IllegalArgumentException) {
                    throw ProviderException(providerId, httpCode = resp.code, message = "Gemini returned an invalid response.")
                }
                val answerParts = root["candidates"]
                    ?.jsonArray
                    ?.firstOrNull()
                    ?.jsonObject
                    ?.get("content")
                    ?.jsonObject
                    ?.get("parts")
                    ?.jsonArray
                    .orEmpty()
                val text = answerParts.mapNotNull { part ->
                    val fields = part.jsonObject
                    val isThought = fields["thought"]?.jsonPrimitive?.content == "true"
                    if (isThought) null else fields["text"]?.jsonPrimitive?.content
                }.joinToString("\n").trim()

                if (text.isBlank()) {
                    throw ProviderException(providerId, message = "Gemini returned empty response.")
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
