package com.routemine.mobile.couriers

import com.routemine.mobile.deliveries.Delivery
import com.routemine.mobile.routes.RoutePlan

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
    val returns = deliveries.values.filter { it.status == "DELIVERY_FAILED" }
    val standalone = deliveries.values.filter { it.routePlanId == null && !it.finished && it.status != "DELIVERY_FAILED" }
    val current = next?.let { deliveries[it.deliveryId] }
    val taskId get() = current?.id ?: standalone.firstOrNull()?.id
    val completedStops get() = if (next == null) stops.size else stops.indexOf(next)
    val canClose get() = route == null && returns.isEmpty() && standalone.isEmpty()
}
