package com.routemine.deliveries.api

import com.routemine.deliveries.domain.DeliveryStatus
import java.time.Instant
import java.util.UUID

data class DeliveryEventResponse(
    val id: Long?,
    val fromStatus: DeliveryStatus?,
    val toStatus: DeliveryStatus,
    val actorUserId: UUID?,
    val occurredAt: Instant,
)
