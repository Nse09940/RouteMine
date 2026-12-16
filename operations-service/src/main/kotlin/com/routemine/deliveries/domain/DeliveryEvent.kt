package com.routemine.deliveries.domain

import java.time.Instant
import java.util.UUID

data class DeliveryEvent(
    val id: Long? = null,
    val deliveryId: UUID,
    val fromStatus: DeliveryStatus?,
    val toStatus: DeliveryStatus,
    val actorUserId: UUID?,
    val occurredAt: Instant,
)
