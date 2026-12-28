package com.itachi.assistant

import android.app.Application
import com.itachi.assistant.ai.provider.GeminiProvider
import com.itachi.assistant.ai.provider.OfflineFallbackProvider
import com.itachi.assistant.ai.provider.OpenAiCompatProvider
import com.itachi.assistant.ai.router.AiProviderRouter
import com.itachi.assistant.core.guardian.Guardian
import com.itachi.assistant.core.model.ProviderDefaults
import com.itachi.assistant.core.model.ProviderId
import com.itachi.assistant.data.db.ItachiDatabase
import com.itachi.assistant.data.repo.ItachiRepository
import com.itachi.assistant.data.security.ApiKeyStore
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class ItachiApplication : Application() {
    lateinit var database: ItachiDatabase
        private set
    lateinit var repository: ItachiRepository
        private set
    lateinit var keyStore: ApiKeyStore
        private set
    lateinit var guardian: Guardian
        private set
    lateinit var router: AiProviderRouter
        private set

    override fun onCreate() {
        super.onCreate()
        database = ItachiDatabase.getInstance(this)
        repository = ItachiRepository(database)
        keyStore = ApiKeyStore(this)
        guardian = Guardian()

        val httpClient = OkHttpClient.Builder()
            // Provider endpoints are pinned in source. Do not follow redirects with API-key headers.
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()

        router = AiProviderRouter(
            providers = listOf(
                GeminiProvider(httpClient),
                OpenAiCompatProvider(
                    providerId = ProviderId.GROQ,
                    endpointUrl = "https://api.groq.com/openai/v1/chat/completions",
                    defaultModel = ProviderDefaults.GROQ_MODEL,
                    client = httpClient
                ),
                OpenAiCompatProvider(
                    providerId = ProviderId.OPENROUTER,
                    endpointUrl = "https://openrouter.ai/api/v1/chat/completions",
                    defaultModel = ProviderDefaults.OPENROUTER_MODEL,
                    client = httpClient
                ),
                OfflineFallbackProvider()
            )
        )
    }
}
