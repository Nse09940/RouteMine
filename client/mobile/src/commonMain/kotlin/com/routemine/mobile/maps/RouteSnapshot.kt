package com.routemine.mobile.maps

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.routemine.mobile.deliveries.Point
import com.routemine.mobile.ui.*
import io.ktor.client.HttpClient
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlin.math.*

internal expect fun decodeTile(bytes: ByteArray): ImageBitmap

@Composable
internal fun RouteSnapshot(client: HttpClient, pins: List<MapPin>, path: WalkingPath, expand: () -> Unit) {
    val uri = LocalUriHandler.current
    val line = path.line.value
    val retry = remember(path) { mutableIntStateOf(0) }
    BoxWithConstraints(Modifier.fillMaxWidth().height(if (Wide.current) 260.dp else 206.dp)
        .clip(MaterialTheme.shapes.large).background(Fog).testTag("route-snapshot")
        .clickable(onClickLabel = "Развернуть карту", onClick = expand)) {
        val width = (maxWidth.value * 2).roundToInt().coerceIn(1, 768)
        val height = (width * maxHeight.value / maxWidth.value).roundToInt().coerceIn(1, 420)
        val snapshot = path.snapshot
        val loading = path.loading.value
        val result = snapshot.value?.takeIf { it.image.width == width && it.image.height == height }
        LaunchedEffect(path, line, width, height, retry.intValue, loading) {
            if (loading || result != null) return@LaunchedEffect
            snapshot.value = withContext(Dispatchers.Default) {
                renderSnapshot(client, width, height, path.points, line)
            }
        }
        if (result == null) {
            CircularProgressIndicator(Modifier.align(Alignment.Center))
        } else {
            Image(result.image, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
            pins.groupBy { it.point }.forEach { (point, group) ->
                val pin = group.firstOrNull { it.next } ?: group.first()
                val position = result.positions.getValue(point)
                Box(Modifier.align(Alignment.Center).offset(
                    maxWidth * (position.x / width - .5f), maxHeight * (position.y / height - .5f)
                )) { Pin(pin) }
            }
            if (result.incomplete) {
                TextButton(onClick = {
                    snapshot.value = null
                    retry.intValue++
                }, colors = ButtonDefaults.textButtonColors(containerColor = Color.White)) {
                    Text("Обновить карту")
                }
            }
        }
        Text("© OpenStreetMap contributors", style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.align(Alignment.BottomEnd).background(Color.White)
                .clickable { uri.openUri("https://www.openstreetmap.org/copyright") }.padding(4.dp))
    }
}

internal data class RouteImage(val image: ImageBitmap, val positions: Map<Point, Offset>, val incomplete: Boolean)

private suspend fun renderSnapshot(
    client: HttpClient, width: Int, height: Int, points: List<Point>, line: List<Point>,
): RouteImage = coroutineScope {
    val bounds = (points + line).map { it.project() }
    val left = bounds.minOf { it.x }
    val top = bounds.minOf { it.y }
    val dx = bounds.maxOf { it.x } - left
    val dy = bounds.maxOf { it.y } - top
    val scale = minOf(width * .76 / dx, height * .56 / dy, 256.0 * (1 shl 16))
    val zoom = floor(log2(scale / 256)).toInt().coerceIn(0, 16)
    val tileSize = scale / (1 shl zoom)
    val x0 = (left + dx / 2) * scale - width / 2.0
    val y0 = (top + dy / 2) * scale - height * .46
    fun offset(point: Point): Offset {
        val position = point.project()
        return Offset((position.x * scale - x0).toFloat(), (position.y * scale - y0).toFloat())
    }
    fun visible(start: Double, length: Int) =
        floor(start / tileSize).toInt().coerceAtLeast(0) until
            ceil((start + length) / tileSize).toInt().coerceAtMost(1 shl zoom)

    val slots = Semaphore(3)
    val tiles = visible(y0, height).flatMap { row ->
        visible(x0, width).map { col ->
            async {
                slots.withPermit {
                    try {
                        val tile = decodeTile(tileBytes(client, row, col, zoom))
                        val origin = Offset((col * tileSize - x0).toFloat(), (row * tileSize - y0).toFloat())
                        origin to tile
                    } catch (_: Exception) {
                        currentCoroutineContext().ensureActive()
                        null
                    }
                }
            }
        }
    }.awaitAll()
    val image = ImageBitmap(width, height)
    val canvas = Canvas(image)
    val paint = Paint()
    for ((origin, tile) in tiles.filterNotNull()) {
        canvas.save()
        canvas.translate(origin.x, origin.y)
        canvas.scale((tileSize.toFloat() + 1f) / tile.width, (tileSize.toFloat() + 1f) / tile.height)
        canvas.drawImage(tile, Offset.Zero, paint)
        canvas.restore()
    }
    if (line.isNotEmpty()) {
        val route = Path()
        line.forEachIndexed { index, point ->
            val pos = offset(point)
            if (index == 0) route.moveTo(pos.x, pos.y) else route.lineTo(pos.x, pos.y)
        }
        paint.style = PaintingStyle.Stroke
        paint.strokeJoin = StrokeJoin.Round
        paint.strokeCap = StrokeCap.Round
        paint.color = Color.White
        paint.strokeWidth = height * .035f
        canvas.drawPath(route, paint)
        paint.color = Color(0xFF2853B7)
        paint.strokeWidth = height * .02f
        canvas.drawPath(route, paint)
    }
    RouteImage(image, points.associateWith(::offset), tiles.any { it == null })
}
