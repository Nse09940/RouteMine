package com.routemine.mobile.maps

import androidx.compose.runtime.mutableStateOf
import com.routemine.mobile.deliveries.Point
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal class WalkingPath(val points: List<Point>) {
    val snapshot = mutableStateOf<RouteImage?>(null)
    val line = mutableStateOf<List<Point>>(emptyList())
    val loading = mutableStateOf(false)
    val error = mutableStateOf<String?>(null)
    val hasPath = points.distinct().size > 1
    val automatic = hasPath && points.all { it in Point.places.values }

    suspend fun load() {
        if (!hasPath || loading.value || line.value.isNotEmpty()) return
        loading.value = true
        error.value = null
        try {
            val path = withContext(Dispatchers.Default) { WalkingRoute.load(points) }
            if (path.size >= 2) {
                snapshot.value = null
                line.value = path
            } else error.value = "Путь не найден. Проверьте, есть ли рядом с точками пешеходные дорожки."
        } catch (_: Exception) {
            currentCoroutineContext().ensureActive()
            error.value = "Не удалось построить путь. Проверьте сеть и повторите."
        } finally {
            loading.value = false
        }
    }
}
