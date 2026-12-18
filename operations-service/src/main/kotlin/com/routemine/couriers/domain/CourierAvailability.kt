package com.routemine.couriers.domain

data class CourierAvailability(val courier: Courier, val shiftOpen: Boolean, val availableForRoute: Boolean = false)
