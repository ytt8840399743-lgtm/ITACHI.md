package com.itachi.assistant.ai.router

import com.itachi.assistant.ai.provider.AiProvider
import com.itachi.assistant.ai.provider.AiRequest
import com.itachi.assistant.ai.provider.AiResponse
import com.itachi.assistant.ai.provider.ProviderException
import com.itachi.assistant.core.model.ProviderConfig
import com.itachi.assistant.core.model.ProviderId
import kotlinx.coroutines.CancellationException
import java.util.concurrent.ConcurrentHashMap

class AiProviderRouter(
    private val providers: List<AiProvider>,
    private val cooldownMs: Long = 60_000L,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    private val cooldownUntil = ConcurrentHashMap<ProviderId, Long>()

    suspend fun route(
        request: AiRequest,
        configLookup: (ProviderId) -> ProviderConfig,
        onAttemptFailed: suspend (ProviderId, String) -> Unit = { _, _ -> }
    ): AiResponse {
        val now = clock()
        val failures = mutableListOf<String>()

        for (provider in providers) {
            val config = configLookup(provider.providerId)

            if (provider.providerId != ProviderId.OFFLINE) {
                if (!config.enabled || !config.freeTierConfirmed || config.apiKey.isBlank()) {
                    continue
                }
                val blockedUntil = cooldownUntil[provider.providerId] ?: 0L
                if (now < blockedUntil) {
                    val reason = "${provider.providerId.displayName} in rate-limit cooldown"
                    failures.add(reason)
                    continue
                }
            }

            try {
                val response = provider.generate(request, config)
                return if (failures.isNotEmpty() && provider.providerId != ProviderId.OFFLINE) {
                    response.copy(fallbackNote = "Fallback used (${failures.joinToString("; ")})")
                } else if (failures.isNotEmpty()) {
                    response.copy(
                        text = "All configured providers failed (${failures.joinToString("; ")}).\n\n${response.text}",
                        fallbackNote = failures.joinToString("; ")
                    )
                } else {
                    response
                }
            } catch (e: ProviderException) {
                // Cool down on rate limits and transient server unavailability (INR 0: avoid retry storms)
                if (e.httpCode in setOf(429, 502, 503, 504)) {
                    cooldownUntil[provider.providerId] = clock() + cooldownMs
                }
                val msg = e.message
                failures.add(msg)
                onAttemptFailed(provider.providerId, msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = "${provider.providerId.displayName} error: ${e.message ?: e::class.simpleName}"
                failures.add(msg)
                onAttemptFailed(provider.providerId, msg)
            }
        }

        // Should never reach here if OfflineFallbackProvider is last
        return AiResponse(
            providerId = ProviderId.OFFLINE,
            model = "local-rule-engine",
            text = "No provider available. Failures: ${failures.joinToString("; ")}",
            fallbackNote = failures.joinToString("; ")
        )
    }

    fun clearCooldowns() {
        cooldownUntil.clear()
    }
}
