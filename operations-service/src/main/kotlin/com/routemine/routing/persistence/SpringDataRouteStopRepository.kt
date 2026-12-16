package com.routemine.routing.persistence

import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface SpringDataRouteStopRepository : JpaRepository<RouteStopEntity, UUID> {
    fun findAllByRoutePlanIdOrderByPosition(routePlanId: UUID): List<RouteStopEntity>
}
