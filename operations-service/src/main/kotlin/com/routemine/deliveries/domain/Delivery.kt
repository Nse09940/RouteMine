package com.routemine.deliveries.domain

import com.routemine.common.domain.GeoPoint
import com.routemine.common.error.BusinessRuleException
import java.time.Instant
import java.util.UUID

data class Delivery(
    val id: UUID,
    val description: String,
    val weightGrams: Long,
    val recipientName: String,
    val recipientPhone: String,
    val confirmationCodeHash: String,
    val pickup: GeoPoint,
    val dropoff: GeoPoint,
    val status: DeliveryStatus = DeliveryStatus.CREATED,
    val assignedCourierId: UUID? = null,
    val routePlanId: UUID? = null,
    val version: Long = 0,
    val createdAt: Instant,
    val updatedAt: Instant = createdAt,
    val failedConfirmationAttempts: Int = 0,
    val confirmationLockedUntil: Instant? = null,
) {
    val isAvailableForAssignment: Boolean
        get() = status == DeliveryStatus.CREATED && assignedCourierId == null

    fun assign(courierId: UUID, routeId: UUID?, at: Instant): Delivery {
        requireTransition(DeliveryStatus.ASSIGNED)
        return copy(
            status = DeliveryStatus.ASSIGNED,
            assignedCourierId = courierId,
            routePlanId = routeId,
            updatedAt = at,
        )
    }

    fun transitionTo(target: DeliveryStatus, at: Instant): Delivery {
        requireTransition(target)
        return copy(status = target, updatedAt = at)
    }

    private fun requireTransition(target: DeliveryStatus) {
        val allowed = when (status) {
            DeliveryStatus.CREATED -> setOf(DeliveryStatus.ASSIGNED, DeliveryStatus.CANCELLED)
            DeliveryStatus.ASSIGNED -> setOf(
                DeliveryStatus.PICKED_UP,
                DeliveryStatus.PICKUP_FAILED,
                DeliveryStatus.CANCELLED,
            )
            DeliveryStatus.PICKED_UP -> setOf(DeliveryStatus.IN_TRANSIT)
            DeliveryStatus.IN_TRANSIT -> setOf(DeliveryStatus.DELIVERED, DeliveryStatus.DELIVERY_FAILED)
            DeliveryStatus.DELIVERY_FAILED -> setOf(DeliveryStatus.RETURNED)
            DeliveryStatus.DELIVERED,
            DeliveryStatus.CANCELLED,
            DeliveryStatus.PICKUP_FAILED,
            DeliveryStatus.RETURNED,
            -> emptySet()
        }
        if (target !in allowed) {
            throw BusinessRuleException(
                "INVALID_DELIVERY_TRANSITION",
                "Delivery cannot move from $status to $target",
            )
        }
    }
}
