package com.routemine.mobile.routes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.routemine.mobile.deliveries.Delivery
import com.routemine.mobile.maps.MapButton
import com.routemine.mobile.maps.pins
import com.routemine.mobile.ui.*

@Composable
internal fun Stops(route: RoutePlan, orders: Map<String, Delivery>, completed: Int = 0) {
    Panel {
        Title("Остановки · по прямой ${distance(route.totalDistanceMeters)}")
        val stops = route.stops.sortedBy { it.position }
        val next = if (route.status == "DRAFT") null else stops.getOrNull(completed)?.position
        if (route.status == "DRAFT") MapButton("Маршрут на карте", "Остановки маршрута", route.pins(null))
        stops.forEachIndexed { index, stop ->
            val current = stop.position == next
            val visited = index < completed
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val tint = if (current) Blue else if (visited) Green else Sky
                    Box(Modifier.size(30.dp).background(tint, CircleShape), contentAlignment = Alignment.Center) {
                        if (visited) Symbol("check", Color.White)
                        else Text(stop.position.toString(), color = if (current) Color.White else PressedBlue)
                    }
                    if (index < stops.lastIndex) {
                        Box(Modifier.width(2.dp).weight(1f).background(if (visited) Green else Line))
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val action = if (stop.isPickup) "Забрать" else "Вручить"
                    val order = orders[stop.deliveryId]
                    Text("$action · ${order?.description ?: stop.deliveryId.take(8)}",
                        fontWeight = if (current) FontWeight.Bold else FontWeight.Medium,
                        color = if (current) PressedBlue else Ink)
                    Note("${stop.location.label}  ·  ${distance(stop.distanceFromPreviousMeters)} по прямой")
                    if (order?.status == "CANCELLED") Note("Заказ отменён")
                }
            }
        }
    }
}
