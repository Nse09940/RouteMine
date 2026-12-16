package com.routemine.couriers.application

import com.routemine.couriers.domain.Courier
import com.routemine.couriers.domain.CourierAvailability
import com.routemine.couriers.domain.Shift
import java.util.UUID

interface CourierRepository {
    fun save(courier: Courier): Courier
    fun findById(id: UUID): Courier?
    fun lockById(id: UUID): Courier?
    fun findAllWithAvailability(): List<CourierAvailability>
    fun findOpenShift(courierId: UUID): Shift?
    fun saveShift(shift: Shift): Shift
}
