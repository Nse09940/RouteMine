package com.routemine.couriers.application

import com.routemine.couriers.domain.Courier
import java.util.UUID

interface CourierQuery {
    fun lockCourier(id: UUID): Courier
    fun lockAvailable(id: UUID): Courier
    fun getAvailable(id: UUID): Courier
}
