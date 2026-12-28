package com.itachi.assistant.ai.router

import com.itachi.assistant.ai.provider.AiProvider
import com.itachi.assistant.ai.provider.AiRequest
import com.itachi.assistant.ai.provider.AiResponse
import com.itachi.assistant.ai.provider.ProviderException
import com.itachi.assistant.core.model.ProviderConfig
import com.itachi.assistant.core.model.ProviderId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.IOException
import java.net.SocketTimeoutException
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
        val failures = mutableListOf<String>()

        for (provider in providers) {
            try {
                currentCoroutineContext().ensureActive()
                val config = configLookup(provider.providerId)
                if (provider.providerId != ProviderId.OFFLINE) {
                    if (!config.enabled || !config.freeTierConfirmed || config.apiKey.isBlank()) continue
                    val blockedUntil = cooldownUntil[provider.providerId] ?: 0L
                    if (clock() < blockedUntil) {
                        failures.add("${provider.providerId.displayName} is cooling down after a recent failure.")
                        continue
                    }
                }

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
                // Throttling and any 5xx response get a bounded cooldown; no retry loop is run.
                if (e.httpCode == 429 || (e.httpCode != null && e.httpCode in 500..599)) {
                    cooldownUntil[provider.providerId] = clock() + cooldownMs
                }
                val msg = safeProviderFailure(provider.providerId, e.httpCode)
                failures.add(msg)
                recordFailure(provider.providerId, msg, onAttemptFailed)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (e is IOException) cooldownUntil[provider.providerId] = clock() + cooldownMs
                val msg = when (e) {
                    is SocketTimeoutException -> "${provider.providerId.displayName}: request timed out."
                    is IOException -> "${provider.providerId.displayName}: network connection failed."
                    else -> "${provider.providerId.displayName}: request could not be completed."
                }
                failures.add(msg)
                recordFailure(provider.providerId, msg, onAttemptFailed)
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

    private fun safeProviderFailure(providerId: ProviderId, code: Int?): String = when {
        code == 401 -> "${providerId.displayName}: authentication failed (HTTP 401)."
        code == 403 -> "${providerId.displayName}: access denied (HTTP 403)."
        code == 429 -> "${providerId.displayName}: rate limit reached (HTTP 429)."
        code != null && code in 500..599 -> "${providerId.displayName}: service unavailable (HTTP $code)."
        code != null -> "${providerId.displayName}: request rejected (HTTP $code)."
        else -> "${providerId.displayName}: request failed or configuration was rejected."
    }

    private suspend fun recordFailure(
        providerId: ProviderId,
        message: String,
        callback: suspend (ProviderId, String) -> Unit
    ) {
        try {
            callback(providerId, message)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Audit storage failure must not prevent the next eligible provider attempt.
        }
    }
}
