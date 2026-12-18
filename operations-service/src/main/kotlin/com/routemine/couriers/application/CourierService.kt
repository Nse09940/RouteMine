package com.routemine.couriers.application

import com.routemine.common.error.ConflictException
import com.routemine.common.error.NotFoundException
import com.routemine.common.persistence.CreationRequests
import com.routemine.couriers.domain.Courier
import com.routemine.couriers.domain.CourierAvailability
import com.routemine.identity.application.UserAccountPort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.util.UUID

@Service
class CourierService(
    private val couriers: CourierRepository,
    private val userAccounts: UserAccountPort,
    private val clock: Clock,
    private val requests: CreationRequests,
) : CourierQuery {
    @Transactional
    fun create(
        name: String,
        maxWeightGrams: Long,
        username: String,
        password: String,
        actorId: UUID,
        requestId: UUID?,
    ): CourierAvailability {
        val courier = couriers.save(
            Courier(
                id = requests.reserve(actorId, requestId),
                name = name.trim(),
                maxWeightGrams = maxWeightGrams,
                createdAt = clock.instant(),
            ),
        )
        userAccounts.createCourierAccount(username.trim(), password, courier.id)
        return CourierAvailability(courier, shiftOpen = false)
    }

    @Transactional(readOnly = true)
    fun list(): List<CourierAvailability> = couriers.findAllWithAvailability()

    @Transactional
    override fun lockCourier(id: UUID): Courier = couriers.lockById(id)
        ?: throw NotFoundException("COURIER_NOT_FOUND", "Courier $id was not found")

    @Transactional
    override fun lockAvailable(id: UUID): Courier = requireOpenShift(lockCourier(id))

    @Transactional(readOnly = true)
    fun get(id: UUID): Courier = couriers.findById(id)
        ?: throw NotFoundException("COURIER_NOT_FOUND", "Courier $id was not found")

    @Transactional(readOnly = true)
    override fun getAvailable(id: UUID): Courier = requireOpenShift(get(id))

    private fun requireOpenShift(courier: Courier): Courier {
        if (couriers.findOpenShift(courier.id) == null) {
            throw ConflictException("COURIER_NOT_AVAILABLE", "Courier does not have an open shift")
        }
        return courier
    }
}
