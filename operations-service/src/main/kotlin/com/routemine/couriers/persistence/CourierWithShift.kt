package com.routemine.couriers.persistence

interface CourierWithShift {
    val courier: CourierEntity
    val shiftOpen: Boolean
    val availableForRoute: Boolean
}
