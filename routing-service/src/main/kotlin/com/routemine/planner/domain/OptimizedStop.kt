package com.routemine.planner.domain

data class OptimizedStop(val deliveryId: java.util.UUID, val type: StopType, val location: GeoPoint, val distanceFromPreviousMeters: Long)
