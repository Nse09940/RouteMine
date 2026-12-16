package com.routemine.deliveries.api

import com.routemine.deliveries.domain.Delivery
import com.routemine.deliveries.domain.DeliveryStatus
import java.time.Instant
import java.util.UUID

data class DeliveryResponse(
    val id: UUID,
    val description: String,
    val weightGrams: Long,
    val recipientName: String,
    val recipientPhone: String,
    val pickup: PointRequest,
    val dropoff: PointRequest,
    val status: DeliveryStatus,
    val assignedCourierId: UUID?,
    val routePlanId: UUID?,
    val version: Long,
    val createdAt: Instant,
    val updatedAt: Instant,
)

internal fun Delivery.toResponse() = DeliveryResponse(
    id,
    description,
    weightGrams,
    recipientName,
    recipientPhone,
    PointRequest(pickup),
    PointRequest(dropoff),
    status,
    assignedCourierId,
    routePlanId,
    version,
    createdAt,
    updatedAt,
)
