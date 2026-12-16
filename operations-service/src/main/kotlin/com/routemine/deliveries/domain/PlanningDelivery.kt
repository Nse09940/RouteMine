package com.routemine.deliveries.domain

import com.routemine.common.domain.GeoPoint
import java.util.UUID

data class PlanningDelivery(val id: UUID, val weightGrams: Long, val pickup: GeoPoint, val dropoff: GeoPoint)
