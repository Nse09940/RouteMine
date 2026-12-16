package com.routemine.deliveries.application

import com.routemine.deliveries.domain.DeliveryStatus
import java.time.Instant

data class TrackingEvent(val id: Long, val fromStatus: DeliveryStatus?, val toStatus: DeliveryStatus, val occurredAt: Instant)
