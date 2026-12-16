package com.routemine.routing.domain

import com.routemine.common.domain.GeoPoint
import java.util.UUID

data class RouteStop(
    val id: UUID,
    val routePlanId: UUID,
    val deliveryId: UUID,
    val type: StopType,
    val position: Int,
    val location: GeoPoint,
    val distanceFromPreviousMeters: Long,
)
