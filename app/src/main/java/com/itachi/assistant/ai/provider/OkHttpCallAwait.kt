package com.itachi.assistant.ai.provider

import kotlinx.coroutines.InternalCoroutinesApi
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Response
import java.io.IOException
import kotlin.coroutines.resumeWithException

/** Bridges OkHttp's asynchronous call API to coroutines and cancels the HTTP call with its caller. */
@OptIn(InternalCoroutinesApi::class)
internal suspend fun Call.awaitResponse(): Response = suspendCancellableCoroutine { continuation ->
    continuation.invokeOnCancellation { cancel() }
    enqueue(object : Callback {
        override fun onFailure(call: Call, e: IOException) {
            continuation.resumeWithException(e)
        }

        override fun onResponse(call: Call, response: Response) {
            val token = continuation.tryResume(response)
            if (token == null) {
                response.close()
            } else {
                continuation.completeResume(token)
            }
        }
    })
}
