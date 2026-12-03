package com.routemine.deliveries.application

import com.routemine.deliveries.domain.DeliveryStatus
import org.springframework.stereotype.Service
import java.time.Instant
import java.util.UUID

interface TrackingHistory {
    fun history(deliveryId: UUID): List<TrackingEvent>
}

data class TrackingEvent(val id: Long, val fromStatus: DeliveryStatus?, val toStatus: DeliveryStatus, val occurredAt: Instant)

@Service
class DeliveryTracking(private val deliveries: DeliveryService, private val tracking: TrackingHistory) {
    fun history(deliveryId: UUID): List<TrackingEvent> {
        deliveries.get(deliveryId)
        return tracking.history(deliveryId)
    }
}
