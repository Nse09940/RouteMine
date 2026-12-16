package com.routemine.couriers.application

import com.routemine.common.error.ConflictException
import com.routemine.couriers.domain.Shift
import com.routemine.routing.application.RouteActivityQuery
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.util.UUID

@Service
class ShiftService(
    private val couriers: CourierRepository,
    private val courierQuery: CourierQuery,
    private val routes: RouteActivityQuery,
    private val clock: Clock,
) {
    @Transactional(readOnly = true)
    fun isOpen(courierId: UUID): Boolean = couriers.findOpenShift(courierId) != null

    @Transactional
    fun openShift(courierId: UUID): Shift {
        courierQuery.lockCourier(courierId)
        if (couriers.findOpenShift(courierId) != null) {
            throw ConflictException("SHIFT_ALREADY_OPEN", "Courier already has an open shift")
        }
        return couriers.saveShift(Shift(UUID.randomUUID(), courierId, clock.instant()))
    }

    @Transactional
    fun closeShift(courierId: UUID): Shift {
        courierQuery.lockCourier(courierId)
        val shift = couriers.findOpenShift(courierId)
            ?: throw ConflictException("SHIFT_NOT_OPEN", "Courier does not have an open shift")
        routes.requireIdleCourier(courierId)
        return couriers.saveShift(shift.copy(endedAt = clock.instant()))
    }
}
