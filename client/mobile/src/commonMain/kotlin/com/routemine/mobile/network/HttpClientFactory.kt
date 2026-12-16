package com.routemine.mobile.network

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpMethod
import io.ktor.serialization.kotlinx.json.json
import kotlinx.io.EOFException
import kotlinx.io.IOException
import kotlinx.serialization.json.Json

internal fun createHttpClient() = HttpClient(OkHttp) {
    configureApi()
    engine { config { retryOnConnectionFailure(false) } }
}

internal fun HttpClientConfig<*>.configureApi() {
    followRedirects = false
    install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
    install(HttpRequestRetry) {
        noRetry()
        // OkHttp can reuse a socket closed by the server while idle. Never replay a write.
        retryOnExceptionIf(maxRetries = 1) { request, cause ->
            request.method == HttpMethod.Get && cause is IOException &&
                generateSequence<Throwable>(cause) { it.cause }.any { it is EOFException }
        }
        delayMillis { 0L }
    }
    install(HttpTimeout) {
        requestTimeoutMillis = 15_000
        connectTimeoutMillis = 8_000
    }
}
