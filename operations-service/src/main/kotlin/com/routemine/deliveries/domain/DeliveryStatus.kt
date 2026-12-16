package com.routemine.deliveries.domain

enum class DeliveryStatus(val isTerminal: Boolean = false) {
    CREATED,
    ASSIGNED,
    PICKED_UP,
    IN_TRANSIT,
    DELIVERED(isTerminal = true),
    CANCELLED(isTerminal = true),
    PICKUP_FAILED(isTerminal = true),
    DELIVERY_FAILED,
    RETURNED(isTerminal = true),
    ;

    companion object {
        val carrying = setOf(PICKED_UP, IN_TRANSIT, DELIVERY_FAILED)
        val unfinishedAssignments = carrying + ASSIGNED
    }
}
