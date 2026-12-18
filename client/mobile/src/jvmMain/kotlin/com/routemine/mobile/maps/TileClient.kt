package com.routemine.mobile.maps

import org.jetbrains.skia.Image
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.runtime.Composable
import io.ktor.client.HttpClient
import okhttp3.Cache
import java.io.File
import java.io.RandomAccessFile

// Two desktop processes (courier and dispatcher) cannot share an OkHttp cache journal.
private val desktopClient by lazy {
    val root = File(System.getProperty("user.home"), ".cache/RouteMine")
    root.mkdirs()
    val directory = generateSequence(0) { it + 1 }.map { if (it == 0) "osm" else "osm-$it" }.first { name ->
        val channel = RandomAccessFile(root.resolve("$name.lock"), "rw").channel
        if (channel.tryLock() == null) {
            channel.close()
            false
        } else {
            Runtime.getRuntime().addShutdownHook(Thread { channel.close() })
            true
        }
    }
    createTileClient(Cache(root.resolve(directory), TILE_CACHE_BYTES))
}

@Composable
internal actual fun tileClient(): HttpClient = desktopClient

internal actual fun decodeTile(bytes: ByteArray) = Image.makeFromEncoded(bytes).toComposeImageBitmap()
