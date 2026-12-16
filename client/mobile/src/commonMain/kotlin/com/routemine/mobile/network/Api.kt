package com.routemine.mobile.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.SerializationException

internal class Api(
    val client: HttpClient,
    val baseUrl: String,
    token: String? = null,
    val onExpired: (Api) -> Unit = {},
) {
    val token = MutableStateFlow(token)

    suspend inline fun <reified T> get(path: String): T = call(path, HttpMethod.Get) {}

    suspend inline fun <reified T> post(path: String): T = call(path, HttpMethod.Post) {}

    suspend inline fun <reified T, reified R> post(path: String, data: R, requestId: String? = null): T = call(path, HttpMethod.Post) {
        if (requestId != null) header("Idempotency-Key", requestId)
        contentType(ContentType.Application.Json)
        setBody(data)
    }

    suspend inline fun <reified T> call(path: String, method: HttpMethod, block: HttpRequestBuilder.() -> Unit): T {
        val writing = method == HttpMethod.Post
        val credential = token.value
        try {
            val response = client.request("$baseUrl/api/v1/$path") {
                this.method = method
                if (credential != null) bearerAuth(credential)
                block()
            }
            if (response.status.isSuccess()) return response.body()
            val status = response.status.value
            if (status == 401 && credential != null) {
                if (token.compareAndSet(credential, null)) onExpired(this)
                throw ApiException(ApiError("SESSION_EXPIRED"))
            }
            val error = try {
                response.body<ApiError>()
            } catch (e: Exception) {
                currentCoroutineContext().ensureActive()
                ApiError("HTTP_$status")
            }
            // An upstream proxy can time out after the operation has already committed.
            val unknown = status >= 500 && !error.code.startsWith("DEPENDENCY_")
            throw ApiException(error, writing && (unknown || error.code == "REQUEST_ALREADY_SAVED"))
        } catch (e: ApiException) {
            throw e
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            val code = when (e) {
                is HttpRequestTimeoutException, is TimeoutCancellationException -> "TIMEOUT"
                is SerializationException -> "BAD_RESPONSE"
                else -> "NO_CONNECTION"
            }
            throw ApiException(ApiError(code), writing)
        }
    }
}
