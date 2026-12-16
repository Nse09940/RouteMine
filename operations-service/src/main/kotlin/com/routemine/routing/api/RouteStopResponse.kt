package com.routemine.routing.api

import com.routemine.routing.domain.StopType
import java.util.UUID

data class RouteStopResponse(
    val id: UUID,
    val deliveryId: UUID,
    val type: StopType,
    val position: Int,
    val location: RoutePointRequest,
    val distanceFromPreviousMeters: Long,
)
