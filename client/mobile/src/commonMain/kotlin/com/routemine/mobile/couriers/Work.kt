package com.routemine.mobile.couriers

import com.routemine.mobile.deliveries.Delivery
import com.routemine.mobile.routes.RoutePlan
import com.routemine.mobile.maps.pins

data class Work(
    val shiftOpen: Boolean,
    val route: RoutePlan? = null,
    val deliveries: Map<String, Delivery> = emptyMap(),
) {
    val stops = route?.stops.orEmpty().sortedBy { it.position }
    val next = stops.firstOrNull { stop ->
        val item = deliveries[stop.deliveryId]
        when {
            item == null -> true
            stop.isPickup -> item.status == "ASSIGNED"
            else -> !item.finished && item.status != "DELIVERY_FAILED"
        }
    }
    // Before departure show the plan. During the trip show only the last visit and the next task.
    internal val mapPins = route?.pins(next?.position).orEmpty().let { pins ->
        when {
            route?.status == "CONFIRMED" -> pins
            next == null -> emptyList()
            else -> {
                val previous = stops.takeWhile { it != next }.lastOrNull {
                    deliveries[it.deliveryId]?.status != "CANCELLED" &&
                        (it.isPickup || deliveries[it.deliveryId]?.status != "PICKUP_FAILED")
                }
                pins.filter { it.next || it.label == (previous?.position?.toString() ?: "С") }
            }
        }
    }
    val returns = deliveries.values.filter { it.status == "DELIVERY_FAILED" }
    val standalone = deliveries.values.filter { it.routePlanId == null && !it.finished && it.status != "DELIVERY_FAILED" }
    val current = next?.let { deliveries[it.deliveryId] }
    val taskId get() = current?.id ?: standalone.firstOrNull()?.id
    val completedStops get() = if (next == null) stops.size else stops.indexOf(next)
    val canClose get() = route == null && returns.isEmpty() && standalone.isEmpty()
}
