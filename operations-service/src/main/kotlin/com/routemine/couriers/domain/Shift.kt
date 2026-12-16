package com.routemine.couriers.domain

import java.time.Instant
import java.util.UUID

data class Shift(val id: UUID, val courierId: UUID, val startedAt: Instant, val endedAt: Instant? = null) {
    val isOpen: Boolean get() = endedAt == null
}
