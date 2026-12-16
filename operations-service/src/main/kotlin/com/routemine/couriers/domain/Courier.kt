package com.routemine.couriers.domain

import java.time.Instant
import java.util.UUID

data class Courier(val id: UUID, val name: String, val maxWeightGrams: Long, val createdAt: Instant)
