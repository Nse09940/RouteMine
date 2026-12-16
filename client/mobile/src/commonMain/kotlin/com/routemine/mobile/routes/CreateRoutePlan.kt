package com.routemine.mobile.routes

import com.routemine.mobile.deliveries.Point
import kotlinx.serialization.Serializable

object CreateRoutePlan {
    @Serializable
    data class Request(val courierId: String, val deliveryIds: Set<String>, val start: Point)

    typealias Response = RoutePlan
}
