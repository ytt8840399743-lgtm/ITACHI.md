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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
        val router = AiProviderRouter(
            providers = listOf(
                FakeProvider(ProviderId.GEMINI) { throw ProviderException(ProviderId.GEMINI, 429, "Rate limited") },
                FakeProvider(ProviderId.GROQ) { AiResponse(ProviderId.GROQ, "llama", "Groq ok") },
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

        now += 1_000L
        val second = router.route(
            request = AiRequest("sys", emptyList(), "hi again"),
            configLookup = { id -> cfg(id) }
        )
        assertEquals(ProviderId.GROQ, second.providerId)

        now += 120_000L
        val third = router.route(
            request = AiRequest("sys", emptyList(), "third"),
            configLookup = { id -> cfg(id) }
        )
        assertEquals(ProviderId.GROQ, third.providerId)
    }

    @Test
    fun cancellationIsPropagatedInsteadOfFallingBack() = runTest {
        val cancelled = CancellationException("owner stopped request")
        val router = AiProviderRouter(
            providers = listOf(
                FakeProvider(ProviderId.GEMINI) { throw cancelled },
                OfflineFallbackProvider()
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
    }
}
