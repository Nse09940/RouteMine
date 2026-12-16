package com.routemine.deliveries.application

import com.routemine.common.error.BusinessRuleException
import com.routemine.common.error.ConflictException
import com.routemine.common.error.ForbiddenException
import com.routemine.common.error.NotFoundException
import com.routemine.common.persistence.CreationRequests
import com.routemine.couriers.application.CourierQuery
import com.routemine.deliveries.domain.Delivery
import com.routemine.deliveries.domain.DeliveryEvent
import com.routemine.deliveries.domain.DeliveryStatus
import com.routemine.deliveries.domain.PlanningDelivery
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.Duration
import java.util.UUID

@Service
class DeliveryService(
    private val deliveries: DeliveryRepository,
    private val passwordEncoder: PasswordEncoder,
    private val clock: Clock,
    private val couriers: CourierQuery,
    private val routePolicy: DeliveryRoutePolicy,
    private val requests: CreationRequests,
) : DeliveryOperations {
    @Transactional
    fun create(command: NewDelivery, actorUserId: UUID, requestId: UUID?): Delivery {
        val delivery = Delivery(
            id = requests.reserve(actorUserId, requestId),
            description = command.description.trim(),
            weightGrams = command.weightGrams,
            recipientName = command.recipientName.trim(),
            recipientPhone = command.recipientPhone.trim(),
            confirmationCodeHash = requireNotNull(passwordEncoder.encode(command.confirmationCode)),
            pickup = command.pickup,
            dropoff = command.dropoff,
            createdAt = clock.instant(),
        )
        return saveTransition(null, delivery, actorUserId)
    }

    @Transactional(readOnly = true)
    fun get(id: UUID): Delivery = deliveries.findById(id)
        ?: throw NotFoundException("DELIVERY_NOT_FOUND", "Delivery $id was not found")

    @Transactional(readOnly = true)
    fun list(status: DeliveryStatus?): List<Delivery> = deliveries.findAll(status)

    @Transactional(readOnly = true)
    fun listForCourier(courierId: UUID): List<Delivery> = deliveries.findAllByCourierId(courierId)

    @Transactional(readOnly = true)
    fun history(id: UUID): List<DeliveryEvent> {
        get(id)
        return deliveries.findEvents(id)
    }

    @Transactional
    fun cancel(id: UUID, actorUserId: UUID): Delivery {
        val current = get(id)
        val cancelled = current.transitionTo(DeliveryStatus.CANCELLED, clock.instant())
        return saveTransition(current.status, cancelled, actorUserId)
    }

    @Transactional(noRollbackFor = [ConfirmationCodeException::class])
    fun courierTransition(id: UUID, target: DeliveryStatus, courierId: UUID, actorUserId: UUID, code: String? = null): Delivery {
        // Serialize load changes, assignments and route lifecycle operations for this courier.
        val courier = couriers.lockAvailable(courierId)
        val current = deliveries.lockAllByIds(setOf(id)).singleOrNull()
            ?: throw NotFoundException("DELIVERY_NOT_FOUND", "Delivery $id was not found")
        if (current.assignedCourierId != courierId) {
            throw ForbiddenException("DELIVERY_NOT_ASSIGNED", "Delivery is not assigned to the current courier")
        }
        val updated = current.transitionTo(target, clock.instant())
        val routeStatuses = current.routePlanId?.let(deliveries::findRouteStatuses).orEmpty()
        routePolicy.validateTransition(current, target, routeStatuses)
        if (target == DeliveryStatus.PICKED_UP) {
            val weights = deliveries.findCarriedWeights(courierId) + current.weightGrams
            weights.fold(courier.maxWeightGrams) { remaining, weight ->
                if (weight > remaining) {
                    throw BusinessRuleException("CAPACITY_EXCEEDED", "Pickup exceeds courier capacity")
                }
                remaining - weight
            }
        }
        val verified = if (target == DeliveryStatus.DELIVERED) {
            verifyConfirmationCode(current, code)
            updated.copy(failedConfirmationAttempts = 0, confirmationLockedUntil = null)
        } else {
            updated
        }
        return saveTransition(current.status, verified, actorUserId)
    }

    private fun verifyConfirmationCode(current: Delivery, code: String?) {
        val now = clock.instant()
        val lockedUntil = current.confirmationLockedUntil
        if (lockedUntil != null && now.isBefore(lockedUntil)) throw ConfirmationCodeException(blocked = true)
        if (code != null && passwordEncoder.matches(code, current.confirmationCodeHash)) return

        val attempts = (if (lockedUntil != null) 0 else current.failedConfirmationAttempts) + 1
        val blocked = attempts >= 5
        deliveries.save(
            current.copy(
                failedConfirmationAttempts = attempts,
                confirmationLockedUntil = if (blocked) now.plus(Duration.ofMinutes(15)) else null,
            ),
        )
        // This exception must commit the failed attempt, including when returning HTTP 429.
        throw ConfirmationCodeException(blocked)
    }

    @Transactional(readOnly = true)
    override fun requireNoUnfinishedAssignments(courierId: UUID) {
        if (deliveries.hasUnfinishedAssignments(courierId)) {
            throw ConflictException("COURIER_HAS_UNFINISHED_ASSIGNMENTS", "Courier has unfinished deliveries")
        }
    }

    @Transactional(readOnly = true)
    override fun getForPlanning(ids: Set<UUID>): List<PlanningDelivery> {
        require(ids.isNotEmpty()) { "At least one delivery is required" }
        return deliveries.findAllByIds(ids).requireAllFound(ids).map {
            if (!it.isAvailableForAssignment) {
                throw ConflictException("DELIVERY_NOT_AVAILABLE", "Delivery ${it.id} is not available for planning")
            }
            PlanningDelivery(it.id, it.weightGrams, it.pickup, it.dropoff)
        }
    }

    override fun assignAll(ids: Set<UUID>, courierId: UUID, routePlanId: UUID?, actorUserId: UUID) {
        val locked = deliveries.lockAllByIds(ids).requireAllFound(ids)
        val now = clock.instant()
        val assigned = locked.map { delivery ->
            if (!delivery.isAvailableForAssignment) {
                throw ConflictException("DELIVERY_NOT_AVAILABLE", "Delivery ${delivery.id} was already changed")
            }
            delivery.assign(courierId, routePlanId, now)
        }
        deliveries.saveAll(assigned)
        assigned.forEach { recordEvent(it, DeliveryStatus.CREATED, actorUserId) }
    }

    @Transactional(readOnly = true)
    override fun allTerminal(ids: Set<UUID>): Boolean = deliveries.findAllByIds(ids).requireAllFound(ids).all { it.status.isTerminal }

    private fun List<Delivery>.requireAllFound(ids: Set<UUID>): List<Delivery> {
        if (size != ids.size) {
            throw NotFoundException("DELIVERY_NOT_FOUND", "One or more deliveries were not found")
        }
        return this
    }

    private fun saveTransition(previousStatus: DeliveryStatus?, updated: Delivery, actorUserId: UUID): Delivery =
        deliveries.save(updated).also { recordEvent(it, previousStatus, actorUserId) }

    private fun recordEvent(delivery: Delivery, previousStatus: DeliveryStatus?, actorUserId: UUID) {
        deliveries.saveEvent(
            DeliveryEvent(
                deliveryId = delivery.id,
                fromStatus = previousStatus,
                toStatus = delivery.status,
                actorUserId = actorUserId,
                occurredAt = delivery.updatedAt,
            ),
        )
    }
}
