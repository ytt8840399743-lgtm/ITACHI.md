package com.itachi.assistant

import com.itachi.assistant.ai.provider.AiRequest
import com.itachi.assistant.ai.provider.OpenAiCompatProvider
import com.itachi.assistant.ai.provider.ProviderException
import com.itachi.assistant.core.model.ProviderConfig
import com.itachi.assistant.core.model.ProviderDefaults
import com.itachi.assistant.core.model.ProviderId
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class OpenAiCompatProviderTest {
    private fun config(model: String = ProviderDefaults.OPENROUTER_MODEL) = ProviderConfig(
        providerId = ProviderId.OPENROUTER,
        apiKey = "unit-test-secret",
        model = model,
        enabled = true,
        freeTierConfirmed = true
    )

    private fun fakeClient(code: Int, body: String, onRequest: (Request) -> Unit = {}): OkHttpClient =
        OkHttpClient.Builder().addInterceptor { chain ->
            onRequest(chain.request())
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(code)
                .message("test response")
                .body(body.toResponseBody())
                .build()
        }.build()

    @Test
    fun openRouterRejectsPaidAndUnreviewedModelsBeforeNetworkRequest() = runTest {
        var networkRequests = 0
        val provider = OpenAiCompatProvider(
            providerId = ProviderId.OPENROUTER,
            endpointUrl = "https://openrouter.ai/api/v1/chat/completions",
            defaultModel = ProviderDefaults.OPENROUTER_MODEL,
            client = fakeClient(200, "{}") { networkRequests++ }
        )

        listOf("openai/gpt-4o", "vendor/model:free", "openrouter/free:free").forEach { model ->
            try {
                provider.generate(AiRequest("sys", emptyList(), "hi"), config(model))
                fail("Expected '$model' to be blocked")
            } catch (e: ProviderException) {
                assertTrue(e.message.contains("verified free-model allowlist"))
            }
        }
        assertEquals(0, networkRequests)
    }

    @Test
    fun onlyExactReviewedProviderModelIdsAreAllowed() {
        assertTrue(ProviderDefaults.isAllowed(ProviderId.OPENROUTER, "openrouter/free"))
        assertFalse(ProviderDefaults.isAllowed(ProviderId.OPENROUTER, "vendor/model:free"))
        assertFalse(ProviderDefaults.isAllowed(ProviderId.OPENROUTER, "openrouter/free:free"))
        assertTrue(ProviderDefaults.isAllowed(ProviderId.GROQ, "openai/gpt-oss-20b"))
        assertFalse(ProviderDefaults.isAllowed(ProviderId.GROQ, "llama-3.3-70b-versatile"))
        assertTrue(ProviderDefaults.isAllowed(ProviderId.GEMINI, "gemini-3.5-flash-lite"))
        assertFalse(ProviderDefaults.isAllowed(ProviderId.GEMINI, "gemini-2.0-flash"))
    }

    @Test
    fun openRouterUsesAuthorizationHeaderAndExactPinnedEndpoint() = runTest {
        var capturedRequest: Request? = null
        val provider = OpenAiCompatProvider(
            providerId = ProviderId.OPENROUTER,
            endpointUrl = "https://openrouter.ai/api/v1/chat/completions",
            defaultModel = ProviderDefaults.OPENROUTER_MODEL,
            client = fakeClient(200, """{"choices":[{"message":{"content":"ok"}}]}""") {
                capturedRequest = it
            }
        )

        val response = provider.generate(AiRequest("sys", emptyList(), "hi"), config())
        assertEquals("ok", response.text)
        assertEquals("Bearer unit-test-secret", capturedRequest?.header("Authorization"))
        assertNull(capturedRequest?.url?.query)
        assertFalse(capturedRequest!!.url.toString().contains("unit-test-secret"))
    }

    @Test
    fun rawServerBodyDoesNotAppearInProviderError() = runTest {
        val privateText = "unit-test-server-body-secret"
        val provider = OpenAiCompatProvider(
            providerId = ProviderId.OPENROUTER,
            endpointUrl = "https://openrouter.ai/api/v1/chat/completions",
            defaultModel = ProviderDefaults.OPENROUTER_MODEL,
            client = fakeClient(401, "{\"error\":\"$privateText\"}")
        )

        try {
            provider.generate(AiRequest("sys", emptyList(), "hi"), config())
            fail("Expected authentication failure")
        } catch (e: ProviderException) {
            assertEquals(401, e.httpCode)
            assertFalse(e.message.contains(privateText))
            assertTrue(e.message.contains("authentication failed"))
        }
    }

    @Test
    fun rejectsUnpinnedEndpointBeforeNetworkRequest() = runTest {
        var networkRequests = 0
        val provider = OpenAiCompatProvider(
            providerId = ProviderId.OPENROUTER,
            endpointUrl = "http://example.invalid/chat/completions",
            defaultModel = ProviderDefaults.OPENROUTER_MODEL,
            client = fakeClient(200, "{}") { networkRequests++ }
        )
        try {
            provider.generate(AiRequest("sys", emptyList(), "hi"), config())
            fail("Expected endpoint rejection")
        } catch (e: ProviderException) {
            assertTrue(e.message.contains("untrusted provider endpoint"))
        }
        assertEquals(0, networkRequests)
    }
}
