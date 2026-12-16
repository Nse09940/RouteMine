package com.routemine.routing.application

import com.routemine.common.domain.GeoPoint
import com.routemine.routing.domain.StopType
import java.util.UUID

data class OptimizedStop(val deliveryId: UUID, val type: StopType, val location: GeoPoint, val distanceFromPreviousMeters: Long)
