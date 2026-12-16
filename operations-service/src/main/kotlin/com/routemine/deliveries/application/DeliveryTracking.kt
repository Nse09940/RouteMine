package com.routemine.deliveries.application

import org.springframework.stereotype.Service
import java.util.UUID

@Service
class DeliveryTracking(private val deliveries: DeliveryService, private val tracking: TrackingHistory) {
    fun history(deliveryId: UUID): List<TrackingEvent> {
        deliveries.get(deliveryId)
        return tracking.history(deliveryId)
    }
}
