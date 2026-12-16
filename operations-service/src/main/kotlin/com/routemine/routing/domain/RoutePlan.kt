package com.routemine.routing.domain

import com.routemine.common.domain.GeoPoint
import com.routemine.common.error.BusinessRuleException
import java.time.Instant
import java.util.UUID

data class RoutePlan(
    val id: UUID,
    val courierId: UUID,
    val status: RoutePlanStatus = RoutePlanStatus.DRAFT,
    val start: GeoPoint,
    val totalDistanceMeters: Long,
    val version: Long = 0,
    val createdAt: Instant,
    val confirmedAt: Instant? = null,
    val startedAt: Instant? = null,
    val completedAt: Instant? = null,
    val stops: List<RouteStop>,
) {
    val deliveryIds: Set<UUID>
        get() = stops.mapTo(mutableSetOf()) { it.deliveryId }

    fun confirm(at: Instant): RoutePlan {
        requireStatus(RoutePlanStatus.DRAFT)
        return copy(status = RoutePlanStatus.CONFIRMED, confirmedAt = at)
    }

    fun start(at: Instant): RoutePlan {
        requireStatus(RoutePlanStatus.CONFIRMED)
        return copy(status = RoutePlanStatus.IN_PROGRESS, startedAt = at)
    }

    fun complete(at: Instant): RoutePlan {
        requireStatus(RoutePlanStatus.IN_PROGRESS)
        return copy(status = RoutePlanStatus.COMPLETED, completedAt = at)
    }

    private fun requireStatus(expected: RoutePlanStatus) {
        if (status != expected) {
            throw BusinessRuleException(
                "INVALID_ROUTE_TRANSITION",
                "Route must be $expected but is $status",
            )
        }
    }
}
