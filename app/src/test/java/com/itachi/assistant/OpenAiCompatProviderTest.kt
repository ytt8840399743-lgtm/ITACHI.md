package com.itachi.assistant

import com.itachi.assistant.ai.provider.AiRequest
import com.itachi.assistant.ai.provider.OpenAiCompatProvider
import com.itachi.assistant.ai.provider.ProviderException
import com.itachi.assistant.core.model.ProviderConfig
import com.itachi.assistant.core.model.ProviderDefaults
import com.itachi.assistant.core.model.ProviderId
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class OpenAiCompatProviderTest {
    @Test
    fun openRouterRejectsPaidModelBeforeNetworkRequest() = runTest {
        val provider = OpenAiCompatProvider(
            providerId = ProviderId.OPENROUTER,
            endpointUrl = "https://openrouter.ai/api/v1/chat/completions",
            defaultModel = ProviderDefaults.OPENROUTER_MODEL,
            client = OkHttpClient()
        )

        val config = ProviderConfig(
            providerId = ProviderId.OPENROUTER,
            apiKey = "test-key",
            model = "openai/gpt-4o", // paid model - must be blocked
            enabled = true,
            freeTierConfirmed = true
        )

        try {
            provider.generate(AiRequest("sys", emptyList(), "hi"), config)
            fail("Expected ProviderException for paid OpenRouter model")
        } catch (e: ProviderException) {
            assertTrue(e.message.contains("not in the verified free-model allowlist"))
            assertTrue(e.message.contains("INR 0"))
        }
    }

    @Test
    fun onlyVerifiedFreeModelIdsAreAllowed() {
        assertTrue(ProviderDefaults.isAllowed(ProviderId.OPENROUTER, "openrouter/free"))
        assertTrue(ProviderDefaults.isAllowed(ProviderId.OPENROUTER, "vendor/model:free"))
        assertTrue(ProviderDefaults.isAllowed(ProviderId.GROQ, "openai/gpt-oss-20b"))
        assertTrue(ProviderDefaults.isAllowed(ProviderId.GEMINI, "gemini-3.5-flash-lite"))
        assertTrue(!ProviderDefaults.isAllowed(ProviderId.OPENROUTER, "openai/gpt-4o"))
        assertTrue(!ProviderDefaults.isAllowed(ProviderId.GROQ, "llama-3.3-70b-versatile"))
        assertTrue(!ProviderDefaults.isAllowed(ProviderId.GEMINI, "gemini-2.0-flash"))
    }
}
