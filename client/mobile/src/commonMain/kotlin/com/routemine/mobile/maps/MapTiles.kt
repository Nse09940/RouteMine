package com.routemine.mobile.maps

import androidx.compose.runtime.Composable
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsBytes
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.io.Buffer
import okhttp3.Cache
import ovh.plrapps.mapcompose.core.TileStreamProvider

internal const val MAP_AGENT = "RouteMine/1.0 (com.routemine.android; Desktop)"
internal const val TILE_CACHE_BYTES = 64L * 1024 * 1024

@Composable
internal expect fun tileClient(): HttpClient

// Separate client: never send RouteMine session headers to the tile service.
internal fun createTileClient(disk: Cache) = HttpClient(OkHttp) {
    engine { config { cache(disk) } }
    install(HttpTimeout) { requestTimeoutMillis = 8_000 }
}

internal suspend fun tileBytes(client: HttpClient, row: Int, col: Int, zoom: Int): ByteArray {
    val response = client.get("https://tile.openstreetmap.org/$zoom/$col/$row.png") {
        header("User-Agent", MAP_AGENT)
    }
    check(response.status.isSuccess() && response.contentType()?.match(ContentType.Image.PNG) == true)
    val bytes = response.bodyAsBytes()
    check(bytes.size > 8 && bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte())
    return bytes
}

internal fun mapTiles(client: HttpClient, loaded: (Boolean) -> Unit) = TileStreamProvider { row, col, zoom ->
    try {
        val bytes = tileBytes(client, row, col, zoom)
        loaded(true)
        Buffer().apply { write(bytes) }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        loaded(false)
        null
    }
}
