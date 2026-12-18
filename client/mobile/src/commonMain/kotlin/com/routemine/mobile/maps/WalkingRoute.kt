package com.routemine.mobile.maps

import com.routemine.mobile.deliveries.Point
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.time.TimeSource
import kotlin.time.Duration.Companion.seconds

internal object WalkingRoute {
    // Don't persist waypoint URLs in the tile cache or attach API credentials.
    private val http by lazy {
        HttpClient(OkHttp) {
            engine { config { retryOnConnectionFailure(false) } }
            install(HttpTimeout) { requestTimeoutMillis = 15_000 }
        }
    }
    private val json = Json { ignoreUnknownKeys = true }
    private val gate = Mutex()
    private val clock = TimeSource.Monotonic
    private var lastRequest = clock.markNow() - 1.seconds

    suspend fun load(points: List<Point>, client: HttpClient = http): List<Point> {
        require(points.size >= 2)
        // OSRM /route visits waypoints in input order. GeoJSON uses longitude first.
        val coordinates = points.joinToString(";") { "${it.longitude},${it.latitude}" }
        val radiuses = points.joinToString(";") { "100" }
        val response = gate.withLock {
            delay(1000L - lastRequest.elapsedNow().inWholeMilliseconds)
            lastRequest = clock.markNow()
            client.get("https://routing.openstreetmap.de/routed-foot/route/v1/foot/$coordinates") {
                header("User-Agent", MAP_AGENT)
                url {
                    parameters.append("geometries", "geojson")
                    parameters.append("overview", "full")
                    parameters.append("radiuses", radiuses)
                }
            }
        }
        if (response.status.value == 400) return emptyList()
        check(response.status.isSuccess())
        val result = json.decodeFromString<Response>(response.bodyAsText())
        if (result.code != "Ok") return emptyList()
        return result.routes.first().geometry.coordinates.map { (lon, lat) ->
            require(lat in -MAX_LATITUDE..MAX_LATITUDE && lon in -180.0..180.0)
            Point(lat, lon)
        }
    }

    @Serializable private data class Response(val code: String, val routes: List<Route> = emptyList())
    @Serializable private data class Route(val geometry: Geometry)
    @Serializable private data class Geometry(val coordinates: List<List<Double>>)
}
