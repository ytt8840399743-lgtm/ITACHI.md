package com.itachi.assistant

import com.itachi.assistant.ai.provider.AiProvider
import com.itachi.assistant.ai.provider.AiRequest
import com.itachi.assistant.ai.provider.AiResponse
import com.itachi.assistant.ai.provider.OfflineFallbackProvider
import com.itachi.assistant.ai.provider.ProviderException
import com.itachi.assistant.ai.router.AiProviderRouter
import com.itachi.assistant.core.model.ProviderConfig
import com.itachi.assistant.core.model.ProviderId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import java.io.IOException
import java.net.SocketTimeoutException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class AiProviderRouterTest {

    private class FakeProvider(
        override val providerId: ProviderId,
        private val behavior: () -> AiResponse
    ) : AiProvider {
        override suspend fun generate(request: AiRequest, config: ProviderConfig): AiResponse = behavior()
    }

    private fun cfg(
        id: ProviderId,
        enabled: Boolean = true,
        freeConfirmed: Boolean = true,
        key: String = "test-key"
    ) = ProviderConfig(id, key, "model", enabled, freeConfirmed)

    @Test
    fun skipsUnconfirmedFreeTierAndFallsBackOn429() = runTest {
        val router = AiProviderRouter(
            providers = listOf(
                FakeProvider(ProviderId.GEMINI) { throw ProviderException(ProviderId.GEMINI, 429, "Rate limited") },
                FakeProvider(ProviderId.GROQ) { AiResponse(ProviderId.GROQ, "llama", "Hello from Groq") },
                OfflineFallbackProvider()
            )
        )

        val response = router.route(
            request = AiRequest("sys", emptyList(), "hi"),
            configLookup = { id ->
                when (id) {
                    ProviderId.GEMINI -> cfg(ProviderId.GEMINI)
                    ProviderId.GROQ -> cfg(ProviderId.GROQ)
                    else -> cfg(id, enabled = false, key = "")
                }
            }
        )

        assertEquals(ProviderId.GROQ, response.providerId)
        assertEquals("Hello from Groq", response.text)
        assertNotNull(response.fallbackNote)
    }

    @Test
    fun skipsProvidersWithoutFreeTierConfirmation() = runTest {
        val router = AiProviderRouter(
            providers = listOf(
                FakeProvider(ProviderId.GEMINI) { AiResponse(ProviderId.GEMINI, "gem", "Should not run") },
                OfflineFallbackProvider()
            )
        )

        val response = router.route(
            request = AiRequest("sys", emptyList(), "hi"),
            configLookup = { id ->
                if (id == ProviderId.GEMINI) cfg(id, freeConfirmed = false)
                else cfg(id, enabled = true, freeConfirmed = true, key = "")
            }
        )

        assertEquals(ProviderId.OFFLINE, response.providerId)
    }

    @Test
    fun fallsBackOn503ServerError() = runTest {
        val router = AiProviderRouter(
            providers = listOf(
                FakeProvider(ProviderId.GEMINI) { throw ProviderException(ProviderId.GEMINI, 503, "Service unavailable") },
                FakeProvider(ProviderId.GROQ) { AiResponse(ProviderId.GROQ, "llama", "Recovered via Groq") },
                OfflineFallbackProvider()
            )
        )

        val response = router.route(
            request = AiRequest("sys", emptyList(), "hi"),
            configLookup = { id -> cfg(id) }
        )

        assertEquals(ProviderId.GROQ, response.providerId)
        assertEquals("Recovered via Groq", response.text)
        assertNotNull(response.fallbackNote)
    }

    @Test
    fun skipsProviderOnCooldownThenUsesNext() = runTest {
        var now = 1_000L
        var geminiCalls = 0
        var groqCalls = 0
        val router = AiProviderRouter(
            providers = listOf(
                FakeProvider(ProviderId.GEMINI) {
                    geminiCalls++
                    throw ProviderException(ProviderId.GEMINI, 503, "Service unavailable")
                },
                FakeProvider(ProviderId.GROQ) {
                    groqCalls++
                    AiResponse(ProviderId.GROQ, "llama", "Groq ok")
                },
                OfflineFallbackProvider()
            ),
            cooldownMs = 60_000L,
            clock = { now }
        )

        val first = router.route(
            request = AiRequest("sys", emptyList(), "hi"),
            configLookup = { id -> cfg(id) }
        )
        assertEquals(ProviderId.GROQ, first.providerId)
        assertEquals(1, geminiCalls)
        assertEquals(1, groqCalls)

        now += 1_000L
        val second = router.route(
            request = AiRequest("sys", emptyList(), "hi again"),
            configLookup = { id -> cfg(id) }
        )
        assertEquals(ProviderId.GROQ, second.providerId)
        assertEquals("Provider in 503 cooldown should be skipped", 1, geminiCalls)
        assertEquals(2, groqCalls)

        now += 120_000L
        val third = router.route(
            request = AiRequest("sys", emptyList(), "third"),
            configLookup = { id -> cfg(id) }
        )
        assertEquals(ProviderId.GROQ, third.providerId)
        assertEquals("Provider should recover after cooldown", 2, geminiCalls)
        assertEquals(3, groqCalls)
    }

    @Test
    fun authenticationErrorsAndNetworkFailureFallBackWithoutLeakingProviderText() = runTest {
        var geminiCalls = 0
        var groqCalls = 0
        val router = AiProviderRouter(
            providers = listOf(
                FakeProvider(ProviderId.GEMINI) {
                    geminiCalls++
                    throw ProviderException(ProviderId.GEMINI, 401, "contains-private-response")
                },
                FakeProvider(ProviderId.GROQ) {
                    groqCalls++
                    throw IOException("contains-private-network-detail")
                },
                OfflineFallbackProvider()
            )
        )
        val failures = mutableListOf<String>()
        val response = router.route(
            request = AiRequest("sys", emptyList(), "hi"),
            configLookup = { cfg(it) },
            onAttemptFailed = { _, message -> failures += message }
        )

        assertEquals(ProviderId.OFFLINE, response.providerId)
        assertEquals(1, geminiCalls)
        assertEquals(1, groqCalls)
        assertTrue(failures.any { it.contains("authentication failed") })
        assertTrue(failures.any { it.contains("network connection failed") })
        assertTrue(failures.none { it.contains("contains-private") })
    }

    @Test
    fun auditCallbackFailureDoesNotPreventFallback() = runTest {
        var groqCalls = 0
        val router = AiProviderRouter(
            providers = listOf(
                FakeProvider(ProviderId.GEMINI) {
                    throw ProviderException(ProviderId.GEMINI, 429, "rate limit")
                },
                FakeProvider(ProviderId.GROQ) {
                    groqCalls++
                    AiResponse(ProviderId.GROQ, "llama", "Recovered")
                },
                OfflineFallbackProvider()
            )
        )
        val response = router.route(
            request = AiRequest("sys", emptyList(), "hi"),
            configLookup = { cfg(it) },
            onAttemptFailed = { _, _ -> throw IllegalStateException("audit unavailable") }
        )
        assertEquals(ProviderId.GROQ, response.providerId)
        assertEquals(1, groqCalls)
    }

    @Test
    fun timeoutFallsBackWithSanitizedReason() = runTest {
        var groqCalls = 0
        val router = AiProviderRouter(
            providers = listOf(
                FakeProvider(ProviderId.GEMINI) {
                    throw SocketTimeoutException("raw timeout detail")
                },
                FakeProvider(ProviderId.GROQ) {
                    groqCalls++
                    AiResponse(ProviderId.GROQ, "gpt-oss-20b", "Recovered")
                },
                OfflineFallbackProvider()
            )
        )
        val failures = mutableListOf<String>()
        val response = router.route(
            request = AiRequest("sys", emptyList(), "hi"),
            configLookup = { cfg(it) },
            onAttemptFailed = { _, message -> failures += message }
        )
        assertEquals(ProviderId.GROQ, response.providerId)
        assertEquals(1, groqCalls)
        assertTrue(failures.single().contains("request timed out"))
        assertFalse(failures.single().contains("raw timeout detail"))
    }

    @Test
    fun cancellationIsPropagatedInsteadOfFallingBack() = runTest {
        val cancelled = CancellationException("owner stopped request")
        var offlineCalls = 0
        val router = AiProviderRouter(
            providers = listOf(
                FakeProvider(ProviderId.GEMINI) { throw cancelled },
                FakeProvider(ProviderId.OFFLINE) {
                    offlineCalls++
                    AiResponse(ProviderId.OFFLINE, "local", "must not run")
                }
            )
        )

        try {
            router.route(
                request = AiRequest("sys", emptyList(), "hi"),
                configLookup = { id ->
                    if (id == ProviderId.GEMINI) cfg(id)
                    else cfg(id, enabled = true, freeConfirmed = true, key = "")
                }
            )
            fail("Cancellation should propagate")
        } catch (e: CancellationException) {
            assertEquals("owner stopped request", e.message)
        }
        assertEquals(0, offlineCalls)
    }
}
