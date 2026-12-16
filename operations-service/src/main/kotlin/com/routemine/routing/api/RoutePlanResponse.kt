package com.routemine.routing.api

import com.routemine.routing.domain.RoutePlan
import com.routemine.routing.domain.RoutePlanStatus
import java.time.Instant
import java.util.UUID

data class RoutePlanResponse(
    val id: UUID,
    val courierId: UUID,
    val status: RoutePlanStatus,
    val start: RoutePointRequest,
    val totalDistanceMeters: Long,
    val version: Long,
    val createdAt: Instant,
    val confirmedAt: Instant?,
    val startedAt: Instant?,
    val completedAt: Instant?,
    val stops: List<RouteStopResponse>,
)

internal fun RoutePlan.toResponse() = RoutePlanResponse(
    id,
    courierId,
    status,
    RoutePointRequest(start),
    totalDistanceMeters,
    version,
    createdAt,
    confirmedAt,
    startedAt,
    completedAt,
    stops.map {
        RouteStopResponse(
            it.id,
            it.deliveryId,
            it.type,
            it.position,
            RoutePointRequest(it.location),
            it.distanceFromPreviousMeters,
        )
    },
)
