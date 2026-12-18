package com.routemine.mobile.maps

import androidx.compose.ui.graphics.Color
import com.routemine.mobile.deliveries.Point
import com.routemine.mobile.routes.RoutePlan
import com.routemine.mobile.ui.Ink
import com.routemine.mobile.ui.Blue

internal val Dropoff = Color(0xFFAB481E)

internal data class MapPin(val point: Point, val label: String, val color: Color, val next: Boolean = false)

internal fun RoutePlan.pins(nextPosition: Int?) = buildList {
    start?.let { add(MapPin(it, "С", Ink)) }
    stops.sortedBy { it.position }.forEach {
        add(MapPin(it.location, it.position.toString(), if (it.isPickup) Blue else Dropoff, it.position == nextPosition))
    }
}
