package com.routemine.routing.application

import com.routemine.common.domain.GeoPoint
import com.routemine.deliveries.domain.PlanningDelivery

interface RouteOptimizer {
    fun optimize(start: GeoPoint, deliveries: List<PlanningDelivery>, capacityGrams: Long): RouteSolution
}
