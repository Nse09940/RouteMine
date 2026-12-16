package com.routemine.couriers.api

import java.time.Instant
import java.util.UUID

data class ShiftResponse(val id: UUID, val courierId: UUID, val startedAt: Instant, val endedAt: Instant?)
