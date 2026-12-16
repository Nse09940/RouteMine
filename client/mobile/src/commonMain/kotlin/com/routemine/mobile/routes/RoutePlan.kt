package com.routemine.mobile.routes

import com.routemine.mobile.deliveries.Point
import kotlinx.serialization.Serializable

@Serializable
data class RoutePlan(
    val id: String,
    val courierId: String,
    val status: String,
    val totalDistanceMeters: Long,
    val stops: List<Stop>,
    val start: Point? = null,
) {
    @Serializable
    data class Stop(
        val deliveryId: String,
        val position: Int,
        val type: String,
        val location: Point,
        val distanceFromPreviousMeters: Long,
    ) {
        val isPickup get() = type == "PICKUP"
    }
}
