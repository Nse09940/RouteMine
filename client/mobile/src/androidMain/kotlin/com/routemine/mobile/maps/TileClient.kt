package com.routemine.mobile.maps

import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import io.ktor.client.HttpClient
import okhttp3.Cache
import java.io.File

private val clients = java.util.concurrent.ConcurrentHashMap<File, HttpClient>()

@Composable
internal actual fun tileClient(): HttpClient {
    val directory = LocalContext.current.cacheDir.resolve("osm")
    return clients.computeIfAbsent(directory) { createTileClient(Cache(it, TILE_CACHE_BYTES)) }
}

internal actual fun decodeTile(bytes: ByteArray) = BitmapFactory.decodeByteArray(bytes, 0, bytes.size).asImageBitmap()
