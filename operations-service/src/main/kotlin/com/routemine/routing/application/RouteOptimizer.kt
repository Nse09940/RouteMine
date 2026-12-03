package com.routemine.routing.application

import com.routemine.common.domain.GeoPoint
import com.routemine.deliveries.domain.PlanningDelivery
import com.routemine.routing.domain.StopType
import java.util.UUID

interface RouteOptimizer {
    fun optimize(start: GeoPoint, deliveries: List<PlanningDelivery>, capacityGrams: Long): RouteSolution
}

data class OptimizedStop(val deliveryId: UUID, val type: StopType, val location: GeoPoint, val distanceFromPreviousMeters: Long)

data class RouteSolution(val stops: List<OptimizedStop>, val totalDistanceMeters: Long)
