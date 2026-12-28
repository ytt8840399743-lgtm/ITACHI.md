package com.itachi.assistant

import com.itachi.assistant.ai.provider.AiRequest
import com.itachi.assistant.ai.provider.GeminiProvider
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

class GeminiProviderTest {
    private fun config(model: String = ProviderDefaults.GEMINI_MODEL) = ProviderConfig(
        providerId = ProviderId.GEMINI,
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
    fun authenticatesInHeaderAndUsesPinnedModelPath() = runTest {
        var captured: Request? = null
        val provider = GeminiProvider(
            client = fakeClient(
                200,
                """{"candidates":[{"content":{"parts":[{"text":"hello"}]}}]}"""
            ) { captured = it }
        )

        val response = provider.generate(AiRequest("sys", emptyList(), "hi"), config())
        assertEquals("hello", response.text)
        assertEquals("unit-test-secret", captured?.header("x-goog-api-key"))
        assertTrue(captured!!.url.encodedPath.contains("/models/${ProviderDefaults.GEMINI_MODEL}:generateContent"))
        assertNull(captured?.url?.query)
        assertFalse(captured!!.url.toString().contains("unit-test-secret"))
    }

    @Test
    fun authenticationErrorDoesNotExposeServerBody() = runTest {
        val privateText = "unit-test-server-body-secret"
        val provider = GeminiProvider(
            client = fakeClient(403, "{\"error\":\"$privateText\"}")
        )
        try {
            provider.generate(AiRequest("sys", emptyList(), "hi"), config())
            fail("Expected authentication/permission error")
        } catch (e: ProviderException) {
            assertEquals(403, e.httpCode)
            assertFalse(e.message.contains(privateText))
            assertTrue(e.message.contains("permission denied"))
        }
    }

    @Test
    fun invalidModelIsRejectedBeforeRequest() = runTest {
        var networkRequests = 0
        val provider = GeminiProvider(client = fakeClient(200, "{}") { networkRequests++ })
        try {
            provider.generate(AiRequest("sys", emptyList(), "hi"), config("gemini-2.0-flash"))
            fail("Expected model allowlist rejection")
        } catch (e: ProviderException) {
            assertTrue(e.message.contains("verified free-model allowlist"))
        }
        assertEquals(0, networkRequests)
    }
}
