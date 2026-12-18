package com.routemine.mobile.maps

import com.routemine.mobile.deliveries.Point
import kotlin.math.*

internal const val MAX_ZOOM = 19
internal const val WORLD_SIZE = 256 shl MAX_ZOOM
internal const val MAX_LATITUDE = 85.05112878

// Normalized Web Mercator coordinates, with the origin at the north-west corner.
internal data class MapPosition(val x: Double, val y: Double) {
    fun point(): Point {
        val latitude = atan(sinh(PI * (1 - 2 * y))) * 180 / PI
        val longitude = x * 360 - 180
        return Point(round(latitude * 1e6) / 1e6, round(longitude * 1e6) / 1e6)
    }
}

internal fun Point.project(): MapPosition {
    val lat = latitude.coerceIn(-MAX_LATITUDE, MAX_LATITUDE) * PI / 180
    return MapPosition((longitude + 180) / 360, ((1 - asinh(tan(lat)) / PI) / 2).coerceIn(0.0, 1.0))
}
