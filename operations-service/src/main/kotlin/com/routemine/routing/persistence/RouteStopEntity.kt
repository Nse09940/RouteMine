package com.routemine.routing.persistence

import com.routemine.routing.domain.StopType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.util.UUID

@Entity
@Table(name = "route_stops")
class RouteStopEntity(
    @Id
    var id: UUID = UUID.randomUUID(),
    @Column(name = "route_plan_id", nullable = false)
    var routePlanId: UUID = UUID.randomUUID(),
    @Column(name = "delivery_id", nullable = false)
    var deliveryId: UUID = UUID.randomUUID(),
    @Enumerated(EnumType.STRING)
    @Column(name = "stop_type", nullable = false, length = 20)
    var stopType: StopType = StopType.PICKUP,
    @Column(nullable = false)
    var position: Int = 1,
    @Column(nullable = false)
    var latitude: Double = 0.0,
    @Column(nullable = false)
    var longitude: Double = 0.0,
    @Column(name = "distance_from_previous_meters", nullable = false)
    var distanceFromPreviousMeters: Long = 0,
)
