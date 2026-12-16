package com.routemine.planner.domain

import java.util.UUID

data class PlanningDelivery(val id: UUID, val weightGrams: Long, val pickup: GeoPoint, val dropoff: GeoPoint)
